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
package de.derrichter.finance.websync.institute.milesandmore;

import de.derrichter.finance.websync.connector.BrowserFactory;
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
      String maskedCreditcardNumber,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         Logger.debug(
            "[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "Check ob in der Kontoübersicht die Kreditkartennummer enthalten ist ..."
         );
         String formatedMaskNumber = "**** " + maskedCreditcardNumber.substring(maskedCreditcardNumber.length() - 4);
         Logger.trace("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "checkCardNr (formated): " + formatedMaskNumber);

         try {
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'" + formatedMaskNumber + "')]")));
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "OK - Kreditkartennummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception(
               "Abbruch: Ihre angegebene Kreditkartennummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen"
            );
         }

         Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "Check ob der Karten-Tab gewechselt werden muss...");
         String cardSelectorPath = "//span[contains(.,'" + formatedMaskNumber + "')]//ancestor::a[contains(@id,'credit-card')]";
         String tabID = "";
         boolean tabIsActive = true;

         try {
            tabID = seleniumWebDriver.findElement(By.xpath(cardSelectorPath)).getAttribute("id");
            Logger.trace("[WebSync:Miles&&More] " + getLogMethod + "asked tabID: " + tabID);
            String tabName = seleniumWebDriver.findElement(By.xpath(cardSelectorPath)).getAttribute("aria-label");
            Logger.trace("[WebSync:Miles&&More] " + getLogMethod + "asked tabName: " + tabName);
            String tabClass = "";

            try {
               tabClass = seleniumWebDriver.findElement(By.xpath(cardSelectorPath)).getAttribute("aria-current");
            } catch (Exception error) {
               tabIsActive = false;
            }

            Logger.trace("[WebSync:Miles&&More] " + getLogMethod + "current tabClass: " + tabClass);
            if (tabClass == null || !tabClass.contains("page")) {
               tabIsActive = false;
            }
         } catch (TimeoutException | NoSuchElementException noTab) {
            Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "keine Tab-ID gefunden, ist wohl Single-Container: " + noTab.getMessage());
         }

         try {
            if (!StringCharUtils.isNullOrEmptyOrNothing(tabID) && !tabIsActive) {
               Logger.info("[WebSync:Miles&&More] " + getLogMethod + "Angefragter Tab nicht aktiv, es wird gewechselt...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "tabButton",
                  cardSelectorPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            }
         } catch (Exception tabChange) {
            isSelfException = true;
            throw new Exception("Tab-Wechsel fehlgeschlagen: " + ExceptionUtils.getStackTrace(tabChange));
         }

         Thread.sleep(2500L);
         String downloadButtonPath = "//button[contains(@id,'transactions-export')]";
         wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadButtonPath)));

         double amount;

         try {
            Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "read amount ...");
            String amountTextPath = "//div[contains(@id,'card-balance') or contains(@class,'creditStyle')]";
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountTextPath)));
            String amountText = seleniumWebDriver.findElement(By.xpath(amountTextPath)).getText();
            Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "amountText: " + amountText);
            Logger.trace(
               "[WebSync:Miles&&More] "
                  + getLogMethod
                  + "amountText html: "
                  + seleniumWebDriver.findElement(By.xpath(amountTextPath)).getAttribute("outerHTML")
            );
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         } catch (Exception error1) {
            isSelfException = true;
            throw new Exception("Auslesen des Kontostands fehlerhaft: " + ExceptionUtils.getStackTrace(error1));
         }

         double availableAmount = Double.NaN;

         try {
            String availableAmountText = seleniumWebDriver.findElement(By.xpath("//div[@id='card-limit']")).getText().trim();
            Logger.trace("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "availableAmountText: " + availableAmountText);
            availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Verfügbarer Betrag' fehlgeschlagen: " + error.getMessage());
         }

         String transData = "Automatisch generierter Kontoauszug für ein Konto der Miles && More Kreditkarte\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + maskedCreditcardNumber
            + "\nKontostand:;"
            + amount
            + "\nVerfügbarer Betrag:;"
            + availableAmount
            + "\n\n";
         boolean haveNewTrans = false;

         try {
            if (seleniumWebDriver.findElement(By.xpath("//*[contains(.,'r den angegebenen Zeitraum sind keine Ums')]")) != null) {
               transData = transData + "Datum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
            }
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               "[WebSync:Miles&&More] xpath ///*[contains(.,'r den angegebenen Zeitraum sind keine Ums')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
         }

         File downloadedFile = null;
         String doctext = "";
         String filetype = "";
         boolean localTest = false;
         if (localTest) {
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
            downloadedFile = new File(docFixTempFilePath);
         }

         if (haveNewTrans) {
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest) {
                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "downloadMenu",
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

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "csvExport",
                        "//li[contains(.,'CSV') or contains(.,'Excel')]",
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

                  Logger.debug(
                     "[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ..."
                  );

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

               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               filetype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
               if (!filetype.toLowerCase().equals("txt")
                  && !filetype.toLowerCase().equals("htm")
                  && !filetype.toLowerCase().equals("html")
                  && !filetype.toLowerCase().equals("asp")
                  && !filetype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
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
            String fileencoding = "windows-1252";
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            Logger.trace(
               "[WebSync:Miles&&More] ".replace("&&", "&")
                  + getLogMethod
                  + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN DATA ======================\n"
                  + fileResponse
                  + "\n======================= END DATA =======================\n"
            );
            if (!fileencoding.equals("UTF-8")) {
               Logger.info(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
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
               "[WebSync:Miles&&More] ".replace("&&", "&")
                  + getLogMethod
                  + "getDataExport: soeben abgeholte und ausgelesene "
                  + filetype
                  + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            // Fork 1.0.5: aus Nightly 0.9.83 übernommen: ";foreign-trx-fee" im Verwendungszweck stört den CSV-Parser
            transData = doctext.replace(";foreign-trx-fee", ",foreign-trx-fee");
         }

         String[] dataResponseArray = new String[]{transData, Double.toString(amount)};
         String[][] matrixArrayData = StringCharUtils.data2matrixArray(
            StringCharUtils.replaceDoubleQuotesInDoubleQuotes(transData, ";"), '"', ';'
         );
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayData.length; i++) {
            if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
               Logger.trace(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );
               if (matrixArrayData[i].length >= 5
                  && matrixArrayData[i][6].equals("Gebucht")
                  && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])
                  && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][1])) {
                  try {
                     String[] checkColumn = matrixArrayData[i][0].split("\\.");
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + "matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  }

                  Date currentCSVdate = new SimpleDateFormat("dd.MM.yyyy").parse(matrixArrayData[i][0].substring(0, 10));
                  Date fromDate = new SimpleDateFormat("dd.MM.yyyy").parse(fromDateSimple);
                  Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "CurrentCSVdate: " + currentCSVdate + " | " + currentCSVdate.getTime());
                  if (currentCSVdate.getTime() < fromDate.getTime()) {
                     Logger.debug(
                        "toDate="
                           + fromDateSimple
                           + ";currentCSVdate="
                           + matrixArrayData[i][0].substring(0, 10)
                           + " --- CurrentCSVdate '"
                           + currentCSVdate.getTime()
                           + "' soll nun kleiner oder gleich sein als toDate: '"
                           + fromDate.getTime()
                     );
                     Logger.info(
                        "[WebSync:Miles&&More] CSV-Zeile ("
                           + matrixArrayData[i][0]
                           + ";"
                           + matrixArrayData[i][1]
                           + ";"
                           + matrixArrayData[i][2]
                           + ") ist älter als der Abrufzeitraum ... daher kein weiteres Auslesen mehr"
                     );
                     break;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][0].substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10))
                        );
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     String[] arrayvaluta = matrixArrayData[i][1].substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(
                              Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                           )
                        );
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][2]));
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     if (matrixArrayData[i][5].contains("zinsen")) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zinsen vor Steuern");
                     } else if (!String.valueOf(betrag).contains("-") && matrixArrayData[i][5].equals("unknown")) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Zahlung / Überweisung");
                     } else if (!matrixArrayData[i][5].equals("unknown")) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][5]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                     }

                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][4])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(StringCharUtils.shrinkString(matrixArrayData[i][4].replaceAll("\\<.*?\\>", "")));
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][7])) {
                        String kommentar = "Ursprünglicher Betrag: " + matrixArrayData[i][7];
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][8])) {
                           kommentar = kommentar + "\nUmrechnungskurs: " + matrixArrayData[i][8];
                        }

                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(kommentar);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:Miles&&More] ".replace("&&", "&")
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

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
            transactionDataList, true, "needTransPurpFusion"
         );
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "Miles&&More".replace("&&", "&"), maskedCreditcardNumber, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
