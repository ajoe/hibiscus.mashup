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
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String LOADER_CATCHSTRING = "button__busy";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[@class='animsition-loading']";
   static String LOADER_TEXT = "button__busy";
   protected static String[] xpathSearchString = new String[1];
   protected static String[] xpathSearchStringExclusion = new String[2];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[contains(@class,'form-error') and text()!='' and not(contains(@style,'display: none;'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Hier können Sie sich Ihre Kontoumsätze anzeigen lassen";
      xpathSearchStringExclusion[1] = "Es wurden keine Daten gefunden";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:BankOfScotland] ";
      String longName = "Bank of Scotland";
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      if (responsePageAsString.contains("SEHR GEEHRTE KUNDEN")) {
         int MsgIDXstartMain = responsePageAsString.indexOf("SEHR GEEHRTE KUNDEN");
         int MsgIDXstart = responsePageAsString.indexOf("\">", MsgIDXstartMain) + 2;
         Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "MsgIDXstart: " + MsgIDXstart);
         int MsgIDXend = responsePageAsString.indexOf("</b>", MsgIDXstart);
         Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "MsgErrorIDXend: " + MsgIDXend);
         String formErrorText = "SEHR GEEHRTE KUNDEN,</b><br><br>" + responsePageAsString.substring(MsgIDXstart, MsgIDXend);
         Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "errorText: " + formErrorText);
         WebDialogs.warn("Meldung der Bank of Scotland:\n\n\n" + formErrorText, "institutlogo-bankofscotland.png");
         throw new Exception("Webseite ist im Moment nicht verfügbar, vermutlich aufgrund von Wartungsarbeiten. Meldung der Bank wurde angezeigt");
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-bankofscotland.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static WebDriver checkForMTAN(
      WebDriver seleniumWebDriver
   ) throws Exception {
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;
      String tanArt = "mobileTAN";
      String detectTANformPath = "//input[@id='contentForm:tanInput']";
      String secTextPath = "(//div[contains(.,'Zum sicheren Login')]//div[contains(@class,'text-left')])[1]";
      String tanInputPath = "//input[@id='contentForm:tanInput']";
      String submitTanPath = "//a[contains(@class,'btn-submit')]";
      boolean retryInput = false;
      Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

      try {
         Logger.debug(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "Gefundene Abfrage mit xPathExpression des "
               + tanArt
               + "-Verfahren: "
               + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
         );
         Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

         try {
            do {
               String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-bankofscotland.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:BankOfScotland] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "tanInput: " + tanInput);
               // Fork 1.0.5: aus Nightly 0.9.83 übernommen – Klick mit Fehlerbehandlung statt Scrollen per JavaScript
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "tanInput", tanInputPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               tanInput.sendKeys(new CharSequence[]{userTanInput});

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "submitTAN", submitTanPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

               try {
                  checkSeleniumResponseHasError(pageAfter2FLoginResponse, seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               try {
                  wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  retryInput = true;
               } catch (TimeoutException noSecondSec) {
                  retryInput = false;
               }
            } while (retryInput);
         } catch (Exception secError) {
            if (isSelfException) {
               throw new Exception(secError.getMessage());
            }

            throw new Exception("Sicherheitsverfahren '" + tanArt + "' fehlerhaft: " + ExceptionUtils.getStackTrace(secError));
         }
      } catch (TimeoutException noSecondSec) {
         Logger.debug(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "Sicherheitsverfahren '"
               + tanArt
               + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
               + noSecondSec.getMessage()
         );
      }

      return seleniumWebDriver;
   }
}
