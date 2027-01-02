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

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.willuhn.jameica.system.OperationCanceledException;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPush {
   private static String secAuthMeth = "BankingApp";

   public static String getSecAuthMeth() {
      return secAuthMeth;
   }

   public static void setSecAuthMeth(String value) {
      secAuthMeth = value;
   }

   public static void transfer(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String gegenkontoName,
      String gegenkontoIBAN,
      String gegenkontoBIC,
      String betrag,
      String verwendungszweck,
      String termin
   ) throws Exception {
      String getLogMethod = "[sendTrans] ";
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      Logger.trace(
         "[WebSync:ING] " + getLogMethod + "Originale Auftragsdaten wie vom Programm übergeben (Auftragskonto, IBAN, BIC und Betrag sind aber schon getrimmt)"
      );
      Logger.trace("[WebSync:ING] " + getLogMethod + "Auftragskonto (IBAN):             " + gegenkontoName);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Auftragskonto (IBAN):             " + kontonummer);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Gegenkonto (IBAN):                " + gegenkontoIBAN);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Gegenkonto (BIC):                 " + gegenkontoBIC);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Auftragsdaten (Betrag):           " + betrag);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Auftragsdaten (Verwendungszweck): " + verwendungszweck);
      Logger.trace("[WebSync:ING] " + getLogMethod + "Auftragsdaten (Termin):           " + termin);
      kontonummer = kontonummer.replaceAll("\\s+", "").trim();
      gegenkontoIBAN = gegenkontoIBAN.replaceAll("\\s+", "").trim();
      gegenkontoBIC = gegenkontoBIC.replaceAll("\\s+", "").trim();
      betrag = betrag.replaceAll("[^\\d,]", "").trim();
      gegenkontoName = gegenkontoName.replace("Ä", "Ae")
         .replace("ä", "ae")
         .replace("Ö", "Oe")
         .replace("ö", "oe")
         .replace("Ü", "Ue")
         .replace("ü", "ue")
         .replace("ß", "ss")
         .trim();
      verwendungszweck = verwendungszweck.replace("Ä", "Ae")
         .replace("ä", "ae")
         .replace("Ö", "Oe")
         .replace("ö", "oe")
         .replace("Ü", "Ue")
         .replace("ü", "ue")
         .replace("ß", "ss")
         .trim();
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;

      try {
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:ING] ",
            "ING-DiBa AG",
            "institutlogo-ingdibasepa.png",
            WebUtils.COOKIE_DETECT_PATH2,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         String detectPath = "//section[contains(@class,'insight') and @aria-hidden='false']";
         String messagePath = detectPath + "//h1";
         String closePath = "//div[contains(@class,'close')]";
         SeleniumUtils.checkAndCloseInfoMessage(
            seleniumWebDriver,
            "[WebSync:ING] ",
            "ING-DiBa AG",
            "https://banking.ing.de/app/obligo",
            "institutlogo-ingdibasepa.png",
            detectPath,
            messagePath,
            closePath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         Logger.debug("[WebSync:ING] " + getLogMethod + "Check ob in der Kontoübersicht die Kontonummer enthalten ist ...");
         Logger.trace("[WebSync:ING] " + getLogMethod + "Kontonummer (formated): " + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer));

         try {
            wait1.until(
               ExpectedConditions.presenceOfElementLocated(By.xpath("//span[contains(.,'" + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer) + "')]"))
            );
            Logger.debug("[WebSync:ING] " + getLogMethod + "OK - Kontonummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception("Abbruch: Ihre angegebene Kontonummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
         }

         WebProgressMonitor.setPercentComplete(25);
         WebProgressMonitor.log("SEPA-Überweisungsformular aufrufen, ausfüllen und Authentifizierung anfordern ...");
         Logger.info("[WebSync:ING] " + getLogMethod + "SEPA-Überweisungsformular aufrufen, ausfüllen und Authentifizierung anfordern ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "transferFormLink",
               "//ing-button[contains(.,'berweisung')]",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         WebProgressMonitor.setPercentComplete(25);
         Logger.info("[WebSync:ING] " + getLogMethod + "Zu belastendes Konto auswählen ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountSelectOption",
               "//a[contains(.,'" + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer) + "')]",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String resNamePath = "//textarea[contains(@name,'zahlungsempfaenger')]";
         String resIbanPath = "//input[contains(@name,'iban')]";
         String resAmountPath = "//input[contains(@name,'betrag')]";
         String resPurposePath = "//textarea[contains(@name,'verwendungszweck')]";
         String continueButtonPath = "//button[contains(@name,'next')]";
         String accountSelectorPath = "//select[contains(@name,'empfaengerkonto')]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(resPurposePath)));

         try {
            try {
               String contactButtonPath = "//option[contains(.,'"
                  + gegenkontoIBAN
                  + "') or contains(.,'"
                  + StringCharUtils.ibanAddSpaces(gegenkontoIBAN)
                  + "')]";
               Logger.info("[WebSync:ING] " + getLogMethod + "Prüfe auf vorgegebenes Gegenkonto...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(contactButtonPath)));
               WebProgressMonitor.log(
                  "INFO: Für diese Gegenkonto-IBAN ist ein vorgegebenes Konto vorhanden. Da dieses genutzt wird, wird der angegebene Name nun nicht übernommen!"
               );
               Logger.info(
                  "[WebSync:ING] "
                     + getLogMethod
                     + "Für diese Gegenkonto-IBAN ist ein vorgegebenes Konto vorhanden. Da dieses genutzt wird, wird der angegebene Name nun nicht übernommen!"
               );
               Select accountSelect = new Select(seleniumWebDriver.findElement(By.xpath(accountSelectorPath)));
               Logger.debug("[WebSync:ING] " + getLogMethod + "accountSelect: " + accountSelect);

               for (WebElement option : accountSelect.getOptions()) {
                  if (option.getText().contains(gegenkontoIBAN) || option.getText().contains(StringCharUtils.ibanAddSpaces(gegenkontoIBAN))) {
                     accountSelect.selectByIndex(Integer.parseInt(option.getAttribute("value")));
                  }
               }

               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (TimeoutException | NoSuchElementException noContact) {
               try {
                  Select accountSelect = new Select(seleniumWebDriver.findElement(By.xpath(accountSelectorPath)));
                  String optionsTexts = "";

                  for (WebElement option : accountSelect.getOptions()) {
                     optionsTexts = optionsTexts + option.getText().split("/")[0].replace(" ", "") + "; ";
                  }

                  isSelfException = true;
                  throw new Exception("Dieses Konto unterstützt das Gegenkonto als Empfänger nicht.\nFest vorgegebene IBANs sind: " + optionsTexts);
               } catch (TimeoutException | NoSuchElementException ignored) {
                  WebElement resNameField = seleniumWebDriver.findElement(By.xpath(resNamePath));
                  Logger.debug("[WebSync:ING] " + getLogMethod + "resNameField: " + resNameField);
                  resNameField.sendKeys(new CharSequence[]{gegenkontoName});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  WebElement resIbanField = seleniumWebDriver.findElement(By.xpath(resIbanPath));
                  Logger.debug("[WebSync:ING] " + getLogMethod + "resIban: " + resIbanPath);
                  resIbanField.sendKeys(new CharSequence[]{gegenkontoIBAN});
                  String pageNewContact = seleniumWebDriver.getPageSource();

                  try {
                     WebUtils.checkSeleniumResponseHasError(pageNewContact, seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            }

            WebElement resAmountField = seleniumWebDriver.findElement(By.xpath(resAmountPath));
            Logger.debug("[WebSync:ING] " + getLogMethod + "resAmount: " + resAmountField);
            resAmountField.sendKeys(new CharSequence[]{betrag});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebElement resPurposeField = seleniumWebDriver.findElement(By.xpath(resPurposePath));
            Logger.debug("[WebSync:ING] " + getLogMethod + "resPurposeField: " + resPurposePath);
            resPurposeField.sendKeys(new CharSequence[]{verwendungszweck});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(500L);
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage());
            }

            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen der Auftrags-Werte (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         WebProgressMonitor.setPercentComplete(35);
         TakesScreenshot screenshotObject = null;
         String screenShotBASE64 = null;
         String tempScreenshotPath = null;
         String currentSourceToView = null;

         try {
            try {
               WebElement beginning = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'accountselector')]"));
               JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{beginning});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               Logger.error("[WebSync:ING] " + getLogMethod + "Scrollen zum Anfang des Formulars fehlgeschlagen: " + error.getMessage());
            }

            screenshotObject = (TakesScreenshot)seleniumWebDriver;
            File screenShotFile = screenshotObject.getScreenshotAs(OutputType.FILE);
            tempScreenshotPath = System.getProperty("java.io.tmpdir")
               + File.separator
               + "syncWebClient_ScreenCaptureTmp"
               + File.separator
               + "ingdiba"
               + new Date().getTime()
               + "-transfer.png";
            FileUtils.moveFile(screenShotFile, new File(tempScreenshotPath));
            String screenShotRawBASE64 = screenshotObject.getScreenshotAs(OutputType.BASE64);
            Logger.trace("[WebSync:ING] " + getLogMethod + "screenShotRawBASE64: " + screenShotRawBASE64);
            screenShotBASE64 = "data:image/png;base64," + screenShotRawBASE64;
            Logger.trace("[WebSync:ING] " + getLogMethod + "screenShotBASE64: " + screenShotBASE64);
            currentSourceToView = tempScreenshotPath;
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Sichtkontrollseite konnte nicht erstellt werden; Errorseite vermutlich erstellt: " + ExceptionUtils.getStackTrace(error));
         }

         WebProgressMonitor.setPercentComplete(55);
         if (getSecAuthMeth().equals("BankingApp")) {
            try {
               String userInfoText = "Mit einem Klick auf 'Ausführen' wird der Auftrag abgesendet und somit die Authentifizierung per Banking-App angefragt.\nBitte bestätigen Sie die Daten.\n\nEmpfänger: "
                  + gegenkontoName
                  + "\nEmpfänger IBAN: "
                  + gegenkontoIBAN
                  + "\nAuftragsdatum: "
                  + new SimpleDateFormat("dd.MM.yyyy").format(new Date().getTime())
                  + "\nBetrag: "
                  + betrag
                  + ""
                  + System.getProperty("line.separator");
               WebDialogs.askBankingAppforTransaction(userInfoText, currentSourceToView, "institutlogo-ingdibasepa.png");
               Logger.info("[WebSync:ING] " + getLogMethod + "Auftrag wird abgesendet und somit die Banking-APP-Freigabe angefordert ...");

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "continueButton",
                     continueButtonPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception clickError) {
                  throw new Exception(clickError.getMessage());
               }

               String pageBeforeTransSend = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageBeforeTransSend, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               try {
                  seleniumWebDriver.findElement(By.xpath("//*[contains(.,'Bitte wählen Sie Ihr Gerät')]"));
                  Logger.info("[WebSync:ING] " + getLogMethod + "Mit dem vor-selektiertem Gerät weiter machen...");
                  boolean hasPreSelected = false;
                  List<WebElement> devices = seleniumWebDriver.findElements(By.xpath("//input[@type='radio']"));

                  for (int d = 1; d <= devices.size(); d++) {
                     Logger.debug(
                        "[WebSync:ING] "
                           + getLogMethod
                           + getSecAuthMeth()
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
                        "sendButton",
                        "//button[contains(@name,'next')]",
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }
               } catch (NoSuchElementException ignored2) {
               }

               try {
                  String detectTANformPath = "//*[contains(.,'den Auftrag freigeben')]";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  Logger.debug("[WebSync:ING] " + getLogMethod + "Banking-App als abfragendes 2FA-Sicherheitsverfahren erkannt");
                  WebElement waiterCheck = null;
                  WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
                  int rounds = 0;
                  Thread.sleep(3000L);
                  boolean waitAppAuth = true;

                  do {
                     try {
                        waiterCheck = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
                     } catch (TimeoutException | NoSuchElementException noBestSign) {
                        waitAppAuth = false;
                     }

                     if (waitAppAuth) {
                        Logger.info("[WebSync:ING] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                        Thread.sleep(3000L);
                        rounds++;
                     }

                     if (rounds >= 79) {
                        isSelfException = true;
                        throw new Exception(
                           "Banking-App Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
                        );
                     }
                  } while (waitAppAuth);
               } catch (Exception error) {
                  if (isSelfException) {
                     throw new Exception(error.getMessage());
                  }

                  isSelfException = true;
                  throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
               }

               pageResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(pageResponse, seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } catch (OperationCanceledException error) {
               if (isSelfException) {
                  throw new Exception(error.getMessage());
               }

               isSelfException = true;
               if (ExceptionUtils.getRootCauseStackTrace(error)[0].contains("OperationCanceledException")) {
                  throw new Exception("Anfrage der Banking-APP-Freigabe vom Benutzer abgebrochen (OperationCanceledException)");
               }

               Logger.error("[WebSync:ING] " + getLogMethod + "DialogAskBankingApp fehlerhaft:" + ExceptionUtils.getStackTrace(error));
               throw new Exception("DialogAskBankingApp fehlerhaft: " + error.getMessage());
            } catch (Exception error) {
               if (isSelfException) {
                  throw new Exception(error.getMessage());
               }

               isSelfException = true;
               throw new Exception(
                  "Anfrage der Banking-APP-Freigabe vom Benutzer abgebrochen oder DialogAskBankingApp fehlerhaft: " + ExceptionUtils.getStackTrace(error)
               );
            } finally {
               if (currentSourceToView.contains("syncWebClient")) {
                  try {
                     FileUtils.forceDelete(new File(currentSourceToView).getParentFile());
                  } catch (Exception error) {
                     Logger.error("[WebSync:ING] " + getLogMethod + "Löschen der Sichtkontrolle fehlgeschlagen: " + error.getMessage());
                  }
               }
            }

            WebProgressMonitor.setPercentComplete(70);
            String successPinAuthPath = "//*[contains(.,'Ihr Auftrag wurde angenommen')]";

            try {
               Logger.debug(
                  "[WebSync:ING] "
                     + getLogMethod
                     + "Auftrag wohl erfolgreich, da xpath: "
                     + successPinAuthPath
                     + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successPinAuthPath)))
               );
            } catch (TimeoutException | NoSuchElementException notFounderr) {
               isSelfException = true;
               throw new Exception(
                  "Erfolgreiche Ausführung des Auftrags konnte nicht bestätigt werden! Bitte online prüfen. (Falls dennoch ausgeführt: Wenn notwendig, " + EntwicklerHinweis.TEXT + ")"
                     + ExceptionUtils.getStackTrace(notFounderr)
               );
            } catch (Exception error) {
               if (isSelfException) {
                  throw new Exception(error.getMessage());
               }

               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            WebProgressMonitor.setPercentComplete(85);
         } else {
            isSelfException = true;
            throw new Exception("Verifizierungs-Verfahren nicht bekannt (" + EntwicklerHinweis.TEXT + ")");
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Ausführen des Auftrags: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
