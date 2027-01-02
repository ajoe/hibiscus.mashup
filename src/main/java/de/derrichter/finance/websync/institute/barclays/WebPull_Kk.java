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
package de.derrichter.finance.websync.institute.barclays;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.ExcelTextUtils; // Fork 1.0.9: Excel-Lesen in ExcelTextUtils zentralisiert
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder; // Fork 1.0.24
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException; // Fork 1.0.26
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPull_Kk {
   /** Fork 1.0.24: liest eine vorgemerkte Zeile; eine unlesbare Zeile darf den Abruf nicht stören. */
   static void addVormerkung(List<Map<String, String>> vormerkungen, String[] zeile) {
      try {
         double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(zeile[3].replaceAll("-", "")));
         if (!StringCharUtils.shrinkString(zeile[3]).contains("+")) {
            betrag = betrag * -1.0;
         }

         String[] datum = zeile[1].split("\\.");
         Map<String, String> umsatz = new HashMap<>();
         umsatz.put("datum", LocalDate.of(Integer.parseInt(datum[2]), Integer.parseInt(datum[1]), Integer.parseInt(datum[0])).toString());
         umsatz.put("betrag", Double.toString(betrag));
         umsatz.put("zweck", StringCharUtils.shrinkString(zeile[4]));
         umsatz.put("art", StringCharUtils.shrinkString(zeile[5]));
         umsatz.put("inhaber", StringCharUtils.shrinkString(zeile[11]));
         vormerkungen.add(umsatz);
      } catch (Exception e) {
         Logger.warn("[WebSync:Barclays] vorgemerkter Umsatz nicht lesbar, wird ausgelassen: " + e.getClass().getSimpleName());
      }
   }

   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String unterkonto,
      String fromDateSimple,
      String toDateSimple,
      List<Map<String, String>> vormerkungen // Fork 1.0.24: nimmt vorgemerkte Umsätze auf; null = nicht gewünscht
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(20L));
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      WebDriverWait wait5 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(5L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      String formatedKontonummer = StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer);

      try {
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils_Kk.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Check ob in der Kontoübersicht die Kontonummer enthalten ist ...");
         Logger.trace("[WebSync:Barclays] " + getLogMethod + "checkAccountNr (formated): " + formatedKontonummer);

         try {
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'" + formatedKontonummer + "')]")));
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "OK - Kontonummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception("Abbruch: Ihre angegebene Kontonummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Barclays] ",
            "Barclays Bank Ireland PLC Hamburg",
            "institutlogo-barclaysvisa.png",
            WebUtils_Kk.COOKIE_DETECT_PATH,
            WebUtils_Kk.COOKIE_ACCEPT_PATH,
            WebUtils_Kk.LOADER_CATCHSTRING,
            WebUtils_Kk.LOADER_EXCLUSIONS,
            WebUtils_Kk.LOADER_PATH,
            WebUtils_Kk.LOADER_TEXT
         );
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Check ob der Karten-Tab gewechselt werden muss...");
         String cardBoxPath = "//*[@id='IBANTitleLabel']//label[contains(.,'"
            + formatedKontonummer
            + "')]//ancestor::*[contains(@class,'single-product-container') or contains(@id,'tabModel')]";
         String tabID = "";
         boolean tabIsActive = true;

         try {
            tabID = seleniumWebDriver.findElement(By.xpath(cardBoxPath)).getAttribute("tab-id");
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "current tabID: " + tabID);
            String tabClass = seleniumWebDriver.findElement(By.xpath(cardBoxPath)).getAttribute("class");
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "current tabClass: " + tabClass);
            if (!tabClass.contains("active")) {
               tabIsActive = false;
            }
         } catch (TimeoutException | NoSuchElementException noTab) {
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "keine Tab-ID gefunden, ist wohl Single-Container: " + noTab.getMessage());
         }

         try {
            if (!StringCharUtils.isNullOrEmptyOrNothing(tabID) && !tabIsActive) {
               Logger.info("[WebSync:Barclays] " + getLogMethod + "Angefragter Tab nicht aktiv, es wird gewechselt...");
               String tabXpath = "//button[@aria-controls='" + tabID + "']";
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(tabXpath)));
               seleniumWebDriver.findElement(By.xpath(tabXpath)).click();
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            }
         } catch (Exception tabChange) {
            isSelfException = true;
            throw new Exception("Tab-Wechsel fehlgeschlagen: " + ExceptionUtils.getStackTrace(tabChange));
         }

         double amount = Double.NaN;
         double availableAmount = Double.NaN;

         try {
            String amountText = seleniumWebDriver.findElement(By.xpath("(" + cardBoxPath + "//vc-amount-label//label)[1]")).getText();
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "amountText: " + amountText);
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Kartensaldo' fehlgeschlagen: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            String availableAmountText = seleniumWebDriver.findElement(By.xpath("(" + cardBoxPath + "//vc-amount-label//label)[2]")).getText();
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "availableAmountText: " + availableAmountText);
            availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Verfügbarer Betrag' fehlgeschlagen: " + ExceptionUtils.getStackTrace(error));
         }

         String transPagePath = cardBoxPath + "//a[@id='TransactionOverviewMenuLabel-btn-box']";
         Logger.trace("[WebSync:Barclays] " + getLogMethod + "transPagePath: " + transPagePath);

         try {
            boolean linkPresent = true;
            int round = 1;

            do {
               WebElement transPageLink = seleniumWebDriver.findElement(By.xpath(transPagePath));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "transPageLink: " + transPageLink);

               try {
                  // Fork 1.0.26: inneres try entfernt, der äußere catch meldet dasselbe (Issue #42)
                  JavascriptExecutor jsExecutor = (JavascriptExecutor)seleniumWebDriver;
                  jsExecutor.executeScript("window.scrollTo(document.body.scrollHeight,1920)", new Object[0]);
                  jsExecutor.executeScript("arguments[0].scrollIntoView(true);", new Object[]{transPageLink});
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(transPagePath)));
                  SeleniumUtils.scrollElementInMiddleOfScreen(seleniumWebDriver, transPagePath);
                  Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, transPageLink); // Fork 1.0.24: Issue #42
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  // Fork 1.0.26: Der Wechsel zur Umsatzseite dauert teils länger als die bisherigen 2 Sekunden (Issue #42)
                  Formularfelder.verschwindet(seleniumWebDriver, By.xpath(transPagePath), Duration.ofSeconds(10L));
               } catch (NoSuchElementException | StaleElementReferenceException | TimeoutException seiteGewechselt) {
                  // Fork 1.0.26: Der Link verschwand während eines weiteren Versuchs, die Prüfung danach entscheidet (Issue #42)
                  Logger.debug("[WebSync:Barclays] " + getLogMethod + "Link zur Umsatzseite ist nicht mehr da: " + seiteGewechselt.getClass().getSimpleName());
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               try {
                  seleniumWebDriver.findElement(By.xpath(transPagePath));
                  round++;
               } catch (Exception error) {
                  linkPresent = false;
               }

               if (round > 15) {
                  isSelfException = true;
                  throw new Exception("Die Umsatzseite konnte auch nach 15 Versuchen nicht aufgerufen werden. " + EntwicklerHinweis.TEXT);
               }
            } while (linkPresent);

            // Fork 1.0.26: erst weiter, wenn die Umsatzseite oder ihre TAN-Abfrage zu sehen ist (Issue #42)
            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//vc-otp-box[@id='TransactionViewOTP'] | //select[contains(@id,'DateRangeSelector')]")));
            } catch (TimeoutException unbekannteSeite) {
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "Umsatzseite noch nicht vollständig: " + unbekannteSeite.getClass().getSimpleName());
            }

            pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils_Kk.checkSeleniumResponseHasError(
                  pageAfterLoginResponse, seleniumWebDriver
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (TimeoutException | NoSuchElementException openTransPage) {
            isSelfException = true;
            throw new Exception(
               "Link von Umsatzübersicht kann nicht gefunden werden. Vermutlich unbekannte Meldung auf der Homepage. Bitte im Online-Banking prüfen. Ist dort nichts zu sehen: " + EntwicklerHinweis.TEXT + "\n" // Fork 1.0.24: GitHub statt Forum
                  + ExceptionUtils.getStackTrace(openTransPage)
            );
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Barclays] ",
            "Barclays Bank Ireland PLC Hamburg",
            "institutlogo-barclaysvisa.png",
            WebUtils_Kk.COOKIE_DETECT_PATH,
            WebUtils_Kk.COOKIE_ACCEPT_PATH,
            WebUtils_Kk.LOADER_CATCHSTRING,
            WebUtils_Kk.LOADER_EXCLUSIONS,
            WebUtils_Kk.LOADER_PATH,
            WebUtils_Kk.LOADER_TEXT
         );
         String tanArt = "mobileTAN";
         String detectTANformPath = "//vc-otp-box[@id='TransactionViewOTP']";
         String secTextPath = "//vc-label[@vb-id='CheckOTPInstruction' or @vb-id='SmsSentLabel'or @vb-id='MobileNumberLabel' or @id='CheckOTPInstruction' or @id='SmsSentLabel'or @id='MobileNumberLabel']";
         // Fork 1.0.12: Die Bank erzeugt die ID des TAN-Felds zur Laufzeit (die alte
         // OTPPassword-Full-field gibt es nicht mehr); das erste Texteingabefeld der TAN-Maske
         // wird gesucht, dabei bevorzugt autocomplete="one-time-code" (Issue #19).
         String tanInputPath = "(//vc-otp-box[@id='TransactionViewOTP']//input[@autocomplete='one-time-code' or @type='text' or not(@type)])[1]";
         String submitTanPath = "//vc-button-group[@id='OtpModalButtonGroup']//button[@id='btn-NextButton']";
         boolean retryInput = false;
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Gefundene Abfrage mit xPathExpression des "
                  + tanArt
                  + "-Verfahren: "
                  + wait5.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
            );
            Logger.info("[WebSync:Barclays] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            do {
               String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")[1]")).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-barclaysvisa.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Barclays] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});

               try {
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(submitTanPath)));
                  Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.xpath(submitTanPath))); // Fork 1.0.24: Issue #42
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               Thread.sleep(1000L);
               String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils_Kk.checkSeleniumResponseHasError(
                     pageAfter2FLoginResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               // Fork 1.0.25: Die TAN-Maske bleibt stehen, bis die Bank die TAN geprüft hat. Bisher fragte der Abruf
               // nach wenigen Sekunden erneut, obwohl die TAN angenommen war (Issue #42).
               retryInput = !Formularfelder.verschwindet(seleniumWebDriver, By.xpath(detectTANformPath), Formularfelder.TAN_PRUEFUNG);
               if (retryInput) {
                  try {
                     WebUtils_Kk.checkSeleniumResponseHasError(seleniumWebDriver.getPageSource(), seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            } while (retryInput);
         } catch (TimeoutException noSecondSec) {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                  + noSecondSec.getMessage()
            );
         }

         String selectPath = "//select[contains(@id,'DateRangeSelector')]";
         String selectOptionPath = "(//select[contains(@id,'DateRangeSelector')]//option[contains(.,'Zeitraum') or contains(.,'Select Date Range')])[last()]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(selectPath)));
         Select periodSelect = new Select(seleniumWebDriver.findElement(By.xpath(selectPath)));
         JavascriptExecutor jsExecutor = (JavascriptExecutor)seleniumWebDriver;
         WebElement selectOption = seleniumWebDriver.findElement(By.xpath(selectOptionPath));
         String selectOptionText = selectOption.getText().trim();
         jsExecutor.executeScript("arguments[0].scrollIntoView(true);", new Object[]{selectOption});
         periodSelect.selectByVisibleText(selectOptionText);
         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils_Kk.LOADER_PATH, WebUtils_Kk.LOADER_TEXT, true);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Barclays] ",
            "Barclays Bank Ireland PLC Hamburg",
            "institutlogo-barclaysvisa.png",
            WebUtils_Kk.COOKIE_DETECT_PATH,
            WebUtils_Kk.COOKIE_ACCEPT_PATH,
            WebUtils_Kk.LOADER_CATCHSTRING,
            WebUtils_Kk.LOADER_EXCLUSIONS,
            WebUtils_Kk.LOADER_PATH,
            WebUtils_Kk.LOADER_TEXT
         );
         String dateNowSimple = null;
         if (StringCharUtils.isNullOrEmptyOrNothing(toDateSimple)) {
            dateNowSimple = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
            toDateSimple = dateNowSimple;
         }

         try {
            String fromInputPath = "//input[contains(@id,'StartDate')]";
            String toInputPath = "//input[contains(@id,'EndDate')]";
            String filterButtonPath = "//button[@id='btn-NextButton']";
            seleniumWebDriver = SeleniumUtils.fillDateRangeSearchFields(
               seleniumWebDriver,
               getLogMethod,
               "Barclays Bank Ireland PLC Hamburg",
               "institutlogo-barclaysvisa.png",
               fromDateSimple,
               toDateSimple,
               fromInputPath,
               toInputPath,
               filterButtonPath,
               false,
               WebUtils_Kk.LOADER_CATCHSTRING,
               WebUtils_Kk.LOADER_EXCLUSIONS,
               WebUtils_Kk.LOADER_PATH,
               WebUtils_Kk.LOADER_TEXT
            );
         } catch (Exception searchError) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(searchError));
         }

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils_Kk.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Gefundene Abfrage mit xPathExpression des "
                  + tanArt
                  + "-Verfahren: "
                  + wait5.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
            );
            Logger.info("[WebSync:Barclays] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            try {
               String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")[1]")).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-barclaysvisa.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Barclays] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
            } catch (Exception tanInputError) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler (Tan-Eingabe): " + ExceptionUtils.getStackTrace(tanInputError));
            }

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(submitTanPath)));
               Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.xpath(submitTanPath))); // Fork 1.0.24: Issue #42
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils_Kk.checkSeleniumResponseHasError(
                  pageAfter2FLoginResponse, seleniumWebDriver
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (TimeoutException | NoSuchElementException noSecondSec) {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                  + noSecondSec.getMessage()
            );
         }

         String transData = "Automatisch generierter Kontoauszug für ein Konto der Barclays Bank Ireland PLC Hamburg\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\nVerfügbarer Betrag:;"
            + availableAmount
            + "\n";
         boolean haveNewTrans = false;

         try {
            String notFoundStringPath = "//label[contains(.,'Leider keine Treffer') or contains(.,'No results found')]";
            wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(notFoundStringPath)));
            if (seleniumWebDriver.findElement(By.xpath(notFoundStringPath)) == null) {
               throw new Exception("wait error");
            }

            transData = transData + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               "[WebSync:Barclays] xpath //label[contains(.,'Leider keine Treffer') or contains(.,'No results found')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
         }

         File downloadedFile = null;
         String doctext = null;
         String[][] excelZellen = null; // Fork 1.0.24: Zellen direkt lesen, Semikolon im Text verschob die Spalten
         String doctype = "";
         boolean localTest = false;
         if (localTest) {
            haveNewTrans = true;
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.xlsx";
            downloadedFile = new File(docFixTempFilePath);
         }

         if (haveNewTrans || localTest) {
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest) {
                  String downloadDocumentPath = "//button[@aria-label='Export document']";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadDocumentPath)));
                  WebElement downloadDocument = seleniumWebDriver.findElement(By.xpath(downloadDocumentPath));
                  JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
                  jse.executeScript("scroll(0, 0);", new Object[0]);

                  try {
                     Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, downloadDocument); // Fork 1.0.24: Issue #42
                     SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  Thread.sleep(2000L);
                  String downloadButtonPath = "//button[@id='btn-btnExcel']";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadButtonPath)));
                  Thread.sleep(2000L);
                  WebElement downloadButton = seleniumWebDriver.findElement(By.xpath(downloadButtonPath));
                  jse = (JavascriptExecutor)seleniumWebDriver;
                  jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{downloadButton});

                  try {
                     Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, downloadButton); // Fork 1.0.24: Issue #42
                     SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  Logger.debug("[WebSync:Barclays] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

                  do {
                     Thread.sleep(500L);
                     int waiter = 0;

                     do {
                        downloadedFile = FileSysUtils.lastFileModified(BrowserFactory.downloadDir());
                        if (downloadedFile == null) {
                           Thread.sleep(1000L);
                           waiter++;
                        }
                     } while (downloadedFile == null && waiter < 30);

                     if (downloadedFile == null || !downloadedFile.exists()) {
                        isSelfException = true;
                        throw new Exception(
                           "Download eines Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                              + System.getProperty("chromium.root.path")
                              + "' und '"
                              + BrowserFactory.downloadDir()
                              + "' eintragen"
                        );
                     }
                  } while (downloadedFile.getAbsolutePath().endsWith(".crdownload") || downloadedFile.getAbsolutePath().endsWith(".tmp"));
               }

               Logger.debug("[WebSync:Barclays] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               doctype = downloadedFile.getAbsolutePath().substring(downloadedFile.getAbsolutePath().lastIndexOf(".") + 1).toUpperCase();
               if (!doctype.toLowerCase().equals("txt")
                  && !doctype.toLowerCase().equals("htm")
                  && !doctype.toLowerCase().equals("html")
                  && !doctype.toLowerCase().equals("asp")
                  && !doctype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "wrong downloaded file: "
                        + downloadedFile.getAbsolutePath()
                        + " / Falscher Dateityp, versuche es nochmals ..."
                  );
                  downloadCount++;
                  downloadedFileIsFalse = true;
               }

               if (downloadCount >= 4) {
                  isSelfException = true;
                  throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert");
               }
            } while (downloadedFileIsFalse);

            Logger.debug("[WebSync:Barclays] " + getLogMethod + "[downloaded " + doctype + "-FILE]: " + downloadedFile);
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "Erzeuge einen Kontoauszug aus dem " + doctype + "-Dokument ...");

            try {
               // Fork 1.0.9: Leseablauf jetzt in ExcelTextUtils (statt drei Instituten derselbe Code).
               // Barclays-Kreditkarte liest ohne shrinkString. doctext ist hier noch null – der
               // Originalcode hat "doctext = doctext + …" gerechnet, die Ausgabe beginnt deshalb bis
               // heute mit dem Wort "null". Genau so bleibt es.
               String excelText = ExcelTextUtils.getSheetAsText(downloadedFile, false);
               if (!excelText.isEmpty()) {
                  doctext = doctext + excelText;
               }
               excelZellen = ExcelTextUtils.getSheetAsMatrix(downloadedFile); // Fork 1.0.24
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Beim Lesen der hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.trace(
               "[WebSync:Barclays] " + getLogMethod + "getDataExport: soeben abgeholte und ausgelesene " + doctype + "-Rechnung (text): \n" + doctext
            );
            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            Logger.trace(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            transData = doctext;
         }

         Logger.trace(
            "[WebSync:Barclays] "
               + getLogMethod
               + "transData: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n======================= END DATA =======================\n"
         );
         String[] dataResponse = new String[]{doctext, Double.toString(amount)};
         // Fork 1.0.24: heruntergeladene Auswertung nicht mehr über den strichpunkt-getrennten Text zerlegen
         String[][] matrixArrayData = excelZellen != null ? excelZellen : StringCharUtils.data2matrixArray(transData.replace("\"", "\\\""), '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Auslesen des " + doctype + "-Kontoauszugs im Zeitraum ...");
         int unbookedTransCount = 0;

         for (int i = 0; i < matrixArrayData.length; i++) {
            try {
               if (matrixArrayData[i] == null || StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][1])) {
                  continue;
               }

               Logger.trace(
                  "[WebSync:Barclays] "
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );
               String[] checkColumn = matrixArrayData[i][1].split("\\.");
               float testnumber = Float.parseFloat(checkColumn[0]);
               testnumber = Float.parseFloat(checkColumn[1]);
               testnumber = Float.parseFloat(checkColumn[2]);
            } catch (NumberFormatException e) {
               continue;
            } catch (ArrayIndexOutOfBoundsException e) {
               Logger.trace("[WebSync:Barclays] " + getLogMethod + e.toString());
               continue;
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][6]) && matrixArrayData[i][6].toLowerCase().contains("vorgemerkt")) {
               Logger.debug("[WebSync:Barclays] Umsatzzeile beinhaltet einen 'vorgemerkten' Umsatz und wird ausgelassen!");
               unbookedTransCount++;
               if (vormerkungen != null) { // Fork 1.0.24: vorgemerkte Umsätze auf Wunsch weitergeben
                  addVormerkung(vormerkungen, matrixArrayData[i]);
               }
            } else {
               Logger.trace("[WebSync:Barclays] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ...");

               try {
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "Zeile der "
                        + doctype
                        + "-Kontoübersicht die nun verarbeitet wird: "
                        + Arrays.toString(matrixArrayData[i])
                  );
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayData[i][1].split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][2])) {
                     arrayvaluta = matrixArrayData[i][2].split("\\.");
                  } else {
                     arrayvaluta = matrixArrayData[i][1].split("\\.");
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  Double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][3].replaceAll("-", "")));
                  if (!StringCharUtils.shrinkString(matrixArrayData[i][3]).contains("+")) {
                     betrag = betrag * -1.0;
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][5]);
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][4])) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayData[i][4]));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  String kommentarText = "";
                  String originalAmount = StringCharUtils.shrinkString(matrixArrayData[i][8]);
                  String land = StringCharUtils.shrinkString(matrixArrayData[i][10]);
                  String cardOwner = StringCharUtils.shrinkString(matrixArrayData[i][11]);
                  String cardNumber = StringCharUtils.shrinkString(matrixArrayData[i][7]);
                  String cardType = StringCharUtils.shrinkString(matrixArrayData[i][12]);
                  String payType = StringCharUtils.shrinkString(matrixArrayData[i][13]);
                  if (!StringCharUtils.isNullOrEmptyOrNothing(originalAmount) && !originalAmount.contains("€")) {
                     kommentarText = "Originalbetrag: " + originalAmount;
                     if (!StringCharUtils.isNullOrEmptyOrNothing(land)) {
                        kommentarText = kommentarText + " (Land: " + land + ")";
                     }
                  }

                  if (!StringCharUtils.isNullOrEmptyOrNothing(cardOwner)) {
                     if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                        kommentarText = kommentarText + "\n\n";
                     }

                     kommentarText = kommentarText + "Karteninhaber(in): " + cardOwner;
                  }

                  if (!StringCharUtils.isNullOrEmptyOrNothing(cardNumber)) {
                     if (!StringCharUtils.isNullOrEmptyOrNothing(originalAmount) && StringCharUtils.isNullOrEmptyOrNothing(cardOwner)) {
                        kommentarText = kommentarText + "\n\n";
                     } else {
                        kommentarText = kommentarText + "\n";
                     }

                     kommentarText = kommentarText + "Kartennummer: " + cardNumber;
                     if (!StringCharUtils.isNullOrEmptyOrNothing(cardType)) {
                        kommentarText = kommentarText + " (" + cardType + ")";
                     }
                  }

                  if (!StringCharUtils.isNullOrEmptyOrNothing(payType) && String.valueOf(betrag).contains("-")) {
                     if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                        kommentarText = kommentarText + "\n\n";
                     }

                     kommentarText = kommentarText + "Kontaktlose Bezahlung: " + payType;
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(kommentarText);
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayData[i][0]));
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                  );
                  arrayRowCount++;
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(error));
               }
            }
         }

         Logger.info("[WebSync:Barclays] " + getLogMethod + "Anzahl an ungebuchten Transaktionen die nicht übernommen wurden: " + unbookedTransCount);
         if (unbookedTransCount == 1) {
            WebProgressMonitor.log("Info: Es wurde 'eine' vorgemerkte Transaktion (noch) nicht in den Kontoauszug übernommen");
         } else if (unbookedTransCount > 1) {
            WebProgressMonitor.log("Info: Es wurden '" + unbookedTransCount + "' vorgemerkte Transaktionen (noch) nicht in den Kontoauszug übernommen");
         }

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
            transactionDataList, false, "needTransPurpFusion"
         );
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "Barclays", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
         );
         sortetBankArrayListAndData.addAll(sortetTransactionDataList);
         return sortetBankArrayListAndData;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(formatedKontonummer, "**** **** **"));
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error).replace(formatedKontonummer, "**** **** **"));
         }
      }
   }
}
