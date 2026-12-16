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
package de.derrichter.finance.websync.institute.postbanktask;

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
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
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
   private static String logIdent = "[WebSync:Postbank] ";

   // Fork 1.0.10: formWarnText.contains(...) ohne Verwendung ist wirkungslos (Rest eines leeren if-Blocks), harmlos
   @SuppressWarnings("ReturnValueIgnored")
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String unterkonto,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(20L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait3 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      String loaderCatchString = "DummyLoaderCatchString";
      String loaderExclusion = "DummyLoaderExclution";
      String loaderPath = "DummyLoaderPath";
      String loaderText = "DummyLoaderText";
      Logger.info("[WebSync:Postbank] Eingestellte Kontoart '" + unterkonto + "' sollte nun abgerufen werden");
      Logger.debug("[WebSync:Postbank] " + getLogMethod + "fromDateSimple: " + fromDateSimple);
      Boolean isTagesgeld = false;
      Boolean isKreditkarte = false;
      Boolean isAnlage = false;
      Boolean isSparCard = false;

      try {
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Postbank] ",
            "Postbank AG",
            "institutlogo-postbankcreditcard.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         String modalDetectPath = "//div[@class='modal in show' or @class='modal show' and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";

         try {
            String detectPath = modalDetectPath;
            String messagePath = detectPath + "//h2";
            String closePath = detectPath + "//button[@class='close']";
            boolean hasAbortButton = false;

            do {
               Logger.info("[WebSync:Postbank] Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectPath)));
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String formWarnText = "";

               for (WebElement headline : seleniumWebDriver.findElements(By.xpath(messagePath))) {
                  String headlinetext = headline.getText();
                  formWarnText = formWarnText + StringCharUtils.formMessageText("[WebSync:Postbank] ", headlinetext) + " ";
               }

               Logger.debug("[WebSync:Postbank] " + getLogMethod + "warnText: " + formWarnText);
               formWarnText.contains("Freigabeverfahren verwalten");

               Logger.debug("[WebSync:Postbank] " + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(closePath)));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasAbortButton = false;
                  isSelfException = true;
                  throw new Exception("Im Onlinebanking muss auf folgende Meldung reagiert werden: " + formWarnText.trim());
               }

               hasAbortButton = true;
               Logger.warn("[WebSync:Postbank] Meldung(en) der Bank: " + formWarnText);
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
            Logger.info("[WebSync:Postbank] Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         try {
            String messagePath = "//div[@id='splashPage']";
            String nextButtonPath = "//span[text()='Weiter']//parent::button";
            String readConfirmPath = "//span[text()='Ich habe die Informationen gelesen.' or text()='Als gelesen markieren']//ancestor::div//label";
            boolean hasContinueButton = false;

            do {
               Logger.info(logIdent + "Prüfen ob etwas bestätigt werden muss...");
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(messagePath)));
               Logger.debug(logIdent + getLogMethod + "Zwischenseite mit Bank-Meldung erkannt die bestätigt werden muss...");
               String warnHeader = seleniumWebDriver.findElement(By.xpath(messagePath + "//header")).getText();
               String formWarnText = StringCharUtils.formMessageText(
                  logIdent, seleniumWebDriver.findElement(By.xpath(messagePath + "//ancestor::section//section")).getText()
               );
               Logger.debug(logIdent + getLogMethod + "warnText: " + formWarnText);
               WebDialogs.warn(
                  "Wichtige Meldung der Postbank AG:\n\n\n"
                     + warnHeader
                     + "\n\n"
                     + formWarnText
                     + "\n\nBitte melden Sie sich am Online-Banking unter\n"
                     + "https://banking.postbank.de/#/login"
                     + "\nan und bestätigen Sie diese Meldung(en).",
                  "institutlogo-postbankcreditcard.png"
               );
               Logger.debug(logIdent + getLogMethod + "Prüfen ob diese Meldung aber direkt automatisch übersprungen werden kann...");

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(nextButtonPath)));
               } catch (TimeoutException | NoSuchElementException notAborterr) {
                  hasContinueButton = false;
                  isSelfException = true;
                  throw new Exception(warnHeader + " " + formWarnText);
               }

               hasContinueButton = true;
               Logger.warn(logIdent + "Wichtige Meldung der Bank: " + formWarnText);
               WebProgressMonitor.log("Wichtige Meldung der Bank: " + formWarnText);

               try {
                  try {
                     wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(readConfirmPath)));
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver, "readCheckbox", readConfirmPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                     );
                  } catch (TimeoutException | NoSuchElementException haveReadError) {
                     Logger.info(logIdent + "Keine Checkbox zum Bestätigen des Lesens der Information vorhanden. OK");
                  }

                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver, "continueButton", nextButtonPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                  );
               } catch (Exception clickerror) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(clickerror));
               }

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     seleniumWebDriver.getPageSource(), seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } while (hasContinueButton);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.info(logIdent + "Keine Meldung erkannt und kein Button zum akzeptieren vorhanden. OK");
         }

         Logger.debug("[WebSync:Postbank] " + getLogMethod + "Check ob in der Kontoübersicht der Willkommen-Seite die Kontonummer enthalten ist ...");
         String checkKontonummer = null;
         if (!unterkonto.equals("Tagesgeld") && !unterkonto.equals("Spar") && !unterkonto.equals("Anlage")) {
            if (unterkonto.length() != 16) {
               isSelfException = true;
               throw new Exception("Keine auswertbare Kontokonfiguration erhalten. (Angabe zu Unterkonto oder Kreditkarte)");
            }

            checkKontonummer = unterkonto.substring(0, 4) + " **** **** " + unterkonto.substring(12, 16);
         } else {
            checkKontonummer = StringCharUtils.banknumAddSpacesLikeIBAN(kontonummer);
         }

         Logger.trace("[WebSync:Postbank] " + getLogMethod + "Formatierte Kontonummer/Kartennummer oder IBAN die gesucht wird: " + checkKontonummer);
         String userAccountPath = "//cirrus-product-list-item[contains(.,'" + checkKontonummer + "')]";

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundene Kontodaten: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userAccountPath)))
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception(
               "Abbruch: Ihre angegebene Konto- bzw. Kartennummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen"
            );
         }

         Logger.debug("[WebSync:Postbank] " + getLogMethod + "OK - Kontonummer auf der Startseite vorhanden");
         WebElement nextButton = null;
         String nextButtonPath = "//span[text()='Weiter']//parent::button";

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundener Weiter-Button: " + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(nextButtonPath)))
            );
            nextButton = seleniumWebDriver.findElement(By.xpath(nextButtonPath));
            boolean haveNextButton = true;

            while (haveNextButton) {
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "Click " + nextButton);
               nextButton.click();
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(500L);

               try {
                  Logger.debug(
                     logIdent
                        + getLogMethod
                        + "Gefundener Weiter-Button: "
                        + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(nextButtonPath)))
                  );
                  nextButton = seleniumWebDriver.findElement(By.xpath(nextButtonPath));
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  isSelfException = true;
                  Logger.info("[WebSync:Postbank] Weiter-Button wurde nicht gefunden.  xPathExpression " + nextButtonPath + " ergab kein Ergebnis");
                  haveNextButton = false;
               }
            }
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            Logger.info("[WebSync:Postbank] Weiter-Button wurde nicht gefunden.  xPathExpression " + nextButtonPath + " ergab kein Ergebnis");
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Headless-Browser Exception: (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error));
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Postbank] ",
            "Postbank AG",
            "institutlogo-postbankcreditcard.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         WebElement accountButton = null;

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundener Kontoverweis: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userAccountPath)))
            );
            accountButton = seleniumWebDriver.findElement(By.xpath(userAccountPath));
            Logger.debug("[WebSync:Postbank] " + getLogMethod + "Click " + accountButton);

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver, "accountButton", userAccountPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            Thread.sleep(1000L);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception("Verweis zum Umsatzübersicht wurde nicht gefunden.  xPathExpression " + userAccountPath + " ergab kein Ergebnis");
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         WebProgressMonitor.setPercentComplete(30);
         double amount = Double.NaN;
         double availableAmount = Double.NaN;
         String dataResponse = "";
         if (unterkonto.equals("Spar")) {
            isSparCard = true;
         }

         if (unterkonto.equals("Tagesgeld")) {
            isTagesgeld = true;
         } else if (unterkonto.length() == 16) {
            isKreditkarte = true;
         } else if (unterkonto.equals("Anlage")) {
            isAnlage = true;
         }

         if (!isSparCard && !isAnlage && !isTagesgeld) {
            if (!isKreditkarte) {
               isSelfException = true;
               throw new Exception("Keine auswertbare Kontokonfiguration erhalten. (Angabe zu Unterkonto oder Kreditkarte)");
            }

            String amountText = null;
            String availableAmountText = null;

            try {
               String amountPath = "//div[contains(@class,'account-balance')]";
               String availableAmountPath = "//div[contains(text(),'Kartenlimit')]/following::cirrus-value-or-placeholder-text[contains(text(),'EUR')]";
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "read amount ...");
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(amountPath)));
               amountText = seleniumWebDriver.findElement(By.xpath(amountPath)).getText();
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "amountText: " + amountText);
               amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "amount: " + amount);
               if (isKreditkarte) {
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "read available amount ...");
                  String detailsButtonPath = "//a[contains(.,'Details')]";
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detailsButtonPath)));
                  WebElement accountDetails = seleniumWebDriver.findElement(By.xpath(detailsButtonPath));
                  accountDetails.click();
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(availableAmountPath)));
                  availableAmountText = seleniumWebDriver.findElement(By.xpath(availableAmountPath)).getText();
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "availableCreditText: " + availableAmountText);
                  double parsedAvailable = Double.parseDouble(StringCharUtils.parseAndFormatAmount(availableAmountText));
                  availableAmount = parsedAvailable - amount;
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "availableAmount: " + availableAmount);
                  WebElement accountDetailsClose = seleniumWebDriver.findElement(By.xpath(modalDetectPath + "//button[@class='close']"));
                  accountDetailsClose.click();
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  Thread.sleep(500L);
               } else {
                  availableAmount = amount;
               }
            } catch (Exception amountError) {
               isSelfException = true;
               throw new Exception("Auslesen des Kontostands fehlerhaft: " + ExceptionUtils.getStackTrace(amountError));
            }

            SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy");
            Date maxDate = sdf.parse(fromDateSimple);
            if (!isKreditkarte) {
               String filter = "//span[contains(text(),'Filtern')]/parent::button";

               try {
                  Logger.debug(
                     logIdent + getLogMethod + "Gefundener Filter-Button: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(filter)))
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver, "filterButton", filter, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  isSelfException = true;
                  throw new Exception("Filter-Button wurde nicht gefunden.  xPathExpression " + filter + " ergab kein Ergebnis");
               }

               String selectorButtonPath = "//*[@id='selectTransactionTimePeriodFilter']";

               try {
                  Logger.debug(
                     logIdent
                        + getLogMethod
                        + "Gefundener Zeitraum-Select: "
                        + wait.until(ExpectedConditions.presenceOfElementLocated(By.id("selectTransactionTimePeriodFilter")))
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver,
                        "selectorButton",
                        selectorButtonPath,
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
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  isSelfException = true;
                  throw new Exception("Zeitraum-Select wurde nicht gefunden.  xPathExpression " + selectorButtonPath + " ergab kein Ergebnis");
               }

               String filterSelfPath = "//div[contains(text(),'Eigener Zeitraum')]/parent::label/parent::li";

               try {
                  Logger.debug(
                     logIdent
                        + getLogMethod
                        + "Gefundener Filter-Eintrag: "
                        + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(filterSelfPath)))
                  );

                  try {
                     SeleniumUtils.clickElementHandleErrors(
                        seleniumWebDriver, "filterSelfEntry", filterSelfPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  isSelfException = true;
                  throw new Exception("Filter-Eintrag wurde nicht gefunden.  xPathExpression " + filterSelfPath + " ergab kein Ergebnis");
               }

               String fromInputPath = "//input[contains(@id,'datePicker1Input')]";
               String toInputPath = "//input[contains(@id,'datePicker2Input')]";
               String filterButtonPath = "//span[contains(text(),'Filtern')]/parent::button[contains(@class,'c-button--primary')]";
               seleniumWebDriver = SeleniumUtils.fillDateRangeSearchFields(
                  seleniumWebDriver,
                  logIdent,
                  "Postbank AG",
                  "institutlogo-postbankcreditcard.png",
                  fromDateSimple,
                  toDateSimple,
                  fromInputPath,
                  toInputPath,
                  filterButtonPath,
                  false,
                  loaderCatchString,
                  loaderExclusion,
                  loaderPath,
                  loaderText
               );
               dataResponse = "Kontoauszug vom "
                  + toDateSimple
                  + "\n\nKonto;"
                  + unterkonto
                  + "\nAktueller Kontostand;"
                  + amountText
                  + "\nAktuell verfügbar;"
                  + availableAmountText
                  + "\n\n\nBuchung;Wertstellung;Verwendungszweck;IBAN;BIC;Betrag EUR;Umsatzart;Name\n";
            } else {
               String moreButtonPath = "//db-button[contains(.,'Weitere Umsätze laden')]";
               String lastDate = "(//cirrus-transaction-row[@data-test='transactionsRow'])[last()]//div[@data-test='transactionRowDate']";
               boolean more = true;

               do {
                  try {
                     Logger.debug(
                        logIdent
                           + getLogMethod
                           + "Gefundener Weitere-Button: "
                           + wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(moreButtonPath)))
                     );
                     String lastDateText = seleniumWebDriver.findElement(By.xpath(lastDate)).getText();
                     Date strDate = sdf.parse(lastDateText);
                     if (strDate.before(maxDate)) {
                        Logger.debug(logIdent + getLogMethod + "Abrufzeitraum überschritten, stoppe Aufruf weiterer Umsätze");
                        more = false;
                        break;
                     }

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver, "moreButton", moreButtonPath, loaderCatchString, loaderExclusion, loaderPath, loaderText, true
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                     }

                     Thread.sleep(1000L);
                  } catch (TimeoutException | NoSuchElementException notFounderr) {
                     Logger.debug(
                        logIdent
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

               dataResponse = "Kontoauszug vom "
                  + toDateSimple
                  + "\n\nKarte;"
                  + unterkonto
                  + "\nAktueller Kontostand;"
                  + amountText
                  + "\nAktuell verfügbar;"
                  + availableAmountText
                  + "\n\n\nKauf;Buchung;Ort;Währung;Kurs;Betrag EUR\n";
            }

            String transDetailsPath = "";
            String closeDetailPath = "";
            String betragPath = "";
            String titlePath = "";
            String purpPath = "";
            String bookingDatePath = "";
            String valutaDatePath = "";
            String namePath = "";
            String ibanPath = "";
            String bicPath = "";
            String artPath = "";
            String curBetragPath = "";
            String curChangePath = "";
            if (isKreditkarte) {
               transDetailsPath = "//cirrus-transaction-row";
               closeDetailPath = modalDetectPath + "//button[@class='close']";
               titlePath = "//cirrus-transaction-details-page//div[@data-test='leftContent']";
               betragPath = "//cirrus-transaction-details-page//div[@data-test='rightContent']";
               purpPath = "//cirrus-transaction-details-page//div[@data-test='remittanceInformation']";
               bookingDatePath = "//cirrus-transaction-details-page//div[@data-test='receiptDate']";
               valutaDatePath = "//cirrus-transaction-details-page//div[@data-test='voucherDate']";
               curBetragPath = "//cirrus-transaction-details-page//div[@data-test='originalAmount']";
               curChangePath = "//cirrus-transaction-details-page//div[@data-test='conversionRate']";
            } else {
               transDetailsPath = "//cirrus-transaction-row";
               closeDetailPath = modalDetectPath + "//button[@class='close']";
               titlePath = "//cirrus-transaction-details-page//div[@data-test='leftContent']";
               betragPath = "//div[@class='u-text-negative' or @class='u-text-positive']";
               purpPath = "//cirrus-transaction-details-page//div[@data-test='remittanceInformation']";
               bookingDatePath = "//cirrus-transaction-details-page//div[@data-test='receiptDate']";
               valutaDatePath = "//cirrus-transaction-details-page//div[@data-test='voucherDate']";
               namePath = "//cirrus-transaction-details-page//div[@data-test='leftContent']";
               ibanPath = "(//div[@class='c-description-list__desc'])[4]";
               bicPath = "(//div[@class='c-description-list__desc'])[5]";
               artPath = "(//div[@class='c-description-list__desc'])[6]";
            }

            try {
               Logger.debug(
                  logIdent + getLogMethod + "Gefundene Umsätze: " + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(transDetailsPath)))
               );
               List<WebElement> translinks = seleniumWebDriver.findElements(By.xpath(transDetailsPath));
               Logger.info(logIdent + getLogMethod + "Anzahl der gefundenen Transaktionen auf der Seite: " + translinks.size());

               for (int i = 0; i < translinks.size(); i++) {
                  double MonitorPercent = 30.0 + 29.0 / translinks.size() * (i + 1);
                  WebProgressMonitor.setPercentComplete((int)MonitorPercent);
                  translinks.get(i).click();
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                  wait3.until(ExpectedConditions.presenceOfElementLocated(By.xpath(titlePath)));
                  if (isKreditkarte) {
                     String titlePathText = "";
                     String purpPathText = "";
                     String betragPathText = "";
                     String bookingDatePathText = "";
                     String valutaDatePathText = "";
                     String curBetragPathText = "";
                     String curChangePathText = "";

                     try {
                        bookingDatePathText = seleniumWebDriver.findElement(By.xpath(bookingDatePath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "bookingDatePathText: " + bookingDatePathText);
                        valutaDatePathText = seleniumWebDriver.findElement(By.xpath(valutaDatePath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "valutaDatePathText: " + valutaDatePathText);
                        titlePathText = seleniumWebDriver.findElement(By.xpath(titlePath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "titlePathText: " + titlePathText);

                        try {
                           purpPathText = seleniumWebDriver.findElement(By.xpath(purpPath)).getText();
                           Logger.trace("[WebSync:Postbank] " + getLogMethod + "purpPathText: " + purpPathText);
                        } catch (TimeoutException | NoSuchElementException notFound) {
                           isSelfException = true;
                           Logger.trace("[WebSync:Postbank] " + getLogMethod + "Datenfeld für Verwendungszweck nicht vorhanden oder nicht gefunden");
                        }

                        betragPathText = seleniumWebDriver.findElement(By.xpath(betragPath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "betragPathText: " + betragPathText);
                     } catch (TimeoutException | NoSuchElementException notFound) {
                        isSelfException = true;
                        throw new Exception("Eines der Haupt-Datenfelder konnte nicht gelesen werden: " + notFound.getMessage());
                     }

                     try {
                        curBetragPathText = seleniumWebDriver.findElement(By.xpath(curBetragPath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "curBetragPathText: " + curBetragPathText);
                        curChangePathText = seleniumWebDriver.findElement(By.xpath(curChangePath)).getText();
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "curChangePathText: " + curChangePathText);
                     } catch (TimeoutException | NoSuchElementException notFound) {
                        isSelfException = true;
                        Logger.trace("[WebSync:Postbank] " + getLogMethod + "Datenfelder für Auslandseinsatz nicht vorhanden oder nicht gefunden");
                     }

                     if (!titlePathText.contains("AUSLANDSEINSATZENTG") && !titlePathText.contains("JAHRESGEBUEHR")) {
                        purpPathText = titlePathText + " / " + purpPathText;
                     } else {
                        purpPathText = titlePathText + "" + purpPathText;
                     }

                     dataResponse = dataResponse
                        + bookingDatePathText
                        + ";"
                        + valutaDatePathText
                        + ";"
                        + purpPathText
                        + ";"
                        + curBetragPathText
                        + ";"
                        + curChangePathText
                        + ";"
                        + betragPathText
                        + "\n";
                  } else {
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
                           "(" + transDetailsPath + ")[" + (i + 1) + "]",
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

                     bookingDatePathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(bookingDatePath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "bookingDatePathText: " + bookingDatePathText);
                     valutaDatePathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(valutaDatePath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "valutaDatePathText: " + valutaDatePathText);
                     purpPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(purpPath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "purpPathText: " + purpPathText);
                     namePathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(namePath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "namePathText: " + namePathText);
                     ibanPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(ibanPath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "ibanPathText: " + ibanPathText);
                     bicPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(bicPath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "bicPathText: " + bicPathText);
                     betragPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(betragPath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "betragPathText: " + betragPathText);
                     String artPathText = StringCharUtils.shrinkString(seleniumWebDriver.findElement(By.xpath(artPath)).getText());
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + "artPathText: " + artPathText);

                     try {
                        SeleniumUtils.clickElementHandleErrors(
                           seleniumWebDriver,
                           "closeDetailDialog",
                           closeDetailPath,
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

                     dataResponse = dataResponse
                        + bookingDatePathText
                        + ";"
                        + valutaDatePathText
                        + ";"
                        + artPathText
                        + ";"
                        + purpPathText
                        + ";"
                        + namePathText
                        + ";;"
                        + betragPathText
                        + ";;"
                        + ibanPathText
                        + ";"
                        + bicPathText
                        + "\n";
                  }

                  WebElement closeButton = seleniumWebDriver.findElement(By.xpath(closeDetailPath));
                  String transDateText = seleniumWebDriver.findElement(By.xpath(valutaDatePath)).getText();
                  Date strDate = sdf.parse(transDateText);
                  if (strDate.before(maxDate)) {
                     Logger.debug(logIdent + getLogMethod + "Abrufzeitraum überschritten, stoppe Auslesen weiterer Umsätze");
                     closeButton.click();
                     SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                     break;
                  }

                  closeButton.click();
                  SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               }
            } catch (TimeoutException notFounderr) {
               isSelfException = true;
               throw new Exception("Vermutlich Titel des Umsatzes nicht gefunden oder anderer Auslesefehler: " + ExceptionUtils.getStackTrace(notFounderr));
            }
         } else {
            String actionButtonPath = "//span[contains(text(),'Kontoaktionen anzeigen')]/parent::span/parent::button";
            WebElement actionButton = null;

            try {
               Logger.debug(
                  logIdent
                     + getLogMethod
                     + "Gefundener Kontoaktions-Button: "
                     + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(actionButtonPath)))
               );
               actionButton = seleniumWebDriver.findElements(By.xpath(actionButtonPath)).get(1);
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "Click " + actionButton);
               actionButton.click();
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (TimeoutException | NoSuchElementException | IndexOutOfBoundsException notFounderr) {
               isSelfException = true;
               throw new Exception("Kontoaktions-Button wurde nicht gefunden.  xPathExpression " + actionButtonPath + " ergab kein Ergebnis");
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String downloadButtonPath = "//button[contains(text(),'CSV herunterladen')]";
            WebElement downloadButton = null;

            try {
               Logger.debug(
                  logIdent
                     + getLogMethod
                     + "Gefundener Download-Button: "
                     + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(downloadButtonPath)))
               );
               downloadButton = seleniumWebDriver.findElements(By.xpath(downloadButtonPath)).get(1);
               Logger.debug("[WebSync:Postbank] " + getLogMethod + "Click " + downloadButton);
               downloadButton.click();
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            } catch (TimeoutException | NoSuchElementException | IndexOutOfBoundsException notFounderr) {
               isSelfException = true;
               throw new Exception("Download-Button wurde nicht gefunden.  xPathExpression " + downloadButtonPath + " ergab kein Ergebnis");
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String downloadResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(downloadResponse, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            File downloadedFile = null;
            Logger.debug("[WebSync:Postbank] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

            Logger.debug("[WebSync:Postbank] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
            String fileResponse = "";
            String fileencoding = "windows-1252";
            fileResponse = new String(FileUtils.readFileToString(downloadedFile, Charset.forName(fileencoding)));
            Logger.trace(
               logIdent
                  + getLogMethod
                  + "fileResponse: \n\n====================== BEGIN DATA ======================\n"
                  + fileResponse
                  + "\n======================= END DATA =======================\n"
            );
            if (!fileencoding.equals("UTF-8")) {
               Logger.info(
                  logIdent
                     + getLogMethod
                     + "CSV-Datei mit Zeichen-Codierung '"
                     + fileencoding
                     + "' auslesen und zu System-Codierung '"
                     + System.getProperty("file.encoding")
                     + "' konvertieren..."
               );
               byte[] filebytes = fileResponse.getBytes(Charset.forName(fileencoding));
               dataResponse = new String(filebytes, System.getProperty("file.encoding"));
            } else {
               dataResponse = fileResponse;
            }

            FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
            Logger.debug("[WebSync:Postbank] " + getLogMethod + "deleting downloaded transactions-file ...");
            FileSysUtils.forceDeleteTarget(downloadedFile);
         }

         Logger.trace(
            "[WebSync:Postbank] "
               + getLogMethod
               + "csvResponse: \n\n====================== BEGIN DATA ======================\n"
               + dataResponse
               + "\n======================= END DATA =======================\n"
         );
         if (!dataResponse.contains("<html") && !dataResponse.contains("<head")) {
            String[][] dataRow = StringCharUtils.data2matrixArray(dataResponse, '"', ';');
            boolean foundAmount = false;

            for (int i = 0; i < dataRow.length; i++) {
               if (dataRow[i].length > 0 && dataRow[i][0].equals("Aktueller Kontostand")) {
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "Saldo des RAW-Kontoauszuges (CSVDataRow): " + dataRow[i][1]);
                  if (StringCharUtils.isNullOrEmptyOrNothing(dataRow[i][1])) {
                     throw new Exception("Guthaben von der Postbank AG nicht angegeben! Fehlt im Kontoauszug");
                  }

                  amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(dataRow[i][1]));
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "Amount: " + amount);
                  foundAmount = true;
                  break;
               }
            }

            if (!foundAmount) {
               throw new Exception("Guthaben von der Postbank AG nicht gefunden! (" + EntwicklerHinweis.TEXT + ")");
            }

            if (unterkonto.equals("Tagesgeld") || unterkonto.equals("Spar") || unterkonto.equals("Anlage")) {
               availableAmount = amount;
            }

            String[] dataResponseArray = new String[]{dataResponse, Double.toString(amount)};
            String[][] matrixArrayData = null;
            matrixArrayData = StringCharUtils.data2matrixArray(dataResponse, '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < matrixArrayData.length; i++) {
               if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
                  Logger.trace(
                     "[WebSync:Postbank] "
                        + getLogMethod
                        + "matrixArrayData: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] CheckColumn = matrixArrayData[i][0].trim().split("\\.");
                     float testnumber = Float.parseFloat(CheckColumn[0]);
                     testnumber = Float.parseFloat(CheckColumn[1]);
                     testnumber = Float.parseFloat(CheckColumn[2]);
                     Logger.trace(
                        "[WebSync:Postbank] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace("[WebSync:Postbank] " + getLogMethod + e.toString());
                     continue;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][0].trim().split("\\.");
                     Date fixDate = null;
                     fixDate = SysUtils.getDate(
                        Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(fixDate);
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     String[] arrayvaluta = matrixArrayData[i][1].trim().split("\\.");
                     Date valueDate = null;
                     valueDate = SysUtils.getDate(
                        Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(valueDate);
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double betrag = Double.NaN;
                     if (isKreditkarte) {
                        betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][5]));
                     } else {
                        betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][6]));
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     double saldo = Double.NaN;
                     if (isKreditkarte) {
                        saldo = Double.parseDouble("0");
                     } else {
                        saldo = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][7]));
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(saldo);
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     if (isKreditkarte) {
                        if (String.valueOf(betrag).indexOf("-") == -1) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add("Gutschrift / Einzahlung");
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add("Abrechnung");
                        }
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][2]);
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     if (isKreditkarte) {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              StringCharUtils.shrinkString(
                                 matrixArrayData[i][2].replaceAll("\\<.*?\\>", "").replace("Verwendungszweck", "").replace("Referenz NOTPROVIDED", "")
                              )
                           );
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              StringCharUtils.shrinkString(
                                 matrixArrayData[i][3].replaceAll("\\<.*?\\>", "").replace("Verwendungszweck", "").replace("Referenz NOTPROVIDED", "")
                              )
                           );
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     String iban = "";
                     if (!isKreditkarte && !isAnlage && !isTagesgeld) {
                        iban = StringCharUtils.shrinkString(matrixArrayData[i][8]).replace(" ", "");
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(iban);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     String bic = "";
                     if (!isKreditkarte && !isAnlage && !isTagesgeld) {
                        bic = StringCharUtils.shrinkString(matrixArrayData[i][9]).replace(" ", "");
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(bic);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     if (isKreditkarte) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     } else if (!StringCharUtils.isNullOrEmptyOrNothing(iban) && !iban.substring(12).equals(kontonummer)) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][4]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     if (!isKreditkarte && !isAnlage && !isTagesgeld) {
                        if (!StringCharUtils.isNullOrEmptyOrNothing(iban) && !iban.substring(12).equals(kontonummer)) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(iban.substring(12));
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        }
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     if (!isKreditkarte && !isAnlage && !isTagesgeld) {
                        if (!StringCharUtils.isNullOrEmptyOrNothing(iban) && !iban.substring(12).equals(kontonummer)) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(iban.substring(4, 12));
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        }
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     if (!isKreditkarte && !isAnlage) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     } else {
                        String noteValue = "";
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][3]) && !StringCharUtils.shrinkString(matrixArrayData[i][3]).equals("-")) {
                           noteValue = noteValue + "Währung: " + StringCharUtils.shrinkString(matrixArrayData[i][3].replaceAll("\\<.*?\\>", "") + " ");
                        }

                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][4]) && !StringCharUtils.shrinkString(matrixArrayData[i][4]).equals("1")) {
                           noteValue = noteValue + " Kurs: " + StringCharUtils.shrinkString(matrixArrayData[i][4].replaceAll("\\<.*?\\>", ""));
                        }

                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(noteValue));
                     }

                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:Postbank] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:Postbank] "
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
               "Postbank", kontonummer, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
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
