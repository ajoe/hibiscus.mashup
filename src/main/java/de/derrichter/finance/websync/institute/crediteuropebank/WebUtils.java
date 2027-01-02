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
package de.derrichter.finance.websync.institute.crediteuropebank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.willuhn.jameica.system.OperationCanceledException;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.time.Duration;
import javax.xml.bind.DatatypeConverter;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "#usercentrics-root,div[data-testid='uc-default-banner']";
   static String COOKIE_ACCEPT_PATH = "button[data-testid='uc-save-button']";
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//*[contains(@class,'spin_animation') or contains(@src,'loading')]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[1];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//label[@id='error-content-label']";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "DummyExclusion";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:CreditEuropeBank] ";
      String longName = "Credit Europe Bank N.V.";

      try {
         try {
            String warnDialogText = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'well-warning')]")).getText();
            WebDialogs.warn(
               "Meldung der Credit Europe Bank N.V.:\n(Diese muss manuell im Onlinebanking bestätigt werden)\n\n\n" + warnDialogText,
               "institutlogo-crediteuropebank.png"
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
               "institutlogo-crediteuropebank.png",
               xpathSearchString,
               xpathSearchStringExclusion
            );
         }
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static boolean checkForCapcha(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForCapcha] ";
      String tanArt = "Captcha-Code";
      String detectTANformPath = "//*[@id='captcha' or @name='captcha']";
      String secTextPath = "//label[contains(@class,'proto') and contains(@class,'genericLabel')]";
      String captchaPath = "//img[contains(@src,'data:image/jpeg')]";
      String tanInputPath = "//*[@id='captcha' or @name='captcha']";
      String submiCaptchaPath = "//*[@id='captcha-approve-button']";
      String checkWrongCaptchaPath = "//*[contains(.,'Der eingegebene Code ist leider nicht korrekt')]";
      String confirmWrongCaptchaPath = "//*[@id='modal-forward-button']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "tanForm: " + tanForm);
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")"))
               .getText()
               .trim()
               .replace(" Bitte geben Sie den Code innerhalb des angezeigten Zeitlimits ein.", "");
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userCaptchaInput;

               try {
                  String captchaImageObject = seleniumWebDriver.findElement(By.xpath(captchaPath)).getAttribute("src");
                  Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "CaptchaImageObject: " + captchaImageObject);
                  String base64Image = captchaImageObject.split(",")[1];
                  byte[] imageBytes = DatatypeConverter.parseBase64Binary(base64Image);
                  InputStream captchaImageResponse = new ByteArrayInputStream(imageBytes);
                  Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "CaptchaImageResponse: " + captchaImageResponse);
                  userCaptchaInput = WebDialogs.askCaptcha(captchaImageResponse, "institutlogo-crediteuropebank.png");
               } catch (OperationCanceledException error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der Captcha-Antwort durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:CreditEuropeBank] " + getLogMethod + "DialogCaptcha fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("DialogCaptcha fehlerhaft: " + error.getMessage());
               } catch (Exception error) {
                  throw new Exception(
                     "Fehler bei der Captcha-Abfrage oder Abbruch durch Benutzer (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               WebElement captchaInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "tanInput: " + captchaInput);
               captchaInput.sendKeys(new CharSequence[]{userCaptchaInput});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitCaptcha",
                     submiCaptchaPath,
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

               String pageAfterTanResponse = seleniumWebDriver.getPageSource();

               try {
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath(checkWrongCaptchaPath));
                  Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn(
                     "Fehlermeldung der Credit Europe Bank N.V.:\n\n\nDer eingegebene " + tanArt + " ist falsch.",
                     "institutlogo-crediteuropebank.png"
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "confirmWrongCaptcha",
                        confirmWrongCaptchaPath,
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
               "[WebSync:CreditEuropeBank] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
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

   static boolean checkForBankingApp(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      String getLogMethod = "[waitBankingApp] ";
      String tanArt = "BankingApp";
      String detectAppAuthPath = "//div[contains(.,'den Login in der Banking App')]";
      String detectVerifiPath = "//div[contains(.,'Der Vorgang wird nun validiert')]";
      String detectAbortPath = "//p[contains(.,'Der Vorgang wurde abgebrochen')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectAppAuthPath)));
            Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Warte auf Banking-App Freigabe ...");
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
                     Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                     Thread.sleep(3000L);
                  } else if (validating) {
                     Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Validierung des Vorgang im gange ...");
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
            Logger.debug(
               "[WebSync:CreditEuropeBank] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ..."
            );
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

   static boolean checkForSecCode(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForMTAN] ";
      String authArt = "secureCode";
      String detectSecCodeFormPath = "//*[@id='code']";
      String secTextPath = "//label[contains(@class,'proto') and contains(@class,'genericBody')]";
      String codeInputPath = "//*[@id='code']";
      String submitCodePath = "//*[@id='panel-action-button-next']";
      String checkWrongCodePath = "//*[contains(.,'Der Sicherheitscode ist ung')]";
      String confirmWrongCodePath = "//*[@id='modal-forward-button']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Prüfen auf " + authArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectSecCodeFormPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectSecCodeFormPath));
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "tanForm: " + tanForm);
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + authArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "secCodeForm",
                  detectSecCodeFormPath,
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
               .replace(" Bitte geben Sie den Code innerhalb des angezeigten Zeitlimits ein.", "");
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askSecCode(authArt, secText, 5, 5, "institutlogo-crediteuropebank.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + authArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error(
                     "[WebSync:CreditEuropeBank] " + getLogMethod + "SecCodeAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error)
                  );
                  throw new Exception("SecCodeAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(codeInputPath));
               Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "submitCode", submitCodePath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               String pageAfterTanResponse = seleniumWebDriver.getPageSource();

               try {
                  WebElement checkWrongCode = seleniumWebDriver.findElement(By.xpath(checkWrongCodePath));
                  Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "checkWrongTAN: " + checkWrongCode);
                  WebDialogs.warn(
                     "Fehlermeldung der Credit Europe Bank N.V.:\n\n\nDie eingegebene " + authArt + " ist falsch.",
                     "institutlogo-crediteuropebank.png"
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "confirmWrongCaptcha",
                        confirmWrongCodePath,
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
               "[WebSync:CreditEuropeBank] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + authArt
                  + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
            );
            return false;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(authArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
