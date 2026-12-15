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
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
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
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "#usercentrics-root,#uc-center-container";
   static String COOKIE_ACCEPT_PATH = "button[data-testid='uc-accept-all-button']";
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//*[contains(.,'c-spinner')]";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[3];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[@role='alert']//*[text()!=''][not(self::span)]";
      xpathSearchString[1] = "//div[contains(@class,'c-modal--alert')]//*[text()!='']";
      xpathSearchString[2] = "(//div[@role='dialog' and contains(.,'aufgrund von Systemarbeiten') and not(contains(@style,'display: none;')) and not(contains(@style,'display:none;'))])[last()]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   protected static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:Postbank] ";
      String longName = "Postbank AG";
      String logoPath = "institutlogo-postbankcreditcard.png";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            logoPath,
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   protected static void authBestSign(
      WebDriver seleniumWebDriver, boolean authManual
   ) throws Exception {
      String logIdent = "[WebSync:Postbank] ";
      boolean isSelfException = false;

      try {
         if (authManual) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitBestSign",
                  "//section[@id='container_bestSign']//button[text()='Freigeben']",
                  LOADER_CATCHSTRING,
                  LOADER_EXCLUSIONS,
                  LOADER_PATH,
                  LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         }

         WebElement waiterCheck = null;
         WebProgressMonitor.log("Warte auf BestSign-Freigabe ...");
         int rounds = 0;
         Thread.sleep(3000L);
         boolean waitBestSign = true;
         String checkContentPath = "//db-banking-2fa-panel[contains(.,'Freigabe mit Ihrem BestSign') or (contains(.,'geben Sie den Auftrag frei') and contains(.,'BestSign'))] | //span[contains(.,'BestSign')] | //div[contains(.,'Ihrer BestSign App')]";

         do {
            if (!authManual) {
               try {
                  Logger.debug(logIdent + "xpathCheck: 'Warte auf BestSign Freigabe' ..." + checkContentPath);
                  waiterCheck = seleniumWebDriver.findElement(By.xpath(checkContentPath));
               } catch (TimeoutException | NoSuchElementException noBestSign) {
                  Logger.debug(logIdent + "OK. Nicht gefunden, BestSign wohl abgeschlossen");
                  waitBestSign = false;
               }
            } else {
               try {
                  Logger.debug(logIdent + "{authManual} bestsignCheck (findElement): " + checkContentPath);
                  waiterCheck = seleniumWebDriver.findElement(By.xpath(checkContentPath));
               } catch (TimeoutException | NoSuchElementException noBestSign) {
                  Logger.debug(logIdent + "{authManual} OK. Nicht gefunden, BestSign wohl abgeschlossen");
                  waitBestSign = false;
               }

               if (waitBestSign) {
                  Boolean staleElement = true;

                  while (staleElement) {
                     try {
                        Logger.trace(logIdent + "{authManual} buttonCheck (outerHTML): " + waiterCheck.getAttribute("outerHTML"));
                        staleElement = false;
                     } catch (StaleElementReferenceException ex) {
                        try {
                           Logger.debug(
                              logIdent
                                 + "{authManual} buttonCheck (get outerHTML) -> StaleElementReferenceException; Daher nun nochmals buttonCheck (findElement): "
                                 + checkContentPath
                           );
                           waiterCheck = seleniumWebDriver.findElement(By.xpath(checkContentPath));
                        } catch (TimeoutException | NoSuchElementException notFounderr) {
                           Logger.debug(logIdent + "{authManual} OK. Nicht gefunden, BestSign wohl abgeschlossen");
                           waitBestSign = false;
                        }

                        staleElement = true;
                     }
                  }

                  staleElement = true;

                  while (staleElement) {
                     try {
                        if (!waiterCheck.getAttribute("outerHTML").contains("c-spinner")) {
                           Logger.debug(
                              logIdent
                                 + "{authManual} buttonCheck (get outerHTML contains 'c-spinner') nicht zutreffend, BestSign wohl abgeschlossen, beende BestSign..."
                           );
                           waitBestSign = false;
                        }

                        staleElement = false;
                     } catch (StaleElementReferenceException e) {
                        try {
                           Logger.debug(
                              logIdent
                                 + "{authManual} buttonCheck (get outerHTML) -> StaleElementReferenceException; Daher nun nochmals buttonCheck (findElement): "
                                 + checkContentPath
                           );
                           waiterCheck = seleniumWebDriver.findElement(By.xpath(checkContentPath));
                        } catch (TimeoutException | NoSuchElementException notFounderr) {
                           Logger.debug(logIdent + "{authManual} OK. Nicht gefunden, BestSign wohl abgeschlossen");
                           waitBestSign = false;
                        }

                        staleElement = true;
                     }
                  }
               }
            }

            if (waitBestSign) {
               Logger.info(logIdent + "Warte weiter auf BestSign-Freigabe (weitere 3 Sekunden) ...");
               Thread.sleep(3000L);
               rounds++;
            }

            if (rounds >= 60) {
               isSelfException = true;
               throw new Exception("BestSign-Authentifizierung auch nach 3 Minuten nicht abgeschlossen. Warten auf BestSign-Freigabe abgebrochen");
            }
         } while (waitBestSign);
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Warten auf BestSign-Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   protected static void authChipTAN(
      WebDriver seleniumWebDriver, boolean authManual
   ) throws Exception {
      String getLogMethod = "[authChipTAN] ";
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      String loaderCatchString = "DummyCatchString";
      String loaderExclusion = "DummyLoaderExclution";
      String loaderPath = "//*[contains(.,'c-spinner')]";
      String loaderText = "DummyLoaderText";
      String submitButtonPath = "(//section[@id='container_chipTan']//button)[last()]";
      String submitButtonPath2 = "(//section[@id='container_chipTan']//button)[last()-1]";
      boolean isSelfException = false;

      try {
         if (authManual) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "requestChipTan", submitButtonPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               waitButtonLoader(seleniumWebDriver, submitButtonPath);
            } catch (Exception error) {
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "requestChipTanCode",
               "//span[contains(.,'chipTAN manuell generieren')]//parent::button",
               loaderCatchString,
               loaderExclusion,
               loaderPath,
               loaderText,
               true
            );
            waitButtonLoader(
               seleniumWebDriver,
               "//span[contains(.,'chipTAN manuell generieren')]//parent::button"
            );
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String secText = seleniumWebDriver.findElement(By.xpath("//section[@id='container_chipTan']//ol")).getText();
         Logger.trace("[WebSync:Postbank] secText: " + secText);
         wait3.until(ExpectedConditions.presenceOfElementLocated(By.id("chipTanInput")));
         WebElement chipTanInput = seleniumWebDriver.findElement(By.id("chipTanInput"));
         Logger.debug("[WebSync:Postbank] chipTanInput: " + chipTanInput);
         String userTanInput = null;
         String tanArt = "chipTAN";

         try {
            userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-postbankcreditcard.png");
         } catch (Exception error) {
            isSelfException = true;
            if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString()) && error.toString().contains("OperationCanceledException")) {
               throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
            }

            Logger.error("[WebSync:Postbank] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
         }

         chipTanInput.click();
         chipTanInput.sendKeys(new CharSequence[]{userTanInput});

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver, "submitChipTan", submitButtonPath2, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
            );
            waitButtonLoader(seleniumWebDriver, submitButtonPath);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("chipTan-Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   protected static void authMTAN(
      WebDriver seleniumWebDriver, boolean authManual
   ) throws Exception {
      String getLogMethod = "[authMTAN] ";
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      String loaderCatchString = "DummyCatchString";
      String loaderExclusion = "DummyLoaderExclution";
      String loaderPath = "//*[contains(.,'c-spinner')]";
      String loaderText = "DummyLoaderText";
      String submitButtonPath = "(//section[@id='container_mobileTan']//button)[last()]";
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

         String secText = seleniumWebDriver.findElement(By.xpath("//section[@id='container_mobileTan']//span[contains(@class,'u-copy-m')]")).getText();
         Logger.trace("[WebSync:Postbank] secText: " + secText);
         wait3.until(ExpectedConditions.presenceOfElementLocated(By.id("mobileTanInput")));
         WebElement inputMTAN = seleniumWebDriver.findElement(By.id("mobileTanInput"));
         Logger.debug("[WebSync:Postbank] inputMTAN: " + inputMTAN);
         String userTanInput = null;
         String tanArt = "mobileTAN";

         try {
            userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-postbankcreditcard.png");
         } catch (Exception error) {
            isSelfException = true;
            if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString()) && error.toString().contains("OperationCanceledException")) {
               throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
            }

            Logger.error("[WebSync:Postbank] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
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
      String logIdent = "[WebSync:Postbank] ";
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
