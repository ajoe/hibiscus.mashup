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
package de.derrichter.finance.websync.institute.n26;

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
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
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
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;
      Logger.trace("[WebSync:N26] " + getLogMethod + "fromDateSimple: " + fromDateSimple);
      Logger.trace("[WebSync:N26] " + getLogMethod + "toDateSimple: " + toDateSimple);
      SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy");
      Date dateFrom = sdf.parse(fromDateSimple);
      long dateFromMilli = dateFrom.getTime();
      Logger.trace("[WebSync:N26] " + getLogMethod + "dateFromMilli: " + dateFromMilli);
      long dateToMilli = System.currentTimeMillis();
      Logger.trace("[WebSync:N26] " + getLogMethod + "dateToMilli: " + dateToMilli);
      SimpleDateFormat edf = new SimpleDateFormat("yyyy-MM-dd");
      fromDateSimple = edf.format(dateFrom);
      Logger.trace("[WebSync:N26] " + getLogMethod + "fromDateSimple: " + fromDateSimple);
      toDateSimple = edf.format(System.currentTimeMillis());
      Logger.trace("[WebSync:N26] " + getLogMethod + "toDateSimple: " + toDateSimple);

      try {
         try {
            String messagePath = "//div[@id='mailboxtermsconditions-submitButton' or @id='welcome-process-form' or @id='datenabgleich' or contains(@class,'modal-dialog') or contains(.,'Upgrade zu N26 Smart') or contains(.,'Upgrade zu N26 Business Smart')]";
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
               if (!formWarnText.contains("Upgrade zu N26")) {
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

         try {
            Logger.debug("[WebSync:N26] " + getLogMethod + "Suche Schaltfläche auf deutscher Sprache...");
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[contains(text(),'Suchen')]")));
         } catch (Exception error1) {
            isSelfException = true;
            throw new Exception(
               "Unerwartete Meldung bzw. Seite oder Sprache konnte nicht gefunden werden; Stellen Sie in Ihrem Online-Account unter App-Einstellungen die Sprache auf 'Deutsch'; Ist dies der Fall informieren Sie bitte den Entwickler im Forum."
            );
         }

         double amount;
         double availableAmount;

         try {
            String amountPath = "(//section//span[contains(.,'€')])[1]";
            Logger.debug("[WebSync:N26] " + getLogMethod + "read amount ...");
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountPath)));
            String amountText = seleniumWebDriver.findElement(By.xpath(amountPath)).getText();
            Logger.debug("[WebSync:N26] " + getLogMethod + "amountText: " + amountText);
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
            availableAmount = amount;
         } catch (Exception error1) {
            isSelfException = true;
            throw new Exception("Auslesen des Kontostands fehlerhaft: " + ExceptionUtils.getStackTrace(error1));
         }

         WebProgressMonitor.setPercentComplete(30);
         boolean localTest = false;
         File downloadedFile = null;
         if (localTest) {
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
            downloadedFile = new File(docFixTempFilePath);
         }

         String submitDownloadPath = null;
         String downloadResponse = null;
         if (!localTest) {
            String downloadsXpath = "//a[contains(@href,'download')";

            try {
               wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadsXpath)));
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "gotoDownloads",
                  downloadsXpath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               Logger.warn("[WebSync:N26] " + getLogMethod + "Click on Xpath fail or no Element: " + downloadsXpath);
               Logger.info("[WebSync:N26] " + getLogMethod + "Direct-Call Page: " + "https://app.n26.com/downloads");
               seleniumWebDriver.get("https://app.n26.com/downloads");
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.debug(
                  "[WebSync:N26] " + getLogMethod + "downloads-page: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            }

            String pageDownlodsResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(pageDownlodsResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            try {
               WebElement fromDate = seleniumWebDriver.findElement(By.id("start-date-picker"));
               Logger.debug("[WebSync:N26] " + getLogMethod + "fromDate: " + fromDate);
               WebElement toDate = seleniumWebDriver.findElement(By.id("end-date-picker"));
               Logger.debug("[WebSync:N26] " + getLogMethod + "toDate: " + toDate);
               fromDate.clear();
               fromDate.sendKeys(new CharSequence[]{fromDateSimple});
            } catch (Exception error) {
               throw new Exception(
                  "Fehler beim Setzen des Umsatz-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            // Fork 1.0.1: N26 hat den Button im August 2025 in "Herunterladen" umbenannt; daher primär über das data-testid-Attribut suchen.
            submitDownloadPath = "//button[@data-testid='download-csv-submit-button' or normalize-space()='CSV herunterladen']";

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitDownload",
                  submitDownloadPath,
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

            downloadResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(downloadResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.debug("[WebSync:N26] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

         Logger.debug("[WebSync:N26] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
         String csvResponse = "";
         String fileResponse = "";
         String fileencoding = "UTF-8";
         fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
         Logger.trace(
            "[WebSync:N26] "
               + getLogMethod
               + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
               + fileResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!fileencoding.equals("UTF-8")) {
            Logger.info(
               "[WebSync:N26] "
                  + getLogMethod
                  + "CSV-Datei mit Zeichen-Codierung '"
                  + fileencoding
                  + "' auslesen und zu System-Codierung '"
                  + System.getProperty("file.encoding")
                  + "' konvertieren..."
            );
            byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
            csvResponse = new String(filebytes, System.getProperty("file.encoding"));
         } else {
            csvResponse = fileResponse;
         }

         FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
         if (!localTest) {
            Logger.debug("[WebSync:N26] " + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
         }

         csvResponse = csvResponse.replaceAll("\\n\"", "\"");
         Logger.trace(
            "[WebSync:N26] "
               + getLogMethod
               + "csvResponse: \n\n====================== BEGIN DATA ======================\n"
               + csvResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!csvResponse.contains("<html") && !csvResponse.contains("<head")) {
            if (csvResponse.contains("from must be equal or after account open date")) {
               String newFromDate = csvResponse.substring(csvResponse.indexOf("open date") + 11, csvResponse.indexOf("open date") + 21);
               Logger.debug("[WebSync:N26] " + getLogMethod + "fromDate: " + newFromDate);

               try {
                  WebElement fromDate = seleniumWebDriver.findElement(By.id("start-date-picker"));
                  Logger.debug("[WebSync:N26] " + getLogMethod + "fromDate: " + fromDate);
                  fromDate.clear();
                  fromDate.sendKeys(new CharSequence[]{newFromDate});
               } catch (Exception error) {
                  throw new Exception(
                     "Fehler beim Setzen des Umsatz-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitDownload",
                     submitDownloadPath,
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
                  WebUtils.checkSeleniumResponseHasError(downloadResponse, seleniumWebDriver);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               File file2 = null;
               Logger.debug("[WebSync:N26] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

               do {
                  Thread.sleep(500L);
                  int waiter = 0;

                  do {
                     file2 = FileSysUtils.lastFileModified(BrowserFactory.downloadDir());
                     if (file2 == null) {
                        Thread.sleep(1000L);
                        waiter++;
                     }
                  } while (file2 == null && waiter < 30);

                  if (file2 == null || !file2.exists()) {
                     isSelfException = true;
                     throw new Exception(
                        "Download des Kontoauszuges nicht erfolgreich! (=NULL); Blockiert ein Sicherheitsprogramm? Ausnahmen für die Pfade: '"
                           + System.getProperty("chromium.root.path")
                           + "' und '"
                           + BrowserFactory.downloadDir()
                           + "' eintragen"
                     );
                  }
               } while (file2.getAbsolutePath().endsWith(".crdownload") || file2.getAbsolutePath().endsWith(".tmp"));

               Logger.debug("[WebSync:N26] " + getLogMethod + "downloaded file: " + file2.getAbsolutePath());
               csvResponse = "";
               fileResponse = "";
               fileencoding = "UTF-8";
               fileResponse = new String(FileUtils.readFileToString(file2, Charset.forName(fileencoding)));
               Logger.trace(
                  "[WebSync:N26] "
                     + getLogMethod
                     + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                     + fileResponse
                     + "\n======================= END DATA =======================\n"
               );
               if (!fileencoding.equals("UTF-8")) {
                  Logger.info(
                     "[WebSync:N26] "
                        + getLogMethod
                        + "CSV-Datei mit Zeichen-Codierung '"
                        + fileencoding
                        + "' auslesen und zu System-Codierung '"
                        + System.getProperty("file.encoding")
                        + "' konvertieren..."
                  );
                  byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
                  csvResponse = new String(filebytes, System.getProperty("file.encoding"));
               } else {
                  csvResponse = fileResponse;
               }

               FileUtils.copyFileToDirectory(file2, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:N26] " + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(file2);
               Logger.trace(
                  "[WebSync:N26] "
                     + getLogMethod
                     + "csvResponse: \n\n====================== BEGIN DATA ======================\n"
                     + csvResponse
                     + "\n======================= END DATA =======================\n"
               );
               if (csvResponse.contains("<html") || csvResponse.contains("<head")) {
                  throw new Exception(
                     "Kontoauszug abholen fehlgeschlagen! Beinhaltet falsche Daten. Bitte neu versuchen oder überprüfen Sie dies mit einem manuellen Download auf der Bank-Homepage"
                  );
               }
            }

            String[] dataResponse = new String[]{csvResponse, String.valueOf(amount)};
            String[][] matrixArrayDataCSV = StringCharUtils.data2matrixArray(csvResponse, '"', ',');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < matrixArrayDataCSV.length; i++) {
               if (matrixArrayDataCSV[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][0])) {
                  Logger.trace(
                     "[WebSync:N26] "
                        + getLogMethod
                        + "matrixArrayDataCSV: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] checkColumn = matrixArrayDataCSV[i][0].split("-");
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                     Logger.trace("[WebSync:N26] matrixArrayDataCSV: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ...");
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace("[WebSync:N26] " + getLogMethod + e.toString());
                     continue;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayDataCSV[i][0].split("-");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[0], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[2], 10))
                        );
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     if (StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][1])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                     } else {
                        String[] arraydatum2 = matrixArrayDataCSV[i][1].split("-");
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              SysUtils.getDate(
                                 Integer.parseInt(arraydatum2[0], 10), Integer.parseInt(arraydatum2[1], 10) - 1, Integer.parseInt(arraydatum2[2], 10)
                              )
                           );
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     Double Betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCSV[i][7]));
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Betrag);
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     // Fork 1.0.4: englischen N26-Buchungstyp (z. B. "Presentment") ins Deutsche übersetzen
                     String buchungstyp = N26Buchungstyp.deutsch(matrixArrayDataCSV[i][4], Betrag);
                     if (!StringCharUtils.isNullOrEmptyOrNothing(buchungstyp)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(buchungstyp);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][5])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataCSV[i][5]);
                     } else if (!StringCharUtils.isNullOrEmptyOrNothing(buchungstyp)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(buchungstyp);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][3])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataCSV[i][3]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][2])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayDataCSV[i][2]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     String iban = matrixArrayDataCSV[i][3];
                     String gegenkontoNummer = "";
                     String GegenkontoBLZ = "";
                     if (!StringCharUtils.isNullOrEmptyOrNothing(iban) && StringCharUtils.isIbanCountryStructure(iban) && iban.startsWith("DE")) {
                        gegenkontoNummer = iban.substring(12, 22);
                        GegenkontoBLZ = iban.substring(4, 12);
                     } else if (!StringCharUtils.isNullOrEmptyOrNothing(iban)) {
                        gegenkontoNummer = iban;
                        if (!StringCharUtils.isIbanCountryStructure(iban)) {
                           iban = "";
                        }
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoNummer);
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(GegenkontoBLZ);
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][8])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              "Betrag Fremdwährung: "
                                 + matrixArrayDataCSV[i][8]
                                 + " "
                                 + matrixArrayDataCSV[i][9]
                                 + "\nWechselkurs: "
                                 + matrixArrayDataCSV[i][10]
                           );
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + StringCharUtils.shrinkString(((ArrayList)transactionDataList.get(arrayRowCount)).get(12).toString())
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:N26] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:N26] "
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
               "N26", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
