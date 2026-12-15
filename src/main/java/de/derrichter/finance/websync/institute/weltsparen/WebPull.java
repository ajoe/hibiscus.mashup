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
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.File;
import java.nio.charset.Charset;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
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
      WebDriverWait wait15 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      boolean isSelfException = false;

      try {
         WebElement acceptNews = null;

         try {
            acceptNews = seleniumWebDriver.findElement(By.id("newsletterOptInModal"));
         } catch (Exception ignored) {
         }

         if (acceptNews != null) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "closeNewsletter",
                  "//span[@id='newsletterModalCrossIcon']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Newsletter-Anfrage konnte nicht geschlossen werden: " + ExceptionUtils.getStackTrace(error));
            }
         }

         String profileButtonPath = "//header//button[last()]";
         wait15.until(ExpectedConditions.presenceOfElementLocated(By.xpath(profileButtonPath)));
         WebElement profileButton = seleniumWebDriver.findElement(By.xpath(profileButtonPath));
         profileButton.click();
         SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);

         double amount;
         double availableAmount;

         try {
            Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "read amount ...");
            String amountTextPath = "(//span[contains(@class,'AmountLabel')])[1]";
            String availableAmountTextPath = "(//span[contains(@class,'AmountLabel')])[2]";
            String amountText = seleniumWebDriver.findElement(By.xpath(amountTextPath)).getText();
            Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "amountText: " + amountText);
            Logger.trace(
               "[WebSync:WeltSparen] " + getLogMethod + "amountText html: " + seleniumWebDriver.findElement(By.xpath(amountTextPath)).getAttribute("outerHTML")
            );
            String availableAmountText = seleniumWebDriver.findElement(By.xpath(availableAmountTextPath)).getText();
            Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "availableAmountText: " + availableAmountText);
            Logger.trace(
               "[WebSync:WeltSparen] "
                  + getLogMethod
                  + "availableAmountText html: "
                  + seleniumWebDriver.findElement(By.xpath(availableAmountTextPath)).getAttribute("outerHTML")
            );
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
            availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
         } catch (Exception error1) {
            isSelfException = true;
            throw new Exception("Auslesen des Kontostands fehlerhaft: " + ExceptionUtils.getStackTrace(error1));
         }

         try {
            seleniumWebDriver.get("https://www.weltsparen.de/account-transactions/");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageDownlodsResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageDownlodsResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String transData = "Automatisch generierter Kontoauszug für ein Konto der WeltSparen - Raisin GmbH\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\nVerfügbarer Betrag:;"
            + availableAmount
            + "\n\n";
         boolean haveNewTrans = false;

         try {
            Thread.sleep(2000L);
            if (seleniumWebDriver.findElement(
                  By.xpath(
                     "//*[not(self::html) and not(self::body) and not(self::script) and (contains(.,'es gibt keine Daten') or contains(.,'Keine Umsätze vorhanden'))]"
                  )
               )
               != null) {
               Logger.debug(
                  "[WebSync:WeltSparen] xpath //*[not(self::html) and not(self::body) and not(self::script) and (contains(.,'es gibt keine Daten') or contains(.,'Keine Umsätze vorhanden'))] wurde gefunden; Es sollten KEINE Transaktionen vorhanden sein ..."
               );
               transData = transData + "Datum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
            }
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               "[WebSync:WeltSparen] xpath //*[not(self::html) and not(self::body) and not(self::script) and (contains(.,'es gibt keine Daten') or contains(.,'Keine Umsätze vorhanden'))] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
            seleniumWebDriver = WebUtils.checkForMTAN(seleniumWebDriver);
            wait15.until(
               ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(@class,'transactions')] | //button[contains(.,'Umsätze exportieren')]"))
            );
         }

         File downloadedFile = null;
         String doctext = null;
         String doctype = "";
         boolean localTest = false;
         if (localTest) {
            haveNewTrans = true;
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
                        "downloadButton",
                        "//button[contains(.,'Umsätze exportieren')]",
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

                  Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

               Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               doctype = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
               if (!doctype.toLowerCase().equals("txt")
                  && !doctype.toLowerCase().equals("htm")
                  && !doctype.toLowerCase().equals("html")
                  && !doctype.toLowerCase().equals("asp")
                  && !doctype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     "[WebSync:WeltSparen] "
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

            String fileResponse = "";
            String fileencoding = "UTF-8";
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            Logger.trace(
               "[WebSync:WeltSparen] "
                  + getLogMethod
                  + "raw-fileResponse witout file-encoding convert: \n\n====================== BEGIN DATA ======================\n"
                  + fileResponse
                  + "\n======================= END DATA =======================\n"
            );
            if (!fileencoding.equals("UTF-8")) {
               Logger.info(
                  "[WebSync:WeltSparen] "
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
               "[WebSync:WeltSparen] "
                  + getLogMethod
                  + "getDataExport: soeben abgeholte und ausgelesene "
                  + doctype
                  + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            transData = doctext;
         }

         Logger.trace(
            "[WebSync:WeltSparen] "
               + getLogMethod
               + "transData: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n======================= END DATA =======================\n"
         );
         String[] dataResponse = new String[]{transData, String.valueOf(amount)};
         String[][] matrixArrayDataCSV = StringCharUtils.data2matrixArray(transData.replace("\"", ""), '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayDataCSV.length; i++) {
            if (matrixArrayDataCSV[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][0])) {
               Logger.trace(
                  "[WebSync:WeltSparen] "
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
                  Logger.trace(
                     "[WebSync:WeltSparen] matrixArrayDataCSV: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                  );
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace("[WebSync:WeltSparen] " + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayDataCSV[i][0].split("-");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[0], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[2], 10)));
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] valutadatum = matrixArrayDataCSV[i][1].split("-");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(valutadatum[0], 10), Integer.parseInt(valutadatum[1], 10) - 1, Integer.parseInt(valutadatum[2], 10))
                     );
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  Double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayDataCSV[i][5]));
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  if (matrixArrayDataCSV[i][5].contains("-")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("Abbuchung"));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("Gutschrift"));
                  }

                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayDataCSV[i][4])) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayDataCSV[i][4]));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(5));
                  }

                  Logger.trace(
                     "[WebSync:WeltSparen] "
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
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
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
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  String iban = matrixArrayDataCSV[i][3];
                  String gegenkontoNummer = "";
                  String gegenkontoBLZ = "";
                  if (!StringCharUtils.isNullOrEmptyOrNothing(iban) && StringCharUtils.isIbanCountryStructure(iban) && iban.startsWith("DE")) {
                     gegenkontoNummer = iban.substring(12, 22);
                     gegenkontoBLZ = iban.substring(4, 12);
                  } else if (!StringCharUtils.isNullOrEmptyOrNothing(iban)) {
                     gegenkontoNummer = iban;
                     if (!StringCharUtils.isIbanCountryStructure(iban)) {
                        iban = "";
                     }
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoNummer);
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoBLZ);
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + StringCharUtils.shrinkString(((ArrayList)transactionDataList.get(arrayRowCount)).get(12).toString())
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     "[WebSync:WeltSparen] "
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
            "WeltSparen", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
