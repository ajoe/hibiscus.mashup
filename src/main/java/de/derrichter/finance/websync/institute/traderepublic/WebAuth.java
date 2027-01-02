/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: An- und Abmeldung bei Trade Republic über die normale Anmeldeseite. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.util.EnumSet;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public final class WebAuth {
   /** Steht in jeder Meldung, nach der die gespeicherte PIN nicht noch einmal verwendet werden darf: Nach mehreren Fehlversuchen sperrt die Bank. */
   public static final String ABGELEHNT = "Trade Republic hat die Anmeldung abgelehnt";
   private static final String UNERWARTET = "Trade Republic zeigt nicht die erwartete Seite";
   private static final String FORMULAR = "form.loginFlow__loginForm";
   private static final By TELEFON = By.cssSelector(FORMULAR + " input[type='tel']");
   private static final By PIN = By.cssSelector(FORMULAR + " input[type='password']");
   private static final String WEITER = "button.loginIconButton";
   private static final int VERSUCHE = 3;
   private static final long APP_FREIGABE = 180L;
   private static final long NUTZER = 300L;
   private static final int CODE_LAENGE_MIN = 4;
   private static final int CODE_LAENGE_MAX = 8;
   /** Sperrzeit und allgemeiner Fehler: Über die PIN sagt die Bank damit nichts. */
   private static final Pattern NICHT_DIE_PIN = Pattern.compile("^(Erneut versuchen in|Try again in|Etwas ist schiefgelaufen|Something went wrong)");
   /** Danach nimmt die Seite noch einen Code an, anders als nach „Zu viele Fehlversuche“, „abgelaufen“ oder während der Sperrzeit. */
   private static final Pattern CODE_FALSCH = Pattern.compile("^(Falscher Code|Incorrect code|Ungültiger Code|Invalid code|Code bereits verwendet|Code already used)");

   /** Was die Seite gerade zeigt; die Meldung steht hinter dem Doppelpunkt. */
   private static final String STAND = """
      const text = s => [...document.querySelectorAll(s)].map(e => e.textContent.replace(/\\s+/g, ' ').trim()).filter(t => t).join(' – ');
      if (!location.pathname.startsWith('/login')) return 'ANGEMELDET:';
      const ende = text('.loginErrorMessage__title, .loginErrorMessage__description');
      if (ende) return 'ENDE:' + ende;
      const fehler = text('[data-part="error-text"]');
      if (fehler) return 'FEHLER:' + fehler;
      if (document.querySelector('.confirmInAppForm')) return 'APP:';
      if (document.querySelector('#totp-input')) return 'TOTP:';
      if (document.querySelector('#sms-code-input')) return 'SMS:';
      return document.querySelector('form.loginFlow__loginForm') ? 'FORMULAR:' : 'LEER:';
      """;

   enum Schritt {
      ANGEMELDET, ENDE, FEHLER, APP, TOTP, SMS, FORMULAR, LEER
   }

   record Stand(Schritt schritt, String meldung) {
      static Stand aus(String text) {
         int trenner = text.indexOf(':');
         return trenner < 0 ? new Stand(Schritt.LEER, "") : new Stand(Schritt.valueOf(text.substring(0, trenner)), text.substring(trenner + 1));
      }
   }

   /** Erledigt einen Schritt der Bestätigung. */
   @FunctionalInterface
   interface Bestaetigung {
      Stand erledige(Stand stand) throws Exception;
   }

   /** Fragt nach einem Code und schickt ihn ab; der Hinweis nennt den Fehler des vorigen Versuchs. */
   @FunctionalInterface
   interface Codeeingabe {
      Stand gib(String hinweis) throws Exception;
   }

   private WebAuth() {
   }

   public static WebDriver loginWithSelenium(String telefon, String pin, WebDriver browser, String optionen) throws Exception {
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(new Seite(browser), nummer(telefon), pin);
         return browser;
      } catch (Exception fehler) { // NOPMD - Zugangsdaten dürfen in keiner Meldung stehen
         String text = String.valueOf(fehler.getMessage()).replace(telefon, "*******").replace(nummer(telefon), "*******").replace(pin, "*******");
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler (" + fehler.getClass().getSimpleName() + "): " + text);
         throw new Exception(text); // NOPMD - ohne Ursache, deren Text könnte die Zugangsdaten enthalten
      }
   }

   private static void melde(Seite seite, String nummer, String pin) throws Exception {
      seite.browser().get(InstitutOptions.LOGIN_URL);
      if (nummer.startsWith("+") || !gibNummerEin(seite, nummer)) { // eine andere Landesvorwahl lässt sich nur auf der Seite selbst wählen
         warteAufNutzer(seite);
         return;
      }
      seite.browser().findElement(PIN).sendKeys(pin);
      schickeAb(seite, FORMULAR);
      Stand stand = nachDem(seite, Schritt.FORMULAR, 60L);
      if (stand.schritt() == Schritt.FEHLER || stand.schritt() == Schritt.ENDE) {
         throw new Exception(nachPin(stand));
      }
      bestaetige(seite, stand);
   }

   /** @return Meldung zum Fehler nach der PIN. Nur wenn es an der PIN liegen kann, enthält sie {@link #ABGELEHNT}. */
   static String nachPin(Stand stand) {
      boolean pinBleibt = stand.schritt() == Schritt.ENDE || NICHT_DIE_PIN.matcher(stand.meldung()).find();
      return (pinBleibt ? "Die Anmeldung bei Trade Republic ist gerade nicht möglich, die gespeicherte PIN bleibt erhalten. Meldung der Bank: " : ABGELEHNT + ": ")
         + stand.meldung();
   }

   /** Bis die Seite fertig geladen ist, verwirft sie Eingaben, deshalb mehrere Versuche. @return ob danach das Feld für die PIN da ist */
   private static boolean gibNummerEin(Seite seite, String nummer) throws Exception {
      WebDriver browser = seite.browser();
      if (!erscheint(seite, TELEFON, 45L)) {
         return false;
      }
      for (int versuch = 0; versuch < VERSUCHE; versuch++) {
         Formularfelder.fuelle(() -> browser.findElement(TELEFON), "Mobilnummer", nummer, () -> { });
         schickeAb(seite, FORMULAR);
         if (erscheint(seite, PIN, 8L)) {
            return true;
         }
      }
      return false;
   }

   private static boolean erscheint(Seite seite, By feld, long sekunden) {
      try {
         return seite.warten(sekunden).until(b -> !b.findElements(feld).isEmpty());
      } catch (TimeoutException fehlt) {
         Logger.warn(InstitutOptions.LOGIDENT + "[WebLogin] Auf der Seite fehlt nach " + sekunden + " Sekunden: " + feld);
         return false;
      }
   }

   /** Der Nutzer meldet sich selbst im Browserfenster an, auch mit dem QR-Code. */
   private static void warteAufNutzer(Seite seite) throws Exception {
      WebProgressMonitor.log("Bitte melden Sie sich im geöffneten Browserfenster selbst bei Trade Republic an ...");
      warteMitHinweis(
         seite, "Trade Republic: Anmeldung", "Bitte melden Sie sich im geöffneten Browserfenster selbst bei Trade Republic an.", NUTZER,
         stand -> stand.schritt() == Schritt.ANGEMELDET
      );
   }

   private static void bestaetige(Seite seite, Stand anfang) throws Exception {
      Stand stand = alleSchritte(anfang, s -> switch (s.schritt()) {
         case APP -> warteAufApp(seite);
         case TOTP -> mitWiederholung(
            hinweis -> gibCodeEin(seite, s.schritt(), "form.authenticatorForm", "#totp-input", hinweis + "Bitte geben Sie den Code aus Ihrer Authenticator-App ein.")
         );
         case SMS -> mitWiederholung(
            hinweis -> gibCodeEin(seite, s.schritt(), "form.otpForm", "#sms-code-input", hinweis + "Bitte geben Sie den Code ein, den Trade Republic Ihnen geschickt hat.")
         );
         default -> s;
      });
      if (stand.schritt() != Schritt.ANGEMELDET) {
         throw new Exception(
            stand.meldung().isEmpty() ? UNERWARTET + " (" + stand.schritt() + "). " + EntwicklerHinweis.TEXT : "Meldung von Trade Republic: " + stand.meldung()
         );
      }
   }

   /** Nach dem Code kann die Bank zusätzlich die Freigabe in der App verlangen. Jeder Schritt kommt höchstens einmal dran. */
   static Stand alleSchritte(Stand anfang, Bestaetigung bestaetigung) throws Exception {
      Set<Schritt> erledigt = EnumSet.noneOf(Schritt.class);
      Stand stand = anfang;
      while (erledigt.add(stand.schritt())) {
         stand = bestaetigung.erledige(stand);
      }
      return stand;
   }

   /** Nach einem Tippfehler darf der Nutzer den Code neu eingeben, insgesamt höchstens dreimal. */
   static Stand mitWiederholung(Codeeingabe eingabe) throws Exception {
      Stand stand = eingabe.gib("");
      for (int versuch = 1; versuch < VERSUCHE && stand.schritt() == Schritt.FEHLER && CODE_FALSCH.matcher(stand.meldung()).find(); versuch++) {
         Logger.warn(InstitutOptions.LOGIDENT + "[WebLogin] Code nicht angenommen, neue Eingabe");
         stand = eingabe.gib("Meldung von Trade Republic: " + stand.meldung() + "\n\n");
      }
      return stand;
   }

   private static Stand warteAufApp(Seite seite) throws Exception {
      WebProgressMonitor.log("Bitte bestätigen Sie die Anmeldung jetzt in der Trade Republic App ...");
      warteMitHinweis(
         seite, "Trade Republic: Freigabe in der App", "Bitte bestätigen Sie die Anmeldung in Ihrer Trade Republic App.", APP_FREIGABE,
         stand -> stand.schritt() != Schritt.APP
      );
      return nachDem(seite, Schritt.APP, 30L);
   }

   private static void warteMitHinweis(Seite seite, String titel, String text, long sekunden, Predicate<Stand> fertig) throws Exception {
      try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(titel, text + "\n\nDieses Fenster schließt sich danach von selbst.", InstitutOptions.LOGO_PATH)) {
         seite.warten(sekunden).until(b -> hinweis.istAbgebrochen() || fertig.test(stand(seite)));
         if (hinweis.istAbgebrochen()) {
            throw new Exception("Warten auf die Anmeldung bei Trade Republic durch Benutzer abgebrochen (OperationCanceledException)");
         }
      } catch (TimeoutException zuSpaet) {
         throw new Exception("Die Anmeldung bei Trade Republic wurde nicht innerhalb von " + sekunden / 60L + " Minuten bestätigt.", zuSpaet);
      }
   }

   private static Stand gibCodeEin(Seite seite, Schritt schritt, String formular, String feld, String text) throws Exception {
      String code;
      try {
         code = WebDialogs.askSecCode("Code", text, CODE_LAENGE_MIN, CODE_LAENGE_MAX, InstitutOptions.LOGO_PATH);
      } catch (OperationCanceledException abbruch) {
         throw new Exception("Abbruch der Code-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
      }
      seite.browser().findElement(By.cssSelector(feld)).sendKeys(code.trim());
      Schritt danach = stand(seite).schritt();
      if (danach == schritt || danach == Schritt.FEHLER) { // sonst hat die Seite den vollständigen Code schon selbst abgeschickt
         schickeAb(seite, formular);
      }
      warteBisFehlerWeg(seite);
      return nachDem(seite, schritt, 60L);
   }

   /** Die Meldung zum vorigen Code verschwindet erst kurz nach dem Abschicken und gälte sonst für den neuen. */
   private static void warteBisFehlerWeg(Seite seite) {
      try {
         seite.warten(3L).until(b -> stand(seite).schritt() != Schritt.FEHLER);
      } catch (TimeoutException neuerFehler) { // NOPMD - dann gehört die Meldung schon zum neuen Code
         return;
      }
   }

   private static void schickeAb(Seite seite, String formular) {
      By knopf = By.cssSelector(formular + " " + WEITER);
      try {
         seite.warten(15L).until(b -> b.findElements(knopf).stream().noneMatch(WebElement::isEnabled) ? null : true);
      } catch (TimeoutException gesperrt) { // NOPMD - die Seite hat das Formular schon selbst abgeschickt; das Warten danach erkennt es
         return;
      }
      seite.browser().findElements(knopf).stream().findFirst().ifPresent(k -> Formularfelder.klicke(seite.browser(), k));
   }

   /** @return was die Seite nach diesem Schritt zeigt */
   private static Stand nachDem(Seite seite, Schritt schritt, long sekunden) throws Exception {
      try {
         return seite.warten(sekunden).until(b -> {
            Stand stand = stand(seite);
            return stand.schritt() == schritt || stand.schritt() == Schritt.LEER ? null : stand;
         });
      } catch (TimeoutException bleibt) {
         throw new Exception(UNERWARTET + " (nach „" + schritt + "“). " + EntwicklerHinweis.TEXT, bleibt);
      }
   }

   private static Stand stand(Seite seite) {
      return Stand.aus(seite.js(STAND));
   }

   public static void abmelden(WebDriver browser) {
      new Seite(browser).hole("/api/v1/auth/web/logout", new JSONObject(), "Abmeldung");
      Logger.info(InstitutOptions.LOGIDENT + "[WebLogout] Logout bei Trade Republic war erfolgreich");
   }

   /** Die Seite gibt +49 vor und erwartet den Rest ohne führende Null. Eine Nummer mit anderer Vorwahl behält ihr Plus. */
   static String nummer(String telefon) {
      String ziffern = telefon.replace("(0)", "").replaceAll("[^+\\d]", "").replaceFirst("^00", "+").replaceFirst("^\\+49", "");
      return ziffern.startsWith("+") ? ziffern : ziffern.replaceFirst("^0+", "");
   }
}
