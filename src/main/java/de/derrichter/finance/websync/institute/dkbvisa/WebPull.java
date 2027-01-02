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
package de.derrichter.finance.websync.institute.dkbvisa;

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
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String unterkonto,
      String lastTransDate,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Kontenübersicht aufrufen ... (GET " + "https://banking.dkb.de/login" + ")");

      try {
         seleniumWebDriver.get("https://banking.dkb.de/login");
         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         // Fork 1.0.5: aus Nightly 0.9.83 übernommen
         Thread.sleep(5000L);
         Logger.debug(
            "[WebSync:DKB-Visa] " + getLogMethod + "accountspage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
         );
      } catch (Exception error) {
         isSelfException = true;
         throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
      }

      String pageLoginAccounts = seleniumWebDriver.getPageSource();

      try {
         WebUtils.checkSeleniumResponseHasError(pageLoginAccounts, seleniumWebDriver);
      } catch (Exception error) {
         isSelfException = true;
         throw new Exception("Fehler auf der Kontoübersicht-Seite: " + error.getMessage());
      }

      boolean isCorrectDKBcreditcardnumber = true;
      if (unterkonto.length() != 16) {
         isCorrectDKBcreditcardnumber = false;
      }

      if (isCorrectDKBcreditcardnumber && !unterkonto.substring(4, 12).equals("********")) {
         isCorrectDKBcreditcardnumber = false;
      }

      if (isCorrectDKBcreditcardnumber) {
         try {
            String checkNumber = unterkonto.substring(0, 4);
            float testnumber = Float.parseFloat(checkNumber);
            testnumber = Float.parseFloat(checkNumber);
            String checkNumber2 = unterkonto.substring(12, 16);
            float testnumber2 = Float.parseFloat(checkNumber2);
            testnumber2 = Float.parseFloat(checkNumber2);
         } catch (NumberFormatException e) {
            isCorrectDKBcreditcardnumber = false;
         }
      }

      if (!isCorrectDKBcreditcardnumber) {
         isSelfException = true;
         throw new Exception(
            "Die übergebene Kreditkartennummer ist nicht im erforderlichen Format angegeben: 1234********5678 (ersten 4 Stellen + 8 Sternchen + letzen 4 Stellen)"
         );
      }

      try {
         String cardTransPath = "// a[contains(.,'" + unterkonto.substring(0, 4) + "') and contains(.,'" + unterkonto.substring(12, 16) + "')]";
         Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Check ob in der Kontoübersicht die Kreditkartennummer enthalten ist ...");
         Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "checkCardNr (formated): " + unterkonto);

         try {
            wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardTransPath)));
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "OK - Kreditkartennummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception(
               "Abbruch: Ihre angegebene Kreditkartennummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen"
            );
         }

         double cardLimitAmount = Double.NaN;
         double availableAmount = Double.NaN;
         String pageAfterLoginResponse = null;
         String kkInfoUrlPath = "//a[contains(@aria-label,'"
            + unterkonto.substring(0, 4)
            + "') and contains(@aria-label,'"
            + unterkonto.substring(12, 16)
            + "') and contains(@href,'details')]";
         Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "kkInfoUrlPath: " + kkInfoUrlPath);

         try {
            wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(kkInfoUrlPath)));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "kkInfoUrlPath",
                  kkInfoUrlPath,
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

            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Thread.sleep(3000L);
            pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageAfterLoginResponse, seleniumWebDriver
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            try {
               String limitAmountText = seleniumWebDriver.findElement(By.xpath("//span[contains(.,'limit')]//following::span[contains(.,'€')]"))
                  .getText()
                  .trim();
               Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + "cardLimitAmountText: " + limitAmountText);
               cardLimitAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(limitAmountText));
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Auslesen des 'Kartenlimit Betrag' fehlgeschlagen: " + error.getMessage());
            }
         } catch (TimeoutException | NoSuchElementException noDetailsLink) {
            Logger.warn(
               "[WebSync:DKB-Visa] "
                  + getLogMethod
                  + "Link von Kartendetails nicht gefunden. Auslesen von 'Kreditlimit' nicht möglich, wird daher zurückgesetzt! Karte vermutlich gesperrt. Falls nicht: " + EntwicklerHinweis.TEXT // Fork 1.0.24: GitHub statt Forum
            );
            WebProgressMonitor.log(
               "Info-Warnung: Link von Kartendetails nicht gefunden. Auslesen von 'Kreditlimit' nicht möglich, wird daher zurückgesetzt! Karte vermutlich gesperrt. Falls nicht: " + EntwicklerHinweis.TEXT // Fork 1.0.24: GitHub statt Forum
            );
         }

         String cookieDetectPath = "iframe:privacy-iframe";
         String cookieAcceptPath = "//button[@class='btn refuse-all']";
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:DKB-Visa] ",
            "Deutsche Kreditbank AG (VISA)",
            "institutlogo-dkbvisa.png",
            cookieDetectPath,
            cookieAcceptPath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         Logger.info("[WebSync:DKB-Visa] " + getLogMethod + "Keditkartenübersicht aufrufen ... (GET " + "https://banking.dkb.de/login" + ")");

         try {
            seleniumWebDriver.get("https://banking.dkb.de/login");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            // Fork 1.0.5: aus Nightly 0.9.83 übernommen
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(3000L);
            Logger.debug(
               "[WebSync:DKB-Visa] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(cardTransPath)));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "cardTransactions",
                  cardTransPath,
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
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         // Fork 1.0.5: aus Nightly 0.9.83 übernommen – auf den neuen CSV-Eintrag warten
         SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         Thread.sleep(3000L);
         wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//li[@id='csv']//span/*/*")));
         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         File downloadedFile = null;
         String doctext = null;
         String filetype = "";
         boolean localTest = false;
         if (localTest) {
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
            downloadedFile = new File(docFixTempFilePath);
         }

         boolean downloadedFileIsFalse = false;
         int downloadCount = 1;

         do {
            if (!localTest) {
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "csvExport",
                     "//li[@id='csv'][last()]", // Fork 1.0.5: neuer CSV-Eintrag laut Nightly 0.9.83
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
                        + "\nAuf dieser Seite befindliche buttons zur Analyse:"
                        + SeleniumUtils.getFormatedListOfAllWebElements(seleniumWebDriver, "//button")
                  );
               }

               Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
            filetype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
            if (!filetype.toLowerCase().equals("txt")
               && !filetype.toLowerCase().equals("htm")
               && !filetype.toLowerCase().equals("html")
               && !filetype.toLowerCase().equals("asp")
               && !filetype.toLowerCase().equals("js")) {
               downloadedFileIsFalse = false;
            } else {
               Logger.warn(
                  "[WebSync:DKB-Visa] "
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
            "[WebSync:DKB-Visa] "
               + getLogMethod
               + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN DATA ======================\n"
               + fileResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!fileencoding.equals("UTF-8")) {
            Logger.info(
               "[WebSync:DKB-Visa] "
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
            "[WebSync:DKB-Visa] "
               + getLogMethod
               + "getDataExport: soeben abgeholte und ausgelesene "
               + filetype
               + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
               + doctext
               + "\n======================= END DATA =======================\n"
         );
         if (!localTest) {
            FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
            Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
         }

         String[][] csvDataRow = StringCharUtils.data2matrixArray(doctext, '"', ';');
         double amount = Double.NaN;
         boolean foundAmount = false;

         for (int i = 0; i < csvDataRow.length; i++) {
            if (csvDataRow[i].length > 0 && csvDataRow[i][0].contains("Saldo vom ")) {
               Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Datum des Saldo des RAW-Kontoauszuges (csvDataRow): " + csvDataRow[i][0]);
               Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Saldo des RAW-Kontoauszuges (csvDataRow): " + csvDataRow[i][1]);
               if (StringCharUtils.isNullOrEmptyOrNothing(csvDataRow[i][1])) {
                  isSelfException = true;
                  throw new Exception("Guthaben von der Deutsche Kreditbank AG (VISA) nicht angegeben! Fehlt im Kontoauszug");
               }

               amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(csvDataRow[i][1].replace("--", "")));
               Logger.debug("[WebSync:DKB-Visa] " + getLogMethod + "Amount: " + amount);
               foundAmount = true;
               break;
            }
         }

         if (!foundAmount) {
            isSelfException = true;
            throw new Exception("Guthaben von der Deutsche Kreditbank AG (VISA) nicht gefunden! (" + EntwicklerHinweis.TEXT + ")");
         }

         availableAmount = amount + cardLimitAmount;
         String[] dataResponseArray = new String[]{doctext, Double.toString(amount)};
         String[][] matrixArrayData = csvDataRow;
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayData.length; i++) {
            if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
               Logger.trace(
                  "[WebSync:DKB-Visa] "
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  if (!matrixArrayData[i][2].equals("Ja") && !matrixArrayData[i][2].equals("Nein") && !matrixArrayData[i][2].equals("Gebucht")) {
                     continue;
                  }
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace("[WebSync:DKB-Visa] " + getLogMethod + e.toString());
                  continue;
               }

               if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0]) && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][1])) {
                  long lastTransDateTime = new SimpleDateFormat("yyyy-MM-dd").parse(lastTransDate).getTime();
                  long buchungsDateTime = new SimpleDateFormat("dd.MM.yyyy")
                     .parse(matrixArrayData[i][0].substring(0, 6) + "20" + matrixArrayData[i][0].substring(6, 8))
                     .getTime();
                  if (buchungsDateTime < lastTransDateTime) {
                     Logger.debug(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "Buchungsdatum '"
                           + matrixArrayData[i][0]
                           + "' ist älter als das letzte Umsatzdatum, daher keine weitere Verarbeitung"
                     );
                     break;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][0].substring(0, 8).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(
                              Integer.parseInt("20" + arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)
                           )
                        );
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     String[] arrayvaluta = matrixArrayData[i][1].substring(0, 8).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(
                              Integer.parseInt("20" + arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                           )
                        );
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][5]));
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     if (matrixArrayData[i][3].contains("zinsen")) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zinsen vor Steuern");
                     } else if (!String.valueOf(betrag).contains("-")) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                     }

                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][3])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(StringCharUtils.shrinkString(matrixArrayData[i][3].replaceAll("\\<.*?\\>", "")));
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][6])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Ursprünglicher Betrag: " + matrixArrayData[i][6]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:DKB-Visa] "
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
         }

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, true, "");
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "DKB-Visa", unterkonto, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
