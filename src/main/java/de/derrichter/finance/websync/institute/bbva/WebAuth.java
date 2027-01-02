/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Anmeldung bei der BBVA im sichtbaren Browserfenster. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.util.function.Consumer;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Der Abruf füllt nur Benutzername und Passwort aus, und das genau einmal: Nach drei falschen Eingaben sperrt die Bank den Zugang. Alles Weitere
 * (SMS-Code, neues Passwort) erledigt der Nutzer im Browserfenster.
 */
public final class WebAuth {
   static final long GEDULD = 240L;
   /** Formular und Felder stecken in mehreren ineinander liegenden Shadow-DOMs. */
   private static final String SUCHE = """
      const suche = (wurzel, wahl) => {
        const treffer = wurzel.querySelector(wahl);
        if (treffer) { return treffer; }
        for (const e of wurzel.querySelectorAll('*')) {
          const innen = e.shadowRoot ? suche(e.shadowRoot, wahl) : null;
          if (innen) { return innen; }
        }
        return null;
      };
      const element = suche(document, '[data-id="' + arguments[0] + '"]');
      """;
   private static final String FELD = SUCHE + "return element && (element.querySelector('input') || (element.shadowRoot && suche(element.shadowRoot, 'input')));";
   private static final String KNOPF = SUCHE + "return element && !element.hasAttribute('disabled') ? element : null;";
   private static final String COOKIES_ABLEHNEN = """
      const knopf = document.getElementById('onetrust-reject-all-handler');
      if (knopf && knopf.getClientRects().length > 0) { knopf.click(); }
      """;

   private WebAuth() {
   }

   public static WebDriver loginWithSelenium(
      String responseLogin, String responsePassword, WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(new Portal(seleniumWebDriver, InstitutOptions.LOGIN_URL, GEDULD), responseLogin, responsePassword, WebProgressMonitor::log);
         return seleniumWebDriver;
      } catch (Exception error) { // NOPMD - Zugangsdaten dürfen in keiner Meldung stehen
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler:\n" + ohne(ExceptionUtils.getStackTrace(error), responseLogin, responsePassword));
         throw new Exception(ohne(String.valueOf(error.getMessage()), responseLogin, responsePassword)); // NOPMD - ohne Ursache, sie steht bereinigt im Protokoll
      }
   }

   private static String ohne(String text, String kennung, String passwort) {
      return text.replace(kennung, "*******").replace(passwort, "*******");
   }

   static void melde(Portal portal, String benutzername, String passwort, Consumer<String> fortschritt) throws Exception {
      try {
         fuelleAus(portal, benutzername, passwort);
         warteAufAnmeldung(portal, fortschritt);
      } catch (NoSuchWindowException | NoSuchSessionException geschlossen) {
         throw new Exception("Das Browserfenster wurde geschlossen, bevor die Anmeldung bei der BBVA abgeschlossen war.", geschlossen);
      }
   }

   static void fuelleAus(Portal portal, String benutzername, String passwort) throws Exception {
      WebDriver browser = portal.browser();
      browser.get(portal.start() + "#/login");
      try {
         portal.warten(60L).until(b -> feld(portal, "txtUser") != null && feld(portal, "txtPassword") != null);
      } catch (TimeoutException fehlt) {
         throw new Exception(
            "Die Anmeldeseite der BBVA zeigt nicht die erwarteten Felder. Vielleicht ist sie gestört oder lässt den Browser nicht zu. " + EntwicklerHinweis.TEXT, fehlt
         );
      }

      Runnable cookiesAblehnen = () -> portal.js(COOKIES_ABLEHNEN);
      Formularfelder.fuelle(() -> feld(portal, "txtUser"), "Benutzername", benutzername, cookiesAblehnen);
      Formularfelder.fuelle(() -> feld(portal, "txtPassword"), "Passwort", passwort, cookiesAblehnen);
      try {
         portal.warten(10L).until(b -> portal.js(KNOPF, "btnLogin") != null);
      } catch (TimeoutException gesperrt) {
         throw new Exception("Die BBVA nimmt die Zugangsdaten so nicht an. Bitte prüfen Sie Benutzername und Passwort (4 bis 16 Zeichen).", gesperrt);
      }
   }

   private static WebElement feld(Portal portal, String kennung) {
      return (WebElement) portal.js(FELD, kennung);
   }

   private static void warteAufAnmeldung(Portal portal, Consumer<String> fortschritt) throws Exception {
      Formularfelder.klicke(portal.browser(), (WebElement) portal.js(KNOPF, "btnLogin"));
      try {
         portal.warten(45L).until(b -> portal.istAngemeldet() || portal.seite().startsWith("#/login/") || !portal.fenster().isEmpty());
      } catch (TimeoutException unklar) {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Keine erkennbare Antwort auf die Anmeldung");
      }
      if (portal.istAngemeldet()) {
         return;
      }
      String meldung = portal.fenster();
      if (!meldung.isEmpty() && !portal.seite().startsWith("#/login/")) {
         throw new Exception("Meldung der BBVA: " + meldung);
      }

      fortschritt.accept("Die BBVA verlangt noch einen weiteren Schritt, meist einen SMS-Code. Bitte schließen Sie die Anmeldung im Browserfenster ab ...");
      try {
         portal.warten(portal.geduld()).until(b -> portal.istAngemeldet());
      } catch (TimeoutException abgelaufen) {
         throw new Exception("Die Anmeldung bei der BBVA wurde im Browserfenster nicht rechtzeitig abgeschlossen.", abgelaufen);
      }
   }

   public static void logoutWithSelenium(WebDriver seleniumWebDriver, String optionalOptions) throws Exception {
      meldeAb(new Portal(seleniumWebDriver, InstitutOptions.LOGIN_URL, GEDULD));
      Logger.info(InstitutOptions.LOGIDENT + "[WebLogout] Logout bei der BBVA war erfolgreich");
   }

   /** Über diese Adresse meldet die Seite ohne Rückfrage ab und zeigt wieder die Anmeldung. */
   static void meldeAb(Portal portal) throws Exception {
      portal.oeffne("#/logout-feedback?mode=logout");
      try {
         portal.warten(30L).until(b -> portal.seite().startsWith("#/login"));
      } catch (TimeoutException unbekannt) {
         throw new Exception("Die BBVA hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }
}
