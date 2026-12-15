/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.dkbvisa;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import org.openqa.selenium.WebDriver;

public class WebUtils {
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   // Fork 1.0.5: aus Nightly 0.9.83 übernommen
   static String LOADER_PATH = "//div[contains(@class,'skeleton-handler') or (contains(@class,'loading') and @stlye='')]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[6];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "(//span[@class='error']//.)[1]";
      xpathSearchString[1] = "//div[contains(@class,'errorMessage') and not(contains(@style,'display: none;'))]";
      xpathSearchString[2] = "//div[@id='wartungsSeite']";
      xpathSearchString[3] = "//div[contains(@class,'successBox remarkBox')]";
      xpathSearchString[4] = "//p[contains(.,' notwendigen Wartungsarbeiten steht von ')]";
      xpathSearchString[5] = "//div[contains(@class,'icon--error') and not(contains(@style,'dsplay: none')) and not(contains(@style,'dsplay:none'))]//following::div[contains(@class,'error') and not(contains(@style,'display: none')) and not(contains(@style,'dsplay:none'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:DKB-Visa] ";
      String longName = "Deutsche Kreditbank AG (VISA)";
      String errorMessage = null;
      if (responsePageAsString.contains("PIN ändern")) {
         errorMessage = "Es ist notwendig dass Sie Ihre Zugangs-PIN ändern. \n\nBitte melden Sie sich im Online-Baning an und folgen dort den Anweisungen.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (seleniumWebDriver.getCurrentUrl().contains("RequestPin.xhtml")) {
         errorMessage = "Sie haben Ihr/e PIN/Passwort vergessen und können sich nicht mehr im Banking anmelden? Geben Sie hier Ihren Anmeldenamen an und beantworten die Verifizierungsfragen.\n\nUnter der Website\nhttps://www.dkb.de/Welcome/content/RequestPin.xhtml\nkönnen Sie ein neues Passwort anfordern.\n\nDurch das Absenden des Auftrags wird Ihr Zugang zum Banking sofort gesperrt und ein Start-Passwort zur einmaligen Anmeldung generiert.";
         WebDialogs.error("Hinweis-Frage der Deutsche Kreditbank AG (VISA):\n\n\nPasswort vergessen\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("Online-Sperre aufheben") || responsePageAsString.contains("PIN-Sperre aufheben")) {
         errorMessage = "Ihr Zugang zum Online-Banking ist gesperrt. \n\nFür die Freischaltung melden Sie sich im Online-Banking an und folgen dort den Anweisungen.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("id=\"wartungsSeite\"") && responsePageAsString.contains("Geplante Wartungsarbeiten")) {
         errorMessage = "Geplante Wartungsarbeiten\n\nManchmal muss man auch in der digitalen Welt manuell Hand anlegen.\n\nDie Webseite steht aufgrund von Wartungsarbeiten aktuell nicht zur Verfügung. Wir bitten um Ihr Verständnis.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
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
            "institutlogo-dkbvisa.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }
}
