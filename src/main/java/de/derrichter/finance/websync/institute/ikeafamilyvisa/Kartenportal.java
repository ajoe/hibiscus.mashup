/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Seiten der Ikano Bank zur Ikea Family Visa. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.io.File;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.UnhandledAlertException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

/** Eigenes Portal unter ikanobank.de, das mit dem des Tagesgelds nichts gemeinsam hat. */
class Kartenportal {
   static final String ANMELDUNG = "login/onlinebanking";
   private static final String UEBERSICHT = "onlinebanking-kreditkarte";
   private static final String KARTE = UEBERSICHT + "/kreditkarte";
   private static final String UMSAETZE = KARTE + "/transaktionen";
   private static final String ABGEMELDET = "/logged-out";

   private static final By KARTEN = By.cssSelector("a.table-item[data-card-id]");
   private static final By EXCEL = By.cssSelector(".download-field a.btn-export");
   private static final By ABMELDEN = By.cssSelector(".oam-logout");
   private static final int ENDZIFFERN = 4;

   /** Setzt einen Zeitraum so, dass die Seite ihn wie eine Eingabe bemerkt; Tippen hängt bei Datumsfeldern von der Sprache des Browsers ab. */
   private static final String ZEITRAUM = """
      [['fromDate', arguments[0]], ['toDate', arguments[1]]].forEach(([id, wert]) => {
        const feld = document.getElementById(id);
        feld.value = wert;
        ['input', 'change', 'blur'].forEach(art => feld.dispatchEvent(new Event(art, {bubbles: true})));
      });
      """;
   private static final String RUHT = "return document.readyState === 'complete' && (!window.jQuery || !window.jQuery.active);";
   private static final String OHNE_UMSAETZE = """
      const liste = document.querySelector('.oam-de-transaction');
      return !!liste && !liste.querySelector('.transaction-row') && /keine\\s+(Zahlungen|Transaktionen|Umsätze)/i.test(liste.textContent);
      """;

   private final WebDriver browser;
   private final String basis;

   /** @param kreditrahmen „Mein Kreditrahmen“ der Seite */
   record Stand(BigDecimal verfuegbar, BigDecimal benutzt, BigDecimal reserviert, BigDecimal kreditrahmen) {
   }

   /** @param basis Adresse der Bank mit Schrägstrich am Ende */
   Kartenportal(WebDriver browser, String basis) {
      this.browser = browser;
      this.basis = basis;
   }

   static Kartenportal der(WebDriver browser) {
      return new Kartenportal(browser, InstitutOptions.LOGIN_URL.replace(ANMELDUNG, ""));
   }

   WebDriver browser() {
      return browser;
   }

   void oeffneAnmeldung() {
      browser.get(basis + ANMELDUNG);
   }

   boolean istAngemeldet() {
      return adresse().startsWith(basis + UEBERSICHT);
   }

   private String adresse() {
      return String.valueOf(browser.getCurrentUrl());
   }

   void waehleKarte(String kontonummer) throws Exception {
      try {
         warten(45L).until(b -> !b.findElements(KARTEN).isEmpty());
      } catch (TimeoutException keine) {
         throw new Exception("Die Ikano Bank zeigt nach der Anmeldung keine Kreditkarte an. " + EntwicklerHinweis.TEXT, keine);
      }
      List<WebElement> karten = browser.findElements(KARTEN);
      List<String> texte = karten.stream().map(Kartenportal::inhalt).toList();
      Formularfelder.klicke(browser, karten.get(karte(texte, kontonummer)));
   }

   /** Nach einem Kartentausch ändern sich die Endziffern; bei nur einer Karte spielen sie deshalb keine Rolle. */
   static int karte(List<String> karten, String kontonummer) throws Exception {
      if (karten.size() == 1) {
         return 0;
      }
      String ziffern = kontonummer == null ? "" : kontonummer.replaceAll("\\D", "");
      String ende = ziffern.substring(Math.max(0, ziffern.length() - ENDZIFFERN));
      for (int i = 0; i < karten.size(); i++) {
         if (ende.length() == ENDZIFFERN && karten.get(i).replaceAll("\\D", "").endsWith(ende)) {
            return i;
         }
      }
      throw new Exception(
         "Zu diesem Zugang gehören " + karten.size() + " Karten. Bitte tragen Sie in Hibiscus als Kontonummer die letzten 4 Ziffern der gewünschten Karte ein."
      );
   }

   Stand stand() throws Exception {
      try {
         warten(45L).until(b -> zahl("available-credit").isPresent() && zahl("max-credit").isPresent());
         return new Stand(betrag("available-credit"), betrag("used-credit"), betrag("reserved-credit"), betrag("max-credit"));
      } catch (TimeoutException | NumberFormatException fehlt) {
         throw new Exception("Der Kontostand der Ikea Family Visa ist nicht lesbar. " + EntwicklerHinweis.TEXT, fehlt);
      }
   }

   private BigDecimal betrag(String klasse) {
      return Umsatzdatei.betrag(zahl(klasse).orElse(""));
   }

   private Optional<String> zahl(String klasse) {
      return browser.findElements(By.cssSelector(".card-details ." + klasse)).stream().map(Kartenportal::inhalt).filter(t -> t.matches(".*\\d.*")).findFirst();
   }

   private static String inhalt(WebElement element) {
      return String.valueOf(element.getDomProperty("textContent")).replaceAll("\\s+", " ").trim();
   }

   /**
    * @param neueste liefert die zuletzt geänderte Datei im Download-Ordner oder null
    * @return leer, wenn die Bank für den Zeitraum ausdrücklich keine Umsätze nennt
    */
   Optional<File> ladeExcel(LocalDate von, LocalDate bis, Supplier<File> neueste) throws Exception {
      browser.get(basis + UMSAETZE);
      try {
         warten(45L).until(b -> ruht() && !b.findElements(By.id("fromDate")).isEmpty() && !b.findElements(By.id("toDate")).isEmpty() && excel().isPresent());
         ((JavascriptExecutor) browser).executeScript(ZEITRAUM, von.toString(), bis.toString());
         Instant fruehestens = Instant.now().plusSeconds(2L); // die Seite beginnt erst kurz danach, ihre Liste neu zu laden
         warten(45L).until(b -> Instant.now().isAfter(fruehestens) && ruht());
      } catch (TimeoutException andererAufbau) {
         throw new Exception("Die Umsatzseite der Ikea Family Visa zeigt nicht die erwarteten Felder. " + EntwicklerHinweis.TEXT, andererAufbau);
      }

      String vorher = kennzeichen(neueste.get());
      Formularfelder.klicke(browser, excel().orElseThrow());
      Instant geklickt = Instant.now();
      try {
         return warten(60L).until(b -> {
            File datei = neueste.get();
            if (istFertig(datei) && !kennzeichen(datei).equals(vorher)) {
               return Optional.of(datei);
            }
            return Instant.now().isAfter(geklickt.plusSeconds(10L)) && ohneUmsaetze() ? Optional.<File>empty() : null;
         });
      } catch (TimeoutException keineDatei) {
         throw new Exception("Die Ikano Bank hat keine Excel-Datei mit den Umsätzen geliefert. " + EntwicklerHinweis.TEXT, keineDatei);
      }
   }

   /** Der Knopf heißt „Herunterladen (CSV)“, liefert aber eine Excel-Datei. */
   private Optional<WebElement> excel() {
      return browser.findElements(EXCEL).stream().filter(knopf -> !inhalt(knopf).contains("PDF")).findFirst();
   }

   private static boolean istFertig(File datei) {
      return datei != null && datei.length() > 0L && datei.getName().endsWith(".xlsx") && !datei.getName().startsWith(".");
   }

   private static String kennzeichen(File datei) {
      return datei == null ? "" : datei.getName() + datei.lastModified();
   }

   private boolean ruht() {
      return Boolean.TRUE.equals(js(RUHT));
   }

   private boolean ohneUmsaetze() {
      return Boolean.TRUE.equals(js(OHNE_UMSAETZE));
   }

   Object js(String skript) {
      return ((JavascriptExecutor) browser).executeScript(skript);
   }

   void meldeAb() throws Exception {
      try {
         warten(15L).until(b -> !b.findElements(ABMELDEN).isEmpty());
         Formularfelder.klicke(browser, browser.findElement(ABMELDEN));
         warten(30L).until(b -> adresse().contains(ABGEMELDET));
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogout] Logout bei der Ikano Bank war erfolgreich");
      } catch (TimeoutException unbekannt) {
         throw new Exception("Die Ikano Bank hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class).ignoring(UnhandledAlertException.class);
   }
}
