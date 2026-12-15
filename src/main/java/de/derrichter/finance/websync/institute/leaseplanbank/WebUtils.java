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
package de.derrichter.finance.websync.institute.leaseplanbank;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "//div[@id='onetrust-banner-sdk' and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
   static String COOKIE_ACCEPT_PATH = COOKIE_DETECT_PATH + "//button[contains(@id,'accept')]";
   static String LOADER_CATCHSTRING = "button__busy";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[@class='animsition-loading' or @class='loader__wrapper' and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]/parent::div[not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
   static String LOADER_TEXT = "button__busy";
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//label[contains(@class,'error-message') and text()!='' and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
      xpathSearchString[1] = "//div[contains(@class,'servicebanner') and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:LeasePlanBank] ";
      String longName = "LeasePlan Bank";
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      if (responsePageAsString.contains("Ihr Passwort ist abgelaufen") && !responsePageAsString.contains("Ihr Passwort ist abgelaufen?")) {
         String formErrorText = StringCharUtils.formMessageText(
            logIdent, seleniumWebDriver.findElement(By.xpath("//p[contains(.,'Ihr Passwort abgelaufen')]")).getText()
         );
         Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "errorText: " + formErrorText);
         WebDialogs.warn(
            "Meldung der LeasePlan Bank:\n\n\n" + formErrorText.replace("nachfolgend", "manuell im Online-Banking"),
            "institutlogo-leaseplanbank.png"
         );
         throw new Exception("Ihr Passwort ist abgelaufen");
      }

      if (!responsePageAsString.contains("Entschuldigung") && !responsePageAsString.contains("Wartungsarbeiten an unserem System")) {
         try {
            setSerchStrings();
            setSerchExclusionStrings();
            SeleniumUtils.checkWebDriverResponse(
               responsePageAsString,
               seleniumWebDriver,
               logIdent,
               longName,
               "institutlogo-leaseplanbank.png",
               xpathSearchString,
               xpathSearchStringExclusion
            );
         } catch (Exception error) {
            throw new Exception(error.getMessage());
         }
      } else {
         String formErrorText = StringCharUtils.formMessageText(
            logIdent, seleniumWebDriver.findElement(By.xpath("//div[@class='content-top']")).getText()
         );
         Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "errorText: " + formErrorText);
         WebDialogs.warn("Meldung der LeasePlan Bank:\n\n\n" + formErrorText, "institutlogo-leaseplanbank.png");
         throw new Exception("Webseite ist im Moment nicht verfügbar, vermutlich aufgrund von Wartungsarbeiten. Meldung der Bank wurde angezeigt");
      }
   }

   public static WebDriver checkForMTAN(
      WebDriver seleniumWebDriver
   ) throws Exception {
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;
      String tanArt = "mobileTAN";
      String detectTANformPath = "//*[contains(.,'Einmaliger Code')]";
      String secTextPath = "//div[contains(@class,'intro')]";
      String tanInputPath = "//input[@id='VerificationCode']";
      String submitTanPath = "//button[@type='submit' and contains(.,'Weiter')]";
      boolean retryInput = false;
      Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

      try {
         Logger.debug(
            "[WebSync:LeasePlanBank] "
               + getLogMethod
               + "Gefundene Abfrage mit xPathExpression des "
               + tanArt
               + "-Verfahren: "
               + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
         );
         Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

         try {
            do {
               wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(secTextPath)));
               String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-leaseplanbank.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:LeasePlanBank] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               Thread.sleep(1000L);
               WebElement selectElement = seleniumWebDriver.findElement(By.xpath(submitTanPath));
               JavascriptExecutor jsExecutor = (JavascriptExecutor)seleniumWebDriver;
               jsExecutor.executeScript("window.scrollTo(document.body.scrollHeight,1920)", new Object[0]);
               jsExecutor.executeScript("arguments[0].scrollIntoView(true);", new Object[]{selectElement});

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
            "[WebSync:LeasePlanBank] "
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
