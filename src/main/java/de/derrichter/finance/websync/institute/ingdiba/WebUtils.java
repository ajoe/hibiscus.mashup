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
package de.derrichter.finance.websync.institute.ingdiba;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import java.util.List;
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
   static String COOKIE_DETECT_PATH = "ing-cc-manager,[id^=dialogContent-],[class$='button__accept']";
   static String COOKIE_DETECT_PATH2 = "[id^=dialogContent-],[data-tag-name='ing-cc-button']";
   static String COOKIE_ACCEPT_PATH = "*";
   static String LOADER_CATCHSTRING = "DummyLoaderCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[contains(@class,'global-overlays') and contains(@class,'animation-out')]";
   static String LOADER_TEXT = "Bitte warten...";
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[contains(@class,'ERROR')]";
      xpathSearchString[1] = "//small[contains(@class,'error')]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:ING] ";
      String longName = "ING-DiBa AG";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-ingdibasepa.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static boolean checkForBankingApp(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      String getLogMethod = "[waitBankingApp] ";
      String tanArt = "BankingApp";
      String detectAppAuthPath = "//*[contains(.,'Bitte wählen Sie Ihr Gerät') or contains(.,'Ihren Log-in mit der App Banking')]";
      String detectVerifiPath = "//div[contains(.,'Der Vorgang wird nun validiert')]";
      String detectAbortPath = "//p[contains(.,'Der Vorgang wurde abgebrochen')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:ING] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectAppAuthPath)));

            try {
               seleniumWebDriver.findElement(By.xpath("//*[contains(.,'Bitte wählen Sie Ihr Gerät')]"));
               Logger.info("[WebSync:ING] " + getLogMethod + "Mit dem vor-selektiertem Gerät weiter machen...");
               boolean hasPreSelected = false;
               List<WebElement> devices = seleniumWebDriver.findElements(By.xpath("//input[@type='radio']"));

               for (int d = 1; d <= devices.size(); d++) {
                  Logger.debug(
                     "[WebSync:ING] "
                        + getLogMethod
                        + tanArt
                        + "Device #"
                        + d
                        + ": isEnabled: "
                        + devices.get(d - 1).isEnabled()
                        + " | isSelected: "
                        + devices.get(d - 1).isSelected()
                  );
                  if (devices.get(d - 1).isSelected()) {
                     hasPreSelected = true;
                  }
               }

               if (!hasPreSelected) {
                  seleniumWebDriver.findElements(By.xpath("//input[@type='radio']")).get(0).click();
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//button[contains(@name,'next')]",
                     LOADER_CATCHSTRING,
                     LOADER_EXCLUSIONS,
                     LOADER_PATH,
                     LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }
            } catch (NoSuchElementException ignored) {
            }

            Logger.info("[WebSync:ING] " + getLogMethod + "Warte auf Banking-App Freigabe ...");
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
               } catch (NoSuchElementException ignored2) {
                  if (showWaiting) {
                     Logger.info("[WebSync:ING] " + getLogMethod + "Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                     Thread.sleep(3000L);
                  } else if (validating) {
                     Logger.info("[WebSync:ING] " + getLogMethod + "Validierung des Vorgang im gange ...");
                     WebProgressMonitor.log("Validierung des Vorgang im gange ...");
                     SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
                  } else {
                     showWaiting = false;
                     validating = false;
                  }

                  if (++rounds >= 79) {
                     isSelfException = true;
                     throw new Exception("Banking-App Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen");
                  }

                  SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
                  Thread.sleep(2000L);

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
            Logger.debug("[WebSync:ING] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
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
      String detectTANformPath = "//legend[contains(.,'smsTAN')]";
      String secTextPath = "//p[contains(.,'hinterlegte Mobilnummer')]";
      String tanInputPath = "//input[@data-test-id='input-sms']";
      String submitTanPath = "//button[@data-test-id='continue']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:ING] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:ING] " + getLogMethod + "tanForm: " + tanForm);
            Logger.debug("[WebSync:ING] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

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
            Logger.debug("[WebSync:ING] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-ingdibasepa.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:ING] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:ING] " + getLogMethod + "tanInput: " + tanInput);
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
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//*[contains(.,'Ihre smsTAN ist falsch')]"));
                  Logger.debug("[WebSync:ING] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn("Fehlermeldung der ING-DiBa AG:\n\n\nDie eingegebene " + tanArt + " ist falsch.", "institutlogo-ingdibasepa.png");
                  retryInput = true;
               } catch (TimeoutException | NoSuchElementException wrongTAN) {
                  retryInput = false;
               }

               if (!retryInput) {
                  try {
                     checkSeleniumResponseHasError(pageAfterTanResponse, seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            } while (retryInput);

            return true;
         } catch (TimeoutException noTANauth) {
            Logger.debug(
               "[WebSync:ING] " + getLogMethod + "Sicherheitsverfahren '" + tanArt + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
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
