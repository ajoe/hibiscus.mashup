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
package de.derrichter.finance.websync.institute.openbank;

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
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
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
      String unterkonto,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         try {
            String detectPath = "//div[contains(@class,'interstitial-generic')]";
            String messagePath = detectPath + "//*[@class='interstitial-c__body']";
            String closePath = detectPath + "//*[contains(@class,'interstitial-close-button')]";
            boolean hasAbortButton = false;

            do {
               Logger.info("[WebSync:Openbank] Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPath)));
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText("[WebSync:Openbank] ", headlinetext) + " ";
               }

               Logger.debug("[WebSync:Openbank] " + getLogMethod + "warnText: " + formWarnText);
               if (!formWarnText.contains("Freigabeverfahren verwalten")) {
                  WebDialogs.warn(
                     "Meldung der Open Bank, S.A.:\n\n\n"
                        + formWarnText.trim()
                        + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                        + "https://www.openbank.de/?toggleLogin"
                        + "\nan und bestätigen Sie diese Meldung(en).",
                     "institutlogo-openbank.png"
                  );
               }

               Logger.debug("[WebSync:Openbank] " + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closePath)));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception("Im Onlinebanking muss auf folgende Meldung reagiert werden: " + formWarnText.trim());
               }

               hasAbortButton = true;
               Logger.warn("[WebSync:Openbank] Meldung(en) der Bank: " + formWarnText);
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
                     seleniumWebDriver.getPageSource(), seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } while (hasAbortButton);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info("[WebSync:Openbank] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         Logger.info("[WebSync:Openbank] " + getLogMethod + "Kontoübersicht-Seite aufrufen ...");

         try {
            seleniumWebDriver.get(InstitutOptions.ACCOUNTS_URL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Openbank] " + getLogMethod + "accountspage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:Openbank] " + getLogMethod + "Check ob in der Kontoübersicht die Kontonummer enthalten ist ...");
         Logger.trace("[WebSync:Openbank] " + getLogMethod + "Kontonummer (formated): " + kontonummer.substring(kontonummer.length() - 4));

         try {
            wait1.until(
               ExpectedConditions.presenceOfElementLocated(By.xpath("//section[contains(.,'" + kontonummer.substring(kontonummer.length() - 4) + "')]"))
            );
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "OK - Kontonummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception("Abbruch: Ihre angegebene Kontonummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
         }

         Logger.info("[WebSync:Openbank] " + getLogMethod + "Kontodetails-Seite aufrufen ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountDetails",
               "//section[contains(.,'" + kontonummer.substring(kontonummer.length() - 4) + "')]//a",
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

         double amount = Double.NaN;
         double availableAmount = Double.NaN;

         try {
            String amountText = seleniumWebDriver.findElement(By.xpath("(//span[contains(@class,'account-header-details__amount')])[3]")).getText().trim();
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "amountText: " + amountText);
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Kontostand' fehlgeschlagen: " + error.getMessage());
         }

         try {
            String availableAmountText = seleniumWebDriver.findElement(By.xpath("(//span[contains(@class,'account-header-details__amount')])[1]"))
               .getText()
               .trim();
            Logger.trace("[WebSync:Openbank] " + getLogMethod + "availableAmountText: " + availableAmountText);
            availableAmount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Auslesen des 'Verfügbarer Betrag' fehlgeschlagen: " + error.getMessage() + "; Stacktrace: " + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.debug("[WebSync:Openbank] " + getLogMethod + "Amount: " + amount);
         Logger.debug("[WebSync:Openbank] " + getLogMethod + "availableAmount: " + availableAmount);
         String dataPageResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(dataPageResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + ExceptionUtils.getStackTrace(error));
         }

         boolean haveNewTrans = false;
         File downloadedFile = null;
         boolean localTest = false;
         if (localTest) {
            haveNewTrans = true;
            String docFixTempFilePath = "/Users/derRichter/Desktop/Kontotransaktionen.xls";
            downloadedFile = new File(docFixTempFilePath);
         }

         if (!localTest) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "filterButton",
                  "//button[contains(@id,'DISABLED_FOR_TEST_filterButton')]",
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

            String startDateInputPath = "(//input[@class='ok-date-picker__input'])[1]";
            String endDateInputPath = "(//input[@class='ok-date-picker__input'])[2]";
            String dayInputPath = "//input[contains(@class,'input-custom-day')]";
            String monthInputPath = "//input[contains(@class,'input-custom-month')]";
            String yearInputPath = "//input[contains(@class,'input-custom-year')]";

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "customDateFilterButton",
                  "//input[@type='radio' and @value='Custom']//following::label",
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

            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath(startDateInputPath)));
            WebElement fromDateField = seleniumWebDriver.findElement(By.xpath(startDateInputPath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "fromDateField: " + fromDateField);
            WebElement toDateField = seleniumWebDriver.findElement(By.xpath(endDateInputPath));
            Logger.debug("[WebSync:Openbank] " + getLogMethod + "toDateField: " + toDateField);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "fromDateField",
                  startDateInputPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
               WebElement fromDayField = seleniumWebDriver.findElement(By.xpath(dayInputPath));
               fromDayField.clear();
               fromDayField.sendKeys(new CharSequence[]{fromDateSimple.substring(0, 2)});
               WebElement fromMonthField = seleniumWebDriver.findElement(By.xpath(monthInputPath));
               fromMonthField.clear();
               fromMonthField.sendKeys(new CharSequence[]{fromDateSimple.substring(3, 5)});
               WebElement fromYearField = seleniumWebDriver.findElement(By.xpath(yearInputPath));
               fromYearField.clear();
               fromYearField.sendKeys(new CharSequence[]{fromDateSimple.substring(6)});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "toDateField",
                  endDateInputPath,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
               WebElement toDayField = seleniumWebDriver.findElement(By.xpath(dayInputPath));
               toDayField.clear();
               toDayField.sendKeys(new CharSequence[]{toDateSimple.substring(0, 2)});
               WebElement toMonthField = seleniumWebDriver.findElement(By.xpath(monthInputPath));
               toMonthField.clear();
               toMonthField.sendKeys(new CharSequence[]{toDateSimple.substring(3, 5)});
               WebElement toYearField = seleniumWebDriver.findElement(By.xpath(yearInputPath));
               toYearField.clear();
               toYearField.sendKeys(new CharSequence[]{toDateSimple.substring(6)});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim setzen der Abrufzeitraum-Werte oder des Anfordern-Button (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitButton",
                  "(//button[contains(@class,'buttons-base--primary')])[last()]",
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

            String pageAfterSearchResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageAfterSearchResponse, seleniumWebDriver
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            try {
               String check2FAviewPath = "//p[contains(.,' über 90 Tage alt') and contains(.,'einen Code per ')]";
               WebElement check2FAview = seleniumWebDriver.findElement(By.xpath(check2FAviewPath));
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "check2FAview: " + check2FAview);
               Logger.info(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "Openbank"
                     + "2FA-Verfahren anfragen, da auf der Homepage Transaktionen älter als 90 Tage vorhanden sind..."
               );

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitButton",
                     "//button[contains(@class,'buttons-base--primary')]",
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
            } catch (TimeoutException | NoSuchElementException not2FAtext) {
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "kein Hinweis auf alte Transkaktionen älter als 90 Tage");
            }

            try {
               String checkMoreViewPath = "//div[contains(@class,'more-movements')]//a";
               WebElement checkMoreView = seleniumWebDriver.findElement(By.xpath(checkMoreViewPath));
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "checkMoreView: " + checkMoreView);
               Logger.info(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "Openbank"
                     + "2FA-Verfahren anfragen, da auf der Homepage weitere Transaktionen vorhanden sind, vermutlich älter als 90 Tage..."
               );

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitButton",
                     checkMoreViewPath,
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
                     "submitButton",
                     "//button[contains(@class,'buttons-base--primary')]",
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
            } catch (TimeoutException | NoSuchElementException not2FAtext) {
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "kein Hinweis auf alte Transkaktionen älter als 90 Tage");
            }

            try {
               try {
                  if (WebUtils.checkForMTAN(seleniumWebDriver)) {
                     Logger.info("[WebSync:Openbank] " + getLogMethod + "Openbank" + "-2FA-Login mit mTAN durchlaufen");
                  } else {
                     Logger.info(
                        "[WebSync:Openbank] "
                           + getLogMethod
                           + "2FA-Verfahren nicht erkannt, daher wohl nicht notwendig, mache weiter..."
                           + seleniumWebDriver.getPageSource()
                     );
                  }
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               pageAfterSearchResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterSearchResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } catch (TimeoutException | NoSuchElementException wrongTAN) {
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "kein Hinweis auf alte Transkaktionen älter als 90 Tage");
            }
         }

         String noTransPath = "//div[contains(.,'Es wurden keine Transaktionen ')]";

         try {
            wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(noTransPath)));
            WebElement lastDate = seleniumWebDriver.findElement(By.xpath(noTransPath));
            Logger.debug("[WebSync:Openbank] keine aktuelle Transaktionen vorhanden: " + noTransPath);
            haveNewTrans = false;
         } catch (Exception waiterror) {
            Logger.debug("[WebSync:Openbank] xpath " + noTransPath + "NICHT gefunden; Es sollten (aktuelle) Transaktionen vorhanden sein...");
            haveNewTrans = true;
         }

         String transData = "Automatisch generierter Kontoauszug für ein Konto der Open Bank, S.A.\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\n";
         String doctext = null;
         String doctype = "";
         if (haveNewTrans || localTest) {
            boolean downloadedFileIsFalse = false;
            int downloadCount = 1;

            do {
               if (!localTest) {
                  String downloadButtonPath = "//button[@id='btnDownloadAccountTransactions']";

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

                  downloadButtonPath = "//span[contains(.,'Excel')]//ancestor::button[contains(@class,'buttons-base--')]";

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "downloadExcelButton",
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

                  Logger.debug("[WebSync:Openbank] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

               Logger.debug("[WebSync:Openbank] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
               doctype = downloadedFile.getAbsolutePath().substring(downloadedFile.getAbsolutePath().lastIndexOf(".") + 1).toUpperCase();
               if (!doctype.toLowerCase().equals("txt")
                  && !doctype.toLowerCase().equals("htm")
                  && !doctype.toLowerCase().equals("html")
                  && !doctype.toLowerCase().equals("asp")
                  && !doctype.toLowerCase().equals("js")) {
                  downloadedFileIsFalse = false;
               } else {
                  Logger.warn(
                     "[WebSync:Openbank] "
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

            Logger.debug("[WebSync:Openbank] " + getLogMethod + "Erzeuge einen Kontoauszug aus dem " + doctype + "-Dokument ...");

            try {
               Document doc = Jsoup.parse(downloadedFile, "ISO-8859-15", "http://example.com/");
               Logger.trace("[WebSync:Openbank] " + getLogMethod + "[XHTML-Document.load FILE]:\n" + doc);
               Element table = doc.select("table").first();

               for (Element row : table.select("tr")) {
                  for (Element col : row.select("td")) {
                     doctext = doctext + col.text() + ";";
                  }

                  doctext = doctext + "\n";
               }
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Beim Lesen des " + doctype + "-Kontoauszug hat es Fehler gegeben (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error)
               );
            }

            if (!localTest) {
               FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
               Logger.debug("[WebSync:Openbank] " + getLogMethod + "deleting downloaded transactions-file ...");
               FileSysUtils.forceDeleteTarget(downloadedFile);
            }

            Logger.trace(
               "[WebSync:Openbank] "
                  + getLogMethod
                  + "fileResponse with jsoup-parsing: \n\n====================== BEGIN DATA ======================\n"
                  + doctext
                  + "\n======================= END DATA =======================\n"
            );
            transData = doctext;
         }

         String[] dataResponse = new String[]{transData, Double.toString(amount)};
         String[][] matrixArrayData = StringCharUtils.data2matrixArray(transData, '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayData.length; i++) {
            try {
               if (matrixArrayData[i] == null || StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][1])) {
                  continue;
               }

               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );
               String[] checkColumn = matrixArrayData[i][1].split("/");
               float testnumber = Float.parseFloat(checkColumn[0]);
               testnumber = Float.parseFloat(checkColumn[1]);
               testnumber = Float.parseFloat(checkColumn[2]);
               Logger.trace("[WebSync:Openbank] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ...");
            } catch (NumberFormatException e) {
               continue;
            } catch (ArrayIndexOutOfBoundsException e) {
               Logger.trace("[WebSync:Openbank] " + getLogMethod + e.toString());
               continue;
            }

            try {
               transactionDataList.add(new ArrayList());
               String[] arraydatum = matrixArrayData[i][1].trim().split("/");
               ((ArrayList)transactionDataList.get(arrayRowCount))
                  .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
               );
               String[] arrayvaluta = matrixArrayData[i][3].trim().split("/");
               ((ArrayList)transactionDataList.get(arrayRowCount))
                  .add(SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)));
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
               );
               double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][7]));
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
               );
               String art = "";
               if (String.valueOf(betrag).contains("-")) {
                  art = "Abbuchung";
               } else {
                  art = "Gutschrift";
               }

               ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(art));
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
               );
               String purp = matrixArrayData[i][5];
               if (!StringCharUtils.isNullOrEmptyOrNothing(purp)) {
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(purp.replaceAll("\\<.*?\\>", "")));
               } else {
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               }

               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
               Logger.trace(
                  "[WebSync:Openbank] "
                     + getLogMethod
                     + "transactionDataList["
                     + arrayRowCount
                     + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                     + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
               );
               ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
               Logger.trace(
                  "[WebSync:Openbank] "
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

         ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, false, "");
         ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
            "Openbank", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
