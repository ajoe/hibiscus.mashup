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
package de.derrichter.finance.websync.institute.paypal;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlRadioButtonInput;
import org.htmlunit.html.HtmlSelect;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "//div[contains(@id,'CookieBanner') and not(contains(@style,'none'))]";
   static String COOKIE_ACCEPT_PATH = "//button[@id='acceptAllButton']";
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[(contains(@class,'transitioning spinner')) and not(contains(@style,'none')) and not(@aria-busy='true')] | //p[contains(.,'Lädt...') and not(contains(@class,'hide'))]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[1];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//p[contains(@class,'notification-critical') and not(contains(@style,'none')) and not(contains(@class,'hide'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "DummySearchStringExclusion";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:PayPal] ";
      String longName = "PayPal Pte. Ltd.";

      try {
         try {
            String warnDialogText = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'well-warning')]")).getText();
            WebDialogs.warn(
               "Meldung der PayPal Pte. Ltd.:\n(Diese muss manuell im Onlinebanking bestätigt werden)\n\n\n" + warnDialogText,
               "institutlogo-paypal.png"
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
               "institutlogo-paypal.png",
               xpathSearchString,
               xpathSearchStringExclusion
            );
         }
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static WebDriver callLoginURLpeformUsername(
      WebDriver seleniumWebDriver,
      String responseLogin,
      String responsePassword
   ) throws Exception {
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkIdentRequest] ";
      boolean isSelfException = false;

      try {
         Logger.info(
            "[WebSync:PayPal] "
               + getLogMethod
               + "PayPal"
               + "-Login aufrufen ... (GET "
               + "https://www.paypal.com/signin?country.x=DE&locale.x=de_DE&langTgl=de"
               + ")"
         );

         try {
            seleniumWebDriver.get("https://www.paypal.com/signin?country.x=DE&locale.x=de_DE&langTgl=de");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         Thread.sleep(2000L);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:PayPal] ",
            "PayPal Pte. Ltd.",
            "institutlogo-paypal.png",
            COOKIE_DETECT_PATH,
            COOKIE_ACCEPT_PATH,
            LOADER_CATCHSTRING,
            LOADER_EXCLUSIONS,
            LOADER_PATH,
            LOADER_TEXT
         );

         try {
            wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("email")));
            WebElement inputUsername = seleniumWebDriver.findElement(By.id("email"));
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "inputUsername: " + inputUsername);
            inputUsername.click();
            inputUsername.clear();
            inputUsername.sendKeys(new CharSequence[]{responseLogin});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            return seleniumWebDriver;
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("LoginForm-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static WebDriver peformUsernameAndLogin(
      WebDriver seleniumWebDriver,
      String responseLogin,
      String responsePassword
   ) throws Exception {
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkIdentRequest] ";
      boolean isSelfException = false;

      try {
         try {
            try {
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[@id='splitPasswordSection' and not(contains(@class,'hide'))]")));
            } catch (TimeoutException noPassword) {
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//button[@id='btnNext']",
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
            }

            wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("password")));
            WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "inputPassword: " + inputPasswd);
            inputPasswd.click();
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitContinue",
               "//button[@id='btnLogin']",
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

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
            return seleniumWebDriver;
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("LoginForm-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static boolean checkAndPeformReCaptcha(
      WebDriver seleniumWebDriver,
      String responseLogin,
      String responsePassword
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkCaptchaRequest] ";
      String tanArt = "reCaptcha-Request";
      String detectCaptchaPath = "//iframe[contains(@name,'captcha')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Prüfen auf Captcha-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectCaptchaPath)));
            Logger.info("[WebSync:PayPal] " + getLogMethod + "reCaptcha-Abfrage erkannt, versuche dieses automatisch zu handeln...");
            WebProgressMonitor.log("reCaptcha-Abfrage erkannt, versuche dieses automatisch zu handeln...");
            return false;
         } catch (TimeoutException noCaptcha) {
            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " gestartet ... untersuche Abfrage ...");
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

   static boolean checkOtherCaptchaRequest(
      WebDriver seleniumWebDriver,
      String responseLogin,
      String responsePassword
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkCaptchaRequest] ";
      String tanArt = "Captcha-Request";
      String detectCaptchaPath = "//div[contains(@id,'captcha-standalone') or contains(@id,'signinCaptcha')] | //iframe[contains(@name,'captcha')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Prüfen auf Captcha-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectCaptchaPath)));
            Logger.info("[WebSync:PayPal] " + getLogMethod + "Captcha-Abfrage erkannt, der Login dauert daher etwas...");
            WebProgressMonitor.log("Captcha-Abfrage erkannt, der Login dauert daher etwas...");
            return false;
         } catch (TimeoutException noCaptcha) {
            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " gestartet ... untersuche Abfrage ...");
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

   static WebDriver checkIdentRequest(
      WebDriver seleniumWebDriver,
      String responseLogin,
      String responsePassword
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkIdentRequest] ";
      String tanArt = "Ident-Request";
      String detectCaptchaPath = "//div[contains(@id,'captcha-standalone') or contains(@id,'signinCaptcha')] | //iframe[contains(@name,'captcha')]";
      String detectSelectOptionsPath = "//div[contains(@class,'challengesForm')]";
      String selectSMSPath = "//input[@id='sms-challenge-option']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Prüfen auf Captcha-Verfahren der Zwei-Faktor-Authentifizierung ...");
         boolean isCaptcha = true;

         do {
            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectCaptchaPath)));
               Logger.info("[WebSync:PayPal] " + getLogMethod + "Captcha-Abfrage erkannt, starte Login daher neu...");
               WebProgressMonitor.log("Captcha-Abfrage erkannt, starte Login daher neu...");
               callLoginURLpeformUsername(seleniumWebDriver, responseLogin, responsePassword);
            } catch (TimeoutException noCaptcha) {
               Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " gestartet ... untersuche Abfrage ...");
               isCaptcha = false;
            }
         } while (isCaptcha);

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectSelectOptionsPath)));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "selectSMS", selectSMSPath, LOADER_CATCHSTRING, LOADER_EXCLUSIONS, LOADER_PATH, LOADER_TEXT, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitContinue",
                  "//button[contains(@class,'challenge-submit-button')]",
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

            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " gestartet ... untersuche Abfrage ...");
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static WebDriver checkForMTAN(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForMTAN] ";
      String tanArt = "mobileTAN";
      String detectTANformPath = "//div[contains(@class,'smsChallenge')]";
      String secTextPath = "//div[contains(@class,'smsChallenge')]";
      String tanInputPath = "//input[contains(@id,'answer')]";
      String submitTanPath = "//button[@id='securityCodeSubmit']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "tanForm: " + tanForm);
            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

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

            String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")")).getText().trim();
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-paypal.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:PayPal] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:PayPal] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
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
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'input-hint--error')]"));
                  Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn("Fehlermeldung der PayPal Pte. Ltd.:\n\n\nDie eingegebene " + tanArt + " ist falsch.", "institutlogo-paypal.png");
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
         } catch (TimeoutException noTANauth) {
            Logger.debug(
               "[WebSync:PayPal] " + getLogMethod + "Sicherheitsverfahren '" + tanArt + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
            );
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static WebDriver checkForBankingApp(WebDriver seleniumWebDriver) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[waitBankingApp] ";
      String tanArt = "BankingApp";
      String detectAppAuthPath = "//div[contains(.,'den Login in der Fidor Smart Banking App')]";
      String detectVerifiPath = "//div[contains(.,'Der Vorgang wird nun validiert')]";
      String detectAbortPath = "//p[contains(.,'Der Vorgang wurde abgebrochen')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectAppAuthPath)));
            Logger.info("[WebSync:PayPal] " + getLogMethod + "Warte auf Banking-App Freigabe ...");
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
               } catch (NoSuchElementException noBestSign) {
                  showWaiting = false;
               }

               try {
                  waiterCheckElement = seleniumWebDriver.findElement(By.xpath(detectVerifiPath));
                  validating = true;
               } catch (NoSuchElementException noBestSign) {
                  validating = false;
               }

               try {
                  waiterCheckElement = seleniumWebDriver.findElement(By.xpath(detectAbortPath));
                  isSelfException = true;
                  throw new Exception("Banking-App Authentifizierung: Der Vorgang wurde abgebrochen");
               } catch (NoSuchElementException ignored) {
                  if (showWaiting) {
                     Logger.info("[WebSync:PayPal] " + getLogMethod + "Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                     Thread.sleep(3000L);
                  } else if (validating) {
                     Logger.info("[WebSync:PayPal] " + getLogMethod + "Validierung des Vorgang im gange ...");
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
                     break;
                  }
               }
            }
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:PayPal] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         isSelfException = true;
         throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String checkResponse(
      String responseContentAsString, Page responsePage
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String errorResponse = null;
         String errorMessage = null;
         if (responseContentAsString.contains("Fehlermeldung")) {
            errorResponse = responsePage.getWebResponse().getContentAsString();
            errorMessage = formErrorMessage(errorResponse);
            if (errorMessage.indexOf("bereits einen entsprechenden Kontoauszug angefordert") != -1) {
               errorMessage = '"'
                  + errorMessage
                  + '"'
                  + "\n\n\nDies bedeuted nun aber auch dass Sie Ihre Umsätze nicht mit der klassischen Methode abrufen können.\nHierfür müssen Sie in Ihrem Hibiscus-Konto Ihre API-Anmeldedaten einstellen und somit\ndie API-Schnittstelle von PayPal verwenden. Dies kann auch technisch emfohlen werden.\n\nWeiterführende Informationen finden Sie in der FAQ/Hilfe auf der Projekt-Homepage\n\n";
            }

            WebDialogs.error("Fehlermeldung der PayPal Pte. Ltd.:\n\n\n" + errorMessage, "institutlogo-paypal.png");
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         } else if (responseContentAsString.contains("wurden automatisch vom System abgemeldet")) {
            isSelfException = true;
            throw new Exception("Die Online Banking Sitzung ist abgelaufen. Bitte melden Sie sich erneut an.");
         } else {
            return null;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String formErrorMessage(String contentStringToParse) throws Exception {
      String getLogMethod = "[formErrorMessage] ";

      try {
         int errorTextIDXStart = 0;
         int errorTextIDXend = 0;
         errorTextIDXStart = contentStringToParse.indexOf("Fehlermeldung") + 13;
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
         errorTextIDXend = contentStringToParse.indexOf("</p>", errorTextIDXStart);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "ErrorTextIDXend: " + errorTextIDXend);
         String ErrorText = contentStringToParse.substring(errorTextIDXStart, errorTextIDXend);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "ErrorText (unformatiert): " + ErrorText);
         String formErrorText = ErrorText.replaceAll("<br/> ", "\n");
         formErrorText = formErrorText.replaceAll("<br/ > ", "\n");
         formErrorText = formErrorText.replaceAll("<br> ", "\n");
         formErrorText = formErrorText.replaceAll("\t", "");
         formErrorText = formErrorText.replaceAll("<BR>", "\n");
         formErrorText = formErrorText.replace(
            "die folgenden Tipps zur Fehlerbehebung", "die Tipps zur Fehlerbehebung unter der PayPal-Homepage\noder warten Sie zwei Stunden"
         );
         formErrorText = TextUmwandlung.unescapeHtml4(formErrorText);
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = StringCharUtils.shrinkWhitespaces(formErrorText);
         formErrorText = formErrorText.trim();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String checkCodecSetCodecHtmlUnit(
      WebClient syncWebClient
   ) throws Exception {
      String getLogMethod = "[checkCodecSetCodec] ";
      boolean isSelfException = false;
      Logger.info("[WebSync:PayPal] " + getLogMethod + "Sracheinstellungen und Kodierung des PayPal-Accounts werden geprüft ...");
      WebProgressMonitor.log("Sracheinstellungen und Kodierung des PayPal-Accounts werden geprüft ...");

      try {
         String adr = "https://www.paypal.com/cgi-bin/customerprofileweb?cmd=%5fprofile%2dlanguage%2dencoding";
         Logger.info("[WebSync:PayPal] " + getLogMethod + "Sracheinstellungen des PayPal-Accounts anzeigen ... (GET " + adr + ")");
         int versuche = 0;

         HtmlPage langPage;
         String langPageResponse;
         do {
            try {
               langPage = (HtmlPage)syncWebClient.getPage(adr);
               Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: langpage: " + langPage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            langPageResponse = langPage.getWebResponse().getContentAsString();

            try {
               checkResponse(langPageResponse, langPage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            if (++versuche > 1) {
               Logger.warn(
                  "[WebSync:PayPal] Erneuter Versuch die Sracheinstellungen aufzurufen, da falscher Response, dies war Versuch Nr.: " + versuche
               );
            }

            if (versuche == 15) {
               isSelfException = true;
               throw new Exception(
                  "Sracheinstellungen kann auch nach 15 Versuchen nicht abgerufen werden (Meldung: The requested URL /de/cgi-bin/webscr was not found on this server)"
               );
            }
         } while (langPageResponse.contains("webscr was not found on this server"));

         HtmlInput optionButton = (HtmlInput)langPage.getElementByName("options.x");
         Logger.info("[WebSync:PayPal] " + getLogMethod + "Codierung des PayPal-Accounts anzeigen ... (Click " + optionButton + ")");
         versuche = 0;

         HtmlPage codepage;
         String codepageResponse;
         do {
            try {
               codepage = (HtmlPage)optionButton.click();
               Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: codepage: " + codepage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            codepageResponse = codepage.getWebResponse().getContentAsString();

            try {
               checkResponse(codepageResponse, codepage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            if (++versuche > 1) {
               Logger.warn("[WebSync:PayPal] Erneuter Versuch die Codierung aufzurufen, da falscher Response, dies war Versuch Nr.: " + versuche);
            }

            if (versuche == 15) {
               isSelfException = true;
               throw new Exception(
                  "Codierung kann auch nach 15 Versuchen nicht abgerufen werden (Meldung: The requested URL /de/cgi-bin/webscr was not found on this server)"
               );
            }
         } while (codepageResponse.contains("webscr was not found on this server"));

         String inputCodepage = ((HtmlSelect)codepage.getElementByName("input_encoding")).getSelectedOptions().get(0).asNormalizedText();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: inputCodepage: " + inputCodepage);
         boolean outputCodepageOther = ((HtmlRadioButtonInput)codepage.getFirstByXPath("//input[@value='no']")).isChecked();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: outputCodepageOther (is checked): " + outputCodepageOther);
         String outputCodepage = ((HtmlSelect)codepage.getElementByName("output_encoding")).getSelectedOptions().get(0).asNormalizedText();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: outputCodepage: " + outputCodepage);
         if ((inputCodepage.equals("ISO-8859-15") || inputCodepage.equals("UTF-8") || inputCodepage.equals("windows-1252"))
            && (outputCodepage.equals("ISO-8859-15") || outputCodepage.equals("UTF-8") || outputCodepage.equals("windows-1252"))) {
            return outputCodepage;
         }

         if (!inputCodepage.equals("ISO-8859-15")
            && !inputCodepage.equals("UTF-8")
            && !inputCodepage.equals("windows-1252")
            && (outputCodepage.equals("ISO-8859-15") || outputCodepage.equals("UTF-8") || outputCodepage.equals("windows-1252"))
            && outputCodepageOther) {
            return outputCodepage;
         }

         if (!outputCodepage.equals("ISO-8859-15") && !outputCodepage.equals("UTF-8") && !outputCodepage.equals("windows-1252")) {
            ((HtmlRadioButtonInput)codepage.getFirstByXPath("//input[@value='no']")).setChecked(true);
            ((HtmlSelect)codepage.getElementByName("output_encoding")).getOptionByValue("windows-1252").setSelected(true);
            DomElement submitButton = codepage.getElementByName("submit.x");
            Logger.info("[WebSync:PayPal] " + getLogMethod + "Codierung des PayPal-Accounts für Ausgaben ändern ... (Click " + submitButton + ")");

            try {
               codepage = (HtmlPage)submitButton.click();
               Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: codepage: " + codepage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            codepageResponse = codepage.getWebResponse().getContentAsString();

            try {
               checkResponse(codepageResponse, codepage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            outputCodepage = "windows-1252";
            WebDialogs.notify(
               "\nDer Zeichensatz für Daten die PayPal an Sie sendet\n(z. B. sofortige Zahlungsbestätigungen, herunterladbare Kontoauszüge, E-Mails)\nwurde in Ihrem PayPal-Konto auf 'windows-1252' umgestellt.\n\nDie Codierungsmethode die Sie womöglich auf Ihrer Website verwenden\nwurde hierbei auf '"
                  + inputCodepage
                  + "' belassen.\n\nSie können diesen Zeichensatz auf 'ISO-8859-15', 'UTF-8' oder 'windows-1252' einstellen\num alle notwendigen Zeichen für dieses Plugin oder andere Software zu unterstützen.\n\nBitte beachten Sie hierzu den Artikel der Version 2.1.4 auf der Projekt-Homepage,\nda es hier nun zu Umsatzdopplern kommen kann.\n\n"
            );
         }

         return outputCodepage;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String checkCodecSetCodec(
      WebDriver seleniumWebDriver
   ) throws Exception {
      String getLogMethod = "[checkCodecSetCodec] ";
      boolean isSelfException = false;
      Logger.info("[WebSync:PayPal] " + getLogMethod + "Sracheinstellungen und Kodierung des PayPal-Accounts werden geprüft ...");
      WebProgressMonitor.log("Sracheinstellungen und Kodierung des PayPal-Accounts werden geprüft ...");

      try {
         Logger.info(
            "[WebSync:PayPal] "
               + getLogMethod
               + "Sracheinstellungen des PayPal-Accounts anzeigen ... (GET "
               + "https://www.paypal.com/cgi-bin/customerprofileweb?cmd=%5fprofile%2dlanguage%2dencoding"
               + ")"
         );
         int rounds = 0;

         String codecPageResponse;
         do {
            try {
               seleniumWebDriver.get("https://www.paypal.com/cgi-bin/customerprofileweb?cmd=%5fprofile%2dlanguage%2dencoding");
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               Logger.debug(
                  "[WebSync:PayPal] " + getLogMethod + "codecpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            codecPageResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(codecPageResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
            }

            if (++rounds > 1) {
               Logger.warn(
                  "[WebSync:PayPal] Erneuter Versuch die Sracheinstellungen aufzurufen, da falscher Response, dies war Versuch Nr.: " + rounds
               );
            }

            if (rounds == 15) {
               isSelfException = true;
               throw new Exception(
                  "Sracheinstellungen kann auch nach 15 Versuchen nicht abgerufen werden (Meldung: The requested URL /de/cgi-bin/webscr was not found on this server)"
               );
            }
         } while (codecPageResponse.contains("webscr was not found on this server"));

         Logger.info("[WebSync:PayPal] " + getLogMethod + "Codierung des PayPal-Accounts anzeigen ... ");
         rounds = 0;

         do {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "optionsButton",
                  "//input[@name='options.x']",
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

            codecPageResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(codecPageResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
            }

            if (++rounds > 1) {
               Logger.warn("[WebSync:PayPal] Erneuter Versuch die Codierung aufzurufen, da falscher Response, dies war Versuch Nr.: " + rounds);
            }

            if (rounds == 15) {
               isSelfException = true;
               throw new Exception(
                  "Codierung kann auch nach 15 Versuchen nicht abgerufen werden (Meldung: The requested URL /de/cgi-bin/webscr was not found on this server)"
               );
            }
         } while (codecPageResponse.contains("webscr was not found on this server"));

         Select inputCodepageSelect = new Select(seleniumWebDriver.findElement(By.name("input_encoding")));
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "accountSelect: " + inputCodepageSelect);
         String inputCodepage = inputCodepageSelect.getFirstSelectedOption().getText();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "inputCodepage: " + inputCodepage);
         boolean outputCodepageOther = seleniumWebDriver.findElement(By.xpath("//input[@value='no']")).isSelected();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "checkCodecSetCodec: outputCodepageOther (is checked): " + outputCodepageOther);
         Select outputCodepageSelect = new Select(seleniumWebDriver.findElement(By.name("output_encoding")));
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "accountSelect: " + outputCodepageSelect);
         String outputCodepage = outputCodepageSelect.getFirstSelectedOption().getText();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "outputCodepage: " + outputCodepage);
         if ((inputCodepage.equals("ISO-8859-15") || inputCodepage.equals("UTF-8") || inputCodepage.equals("windows-1252"))
            && (outputCodepage.equals("ISO-8859-15") || outputCodepage.equals("UTF-8") || outputCodepage.equals("windows-1252"))) {
            return outputCodepage;
         }

         if (!inputCodepage.equals("ISO-8859-15")
            && !inputCodepage.equals("UTF-8")
            && !inputCodepage.equals("windows-1252")
            && (outputCodepage.equals("ISO-8859-15") || outputCodepage.equals("UTF-8") || outputCodepage.equals("windows-1252"))
            && outputCodepageOther) {
            return outputCodepage;
         }

         if (!outputCodepage.equals("ISO-8859-15") && !outputCodepage.equals("UTF-8") && !outputCodepage.equals("windows-1252")) {
            seleniumWebDriver.findElement(By.xpath("//input[@value='no']")).click();
            new Select(seleniumWebDriver.findElement(By.name("output_encoding"))).selectByValue("windows-1252");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "saveButton",
                  "//input[@name='submit.x']",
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

            codecPageResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(codecPageResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
            }

            outputCodepage = "windows-1252";
            WebDialogs.notify(
               "\nDer Zeichensatz für Daten die PayPal an Sie sendet\n(z. B. sofortige Zahlungsbestätigungen, herunterladbare Kontoauszüge, E-Mails)\nwurde in Ihrem PayPal-Konto auf 'windows-1252' umgestellt.\n\nDie Codierungsmethode die Sie womöglich auf Ihrer Website verwenden\nwurde hierbei auf '"
                  + inputCodepage
                  + "' belassen.\n\nSie können diesen Zeichensatz auf 'ISO-8859-15', 'UTF-8' oder 'windows-1252' einstellen\num alle notwendigen Zeichen für dieses Plugin oder andere Software zu unterstützen.\n\nBitte beachten Sie hierzu den Artikel der Version 2.1.4 auf der Projekt-Homepage,\nda es hier nun zu Umsatzdopplern kommen kann.\n\n"
            );
         }

         return outputCodepage;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static int getPosInCSV(String spalte, String[] header) throws Exception {
      String getLogMethod = "[getPosInCSV] ";
      Logger.debug("[WebSync:PayPal] " + getLogMethod + "Suche nach Spalte '" + spalte + "' im Header: " + ArrayUtils.toString(header));
      if (spalte.equals("Notiz")) {
         spalte = "Hinweis";
      }

      for (int i = 0; i < header.length; i++) {
         if (header[i].toString().trim().contains(spalte)) {
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "Die Spalte '" + spalte + "' ist an Position '" + i + "' des Header");
            return i;
         }
      }

      if (!spalte.equals("Notiz") && !spalte.equals("Hinweis")) {
         throw new Exception("Keine Spalte '" + spalte + "' im Header des Kontoauszug gefunden");
      } else {
         return -1;
      }
   }
}
