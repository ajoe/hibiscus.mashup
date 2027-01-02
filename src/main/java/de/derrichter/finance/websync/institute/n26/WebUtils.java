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
package de.derrichter.finance.websync.institute.n26;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

public class WebUtils {
   static String LOADER_CATCHSTRING = "DummyLoaderCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//span[contains(.,'Lädt...') or contains(.,'Wird geladen')]";
   static String LOADER_TEXT = "Wird geladen...";
   protected static String[] xpathSearchString = new String[3];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//h1[contains(.,'Hm, das ist ungew')]//parent::div";
      xpathSearchString[1] = "//h1[contains(.,'Well, that was unexpected')]//parent::div";
      xpathSearchString[2] = "//div[@role='alert']//span[text()!='']";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Auf deinem verknüpften Gerät zulassen";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:N26] ";
      String longName = "N26 Bank GmbH";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-n26.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   protected static void authMTAN(
      WebDriver seleniumWebDriver, boolean authManual
   ) throws Exception {
      String getLogMethod = "[authMTAN] ";
      String loaderCatchString = "DummyCatchString";
      String loaderExclusion = "DummyLoaderExclution";
      String loaderPath = "//span[contains(.,'Lädt...') or contains(.,'Wird geladen')]";
      String loaderText = "Wird geladen...";
      String submitButtonPath = "//button[contains(.,'Weiter')]";
      boolean isSelfException = false;

      try {
         if (authManual) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "requestMTAN", submitButtonPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               waitButtonLoader(seleniumWebDriver, submitButtonPath);
            } catch (Exception error) {
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         }

         String secText = seleniumWebDriver.findElement(By.xpath("//p[contains(.,'geschickt')]")).getText();
         Logger.trace("[WebSync:N26] secText: " + secText);
         WebElement inputMTAN = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'verificationCode')]"));
         Logger.debug("[WebSync:N26] inputMTAN: " + inputMTAN);
         String userTanInput = null;
         String tanArt = "mobileTAN";

         try {
            userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-n26.png");
         } catch (Exception error) {
            isSelfException = true;
            if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString()) && error.toString().contains("OperationCanceledException")) {
               throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
            }

            Logger.error("[WebSync:N26] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
         }

         inputMTAN.click();
         inputMTAN.sendKeys(new CharSequence[]{userTanInput});

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver, "submitMTAN", submitButtonPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
            );
            waitButtonLoader(seleniumWebDriver, submitButtonPath);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("mobileTan-Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   protected static void waitButtonLoader(
      WebDriver seleniumWebDriver, String buttonPath
   ) throws Exception {
      String logIdent = "[WebSync:N26] ";
      WebElement waiterCheck = null;
      boolean waitButtonLoader = true;
      Thread.sleep(1000L);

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

            if (!waiterCheck.getAttribute("outerHTML").contains("c-spinner")) {
               waitButtonLoader = false;
            }

            if (waitButtonLoader) {
               Logger.info(logIdent + "Loader 'Button-Spinner' erkannt, warte 1 Sekunde ...");
               Thread.sleep(1000L);
            }
         } else {
            waitButtonLoader = false;
         }
      } while (waitButtonLoader);
   }
}
