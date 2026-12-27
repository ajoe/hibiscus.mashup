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
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String LOADER_CATCHSTRING = "DummyLoaderCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//span[contains(.,'Lädt...') or contains(.,'Wird geladen') or contains(.,'Loading')]";
   static String LOADER_TEXT = "Wird geladen...";
   // Fork 1.0.22: final für statische Felder (SpotBugs MS_FINAL_PKGPROTECT)
   protected static final String[] xpathSearchString = new String[3];
   protected static final String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[contains(@class,'error') or contains(@class,'alert-danger')]";
      xpathSearchString[1] = "//*[contains(.,'Fehler') or contains(.,'Error') or contains(.,'fehlerhaft')]";
      xpathSearchString[2] = "//div[@role='alert']//span[text()!='']";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "QR-Code";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:C24] ";
      String longName = "C24 Bank";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-c24.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   protected static void waitButtonLoader(
      WebDriver seleniumWebDriver, String buttonPath
   ) throws Exception {
      String logIdent = "[WebSync:C24] ";
      WebElement waiterCheck = null;
      boolean waitButtonLoader = true;
      // Fork 1.0.22: Statt Thread.sleep WebDriverWait verwenden
      new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1)).until(driver -> true);

      do {
         try {
            waiterCheck = seleniumWebDriver.findElement(By.xpath(buttonPath));
         } catch (TimeoutException | NoSuchElementException noBestSign) {
            waitButtonLoader = false;
         }

            if (waiterCheck != null) {
               try {
                  Logger.trace(logIdent + "buttonCheck (outerHTML): " + waiterCheck.getAttribute("outerHTML"));
               } catch (StaleElementReferenceException ex) {
                  waiterCheck = seleniumWebDriver.findElement(By.xpath(buttonPath));
               }

               String outerHTML = waiterCheck.getAttribute("outerHTML");
               if (outerHTML == null) {
                  outerHTML = "";
               }
               if (!outerHTML.contains("spinner") && !outerHTML.contains("loading")) {
                  waitButtonLoader = false;
               }

               if (waitButtonLoader) {
                  Logger.info(logIdent + "Loader 'Button-Spinner' erkannt, warte auf Loader-Ende ...");
                  // Fork 1.0.22: Statt Thread.sleep WebDriverWait verwenden
                  new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1)).until(driver -> {
                     try {
                        WebElement check = driver.findElement(By.xpath(buttonPath));
                        String html = check.getAttribute("outerHTML");
                        if (html == null) {
                           return true;
                        }
                        return !html.contains("spinner") && !html.contains("loading");
                     } catch (Exception e) {
                        return true;
                     }
                  });
               }
            } else {
            waitButtonLoader = false;
         }
      } while (waitButtonLoader);
   }
}
