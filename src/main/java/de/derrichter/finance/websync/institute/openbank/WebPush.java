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
package de.derrichter.finance.websync.institute.openbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.willuhn.jameica.system.OperationCanceledException;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import java.io.File;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPush {
   private static String secAuthMeth = "";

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
         "[WebSync:Openbank] "
            + getLogMethod
            + "Originale Auftragsdaten wie vom Programm übergeben (Auftragskonto, IBAN, BIC und Betrag sind aber schon getrimmt)"
      );
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Auftragskonto (Konto):             " + kontonummer);
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Gegenkonto (IBAN):                " + gegenkontoIBAN);
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Gegenkonto (BIC):                 " + gegenkontoBIC);
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Auftragsdaten (Betrag):           " + betrag);
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Auftragsdaten (Verwendungszweck): " + verwendungszweck);
      Logger.trace("[WebSync:Openbank] " + getLogMethod + "Auftragsdaten (Termin):           " + termin);
      kontonummer = kontonummer.replaceAll("\\s+", "").trim();
      gegenkontoIBAN = gegenkontoIBAN.replaceAll("\\s+", "").trim();
      gegenkontoBIC = gegenkontoBIC.replaceAll("\\s+", "").trim();
      betrag = betrag.replaceAll("[^0-9-,]+", "");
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;

      try {
         WebProgressMonitor.setPercentComplete(25);
         WebProgressMonitor.log("SEPA-Überweisungsformular aufrufen, ausfüllen und Authentifizierung anfordern ...");
         Logger.info("[WebSync:Openbank] " + getLogMethod + "Überweisungs-Seite aufrufen ...");

         try {
            seleniumWebDriver.get(InstitutOptions.TRANSFERS_URL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Openbank] " + getLogMethod + "transferspage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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

         WebProgressMonitor.setPercentComplete(35);
         String selectWrapperPath = "//span[@class='Select-multi-value-wrapper']";
         wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(selectWrapperPath)));
         WebElement selectWrapper = seleniumWebDriver.findElement(By.xpath(selectWrapperPath));
         selectWrapper.click();
         Thread.sleep(250L);
         String optionPath = "//div[@class='Select-menu-outer']//div[contains(@class,'dropdown') and contains(.,'"
            + kontonummer.substring(kontonummer.length() - 4)
            + "')]//parent::div[contains(@class,'Select-option')]";
         WebElement option = seleniumWebDriver.findElement(By.xpath(optionPath));
         option.click();
         SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "customAdressCheckbox",
               "//input[@type='radio']//following::label[contains(.,'Neu')]",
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

         SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         String resNamePath = "//input[contains(@id,'BeneficiaryName')]";
         String resIbanPath = "//input[contains(@id,'BeneficiaryIban')]";
         String resAmountPath = "//input[contains(@id,'Amount')]";
         String resPurposePath = "//input[contains(@id,'Concept')]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(resNamePath)));

         try {
            WebElement resNameField = seleniumWebDriver.findElement(By.xpath(resNamePath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "resNameField: " + resNameField);
            resNameField.click();
            resNameField.sendKeys(new CharSequence[]{gegenkontoName});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebElement resIbanField = seleniumWebDriver.findElement(By.xpath(resIbanPath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "resIban: " + resIbanPath);
            resIbanField.click();
            resIbanField.sendKeys(new CharSequence[]{gegenkontoIBAN});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebElement resAmountField = seleniumWebDriver.findElement(By.xpath(resAmountPath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "resAmount: " + resAmountPath);
            resAmountField.click();
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "Auftragsdaten (Betrag) formatiert, wird nun eingetragen:           " + betrag);
            resAmountField.sendKeys(new CharSequence[]{betrag});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebElement resPurposeField = seleniumWebDriver.findElement(By.xpath(resPurposePath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "resPurposeField: " + resPurposePath);
            resPurposeField.click();
            resPurposeField.sendKeys(new CharSequence[]{verwendungszweck});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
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

         WebProgressMonitor.setPercentComplete(45);
         Logger.info(
            "[WebSync:Openbank] " + getLogMethod + "Überweisung-Form wird abgesendet und die Daten geprüft und der App-SecureCode angefordert ..."
         );

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "sendButton",
               "//button[contains(@class,'buttons-base--secondary')]",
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

         pageResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         TakesScreenshot screenshotObject = null;
         String screenShotBASE64 = null;
         String tempScreenshotPath = null;
         String currentSourceToView = null;

         try {
            try {
               WebElement beginning = seleniumWebDriver.findElement(By.xpath("//span[contains(@class,'wizard-progress-indicator')]"));
               JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{beginning});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               Logger.error("[WebSync:Openbank] " + getLogMethod + "Scrollen zum Anfang des Formulars fehlgeschlagen: " + error.getMessage());
            }

            screenshotObject = (TakesScreenshot)seleniumWebDriver;
            File screenShotFile = screenshotObject.getScreenshotAs(OutputType.FILE);
            tempScreenshotPath = System.getProperty("java.io.tmpdir")
               + File.separator
               + "syncWebClient_ScreenCaptureTmp"
               + File.separator
               + "santander"
               + new Date().getTime()
               + "-transfer.png";
            FileUtils.moveFile(screenShotFile, new File(tempScreenshotPath));
            String screenShotRawBASE64 = screenshotObject.getScreenshotAs(OutputType.BASE64);
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "screenShotRawBASE64: " + screenShotRawBASE64);
            screenShotBASE64 = "data:image/png;base64," + screenShotRawBASE64;
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "screenShotBASE64: " + screenShotBASE64);
            currentSourceToView = tempScreenshotPath;
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Sichtkontrollseite konnte nicht erstellt werden; Errorseite vermutlich erstellt: " + ExceptionUtils.getStackTrace(error));
         }

         WebProgressMonitor.setPercentComplete(55);
         boolean retryInput = false;

         do {
            String secCode = null;

            try {
               String userInfoText = "Sie bekommen in Kürze einen Secure-Code auf Ihr Mobiltelefon zugeschickt.\nBitte geben Sie diesen ein, um die Transaktion zu bestätigen.\n\nEmpfänger: "
                  + gegenkontoName
                  + "\nEmpfänger IBAN: "
                  + gegenkontoIBAN
                  + "\nAuftragsdatum: "
                  + new SimpleDateFormat("dd.MM.yyyy").format(new Date().getTime())
                  + "\nBetrag: "
                  + betrag
                  + ""
                  + System.getProperty("line.separator");
               secCode = WebDialogs.askSecCodeforTransaction(userInfoText, currentSourceToView, 4, 4, "institutlogo-openbank.png");
            } catch (OperationCanceledException error) {
               isSelfException = true;
               if (ExceptionUtils.getRootCauseStackTrace(error)[0].contains("OperationCanceledException")) {
                  throw new Exception("Angabe des Secure-Code vom Benutzer abgebrochen (OperationCanceledException)");
               }

               Logger.error("[WebSync:Openbank] " + getLogMethod + "DialogAskSecCode fehlerhaft:" + ExceptionUtils.getStackTrace(error));
               throw new Exception("DialogAskSecCode fehlerhaft: " + error.getMessage());
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Angabe des Secure-Code vom Benutzer abgebrochen oder DialogAskSecCode fehlerhaft: " + ExceptionUtils.getStackTrace(error));
            } finally {
               try {
                  FileUtils.forceDelete(new File(currentSourceToView).getParentFile());
               } catch (Exception error) {
                  Logger.error("[WebSync:Openbank] " + getLogMethod + "Löschen der Sichtkontrolle fehlgeschlagen: " + error.getMessage());
               }
            }

            WebProgressMonitor.log("Authentifiziere Auftrag mit angegebenen Secure-Code ...");

            try {
               WebElement codeInput = seleniumWebDriver.findElement(By.id("inp_informationCode"));
               codeInput.clear();
               new Actions(seleniumWebDriver)
                  .click(codeInput)
                  .sendKeys(new CharSequence[]{Keys.CLEAR})
                  .sendKeys(new CharSequence[]{Keys.END})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                  .perform();
               codeInput.sendKeys(new CharSequence[]{secCode});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Secure-Code-Eingabefeld konnte nicht gesetzt werden: " + ExceptionUtils.getStackTrace(error));
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "sendTransfer",
                  "(//button[contains(@class,'buttons-base--primary')])[last()]",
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

            Logger.info("[WebSync:Openbank] " + getLogMethod + "Überweisung mit Secure-Code wird abgesendet ...");
            String pageAfterTanResponse = seleniumWebDriver.getPageSource();

            try {
               WebElement checkWrongTAN = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'ok-input--error')]"));
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
               WebDialogs.warn("Fehlermeldung der Open Bank, S.A.:\n\n\nDer eingegebene Secure-Code ist falsch.", "institutlogo-openbank.png");
               retryInput = true;
            } catch (TimeoutException | NoSuchElementException wrongTAN) {
               retryInput = false;
            }

            if (!retryInput) {
               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterTanResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            }
         } while (retryInput);

         String successLogoutXpath = "//*[contains(.,'eine Überweisung mit folgenden Daten beauftragt')]";

         try {
            Logger.debug(
               "[WebSync:Openbank] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            String postTransferSendXML = seleniumWebDriver.getPageSource();
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "Ergebnisseite zum unbestätigtem Auftrag:\n" + postTransferSendXML);
            isSelfException = true;
            throw new Exception(
               "Auftrag konnte nicht bestätigt werden. Manuelle Prüfung und Erledigt-Kennzeichnung erforderlich! (" + EntwicklerHinweis.TEXT + ")"
            );
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:Openbank] " + getLogMethod + "Auftrag ausgeführt und bestätigt");
         WebProgressMonitor.setPercentComplete(85);
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Ausführen des Auftrags: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
