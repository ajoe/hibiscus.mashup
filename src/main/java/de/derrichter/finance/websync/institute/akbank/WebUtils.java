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
package de.derrichter.finance.websync.institute.akbank;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "//*[@id='CookieConsentModal']";
   static String COOKIE_ACCEPT_PATH = "//vc-button[@id='vcApprove']";
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//*[name()='svg' and contains(@id,'loader')]//ancestor::div[@class='overlay']";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[1];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//*[contains(@class,'alert-danger')]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "DummyExclusion";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:AKBank] ";
      String longName = "AKBANK AG";

      try {
         try {
            String warnDialogText = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'well-warning')]")).getText();
            WebDialogs.warn(
               "Meldung der AKBANK AG:\n(Diese muss manuell im Onlinebanking bestätigt werden)\n\n\n" + warnDialogText, "institutlogo-akbank.png"
            );
            warnDialogText = StringCharUtils.shrinkString(warnDialogText.replace(" x ", ""));
            throw new Exception(warnDialogText);
         } catch (NoSuchElementException noBestSign) {
            setSerchStrings();
            setSerchExclusionStrings();
            SeleniumUtils.checkWebDriverResponse(
               responsePageAsString,
               seleniumWebDriver,
               logIdent,
               longName,
               "institutlogo-akbank.png",
               xpathSearchString,
               xpathSearchStringExclusion
            );
         }
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static boolean checkForBankingApp(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      String getLogMethod = "[waitBankingApp] ";
      String tanArt = "BankingApp";
      String detectAppAuthPath = "//div[contains(.,'den Login in der Banking App')]";
      String detectVerifiPath = "//div[contains(.,'Der Vorgang wird nun validiert')]";
      String detectAbortPath = "//p[contains(.,'Der Vorgang wurde abgebrochen')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:AKBank] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectAppAuthPath)));
            Logger.info("[WebSync:AKBank] " + getLogMethod + "Warte auf Banking-App Freigabe ...");
            WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
            int rounds = 0;
            Thread.sleep(3000L);
            boolean showWaiting = true;
            boolean validating = false;

            while (true) {
               WebElement waiterCheckElement = null;

               try {
                  waiterCheckElement = seleniumWebDriver.findElement(By.xpath(detectAppAuthPath));
                  showWaiting = true;
               } catch (NoSuchElementException noMoreWaiting) {
                  showWaiting = false;
               }

               try {
                  waiterCheckElement = seleniumWebDriver.findElement(By.xpath(detectVerifiPath));
                  validating = true;
               } catch (NoSuchElementException noMoreWaiting) {
                  validating = false;
               }

               try {
                  waiterCheckElement = seleniumWebDriver.findElement(By.xpath(detectAbortPath));
                  isSelfException = true;
                  throw new Exception("Banking-App Authentifizierung: Der Vorgang wurde abgebrochen");
               } catch (NoSuchElementException ignored) {
                  if (showWaiting) {
                     Logger.info("[WebSync:AKBank] " + getLogMethod + "Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                     Thread.sleep(3000L);
                  } else if (validating) {
                     Logger.info("[WebSync:AKBank] " + getLogMethod + "Validierung des Vorgang im gange ...");
                     WebProgressMonitor.log("Validierung des Vorgang im gange ...");
                     SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
                  } else {
                     showWaiting = false;
                     validating = false;
                  }

                  if (++rounds >= 39) {
                     isSelfException = true;
                     throw new Exception(
                        "Banking-App Authentifizierung auch nach 120 Sekunden nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
                     );
                  }

                  try {
                     checkSeleniumResponseHasError(
                        seleniumWebDriver.getPageSource(), seleniumWebDriver
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }

                  if (!showWaiting && !validating) {
                     return true;
                  }
               }
            }
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:AKBank] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
            return false;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         isSelfException = true;
         throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   static boolean checkForMTAN(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForMTAN] ";
      String tanArt = "mobileTAN";
      String detectTANformPath = "//*[contains(@placeholder,'SMS-TAN') or contains(.,'Ihre Tan mit der Referenznummer')]";
      String secTextPath = "//span[contains(.,'Ihre Tan mit der Referenznummer')]";
      String tanInputPath = "//input[@type='password' or contains(@placeholder,'SMS-TAN')]";
      String submitTanPath = "//a[contains(.,'Weiter')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:AKBank] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:AKBank] " + getLogMethod + "tanForm: " + tanForm);
            Logger.info("[WebSync:AKBank] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "tanForm", detectTANformPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")"))
               .getText()
               .trim()
               .replace(" Bitte geben Sie Ihre Tan innerhalb des angezeigten Zeitlimits ein.", "");
            Logger.debug("[WebSync:AKBank] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-akbank.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:AKBank] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:AKBank] " + getLogMethod + "tanInput: " + tanInput);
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
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "submitTan", submitTanPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               String pageAfterTanResponse = seleniumWebDriver.getPageSource();

               try {
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//span[contains(.,'falsches Passwort eingegeben')]"));
                  Logger.debug("[WebSync:AKBank] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn("Fehlermeldung der AKBANK AG:\n\n\nDie eingegebene " + tanArt + " ist falsch.", "institutlogo-akbank.png");
                  retryInput = true;
               } catch (TimeoutException | NoSuchElementException wrongTAN) {
                  retryInput = false;
               }

               try {
                  checkSeleniumResponseHasError(pageAfterTanResponse, seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } while (retryInput);

            return true;
         } catch (TimeoutException noTANauth) {
            Logger.debug(
               "[WebSync:AKBank] " + getLogMethod + "Sicherheitsverfahren '" + tanArt + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
            );
            return false;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
