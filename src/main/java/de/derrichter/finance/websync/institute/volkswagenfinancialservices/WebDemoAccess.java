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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class WebDemoAccess {
   public static WebDriver accessDemoWithSelenium(
      WebDriver seleniumWebDriver, String demoBLZ
   ) throws Exception {
      String getLogMethod = "[DEMO] ";
      boolean isSelfException = false;

      try {
         Logger.info(
            WebUtils.getLogIdent(demoBLZ)
               + getLogMethod
               + WebUtils.getShortName(demoBLZ)
               + "-Startseite aufrufen ... (GET "
               + "https://banking.vwfs.de/demokonto"
               + ")"
         );
         WebProgressMonitor.log("VW_DEMO-Aufruf mit Selenium-WebDriver-Engine auf https://banking.vwfs.de/demokonto ...");

         try {
            seleniumWebDriver.get("https://banking.vwfs.de/demokonto");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, "", true);
            Logger.debug(
               WebUtils.getLogIdent(demoBLZ) + getLogMethod + "demopage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageDemoResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageDemoResponse, seleniumWebDriver, demoBLZ
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Demo-Seite: " + error.getMessage());
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(WebUtils.getLogIdent(demoBLZ) + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }
}
