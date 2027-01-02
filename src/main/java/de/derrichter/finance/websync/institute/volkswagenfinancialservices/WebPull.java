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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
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
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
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
      String blz,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));
      String getLogMethod = "[getTransData] ";

      try {
         try {
            String messagePath = "//*[@id='mailboxtermsconditions-submitButton' or @id='welcome-process-form' or @id='personalDataEditLink' or contains(.,'Aktualisierung Ihrer Kontaktdaten')]";
            boolean hasAbortButton = false;

            do {
               Logger.info(WebUtils.getLogIdent(blz) + "Prüfen ob etwas bestätigt werden muss...");
               wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(messagePath)));
               Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath + "//ancestor::body//h4"))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText(WebUtils.getLogIdent(blz), headlinetext) + " ";
               }

               Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "warnText: " + formWarnText);
               WebDialogs.warn(
                  "Meldung der "
                     + WebUtils.getLongName(blz)
                     + ":\n\n\n"
                     + formWarnText.trim()
                     + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                     + InstitutOptions_VolkswagenBank.LOGIN_URL
                     + "\nan und bestätigen Sie diese Meldung(en).",
                  WebUtils.getLogoPath(blz)
               );
               Logger.warn(WebUtils.getLogIdent(blz) + "Meldung(en) der Bank: " + formWarnText);
               WebProgressMonitor.log("Meldung(en) der Bank: " + formWarnText);
               Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[@id='abort_button']")));
                  hasAbortButton = true;
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception(formWarnText.trim());
               }

               if (hasAbortButton) {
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
                        seleniumWebDriver.getPageSource(), seleniumWebDriver, blz
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }

                  SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, "", true);
               }
            } while (hasAbortButton);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info(WebUtils.getLogIdent(blz) + "Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         boolean counterClosed = false;

         try {
            Logger.info(WebUtils.getLogIdent(blz) + "Abmelde-Counter wird geschlossen...");
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[@id='logoutTimerCloseButton']")));
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "counterClose",
               "//button[@id='logoutTimerCloseButton']",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
            counterClosed = true;
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info(WebUtils.getLogIdent(blz) + "Kein Abmelde-Counter zum Schließen vorhanden?!");
         }

         if (counterClosed) {
            Logger.info(WebUtils.getLogIdent(blz) + "Abmelde-Counter wurde geschlossen");
         }

         String accountsURL = InstitutOptions_VolkswagenBank.ACCOUNTS_URL;
         if (blz.equals("DEMOMODE")) {
            accountsURL = "https://banking.vwfs.de/Demo/#/accountoverview";
         }

         Logger.info(
            WebUtils.getLogIdent(blz) + getLogMethod + "Kontoübersicht aufrufen um Finanzcockpit zu überspringen... (GET " + accountsURL + ")"
         );

         try {
            seleniumWebDriver.get(accountsURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, "", true);
            // Fork 1.0.8: Zwischenseite „Kreditkarte aktivieren“ mit „Später“ überspringen, danach Kontoübersicht erneut aufrufen
            if (WebUtils.ueberspringeKreditkartenAktivierung(seleniumWebDriver, blz)) {
               seleniumWebDriver.get(accountsURL);
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, "", true);
            }
            Logger.debug(
               WebUtils.getLogIdent(blz) + getLogMethod + "accountspage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageAccountsResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAccountsResponse, seleniumWebDriver, blz
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String searchNr = StringCharUtils.banknumAddCharLikeIBAN(kontonummer, " ");
         String accountPath = "//strong[contains(text(),'"
            + kontonummer.substring(0, 4)
            + "') and contains(text(),'"
            + kontonummer.substring(4, 6)
            + "') and contains(text(),'"
            + kontonummer.substring(8)
            + "')]//ancestor::li";
         Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "xPath zur Kontonummer '" + searchNr + "' oder Konto-Detailslink: " + accountPath);

         try {
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Auf vorhandene Kontonummer prüfen...");
            wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(By.xpath(accountPath)));
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "OK: Kontonummer mit xPath '" + accountPath + "' gefunden");
         } catch (Exception linkerror) {
            isSelfException = true;
            throw new Exception("Angegebene Kontonummer oder Kontodetails-Link nicht gefunden, prüfen Sie Ihre Angaben. Sind sie richtig: " + EntwicklerHinweis.TEXT); // Fork 1.0.24: GitHub statt Forum
         }

         double amount = Double.NaN;

         String amountText;

         try {
            wait.until(ExpectedConditions.presenceOfAllElementsLocatedBy(By.xpath("(" + accountPath + "//strong)[1]")));
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            amountText = seleniumWebDriver.findElement(By.xpath("(" + accountPath + "//strong)[1]")).getText();
            Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "Ausgelesener nicht formatierter RAW-Saldo aus der Seite:\n" + amountText);
         } catch (Exception error2) {
            isSelfException = true;
            throw new Exception("Auslesen des Saldo fehlgeschlagen: " + ExceptionUtils.getStackTrace(error2));
         }

         amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Ausgelesener und formatierter Saldo aus der Seite: " + amount);
         WebProgressMonitor.setPercentComplete(25);

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "kontoDetailsLink",
               accountPath,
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
            WebUtils.checkSeleniumResponseHasError(accdetailResponse, seleniumWebDriver, blz);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         WebProgressMonitor.setPercentComplete(30);
         String filterButtonPath = accountPath + "//*[contains(@id,'filterButton')]";
         SeleniumUtils.clickElementHandleErrors(
            seleniumWebDriver,
            "filterLink",
            filterButtonPath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT,
            true
         );
         Logger.debug(
            WebUtils.getLogIdent(blz)
               + getLogMethod
               + "Filter-Sektion (is-open?): "
               + seleniumWebDriver.findElements(By.xpath(filterButtonPath)).get(0).getAttribute("outerHTML")
         );

         try {
            wait3.until(ExpectedConditions.presenceOfElementLocated(By.id("range-from")));
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            if (!seleniumWebDriver.findElements(By.xpath(filterButtonPath)).get(0).getAttribute("outerHTML").contains("is-open")) {
               Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Aufruf des Filter-Tab wohl fehlgeschlagen, versuche es nochmals...");
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "filterLink",
                  filterButtonPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            }
         }

         SeleniumUtils.showFormatedListOfAllWebElementsInLog(seleniumWebDriver, "//input");
         WebElement fromAndToDateField = null;
         fromAndToDateField = seleniumWebDriver.findElement(By.xpath(accountPath + "//input[@id='range']"));
         Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "fromAndToDateField: " + fromAndToDateField);

         try {
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "in fromDateField will type: " + fromDateSimple);
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "in toDateField will type: " + toDateSimple);
            // Fork 1.0.17: Zeitraum in einem Stück setzen und prüfen; getippte Zeichen verwirft die Seite (Issue #27)
            String gesetztesVon = WebUtils.setzeZeitraum(seleniumWebDriver, blz, accountPath + "//input[@id='range']", fromDateSimple, toDateSimple);
            if (!gesetztesVon.equals(fromDateSimple)) {
               WebProgressMonitor.log("Die Bank bietet Umsätze erst ab dem " + gesetztesVon + " an, der Abruf beginnt deshalb dort");
               fromDateSimple = gesetztesVon;
            }
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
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
               "filterCloseButton",
               "//*[@id='close_button']",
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

         String dataPageResponse = seleniumWebDriver.getPageSource();
         LocalDateTime dateNow = LocalDateTime.now();
         LocalDateTime maxSyncDate = dateNow.minus(7884000000L, ChronoUnit.MILLIS);
         String[] dateValues = fromDateSimple.split("\\.");
         LocalDateTime syncDate = LocalDateTime.of(Integer.parseInt(dateValues[2]), Integer.parseInt(dateValues[1]), Integer.parseInt(dateValues[0]), 0, 0);
         Logger.trace(
            WebUtils.getLogIdent(blz)
               + getLogMethod
               + "zusätzliches Warten auf Aktualisierung da während dieser der Download-Button aktiv ist auch wenn keine Daten gefunden werden und dieser dann wieder inaktiv wird!"
         );
         if (syncDate.isBefore(maxSyncDate)) {
            Thread.sleep(5000L);
         } else {
            Thread.sleep(1500L);
         }

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         // Fork 1.0.17: Der Filter-Knopf ist nur während des Ladens gesperrt, der Download-Knopf auch ohne Umsätze. Ohne dieses
         // Warten gälte ein langer Ladevorgang als „keine Umsätze“ (Issue #27)
         try {
            new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(120L)).until(ExpectedConditions.elementToBeClickable(By.xpath(filterButtonPath)));
         } catch (TimeoutException laedtNoch) {
            isSelfException = true;
            throw new Exception("Die Bank hat die Umsätze ab dem " + fromDateSimple + " nicht innerhalb von 2 Minuten geladen. Bitte später erneut versuchen.");
         }
         WebProgressMonitor.setPercentComplete(45);
         String downloadButtonPath = accountPath + "//*[contains(@id,'exportButton')]";
         wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadButtonPath)));
         WebElement downloadButton = seleniumWebDriver.findElement(By.xpath(downloadButtonPath));
         boolean downloadButtonIsEnabled = true;
         String downloadButtonHTML = downloadButton.getAttribute("outerHTML");
         Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "downloadButtonHTML: " + downloadButtonHTML);
         if (downloadButtonHTML.contains("disabled")) {
            downloadButtonIsEnabled = false;
         }

         Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "downloadButton (after Search) is enabled: " + downloadButtonIsEnabled);
         if (downloadButtonIsEnabled) {
            try {
               Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + "click the download button and start the transactions-csv-download ...");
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
               if (syncDate.isBefore(maxSyncDate)) {
                  Thread.sleep(10000L);
               } else {
                  Thread.sleep(3000L);
               }
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String downloadResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  downloadResponse, seleniumWebDriver, blz
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         }

         WebProgressMonitor.setPercentComplete(55);
         String csvResponse = "Automatisch generierter Kontoauszug für ein Konto der "
            + WebUtils.getLongName(blz)
            + "\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nZeitraum:;"
            + fromDateSimple
            + " bis "
            + toDateSimple
            + "\nAnzahl der Transaktionen:;0\nKontostand:;"
            + amount
            + "\n\nBuchungsdatum;Valutadatum;Transaktion;Absender / Empfänger;Verwendungszweck;Betrag\nIm gewähltem Abrufzeitraum sind keine Transaktionen vorhanden";
         if (downloadButtonIsEnabled) {
            File downloadedFile = null;
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
            String fileResponse = "";
            String fileencoding = "UTF-8";
            Logger.info(
               WebUtils.getLogIdent(blz)
                  + getLogMethod
                  + "CSV-Datei mit Zeichen-Codierung '"
                  + fileencoding
                  + "' auslesen und zu System-Codierung '"
                  + System.getProperty("file.encoding")
                  + "' konvertieren..."
            );
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            if (!fileencoding.equals("UTF-8")) {
               Logger.trace(
                  WebUtils.getLogIdent(blz)
                     + getLogMethod
                     + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                     + fileResponse
                     + "\n======================= END DATA =======================\n"
               );
               byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
               csvResponse = new String(filebytes, System.getProperty("file.encoding"));
            } else {
               csvResponse = fileResponse;
            }

            FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
         }

         WebProgressMonitor.setPercentComplete(65);
         Logger.trace(
            WebUtils.getLogIdent(blz)
               + getLogMethod
               + "csvResponse: \n\n====================== BEGIN DATA ======================\n"
               + csvResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!csvResponse.contains("<html") && !csvResponse.contains("<head")) {
            String[] DataResponse = new String[]{csvResponse, Double.toString(amount)};
            String[][] matrixArrayData = null;
            matrixArrayData = StringCharUtils.data2matrixArray(csvResponse, '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < matrixArrayData.length; i++) {
               if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
                  Logger.trace(
                     WebUtils.getLogIdent(blz)
                        + getLogMethod
                        + "matrixArrayData: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] CheckColumn = matrixArrayData[i][1].split("\\.");
                     float testnumber = Float.parseFloat(CheckColumn[0]);
                     testnumber = Float.parseFloat(CheckColumn[1]);
                     testnumber = Float.parseFloat(CheckColumn[2]);
                     Logger.trace(
                        WebUtils.getLogIdent(blz) + "matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + e.toString());
                     continue;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][1].substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10))
                        );
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][9])) {
                        String[] arrayvaluta = matrixArrayData[i][9].substring(0, 10).split("\\.");
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              SysUtils.getDate(
                                 Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                              )
                           );
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double Betrag;
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][11])) {
                        Betrag = Double.parseDouble(
                           StringCharUtils.shrinkString(matrixArrayData[i][11])
                              .replaceAll("\\.", "")
                              .replaceAll(",", ".")
                              .replaceAll("&nbsp;", "")
                              .replaceAll(" ", "")
                              .replaceAll(" €", "")
                              .replaceAll(" &euro;", "")
                              .replaceAll("\\+", "")
                              .replaceAll("\\s", "")
                              .trim()
                        );
                     } else {
                        if (StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][10])) {
                           isSelfException = true;
                           throw new Exception("Der Betrag konnte nich ausgelesen da beide Felder leer sind");
                        }

                        Betrag = Double.parseDouble(
                           StringCharUtils.shrinkString(matrixArrayData[i][10])
                              .replaceAll("\\.", "")
                              .replaceAll(",", ".")
                              .replaceAll("&nbsp;", "")
                              .replaceAll(" ", "")
                              .replaceAll(" €", "")
                              .replaceAll(" &euro;", "")
                              .replaceAll("\\+", "")
                              .replaceAll("\\s", "")
                              .trim()
                        );
                        Betrag *= -1.0;
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Betrag);
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][2]);
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     String purpValue = null;
                     String bankName = null;
                     String bankBic = null;
                     String bankIBAN = null;
                     String bankBLZ = null;
                     String bankNumber = null;
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][3])) {
                        String[] purbAndBank = matrixArrayData[i][3].split("   ");
                        purpValue = purbAndBank[0].trim();
                        if (purbAndBank.length > 1) {
                           Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "Uebrig bleibt: " + purbAndBank[1]);
                           if (purbAndBank[1].contains("BIC:")) {
                              String[] bankNameAndNumbers = purbAndBank[1].split("BIC:");
                              bankName = bankNameAndNumbers[0].trim();
                              Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "Uebrig bleibt: " + bankNameAndNumbers[1]);
                              if (!StringCharUtils.isNullOrEmptyOrNothing(bankNameAndNumbers[1]) && bankNameAndNumbers[1].contains("IBAN:")) {
                                 String[] BankNumbers = bankNameAndNumbers[1].split("IBAN:");
                                 bankBic = BankNumbers[0].trim();
                                 bankIBAN = BankNumbers[1].trim();
                                 bankBLZ = BankNumbers[1].trim().substring(4, 12);
                                 bankNumber = BankNumbers[1].trim().substring(12);
                              }
                           }
                        }
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing(purpValue)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              StringCharUtils.shrinkString(purpValue.replaceAll("\\<.*?\\>", ""))
                                 + " "
                                 + StringCharUtils.shrinkString(matrixArrayData[i][4].replaceAll("\\<.*?\\>", ""))
                                 + " "
                                 + StringCharUtils.shrinkString(matrixArrayData[i][5].replaceAll("\\<.*?\\>", ""))
                                 + " "
                                 + StringCharUtils.shrinkString(matrixArrayData[i][6].replaceAll("\\<.*?\\>", ""))
                                 + " "
                                 + StringCharUtils.shrinkString(matrixArrayData[i][7].replaceAll("\\<.*?\\>", ""))
                           );
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(bankIBAN)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankIBAN);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(bankBic)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankBic);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(bankName)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankName);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(bankNumber)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankNumber);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(bankBLZ)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankBLZ);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][8])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bankBLZ);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        WebUtils.getLogIdent(blz)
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
               WebUtils.getShortName(blz), kontonummer, amount, amount, 0.0, fromDateSimple, toDateSimple, ""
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
