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
package de.derrichter.finance.websync.institute.santanderconsumerbank;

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
         "[WebSync:Santander] "
            + getLogMethod
            + "Originale Auftragsdaten wie vom Programm übergeben (Auftragskonto, IBAN, BIC und Betrag sind aber schon getrimmt)"
      );
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Auftragskonto (IBAN):             " + kontonummer);
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Gegenkonto (IBAN):                " + gegenkontoIBAN);
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Gegenkonto (BIC):                 " + gegenkontoBIC);
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Auftragsdaten (Betrag):           " + betrag);
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Auftragsdaten (Verwendungszweck): " + verwendungszweck);
      Logger.trace("[WebSync:Santander] " + getLogMethod + "Auftragsdaten (Termin):           " + termin);
      kontonummer = kontonummer.replaceAll("\\s+", "").trim();
      gegenkontoIBAN = gegenkontoIBAN.replaceAll("\\s+", "").trim();
      gegenkontoBIC = gegenkontoBIC.replaceAll("\\s+", "").trim();
      betrag = betrag.replaceAll("\\s+", "").trim();
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Santander] " + getLogMethod + "getSecAuthMeth() from WebAuth: " + getSecAuthMeth());
         String currentURL = seleniumWebDriver.getCurrentUrl();
         String currentURLmain = currentURL.substring(0, currentURL.lastIndexOf("#/") + 2);
         String bankingAccessURL = currentURLmain + "settings-service/online-banking-access";

         try {
            seleniumWebDriver.get(bankingAccessURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Santander] " + getLogMethod + "bankingAccessPage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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

         String disableButtonPath = "//button[contains(.,'Deaktivieren')]";

         try {
            String detectPath = "//div[contains(@class,'stepsModal__wrapper')]";
            String messagePath = detectPath + "//div[contains(@class,'initialScreen')]";
            String closePath = "//div[contains(@class,'close')]";
            SeleniumUtils.checkAndCloseInfoMessage(
               seleniumWebDriver,
               "[WebSync:Santander] ",
               "Santander Consumer Bank AG",
               "https://meine.santander.de/olb",
               "institutlogo-santanderconsumerbank.png",
               detectPath,
               messagePath,
               closePath,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "santanderSignSettings",
                  "(//div[contains(.,'SantanderSign verwalten')])[last()]/ancestor::a",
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
               Logger.debug(
                  "[WebSync:Santander] "
                     + getLogMethod
                     + "SantanderSign wohl aktiv: "
                     + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(disableButtonPath)))
               );
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               setSecAuthMeth("bankingApp");
               Logger.debug("[WebSync:Santander] " + getLogMethod + "SantanderSign ist wohl aktiv, daher das deaktivieren abbrechen...");
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "cancelButton",
                  "//button[contains(.,'Abbrechen')]",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               Logger.debug(
                  "[WebSync:Santander] " + getLogMethod + "SantanderSign ist wohl NICHT aktiv, daher das Aktivieren abbrechen und Fenster schließen ..."
               );
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "closeButton",
                  "//button[contains(@class,'closeButton')]",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               setSecAuthMeth("mobileTAN");
            }
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            setSecAuthMeth("mobileTAN");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:Santander] " + getLogMethod + "getSecAuthMeth() from WebPush: " + getSecAuthMeth());
         WebProgressMonitor.setPercentComplete(25);
         WebProgressMonitor.log("SEPA-Überweisungsformular aufrufen, ausfüllen und Authentifizierung anfordern ...");
         currentURL = seleniumWebDriver.getCurrentUrl();
         currentURLmain = currentURL.substring(0, currentURL.lastIndexOf("#/") + 2);
         String newTransferURL = currentURLmain + "financial-transactions/transfer/edit";

         try {
            seleniumWebDriver.get(newTransferURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Santander] " + getLogMethod + "newTransferSite: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountSelect",
               "//li[contains(.,'" + StringCharUtils.banknumAddCharLikeIBAN(kontonummer, " ") + "')]",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Das Auftragskonto wird von der Bank nicht angeboten und wird somit wohl nicht unterstützt! Wählen Sie ein anderes Auftragskonto"
            );
         }

         WebProgressMonitor.setPercentComplete(35);
         Logger.trace("[WebSync:Santander] " + getLogMethod + "Übergebener Original-Betrag: " + betrag);
         String inputBetrag = betrag.replaceAll("[^0-9-.,]+", "");
         Logger.trace("[WebSync:Santander] " + getLogMethod + "Betrag-Wert zur Eingabe die gleich erfolgt: " + inputBetrag);
         String resNamePath = "//input[@name='beneficiary']";
         String resIbanPath = "//input[@name='iban']";
         String resAmountPath = "//input[@name='amount']";
         String resPurposePath = "//textarea[@id='purpose']";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(resNamePath)));

         try {
            JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
            WebElement resNameField = seleniumWebDriver.findElement(By.xpath(resNamePath));
            Logger.debug("[WebSync:Santander] " + getLogMethod + "resNameField: " + resNameField);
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

            WebElement resIbanField = seleniumWebDriver.findElement(By.xpath(resIbanPath));
            Logger.debug("[WebSync:Santander] " + getLogMethod + "resIban: " + resIbanPath);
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
               resIbanField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               resIbanField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               resIbanField.sendKeys(new CharSequence[]{gegenkontoIBAN});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, false);
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               resIbanField.sendKeys(new CharSequence[]{Keys.TAB});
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

            WebElement resAmountField = seleniumWebDriver.findElement(By.xpath(resAmountPath));
            Logger.debug("[WebSync:Santander] " + getLogMethod + "resAmount: " + resAmountPath);
            jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{resAmountField});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            if (!resIbanField.isEnabled()) {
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
            } else {
               resAmountField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               resAmountField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
               resAmountField.sendKeys(new CharSequence[]{Keys.BACK_SPACE});
            }

            resAmountField.sendKeys(new CharSequence[]{inputBetrag});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            WebElement resPurposeField = seleniumWebDriver.findElement(By.xpath(resPurposePath));
            Logger.debug("[WebSync:Santander] " + getLogMethod + "resPurposeField: " + resPurposePath);
            jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{resPurposeField});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "resPurposeField",
                  resPurposePath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception clickError) {
               if (!clickError.getMessage().contains("ElementClickInterceptedException")) {
                  throw new Exception(clickError.getMessage());
               }

               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "resPurposeField",
                  resPurposePath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            }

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

         try {
            List<WebElement> errorTextObjects = seleniumWebDriver.findElements(By.xpath("//p[contains(@class,'isSublineError')]"));
            if (errorTextObjects.size() <= 0) {
               throw new NoSuchElementException("");
            }

            String formatedMessageText = "";

            for (WebElement errorTextObject : errorTextObjects) {
               String errorText = errorTextObject.getText();
               Logger.debug("[WebSync:Santander] " + getLogMethod + "errorTextObject (getText): " + errorText);
               if (StringCharUtils.isNullOrEmptyOrNothing(errorText)) {
                  Logger.debug(
                     "[WebSync:Santander] "
                        + getLogMethod
                        + "diese xPathExpression ist aber beim Auslesen mit Selenium leer und liefert keinen Text ... versuche noch alternativ den CSS-InnerHTML ..."
                  );
                  errorText = errorTextObject.getAttribute("innerHTML");
                  errorText = errorText.replaceAll("\\<.*?\\>", "").trim();
                  if (StringCharUtils.isNullOrEmptyOrNothing(errorText)) {
                     Logger.debug(
                        "[WebSync:Santander] " + getLogMethod + "diese xPathExpression ist aber scheinbar wirklich leer und liefert keinen Text ..."
                     );
                  } else {
                     Logger.debug(
                        "[WebSync:Santander] " + getLogMethod + "diese xPathExpression enthält den innerHTML (ohne HTML-Tags!) also nur Text: " + errorText
                     );
                  }
               }

               formatedMessageText = formatedMessageText + "\n" + errorText;
            }

            WebDialogs.error(
               "(Werte im Überweisungsformular sind fehlerhaft)\n\nFehlermeldung(en) der Santander Consumer Bank AG:\n\n" + formatedMessageText,
               "institutlogo-santanderconsumerbank.png"
            );
            isSelfException = true;
            throw new Exception("(Werte im Überweisungsformular sind fehlerhaft) Fehlermeldung(en) des Servers: " + formatedMessageText.trim());
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info("[WebSync:Santander] " + getLogMethod + "OK. Überweisung-Form wurde wohl plausibel ausgefüllt, keine Fehler gefunden...");
            Logger.info("[WebSync:Santander] " + getLogMethod + "Überweisung-Form wird abgesendet und die Daten geprüft ...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "sendButton",
                  "//button[contains(@class,'transfer__primaryBtn')]",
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
                  WebElement beginning = seleniumWebDriver.findElement(By.xpath("//h2[contains(.,'Überprüfen')]"));
                  JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
                  jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{beginning});
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               } catch (Exception error) {
                  Logger.error("[WebSync:Santander] " + getLogMethod + "Scrollen zum Anfang des Formulars fehlgeschlagen: " + error.getMessage());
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
               Logger.trace("[WebSync:Santander] " + getLogMethod + "screenShotRawBASE64: " + screenShotRawBASE64);
               screenShotBASE64 = "data:image/png;base64," + screenShotRawBASE64;
               Logger.trace("[WebSync:Santander] " + getLogMethod + "screenShotBASE64: " + screenShotBASE64);
               currentSourceToView = tempScreenshotPath;
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Sichtkontrollseite konnte nicht erstellt werden; Errorseite vermutlich erstellt: " + ExceptionUtils.getStackTrace(error));
            }

            String wrongPurpEntryPath = "//p[contains(.,'als Verwendungszweck die 16-stellige Kreditkartennummer')]";
            WebProgressMonitor.setPercentComplete(55);
            if (getSecAuthMeth().equals("mobileTAN")) {
               Logger.info("[WebSync:Santander] " + getLogMethod + "Auftrag wird abgesendet und somit die mobileTAN angefordert ...");

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "sendButton",
                     "//button[contains(@class,'transfer__primaryBtn')]",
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

               try {
                  seleniumWebDriver.findElement(By.xpath(wrongPurpEntryPath));
                  String formatedMessageText = "Bitte geben Sie als Verwendungszweck die 16-stellige Kreditkartennummer an.";
                  WebDialogs.error(
                     "(Werte im Überweisungsformular sind fehlerhaft)\n\nFehlermeldung(en) der Santander Consumer Bank AG:\n\n\n" + formatedMessageText,
                     "institutlogo-santanderconsumerbank.png"
                  );
                  isSelfException = true;
                  throw new Exception("(Werte im Überweisungsformular sind fehlerhaft) Fehlermeldung(en) des Servers: " + formatedMessageText.trim());
               } catch (TimeoutException | NoSuchElementException notFounderrx) {
                  Logger.info(
                     "[WebSync:Santander] " + getLogMethod + "OK. Überweisung-Form wurde wohl passend ausgefüllt, kein bekannter Hinweis-Text gefunden..."
                  );
                  String text2 = null;

                  try {
                     String userInfoText = "Sie bekommen in Kürze eine mTAN (mobileTAN) per SMS auf Ihr Mobiltelefon zugeschickt.\nBitte geben Sie diese ein, um die Transaktion zu bestätigen.\n\nEmpfänger: "
                        + gegenkontoName
                        + "\nEmpfänger IBAN: "
                        + gegenkontoIBAN
                        + "\nAuftragsdatum: "
                        + new SimpleDateFormat("dd.MM.yyyy").format(new Date().getTime())
                        + "\nBetrag: "
                        + betrag
                        + ""
                        + System.getProperty("line.separator");
                     text2 = WebDialogs.askMTANforTransaction(userInfoText, currentSourceToView, "institutlogo-santanderconsumerbank.png");
                  } catch (OperationCanceledException error) {
                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "abortButton",
                           "//button[contains(.,'Abbrechen')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception abort) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(abort));
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "yesButton",
                           "//button[contains(.,'Ja')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception abort) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(abort));
                     }

                     isSelfException = true;
                     if (ExceptionUtils.getRootCauseStackTrace(error)[0].contains("OperationCanceledException")) {
                        throw new Exception("Angabe der mTAN vom Benutzer abgebrochen (OperationCanceledException)");
                     }

                     Logger.error("[WebSync:Santander] " + getLogMethod + "DialogAskMTAN fehlerhaft:" + ExceptionUtils.getStackTrace(error));
                     throw new Exception("DialogAskMTAN fehlerhaft: " + error.getMessage());
                  } catch (Exception error) {
                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "abortButton",
                           "//button[contains(.,'Abbrechen')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception abort) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(abort));
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "yesButton",
                           "//button[contains(.,'Ja')]",
                           WebUtils.LOADER_CATCHSTRING,
                           WebUtils.LOADER_EXCLUSIONS,
                           WebUtils.LOADER_PATH,
                           WebUtils.LOADER_TEXT,
                           true
                        );
                     } catch (Exception abort) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(abort));
                     }

                     isSelfException = true;
                     throw new Exception("Angabe der mTAN vom Benutzer abgebrochen oder DialogAskMTAN fehlerhaft: " + ExceptionUtils.getStackTrace(error));
                  } finally {
                     if (currentSourceToView.contains("syncWebClient")) {
                        try {
                           FileUtils.forceDelete(new File(currentSourceToView).getParentFile());
                        } catch (Exception error) {
                           Logger.error("[WebSync:Santander] " + getLogMethod + "Löschen der Sichtkontrolle fehlgeschlagen: " + error.getMessage());
                        }
                     }
                  }

                  WebProgressMonitor.log("Authentifiziere Auftrag mit angegebener mTAN ...");
                  String tanInputPath = "//input[@id='otp-input']";
                  String submitTanPath = "//button[contains(@class,'SigningOverlay')][2]";
                  String detectTANformPath = "//div[contains(@class,'SigningOverlay')]//p[contains(.,'SMS')]";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "mobileTAN als aktivtives 2FA-Sicherheitsverfahren erkannt ...");
                  WebElement tanInput1 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[1]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput1: " + tanInput1);
                  WebElement tanInput2 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[2]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput2: " + tanInput2);
                  WebElement tanInput3 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[3]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput3: " + tanInput3);
                  WebElement tanInput4 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[4]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput4: " + tanInput4);
                  WebElement tanInput5 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[5]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput5: " + tanInput5);
                  WebElement tanInput6 = seleniumWebDriver.findElement(By.xpath("(" + tanInputPath + ")[6]"));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "tanInput6: " + tanInput6);
                  new Actions(seleniumWebDriver)
                     .click(tanInput1)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput1.sendKeys(new CharSequence[]{text2.substring(0, 1)});
                  new Actions(seleniumWebDriver)
                     .click(tanInput2)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput2.sendKeys(new CharSequence[]{text2.substring(1, 2)});
                  new Actions(seleniumWebDriver)
                     .click(tanInput3)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput3.sendKeys(new CharSequence[]{text2.substring(2, 3)});
                  new Actions(seleniumWebDriver)
                     .click(tanInput4)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput4.sendKeys(new CharSequence[]{text2.substring(3, 4)});
                  new Actions(seleniumWebDriver)
                     .click(tanInput5)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput5.sendKeys(new CharSequence[]{text2.substring(4, 5)});
                  new Actions(seleniumWebDriver)
                     .click(tanInput6)
                     .sendKeys(new CharSequence[]{Keys.CLEAR})
                     .sendKeys(new CharSequence[]{Keys.END})
                     .sendKeys(new CharSequence[]{Keys.BACK_SPACE})
                     .perform();
                  tanInput6.sendKeys(new CharSequence[]{text2.substring(5, 6)});

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "submitTAN",
                        submitTanPath,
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
               } catch (Exception error) {
                  if (isSelfException) {
                     throw new Exception(error.getMessage());
                  }

                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }
            } else {
               if (!getSecAuthMeth().equals("bankingApp")) {
                  isSelfException = true;
                  throw new Exception("Beim Login erkanntes 2FA-Verfahren nicht bekannt (" + EntwicklerHinweis.TEXT + ")");
               }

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
                  WebDialogs.askBankingAppforTransaction(userInfoText, currentSourceToView, "institutlogo-santanderconsumerbank.png");
                  Logger.info("[WebSync:Santander] " + getLogMethod + "Auftrag wird abgesendet und somit die Banking-APP-Freigabe angefordert ...");

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "sendButton",
                        "//button[contains(@class,'transfer__primaryBtn')]",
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
                     seleniumWebDriver.findElement(By.xpath(wrongPurpEntryPath));
                     String formatedMessageText = "Bitte geben Sie als Verwendungszweck die 16-stellige Kreditkartennummer an.";
                     WebDialogs.error(
                        "(Werte im Überweisungsformular sind fehlerhaft)\n\nFehlermeldung(en) der Santander Consumer Bank AG:\n\n\n" + formatedMessageText,
                        "institutlogo-santanderconsumerbank.png"
                     );
                     isSelfException = true;
                     throw new Exception("(Werte im Überweisungsformular sind fehlerhaft) Fehlermeldung(en) des Servers: " + formatedMessageText.trim());
                  } catch (TimeoutException | NoSuchElementException notFounderrx) {
                     Logger.info(
                        "[WebSync:Santander] " + getLogMethod + "OK. Überweisung-Form wurde wohl passend ausgefüllt, kein bekannter Hinweis-Text gefunden..."
                     );

                     try {
                        String detectTANformPath = "//div[contains(@class,'SigningOverlay')]//p[contains(.,'SantanderSign')]";
                        wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
                        Logger.debug("[WebSync:Santander] " + getLogMethod + "Banking-App als abfragendes 2FA-Sicherheitsverfahren erkannt");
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
                              Logger.info("[WebSync:Santander] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                              Thread.sleep(3000L);
                              rounds++;
                           }

                           if (rounds >= 39) {
                              isSelfException = true;
                              throw new Exception(
                                 "Banking-App Authentifizierung auch nach 120 Sekunden nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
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
                        WebUtils.checkSeleniumResponseHasError(
                           pageResponse, seleniumWebDriver
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(error.getMessage());
                     }
                  } catch (Exception error) {
                     if (isSelfException) {
                        throw new Exception(error.getMessage());
                     }

                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }
               } catch (OperationCanceledException error) {
                  if (isSelfException) {
                     throw new Exception(error.getMessage());
                  }

                  isSelfException = true;
                  if (ExceptionUtils.getRootCauseStackTrace(error)[0].contains("OperationCanceledException")) {
                     throw new Exception("Anfrage der Banking-APP-Freigabe vom Benutzer abgebrochen (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Santander] " + getLogMethod + "DialogAskBankingApp fehlerhaft:" + ExceptionUtils.getStackTrace(error));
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
                        Logger.error("[WebSync:Santander] " + getLogMethod + "Löschen der Sichtkontrolle fehlgeschlagen: " + error.getMessage());
                     }
                  }
               }
            }

            WebProgressMonitor.setPercentComplete(70);
            String successTrans = "//p[contains(.,'Ihr Auftrag wird ausgeführt')]";

            try {
               Logger.debug(
                  "[WebSync:Santander] "
                     + getLogMethod
                     + "Auftrag wohl erfolgreich: "
                     + wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successTrans)))
               );
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (TimeoutException | NoSuchElementException notFounderrx) {
               throw new Exception(
                  "Erfolgreiche Ausführung des Auftrags konnte nicht bestätigt werden! Bitte online prüfen. Wenn doch ausgeführt, " + EntwicklerHinweis.TEXT
                     + ExceptionUtils.getStackTrace(notFounderrx)
               );
            } catch (Exception error) {
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "mainButton",
                  "//button[contains(@class,'MuiButton-root')]",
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

            WebProgressMonitor.setPercentComplete(85);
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
