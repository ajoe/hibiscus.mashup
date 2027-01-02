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
package de.derrichter.finance.websync.institute.americanexpress;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.HTMLUnitUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.Page;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String LOADER_CATCHSTRING = "progress-circle";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[contains(@class,'progress-circle')]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[9];
   protected static String[] xpathSearchStringExclusion = new String[10];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[@id='alertMsg' and text()!='']";
      xpathSearchString[1] = "//span[@id='alertMsg' and text()!='']";
      xpathSearchString[2] = "//div[@id='errormsg' and text()!='']";
      xpathSearchString[3] = "//div[@id='alertMsg']/child::div[text()!='']";
      xpathSearchString[4] = "(//p[@aria-live='polite' and contains(.,'Es tut uns Leid') and contains(.,'nicht verfügbar')])[1]";
      xpathSearchString[5] = "//div[contains(@class,'alert') and not(contains(@class,'alert-neutral')) and not(contains(@class,'marketing')) and not(contains(@class,'css-'))]";
      xpathSearchString[6] = "(//form[@name='sorry_form']//ancestor::table)[2]";
      xpathSearchString[7] = "//div[@role='alert' and not(contains(@aria-live,'assertive'))]";
      xpathSearchString[8] = "(//div[contains(@data-module-name,'login') or @id='LoginComponent']//div[@role='alert']//span)[2]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "erhalten sie Ihre Abrechnung in Papierformat";
      xpathSearchStringExclusion[1] = "Offer";
      xpathSearchStringExclusion[2] = "ExtraPunkte";
      xpathSearchStringExclusion[3] = "Gold empfehlen";
      xpathSearchStringExclusion[4] = "keine Angebote";
      xpathSearchStringExclusion[5] = "in Raten";
      xpathSearchStringExclusion[6] = "kostenlos anmelden";
      xpathSearchStringExclusion[7] = "Zinsen";
      xpathSearchStringExclusion[8] = "tzlichen Links momentan nicht verf";
      xpathSearchStringExclusion[9] = "Entdecken Sie";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:AMEX] ";
      String longName = "American Express";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-americanexpress.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         String errMsg = error.getMessage();
         if (errMsg.contains("title") && errMsg.contains("message")) {
            errMsg = errMsg + "\n\nDieser Fehler bedeuted vermutlich, dass eine Seite nicht geladen werden konnte.\nBitte versuchen Sie es später noch einmal.";
         }

         throw new Exception(errMsg);
      }
   }

   public static void checkHTMLUnitResponseHasError(String pageResponse, Page currentPage) throws Exception {
      String logIdent = "[WebSync:AMEX] ";
      String longName = "American Express";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         HTMLUnitUtils.checkHTMLUnitWebClientResponse(
            pageResponse,
            currentPage,
            logIdent,
            longName,
            "institutlogo-americanexpress.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static boolean checkForBankingApp(
      WebDriver seleniumWebDriver, String isAlternateAuthOption
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      String getLogMethod = "[waitBankingApp] ";
      String tanArt = "BankingApp";
      String detectAppAuthPath = "//*[contains(.,' haben eine Push-Mitteilung an Ihr ')]";
      String detectVerifiPath = "//div[contains(.,'Der Vorgang wird nun validiert')]";
      String detectAbortPath = "//p[contains(.,'Der Vorgang wurde abgebrochen')]";
      String otpChannelSelectMailPath = "//button//h3[contains(.,'E-Mail')]//ancestor::button | (//input[contains(@value,'EMAIL')])[1]";
      String deviceNameInputPath = "//input[@id='device-name-input']";
      String submitDevicePath = "//button[contains(.,'Weiter')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:AMEX] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectAppAuthPath)));
            if (isAlternateAuthOption.equals("true")) {
               WebProgressMonitor.log("2FA - Laut Einstellung: Alternatives Verfahren wird gewählt ...");
               Logger.info("[WebSync:AMEX] " + getLogMethod + "2FA - Laut Einstellung: Alternatives Verfahren wird gewählt ...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "changeMethod",
                  "//button[@id='changeMethod']",
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
               Logger.info("[WebSync:AMEX] " + getLogMethod + "2FA - Option E-Mail wird gewählt ...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "otpChannelSelectMail",
                  otpChannelSelectMailPath,
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
               WebProgressMonitor.log(tanArt + " per E-Mail ist als Verfahren gesetzt ... Beginne Abfrage ...");
            } else {
               Logger.info("[WebSync:AMEX] " + getLogMethod + "Warte auf Banking-App Freigabe ...");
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
                        Logger.info("[WebSync:AMEX] " + getLogMethod + "Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                        Thread.sleep(3000L);
                     } else if (validating) {
                        Logger.info("[WebSync:AMEX] " + getLogMethod + "Validierung des Vorgang im gange ...");
                        WebProgressMonitor.log("Validierung des Vorgang im gange ...");
                        SeleniumUtils.waitForPageLoading(seleniumWebDriver, LOADER_PATH, LOADER_TEXT, true);
                     } else {
                        showWaiting = false;
                        validating = false;
                     }

                     if (++rounds >= 79) {
                        isSelfException = true;
                        throw new Exception(
                           "Banking-App Authentifizierung auch nach 240 Sekunden nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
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
                        boolean saveTrustedDevice = true;

                        try {
                           SeleniumUtils.clickElementHandleErrors(
                              seleniumWebDriver,
                              "saveDeviceAsTrusted",
                              "//input[@id='trustDevice']",
                              LOADER_CATCHSTRING,
                              LOADER_EXCLUSIONS,
                              LOADER_PATH,
                              LOADER_TEXT,
                              true
                           );
                        } catch (Exception error) {
                           Logger.info(
                              "[WebSync:AMEX] " + getLogMethod + "Option zum Merken des Geräts wird wohl nicht angeboten?! Ist wohl schon bekannt..."
                           );
                           WebProgressMonitor.log("Option zum Merken des Geräts wird wohl nicht angeboten?! Ist wohl schon bekannt...");
                           saveTrustedDevice = false;
                        }

                        if (saveTrustedDevice) {
                           WebElement deviceNameInput = seleniumWebDriver.findElement(By.xpath(deviceNameInputPath));
                           Logger.debug("[WebSync:AMEX] " + getLogMethod + "deviceNameInput: " + deviceNameInput);
                           Thread.sleep(1000L);
                           WebElement selectElement = seleniumWebDriver.findElement(By.xpath(submitDevicePath));
                           JavascriptExecutor jsExecutor = (JavascriptExecutor)seleniumWebDriver;
                           jsExecutor.executeScript("window.scrollTo(document.body.scrollHeight,1920)", new Object[0]);
                           jsExecutor.executeScript("arguments[0].scrollIntoView(true);", new Object[]{selectElement});

                           try {
                              SeleniumUtils.clickElementHandleErrors(
                                 seleniumWebDriver,
                                 "submitDeviceName",
                                 submitDevicePath,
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

                           String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

                           try {
                              checkSeleniumResponseHasError(
                                 pageAfter2FLoginResponse, seleniumWebDriver
                              );
                           } catch (Exception error) {
                              isSelfException = true;
                              throw new Exception(error.getMessage());
                           }
                        }
                        break;
                     }
                  }
               }
            }

            return true;
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:AMEX] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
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

   public static WebDriver checkForAuthCode(
      WebDriver seleniumWebDriver, String isAlternateAuthOption
   ) throws Exception {
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      WebDriverWait wait7 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(7L));
      boolean isSelfException = false;
      String tanArt = "authCode";
      String detectTANformPath = "//*[contains(.,'Einmaliger Verifizierungscode')] | //*[contains(.,'Einmaliger Bestätigungscode')]";
      String secTextPath = "//p[contains(.,'Verifizierungscode') or contains(.,'Bestätigungscode')]";
      String tanInputPath = "//input[@id='question-value'] | //input[@id='question-input']";
      String submitTanPath = "//button[contains(.,'Verifizieren')] | //button[contains(.,'Weiter')]";
      String otpChannelSelectMailPath = "//button//h3[contains(.,'E-Mail')]//ancestor::button | (//input[contains(@value,'EMAIL')])[1]";
      String otpChannelInputMailPath = "//form//p[contains(.,'@')]//following::input";
      String otpChannelSelectSMSPath = "//button//h3[contains(.,'SMS')]//ancestor::button | (//input[contains(@value,'SMS')])[1]";
      String otpChannelInputSmsPath = "//form//p[not(contains(.,'@'))]//following::input";
      String saveDeviceAsTrustedPath = "//input[@id='trustDevice']";
      String deviceNameInputPath = "//input[@id='device-name-input']";
      String submitDevicePath = "//button[contains(.,'Weiter')]";
      boolean retryInput = false;
      int retryCount = 0;
      Logger.info("[WebSync:AMEX] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

      try {
         Logger.debug(
            "[WebSync:AMEX] "
               + getLogMethod
               + "Gefundene Abfrage mit xPathExpression des "
               + tanArt
               + "-Verfahren: "
               + wait7.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
         );
         Logger.info("[WebSync:AMEX] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

         try {
            boolean mailAuthSelectVisible = false;

            try {
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "Prüffe ob die Auswahl für 2FA per Mail zur Auswahl steht...");
               seleniumWebDriver.findElement(By.xpath(otpChannelSelectMailPath));
               mailAuthSelectVisible = true;
            } catch (TimeoutException | NoSuchElementException ignored2) {
            }

            boolean mailAuthInputVisible = false;

            try {
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "Prüffe ob der Input für 2FA per Mail angezeigt wird...");
               seleniumWebDriver.findElement(By.xpath(otpChannelInputMailPath));
               mailAuthInputVisible = true;
            } catch (TimeoutException | NoSuchElementException ignored3) {
            }

            boolean smsAuthSelectVisible = false;

            try {
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "Prüffe ob die Auswahl für 2FA per SMS zur Auswahl steht...");
               seleniumWebDriver.findElement(By.xpath(otpChannelSelectSMSPath));
               smsAuthSelectVisible = true;
            } catch (TimeoutException | NoSuchElementException ignored4) {
            }

            boolean smsAuthInputVisible = false;

            try {
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "Prüffe ob der Input für 2FA per Mail angezeigt wird...");
               seleniumWebDriver.findElement(By.xpath(otpChannelInputSmsPath));
               smsAuthInputVisible = true;
            } catch (TimeoutException | NoSuchElementException ignored5) {
            }

            if (isAlternateAuthOption.equals("true") && mailAuthSelectVisible && !mailAuthInputVisible) {
               WebProgressMonitor.log("2FA - Laut Einstellung: Alternatives Verfahren wird gewählt ...");
               Logger.info("[WebSync:AMEX] " + getLogMethod + "2FA - Laut Einstellung: Alternatives Verfahren wird gewählt ...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "changeMethod",
                  "//button[@id='changeMethod']",
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
               Logger.info("[WebSync:AMEX] " + getLogMethod + "2FA - Option E-Mail wird gewählt ...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "otpChannelSelectMail",
                  otpChannelSelectMailPath,
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
               WebProgressMonitor.log(tanArt + " per E-Mail ist als Verfahren gesetzt ... Beginne Abfrage ...");
            } else if (!mailAuthSelectVisible && mailAuthInputVisible) {
               WebProgressMonitor.log(tanArt + " per E-Mail ist als Verfahren gesetzt ... Beginne Abfrage ...");
            } else if (smsAuthSelectVisible && !smsAuthInputVisible) {
               Logger.info("[WebSync:AMEX] " + getLogMethod + "2FA - Option SMS-Text wird gewählt ...");
               WebProgressMonitor.log(tanArt + " per SMS ist als Verfahren gesetzt ... Beginne Abfrage ...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "otpChannelSelectSMS",
                  otpChannelSelectSMSPath,
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
            } else if (!smsAuthSelectVisible && smsAuthInputVisible) {
               WebProgressMonitor.log(tanArt + " per SMS ist als Verfahren gesetzt ... Beginne Abfrage ...");
            }
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            seleniumWebDriver.findElement(By.xpath("(//input[contains(@value,'EMAIL')])[1]"));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "continueButton",
                  "//button[contains(.,'Weiter')]",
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
         } catch (NoSuchElementException noOldSite) {
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "Alte 2FA-Seite nicht erkannt, mache daher ohne Klick auf Button weiter ...");
         }

         try {
            do {
               String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim().replace("Verifizierungsmethode ändern", "");
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-americanexpress.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:AMEX] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.clear();
               tanInput.click();
               tanInput.clear();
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

               Thread.sleep(1000L);

               try {
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  userTanInput = null;
                  retryInput = true;
                  if (++retryCount == 2) {
                     retryInput = false;
                     isSelfException = true;
                     throw new Exception("mTAN zweimal falsch eingegeben (Eingabe erscheint wieder), daher Abbruch bevor Konto gesperrt wird");
                  }
               } catch (TimeoutException noSecondSec) {
                  userTanInput = null;
                  retryInput = false;
               }

               if (!retryInput) {
                  boolean saveTrustedDevice = true;

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "saveDeviceAsTrusted",
                        saveDeviceAsTrustedPath,
                        LOADER_CATCHSTRING,
                        LOADER_EXCLUSIONS,
                        LOADER_PATH,
                        LOADER_TEXT,
                        true
                     );
                  } catch (Exception error) {
                     Logger.info(
                        "[WebSync:AMEX] " + getLogMethod + "Option zum Merken des Geräts wird wohl nicht angeboten?! Ist wohl schon bekannt..."
                     );
                     WebProgressMonitor.log("Option zum Merken des Geräts wird wohl nicht angeboten?! Ist wohl schon bekannt...");
                     saveTrustedDevice = false;
                  }

                  if (saveTrustedDevice) {
                     WebElement deviceNameInput = seleniumWebDriver.findElement(By.xpath(deviceNameInputPath));
                     Logger.debug("[WebSync:AMEX] " + getLogMethod + "deviceNameInput: " + deviceNameInput);
                     Thread.sleep(1000L);
                     selectElement = seleniumWebDriver.findElement(By.xpath(submitDevicePath));
                     jsExecutor = (JavascriptExecutor)seleniumWebDriver;
                     jsExecutor.executeScript("window.scrollTo(document.body.scrollHeight,1920)", new Object[0]);
                     jsExecutor.executeScript("arguments[0].scrollIntoView(true);", new Object[]{selectElement});

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "submitDeviceName",
                           submitDevicePath,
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

                     String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

                     try {
                        checkSeleniumResponseHasError(
                           pageAfter2FLoginResponse, seleniumWebDriver
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(error.getMessage());
                     }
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
            "[WebSync:AMEX] "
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
