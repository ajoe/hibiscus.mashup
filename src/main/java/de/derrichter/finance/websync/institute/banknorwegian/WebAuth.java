/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Anmeldung bei der Bank Norwegian mit Freigabe in der App. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/** Nach einer Anmeldung per SMS zeigt die Bank keine Umsätze, deshalb gibt es nur den Weg über die App. */
public final class WebAuth {
   private static final By APP_ANMELDUNG = By.cssSelector("a.login-option[href^='/MyPage/MobileID' i]");
   private static final By MOBILNUMMER = By.id("PhoneNumber");
   private static final By GEBURTSDATUM = By.id("BirthDate");
   private static final By ANMELDEN = By.cssSelector("form[action*='/MyPage/MobileId' i] button[type='submit']");
   private static final long APP_FREIGABE = 240L;
   private static final int DATUM_LAENGE = 8;
   /** Meldung der Anmeldeseite, sonst leer. */
   private static final String MELDUNG = """
      return [...document.querySelectorAll('.field-validation-error, .validation-summary-errors, #alerts-placeholder')]
        .map(e => e.textContent.replace(/\\s+/g, ' ').trim()).filter(t => t).join(' – ');
      """;
   private static final String WARTET = "return document.getElementById('loadingPanel') !== null || document.getElementById('cancelButton') !== null;";

   private WebAuth() {
   }

   public static WebDriver loginWithSelenium(
      String responseLogin, String responsePassword, WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(new Portal(seleniumWebDriver, InstitutOptions.LOGIN_URL), responseLogin, responsePassword, APP_FREIGABE, WebProgressMonitor::log);
         return seleniumWebDriver;
      } catch (Exception error) { // NOPMD - Zugangsdaten dürfen in keiner Meldung stehen
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler:\n" + ohne(ExceptionUtils.getStackTrace(error), responseLogin, responsePassword));
         throw new Exception(ohne(String.valueOf(error.getMessage()), responseLogin, responsePassword)); // NOPMD - ohne Ursache, sie steht bereinigt im Protokoll
      }
   }

   private static String ohne(String text, String kennung, String passwort) {
      return text.replace(kennung, "*******").replace(passwort, "*******");
   }

   static void melde(Portal portal, String mobilnummer, String geburtsdatum, long freigabe, Consumer<String> fortschritt) throws Exception {
      String nummer = nummer(mobilnummer);
      String datum = geburtsdatum.replaceAll("\\D", "");
      if (nummer.isEmpty() || datum.length() != DATUM_LAENGE) {
         throw new Exception("Die Bank Norwegian braucht als Kundenkennung Ihre Mobilnummer und als Passwort Ihr Geburtsdatum in der Form TT.MM.JJJJ.");
      }

      WebDriver browser = portal.browser();
      browser.get(portal.start());
      warteAufSeite(portal, 45L, () -> !browser.findElements(APP_ANMELDUNG).isEmpty() || !browser.findElements(MOBILNUMMER).isEmpty());
      if (browser.findElements(MOBILNUMMER).isEmpty()) {
         Formularfelder.klicke(browser, browser.findElement(APP_ANMELDUNG));
         warteAufSeite(portal, 30L, () -> !browser.findElements(MOBILNUMMER).isEmpty());
      }

      fuelle(browser, "PhoneNumber", "Mobilnummer", nummer);
      fuelle(browser, "BirthDateDD", "Tag der Geburt", datum.substring(0, 2));
      fuelle(browser, "BirthDateMM", "Monat der Geburt", datum.substring(2, 4));
      fuelle(browser, "BirthDateYYYY", "Jahr der Geburt", datum.substring(4));
      browser.findElement(By.id("BirthDateYYYY")).sendKeys(Keys.TAB); // Erst beim Verlassen setzt die Seite das Datum zusammen
      if (!datum.equals(browser.findElement(GEBURTSDATUM).getDomProperty("value"))) {
         throw new Exception("Die Bank Norwegian nimmt das Geburtsdatum nicht an. Bitte prüfen Sie das Passwort des Kontos (Form TT.MM.JJJJ).");
      }
      Formularfelder.klicke(browser, browser.findElement(ANMELDEN));

      warteAufSeite(portal, 45L, () -> portal.istAngemeldet() || Boolean.TRUE.equals(portal.js(WARTET)) || !meldung(portal).isEmpty());
      if (!portal.istAngemeldet() && meldung(portal).isEmpty()) {
         fortschritt.accept("Bitte geben Sie die Anmeldung jetzt in der Bank Norwegian App frei ...");
         warteAufFreigabe(portal, freigabe);
      }
      if (!portal.istAngemeldet()) {
         String meldung = meldung(portal);
         throw new Exception(
            meldung.isEmpty() ? "Die Bank Norwegian hat die Anmeldung abgebrochen. Bitte starten Sie den Abruf erneut." : "Meldung der Bank Norwegian: " + meldung
         );
      }
   }

   private static void warteAufFreigabe(Portal portal, long sekunden) throws Exception {
      try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(
         "Bank Norwegian: Freigabe in der App",
         "Bitte bestätigen Sie die Anmeldung in Ihrer Bank Norwegian App.\n\nDieses Fenster schließt sich danach von selbst.",
         InstitutOptions.LOGO_PATH
      )) {
         portal.warten(sekunden).until(
            b -> hinweis.istAbgebrochen() || portal.istAngemeldet() || !meldung(portal).isEmpty() || !b.findElements(APP_ANMELDUNG).isEmpty()
         );
         if (hinweis.istAbgebrochen()) {
            throw new Exception("Warten auf die Freigabe in der Bank Norwegian App durch Benutzer abgebrochen (OperationCanceledException)");
         }
      } catch (TimeoutException keineFreigabe) {
         throw new Exception("Die Anmeldung wurde nicht rechtzeitig in der Bank Norwegian App freigegeben.", keineFreigabe);
      }
   }

   /** Die Seite erwartet die Nummer ohne +49 und ohne führende Null. */
   static String nummer(String mobilnummer) {
      return mobilnummer.trim().replaceFirst("^(\\+|00)49", "").replaceAll("\\D", "").replaceFirst("^0+", "");
   }

   private static void fuelle(WebDriver browser, String id, String name, String eingabe) throws Exception {
      Formularfelder.fuelle(() -> browser.findElement(By.id(id)), name, eingabe, () -> { });
   }

   private static String meldung(Portal portal) {
      return String.valueOf(portal.js(MELDUNG));
   }

   private static void warteAufSeite(Portal portal, long sekunden, BooleanSupplier bereit) throws Exception {
      try {
         portal.warten(sekunden).until(b -> bereit.getAsBoolean());
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Anmeldeseite der Bank Norwegian zeigt nicht die erwarteten Felder. " + EntwicklerHinweis.TEXT, fehlt);
      }
   }

   public static void logoutWithSelenium(WebDriver seleniumWebDriver, String optionalOptions) throws Exception {
      meldeAb(new Portal(seleniumWebDriver, InstitutOptions.LOGIN_URL));
      Logger.info(InstitutOptions.LOGIDENT + "[WebLogout] Logout bei der Bank Norwegian war erfolgreich");
   }

   /** Der Knopf „Abmelden“ ist ein Link auf diese Adresse; danach zeigt die Bank eine Bestätigung. */
   static void meldeAb(Portal portal) throws Exception {
      portal.browser().get(portal.start().replace("/mypage/", "/home/logout/"));
      try {
         portal.warten(30L).until(b -> portal.adresse().contains("/logged-out"));
      } catch (TimeoutException unbekannt) {
         throw new Exception("Die Bank Norwegian hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }
}
