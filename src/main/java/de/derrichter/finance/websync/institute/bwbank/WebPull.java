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
package de.derrichter.finance.websync.institute.bwbank;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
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
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String kundennummer,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      boolean isSelfException = false;
      String loaderCatchString = "DummyLoaderCatchString";
      String loaderExclusion = "DummyLoaderExclusion";
      String loaderPath = "DummyLoaderPath";
      String loaderText = "DummyLoaderText";
      boolean localTest = false;
      boolean localPDFTest = false;

      try {
         Double amount = 0.0;
         String transData = "";
         boolean haveNewTrans = true;
         String fromDateFieldPath = "(//input[contains(@class,'dp-picker-input')])[1]";
         String toDateFieldPath = "(//input[contains(@class,'dp-picker-input')])[2]";
         if (!localTest && !localPDFTest) {
            Logger.debug(
               WebUtils.getLogIdent(kontonummer)
                  + getLogMethod
                  + "Check ob in der Kontoübersicht der Willkommen-Seite die Kreditkartennummer enthalten ist ..."
            );
            Logger.trace(
               WebUtils.getLogIdent(kontonummer)
                  + getLogMethod
                  + "Kreditkartennummer-Check: "
                  + kundennummer.substring(0, 4)
                  + " **** **** "
                  + kundennummer.substring(12, 16)
            );

            try {
               seleniumWebDriver.findElement(
                  By.xpath("//*[contains(.,'" + kundennummer.substring(0, 4) + "') and contains(.,'" + kundennummer.substring(12, 16) + "')]")
               );
               Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "OK - Kreditkartennummer auf der Startseite vorhanden");
            } catch (Exception waiterror) {
               isSelfException = true;
               throw new Exception("Ihre angegebene Kreditkartennummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
            }

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("(//td[@data-header='Saldo'])[1]")));
            } catch (Exception waiterror) {
               isSelfException = true;
               throw new Exception("Auf der Seite konnte kein 'Saldo' zum angegebenen Konto gefunden werden. Falsche oder andere Seite");
            }

            WebElement amountCollum = seleniumWebDriver.findElement(By.xpath("(//td[@data-header='Saldo'])[1]"));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "getAmount: amountCollum: " + amountCollum);
            String amountText = amountCollum.getText();
            Logger.trace(WebUtils.getLogIdent(kontonummer) + getLogMethod + "AmountText: " + amountText);
            if (StringCharUtils.shrinkString(amountText).equals("-")) {
               amountText = "0,00";
            }

            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
            Logger.trace(WebUtils.getLogIdent(kontonummer) + getLogMethod + "Amount: " + amount);
            String openMenuCardPath = "//a[contains(@href,'/kreditkarten')]";

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "openMenuCard", openMenuCardPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            WebElement logo = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'logo')]"));
            Actions actions = new Actions(seleniumWebDriver);
            actions.moveToElement(logo).perform();
            String pageDownlodsResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageDownlodsResponse, seleniumWebDriver, kontonummer
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            String dateNowSimple = null;
            if (StringCharUtils.isNullOrEmptyOrNothing(toDateSimple)) {
               dateNowSimple = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
               toDateSimple = dateNowSimple;
            }

            WebElement fromDateField = seleniumWebDriver.findElement(By.xpath(fromDateFieldPath));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "fromDateField: " + fromDateField);
            WebElement toDateField = seleniumWebDriver.findElement(By.xpath(toDateFieldPath));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "toDateField: " + toDateField);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "fromDateField", fromDateFieldPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               fromDateField.sendKeys(new CharSequence[]{fromDateSimple});
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "toDateField", toDateFieldPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               toDateField.sendKeys(new CharSequence[]{toDateSimple});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim setzen der Abrufzeitraum-Werte oder des Anfordern-Button (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "searchButton",
                  "//input[@name='aktualisieren']",
                  loaderCatchString,
                  loaderExclusion,
                  loaderPath,
                  loaderText,
                  true
               );
               Thread.sleep(1500L);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            transData = "Automatisch generierter Kontoauszug für ein Konto der "
               + WebUtils.getLongName(kontonummer)
               + "\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nKartennummer:;"
               + kundennummer.substring(0, 4)
               + " **** **** "
               + kundennummer.substring(12)
               + "\nKontostand:;"
               + amount
               + "\nVerfügbarer Betrag:;"
               + amount
               + "\n\n";
            haveNewTrans = false;

            try {
               if (seleniumWebDriver.findElement(By.xpath("//li[contains(.,'Es liegen keine Umsätze vor')]")) != null) {
                  transData = transData + "Datum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
               }
            } catch (Exception waiterror) {
               haveNewTrans = true;
               Logger.debug(
                  WebUtils.getLogIdent(kontonummer)
                     + "xpath //li[contains(.,'Es liegen keine Umsätze vor')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
               );
            }
         }

         File downloadedFile = null;
         String doctext = null;
         String doctype = "";
         if (localTest) {
            haveNewTrans = true;
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
            downloadedFile = new File(docFixTempFilePath);
         }

         if (haveNewTrans) {
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest && !localPDFTest) {
                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "downloadButton",
                        "//input[@name='Export']",
                        loaderCatchString,
                        loaderExclusion,
                        loaderPath,
                        loaderText,
                        true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "Warte auf die Fertigstellung des Downloads der Kontoauszugs ...");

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

               if (downloadedFile != null) {
                  Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
                  doctype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
                  if (!doctype.toLowerCase().equals("txt")
                     && !doctype.toLowerCase().equals("htm")
                     && !doctype.toLowerCase().equals("html")
                     && !doctype.toLowerCase().equals("asp")
                     && !doctype.toLowerCase().equals("js")) {
                     downloadedFileIsFalse = false;
                  } else {
                     Logger.warn(
                        WebUtils.getLogIdent(kontonummer)
                           + getLogMethod
                           + "wrong downloaded file: "
                           + downloadedFile.getAbsolutePath()
                           + " / falscher Dateityp, versuche es nochmals ..."
                     );
                     downloadCount++;
                     downloadedFileIsFalse = true;
                  }
               }

               if (downloadCount >= 4) {
                  isSelfException = true;
                  if (downloadedFile != null && downloadedFile.exists()) {
                     throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert");
                  }

                  throw new Exception("Fehler beim Download des Kontoauszugs, Datei wurde nicht geladen (NULL)");
               }
            } while (downloadedFileIsFalse);

            String fileResponse = "";
            String fileencoding = "windows-1252";
            if (!localPDFTest) {
               fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
               Logger.trace(
                  WebUtils.getLogIdent(kontonummer)
                     + getLogMethod
                     + "raw-fileResponse witout file-encoding convert: \n\n====================== BEGIN DATA ======================\n"
                     + fileResponse
                     + "\n======================= END DATA =======================\n"
               );
               if (!fileencoding.equals("UTF-8")) {
                  Logger.info(
                     WebUtils.getLogIdent(kontonummer)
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
                  WebUtils.getLogIdent(kontonummer)
                     + getLogMethod
                     + "getDataExport: soeben abgeholte und ausgelesene "
                     + doctype
                     + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
                     + doctext
                     + "\n======================= END DATA =======================\n"
               );
            }

            if (!localTest && !localPDFTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            transData = transData + doctext;
         }

         String transDataPDFs = "";
         boolean haveNewPDFs = true;
         String billLinksPath = null;
         List<WebElement> billLinks = null;
         int billRound = 0;
         if (!localTest && !localPDFTest) {
            WebProgressMonitor.log("Es werden alle notwendigen PDF-Abrechnungen abgerufen ... bitte warten ...");
            String openMenuInboxPath = "//a[contains(@href,'/postfach')]";

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "openMenuInbox", openMenuInboxPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            WebElement logo = seleniumWebDriver.findElement(By.xpath("//div[contains(@class,'logo')]"));
            Actions actions = new Actions(seleniumWebDriver);
            actions.moveToElement(logo).perform();
            String pageDownlodsResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageDownlodsResponse, seleniumWebDriver, kontonummer
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            String maxSearchDate = toDateSimple;
            if (haveNewTrans) {
               String[][] matrixArrayDataTempCSV = StringCharUtils.data2matrixArray(transData.replace("\"", "\\\""), '"', ';');
               maxSearchDate = matrixArrayDataTempCSV[9][0].trim();
               Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "maxSearchDate (oldest Transaction in CSV): " + maxSearchDate);
            }

            WebElement fromDateField = seleniumWebDriver.findElement(By.xpath(fromDateFieldPath));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "fromDateField: " + fromDateField);
            WebElement toDateField = seleniumWebDriver.findElement(By.xpath(toDateFieldPath));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "toDateField: " + toDateField);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "fromDateField", fromDateFieldPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               fromDateField.sendKeys(new CharSequence[]{fromDateSimple});
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "toDateField", toDateFieldPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
               toDateField.sendKeys(new CharSequence[]{maxSearchDate});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim setzen der Abrufzeitraum-Werte oder des Anfordern-Button (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            Select accountSelect = new Select(seleniumWebDriver.findElement(By.name("dokumententyp")));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "accountSelect: " + accountSelect);
            accountSelect.selectByValue("ABRECHNUNGEN");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "searchButton",
                  "//input[@name='aktualisieren']",
                  loaderCatchString,
                  loaderExclusion,
                  loaderPath,
                  loaderText,
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            Thread.sleep(1000L);
            transDataPDFs = "Gesammelte Rechnung(en) für ein Konto der "
               + WebUtils.getLongName(kontonummer)
               + "\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nKartennummer:;"
               + kundennummer.substring(0, 4)
               + " **** **** "
               + kundennummer.substring(12)
               + "\nKontostand:;"
               + amount
               + "\nVerfügbarer Betrag:;"
               + amount
               + "\n\n";
            haveNewPDFs = false;
            billLinksPath = "//input[@value='Details anzeigen']";
            billLinks = null;
            billRound = 0;

            try {
               if (seleniumWebDriver.findElement(By.xpath("//li[contains(.,' keine Abrechnungen') or contains(.,' keine Nachrichten')]")) != null) {
                  transDataPDFs = transDataPDFs + "Datum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
               }
            } catch (Exception waiterror) {
               haveNewPDFs = true;
               Logger.debug(
                  WebUtils.getLogIdent(kontonummer)
                     + "xpath //li[contains(.,' keine Abrechnungen') or contains(' keine Nachrichten')] NICHT gefunden; Es sollten neue Abrechnungen vorhanden sein ..."
               );
               Logger.debug(WebUtils.getLogIdent(kontonummer) + "Lese alle Rechnungs-Links um Anzahl zu erhalten ...");
               billLinks = seleniumWebDriver.findElements(By.xpath(billLinksPath));
               SeleniumUtils.showFormatedListOfAllWebElementsInLog(seleniumWebDriver, billLinksPath);
            }
         }

         File downloadedBill = null;
         String billtext = null;
         String fileType = "";
         if (localPDFTest) {
            haveNewPDFs = true;
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.pdf";
            downloadedBill = new File(docFixTempFilePath);
         }

         while (haveNewPDFs) {
            billRound++;
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest && !localPDFTest) {
                  double MonitorPercent = 30.0 + 29.0 / billLinks.size() * (billRound + 1);
                  WebProgressMonitor.setPercentComplete((int)MonitorPercent);

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "detailsButton",
                        "(" + billLinksPath + ")[" + billRound + "]",
                        loaderCatchString,
                        loaderExclusion,
                        loaderPath,
                        loaderText,
                        true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  Logger.debug(
                     WebUtils.getLogIdent(kontonummer) + getLogMethod + "Warte auf die Fertigstellung des Downloads einer PDF-Rechnung ..."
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
                              "detailsButton",
                              "(" + billLinksPath + ")[" + billRound + "]",
                              loaderCatchString,
                              loaderExclusion,
                              loaderPath,
                              loaderText,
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

               Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "downloaded file: " + downloadedBill.getAbsolutePath());
               fileType = downloadedBill.getName().substring(downloadedBill.getAbsolutePath().lastIndexOf("\\.") + 1).toUpperCase();
               if (!fileType.toLowerCase().equals("txt")
                  && !fileType.toLowerCase().equals("htm")
                  && !fileType.toLowerCase().equals("html")
                  && !fileType.toLowerCase().equals("asp")
                  && !fileType.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     WebUtils.getLogIdent(kontonummer)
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
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "[PDDocument.load FILE]: " + pdf);
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "Erzeuge einen Kontoauszug aus PDF ...");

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
               WebUtils.getLogIdent(kontonummer) + getLogMethod + "getDataExport: soeben abgeholte und umgewandelte PDF-Rechnung (pdftext): \n" + billtext
            );
            pdf.close();
            int idxStart = billtext.indexOf("Buchungstext/Ort;Betrag;Kurs");
            int idxEnd = billtext.indexOf("Neuer Kontostand zum ", idxStart);
            idxEnd = billtext.indexOf("\n", idxEnd);
            billtext = billtext.substring(idxStart, idxEnd);
            if (!localPDFTest) {
               FileUtils.copyFileToDirectory(downloadedBill, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedBill);
            }

            Logger.trace(
               WebUtils.getLogIdent(kontonummer)
                  + getLogMethod
                  + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                  + billtext
                  + "\n======================= END DATA =======================\n"
            );
            transDataPDFs = transDataPDFs + "\n\n" + billtext;
            if (localPDFTest) {
               haveNewPDFs = false;
            } else if (billRound >= billLinks.size()) {
               haveNewPDFs = false;
            }
         }

         Logger.trace(
            WebUtils.getLogIdent(kontonummer)
               + getLogMethod
               + "transdata + transDataPDFs: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n\n\n"
               + transDataPDFs
               + "\n======================= END DATA =======================\n"
         );
         String[] dataResponse = new String[2];
         String csvResponse = transData;
         String pdfResponse = transDataPDFs;
         dataResponse[0] = csvResponse + "\n\n\n\n\n\n" + pdfResponse;
         dataResponse[1] = Double.toString(amount);
         String[][] matrixArrayDataCSV = StringCharUtils.data2matrixArray(csvResponse.replace("\"", "\\\""), '"', ';');
         String[][] matrixArrayDataPDFs = StringCharUtils.data2matrixArray(pdfResponse.replace("\"", "\\\""), '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayDataCSV.length; i++) {
            if (matrixArrayDataCSV[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][0])) {
               Logger.trace(
                  WebUtils.getLogIdent(kontonummer)
                     + getLogMethod
                     + "matrixArrayDataCSV: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  String[] checkColumn = matrixArrayDataCSV[i][0].trim().split("\\.");
                  float testnumber = Float.parseFloat(checkColumn[0]);
                  testnumber = Float.parseFloat(checkColumn[1]);
                  testnumber = Float.parseFloat(checkColumn[2]);
                  String[] checkColumn2 = matrixArrayDataCSV[i][1].trim().split("\\.");
                  float testnumber2 = Float.parseFloat(checkColumn2[0]);
                  testnumber2 = Float.parseFloat(checkColumn2[1]);
                  testnumber2 = Float.parseFloat(checkColumn2[2]);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer) + "matrixArrayDataCSV: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                  );
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace(WebUtils.getLogIdent(kontonummer) + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayDataCSV[i][1].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta = matrixArrayDataCSV[i][0].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  double Betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCSV[i][5]));
                  if (matrixArrayDataCSV[i][6].equals("S")) {
                     Betrag *= -1.0;
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Betrag);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataCSV[i][4]);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  if (matrixArrayDataCSV[i][6].equals("H")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][3])) {
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(StringCharUtils.shrinkString(matrixArrayDataCSV[i][3].replaceAll("\\<.*?\\>", "")));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  if (!matrixArrayDataCSV[i][4].equals("EUR")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Ursprüngliche Währung: " + matrixArrayDataCSV[i][4]);
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Karte: " + matrixArrayDataCSV[i][2]);
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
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

         for (int i = 0; i < matrixArrayDataPDFs.length; i++) {
            if (matrixArrayDataPDFs[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataPDFs[i][0])) {
               Logger.trace(
                  WebUtils.getLogIdent(kontonummer)
                     + getLogMethod
                     + "matrixArrayDataPDFs: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  String[] checkColumn = matrixArrayDataPDFs[i][0].trim().split("\\.");
                  float testnumber = Float.parseFloat(checkColumn[0]);
                  testnumber = Float.parseFloat(checkColumn[1]);
                  testnumber = Float.parseFloat(checkColumn[2]);
                  String[] CheckColumn2 = matrixArrayDataPDFs[i][1].trim().split("\\.");
                  float testnumber2 = Float.parseFloat(CheckColumn2[0]);
                  testnumber2 = Float.parseFloat(CheckColumn2[1]);
                  testnumber2 = Float.parseFloat(CheckColumn2[2]);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer) + "matrixArrayDataPDFs: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                  );
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace(WebUtils.getLogIdent(kontonummer) + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayDataPDFs[i][1].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta = matrixArrayDataPDFs[i][0].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  int transIDX = i;
                  int betragIDX = 3;
                  if (matrixArrayDataPDFs[i].length == 3) {
                     if (i < matrixArrayDataPDFs.length - 1
                        && matrixArrayDataPDFs[i + 1].length == 2
                        && !matrixArrayDataPDFs[i + 1][0].contains("Alter Kontostand vom ")
                        && !matrixArrayDataPDFs[i + 1][0].contains("Neuer Kontostand zum ")) {
                        transIDX = i + 1;
                        betragIDX = 1;
                     }
                  } else if (matrixArrayDataPDFs[i].length > 4) {
                     betragIDX = 6;
                  }

                  double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataPDFs[transIDX][betragIDX]));
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  if (matrixArrayDataPDFs[i].length > 4) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataPDFs[i][3]);
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  if (!matrixArrayDataPDFs[i][betragIDX].contains("-")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataPDFs[i][2])) {
                     String purp = matrixArrayDataPDFs[i][2];
                     if (i < matrixArrayDataPDFs.length - 1
                        && matrixArrayDataPDFs[i + 1].length == 2
                        && !matrixArrayDataPDFs[i + 1][0].contains("Alter Kontostand vom ")
                        && !matrixArrayDataPDFs[i + 1][0].contains("Neuer Kontostand zum ")) {
                        purp = purp + " " + matrixArrayDataPDFs[i + 1][0];
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(purp.replaceAll("\\<.*?\\>", "")));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  if (matrixArrayDataPDFs[i].length > 4 && !matrixArrayDataPDFs[i][3].equals("EUR")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           "Ursprünglicher Betrag: " + matrixArrayDataPDFs[i][4] + " " + matrixArrayDataPDFs[i][3] + "\nzum Kurs: " + matrixArrayDataPDFs[i][5]
                        );
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     WebUtils.getLogIdent(kontonummer)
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

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, true, "");
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            WebUtils.getShortName(kontonummer),
            kundennummer.substring(0, 4) + " **** **** " + kundennummer.substring(12, 16),
            amount,
            amount,
            0.0,
            fromDateSimple,
            toDateSimple,
            ""
         );
         sortetBankArrayListAndData.addAll(sortetTransactionDataList);
         return sortetBankArrayListAndData;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
