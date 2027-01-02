/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Seiten von Raisin (früher WeltSparen) unter raisin.com: Anmeldung, mTAN und App-Freigabe, Kontostand
 * und Abmeldung (Issue #34). Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.connector.NetworkCapture;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/** Die mTAN-Abfrage kann in einem abgeschotteten Teil der Seite (Shadow-DOM) stehen; dort sucht {@link #JS_FINDE} mit. */
class NeueSeite {
   static final String BASIS = "https://www.raisin.com/de-de";
   static final String ANMELDEN = "/login/";
   static final String UMSAETZE = "/account-transactions/";
   static final String ANLAGE = "/deposits/details/?depositId=";

   static final By BENUTZERNAME = By.id("username");
   static final By PASSWORT = By.id("password");
   static final By ANMELDEN_KNOPF = By.cssSelector("[data-testid='loginButton']");
   static final By FEHLERKASTEN = By.cssSelector("[data-testid='TestId.ERROR_MSG']");
   static final By KUNDENMENUE = By.cssSelector("[data-cp-account-menu-trigger], #trigger-customerPrivateMenu");
   static final By ABMELDEN = By.xpath(
      "//*[@data-testid='cp-header-logout-button'] | //*[@id='menu-customerPrivateMenu']//*[self::a or self::button][normalize-space()='Abmelden']"
   );
   static final By EXPORT = By.xpath("//button[contains(.,'Umsätze exportieren')]");
   static final By KEINE_UMSAETZE = By.xpath("//*[not(self::script)][contains(text(),'Bisher wurden keine Transaktionen')]");
   static final By UMSAETZE_DER_ANLAGE = By.id("deposit-transactions-section");
   static final String KONTOSTAND = "Raisin-Konto:";
   static final String VERFUEGBAR = "Verfügbares Guthaben:";
   static final String MTAN_FELD = "#otp-code";
   static final int MTAN_VERSUCHE = 3;

   /** Lehnt die Cookies im Fenster von Usercentrics ab, falls es angezeigt wird. */
   static final String JS_COOKIES_ABLEHNEN = "var c = document.querySelector('#usercentrics-cmp-ui');"
      + "var k = c && c.shadowRoot && c.shadowRoot.querySelector('#deny'); if (k) { k.click(); }";

   /** Bereiche, in denen die mTAN-Abfrage stehen kann. */
   private static final String JS_BEREICHE = "var bereiche = Array.from(document.querySelectorAll('[data-otp-shadow-host]'))"
      + ".map(function(h) { return h.shadowRoot; }).filter(Boolean).concat([document.body]);";

   /** Sucht ein Element über CSS (arguments[0]) auch im abgeschotteten Teil. */
   static final String JS_FINDE = JS_BEREICHE + "for (var b of bereiche) { var e = b.querySelector(arguments[0]); if (e) { return e; } } return null;";

   /** Der Absendeknopf im Formular der mTAN (arguments[0] = Eingabefeld). */
   static final String JS_MTAN_KNOPF = "return arguments[0].form ? arguments[0].form.querySelector('button[type=submit]') : null;";

   /** Der sichtbare Text der Seite einschließlich des abgeschotteten Teils. */
   static final String JS_TEXT = JS_BEREICHE + "return bereiche.map(function(b) { return b.innerText !== undefined ? b.innerText"
      + " : Array.from(b.children).filter(function(e) { return e.tagName !== 'STYLE'; }).map(function(e) { return e.innerText || ''; }).join('\\n'); }).join('\\n');";

   private static final String FALSCHE_MTAN = "mTAN ist nicht korrekt";
   private static final List<String> MTAN_FEHLER = List.of(
      FALSCHE_MTAN, "mTAN ist abgelaufen", "mTAN ist fehlgeschlagen", "Maximale Anzahl der Versuche", "mTAN Funktion ist deaktiviert"
   );
   private static final String APP_FREIGABE = "Bestätigung in der Raisin-App";
   private static final String APP_ABGELEHNT = "auf Ihrem Mobiltelefon abgelehnt";
   private static final long APP_FREIGABE_SEKUNDEN = 300L;

   private final WebDriver browser;
   private final String basis;
   private final Rueckfragen rueckfragen;

   /** Fragen und Hinweise an den Nutzer. */
   interface Rueckfragen {
      String frageMtan(String text) throws Exception;

      /** Zeigt den Hinweis auf die App-Freigabe, bis {@code warten} zurückkehrt; {@code abgebrochen} meldet den Abbruch durch den Nutzer. */
      void zeigeAppHinweis(String text, Consumer<BooleanSupplier> warten);
   }

   NeueSeite(WebDriver browser, String basis, Rueckfragen rueckfragen) {
      this.browser = browser;
      this.basis = basis;
      this.rueckfragen = rueckfragen;
   }

   void anmelden(String benutzername, String passwort) throws Exception {
      browser.get(basis + ANMELDEN);
      try {
         warten(45L).until(ExpectedConditions.elementToBeClickable(PASSWORT));
      } catch (TimeoutException keinFormular) {
         throw new Exception("Die Anmeldeseite von Raisin zeigt kein Anmeldeformular. " + EntwicklerHinweis.TEXT, keinFormular);
      }

      Formularfelder.fuelle(() -> browser.findElement(BENUTZERNAME), "E-Mail", benutzername, this::lehneCookiesAb);
      Formularfelder.fuelle(() -> browser.findElement(PASSWORT), "Passwort", passwort, this::lehneCookiesAb);
      try {
         warten(30L).until(ExpectedConditions.elementToBeClickable(ANMELDEN_KNOPF));
      } catch (TimeoutException gesperrt) {
         throw new Exception(
            "Raisin gibt den Knopf „Anmelden“ nicht frei. Die Anmeldung geht nur noch mit der E-Mail-Adresse, nicht mehr mit der Kontonummer. "
               + "Bitte prüfen Sie die Kundenkennung des Kontos in Hibiscus.", gesperrt
         );
      }
      Formularfelder.klicke(browser, browser.findElement(ANMELDEN_KNOPF));

      try {
         // Die Seite löst vor dem Absenden selbst das Rätsel gegen Roboter, das kann dauern
         warten(120L).until(b -> vorhanden(FEHLERKASTEN) || brauchtBestaetigung() || istAngemeldet());
      } catch (TimeoutException keineAntwort) {
         throw new Exception("Raisin hat nach dem Absenden der Anmeldedaten nicht reagiert. " + EntwicklerHinweis.TEXT, keineAntwort);
      }
      if (vorhanden(FEHLERKASTEN)) {
         throw new Exception("Meldung von Raisin bei der Anmeldung: " + inhalt(browser.findElement(FEHLERKASTEN)));
      }
      bestaetige(this::istAngemeldet);
   }

   boolean istAngemeldet() {
      return !vorhanden(PASSWORT) && !brauchtBestaetigung() && (vorhanden(KUNDENMENUE) || !betragText(VERFUEGBAR).isEmpty());
   }

   private boolean brauchtBestaetigung() {
      return finde(MTAN_FELD) != null || text().contains(APP_FREIGABE);
   }

   /**
    * Fragt die mTAN ab oder wartet auf die Freigabe in der App, wenn Raisin das gerade verlangt.
    *
    * @param fertig ob es nach der Bestätigung weitergeht
    */
   void bestaetige(BooleanSupplier fertig) throws Exception {
      if (finde(MTAN_FELD) == null && text().contains(APP_FREIGABE)) {
         warteAufApp(fertig);
      }

      String hinweis = "";
      for (int versuch = 0; finde(MTAN_FELD) != null; versuch++) {
         if (versuch == MTAN_VERSUCHE) {
            throw new Exception("Die mTAN wurde " + MTAN_VERSUCHE + "-mal falsch eingegeben");
         }
         String mtan = rueckfragen.frageMtan(hinweis + mtanText(text()));
         Formularfelder.fuelle(() -> finde(MTAN_FELD), "mTAN", mtan.trim(), this::lehneCookiesAb);
         sendeMtan();
         try {
            warten(60L).until(b -> !mtanFehler(text()).isEmpty() || finde(MTAN_FELD) == null && fertig.getAsBoolean());
         } catch (TimeoutException keineAntwort) {
            throw new Exception("Raisin hat auf die mTAN nicht reagiert. " + EntwicklerHinweis.TEXT, keineAntwort);
         }
         String fehler = mtanFehler(text());
         if (!fehler.isEmpty() && !fehler.contains(FALSCHE_MTAN)) {
            throw new Exception("Meldung von Raisin zur mTAN: " + fehler);
         }
         hinweis = "Die eingegebene mTAN war falsch.\n\n";
      }
   }

   private void sendeMtan() throws Exception {
      WebElement knopf = (WebElement) js(JS_MTAN_KNOPF, finde(MTAN_FELD));
      if (knopf == null) {
         throw new Exception("Der Knopf zum Absenden der mTAN fehlt auf der Seite von Raisin. " + EntwicklerHinweis.TEXT);
      }
      Formularfelder.klicke(browser, knopf);
      try {
         // Eine Meldung zur vorigen mTAN verschwindet erst, wenn die Seite die nächste prüft
         warten(5L).until(b -> mtanFehler(text()).isEmpty());
      } catch (TimeoutException bleibt) {
         Logger.debug("[WebSync:WeltSparen] Meldung zur mTAN steht noch auf der Seite");
      }
   }

   private void warteAufApp(BooleanSupplier fertig) throws Exception {
      String hinweis = "Bitte bestätigen Sie die Anfrage in der Raisin-App.\n\nDieses Fenster schließt sich danach von selbst. "
         + "Möchten Sie lieber eine mTAN, klicken Sie im Browserfenster auf „mTAN per SMS schicken“.";
      boolean[] abbruch = new boolean[1];
      try {
         rueckfragen.zeigeAppHinweis(hinweis, abgebrochen -> warten(APP_FREIGABE_SEKUNDEN).until(b -> {
            abbruch[0] = abgebrochen.getAsBoolean();
            return abbruch[0] || finde(MTAN_FELD) != null || text().contains(APP_ABGELEHNT) || !text().contains(APP_FREIGABE) && fertig.getAsBoolean();
         }));
      } catch (TimeoutException keineFreigabe) {
         throw new Exception("Die Anfrage wurde nicht innerhalb von 5 Minuten in der Raisin-App bestätigt", keineFreigabe);
      }
      if (abbruch[0]) {
         throw new Exception("Abbruch der App-Freigabe durch Benutzer (OperationCanceledException)");
      }
      if (text().contains(APP_ABGELEHNT)) {
         throw new Exception("Die Anfrage wurde in der Raisin-App abgelehnt");
      }
   }

   /** Der Satz, in dem Raisin die Mobilfunknummer (verkürzt) nennt. */
   static String mtanText(String seite) {
      return seite.lines().map(String::trim).filter(zeile -> zeile.contains("mTAN") && zeile.contains("gesendet")).findFirst()
         .orElse("Raisin hat Ihnen eine mTAN per SMS geschickt. Bitte geben Sie sie hier ein.");
   }

   /** Die Zeile mit der Fehlermeldung zur mTAN; leer, wenn keine zu sehen ist. */
   static String mtanFehler(String seite) {
      return seite.lines().map(String::trim).filter(zeile -> MTAN_FEHLER.stream().anyMatch(zeile::contains)).findFirst().orElse("");
   }

   /**
    * Betrag im Kopf der Umsatzseite hinter der Beschriftung {@link #KONTOSTAND} oder {@link #VERFUEGBAR}. Die Startseite nach der
    * Anmeldung zeigt diesen Kopf ohne Beträge. Eine data-testid gibt die Seite für die Beschriftungen nicht aus.
    */
   double betrag(String beschriftung) throws Exception {
      try {
         warten(30L).until(b -> {
            lehneCookiesAb();
            return !betragText(beschriftung).isEmpty();
         });
      } catch (TimeoutException fehlt) {
         String stattdessen = vorhanden(By.xpath(betragPfad(beschriftung)))
            ? "statt eines Betrags steht dort „" + inhalt(browser.findElement(By.xpath(betragPfad(beschriftung)))) + "“"
            : "die Beschriftung fehlt";
         throw new Exception("Raisin zeigt den Kontostand nicht an („" + beschriftung + "“: " + stattdessen + "). " + EntwicklerHinweis.TEXT, fehlt);
      }
      try {
         // Solange der Kontostand lädt, steht dort 0,00 €
         warten(5L).until(b -> betragText(beschriftung).matches(".*[1-9].*"));
      } catch (TimeoutException leer) {
         Logger.debug("[WebSync:WeltSparen] " + beschriftung + " Betrag ist 0");
      }
      return Double.parseDouble(StringCharUtils.parseAndFormatAmount(betragText(beschriftung)));
   }

   private String betragText(String beschriftung) {
      return browser.findElements(By.xpath(betragPfad(beschriftung))).stream().map(NeueSeite::inhalt).filter(t -> t.matches(".*\\d.*")).findFirst().orElse("");
   }

   static String betragPfad(String beschriftung) {
      return "//*[normalize-space()='" + beschriftung + "']/following-sibling::*[1]";
   }

   /**
    * Öffnet die Umsätze.
    *
    * @return false, wenn es auf dem Konto noch nie Umsätze gab
    */
   boolean oeffneUmsaetze() throws Exception {
      browser.get(basis + UMSAETZE);
      BooleanSupplier geladen = () -> vorhanden(EXPORT) || vorhanden(KEINE_UMSAETZE);
      try {
         warten(45L).until(b -> {
            lehneCookiesAb();
            return brauchtBestaetigung() || geladen.getAsBoolean();
         });
      } catch (TimeoutException fehlt) {
         throw new Exception("Raisin zeigt die Umsätze des Kontos nicht an. " + EntwicklerHinweis.TEXT, fehlt);
      }
      bestaetige(geladen);
      return !vorhanden(KEINE_UMSAETZE);
   }

   /**
    * Öffnet die Seite eines Tages- oder Festgelds und liest die Antwort mit, aus der sie Kontostand und Umsätze anzeigt.
    *
    * @param kennung Kennung der Anlage mit Unterstrichen, siehe {@link Einlagendaten#kennung}
    * @return die Antwort als JSON
    */
   String ladeAnlage(String kennung) throws Exception {
      NetworkCapture.reset(browser);
      browser.get(basis + ANLAGE + kennung);
      BooleanSupplier geladen = () -> vorhanden(UMSAETZE_DER_ANLAGE);
      TimeoutException nichtErkannt = null;
      try {
         warten(45L).until(b -> {
            lehneCookiesAb();
            return brauchtBestaetigung() || geladen.getAsBoolean();
         });
         bestaetige(geladen);
      } catch (TimeoutException fehlt) {
         nichtErkannt = fehlt; // Vielleicht hat sich nur die Seite geändert, deshalb trotzdem in den Antworten nachsehen
      }

      int status = 0;
      String inhalt = "";
      // Nur diese eine Antwort: Die Seite fragt auch Zinsverlauf und Dokumente der Anlage ab
      for (NetworkCapture.Response antwort : NetworkCapture.responses(browser, adresse -> istAnlage(adresse, kennung), art -> art.contains("json"))) {
         if ("GET".equals(antwort.getMethod())) {
            status = antwort.getStatus();
            inhalt = antwort.getBody() == null ? "" : antwort.getBody().trim();
         }
      }
      if (status != 200 || !inhalt.startsWith("{")) {
         throw new Exception(anlageFehlt(status), nichtErkannt);
      }
      return inhalt;
   }

   static boolean istAnlage(String adresse, String kennung) {
      return adresse.contains("/dbff/") && adresse.replaceFirst("[?#].*", "").endsWith("/deposits/" + kennung);
   }

   static String anlageFehlt(int status) {
      return status == 400 || status == 403 || status == 404
         ? "Raisin kennt in diesem Zugang keine Anlage mit der Kennung aus dem Feld „Unterkonto“. Bitte prüfen Sie die Kontodaten in Hibiscus."
         : "Raisin hat Kontostand und Umsätze der Anlage nicht geliefert (" + (status == 0 ? "keine Antwort" : "Status " + status) + "). " + EntwicklerHinweis.TEXT;
   }

   /** Startet den Export und bestätigt ihn, falls Raisin das verlangt. Kehrt zurück, sobald ein Download begonnen hat. */
   void exportiere(Supplier<?> datei) throws Exception {
      lehneCookiesAb();
      Formularfelder.klicke(browser, warten(15L).until(ExpectedConditions.elementToBeClickable(EXPORT)));
      BooleanSupplier begonnen = () -> datei.get() != null;
      try {
         warten(60L).until(b -> brauchtBestaetigung() || begonnen.getAsBoolean());
      } catch (TimeoutException keineDatei) {
         throw new Exception("Raisin hat keine Datei mit den Umsätzen geliefert. " + EntwicklerHinweis.TEXT, keineDatei);
      }
      bestaetige(begonnen);
   }

   /**
    * Meldet eine Umsatzdatei mit Inhalt, aus der sich kein Umsatz lesen ließ. Die Meldung nennt die Spalten, aber keine Umsätze.
    */
   static void pruefeUmsatzdatei(String datei, int gelesen) throws Exception {
      List<String> zeilen = datei.lines().map(zeile -> zeile.replace("\ufeff", "")).filter(zeile -> !zeile.isBlank()).toList();
      if (gelesen > 0 || zeilen.size() < 2) {
         return;
      }
      String spalten = zeilen.get(0).matches(".*\\d.*") ? "keine Kopfzeile gefunden" : zeilen.get(0);
      throw new Exception("Die Umsatzdatei von Raisin ist anders aufgebaut als erwartet (" + spalten + "). " + EntwicklerHinweis.TEXT);
   }

   void abmelden() throws Exception {
      lehneCookiesAb();
      try {
         if (!vorhanden(ABMELDEN)) {
            Formularfelder.klicke(browser, warten(15L).until(ExpectedConditions.presenceOfElementLocated(KUNDENMENUE)));
         }
         Formularfelder.klicke(browser, warten(15L).until(ExpectedConditions.presenceOfElementLocated(ABMELDEN)));
         warten(30L).until(ExpectedConditions.presenceOfElementLocated(PASSWORT));
      } catch (TimeoutException unbekannt) {
         throw new Exception("Raisin hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }

   private void lehneCookiesAb() {
      js(JS_COOKIES_ABLEHNEN);
   }

   private WebElement finde(String css) {
      return (WebElement) js(JS_FINDE, css);
   }

   private String text() {
      return String.valueOf(js(JS_TEXT));
   }

   private Object js(String skript, Object... argumente) {
      return ((JavascriptExecutor) browser).executeScript(skript, argumente);
   }

   private boolean vorhanden(By stelle) {
      return !browser.findElements(stelle).isEmpty();
   }

   private static String inhalt(WebElement element) {
      String text = element.getDomProperty("textContent");
      return text == null ? "" : text.replace('\u00a0', ' ').trim();
   }

   private FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
