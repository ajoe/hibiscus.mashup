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
package de.derrichter.finance.websync.institute.n26;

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
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPush {
   private static String secAuthMeth = "PIN";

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
      Logger.trace(
         "[WebSync:N26] " + getLogMethod + "Originale Auftragsdaten wie vom Programm übergeben (Auftragskonto, IBAN, BIC und Betrag sind aber schon getrimmt)"
      );
      Logger.trace("[WebSync:N26] " + getLogMethod + "Auftragskonto (IBAN):             " + gegenkontoName);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Auftragskonto (IBAN):             " + kontonummer);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Gegenkonto (IBAN):                " + gegenkontoIBAN);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Gegenkonto (BIC):                 " + gegenkontoBIC);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Auftragsdaten (Betrag):           " + betrag);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Auftragsdaten (Verwendungszweck): " + verwendungszweck);
      Logger.trace("[WebSync:N26] " + getLogMethod + "Auftragsdaten (Termin):           " + termin);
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
         try {
            String messagePath = "//div[@id='mailboxtermsconditions-submitButton' or @id='welcome-process-form' or @id='datenabgleich' or contains(@class,'modal-dialog') or contains(.,'Upgrade zu N26 Smart')]";
            boolean hasAbortButton = false;

            do {
               Logger.info("[WebSync:N26] Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(messagePath)));
               Logger.debug("[WebSync:N26] " + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath + "//h1"))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText("[WebSync:N26] ", headlinetext) + " ";
               }

               Logger.debug("[WebSync:N26] " + getLogMethod + "warnText: " + formWarnText);
               if (!formWarnText.contains("Upgrade zu N26 Smart")) {
                  WebDialogs.warn(
                     "Meldung der N26 Bank GmbH:\n\n\n"
                        + formWarnText.trim()
                        + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                        + "https://app.n26.com/login"
                        + "\nan und bestätigen Sie diese Meldung(en).",
                     "institutlogo-n26.png"
                  );
               }

               Logger.debug("[WebSync:N26] " + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[contains(.,'Schließen')]")));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception(formWarnText.trim());
               }

               hasAbortButton = true;
               Logger.warn("[WebSync:N26] Meldung(en) der Bank: " + formWarnText);
               WebProgressMonitor.log("Meldung(en) der Bank: " + formWarnText);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "abortButton",
                     "//button[contains(.,'Schließen')]",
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

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     seleniumWebDriver.getPageSource(), seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } while (hasAbortButton);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info("[WebSync:N26] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         WebProgressMonitor.setPercentComplete(25);
         WebProgressMonitor.log("SEPA-Überweisungsformular aufrufen, ausfüllen und Authentifizierung anfordern ...");

         try {
            seleniumWebDriver.get("https://app.n26.com/transfer");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug("[WebSync:N26] " + getLogMethod + "transferpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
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
         String resNamePath = "//input[@id='partner-name']";
         String resIbanPath = "//input[@id='partner-iban']";
         String resAmountPath = "//input[@id='transfer-amount']";
         String toPurposeButtonPath = "//button[@id='transfer-reference-message']";
         String resPurposePath = "//input[@id='transfer-reference-text']";
         String continueButtonPath = "//button[contains(.,'Weiter')]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(resNamePath)));

         try {
            JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;

            try {
               String contactButtonPath = "//p//child::button//ancestor::p//child::span[contains(.,'"
                  + gegenkontoIBAN
                  + "') or contains(.,'"
                  + StringCharUtils.ibanAddSpaces(gegenkontoIBAN)
                  + "')]";
               Logger.info("[WebSync:N26] " + getLogMethod + "Prüfe auf bereits vorhandenen Kontakt...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(contactButtonPath)));
               WebProgressMonitor.log(
                  "Für diese Gegenkonto-IBAN ist ein Kontakt vorhanden. Da dieser genutzt wird, wird der angegebene Name nun nicht übernommen!"
               );
               Logger.info(
                  "[WebSync:N26] "
                     + getLogMethod
                     + "Für diese Gegenkonto-IBAN ist ein Kontakt vorhanden. Da dieser genutzt wird, wird der angegebene Name nun nicht übernommen!"
               );

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "contactButton",
                     contactButtonPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception clickError) {
                  throw new Exception(clickError.getMessage());
               }
            } catch (TimeoutException | NoSuchElementException noContact) {
               Logger.info("[WebSync:N26] " + getLogMethod + "Kein bekannter Kontakt vorhanden, verarbeite Daten manuell...");

               try {
                  String contactButtonPath = "//p[not(contains(.,'Betrag'))]//child::button//ancestor::p//child::span[contains(.,' ') ]//ancestor::p";
                  Logger.info("[WebSync:N26] " + getLogMethod + "Prüfe ob ein anderer Kontakt vorhanden ist...");
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(contactButtonPath)));

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "newContactButton",
                        "//button[contains(.,'Neuen Kontakt')]",
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception clickError) {
                     throw new Exception(clickError.getMessage());
                  }
               } catch (TimeoutException | NoSuchElementException ignored) {
               }

               WebElement resNameField = seleniumWebDriver.findElement(By.id("partner-name"));
               Logger.debug("[WebSync:N26] " + getLogMethod + "resNameField: " + resNameField);
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{resNameField});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               if (resNameField.isEnabled()) {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "resNameField",
                     resNamePath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
                  resNameField.sendKeys(new CharSequence[]{gegenkontoName});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               }

               WebElement resIbanField = seleniumWebDriver.findElement(By.id("partner-iban"));
               Logger.debug("[WebSync:N26] " + getLogMethod + "resIban: " + resIbanPath);
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{resIbanField});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               if (resIbanField.isEnabled()) {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "resIbanField",
                     resIbanPath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
                  resIbanField.sendKeys(new CharSequence[]{gegenkontoIBAN});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               } else if (!resIbanField.getAttribute("value").equals(StringCharUtils.ibanAddSpaces(gegenkontoIBAN))) {
                  isSelfException = true;
                  throw new Exception(
                     "Dieses Konto unterstützt das Gegenkonto als Empfänger nicht. Fest vorgegebene IBAN ist: "
                        + resIbanField.getAttribute("value")
                        + " ("
                        + resNameField.getAttribute("value")
                        + ")"
                  );
               }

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

               String pageNewContact = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(pageNewContact, seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            }

            WebElement resAmountField = seleniumWebDriver.findElement(By.id("transfer-amount"));
            Logger.debug("[WebSync:N26] " + getLogMethod + "resAmount: " + resAmountField);
            jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{resAmountField});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            if (resAmountField.isEnabled()) {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "resAmountField",
                  resAmountPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            }

            resAmountField.sendKeys(new CharSequence[]{betrag});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "toPurposeButtonPath",
                  toPurposeButtonPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception clickError) {
               throw new Exception(clickError.getMessage());
            }

            WebElement resPurposeField = seleniumWebDriver.findElement(By.id("transfer-reference-text"));
            Logger.debug("[WebSync:N26] " + getLogMethod + "resPurposeField: " + resPurposePath);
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

         try {
            List<WebElement> errorTextObjects = seleniumWebDriver.findElements(By.xpath("//div[@role='alert']//span[text()!='']"));
            if (errorTextObjects.size() <= 0) {
               throw new NoSuchElementException("");
            }

            String formatedMessageText = "";

            for (WebElement errorTextObject : errorTextObjects) {
               String errorText = errorTextObject.getText();
               Logger.debug("[WebSync:N26] " + getLogMethod + "errorTextObject (getText): " + errorText);
               if (StringCharUtils.isNullOrEmptyOrNothing(errorText)) {
                  Logger.debug(
                     "[WebSync:N26] "
                        + getLogMethod
                        + "diese xPathExpression ist aber beim Auslesen mit Selenium leer und liefert keinen Text ... versuche noch alternativ den CSS-InnerHTML ..."
                  );
                  errorText = errorTextObject.getAttribute("innerHTML");
                  errorText = errorText.replaceAll("\\<.*?\\>", "").trim();
                  if (StringCharUtils.isNullOrEmptyOrNothing(errorText)) {
                     Logger.debug(
                        "[WebSync:N26] " + getLogMethod + "diese xPathExpression ist aber scheinbar wirklich leer und liefert keinen Text ..."
                     );
                  } else {
                     Logger.debug(
                        "[WebSync:N26] " + getLogMethod + "diese xPathExpression enthält den innerHTML (ohne HTML-Tags!) also nur Text: " + errorText
                     );
                  }
               }

               formatedMessageText = formatedMessageText + "\n" + errorText;
            }

            WebDialogs.error(
               "(Werte im Überweisungsformular sind fehlerhaft)\n\nFehlermeldung(en) der N26 Bank GmbH:\n\n" + formatedMessageText,
               "institutlogo-n26.png"
            );
            isSelfException = true;
            throw new Exception("(Werte im Überweisungsformular sind fehlerhaft) Fehlermeldung(en) des Servers: " + formatedMessageText.trim());
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info("[WebSync:N26] " + getLogMethod + "OK. Überweisung-Form wurde wohl plausibel ausgefüllt, keine Fehler gefunden...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "continueButton",
                  "(" + continueButtonPath + ")[2]",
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
               WebUtils.checkSeleniumResponseHasError(pageBeforeTransSend, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            WebProgressMonitor.setPercentComplete(50);
            TakesScreenshot screenshotObject = null;
            String screenShotBASE64 = null;
            String tempScreenshotPath = null;
            String currentSourceToView = null;

            try {
               screenshotObject = (TakesScreenshot)seleniumWebDriver;
               File screenShotFile = screenshotObject.getScreenshotAs(OutputType.FILE);
               tempScreenshotPath = System.getProperty("java.io.tmpdir")
                  + File.separator
                  + "syncWebClient_ScreenCaptureTmp"
                  + File.separator
                  + "n26"
                  + new Date().getTime()
                  + "-transfer.png";
               FileUtils.moveFile(screenShotFile, new File(tempScreenshotPath));
               String screenShotRawBASE64 = screenshotObject.getScreenshotAs(OutputType.BASE64);
               Logger.trace("[WebSync:N26] " + getLogMethod + "screenShotRawBASE64: " + screenShotRawBASE64);
               screenShotBASE64 = "data:image/png;base64," + screenShotRawBASE64;
               Logger.trace("[WebSync:N26] " + getLogMethod + "screenShotBASE64: " + screenShotBASE64);
               currentSourceToView = tempScreenshotPath;
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Sichtkontrollseite konnte nicht erstellt werden; Errorseite vermutlich erstellt: " + ExceptionUtils.getStackTrace(error));
            }

            WebProgressMonitor.setPercentComplete(55);
            if (getSecAuthMeth().equals("PIN")) {
               String pin = null;

               try {
                  String userInfoText = "Identitätsüberprüfung: Gib deine PIN zur Bestätigung ein.\nBitte beachte, dass du diese Transaktion noch auf deinem verknüpften Gerät bestätigen muss.\n\nEmpfänger: "
                     + gegenkontoName
                     + "\nEmpfänger IBAN: "
                     + gegenkontoIBAN
                     + "\nAuftragsdatum: "
                     + new SimpleDateFormat("dd.MM.yyyy").format(new Date().getTime())
                     + "\nBetrag: "
                     + betrag
                     + ""
                     + System.getProperty("line.separator");
                  pin = WebDialogs.askPINforTransaction(userInfoText, currentSourceToView, "institutlogo-n26.png");
               } catch (OperationCanceledException error) {
                  isSelfException = true;
                  if (ExceptionUtils.getRootCauseStackTrace(error)[0].contains("OperationCanceledException")) {
                     throw new Exception("Angabe der Bestätigungs-PIN vom Benutzer abgebrochen (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:N26] " + getLogMethod + "DialogAskPIN fehlerhaft:" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("DialogAskPIN fehlerhaft: " + error.getMessage());
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Angabe der Bestätigungs-PIN vom Benutzer abgebrochen oder DialogAskPIN fehlerhaft: " + ExceptionUtils.getStackTrace(error)
                  );
               } finally {
                  if (currentSourceToView.contains("syncWebClient")) {
                     try {
                        FileUtils.forceDelete(new File(currentSourceToView).getParentFile());
                     } catch (Exception error) {
                        Logger.error("[WebSync:N26] " + getLogMethod + "Löschen der Sichtkontrolle fehlgeschlagen: " + error.getMessage());
                     }
                  }
               }

               WebProgressMonitor.log("Authentifiziere Auftrag mit angegebener PIN ...");
               String tanInputPath = "//input[contains(@id,'pin')]";
               String submitTransferPath = "//button[contains(.,'Verifizierung senden')]";
               String detectPINformPath = "//input[contains(@id,'pin')]";
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPINformPath)));
               WebElement pinInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:N26] " + getLogMethod + "pinInput: " + pinInput);
               pinInput.click();
               pinInput.sendKeys(new CharSequence[]{pin});

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitTransfer",
                     submitTransferPath,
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

               String pageAfterTransSend = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterTransSend, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               WebProgressMonitor.setPercentComplete(70);
               pin = "//span[contains(.,'Auf deinem verknüpften Gerät ')]";

               try {
                  Logger.debug(
                     "[WebSync:N26] "
                        + getLogMethod
                        + "Auftrag wohl erfolgreich mit PIN bestätigt, warte nun auf Banking-App Freigabe: "
                        + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(pin)))
                  );

                  try {
                     WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
                     int rounds = 0;
                     Thread.sleep(3000L);
                     boolean waitBankingApp = true;

                     do {
                        try {
                           WebElement element = seleniumWebDriver.findElement(By.xpath(pin));
                        } catch (TimeoutException | NoSuchElementException noBestSign) {
                           waitBankingApp = false;
                        }

                        if (waitBankingApp) {
                           Logger.info("[WebSync:N26] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                           Thread.sleep(3000L);
                           rounds++;
                        }

                        if (rounds >= 79) {
                           isSelfException = true;
                           throw new Exception(
                              "Banking-App Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen!"
                           );
                        }
                     } while (waitBankingApp);

                     WebProgressMonitor.log("OK. Onlinebanking-Seite wartet nicht mehr auf Banking-App Freigabe.");
                     WebProgressMonitor.log(
                        "INFO: Sollte die Transaktion in der App von Ihnen aber gelöscht und nicht bestätigt worden sein, sollte diese auch in der Bankingsoftware gelöscht werden!"
                     );
                     Logger.info(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "OK. Onlinebanking-Seite wartet nicht mehr auf Banking-App Freigabe.\nSollte die Transaktion in der App von Ihnen aber gelöscht und nicht bestätigt worden sein, sollte diese auch in der Bankingsoftware gelöscht werden!"
                     );
                  } catch (Exception error) {
                     if (isSelfException) {
                        throw new Exception(error.getMessage());
                     }

                     isSelfException = true;
                     throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
                  }
               } catch (TimeoutException | NoSuchElementException notFounderrx) {
                  isSelfException = true;
                  throw new Exception(
                     "Erfolgreiche Ausführung des Auftrags konnte nicht bestätigt werden! Bitte online prüfen. (Falls dennoch ausgeführt: Wenn notwendig, " + EntwicklerHinweis.TEXT + ")"
                        + ExceptionUtils.getStackTrace(notFounderrx)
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
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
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
