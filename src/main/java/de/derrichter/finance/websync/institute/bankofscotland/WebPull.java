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
package de.derrichter.finance.websync.institute.bankofscotland;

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
import java.io.FileInputStream;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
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
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      boolean isSelfException = false;

      try {
         try {
            String messagePath = "//*[@id='datenabgleich' or contains(@class,'modal-dialog')]";
            String closeButtonPath = "//*[contains(@id,'btnClose')]";
            boolean hasAbortButton = false;

            do {
               Logger.info("Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(messagePath)));
               Logger.debug(getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath + "//span//span"))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText("[WebSync:BankOfScotland] ", headlinetext) + " ";
               }

               Logger.debug(getLogMethod + "warnText: " + formWarnText);
               WebDialogs.warn(
                  "Meldung der Bank of Scotland:\n\n\n"
                     + formWarnText.trim()
                     + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                     + "https://banking.bankofscotland.de/eBankingClient/pages/login/login.jsf#login"
                     + "\nan und bestätigen Sie diese Meldung(en).",
                  "institutlogo-bankofscotland.png"
               );
               Logger.debug(getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closeButtonPath)));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception("Meldung(en) der Bank: " + formWarnText.trim());
               }

               hasAbortButton = true;
               Logger.warn("Meldung(en) der Bank: " + formWarnText);
               WebProgressMonitor.log("Meldung(en) der Bank: " + formWarnText);

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "abortButton",
                     "//button[@id='abort_button']",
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
            Logger.info("[WebSync:BankOfScotland] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         String transLinkPath = "(//a[contains(.,'Umsätze')])[2]";

         try {
            wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(transLinkPath)));
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "xPathExpression " + transLinkPath + " ergab kein Ergebnis");
            throw new Exception("Button zur Umsatzanzeige nicht gefunden.  (Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)");
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "translistButton",
               transLinkPath,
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

         Thread.sleep(2000L);
         String transPageSource = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(transPageSource, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         double amount = Double.NaN;

         try {
            String amountText = seleniumWebDriver.findElement(By.xpath("//span[contains(@class,'right-sum')]")).getText();
            Logger.trace(getLogMethod + "amountText: " + amountText);
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
            Logger.debug(getLogMethod + "Amount: " + amount);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Konto-Saldo' fehlgeschlagen: " + error.getMessage());
         }

         double availableAmount = amount;

         try {
            String fromInputPath = "//input[@id='contentForm:inbox-datetimepicker-start']";
            String toInputPath = "//input[@id='contentForm:inbox-datetimepicker-end']";
            String filterButtonPath = "//a[contains(.,'Anzeigen')]";
            seleniumWebDriver = SeleniumUtils.fillDateRangeSearchFields(
               seleniumWebDriver,
               getLogMethod,
               "Bank of Scotland",
               "institutlogo-bankofscotland.png",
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

         String searchPageSource = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(searchPageSource, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String transData = "Automatisch generierter Kontoauszug für ein Konto der Bank of Scotland\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\n";
         boolean haveNewTrans = false;

         try {
            if (seleniumWebDriver.findElement(By.xpath("//section[contains(.,'Zeitraum sind keine Umsätze vorhanden')]")) != null) {
               transData = transData + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
            }
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               "[WebSync:BankOfScotland] xpath //section[contains(.,'Zeitraum sind keine Umsätze vorhanden')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
         }

         File downloadedFile = null;
         String doctext = null;
         String doctype = "???";
         boolean localTest = false;
         if (localTest) {
            haveNewTrans = true;
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.xls";
            downloadedFile = new File(docFixTempFilePath);
         }

         if (haveNewTrans) {
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest) {
                  String downloadButtonPath = "//a[contains(@data-wt,'excel-download')]";
                  WebElement downloadButton = seleniumWebDriver.findElement(By.xpath(downloadButtonPath));
                  JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
                  jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{downloadButton});

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "downloadButton",
                        downloadButtonPath,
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

                  Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

               Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               doctype = downloadedFile.getAbsolutePath().substring(downloadedFile.getAbsolutePath().lastIndexOf(".") + 1).toUpperCase();
               if (!doctype.toLowerCase().equals("txt")
                  && !doctype.toLowerCase().equals("htm")
                  && !doctype.toLowerCase().equals("html")
                  && !doctype.toLowerCase().equals("asp")
                  && !doctype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     "[WebSync:BankOfScotland] "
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
                  throw new Exception("Fehler beim Download des Kontoauszugs, es wird immer ein falsches Dokument geliefert: Typ: " + doctype);
               }
            } while (downloadedFileIsFalse);

            FileInputStream fis = new FileInputStream(downloadedFile);
            HSSFWorkbook workbook = new HSSFWorkbook(fis);
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "[workbook " + doctype + "-FILE]: " + workbook);
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "Erzeuge einen Kontoauszug aus dem " + doctype + "-Dokument ...");

            try {
               for (Row row : workbook.getSheetAt(0)) {
                  Iterator<Cell> cellIterator = row.cellIterator();

                  while (cellIterator.hasNext()) {
                     Cell cell = cellIterator.next();
                     doctext = doctext + StringCharUtils.shrinkString(cell.toString()) + ";";
                  }

                  doctext = doctext + "\n";
               }

               workbook.close();
               fis.close();
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Beim Lesen der hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.trace(
               "[WebSync:BankOfScotland] " + getLogMethod + "getDataExport: soeben abgeholte und ausgelesene " + doctype + "-Rechnung (text): \n" + doctext
            );
            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            Logger.trace(
               "[WebSync:BankOfScotland] "
                  + getLogMethod
                  + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            transData = doctext;
         }

         Logger.trace(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "transData: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n======================= END DATA =======================\n"
         );
         String[] dataResponse = new String[]{transData, String.valueOf(amount)};
         String[][] transDataArray = StringCharUtils.data2matrixArray(transData.replace("\"", ""), '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < transDataArray.length; i++) {
            if (transDataArray[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(transDataArray[i][0])) {
               Logger.trace(
                  "[WebSync:BankOfScotland] "
                     + getLogMethod
                     + "transDataArray: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  String[] CheckColumn = transDataArray[i][0].split("\\.");
                  float testnumber = Float.parseFloat(CheckColumn[0]);
                  testnumber = Float.parseFloat(CheckColumn[1]);
                  testnumber = Float.parseFloat(CheckColumn[2]);
                  Logger.trace(
                     "[WebSync:BankOfScotland] transDataArray: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                  );
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = transDataArray[i][0].split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta = transDataArray[i][1].split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(StringCharUtils.mathRound(Double.parseDouble(StringCharUtils.parseAndFormatAmount(transDataArray[i][4])), 2));
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(transDataArray[i][2]);
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(transDataArray[i][3]));
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + StringCharUtils.shrinkString(((ArrayList)transactionDataList.get(arrayRowCount)).get(12).toString())
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     "[WebSync:BankOfScotland] "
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

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, false, "");
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "BankOfScotland", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
