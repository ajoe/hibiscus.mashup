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
package de.derrichter.finance.websync.institute.lbb;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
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
      boolean isSelfException = false;
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      String getLogMethod = "[getTransData] ";
      boolean localTest = false;
      boolean localPDFTest = false;

      try {
         double amount = Double.NaN;
         double availableAmount = Double.NaN;
         double unbookedAmount = Double.NaN;
         int unbookedTransCount = 0;
         int previewTransCount = 0;
         Date fromDate = null;
         String newestBillDate = null;
         String doctext = "";
         boolean haveNewTrans = false;
         if (!localTest) {
            try {
               String detectPath = "//*[@id='mailboxtermsconditions-submitButton' or @id='welcome-process-form' or @id='datenabgleich' or contains(@class,'modal-dialog')]";
               String messagePath = detectPath + "//h1";
               String closePath = "//*[contains(@data-test-id,'close')]";
               boolean hasAbortButton = false;

               do {
                  Logger.info(WebUtils.getLogIdent(bankArt) + "Prüfen ob etwas bestätigt werden muss...");
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPath)));
                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
                  String formWarnText = "";

                  for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath))) {
                     String headlinetext = headline.getText();
                     formWarnText = formWarnText + StringCharUtils.formMessageText(WebUtils.getLogIdent(bankArt), headlinetext) + " ";
                  }

                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "warnText: " + formWarnText);
                  WebDialogs.warn(
                     "Meldung der "
                        + WebUtils.getLongName(bankArt)
                        + ":\n\n\n"
                        + formWarnText.trim()
                        + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                        + WebUtils.getMainURL(bankArt)
                        + "\nan und bestätigen Sie diese Meldung(en).",
                     WebUtils.getLogoPath(bankArt)
                  );
                  Logger.debug(
                     WebUtils.getLogIdent(bankArt) + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann..."
                  );

                  try {
                     wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closePath)));
                  } catch (TimeoutException | NoSuchElementException notAborterr) {
                     hasAbortButton = false;
                     isSelfException = true;
                     throw new Exception("Im Onlinebanking muss auf folgende Meldung reagiert werden: " + formWarnText.trim());
                  }

                  hasAbortButton = true;
                  Logger.warn(WebUtils.getLogIdent(bankArt) + "Meldung(en) der Bank: " + formWarnText);
                  WebProgressMonitor.log("Meldung(en) der Bank: " + formWarnText);

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "abortButton",
                        closePath,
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
                        seleniumWebDriver.getPageSource(), seleniumWebDriver, bankArt
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               } while (hasAbortButton);
            } catch (TimeoutException | NoSuchElementException notFounderr) {
               Logger.info(WebUtils.getLogIdent(bankArt) + "Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
            }

            SeleniumUtils.closeCookieLaw(
               seleniumWebDriver,
               WebUtils.getLogIdent(bankArt),
               WebUtils.getLongName(bankArt),
               WebUtils.getLogoPath(bankArt),
               WebUtils.COOKIE_DETECT_PATH,
               WebUtils.COOKIE_ACCEPT_PATH,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );
            double amountLimit = Double.NaN;
            amount = Double.NaN;
            availableAmount = Double.NaN;
            unbookedAmount = 0.0;
            unbookedTransCount = 0;
            previewTransCount = 0;

            try {
               String availableAmountText = seleniumWebDriver.findElement(
                     By.xpath("((//div[contains(.,'Verfügbar') and contains(@class,'wheel')])[2]//following::div[contains(.,'€')])[1]")
                  )
                  .getText();
               Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "availableAmountText: " + availableAmountText);
               availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));

               try {
                  String amountText = seleniumWebDriver.findElement(
                        By.xpath("((//div[contains(.,'Verbraucht') and contains(@class,'wheel')])[3]//following::div[contains(.,'€')])[1]")
                     )
                     .getText();
                  Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "amountText: " + amountText);
                  double parsedAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
                  amount = parsedAmount * -1.0;
                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Amount: " + amount);
               } catch (NoSuchElementException noAmount) {
                  String amountLimitText = seleniumWebDriver.findElement(By.xpath("//span[contains(.,'monatliches Limit')]")).getText();
                  Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "amountLimitText: " + amountLimitText);
                  amountLimit = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountLimitText));
                  amount = StringCharUtils.mathRound(availableAmount - amountLimit, 2);
                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Amount is (amountLimit - availableAmount) * -1: " + amount);
               }
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Auslesen des 'Verbrauchten oder Verfügbaren Betrag' fehlgeschlagen: " + error.getMessage());
            }

            WebProgressMonitor.setPercentComplete(25);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "transactionsLink",
                  "(//a[@href='/transactions'])[1]",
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

            String accdetailResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  accdetailResponse, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            WebProgressMonitor.setPercentComplete(30);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "filterButton",
                  "//button[contains(.,'Letzte')]",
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

            SimpleDateFormat gerDateFormat = new SimpleDateFormat("dd.MM.yyyy");
            fromDate = gerDateFormat.parse(fromDateSimple);
            long fromDateMillis = fromDate.toInstant().toEpochMilli();
            if (System.currentTimeMillis() - fromDateMillis > 31363200000L) {
               fromDateSimple = gerDateFormat.format(System.currentTimeMillis() - 31363200000L);
            }

            try {
               String fromInputPath = "(//input[contains(@class,'mat-datepicker')])[1]";
               String toInputPath = "(//input[contains(@class,'mat-datepicker')])[2]";
               String filterButtonPath = "//button[contains(.,' Übernehmen ')]";
               seleniumWebDriver = SeleniumUtils.fillDateRangeSearchFields(
                  seleniumWebDriver,
                  WebUtils.getLogIdent(bankArt),
                  WebUtils.getLongName(bankArt),
                  WebUtils.getLogoPath(bankArt),
                  fromDateSimple,
                  toDateSimple,
                  fromInputPath,
                  toInputPath,
                  filterButtonPath,
                  false,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );
            } catch (Exception searchError) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(searchError));
            }

            WebProgressMonitor.setPercentComplete(45);
            WebProgressMonitor.setPercentComplete(55);
            newestBillDate = null;
            doctext = "Automatisch generierter Kontoauszug für ein Konto der "
               + WebUtils.getLogIdent(bankArt)
               + "\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nKontonummer:;"
               + kontonummer
               + "\nKontostand:;"
               + amount
               + "\n";
            haveNewTrans = false;

            try {
               if (seleniumWebDriver.findElement(By.xpath("//div[contains(.,'keine Umsätze ')]")) != null) {
                  doctext = doctext + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
               }
            } catch (Exception waiterror) {
               haveNewTrans = true;
               Logger.debug(
                  WebUtils.getLogIdent(bankArt) + "xpath //div[contains(.,'Keine Umsätze ')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
               );
            }
         }

         String transDataPDFs = "";
         File downloadedFile = null;
         String filetype = "";
         if (localTest) {
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
            downloadedFile = new File(docFixTempFilePath);
         }

         boolean downloadedFileIsFalse = false;
         int downloadCount = 1;
         if (haveNewTrans || localTest) {
            do {
               if (!localTest) {
                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "csvExport",
                        "//a[contains(.,'CSV')]",
                        WebUtils.LOADER_CATCHSTRING,
                        WebUtils.LOADER_EXCLUSIONS,
                        WebUtils.LOADER_PATH,
                        WebUtils.LOADER_TEXT,
                        true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(
                        "WebDriver-Fehler: "
                           + ExceptionUtils.getStackTrace(error)
                           + "\nAuf dieser Seite befindliche Links zur Analyse:"
                           + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//a")
                     );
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
               }

               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               filetype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
               if (!filetype.toLowerCase().equals("txt")
                  && !filetype.toLowerCase().equals("htm")
                  && !filetype.toLowerCase().equals("html")
                  && !filetype.toLowerCase().equals("asp")
                  && !filetype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     WebUtils.getLogIdent(bankArt)
                        + getLogMethod
                        + "wrong downloaded file: "
                        + downloadedFile.getAbsolutePath()
                        + " / falscher Dateityp, versuche es nochmals ..."
                  );
                  downloadCount++;
                  downloadedFileIsFalse = true;
               }

               if (downloadCount >= 4) {
                  isSelfException = true;
                  throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert");
               }
            } while (downloadedFileIsFalse);

            String fileResponse = "";
            String fileencoding = "UTF-8";
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            Logger.trace(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN DATA ======================\n"
                  + fileResponse
                  + "\n======================= END DATA =======================\n"
            );
            if (!fileencoding.equals("UTF-8")) {
               Logger.info(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "CSV-Datei mit Zeichen-Codierung '"
                     + fileencoding
                     + "' auslesen und zu System-Codierung '"
                     + System.getProperty("file.encoding")
                     + "' konvertieren..."
               );
               byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
               doctext = new String(filebytes, System.getProperty("file.encoding"));
            } else {
               doctext = fileResponse;
            }

            Logger.trace(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + "getDataExport: soeben abgeholte und ausgelesene "
                  + filetype
                  + "-Auszug (text):\n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }
         }

         String transactionData = doctext;
         if (!localPDFTest) {
            Logger.info(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + WebUtils.getShortName(bankArt)
                  + "-Rechnungen aufrufen ... (GET "
                  + WebUtils.getMainURL(bankArt)
                  + "/postbox/overview)"
            );
            WebProgressMonitor.log("Es werden alle notwendigen PDF-Abrechnungen abgerufen ... bitte warten ...");

            try {
               seleniumWebDriver.get(WebUtils.getMainURL(bankArt) + "/postbox/overview");
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.debug(
                  WebUtils.getLogIdent(bankArt) + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String billFilterPath = "(//button[contains(@class,'filter-button') and contains(.,'Rechnungen')])[2]";
            wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(billFilterPath)));
            Thread.sleep(500L);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "billsFilterButton",
                  billFilterPath,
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

            String pageDownlodsResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageDownlodsResponse, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         }

         transDataPDFs = "Gesammelte Rechnung(en) für ein Konto der "
            + WebUtils.getLongName(bankArt)
            + "\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontostand:;"
            + amount
            + "\nVerfügbarer Betrag:;"
            + availableAmount
            + "\n\n";
         String nextBillToReadAsText = "";
         String billDateText = null;
         String billDateTextBefore = null;

         try {
            boolean haveNextSite = false;

            do {
               boolean haveNextPDFs = false;
               String billLinksPath = "//div[contains(@class,'kkb-postbox-list-item__subject')]";
               ArrayList<String> sortedBillLinksDates = null;
               List<WebElement> billLinks = null;
               int billRound = 0;
               if (!localPDFTest) {
                  try {
                     if (seleniumWebDriver.findElement(By.xpath("//div[contains(.,'Es sind keine ')]")) != null) {
                        transDataPDFs = transDataPDFs
                           + "Kaufdatum;Umsatz/Ort;Buchungsdatum;Währung;Betrag;Kurs;Betrag in Euro\nIm Abrufzeitraum sind keine PDF-Abrechnungen vorhanden";
                     }
                  } catch (Exception waiterror) {
                     haveNextPDFs = true;
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt)
                           + "xpath //div[contains(.,'Es sind keine ')] NICHT gefunden; Es sollten PDF-Abrechnungen vorhanden sein..."
                     );
                     Logger.debug(WebUtils.getLogIdent(bankArt) + "Lese alle Rechnungs-Links um Anzahl zu erhalten ...");
                     billLinks = seleniumWebDriver.findElements(By.xpath(billLinksPath));
                     SeleniumUtils.showFormatedListOfAllWebElementsInLog(seleniumWebDriver, billLinksPath);
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + "Formatiere und sortiere die Rechnungs-Links um sicher saubere Reihenfolge zu bearbeiten..."
                     );
                     sortedBillLinksDates = SeleniumUtils.getSortedDatesAsStringOfAllWebElements(
                        seleniumWebDriver, billLinksPath, "(\\d{1,2})\\.(\\d{1,2})\\.(\\d{4})", true
                     );
                     if (newestBillDate == null) {
                        newestBillDate = sortedBillLinksDates.get(0);
                        Logger.debug(WebUtils.getLogIdent(bankArt) + "newestBillDate: " + newestBillDate);
                     }
                  }
               } else {
                  haveNextPDFs = true;
               }

               while (haveNextPDFs) {
                  File downloadedBill = null;
                  String billtext = null;
                  String fileType = "";
                  WebElement nextBillLinkFromSortedDates = null;
                  if (!localPDFTest) {
                     billLinks = seleniumWebDriver.findElements(By.xpath(billLinksPath));
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + getLogMethod + "BillLinks in this Round #" + billRound + " are: " + billLinks.size()
                     );
                  }

                  if (localPDFTest) {
                     String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.pdf";
                     downloadedBill = new File(docFixTempFilePath);
                  } else {
                     billDateText = sortedBillLinksDates.get(billRound);
                     if (billRound > 0) {
                        billDateTextBefore = sortedBillLinksDates.get(billRound - 1);
                     } else {
                        billDateTextBefore = billDateText;
                     }

                     for (int i = 0; i < billLinks.size(); i++) {
                        if (billLinks.get(i).getText().contains(billDateText)) {
                           nextBillToReadAsText = billLinks.get(i).getText();
                           nextBillLinkFromSortedDates = billLinks.get(i);
                           break;
                        }
                     }

                     Logger.debug(
                        WebUtils.getLogIdent(bankArt)
                           + getLogMethod
                           + "Datum der Rechnung (Kreditkartenabrechnung) aus Listeneintrag die nun verarbeitet wird: "
                           + billDateText
                           + " ["
                           + nextBillToReadAsText
                           + "]"
                     );
                     Date billDate = new SimpleDateFormat("dd.MM.yyyy").parse(billDateText);
                     Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "billDate: " + billDate + " | " + billDate.getTime());
                     Date billDateBefore = new SimpleDateFormat("dd.MM.yyyy").parse(billDateTextBefore);
                     Logger.debug(
                        WebUtils.getLogIdent(bankArt) + getLogMethod + "billDateBefore: " + billDateBefore + " | " + billDateBefore.getTime()
                     );
                     if (billDate.getTime() < fromDate.getTime() && !localPDFTest) {
                        Logger.debug(
                           "BillDateText="
                              + billDateText
                              + ";fromDateSimple="
                              + fromDateSimple
                              + " --- Billdate '"
                              + billDate.getTime()
                              + "' soll nun kleiner sein als fromDate: '"
                              + fromDate.getTime()
                        );
                        Logger.info(
                           WebUtils.getLogIdent(bankArt)
                              + "Rechnung ("
                              + billLinks.get(billRound).getText()
                              + ") liegt außerhalb des Abrufdatum ... daher kein weiterer Abruf mehr"
                        );
                        haveNextPDFs = false;
                        haveNextSite = false;
                        break;
                     }
                  }

                  downloadedFileIsFalse = false;
                  downloadCount = 1;

                  do {
                     if (!localPDFTest) {
                        String billViewLinkPath = "//*[contains(@class,'download__container')]";

                        try {
                           Logger.debug(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "[headless download-fix in js-tab] current original windowhandle are: "
                                 + seleniumWebDriver.getWindowHandle()
                           );
                           Logger.debug(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "[headless download-fix in js-tab] current original pagetitle: "
                                 + seleniumWebDriver.getTitle()
                           );
                           Logger.debug(
                              WebUtils.getLogIdent(bankArt)
                                 + getLogMethod
                                 + "[headless download-fix in js-tab] current original url: "
                                 + seleniumWebDriver.getCurrentUrl()
                           );
                           JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
                           jse.executeScript("window.scrollTo(document.body.scrollHeight,0)", new Object[0]);
                           SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                           nextBillLinkFromSortedDates.click();
                           SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                           Thread.sleep(500L);
                           jse.executeScript("window.scrollTo(document.body.scrollHeight,0)", new Object[0]);
                           SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

                           try {
                              SeleniumUtils.clickElementHandleErrors(
                                 seleniumWebDriver,
                                 "billViewLink",
                                 billViewLinkPath,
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
                           Thread.sleep(1000L);
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                        }

                        ArrayList<String> windowHandles = new ArrayList<>(seleniumWebDriver.getWindowHandles());
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt) + getLogMethod + "[headless download-fix in js-tab] all current windowhandles: " + windowHandles
                        );
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt) + getLogMethod + "[headless download-fix in js-tab] *** switch the windowhandle to second tab ***"
                        );
                        seleniumWebDriver.switchTo().window(windowHandles.get(windowHandles.size() - 1));
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "[headless download-fix in js-tab] title of second Page/Tab (after switch): "
                              + seleniumWebDriver.getTitle()
                        );
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "[headless download-fix in js-tab] url of second Page/Tab (after switch): "
                              + seleniumWebDriver.getCurrentUrl()
                        );
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt) + getLogMethod + "Warte auf die Fertigstellung des Downloads einer PDF-Rechnung ..."
                        );

                        do {
                           Thread.sleep(500L);
                           int waiter = 0;

                           do {
                              downloadedBill = FileSysUtils.lastFileModified(BrowserFactory.downloadDir());
                              if (downloadedBill == null) {
                                 Thread.sleep(1000L);
                                 waiter++;
                              }
                           } while (downloadedBill == null && waiter < 30);

                           if (downloadedBill == null || !downloadedBill.exists()) {
                              if (downloadCount >= 4) {
                                 isSelfException = true;
                                 throw new Exception(
                                    "Download des Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                                       + System.getProperty("chromium.root.path")
                                       + "' und '"
                                       + BrowserFactory.downloadDir()
                                       + "' eintragen"
                                 );
                              }

                              try {
                                 SeleniumUtils.clickElementHandleErrors(
                                    seleniumWebDriver,
                                    "billViewLink",
                                    billViewLinkPath,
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

                              downloadCount++;
                              Thread.sleep(500L);
                              downloadedBill = FileSysUtils.lastFileModified(BrowserFactory.downloadDir());
                           }
                        } while (downloadedBill.getAbsolutePath().endsWith(".crdownload"));
                     }

                     Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "downloaded file: " + downloadedBill.getAbsolutePath());
                     fileType = downloadedBill.getName().substring(downloadedBill.getAbsolutePath().lastIndexOf("\\.") + 1).toUpperCase();
                     if (!fileType.toLowerCase().equals("txt")
                        && !fileType.toLowerCase().equals("htm")
                        && !fileType.toLowerCase().equals("html")
                        && !fileType.toLowerCase().equals("asp")
                        && !fileType.toLowerCase().equals("js")) {
                        downloadedFileIsFalse = false;
                     } else {
                        Logger.warn(
                           WebUtils.getLogIdent(bankArt)
                              + getLogMethod
                              + "wrong downloaded file: "
                              + downloadedBill.getAbsolutePath()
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

                  MemoryUsageSetting memUsageSetting = MemoryUsageSetting.setupTempFileOnly();
                  PDDocument pdf = Loader.loadPDF(downloadedBill);
                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "[PDDocument.load FILE]: " + pdf);
                  Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Erzeuge einen Kontoauszug aus PDF ...");

                  try {
                     PDFTextStripper stripper = new PDFTextStripper();
                     stripper.setWordSeparator(";");
                     stripper.setSortByPosition(true);
                     billtext = stripper.getText(pdf);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("Beim Lesen der PDF hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(bankArt) + getLogMethod + "getDataExport: soeben abgeholte und umgewandelte PDF-Rechnung (pdftext): \n" + billtext
                  );
                  pdf.close();
                  String header = "Kaufdatum;Umsatz/Ort;Buchungs";
                  int idxStart = billtext.indexOf(header);
                  Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "billtext - idxStart: " + idxStart);
                  int idxEnd = billtext.indexOf("Neuer Kontostand;", idxStart);
                  idxEnd = billtext.indexOf("\n", idxEnd);
                  Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "billtext - idxEnd: " + idxEnd);
                  billtext = StringCharUtils.unescapeHtml4(billtext.substring(idxStart, idxEnd));

                  while (billtext.lastIndexOf(header) > 10) {
                     int startCutIDX = -1;
                     if (billtext.contains("Prüfen Sie Ihre Kartenabrechnung unverz")) {
                        startCutIDX = billtext.lastIndexOf("\n", billtext.indexOf("Prüfen Sie Ihre Kartenabrechnung unverz"));
                     } else {
                        startCutIDX = billtext.lastIndexOf("\n", billtext.indexOf("Kontoverbindung bei Einzahlungen"));
                     }

                     int endCutIDX = -1;
                     if (billtext.contains("datum;rung;EUR")) {
                        endCutIDX = billtext.indexOf("\n", billtext.indexOf("datum;rung;EUR", startCutIDX));
                     } else {
                        endCutIDX = billtext.indexOf("\n", billtext.indexOf(header, startCutIDX));
                     }

                     billtext = billtext.substring(0, startCutIDX) + billtext.substring(endCutIDX);
                  }

                  if (!localPDFTest) {
                     FileUtils.copyFileToDirectory(downloadedBill, new File(SysUtils.SUPPORT_TEMP_PATH));
                     Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "deleting downloaded pdf-bill file ...");
                     FileSysUtils.forceDeleteTarget(downloadedBill);
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(bankArt)
                        + getLogMethod
                        + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                        + billtext
                        + "\n======================= END DATA =======================\n"
                  );
                  transDataPDFs = transDataPDFs + "\n\n" + billtext.replace("\"", "");
                  if (localPDFTest) {
                     break;
                  }

                  if (billRound < billLinks.size() - 1 && !localPDFTest) {
                     billRound++;
                  } else {
                     haveNextPDFs = false;
                     String pagingNavPath = "//*[contains(@class,'paging__position')]";

                     try {
                        if (seleniumWebDriver.findElement(By.xpath(pagingNavPath)) != null) {
                           String pagePosition = seleniumWebDriver.findElement(By.xpath(pagingNavPath)).getText();
                           Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + "currentPagePosition: " + pagePosition);
                           int currentPage = Integer.valueOf(pagePosition.split(" von ")[0]);
                           int lastPage = Integer.valueOf(pagePosition.split(" von ")[1]);
                           if (currentPage < lastPage) {
                              haveNextSite = true;

                              try {
                                 SeleniumUtils.clickElementHandleErrors(
                                    seleniumWebDriver,
                                    "nextPageButton",
                                    "//*[@data-mat-icon-name='navigate-next']",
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
                           } else {
                              haveNextSite = false;
                           }
                        } else {
                           haveNextSite = false;
                        }
                     } catch (NoSuchElementException finderror) {
                        haveNextSite = false;
                        Logger.debug(
                           WebUtils.getLogIdent(bankArt) + "xpath " + pagingNavPath + " NICHT gefunden; Es sollten keine weiteren Seiten vorhanden sein"
                        );
                     }
                  }
               }
            } while (haveNextSite);
         } catch (IOException ioerror) {
            Logger.warn(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + nextBillToReadAsText
                  + " konnte nicht gelesen werden! Bitte im Onlinebanking den Zugriff prüfen (IOException: Error: End-of-File)! Der PDF-Abruf wird daher hier beendet!"
            );
            WebProgressMonitor.log(
               "Fehler-Warnung!: "
                  + nextBillToReadAsText
                  + " konnte nicht gelesen werden! Bitte im Onlinebanking den Zugriff prüfen (IOException: Error: End-of-File)! Der PDF-Abruf wird daher hier beendet!"
            );
         }

         String dataResponse = "";
         if (localPDFTest) {
            transactionData = "";
            dataResponse = transDataPDFs;
         } else {
            dataResponse = "Automatisch generierter Kontoauszug für ein Konto der "
               + WebUtils.getLongName(bankArt)
               + "\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nZeitraum:;"
               + fromDateSimple
               + " bis "
               + toDateSimple
               + "\nKontostand:;"
               + amount
               + "\n\nBuchungsdatum;Valutadatum;Transaktions-ID;Kategorie;Kartennummer;Kurz-Nr.;Verwendungszweck;Betrag;Fremdbetrag;Fremdwährung;Wechselkurs;Bonuspunkte;Extrapunkte\n"
               + transactionData
               + "\n\n\n"
               + transDataPDFs;
         }

         WebProgressMonitor.setPercentComplete(65);
         Logger.trace(
            WebUtils.getLogIdent(bankArt)
               + getLogMethod
               + "dataResponse: \n\n====================== BEGIN DATA ======================\n"
               + dataResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!dataResponse.contains("<html") && !dataResponse.contains("<head")) {
            String[] dataFile = new String[]{dataResponse, Double.toString(amount)};
            String[][] matrixArrayDataCSV = null;
            String[][] matrixArrayDataPDF = null;
            matrixArrayDataCSV = StringCharUtils.data2matrixArray(transactionData, '"', ';');
            matrixArrayDataPDF = StringCharUtils.data2matrixArray(transDataPDFs, '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < matrixArrayDataCSV.length; i++) {
               if (matrixArrayDataCSV[i] != null) {
                  Logger.trace(
                     WebUtils.getLogIdent(bankArt)
                        + getLogMethod
                        + "matrixArrayDataCSV: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] checkColumn = matrixArrayDataCSV[i][1].split("\\.");
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                     Logger.trace(
                        WebUtils.getLogIdent(bankArt)
                           + "matrixArrayDataCSV: OK - diese hat die Grund-Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + e.toString());
                     continue;
                  }

                  if ((
                        matrixArrayDataCSV[i][8] == null
                           || StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][8])
                           || matrixArrayDataCSV[i][8].equals("0")
                           || matrixArrayDataCSV[i][8].equals("0,00")
                     )
                     && matrixArrayDataCSV[i][3].contains("AMAZON PUNKTE")) {
                     Logger.trace(
                        WebUtils.getLogIdent(bankArt)
                           + "matrixArrayDataCSV: Umsatz ohne Valuta-Datum, gilt als 'Vorgemerkt' und sind AMAZON-PUNKTE, Umsatzzeile wird daher nun ausgelassen ..."
                     );
                  } else if (matrixArrayDataCSV[i][8] != null
                     && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][8])
                     && !matrixArrayDataCSV[i][8].equals("0")
                     && !matrixArrayDataCSV[i][8].equals("0,00")) {
                     if (matrixArrayDataCSV[i][2] != null
                        && (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][2]) || !matrixArrayDataCSV[i][3].contains("AMAZON PUNKTE"))) {
                        if (matrixArrayDataCSV[i][2] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][2])) {
                           Date lastBillDate = new SimpleDateFormat("dd.MM.yyyy").parse(newestBillDate);
                           Logger.debug(
                              WebUtils.getLogIdent(bankArt) + getLogMethod + "lastBillDate: " + lastBillDate + " | " + lastBillDate.getTime()
                           );
                           if (StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][2])) {
                              matrixArrayDataCSV[i][2] = matrixArrayDataCSV[i][1];
                           }

                           Date currentCSVdate = new SimpleDateFormat("dd.MM.yyyy").parse(matrixArrayDataCSV[i][2].substring(0, 10));
                           Logger.debug(
                              WebUtils.getLogIdent(bankArt) + getLogMethod + "CurrentCSVdate: " + currentCSVdate + " | " + currentCSVdate.getTime()
                           );
                           if (currentCSVdate.getTime() <= lastBillDate.getTime() && !localPDFTest) {
                              Logger.debug(
                                 "NewestBillDate="
                                    + newestBillDate
                                    + ";currentCSVdate="
                                    + matrixArrayDataCSV[i][2].substring(0, 10)
                                    + " --- CurrentCSVdate '"
                                    + currentCSVdate.getTime()
                                    + "' soll nun kleiner oder gleich sein als NewestBillDate: '"
                                    + lastBillDate.getTime()
                              );
                              Logger.info(
                                 WebUtils.getLogIdent(bankArt)
                                    + "CSV-Zeile ("
                                    + matrixArrayDataCSV[i][0]
                                    + ";"
                                    + matrixArrayDataCSV[i][1]
                                    + ";"
                                    + matrixArrayDataCSV[i][2]
                                    + ") ist in PDF-Rechnung enthalten ... daher kein weiteres Auslesen mehr"
                              );
                              String currentCard = "";

                              for (int ix = 0; ix < matrixArrayDataPDF.length; ix++) {
                                 if (matrixArrayDataPDF[ix] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataPDF[ix][0])) {
                                    Logger.trace(
                                       WebUtils.getLogIdent(bankArt)
                                          + getLogMethod
                                          + "matrixArrayDataPDF: Zeile Nr. "
                                          + ix
                                          + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                                    );
                                    if (matrixArrayDataPDF[ix].length != 3
                                       && (
                                          matrixArrayDataPDF[ix].length != 4
                                             || matrixArrayDataPDF[ix][0].contains(".")
                                             || matrixArrayDataPDF[ix][0].length() == 10
                                       )) {
                                       if (matrixArrayDataPDF[ix][0].contains("AUSLANDSEINSATZENTGELT")) {
                                          Logger.trace(
                                             WebUtils.getLogIdent(bankArt)
                                                + getLogMethod
                                                + ">>> alten Auslandeinsatzengelt-Umsatz erkannt, hier die drie vorherigen Zeilen+diese selbst:\n"
                                                + Arrays.toString(matrixArrayDataPDF[ix - 3])
                                                + "\n"
                                                + Arrays.toString(matrixArrayDataPDF[ix - 2])
                                                + "\n"
                                                + Arrays.toString(matrixArrayDataPDF[ix - 1])
                                                + "\n"
                                                + Arrays.toString(matrixArrayDataPDF[ix])
                                          );
                                          String[] copyClone = (String[])matrixArrayDataPDF[ix].clone();
                                          matrixArrayDataPDF[ix] = new String[4];
                                          if (matrixArrayDataPDF[ix - 1][0].contains(".") && matrixArrayDataPDF[ix - 1][0].length() == 10) {
                                             matrixArrayDataPDF[ix][0] = matrixArrayDataPDF[ix - 1][0];
                                             matrixArrayDataPDF[ix][2] = matrixArrayDataPDF[ix - 1][2];
                                          } else if (matrixArrayDataPDF[ix - 2][0].contains(".") && matrixArrayDataPDF[ix - 2][0].length() == 10) {
                                             matrixArrayDataPDF[ix][0] = matrixArrayDataPDF[ix - 2][0];
                                             matrixArrayDataPDF[ix][2] = matrixArrayDataPDF[ix - 2][2];
                                          } else {
                                             if (!matrixArrayDataPDF[ix - 3][0].contains(".") || matrixArrayDataPDF[ix - 3][0].length() != 10) {
                                                String umsatz = copyClone[0] + ";" + copyClone[1];
                                                if (copyClone.length > 2) {
                                                   umsatz = umsatz + copyClone[2];
                                                }

                                                isSelfException = true;
                                                throw new Exception(
                                                   "Notwendiges Datum zu Auslandseinsatzentgelt konnte in den vorherigen Transaktionen nicht gefunden werden! ("
                                                      + umsatz
                                                      + ")"
                                                );
                                             }

                                             matrixArrayDataPDF[ix][0] = matrixArrayDataPDF[ix - 3][0];
                                             matrixArrayDataPDF[ix][2] = matrixArrayDataPDF[ix - 3][2];
                                          }

                                          matrixArrayDataPDF[ix][1] = copyClone[0];
                                          if (copyClone.length > 2) {
                                             matrixArrayDataPDF[ix][3] = copyClone[2] + copyClone[1];
                                          } else {
                                             matrixArrayDataPDF[ix][3] = copyClone[1];
                                          }
                                       } else {
                                          if (matrixArrayDataPDF[ix][0].contains("Visa Karte") || matrixArrayDataPDF[ix][0].contains("MasterCard")) {
                                             currentCard = matrixArrayDataPDF[ix][0];
                                             Logger.trace(
                                                WebUtils.getLogIdent(bankArt) + getLogMethod + ">>> aktuell auszulesende Karte: " + currentCard
                                             );
                                             continue;
                                          }

                                          try {
                                             String[] checkColumn = matrixArrayDataPDF[ix][0].split("\\.");
                                             float testnumber = Float.parseFloat(checkColumn[0]);
                                             testnumber = Float.parseFloat(checkColumn[1]);
                                             testnumber = Float.parseFloat(checkColumn[2]);
                                             Logger.trace(
                                                WebUtils.getLogIdent(bankArt)
                                                   + "matrixArrayDataPDF: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                                             );
                                          } catch (NumberFormatException e) {
                                             continue;
                                          } catch (ArrayIndexOutOfBoundsException e) {
                                             Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + e.toString());
                                             continue;
                                          }
                                       }
                                    } else {
                                       try {
                                          String[] checkColumn = matrixArrayDataPDF[ix][1].split("\\.");
                                          float testnumber = Float.parseFloat(checkColumn[0]);
                                          testnumber = Float.parseFloat(checkColumn[1]);
                                          testnumber = Float.parseFloat(checkColumn[2]);
                                          Logger.trace(
                                             WebUtils.getLogIdent(bankArt)
                                                + "matrixArrayDataPDF: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                                          );
                                       } catch (NumberFormatException e) {
                                          continue;
                                       } catch (ArrayIndexOutOfBoundsException e) {
                                          Logger.trace(WebUtils.getLogIdent(bankArt) + getLogMethod + e.toString());
                                          continue;
                                       }

                                       currentCard = "";
                                       String[] copyClone = (String[])matrixArrayDataPDF[ix].clone();
                                       matrixArrayDataPDF[ix] = new String[copyClone.length + 1];
                                       matrixArrayDataPDF[ix][0] = copyClone[1];

                                       for (int dataset = 0; dataset < copyClone.length; dataset++) {
                                          matrixArrayDataPDF[ix][dataset + 1] = copyClone[dataset];
                                       }
                                    }

                                    try {
                                       if (matrixArrayDataPDF[ix].length != 7) {
                                          String[] copyClone = (String[])matrixArrayDataPDF[ix].clone();
                                          matrixArrayDataPDF[ix] = new String[7];
                                          matrixArrayDataPDF[ix][0] = copyClone[0];
                                          matrixArrayDataPDF[ix][1] = copyClone[1];
                                          matrixArrayDataPDF[ix][2] = copyClone[2];
                                          if (copyClone.length == 4) {
                                             matrixArrayDataPDF[ix][6] = copyClone[3];
                                          } else if (copyClone.length == 5) {
                                             matrixArrayDataPDF[ix][6] = copyClone[4] + copyClone[3];
                                          } else if (copyClone.length == 6) {
                                             matrixArrayDataPDF[ix][1] = copyClone[1] + copyClone[2];
                                             matrixArrayDataPDF[ix][2] = copyClone[3];
                                             matrixArrayDataPDF[ix][6] = copyClone[5] + copyClone[4];
                                          } else if (copyClone.length > 7) {
                                             matrixArrayDataPDF[ix][3] = copyClone[3];
                                             matrixArrayDataPDF[ix][4] = copyClone[4];
                                             matrixArrayDataPDF[ix][5] = copyClone[5];
                                             matrixArrayDataPDF[ix][6] = copyClone[7] + copyClone[6];
                                          }
                                       }

                                       transactionDataList.add(new ArrayList());
                                       String[] arraydatum = matrixArrayDataPDF[ix][0].substring(0, 10).split("\\.");
                                       ((ArrayList)transactionDataList.get(arrayRowCount))
                                          .add(
                                             SysUtils.getDate(
                                                Integer.parseInt(arraydatum[2], 10),
                                                Integer.parseInt(arraydatum[1], 10) - 1,
                                                Integer.parseInt(arraydatum[0], 10)
                                             )
                                          );
                                       Logger.trace(
                                          WebUtils.getLogIdent(bankArt)
                                             + getLogMethod
                                             + "transactionDataList["
                                             + arrayRowCount
                                             + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                                             + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                                       );
                                       String[] arrayvaluta = matrixArrayDataPDF[ix][2].substring(0, 10).split("\\.");
                                       ((ArrayList)transactionDataList.get(arrayRowCount))
                                          .add(
                                             SysUtils.getDate(
                                                Integer.parseInt(arrayvaluta[2], 10),
                                                Integer.parseInt(arrayvaluta[1], 10) - 1,
                                                Integer.parseInt(arrayvaluta[0], 10)
                                             )
                                          );
                                       Logger.trace(
                                          WebUtils.getLogIdent(bankArt)
                                             + getLogMethod
                                             + "transactionDataList["
                                             + arrayRowCount
                                             + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                                             + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                                       );
                                       if (StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataPDF[ix][6])) {
                                          isSelfException = true;
                                          throw new Exception("Der Betrag konnte nich ausgelesen da das Felde leer sind");
                                       }

                                       double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataPDF[ix][6]));
                                       if (matrixArrayDataPDF[ix].length == 5 && matrixArrayDataPDF[ix][4].contains("-")) {
                                          betrag *= -1.0;
                                       }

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
                                       ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                                       Logger.trace(
                                          WebUtils.getLogIdent(bankArt)
                                             + getLogMethod
                                             + "transactionDataList["
                                             + arrayRowCount
                                             + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                                             + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                                       );
                                       if (matrixArrayDataPDF[ix][1].contains("ZAHLUNG-LASTSCHRIFT")) {
                                          ((ArrayList)transactionDataList.get(arrayRowCount)).add("ZAHLUNG-LASTSCHRIFT");
                                       } else if (String.valueOf(betrag).indexOf("-") == -1) {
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
                                       if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataPDF[ix][1])) {
                                          ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayDataPDF[ix][1]));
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
                                       String kommentarText = "";
                                       String foreignAmount = StringCharUtils.shrinkString(matrixArrayDataPDF[ix][4]);
                                       String foreignCurrencyName = StringCharUtils.shrinkString(matrixArrayDataPDF[ix][3]);
                                       String foreignExchange = StringCharUtils.shrinkString(matrixArrayDataPDF[ix][5]);
                                       if (!StringCharUtils.isNullOrEmptyOrNothing(foreignAmount) && !foreignAmount.equals("0")) {
                                          if (foreignAmount.contains("-")) {
                                             foreignAmount = "-" + foreignAmount.replace("-", "").trim();
                                          } else if (foreignAmount.contains("+")) {
                                             foreignAmount = "+" + foreignAmount.replace("+", "").trim();
                                          }

                                          kommentarText = "Originalbetrag: " + foreignAmount;
                                          if (!StringCharUtils.isNullOrEmptyOrNothing(foreignCurrencyName)) {
                                             kommentarText = kommentarText + " " + foreignCurrencyName;
                                          }

                                          if (!StringCharUtils.isNullOrEmptyOrNothing(foreignExchange)) {
                                             kommentarText = kommentarText + "\nWechselkurs: " + foreignExchange;
                                          }
                                       }

                                       if (!StringCharUtils.isNullOrEmptyOrNothing(currentCard)) {
                                          if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                                             kommentarText = kommentarText + "\n\n";
                                          }

                                          kommentarText = kommentarText + "Karte: " + currentCard;
                                       }

                                       if (matrixArrayDataPDF[ix + 1][0].toLowerCase().contains("punkte")) {
                                          if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                                             kommentarText = kommentarText + "\n\n";
                                          }

                                          kommentarText = kommentarText + matrixArrayDataPDF[ix + 1][0];
                                          if (matrixArrayDataPDF[ix + 2][0].toLowerCase().contains("punkte")) {
                                             kommentarText = kommentarText + "\n" + matrixArrayDataPDF[ix + 2][0];
                                          }
                                       }

                                       ((ArrayList)transactionDataList.get(arrayRowCount)).add(kommentarText);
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
                                       ((ArrayList)transactionDataList.get(arrayRowCount)).add(ix + 1);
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
                                          "Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: "
                                             + ExceptionUtils.getStackTrace(error)
                                       );
                                    }
                                 }
                              }

                              Logger.info(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "Anzahl an vorgemerkter Transaktionen die nicht übernommen wurden: "
                                    + previewTransCount
                              );
                              if (previewTransCount == 1) {
                                 WebProgressMonitor.log("Info: Es wurde 'eine' vorgemerkte Transaktion (noch) nicht in den Kontoauszug übernommen");
                              } else if (previewTransCount > 1) {
                                 WebProgressMonitor.log(
                                    "Info: Es wurden '" + previewTransCount + "' vorgemerkte Transaktionen (noch) nicht in den Kontoauszug übernommen"
                                 );
                              }

                              Logger.info(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "Anzahl an ungebuchten Transaktionen die nicht übernommen wurden: "
                                    + unbookedTransCount
                              );
                              if (unbookedTransCount == 1) {
                                 WebProgressMonitor.log("Info: Es wurde 'eine' ungebuchte Transaktion (noch) nicht in den Kontoauszug übernommen");
                              } else if (unbookedTransCount > 1) {
                                 WebProgressMonitor.log(
                                    "Info: Es wurden '" + unbookedTransCount + "' ungebuchte Transaktionen (noch) nicht in den Kontoauszug übernommen"
                                 );
                              }

                              ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
                                 transactionDataList, true, "needTransPurpFusion"
                              );
                              ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
                                 WebUtils.getShortName(bankArt), bankArt, amount, availableAmount, unbookedAmount, fromDateSimple, toDateSimple, ""
                              );
                              sortetBankArrayListAndData.addAll(sortetTransactionDataList);
                              return sortetBankArrayListAndData;
                           }

                           try {
                              transactionDataList.add(new ArrayList());
                              String[] arraydatum = matrixArrayDataCSV[i][1].substring(0, 10).split("\\.");
                              ((ArrayList)transactionDataList.get(arrayRowCount))
                                 .add(
                                    SysUtils.getDate(
                                       Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)
                                    )
                                 );
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "transactionDataList["
                                    + arrayRowCount
                                    + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                                    + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                              );
                              String[] arrayvaluta = matrixArrayDataCSV[i][2].substring(0, 10).split("\\.");
                              ((ArrayList)transactionDataList.get(arrayRowCount))
                                 .add(
                                    SysUtils.getDate(
                                       Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                                    )
                                 );
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "transactionDataList["
                                    + arrayRowCount
                                    + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                                    + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                              );
                              if (StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][8])) {
                                 isSelfException = true;
                                 throw new Exception("Der Betrag konnte nich ausgelesen da das Felde leer sind");
                              }

                              double Betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCSV[i][8]));
                              Betrag *= -1.0;
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(Betrag);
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
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "transactionDataList["
                                    + arrayRowCount
                                    + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                                    + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                              );
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataCSV[i][4]);
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "transactionDataList["
                                    + arrayRowCount
                                    + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                                    + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                              );
                              if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][3])) {
                                 ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayDataCSV[i][3]));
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
                              String kommentarText = "";
                              String foreignAmount = StringCharUtils.shrinkString(matrixArrayDataCSV[i][5]);
                              String foreignCurrencyName = StringCharUtils.shrinkString(matrixArrayDataCSV[i][6]);
                              String foreignExchange = StringCharUtils.shrinkString(matrixArrayDataCSV[i][7]);
                              String shortCardNumber = StringCharUtils.shrinkString(matrixArrayDataCSV[i][0]);
                              String bonusPoints = StringCharUtils.shrinkString(matrixArrayDataCSV[i][9]).trim();
                              String additionalBonusPoints = StringCharUtils.shrinkString(matrixArrayDataCSV[i][10]).trim();
                              if (!StringCharUtils.isNullOrEmptyOrNothing(foreignAmount) && !foreignAmount.contains("€") && !foreignAmount.equals("0")) {
                                 kommentarText = "Originalbetrag: " + foreignAmount;
                                 if (!StringCharUtils.isNullOrEmptyOrNothing(foreignCurrencyName)) {
                                    kommentarText = kommentarText + " " + foreignCurrencyName;
                                 }

                                 if (!StringCharUtils.isNullOrEmptyOrNothing(foreignExchange)) {
                                    kommentarText = kommentarText + "\nWechselkurs: " + foreignExchange;
                                 }
                              }

                              if (!StringCharUtils.isNullOrEmptyOrNothing(shortCardNumber)) {
                                 if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                                    kommentarText = kommentarText + "\n\n";
                                 }

                                 kommentarText = kommentarText + "Kartennummer (maskiert): " + shortCardNumber;
                              }

                              if (!StringCharUtils.isNullOrEmptyOrNothing(bonusPoints) && !bonusPoints.equals("0")) {
                                 if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                                    kommentarText = kommentarText + "\n\n";
                                 }

                                 kommentarText = kommentarText + "Bonuspunkte: " + bonusPoints;
                              }

                              if (!StringCharUtils.isNullOrEmptyOrNothing(additionalBonusPoints) && !additionalBonusPoints.equals("0")) {
                                 if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText) && !StringCharUtils.isNullOrEmptyOrNothing(bonusPoints)) {
                                    kommentarText = kommentarText + "\n";
                                 } else if (!StringCharUtils.isNullOrEmptyOrNothing(kommentarText)) {
                                    kommentarText = kommentarText + "\n\n";
                                 }

                                 kommentarText = kommentarText + "Extra-Bonuspunkte: " + additionalBonusPoints;
                              }

                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(kommentarText);
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "transactionDataList["
                                    + arrayRowCount
                                    + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                                    + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                              );
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(new String()));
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
                              ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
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
                        } else {
                           Logger.trace(
                              WebUtils.getLogIdent(bankArt)
                                 + "matrixArrayDataCSV: Umsatz ohne Valuta-Datum, gilt als 'Vorgemerkt', Umsatzzeile wird daher nun ausgelassen ..."
                           );
                           previewTransCount++;
                           if (!matrixArrayDataCSV[i][8].equals("0,00")
                              && matrixArrayDataCSV[i][8] != null
                              && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][8])) {
                              Logger.trace(
                                 WebUtils.getLogIdent(bankArt)
                                    + getLogMethod
                                    + "und Buchung im Status 'Vorgemerkt', Der Saldo wird aber auf Ungebucht gerechnet ..."
                              );
                              double unbookedEuroAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCSV[i][8]));
                              unbookedAmount += unbookedEuroAmount;
                              unbookedTransCount++;
                              previewTransCount--;
                           }
                        }
                     } else {
                        Logger.trace(
                           WebUtils.getLogIdent(bankArt)
                              + "matrixArrayDataCSV: Umsatz ohne Valuta-Datum, gilt als 'Vorgemerkt' und sind AMAZON-PUNKTE, Umsatzzeile wird daher nun ausgelassen ..."
                        );
                     }
                  } else {
                     Logger.trace(
                        WebUtils.getLogIdent(bankArt) + "matrixArrayDataCSV: Null-Umsatz, gilt als 'vorgemerkt', Umsatzzeile wird daher nun ausgelassen ..."
                     );
                     previewTransCount++;
                  }
               }
            }
         }

         throw new Exception(
            "Kontoauszug abholen fehlgeschlagen! Beinhaltet falsche Daten. Bitte neu versuchen oder überprüfen Sie dies mit einem manuellen Download auf der Bank-Homepage"
         );
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
