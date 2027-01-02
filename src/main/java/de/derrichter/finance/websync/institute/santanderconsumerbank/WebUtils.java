/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   // Fork 1.0.17: Santander hat die mobileTAN-Eingabe umgestellt (Issue #21). Die sechs Felder heißen otp-input-input-0 bis
   // -5 statt alle otp-input, und „Absenden“ (id otp-input-submit) steht vor „Abbrechen“. Laut dem öffentlichen Code der
   // Seite springt Rücktaste in einem leeren Feld ins vorige und Fokus auf ein späteres Feld ins erste leere zurück; das
   // feldweise Tippen ist dort unzuverlässig. Eine eingefügte TAN verteilt die Seite selbst auf alle Felder.
   static final String NEU_TAN_FELDER_PATH = "//input[starts-with(@id,'otp-input-input-')]";
   static final String TAN_ABSENDEN_PATH = "//button[@id='otp-input-submit'] | //button[contains(@class,'SigningOverlay')][2]";
   static final String TAN_EINFUEGEN_SKRIPT = """
      var feld = arguments[0], daten = new DataTransfer();
      daten.setData('text/plain', arguments[1]);
      feld.focus();
      feld.dispatchEvent(new ClipboardEvent('paste', {clipboardData: daten, bubbles: true, cancelable: true}));
      """;
   static final String COOKIE_DETECT_PATH = "#usercentrics-root,#uc-center-container";
   static final String COOKIE_ACCEPT_PATH = "button[data-testid='uc-accept-all-button']";
   static String LOADER_CATCHSTRING = "LoadingOverlay";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[contains(@class,'LoadingOverlay') or contains(@class,'pageLoader')]";
   static String LOADER_TEXT = "LoadingOverlay";
   protected static String[] xpathSearchString = new String[5];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//*[contains(@class,'iconWarning')]//parent::p";
      xpathSearchString[1] = "//*[contains(.,'504 Gateway Time-out')]";
      xpathSearchString[2] = "//*[contains(@class,'MuiAlert-message')]";
      xpathSearchString[3] = "//*[contains(@class,'headline-error')]//parent::div";
      xpathSearchString[4] = "//p[contains(.,'Die Verifizierung ist fehlgeschlagen')]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Bitte tragen Sie die korrekte 6-stellige mobileTAN ein";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:Santander] ";
      String longName = "Santander Consumer Bank AG";
      String errorMessage = null;
      if (responsePageAsString.contains("id=\"wartungsSeite\"") && responsePageAsString.contains("Geplante Wartungsarbeiten")) {
         errorMessage = "Geplante Wartungsarbeiten\n\nManchmal muss man auch in der digitalen Welt manuell Hand anlegen.\n\nDie Webseite steht aufgrund von Wartungsarbeiten aktuell nicht zur Verfügung. Wir bitten um Ihr Verständnis.";
         WebDialogs.error("Fehlermeldung der Santander Consumer Bank AG:\n\n\n" + errorMessage, "institutlogo-santanderconsumerbank.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("Die Sitzung wurde zu Ihrer Sicherheit beendet")) {
         errorMessage = "Es ist ein Sitzungsfehler aufgetreten.\n\nDer Bank-Server hat die Sitzung zu Ihrer Sicherheit beendet.";
         WebDialogs.error("Fehlermeldung der Santander Consumer Bank AG:\n\n\n" + errorMessage, "institutlogo-santanderconsumerbank.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-santanderconsumerbank.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   // Fork 1.0.17: TAN in die neuen Felder einfügen und prüfen, ob die Seite sie übernommen hat (Issue #21). Liefert false,
   // wenn die Seite noch die alten Felder zeigt.
   static boolean trageNeueTanEin(WebDriver seleniumWebDriver, String tan) throws Exception {
      List<WebElement> felder = seleniumWebDriver.findElements(By.xpath(NEU_TAN_FELDER_PATH));
      if (felder.isEmpty()) {
         return false;
      }
      String ziffern = tan.trim();
      if (felder.size() != ziffern.length()) {
         throw new Exception("Die Bank zeigt " + felder.size() + " Felder für die TAN, eingegeben wurden " + ziffern.length() + " Zeichen");
      }
      ((JavascriptExecutor) seleniumWebDriver).executeScript(TAN_EINFUEGEN_SKRIPT, felder.get(0), ziffern);
      try {
         new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L)).until(driver -> ziffern.equals(tanInFeldern(driver)));
      } catch (TimeoutException nichtUebernommen) {
         throw new Exception("Die TAN wurde nicht in die Felder der Bank übernommen", nichtUebernommen);
      }
      return true;
   }

   private static String tanInFeldern(WebDriver seleniumWebDriver) {
      StringBuilder text = new StringBuilder();
      for (WebElement feld : seleniumWebDriver.findElements(By.xpath(NEU_TAN_FELDER_PATH))) {
         text.append(feld.getDomProperty("value"));
      }
      return text.toString();
   }
}
