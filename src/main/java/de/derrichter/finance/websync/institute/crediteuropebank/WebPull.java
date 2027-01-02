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
package de.derrichter.finance.websync.institute.crediteuropebank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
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
      String unterkonto,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));

      try {
         try {
            String detectPath = "//div[contains(@class,'proto-modal')]";
            String messagePath = detectPath + "//*[@id='message-label']";
            String closePath = detectPath + "//*[contains(@class,'proto-svg-clickable')]";
            boolean hasAbortButton = false;

            do {
               Logger.info("[WebSync:CreditEuropeBank] Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPath)));
               Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText("[WebSync:CreditEuropeBank] ", headlinetext) + " ";
               }

               Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "warnText: " + formWarnText);
               WebDialogs.warn(
                  "Meldung der Credit Europe Bank N.V.:\n\n\n"
                     + formWarnText.trim()
                     + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                     + "https://banking.crediteurope.de/web/#"
                     + "\nan und bestätigen Sie diese Meldung(en).",
                  "institutlogo-crediteuropebank.png"
               );
               Logger.debug(
                  "[WebSync:CreditEuropeBank] " + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann..."
               );

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closePath)));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception("Im Onlinebanking muss auf folgende Meldung reagiert werden: " + formWarnText.trim());
               }

               hasAbortButton = true;
               Logger.warn("[WebSync:CreditEuropeBank] Meldung(en) der Bank: " + formWarnText);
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
            Logger.info("[WebSync:CreditEuropeBank] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Check ob in der Kontoübersicht die Kontonummer enthalten ist ...");
         Logger.trace(
            "[WebSync:CreditEuropeBank] " + getLogMethod + "Kontonummer (formated): " + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer)
         );

         try {
            wait1.until(
               ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'" + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer) + "')]"))
            );
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "OK - Kontonummer auf der Startseite vorhanden");
         } catch (TimeoutException | NoSuchElementException noCreditCard) {
            isSelfException = true;
            throw new Exception("Abbruch: Ihre angegebene Kontonummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
         }

         Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Umsatzübersicht aufrufen ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountIDLabel",
               "//label[contains(.,'" + StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer) + "')]",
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
            String amountText = seleniumWebDriver.findElement(By.xpath("//*[contains(@id,'amount')]")).getText().trim();
            Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "amountText: " + amountText);
            amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Kontostand' fehlgeschlagen: " + error.getMessage());
         }

         try {
            availableAmount = amount;
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'Verfügbarer Betrag' fehlgeschlagen: " + error.getMessage());
         }

         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Amount: " + amount);
         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "availableAmount: " + availableAmount);

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "accountLink",
               "//label[contains(.,'Ihr Konto')]",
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

         String pageResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "showTransaktions",
               "//*[@id='show-transactions-button']",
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
               "searchBar",
               "//*[@id='search-date-label']",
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
            String fromInputPath = "//*[@id='start-date-datepicker']";
            String toInputPath = "//*[@id='end-date-datepicker']";
            String filterButtonPath = "//*[@id='modal-forward-button']";
            seleniumWebDriver = SeleniumUtils.fillDateRangeSearchFields(
               seleniumWebDriver,
               getLogMethod,
               "Credit Europe Bank N.V.",
               "institutlogo-crediteuropebank.png",
               fromDateSimple,
               toDateSimple,
               fromInputPath,
               toInputPath,
               filterButtonPath,
               true,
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

         String moreButtonPath = "//span[contains(.,'Weitere Umsätze laden')]/parent::button";
         String lastDate = "(//h3[contains(@class,'c-table-list__headline')])[last()]/span/span[2]";
         boolean more = true;
         SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy");
         Date maxDate = sdf.parse(fromDateSimple);

         do {
            try {
               Logger.debug(
                  "[WebSync:CreditEuropeBank] "
                     + getLogMethod
                     + "Gefundener Weitere-Button: "
                     + wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(moreButtonPath)))
               );
               String lastDateText = seleniumWebDriver.findElement(By.xpath(lastDate)).getText();
               Date strDate = sdf.parse(lastDateText);
               if (strDate.before(maxDate)) {
                  Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "Abrufzeitraum überschritten, stoppe Aufruf weitere Umsätze");
                  more = false;
                  break;
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "moreButton",
                     moreButtonPath,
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

               Thread.sleep(1000L);
            } catch (TimeoutException | NoSuchElementException notFounderr) {
               Logger.debug(
                  "[WebSync:CreditEuropeBank] "
                     + getLogMethod
                     + "Weitere-Button-Button wurde nicht (mehr) gefunden.  xPathExpression "
                     + moreButtonPath
                     + " ergab kein Ergebnis"
               );
               more = false;
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }
         } while (more);

         String transData = "Automatisch generierter Kontoauszug für ein Konto der Credit Europe Bank N.V.\n\n\nDatum des Auszugs:;"
            + new Date()
            + "\nKontonummer:;"
            + kontonummer
            + "\nKontostand:;"
            + amount
            + "\n";
         boolean haveNewTrans = false;

         try {
            if (seleniumWebDriver.findElement(By.xpath("//*[contains(.,'diesen Zeitraum liegen keine Transaktionen')]")) != null) {
               transData = transData + "\nDatum;Beschreibung;Betrag EUR\nIm Abrufzeitraum sind keine aktuellen Transaktionen vorhanden";
            }
         } catch (Exception waiterror) {
            haveNewTrans = true;
            Logger.debug(
               "[WebSync:CreditEuropeBank] xpath //section[contains(.,'Zeitraum sind keine Umsätze vorhanden')] NICHT gefunden; Es sollten neue Transaktionen vorhanden sein ..."
            );
         }

         String transDetailsPath = "//ul[contains(@class,'proto-list')]//*[contains(@id,'show-details-label-item')]";
         String scheduledTansPath = "//label[contains(@id,'scheduled-date-label')]";

         try {
            if (haveNewTrans) {
               String betragPath = "//label[@id='sign-label-itemIDX']";
               String purpPath = "//label[@id='effective-desc-label-itemIDX']";
               String bookingDatePath = "//label[@id='transaction-date-label-itemIDX']";
               String valutaDatePath = "//label[@id='date-value-label-itemIDX']";
               String showDetailsPath = "//label[@id='show-details-label-itemIDX']";
               Logger.debug(
                  "[WebSync:CreditEuropeBank] "
                     + getLogMethod
                     + "Gefundene Umsätze: "
                     + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(transDetailsPath)))
               );
               List<WebElement> transactions = seleniumWebDriver.findElements(By.xpath(transDetailsPath));
               Logger.info(
                  "[WebSync:CreditEuropeBank] " + getLogMethod + "Anzahl aller gefundenen Transaktionen auf der Seite (inkl. Termin): " + transactions.size()
               );
               int futureTransactions = 0;
               String futureTransactionID = "0";
               int addEndID = 0;

               try {
                  futureTransactions = seleniumWebDriver.findElements(By.xpath(scheduledTansPath)).size();
                  WebElement futureTransaction = seleniumWebDriver.findElement(By.xpath("(" + scheduledTansPath + ")[last()]"));
                  if (!StringCharUtils.isNullOrEmptyOrNothing(futureTransaction.getAttribute("id"))) {
                     futureTransactionID = futureTransaction.getAttribute("id");
                     futureTransactionID = futureTransactionID.substring(futureTransactionID.length() - 1);
                     addEndID = 1;
                  }
               } catch (Exception waiterror) {
                  Logger.debug(
                     "[WebSync:CreditEuropeBank] Termin-Buchungen vorhanden: "
                        + futureTransactions
                        + "; ID letzer Transaktion in der Zukuft ist: "
                        + futureTransactionID
                  );
               }

               Logger.info(
                  "[WebSync:CreditEuropeBank] "
                     + getLogMethod
                     + "Anzahl der gebuchten Transaktionen auf der Seite: "
                     + (transactions.size() - futureTransactions)
               );

               for (int i = futureTransactions + addEndID; i < transactions.size() + addEndID; i++) {
                  double MonitorPercent = 30.0 + (29.0 / transactions.size() - futureTransactions) * (i + 1);
                  WebProgressMonitor.setPercentComplete((int)MonitorPercent);
                  String purpPathText = "";
                  String betragPathText = "";
                  String bookingDatePathText = "";
                  String valutaDatePathText = "";
                  String namePathText = "";
                  String ibanPathText = "";
                  String bicPathText = "";

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "openDetailDialog",
                        showDetailsPath.replace("IDX", String.valueOf(i)),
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

                  bookingDatePathText = StringCharUtils.shrinkString(
                     seleniumWebDriver.findElement(By.xpath(bookingDatePath.replace("IDX", String.valueOf(i)))).getText()
                  );
                  Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "bookingDatePathText: " + bookingDatePathText);
                  if (bookingDatePathText.trim().equals("Heute")) {
                     bookingDatePathText = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
                     Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "bookingDatePathText converted: " + bookingDatePathText);
                  } else if (bookingDatePathText.trim().equals("Gestern")) {
                     Calendar cal = Calendar.getInstance();
                     cal.add(5, -1);
                     bookingDatePathText = new SimpleDateFormat("dd.MM.yyyy").format(new Date(cal.getTimeInMillis()));
                     Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "bookingDatePathText converted: " + bookingDatePathText);
                  }

                  valutaDatePathText = StringCharUtils.shrinkString(
                     seleniumWebDriver.findElement(By.xpath(valutaDatePath.replace("IDX", String.valueOf(i)))).getText()
                  );
                  Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "valutaDatePathText: " + valutaDatePathText);
                  purpPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(purpPath.replace("IDX", String.valueOf(i)))).getText());
                  Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "purpPathText: " + purpPathText);
                  betragPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(betragPath.replace("IDX", String.valueOf(i)))).getText());
                  Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "betragPathText: " + betragPathText);
                  transData = transData
                     + bookingDatePathText
                     + ";"
                     + valutaDatePathText
                     + ";"
                     + purpPathText
                     + ";"
                     + betragPathText
                     + ";"
                     + namePathText
                     + ";"
                     + ibanPathText
                     + ";"
                     + bicPathText
                     + "\n";
               }
            }
         } catch (TimeoutException notFounderr) {
            Logger.info(
               "[WebSync:CreditEuropeBank] " + getLogMethod + "Keine Umsätze gefunden. xPathExpression " + transDetailsPath + " ergab kein Ergebnis"
            );
         }

         try {
            String closeButtonPath = "//*[@id='icon-close']";
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "closeButton",
               closeButtonPath,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "closeButton",
               closeButtonPath,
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

         Logger.trace(
            "[WebSync:CreditEuropeBank] "
               + getLogMethod
               + "transData (Statement): \n\n====================== BEGIN STATEMENT DATA ======================\n"
               + transData
               + "\n======================= END STATEMENT DATA =======================\n"
         );
         String[] dataResponse = new String[]{transData, Double.toString(amount)};
         String[][] matrixArrayData = null;
         matrixArrayData = StringCharUtils.data2matrixArray(transData.replace("\"", ""), '"', ';');
         ArrayList transactionDataList = new ArrayList();
         int arrayRowCount = 0;

         for (int i = 0; i < matrixArrayData.length; i++) {
            if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
               Logger.trace(
                  "[WebSync:CreditEuropeBank] "
                     + getLogMethod
                     + "matrixArrayData: Zeile Nr. "
                     + i
                     + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
               );

               try {
                  String[] checkColumn = matrixArrayData[i][0].split("\\.");
                  float testnumber = Float.parseFloat(checkColumn[0]);
                  testnumber = Float.parseFloat(checkColumn[1]);
                  testnumber = Float.parseFloat(checkColumn[2]);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                  );
               } catch (NumberFormatException e) {
                  continue;
               } catch (ArrayIndexOutOfBoundsException e) {
                  Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + e.toString());
                  continue;
               }

               try {
                  transactionDataList.add(new ArrayList());
                  String[] arraydatum = matrixArrayData[i][0].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)));
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                  );
                  String[] arrayvaluta = matrixArrayData[i][1].substring(0, 10).split("\\.");
                  ((ArrayList)transactionDataList.get(arrayRowCount))
                     .add(
                        SysUtils.getDate(Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10))
                     );
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                  );
                  double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][3]));
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                  );
                  if (String.valueOf(betrag).startsWith("-")) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Auszahlung");
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add("Einzahlung");
                  }

                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                  );
                  String purp = matrixArrayData[i][2];
                  if (!StringCharUtils.isNullOrEmptyOrNothing(purp)) {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(purp.replaceAll("\\<.*?\\>", "")));
                  } else {
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  }

                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                  );
                  String gegenkontoName = "";
                  String gegenkontoNummer = "";
                  String gegenkontoBLZ = "";
                  String iban = "";
                  String bic = "";
                  String kommentar = "";
                  String[] checkString = purp.split(" ");
                  if (StringCharUtils.isIbanCountryStructure(checkString[0])) {
                     iban = checkString[0]; // Fork 1.0.24: bisher als zusätzliche Spalte eingefügt, alle folgenden waren verschoben (Issue #53)
                  }

                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(iban);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(bic);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoName);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoNummer);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoBLZ);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(kommentar);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "transactionDataList["
                        + arrayRowCount
                        + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                        + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                  );
                  ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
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
            "CreditEuropeBank", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
