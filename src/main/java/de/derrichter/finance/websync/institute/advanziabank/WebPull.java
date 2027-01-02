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
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String bankArt,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      boolean isSelfException = false;

      try {
         // Fork 1.0.17: neues Kundenportal ohne Suchformular und mit anderem Aufbau (Issue #25)
         if (NeuesPortal.istAktiv(seleniumWebDriver)) {
            try {
               return NeuesPortal.getTransData(seleniumWebDriver, bankArt, fromDateSimple, toDateSimple);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Abruf aus dem neuen Kundenportal fehlgeschlagen: " + error.getMessage(), error);
            }
         }
         // Fork 1.0.19: neues Kundenportal des Tagesgelds (mein.advanziakonto.com)
         if (TagesgeldPortal.istAktiv(seleniumWebDriver)) {
            try {
               return TagesgeldPortal.getTransData(seleniumWebDriver, bankArt, fromDateSimple, toDateSimple);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Abruf aus dem neuen Tagesgeld-Kundenportal fehlgeschlagen: " + error.getMessage(), error);
            }
         }

         double availableAmount = 0.0;
         double unbookedAmount = 0.0;
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            WebUtils.getLogoPath(bankArt),
            "#usercentrics-root,#focus-lock-id",
            "button[data-testid='uc-accept-all-button']",
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountDetailsButton",
               "//div[contains(@class,'product-item-content')]//span",
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (!bankArt.equals("Tagesgeld")) {
            try {
               seleniumWebDriver.findElement(By.xpath("//div[contains(.,'Saldo')]"));
            } catch (Exception waiterror) {
               isSelfException = true;
               throw new Exception("Auf der Seite konnte kein 'Aktuell gebuchter Saldo' gefunden werden. Falsche oder andere Seite");
            }
         }

         String amountText = "";
         String availableAmountText = "";

         double amount;

         try {
            if (!bankArt.equals("Tagesgeld")) {
               String amountPath = "(//div[@data-role='credit-limit-owed-value']/bb-amount-ui)[1]";
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountPath)));
               amountText = seleniumWebDriver.findElement(By.xpath(amountPath)).getText().trim();
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "amountText: " + amountText);
               availableAmountText = seleniumWebDriver.findElement(By.xpath("//bb-amount-ui[@data-role='credit-limit-attribute-value']")).getText().trim();
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "availableAmountText: " + availableAmountText);
            } else {
               String amountPath = "(//bb-amount-ui)[1]";
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountPath)));
               amountText = seleniumWebDriver.findElement(By.xpath(amountPath)).getText().trim();
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "amountText: " + amountText);
            }

            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "amount: " + amount);
            if (!bankArt.equals("Tagesgeld")) {
               availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "availableAmount: " + availableAmount);
            } else {
               availableAmount = amount;
            }

            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Amount: " + amount);
         } catch (Exception noAmount) {
            isSelfException = true;
            throw new Exception("Auslesen des Kontostands fehlerhaft: " + ExceptionUtils.getStackTrace(noAmount));
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            WebUtils.getLogoPath(bankArt),
            "#usercentrics-root,#focus-lock-id",
            "button[data-testid='uc-accept-all-button']",
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "filterButton",
               "//button[contains(.,'Filter')]",
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String fromDateInputPath = "//input[@id='bb_input_1']";
         String endDateInputPath = "//input[@id='bb_input_2']";
         String searchButtunPath = "//button[contains(@title,'Bestätigen')]";
         SeleniumUtils.fillDateRangeSearchFields(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            "institutlogo-advanziabank.png",
            fromDateSimple,
            toDateSimple,
            fromDateInputPath,
            endDateInputPath,
            searchButtunPath,
            false,
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );
         amountText = "Automatisch generierter Kontoauszug für ein Konto der "
            + WebUtils.getLongName(bankArt)
            + "\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\n";
         availableAmountText = "";
         fromDateInputPath = "";
         endDateInputPath = "";
         boolean haveNewTrans = false;
         File downloadedFile = null;
         String pdftext = null;

         try {
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(text(),'Keine Ergebnisse')]")));
            amountText = amountText + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               WebUtils.getLogIdent(bankArt)
                  + "xpath //div[contains(text(),'Keine Ergebnisse')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
         }

         if (haveNewTrans) {
            String exportMenuPath = "//button[contains(@aria-label,'export')]";
            SeleniumUtils.scrollElementInMiddleOfScreen(seleniumWebDriver, exportMenuPath);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "exportMenu",
                  exportMenuPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "pdfDownload",
                  "//a[contains(.,'PDF')]",
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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
                     "Download des Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                        + System.getProperty("chromium.root.path")
                        + "' und '"
                        + BrowserFactory.downloadDir()
                        + "' eintragen"
                  );
               }
            } while (downloadedFile.getAbsolutePath().endsWith(".crdownload") || downloadedFile.getAbsolutePath().endsWith(".tmp"));

            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
            MemoryUsageSetting memUsageSetting = MemoryUsageSetting.setupTempFileOnly();
            PDDocument pdf = Loader.loadPDF(downloadedFile);
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "[PDDocument.load FILE]: " + pdf);
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Erzeuge einen Kontoauszug aus PDF ...");

            try {
               PDFTextStripper stripper = new PDFTextStripper();
               stripper.setWordSeparator(";");
               stripper.setSortByPosition(true);
               pdftext = stripper.getText(pdf);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Beim Lesen der PDF hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.trace(
               WebUtils.getLogIdent(bankArt) + getLogMethod + "getDataExport: soeben abgeholte und gestrippte PDF (aktuelleTransaktionen): \n" + pdftext
            );
            pdf.close();
            FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
            fromDateInputPath = TextUmwandlung.unescapeHtml4(fromDateInputPath + "\n" + pdftext);
            int idxPageFooter = fromDateInputPath.indexOf("Page ");
            Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "idxPageFooter: " + idxPageFooter);
            int idxPageFooterEnd = fromDateInputPath.indexOf(";Amount", idxPageFooter);
            Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "idxPageFooterEnd: " + idxPageFooterEnd);

            do {
               if (idxPageFooter > 0 && idxPageFooterEnd > idxPageFooter) {
                  fromDateInputPath = fromDateInputPath.substring(0, idxPageFooter) + fromDateInputPath.substring(idxPageFooterEnd + 8);
               } else if (idxPageFooter > 0) {
                  fromDateInputPath = fromDateInputPath.substring(0, idxPageFooter);
               }

               idxPageFooter = fromDateInputPath.indexOf("Page ");
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "idxPageFooter: " + idxPageFooter);
               idxPageFooterEnd = fromDateInputPath.indexOf(";Amount", idxPageFooter);
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "idxPageFooterEnd: " + idxPageFooterEnd);
            } while (idxPageFooter > 0);

            Logger.trace(
               WebUtils.getLogIdent(bankArt) + getLogMethod + "TransDataText (aktuelle Transaktionen, Page-Footer entfernt): \n" + fromDateInputPath
            );
            amountText = amountText + fromDateInputPath;
            availableAmountText = "";
         }

         String billsLinkPath = "//a[contains(@href,'statements')]";
         WebProgressMonitor.log("Es werden alle notwendigen PDF-Abrechnungen abgerufen ... bitte warten ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "billsLink",
               billsLinkPath,
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageResponse, seleniumWebDriver, bankArt);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Rechnungs-Seite: " + error.getMessage());
         }

         billsLinkPath = "//tr[@bb-account-statement-table-row]";
         int invoiceCount = 0;

         try {
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(billsLinkPath)));
         } catch (TimeoutException | NoSuchElementException noBills) {
         }

         List<WebElement> elements = seleniumWebDriver.findElements(By.xpath(billsLinkPath));
         invoiceCount = elements.size();
         if (elements != null && invoiceCount != 0) {
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "(InvoiceCount) Es sind '" + invoiceCount + "' Rechnungen vorhanden");
            List<WebElement> billTexts = seleniumWebDriver.findElements(By.xpath(billsLinkPath + "//td[contains(@class,'cell')][1]"));
            List<WebElement> downloadButtons = seleniumWebDriver.findElements(
               By.xpath(billsLinkPath + "//td[contains(@class,'cell')]//button[contains(@data-role,'download')]")
            );

            for (int readRound = 0; readRound < invoiceCount; readRound++) {
               double MonitorPercent = 30.0 + 29.0 / invoiceCount * (readRound + 1);
               WebProgressMonitor.setPercentComplete((int)MonitorPercent);
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Es ist die '" + (readRound + 1) + "' Runde beim Rechnung auslesen");
               boolean getNextBill = true;
               PDDocument pdf = null;
               String billText = null;

               try {
                  billText = billTexts.get(readRound).getText();
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Fehler beim Auslesen des Datum-Text zu den Rechnungsdetails (siehe Log):\nLog-Eintrag:" + ExceptionUtils.getStackTrace(error)
                  );
               }

               String billDateText = billText.replace("Januar ", "3.2.");
               billDateText = billDateText.replace("J&auml;nner ", "3.2.");
               billDateText = billDateText.replace("Jänner ", "3.2.");
               billDateText = billDateText.replace("Februar ", "3.3.");
               billDateText = billDateText.replace("M&auml;rz ", "3.4.");
               billDateText = billDateText.replace("März ", "3.4.");
               billDateText = billDateText.replace("April ", "3.5.");
               billDateText = billDateText.replace("Mai ", "3.6.");
               billDateText = billDateText.replace("Juni ", "3.7.");
               billDateText = billDateText.replace("Juli ", "3.8.");
               billDateText = billDateText.replace("August ", "3.9.");
               billDateText = billDateText.replace("September ", "3.10.");
               billDateText = billDateText.replace("Oktober ", "3.11.");
               billDateText = billDateText.replace("November ", "3.12.");
               if (billDateText.contains("Dezember")) {
                  billDateText = billDateText.replace("Dezember ", "");
                  int nextYear = Integer.parseInt(billDateText) + 1;
                  billDateText = "3.1." + nextYear;
               }

               Logger.debug(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "Datum der Rechnung (Kontoübersicht) aus Listeneintrag: "
                     + billDateText
                     + " und beinhaltet die Monatsrechnung "
                     + billText
               );
               Date billDate = new SimpleDateFormat("dd.MM.yyyy").parse(billDateText);
               Date fromDate = new SimpleDateFormat("dd.MM.yyyy").parse(fromDateSimple);
               if (billDate.getTime() < fromDate.getTime()) {
                  Logger.debug(
                     "BillDateText="
                        + billDateText
                        + ";fromDateSimple="
                        + fromDateSimple
                        + " - Billdate '"
                        + billDate.getTime()
                        + "' soll nun kleiner sein als fromDate: '"
                        + fromDate.getTime()
                  );
                  Logger.info(
                     WebUtils.getLogIdent(bankArt) + "Rechnung (Kontoübersicht) liegt außerhalb des Abrufdatum ... daher kein weiterer Abruf mehr"
                  );
                  getNextBill = false;
                  break;
               }

               pdf = null;
               WebElement downloadButton = downloadButtons.get(readRound);
               Logger.debug("Link zur Rechnung: '" + downloadButton + " zur Rechnung: " + billText);

               try {
                  downloadButton.click();
                  SeleniumUtils.waitForPageLoading(
                     seleniumWebDriver, "//div[@id='loader' and not(contains(@style,'display: none;'))]", "Anfrage wird bearbeitet", true
                  );
                  Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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
                           "Download des Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                              + System.getProperty("chromium.root.path")
                              + "' und '"
                              + BrowserFactory.downloadDir()
                              + "' eintragen"
                        );
                     }
                  } while (downloadedFile.getAbsolutePath().endsWith(".crdownload") || downloadedFile.getAbsolutePath().endsWith(".tmp"));

                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               } catch (Exception pdferror) {
                  Logger.error(WebUtils.getLogIdent(bankArt) + getLogMethod + "PDF-Export fehlerhaft:\n" + ExceptionUtils.getStackTrace(pdferror));
                  throw new Exception("PDF-Export fehlerhaft: " + pdferror.getMessage());
               }

               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Erzeuge einen Kontoauszug aus Rechnung vom " + billText + " ...");
               pdf = Loader.loadPDF(downloadedFile);
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "[PDDocument.load FILE]: " + pdf);
               pdftext = null;

               try {
                  PDFTextStripper Stripper = new PDFTextStripper();
                  Stripper.setWordSeparator(";");
                  pdftext = Stripper.getText(pdf);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Beim Lesen der PDF hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
               }

               Logger.trace(WebUtils.getLogIdent(bankArt) + "getDataExport: soeben abgeholte und umgewandelte PDF-Rechnung (pdftext): \n" + pdftext);
               pdf.close();
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
               int transDataObjectStart = pdftext.indexOf("Datum;Beschreibung;");
               int transDataObjectEnd = pdftext.lastIndexOf("MINDESTBETRAG föllig am");
               int index = pdftext.indexOf("Kreditlimit", transDataObjectEnd);

               try {
                  availableAmountText = pdftext.substring(transDataObjectStart, index);
               } catch (Exception error) {
                  Logger.error(
                     WebUtils.getLogIdent(bankArt) + "transDataObject auslesen fehlerhaft: ! Stacktrace:\n" + ExceptionUtils.getStackTrace(error)
                  );
               }

               if (!getNextBill) {
                  break;
               }

               if (availableAmountText != null) {
                  availableAmountText = TextUmwandlung.unescapeHtml4(availableAmountText);
                  availableAmountText = StringCharUtils.shrinkWhitespaces(availableAmountText);
                  availableAmountText = availableAmountText.replace("AMP;", "&");
                  Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "transDataText (Rechnungsdaten): \n" + availableAmountText);
                  amountText = amountText + "\n\n\nverfügbare Rechnung für " + billText + ":\n";
                  amountText = amountText + availableAmountText;
                  endDateInputPath = endDateInputPath + availableAmountText;
                  availableAmountText = null;
               }
            }
         } else {
            amountText = amountText
               + "\n\n\nverfügbare Rechnung für Abrufzeitraum:\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine Rechnungen vorhanden";
         }

         Logger.trace(
            WebUtils.getLogIdent(bankArt)
               + getLogMethod
               + "TransData: \n\n====================== BEGIN DATA ======================\n"
               + amountText
               + "\n======================= END DATA =======================\n"
         );
         if (!amountText.contains("<html") && !amountText.contains("<head")) {
            String[] dataResponse = new String[]{amountText, Double.toString(amount)};
            String[][] matrixArrayDataCurrent = StringCharUtils.data2matrixArray(fromDateInputPath.replace("\"", "\\\""), '"', ';');
            String[][] matrixArrayDataArchiv = StringCharUtils.data2matrixArray(endDateInputPath.replace("\"", "\\\""), '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int currentArchiv = 0; currentArchiv < matrixArrayDataArchiv.length; currentArchiv++) {
               if (matrixArrayDataArchiv[currentArchiv] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataArchiv[currentArchiv][0])) {
                  Logger.trace(
                     WebUtils.getLogIdent(bankArt)
                        + getLogMethod
                        + "matrixArrayDataArchiv: Zeile Nr. "
                        + currentArchiv
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );
                  String[] checkColumn = matrixArrayDataArchiv[currentArchiv][0].split("\\.");

                  try {
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + e.toString());
                     continue;
                  }

                  if (!matrixArrayDataArchiv[currentArchiv][1].equals("ALTER SALDO")
                     && !matrixArrayDataArchiv[currentArchiv][1].equals("NEUER SALDO")
                     && !matrixArrayDataArchiv[currentArchiv][1].equals("Letzter Rechnungssaldo")) {
                     Logger.trace(
                        WebUtils.getLogIdent(bankArt) + "matrixArrayDataArchiv: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );

                     try {
                        transactionDataList.add(new ArrayList());
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(new SimpleDateFormat("dd.MM.yyyy").parse(matrixArrayDataArchiv[currentArchiv][0]));
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                        );
                        double betrag = 0.0;
                        if (matrixArrayDataArchiv[currentArchiv].length == 4) {
                           betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataArchiv[currentArchiv][3]));
                        } else {
                           betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataArchiv[currentArchiv][2]));
                        }

                        betrag *= -1.0;
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("EUR");
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                        );
                        if (String.valueOf(betrag).indexOf("-") == -1) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                        }

                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                        );
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataArchiv[currentArchiv][1])) {
                           String purpString = matrixArrayDataArchiv[currentArchiv][1];
                           if (matrixArrayDataArchiv[currentArchiv].length == 4
                              && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataArchiv[currentArchiv][2])) {
                              purpString = purpString + " " + matrixArrayDataArchiv[currentArchiv][2];
                           }

                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(purpString);
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        }

                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(currentArchiv + 1);
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                        );
                        arrayRowCount++;
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(
                           "Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(error)
                        );
                     }
                  }
               }
            }

            ArrayList copyUnsortedDataList = StringCharUtils.deepCopyMatrixArrayList(transactionDataList);
            ArrayList allDataDates = new ArrayList();
            Date newestBillDate = null;
            Date oldestBillDate = null;
            if (copyUnsortedDataList.size() > 0) {
               for (int i = 0; i < copyUnsortedDataList.size(); i++) {
                  if (i == 0) {
                     allDataDates.add(((ArrayList)copyUnsortedDataList.get(i)).get(0));
                  } else if (((Date)((ArrayList)copyUnsortedDataList.get(i)).get(0)).getTime()
                     != ((Date)((ArrayList)copyUnsortedDataList.get(i - 1)).get(0)).getTime()) {
                     allDataDates.add(((ArrayList)copyUnsortedDataList.get(i)).get(0));
                  }
               }

               Collections.sort(allDataDates);
               Collections.reverse(allDataDates);
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "bill allDataDates.size: " + allDataDates.size());
               Logger.debug(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "bill allDataDates.first: "
                     + new SimpleDateFormat("dd.MM.yyyy").format((Date)allDataDates.get(0))
               );
               Logger.debug(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "bill allDataDates.last: "
                     + new SimpleDateFormat("dd.MM.yyyy").format((Date)allDataDates.get(allDataDates.size() - 1))
               );
            } else {
               allDataDates.add(new SimpleDateFormat("dd.MM.yyyy").parse("01.01.1977"));
            }

            if (((Date)allDataDates.get(0)).getTime() < ((Date)allDataDates.get(allDataDates.size() - 1)).getTime()) {
               newestBillDate = (Date)allDataDates.get(allDataDates.size() - 1);
               oldestBillDate = (Date)allDataDates.get(0);
            } else if (((Date)allDataDates.get(0)).getTime() > ((Date)allDataDates.get(allDataDates.size() - 1)).getTime()) {
               newestBillDate = (Date)allDataDates.get(0);
               oldestBillDate = (Date)allDataDates.get(allDataDates.size() - 1);
            } else {
               newestBillDate = (Date)allDataDates.get(0);
               oldestBillDate = (Date)allDataDates.get(0);
            }

            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "newestBillDate: " + newestBillDate + " | " + newestBillDate.getTime());
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "oldestBillDate: " + oldestBillDate + " | " + oldestBillDate.getTime());

            for (int currentnext = 0; currentnext < matrixArrayDataCurrent.length; currentnext++) {
               if (matrixArrayDataCurrent[currentnext] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCurrent[currentnext][0])) {
                  Logger.trace(
                     WebUtils.getLogIdent(bankArt)
                        + getLogMethod
                        + "matrixArrayDataCurrent: Zeile Nr. "
                        + currentnext
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );
                  if (matrixArrayDataCurrent[currentnext][0].equals("Pending")) {
                     double thisamount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCurrent[currentnext][4]));
                     unbookedAmount += thisamount * -1.0;
                     Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "unbookedAmount at this time: " + unbookedAmount);
                  } else {
                     String[] checkColumn = matrixArrayDataCurrent[currentnext][0].split("/");

                     try {
                        float testnumber = Float.parseFloat(checkColumn[0]);
                        testnumber = Float.parseFloat(checkColumn[1]);
                        testnumber = Float.parseFloat(checkColumn[2]);
                     } catch (NumberFormatException e) {
                        continue;
                     } catch (ArrayIndexOutOfBoundsException e) {
                        Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + e.toString());
                        continue;
                     }

                     Date currentCSVdate = new SimpleDateFormat("MM/dd/yy").parse(matrixArrayDataCurrent[currentnext][0]);
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + getLogMethod + "currentCSVdate: " + currentCSVdate + " | " + currentCSVdate.getTime()
                     );
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + getLogMethod + "newestBillDate: " + newestBillDate + " | " + newestBillDate.getTime()
                     );
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + getLogMethod + "oldestBillDate: " + oldestBillDate + " | " + oldestBillDate.getTime()
                     );
                     if (currentCSVdate.getTime() <= newestBillDate.getTime() && currentCSVdate.getTime() >= oldestBillDate.getTime()) {
                        Logger.debug(
                           "NewestBillDate="
                              + new SimpleDateFormat("dd.MM.yyyy").format(newestBillDate)
                              + ";currentCSVdate="
                              + matrixArrayDataCurrent[currentnext][0]
                              + " --- CurrentCSVdate '"
                              + currentCSVdate.getTime()
                              + "' soll nun kleiner oder gleich sein als NewestBillDate: '"
                              + newestBillDate.getTime()
                              + "' und größer oder gleich sein als OldestBillDate: '"
                              + oldestBillDate.getTime()
                        );
                        Logger.info(
                           // Fork 1.0.10: Zeilennummer statt des Arrays (gab nur dessen Speicheradresse aus); der Inhalt
                           // gehört als Umsatzdaten nicht auf INFO-Level ins Log
                           WebUtils.getLogIdent(bankArt)
                              + "CSV-Zeile Nr. "
                              + currentnext
                              + " ist in PDF-Rechnung enthalten ... daher kein Auslesen... mache aber mal weiter..."
                        );
                     } else if (!matrixArrayDataCurrent[currentnext][1].equals("HIER EINTRAGEN WAS AUSGELASSEN WERDEN SOLLTE")) {
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + "matrixArrayDataCurrent: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                        );

                        try {
                           transactionDataList.add(new ArrayList());
                           ((ArrayList)transactionDataList.get(arrayRowCount))
                              .add(new SimpleDateFormat("MM/dd/yy").parse(matrixArrayDataCurrent[currentnext][0]));
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                           );
                           double betrag;
                           if (matrixArrayDataCurrent[currentnext].length == 4) {
                              betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCurrent[currentnext][3]));
                           } else {
                              betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCurrent[currentnext][4]));
                           }

                           betrag *= -1.0;
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add("EUR");
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                           );
                           if (String.valueOf(betrag).indexOf("-") == -1) {
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                           } else {
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                           }

                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                           );
                           if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCurrent[currentnext][1])) {
                              String purpString = "";
                              if (matrixArrayDataCurrent[currentnext].length > 4) {
                                 purpString = matrixArrayDataCurrent[currentnext][1];
                              }

                              try {
                                 if (matrixArrayDataCurrent[currentnext + 1].length == 1 && !matrixArrayDataCurrent[currentnext + 1][0].contains("Page ")) {
                                    if (matrixArrayDataCurrent[currentnext].length > 4
                                       && !matrixArrayDataCurrent[currentnext][1].endsWith(" ")
                                       && !matrixArrayDataCurrent[currentnext][1].endsWith("-")) {
                                       purpString = purpString + " ";
                                    }

                                    purpString = purpString + matrixArrayDataCurrent[currentnext + 1][0];
                                 }
                              } catch (ArrayIndexOutOfBoundsException ignored) {
                              }

                              try {
                                 if (matrixArrayDataCurrent[currentnext + 2].length == 1
                                    && matrixArrayDataCurrent[currentnext + 1].length <= 1
                                    && !matrixArrayDataCurrent[currentnext + 2][0].contains("Page ")) {
                                    if (matrixArrayDataCurrent[currentnext].length > 4
                                       && !matrixArrayDataCurrent[currentnext + 1][0].endsWith(" ")
                                       && !matrixArrayDataCurrent[currentnext + 1][0].endsWith("-")) {
                                       purpString = purpString + " ";
                                    }

                                    purpString = purpString + matrixArrayDataCurrent[currentnext + 2][0];
                                 }
                              } catch (ArrayIndexOutOfBoundsException ignored2) {
                              }

                              if (purpString.equals("PAYMENT")) {
                                 purpString = "EINZAHLUNG";
                              }

                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(purpString);
                           } else {
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           }

                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(currentnext + 1);
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                           );
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "transactionDataList["
                                 + arrayRowCount
                                 + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                                 + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                           );
                           arrayRowCount++;
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception(
                              "Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(error)
                           );
                        }
                     }
                  }
               }
            }

            ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
               transactionDataList, false, "needTransPurpFusion"
            );
            ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
               WebUtils.getShortName(bankArt), bankArt, amount, availableAmount, unbookedAmount, fromDateSimple, toDateSimple, ""
            );
            sortetBankArrayListAndData.addAll(sortetTransactionDataList);
            return sortetBankArrayListAndData;
         } else {
            throw new Exception(
               "Kontoauszug abholen fehlgeschlagen! Beinhaltet falsche Daten. Bitte neu versuchen oder überprüfen Sie dies mit einem manuellen Download auf der Bank-Homepage"
            );
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
