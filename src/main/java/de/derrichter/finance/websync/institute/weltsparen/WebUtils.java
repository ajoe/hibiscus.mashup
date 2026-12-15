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
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static final String COOKIE_DETECT_PATH = "#usercentrics-root,#uc-center-container";
   static final String COOKIE_ACCEPT_PATH = "button[data-testid='uc-accept-all-button']";
   static String LOADER_CATCHSTRING = "progress-circle";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//*[contains(@class,'loadingPlaceholder') or contains(@class,'fa-loading') or contains(@class,'fa-loading') or contains(@class,'spinner')]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[contains(@class,'alert') or contains(@id,'ErrorNotice') or contains(@class,'MuiAlert-message')]";
      xpathSearchString[1] = "//p[contains(@class,'Mui-error')]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:WeltSparen] ";
      String longName = "WeltSparen - Raisin GmbH";
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      if (responsePageAsString.contains(
         "Das Referenzkonto - üblicherweise Ihr Hausbankkonto - ist das Konto, auf das Auszahlungen von Ihrem WeltSpar-Konto ausschließlich erfolgen können. Dies dient dem maximalen Schutz Ihrer Gelder. Es muss ein Girokonto auf Ihren Namen"
      )) {
         String formErrorText = "Es muss ein Girokonto, auf Ihren Namen lautend, als Referenzkonto auf das Auszahlungen von Ihrem WeltSpar-Konto erfolgen können, angegeben werden! Loggen Sie sich im Online-Banking ein und geben Sie Ihr Referenzkonto an.";
         Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "errorText: " + formErrorText);
         WebDialogs.warn("Meldung der WeltSparen - Raisin GmbH:\n\n\n" + formErrorText, "institutlogo-weltsparen.png");
         throw new Exception(formErrorText);
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-weltsparen.png",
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      boolean isSelfException = false;
      String tanArt = "mobileTAN";
      String detectTANformPath = "//*[not(self::html) and not(self::body) and not(self::script) and (contains(.,'eine mTAN einzutragen') or contains(.,' mit einer mTAN') or contains(.,'Zwei-Faktor-Authentifizierung'))]";
      String secTextPath = "(//div[contains(.,'an Ihre ') and contains(.,' Mobil')])[last()] | //div[contains(@class,'styles_otpWrapper')]//span";
      String tanInputPath = "//input[@id='otp-code']";
      String submitTanPath = "(//button[contains(@class,'styles_primary') or contains(.,'Bestätigen')])[2] | //button[contains(.,'Bestätigen')]";
      String checkWrongTANPath = "//div[contains(.,'eingegebene mTAN ist nicht korrekt')]";
      boolean retryInput = false;
      Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

      try {
         Logger.debug(
            "[WebSync:WeltSparen] "
               + getLogMethod
               + "Gefundene Abfrage mit xPathExpression des "
               + tanArt
               + "-Verfahren: "
               + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
         );
         Logger.info("[WebSync:WeltSparen] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
         WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

         try {
            do {
               wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(secTextPath)));
               String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-weltsparen.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:WeltSparen] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.clear();
               new Actions(seleniumWebDriver)
                  .click(tanInput)
                  .sendKeys(new CharSequence[]{Keys.CLEAR})
                  .sendKeys(new CharSequence[]{Keys.END})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .perform();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               Thread.sleep(1000L);
               JavascriptExecutor jsExecutor = (JavascriptExecutor)seleniumWebDriver;
               jsExecutor.executeScript("window.scrollTo(0, document.body.scrollHeight);", new Object[0]);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "submitTAN", submitTanPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  Thread.sleep(1000L);
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath(checkWrongTANPath));
                  Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn(
                     "Fehlermeldung der WeltSparen - Raisin GmbH:\n\n\nDie eingegebene " + tanArt + " ist falsch.", "institutlogo-weltsparen.png"
                  );
                  retryInput = true;
               } catch (TimeoutException | NoSuchElementException wrongTAN) {
                  retryInput = false;
               }

               String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();
               if (!retryInput) {
                  try {
                     checkSeleniumResponseHasError(
                        pageAfter2FLoginResponse, seleniumWebDriver
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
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
            "[WebSync:WeltSparen] "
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
