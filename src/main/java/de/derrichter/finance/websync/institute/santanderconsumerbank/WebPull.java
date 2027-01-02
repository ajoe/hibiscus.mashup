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
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
// Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
import de.derrichter.finance.websync.utils.IbanTeile;
import de.speedbanking.iban.Iban;
import de.speedbanking.iban.InvalidIbanException;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.FilenameUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.io.MemoryUsageSetting;
import org.apache.pdfbox.pdmodel.PDDocument;
import de.derrichter.finance.websync.connector.NetworkCapture;
import org.json.JSONArray;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String iban,
      String unterkonto,
      String fromDateSimple,
      String toDateSimple,
      List<BekannterUmsatz> gespeichert // Fork 1.0.20: vorhandene Umsätze der Karte in Hibiscus (Issue #21)
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      String dateNowSimple = null;
      if (!StringCharUtils.isNullOrEmptyOrNothing(toDateSimple)) {
         dateNowSimple = toDateSimple;
      } else {
         dateNowSimple = new SimpleDateFormat("dd.MM.yyyy").format(new Date());
         toDateSimple = dateNowSimple;
      }

      iban = iban.replaceAll("\\s+", "").trim();
      Boolean isCreditcard = false;
      unterkonto = unterkonto.replaceAll("\\s+", "").trim();
      if (unterkonto.length() == 16) {
         try {
            float testnumber = Float.parseFloat(unterkonto);
            Logger.trace("[WebSync:Santander] Unterkonto entspricht den Kriterien einer Kreditkartennummer ... setze Boolean-Variable");
            isCreditcard = true;
         } catch (NumberFormatException ignored) {
         }
      }

      try {
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Santander] ",
            "Santander Consumer Bank AG",
            "institutlogo-santanderconsumerbank.png",
            "#usercentrics-root,#uc-center-container",
            "button[data-testid='uc-accept-all-button']",
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         String detectPath = "//div[contains(@class,'stepsModal__wrapper')]";
         String messagePath = detectPath + "//div[contains(@class,'initialScreen')]";
         String closePath = "//div[contains(@class,'close')]";
         SeleniumUtils.checkAndCloseInfoMessage(
            seleniumWebDriver,
            "[WebSync:Santander] ",
            "Santander Consumer Bank AG",
            "https://meine.santander.de/olb",
            "institutlogo-santanderconsumerbank.png",
            detectPath,
            messagePath,
            closePath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         String currentURL = seleniumWebDriver.getCurrentUrl();
         String currentURLmain = currentURL.substring(0, currentURL.lastIndexOf("#/") + 2);
         String maimURL = currentURLmain + "global-position";

         try {
            seleniumWebDriver.get(maimURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Santander] " + getLogMethod + "mainPage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         // Fork 1.0.19: Übersicht und Umsatzseite nach der Umstellung auf Openbank (Issue #21)
         NeueKontoseite kontoseite = new NeueKontoseite(seleniumWebDriver, WebProgressMonitor::log);
         Double saldoLautUebersicht = null;
         NeueKartenseite kartenseite = null;
         if (isCreditcard) {
            kartenseite = new NeueKartenseite(seleniumWebDriver, kontoseite, WebProgressMonitor::log, unterkonto);
            try {
               Logger.debug("[WebSync:Santander] " + getLogMethod + "Check ob in der Kontoübersicht die Kartennummer enthalten ist ...");
               Logger.trace(
                  "[WebSync:Santander] " + getLogMethod + "checkSubAccountNr (formated): " + StringCharUtils.creditCardAddSpaces(unterkonto)
               );
               // Fork: Mitschnitt direkt im Browser statt über den BrowserUp-Proxy
               NetworkCapture.reset(seleniumWebDriver);
               kartenseite.oeffneKarte(); // Fork 1.0.19: Die Übersicht zeigt nur noch Teile der Kartennummer
               saldoLautUebersicht = kartenseite.saldo();
            } catch (TimeoutException | NoSuchElementException noCreditCard) {
               isSelfException = true;
               throw new Exception(
                  "Abbruch: Ihre angegebene Kartennummer ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen"
               );
            } catch (Exception error) { // Fork 1.0.19: Umsatzseite nicht geladen
               isSelfException = true;
               throw new Exception(error.getMessage(), error);
            }
         } else {
            try {
               if (StringCharUtils.isNullOrEmptyOrNothing(iban)) {
                  isSelfException = true;
                  throw new Exception("Abbruch: IBAN nicht angegeben. Bitte eintragen");
               }

               Logger.debug("[WebSync:Santander] " + getLogMethod + "Check ob in der Kontoübersicht die IBAN enthalten ist ...");
               Logger.trace("[WebSync:Santander] " + getLogMethod + "checkAccountNr (formated): " + StringCharUtils.banknumAddSpacesLikeIBAN(iban));
               saldoLautUebersicht = kontoseite.oeffneKonto(iban); // Fork 1.0.19: IBAN steht nur noch im Link zum Konto
            } catch (TimeoutException | NoSuchElementException noCreditCard) {
               isSelfException = true;
               throw new Exception("Abbruch: Ihre angegebene IBAN ist in der Kontoübersicht nicht vorhanden oder unbekannte Zwischenseite. Bitte prüfen");
            } catch (Exception error) { // Fork 1.0.19: Umsatzseite nicht geladen
               isSelfException = true;
               throw new Exception(error.getMessage(), error);
            }
         }

         Logger.debug("[WebSync:Santander] " + getLogMethod + "OK - IBAN auf der Startseite vorhanden");

         try {
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Santander] " + getLogMethod + "accountPage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.checkAndCloseInfoMessage(
            seleniumWebDriver,
            "[WebSync:Santander] ",
            "Santander Consumer Bank AG",
            "https://meine.santander.de/olb",
            "institutlogo-santanderconsumerbank.png",
            detectPath,
            messagePath,
            closePath,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         double amount = Double.NaN;
         double availableAmount = Double.NaN;
         String amountText = "";

         try {
            amountText = seleniumWebDriver.findElement(
                  By.xpath("//*[contains(@class,'OverallSalda') or contains(@class,'amount') or contains(@class,'kartenAmount')]")
               )
               .getText();
            Logger.trace("[WebSync:Santander] " + getLogMethod + "amountText: " + amountText);
            // Fork 1.0.19: Bei Konten steht im Kopf der Umsatzseite der verfügbare Betrag, der Saldo in der Übersicht
            if (!isCreditcard && saldoLautUebersicht == null) {
               WebProgressMonitor.log("Warnung: Saldo in der Übersicht nicht lesbar, es gilt der verfügbare Betrag");
            }
            amount = saldoLautUebersicht != null ? saldoLautUebersicht : Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Auslesen des 'aktuellen Kontosaldos' fehlgeschlagen: " + error.getMessage());
         }

         // Fork 1.0.19: Der verfügbare Betrag steht im Kopf der Umsatzseite, die Seite mit den Kontodetails ist nicht mehr nötig
         Double verfuegbar = isCreditcard ? kartenseite.verfuegbarerBetrag() : kontoseite.verfuegbarerBetrag();
         availableAmount = verfuegbar != null ? verfuegbar : amount;

         String transactionsData = "";
         String apiTransData = "";
         String csvTransData = "";
         String pdfsTransData = "";
         String transDataHeader = "Buchungsdatum;Wertstellung;Betrag(EUR);Saldo(EUR);Verwendungszweck;Fremdbetrag;Fremdwährung;Wechselkurs;Umsatzart\n";
         String lastTransDateString = dateNowSimple;
         int transCount = 0;
         List<BekannterUmsatz> aufKartenseite = new ArrayList<>(); // Fork 1.0.20
         List<BekannterUmsatz> nochGespeichert = new ArrayList<>(gespeichert); // Fork 1.0.24: ohne die schon zugeordneten (Issue #21)
         boolean umsaetzeVollstaendig = false;
         if (isCreditcard) {
            // Fork 1.0.19: Die Kartenseite zeigt zuerst nur die neuesten Umsätze (Issue #21)
            try {
               umsaetzeVollstaendig = kartenseite.ladeUmsaetzeBis(LocalDate.parse(fromDateSimple, DateTimeFormatter.ofPattern("dd.MM.yyyy")));
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage(), error);
            }

            List<String> antworten = new ArrayList<>();
            String apiResponseData = "";
            // Fork: Status und Inhalt der API-Antwort liefert NetworkCapture (Performance-Log des Browsers)
            Logger.trace("[WebSync:Santander] " + getLogMethod + "List of wanted entries from the api:");

            try {
               for (NetworkCapture.Response entry : NetworkCapture.responses(
                  seleniumWebDriver, NeueKartenseite::istUmsatzAdresse // Fork 1.0.19: ohne festen Rechnernamen, er kann sich geändert haben
               )) {
                  String entryUrl = entry.getUrl();
                  int entryStatus = entry.getStatus();
                  if (entry.getMethod().equals("GET")) {
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "    response url: " + entryUrl);
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "    response status: " + entryStatus);
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "    response content data (unformated): " + entry.getBody());
                     apiResponseData = StringCharUtils.shrinkString(entry.getBody());
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "apiResponseData: " + apiResponseData);
                     if (entryStatus != 200 && entryStatus != 204) { // Fork 1.0.19: 204 heißt „keine Umsätze“
                        isSelfException = true;
                        throw new Exception(
                           "API-Response der Transaktionen fehlerhaft mit Status-Code: "
                              + entryStatus
                              + "; Bitte versuchen Sie es später nochmals; Error-Response: "
                              + apiResponseData
                        );
                     }
                     // Fork 1.0.19: mehrere Antworten, wenn ältere Umsätze nachgeladen wurden
                     if (StringCharUtils.isNullOrEmptyOrNothing(apiResponseData) && entryStatus == 200) {
                        isSelfException = true;
                        throw new Exception("Die Antwort der Bank mit den Umsätzen war nicht lesbar. Bitte versuchen Sie es später nochmals");
                     }
                     antworten.add(apiResponseData);
                  }
               }
            } catch (Exception captureError) {
               if (isSelfException) {
                  throw new Exception(captureError.getMessage());
               }

               isSelfException = true;
               throw new Exception("Auslesen der Netzwerk-Antworten fehlgeschlagen: " + ExceptionUtils.getStackTrace(captureError));
            }

            if (antworten.isEmpty()) { // Fork 1.0.19: nicht unbemerkt ohne Umsätze enden
               isSelfException = true;
               throw new Exception("Die Antwort der Bank mit den Umsätzen der Kreditkarte wurde nicht gefunden. " + EntwicklerHinweis.TEXT);
            } else {
               JSONArray jsonTransArray = NeueKartenseite.gebuchteUmsaetze(antworten); // Fork 1.0.19: alle nachgeladenen Seiten
               Logger.trace("[WebSync:Santander] " + getLogMethod + "jsonResponse enhält '" + jsonTransArray.length() + "' Transaktionen");
               if (jsonTransArray.length() == 0) {
                  apiTransData = "\nIm Abrufzeitraum sind keine Transaktionen vorhanden";
               }

               for (int dataround = 0; dataround < jsonTransArray.length(); dataround++) {
                  String transactionRawDate = jsonTransArray.getJSONObject(dataround).optString("transactionDate");
                  String transactionDate = transactionRawDate.substring(8, 10)
                     + "."
                     + transactionRawDate.substring(5, 7)
                     + "."
                     + transactionRawDate.substring(0, 4);
                  Logger.trace(
                     "[WebSync:Santander] " + getLogMethod + "transactionRawDate (JSON): " + transactionRawDate + " : transactionDate: " + transactionDate
                  );
                  String euroAmount = "";
                  String foreignCurrencyName = "";
                  String foreignAmount = "";
                  String foreignExchange = "";
                  boolean isAuslandsumsatz = false;
                  euroAmount = jsonTransArray.getJSONObject(dataround).getJSONObject("transactionAmount").optString("amount");
                  Logger.trace("[WebSync:Santander] " + getLogMethod + "amount (JSON): " + euroAmount);
                  if (!jsonTransArray.getJSONObject(dataround).getJSONObject("originalAmount").optString("currency").equals("EUR")) {
                     foreignCurrencyName = jsonTransArray.getJSONObject(dataround).getJSONObject("originalAmount").optString("currency");
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "foreignCurrencyName (JSON): " + foreignCurrencyName);
                     foreignAmount = jsonTransArray.getJSONObject(dataround).getJSONObject("originalAmount").optString("amount");
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "foreignAmount (JSON): " + foreignAmount);
                     foreignExchange = jsonTransArray.getJSONObject(dataround).optString("exchangeRate");
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "foreignExchange (JSON): " + foreignExchange);
                     isAuslandsumsatz = true;
                  }

                  String transPurpCollection = "";

                  try {
                     String cardAcceptorId = StringCharUtils.shrinkString(
                        jsonTransArray.getJSONObject(dataround).optString("cardAcceptorId").replace(";", ",").replace("\"", "")
                     );
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "cardAcceptorId (JSON): " + cardAcceptorId);
                     if (!StringCharUtils.isNullOrEmpty(cardAcceptorId)) {
                        transPurpCollection = transPurpCollection + cardAcceptorId;
                     }
                  } catch (NoSuchElementException ignored2) {
                  }

                  try {
                     String cardAcceptorLocation = StringCharUtils.shrinkString(
                        jsonTransArray.getJSONObject(dataround).optString("cardAcceptorLocation").replace(";", ",").replace("\"", "")
                     );
                     Logger.trace("[WebSync:Santander] " + getLogMethod + "cardAcceptorLocation (JSON): " + cardAcceptorLocation);
                     if (!StringCharUtils.isNullOrEmpty(cardAcceptorLocation)) {
                        transPurpCollection = transPurpCollection + " " + cardAcceptorLocation;
                     }
                  } catch (NoSuchElementException ignored3) {
                  }

                  String transactionDetails = StringCharUtils.shrinkString(
                     jsonTransArray.getJSONObject(dataround).optString("transactionDetails").replace(";", ",").replace("\"", "")
                  );
                  Logger.trace("[WebSync:Santander] " + getLogMethod + "transactionDetails (JSON): " + transactionDetails);
                  if (!euroAmount.contains("-") && StringCharUtils.isNullOrEmptyOrNothing(transPurpCollection) && transactionDetails.equals("Zahlung")) {
                     transPurpCollection = "Zahlung Lastschrift";
                  } else if (transactionDetails.equals("Ihr Tankrabatt")) {
                     transPurpCollection = "Ihr Tankrabatt";
                  }

                  if (StringCharUtils.isNullOrEmpty(transPurpCollection)) {
                     transPurpCollection = transactionDetails;
                  }

                  String cardNumber = jsonTransArray.getJSONObject(dataround).optString("pan");
                  Logger.trace("[WebSync:Santander] " + getLogMethod + "cardNumber alias pan (JSON): " + cardNumber);
                  String umsatzartText = null;
                  if (isAuslandsumsatz) {
                     umsatzartText = "Kauf Fremdwährung";
                  } else if (euroAmount.contains("-")) {
                     umsatzartText = "Kauf EURO";
                  } else {
                     umsatzartText = "Gutschrift/Einzahlung/Zahlung Lastschrift";
                  }

                  // Fork 1.0.20: Umsätze, die auch in der jüngsten Abrechnung stehen können
                  LocalDate umsatzdatum = LocalDate.parse(transactionRawDate.substring(0, 10));
                  BekannterUmsatz kartenumsatz = new BekannterUmsatz(
                     umsatzdatum, umsatzdatum, new BigDecimal(StringCharUtils.parseAndFormatAmount(euroAmount))
                  );
                  apiTransData = apiTransData
                     + transactionDate
                     + ";"
                     + transactionDate
                     + ";"
                     + euroAmount
                     + ";;"
                     + transPurpCollection
                     + ";"
                     + foreignAmount
                     + ";"
                     + foreignCurrencyName
                     + ";"
                     + foreignExchange
                     + ";"
                     + umsatzartText
                     + (Kartenabrechnung.istGespeichert(kartenumsatz, nochGespeichert) ? Kartenabrechnung.GESPEICHERT : "") // Fork 1.0.24 (Issue #21)
                     + "\n";
                  lastTransDateString = transactionDate;
                  aufKartenseite.add(kartenumsatz);
                  transCount++;
               }

               apiTransData = StringCharUtils.unescapeHtml4(apiTransData);
            }
         } else {
            // Fork 1.0.19: neuer Filterdialog, ohne Enddatum (Issue #21)
            try {
               kontoseite.setzeStartdatum(fromDateSimple);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage(), error);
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

            // Fork 1.0.19: Der Klick auf „Export“ erzeugt die Datei erst; ohne Umsätze kommt keine (Issue #21)
            boolean hasCSVdata;
            try {
               hasCSVdata = kontoseite.exportiere(() -> FileSysUtils.lastFileModified(BrowserFactory.downloadDir()));
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage(), error);
            }

            if (!hasCSVdata) {
               csvTransData = transDataHeader + "\nIm Abrufzeitraum sind keine Transaktionen vorhanden";
            }

            if (hasCSVdata) {
               File downloadedFile = null;
               String doctext = null;
               String fileType = "";
               boolean localTest = false;
               if (localTest) {
                  String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.csv";
                  downloadedFile = new File(docFixTempFilePath);
               }

               boolean downloadedFileIsFalse = false;
               int downloadCount = 1;

               do {
                  if (!localTest) {
                     Logger.debug("[WebSync:Santander] " + getLogMethod + "Warte auf die Fertigstellung des Downloads des Kontoauszugs ...");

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

                  Logger.debug("[WebSync:Santander] " + getLogMethod + "downloaded file: " + downloadedFile.getAbsolutePath());
                  fileType = FilenameUtils.getExtension(downloadedFile.getAbsolutePath()).toUpperCase();
                  if (!fileType.toLowerCase().equals("txt")
                     && !fileType.toLowerCase().equals("htm")
                     && !fileType.toLowerCase().equals("html")
                     && !fileType.toLowerCase().equals("asp")
                     && !fileType.toLowerCase().equals("js")) {
                     downloadedFileIsFalse = false;
                  } else {
                     Logger.warn(
                        "[WebSync:Santander] "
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
                  "[WebSync:Santander] "
                     + getLogMethod
                     + "raw-fileResponse witout file-encoding convert:\n\n====================== BEGIN DATA ======================\n"
                     + fileResponse
                     + "\n======================= END DATA =======================\n"
               );
               if (!fileencoding.equals("UTF-8")) {
                  Logger.info(
                     "[WebSync:Santander] "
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
                  "[WebSync:Santander] "
                     + getLogMethod
                     + "getDataExport: soeben abgeholte und ausgelesene "
                     + fileType
                     + "-Rechnung (text):\n\n====================== BEGIN DATA ======================\n"
                     + doctext
                     + "\n======================= END DATA =======================\n"
               );
               if (!localTest) {
                  FileUtils.copyFileToDirectory(downloadedFile, new File(SysUtils.SUPPORT_TEMP_PATH));
                  Logger.debug("[WebSync:Santander] " + getLogMethod + "deleting downloaded transactions-file ...");
                  FileSysUtils.forceDeleteTarget(downloadedFile);
               }

               csvTransData = doctext;
            }
         }

         WebProgressMonitor.setPercentComplete(25);
         boolean localPDFTest = false;
         if (isCreditcard && !umsaetzeVollstaendig) { // Fork 1.0.19: Abrechnungen nur, wenn die Kartenseite nicht weit genug zurückreicht
            currentURL = seleniumWebDriver.getCurrentUrl();
            currentURLmain = currentURL.substring(0, currentURL.lastIndexOf("#/") + 2);
            pdfsTransData = "Gesammelte Transaktionen von Rechnung(en) für eine Karte der Santander Consumer Bank AG\n\n\nKartennummer:;"
               + unterkonto
               + "\nDatum des Auszugs:;"
               + new Date()
               + "\nKontostand:;"
               + amount
               + "\nVerfügbarer Betrag:;"
               + availableAmount
               + "\n\n"
               + transDataHeader;
            String nextBillToReadAsText = "";
            // Fork 1.0.19: Abrechnung, die gerade gelesen wird, und Stand davor (Issue #21)
            PDDocument offeneAbrechnung = null;
            File offeneDatei = null;
            String umsaetzeDavor = pdfsTransData;
            int anzahlDavor = transCount;

            try {
               boolean haveNextSite = false;

               do {
                  int billRound = 0;
                  // Fork 1.0.19: neue Postbox (Issue #21)
                  List<NeueKartenseite.Abrechnung> billLinks;
                  try {
                     billLinks = kartenseite.abrechnungen(currentURLmain);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage(), error);
                  }

                  boolean haveNextPDFs = !billLinks.isEmpty();
                  WebProgressMonitor.log(
                     haveNextPDFs
                        ? "Es werden alle notwendigen PDF-Abrechnungen abgerufen ... bitte warten ..."
                        : "In der Postbox gibt es keine Abrechnung für diese Karte, ältere Umsätze fehlen möglicherweise"
                  );

                  while (haveNextPDFs) {
                     double MonitorPercent = 30.0 + 34.0 / billLinks.size() * (billRound + 1);
                     WebProgressMonitor.setPercentComplete((int)MonitorPercent);
                     File downloadedBill = null;
                     String fileType = "";
                     if (localPDFTest) {
                        haveNextPDFs = true;
                        String docFixTempFilePath = "/Users/derRichter/Desktop/Kontoauszug.pdf";
                        downloadedBill = new File(docFixTempFilePath);
                     } else {
                        String billDateText = billLinks.get(billRound).datum().toString();
                        nextBillToReadAsText = billLinks.get(billRound).toString();
                        Logger.debug("[WebSync:Santander] " + getLogMethod + "Datum der letzten aktuellen Transaktion: " + lastTransDateString);
                        Logger.debug(
                           "[WebSync:Santander] "
                              + getLogMethod
                              + "Datum der Rechnung (Kreditkartenabrechnung) aus Listeneintrag die nun verarbeitet wird: "
                              + billDateText
                              + " ["
                              + nextBillToReadAsText
                              + "]"
                        );
                        // Fork 1.0.19: Die Postbox nennt jetzt das ganze Datum
                        int billDay = billLinks.get(billRound).datum().getDayOfMonth();
                        int billMonth = billLinks.get(billRound).datum().getMonthValue();
                        int billYear = billLinks.get(billRound).datum().getYear();
                        Date billDate = SysUtils.getDate(billYear, billMonth - 1, billDay);
                        Date fromDate = new SimpleDateFormat("dd.MM.yyyy").parse(fromDateSimple);
                        if (billDate.getTime() < fromDate.getTime() && !localPDFTest) {
                           Logger.debug(
                              "billDateText="
                                 + billDay
                                 + "."
                                 + billMonth
                                 + "."
                                 + billYear
                                 + "("
                                 + billDateText
                                 + ");fromDateSimple="
                                 + fromDateSimple
                                 + " --- billdate '"
                                 + billDate.getTime()
                                 + "' soll nun kleiner sein als fromDate: '"
                                 + fromDate.getTime()
                           );
                           Logger.info(
                              "[WebSync:Santander] Rechnung ("
                                 + billLinks.get(billRound)
                                 + " vom billDateText="
                                 + billDay
                                 + "."
                                 + billMonth
                                 + "."
                                 + billYear
                                 + "("
                                 + billDateText
                                 + ")) liegt außerhalb des Abrufdatum ... daher kein weiterer Abruf mehr"
                           );
                           haveNextPDFs = false;
                           haveNextSite = false;
                           break;
                        }

                        // Fork 1.0.20: Auch die jüngste Abrechnung lesen. Das Original ließ sie aus, wenn sie jünger war als der älteste Umsatz
                        // der Kartenseite; dann fehlten alle Umsätze davor (Issue #21)
                     }

                     boolean downloadedFileIsFalse = false;
                     int downloadCount = 1;

                     do {
                        if (!localPDFTest) {
                           try {
                              SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                              SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
                              kartenseite.ladeAbrechnung(billLinks.get(billRound)); // Fork 1.0.19
                              SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                              SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
                           } catch (Exception error) {
                              isSelfException = true;
                              throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                           }

                           Logger.debug("[WebSync:Santander] " + getLogMethod + "Warte auf die Fertigstellung des Downloads einer Abrechnung ...");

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
                                    kartenseite.ladeAbrechnung(billLinks.get(billRound)); // Fork 1.0.19
                                    SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
                                    SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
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

                        Logger.debug("[WebSync:Santander] " + getLogMethod + "downloaded file: " + downloadedBill.getAbsolutePath());
                        fileType = downloadedBill.getName().substring(downloadedBill.getAbsolutePath().lastIndexOf("\\.") + 1).toUpperCase();
                        if (!fileType.toLowerCase().equals("txt")
                           && !fileType.toLowerCase().equals("htm")
                           && !fileType.toLowerCase().equals("html")
                           && !fileType.toLowerCase().equals("asp")
                           && !fileType.toLowerCase().equals("js")) {
                           downloadedFileIsFalse = false;
                        } else {
                           Logger.warn(
                              "[WebSync:Santander] "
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
                     offeneDatei = localPDFTest ? null : downloadedBill; // Fork 1.0.19
                     PDDocument pdf = Loader.loadPDF(downloadedBill);
                     // Fork 1.0.19: siehe oben
                     offeneAbrechnung = pdf;
                     umsaetzeDavor = pdfsTransData;
                     anzahlDavor = transCount;
                     Logger.debug("[WebSync:Santander] " + getLogMethod + "[PDDocument.load FILE]: " + pdf);
                     // Fork 1.0.20: Text der PDF lesen statt fester Zeichenfolgen im Rohtext (Issue #21)
                     List<Kartenabrechnung.Umsatz> gelesen = Kartenabrechnung.lies(pdf, billLinks.get(billRound).datum());
                     // Fork 1.0.24: gespeicherte Umsätze bleiben mit Kennzeichen in der Liste, sonst stimmen die Zwischensalden der älteren nicht (Issue #21)
                     List<String> neue = Kartenabrechnung.alsZeilen(Kartenabrechnung.ohneKartenseite(gelesen, aufKartenseite), nochGespeichert);
                     long bekannte = neue.stream().filter(zeile -> zeile.contains(Kartenabrechnung.GESPEICHERT + "\n")).count();
                     Logger.info(
                        "[WebSync:Santander] " + nextBillToReadAsText + ": " + gelesen.size() + " Umsätze, davon " + (neue.size() - bekannte) + " noch nicht vorhanden"
                     );
                     // Fork 1.0.24: neueste zuerst wie auf der Kartenseite, sonst stimmen Reihenfolge und Zwischensalden nicht (Issue #21)
                     pdfsTransData = pdfsTransData + String.join("", neue);
                     transCount += neue.size();

                     pdf.close();
                     offeneAbrechnung = null; // Fork 1.0.19
                     if (!localPDFTest) {
                        FileUtils.copyFileToDirectory(downloadedBill, new File(SysUtils.SUPPORT_TEMP_PATH));
                        Logger.debug("[WebSync:Santander] " + getLogMethod + "deleting downloaded pdf-bill file ...");
                        FileSysUtils.forceDeleteTarget(downloadedBill);
                     }

                     if (localPDFTest) {
                        break;
                     }

                     if (billRound < billLinks.size() - 1 && !localPDFTest) {
                        billRound++;
                     } else {
                        haveNextPDFs = false; // Fork 1.0.19: Die neue Postbox zeigt alle Abrechnungen auf einer Seite
                     }
                  }
               } while (haveNextSite);
            } catch (IOException ioerror) {
               Logger.warn(
                  "[WebSync:Santander] "
                     + getLogMethod
                     + nextBillToReadAsText
                     + " konnte nicht gelesen werden! Bitte im Onlinebanking den Zugriff prüfen (IOException: Error: End-of-File)! Der PDF-Abruf wird daher hier beendet!"
               );
               WebProgressMonitor.log(
                  "Fehler-Warnung!: "
                     + nextBillToReadAsText
                     + " konnte nicht gelesen werden! Bitte im Onlinebanking den Zugriff prüfen (IOException: Error: End-of-File)! Der PDF-Abruf wird daher hier beendet!"
               );
            } catch (Exception andersAufgebaut) {
               if (offeneAbrechnung == null) {
                  throw andersAufgebaut;
               }

               // Fork 1.0.19: Umsätze der Kartenseite trotzdem übernehmen; den Aufbau der PDF ohne persönliche Daten ins Log (Issue #21)
               isSelfException = false;
               pdfsTransData = umsaetzeDavor;
               transCount = anzahlDavor;
               Logger.warn(
                  "[WebSync:Santander] "
                     + nextBillToReadAsText
                     + " nicht gelesen ("
                     + andersAufgebaut.getMessage() // Fork 1.0.20: enthält keine persönlichen Daten, siehe Kartenabrechnung.lies
                     + "), Kartenseite reicht bis "
                     + lastTransDateString
                     + ", Aufbau der PDF: "
                     + Kartenabrechnung.aufbau(offeneAbrechnung)
               );
               WebProgressMonitor.log(
                  "Warnung: Die "
                     + nextBillToReadAsText
                     + " ist anders aufgebaut als erwartet und wurde nicht gelesen. Ihre Umsätze und die aller älteren Abrechnungen fehlen,"
                     + " neuere Umsätze werden übernommen. Bitte schicken Sie den Entwicklern den Diagnose-Bericht (Menü Mashup): Er beschreibt den"
                     + " Aufbau der PDF ohne Namen, Nummern und Beträge."
               );
            } finally {
               Kartenabrechnung.raeumeAuf(offeneAbrechnung, offeneDatei); // Fork 1.0.19
            }
         }

         apiTransData = transDataHeader + TextUmwandlung.unescapeHtml4(apiTransData);
         csvTransData = TextUmwandlung.unescapeHtml4(csvTransData);
         pdfsTransData = TextUmwandlung.unescapeHtml4(pdfsTransData);
         if (localPDFTest) {
            transactionsData = pdfsTransData;
         } else {
            transactionsData = "Automatisch generierter Kontoauszug für ein Konto der Santander Consumer Bank AG\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nZeitraum:;"
               + fromDateSimple
               + " bis "
               + toDateSimple
               + "\nAnzahl der Transaktionen:;"
               + transCount
               + "\nKontostand:;"
               + amount
               + "\n\n";
            if (isCreditcard) {
               transactionsData = transactionsData + apiTransData + "\n\n\n" + pdfsTransData;
            } else {
               // Fork 1.0.19: verständliche Meldung, falls die Bank die Spalten geändert hat
               try {
                  transactionsData = transactionsData + NeueKontoseite.abKopfzeile(csvTransData);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage(), error);
               }
            }
         }

         WebProgressMonitor.setPercentComplete(65);
         Logger.trace(
            "[WebSync:Santander] "
               + getLogMethod
               + "TransData: \n\n====================== BEGIN DATA ======================\n"
               + transactionsData
               + "\n======================= END DATA =======================\n"
         );
         if (!transactionsData.contains("<html") && !transactionsData.contains("<head")) {
            String[] dataResponse = new String[]{transactionsData, Double.toString(amount)};
            String[][] dataResponseMatrixArray = null;
            dataResponseMatrixArray = StringCharUtils.data2matrixArray(transactionsData.replace("\"", ""), '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < dataResponseMatrixArray.length; i++) {
               if (dataResponseMatrixArray[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(dataResponseMatrixArray[i][0])) {
                  Logger.trace(
                     "[WebSync:Santander] "
                        + getLogMethod
                        + "matrixArrayData: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] checkColumn = dataResponseMatrixArray[i][0].trim().split("\\.");
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                     Logger.trace(
                        "[WebSync:Santander] dataResponseMatrixArray[" + i + "]: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace("[WebSync:Santander] " + getLogMethod + e.toString());
                     continue;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = dataResponseMatrixArray[i][0].trim().substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10))
                        );
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     String[] arrayvaluta = dataResponseMatrixArray[i][1].trim().substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(
                              Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                           )
                        );
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(dataResponseMatrixArray[i][2]));
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     double saldo = Double.NaN;

                     try {
                        saldo = Double.parseDouble(StringCharUtils.parseAndFormatAmount(dataResponseMatrixArray[i][3]));
                     } catch (NumberFormatException noSaldo) {
                        saldo = 0.0;
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(saldo);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     String originalPurpText = dataResponseMatrixArray[i][4];
                     String shrinkedPurpText = StringCharUtils.shrinkString(originalPurpText)
                        .replace(" IBAN ", " IBAN+")
                        .replace(" BIC ", " BIC+")
                        .replace("SVWZ +", "SVWZ+")
                        .replace("SVWZ+ ", "SVWZ+")
                        .replace("EREF +", "EREF+")
                        .replace("EREF+ ", "EREF+")
                        .replace("KREF +", "KREF+")
                        .replace("KREF+ ", "KREF+")
                        .replace("CREF +", "KREF+")
                        .replace("CREF+ ", "KREF+")
                        .replace("MREF +", "MREF+")
                        .replace("MREF+ ", "MREF+")
                        .replace("CRED+ ", "CRED+")
                        .replace("CRED +", "CRED+");
                     String umsatzart = "";
                     if (isCreditcard) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(dataResponseMatrixArray[i][8]));
                     } else {
                        if (shrinkedPurpText.startsWith("ÜBERWEISUNG")) {
                           umsatzart = "ÜBERWEISUNG";
                        } else if (shrinkedPurpText.startsWith("ECHTZEIT-ÜBERWEISUNG")) {
                           umsatzart = "ECHTZEIT-ÜBERWEISUNG";
                        } else if (shrinkedPurpText.startsWith("TERMIN-ÜBERWEISUNG")) {
                           umsatzart = "TERMIN-ÜBERWEISUNG";
                        } else if (shrinkedPurpText.startsWith("TERMINÜBERWEISUNG")) {
                           umsatzart = "TERMINÜBERWEISUNG";
                        } else if (shrinkedPurpText.startsWith("ECHTZEIT-ÜBERWEISUNG")) {
                           umsatzart = "ECHTZEIT-ÜBERWEISUNG";
                        } else if (shrinkedPurpText.startsWith("SEPA-LASTSCHRIFT")) {
                           umsatzart = "SEPA-LASTSCHRIFT";
                        } else if (shrinkedPurpText.startsWith("LASTSCHRIFT")) {
                           umsatzart = "LASTSCHRIFT";
                        } else if (shrinkedPurpText.startsWith("DAUERAUFTRAG")) {
                           umsatzart = "DAUERAUFTRAG";
                        } else if (shrinkedPurpText.startsWith("SEPA-DAUERAUFTRAG")) {
                           umsatzart = "SEPA-DAUERAUFTRAG";
                        } else if (shrinkedPurpText.contains("Zins")) {
                           umsatzart = "Zinszahlung";
                        } else if (shrinkedPurpText.contains("zinsen")) {
                           umsatzart = "Zinszahlung";
                        } else if (shrinkedPurpText.contains("BONUS")) {
                           umsatzart = "Bonuszahlung";
                        } else if (!String.valueOf(betrag).contains("-")) {
                           umsatzart = "Zahlung / Überweisung";
                        } else {
                           umsatzart = "Abrechnung";
                        }

                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(umsatzart);
                     }

                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(shrinkedPurpText)) {
                        String finalPurpText = shrinkedPurpText;
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(finalPurpText.replaceAll("\\<.*?\\>", "")).trim());
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     String transactionid = "";
                     String gegenkontoName = "";
                     String gegenkontoNummer = "";
                     String gegenkontoBLZ = "";
                     String gegenkontoIBAN = "";
                     String gegenkontoBIC = "";
                     if (shrinkedPurpText.contains("ÜBERWEISUNG AN ")
                        || shrinkedPurpText.contains("ÜBERWEISUNG VON ")
                        || shrinkedPurpText.contains("LASTSCHRIFT VON ")
                        || shrinkedPurpText.contains("LASTSCHRIFT AN ")
                        || shrinkedPurpText.contains("DAUERAUFTRAG VON ")
                        || shrinkedPurpText.contains("DAUERAUFTRAG AN ")) {
                        int gegenkontoNameIDXstart = 0;
                        if (shrinkedPurpText.contains("ÜBERWEISUNG ")) {
                           gegenkontoNameIDXstart = shrinkedPurpText.indexOf("ÜBERWEISUNG ") + 12;
                        } else if (shrinkedPurpText.contains("LASTSCHRIFT ")) {
                           gegenkontoNameIDXstart = shrinkedPurpText.indexOf("LASTSCHRIFT ") + 12;
                        } else if (shrinkedPurpText.contains("DAUERAUFTRAG ")) {
                           gegenkontoNameIDXstart = shrinkedPurpText.indexOf("DAUERAUFTRAG ") + 13;
                        }

                        gegenkontoNameIDXstart = shrinkedPurpText.indexOf(" ", gegenkontoNameIDXstart) + 1;
                        if (shrinkedPurpText.contains(" IBAN+")) {
                           gegenkontoName = StringCharUtils.shrinkString(shrinkedPurpText.substring(gegenkontoNameIDXstart, shrinkedPurpText.indexOf(" IBAN+")));
                        } else {
                           gegenkontoName = StringCharUtils.shrinkString(shrinkedPurpText.substring(gegenkontoNameIDXstart));
                        }

                        if (gegenkontoName.lastIndexOf(" ") == gegenkontoName.length() - 19) {
                           transactionid = StringCharUtils.shrinkString(gegenkontoName.substring(gegenkontoName.lastIndexOf(" ") + 1));
                           gegenkontoName = StringCharUtils.shrinkString(gegenkontoName.substring(0, gegenkontoName.lastIndexOf(" ")));
                        }
                     }

                     if (shrinkedPurpText.contains(" IBAN+")) {
                        gegenkontoIBAN = StringCharUtils.shrinkString(
                           StringCharUtils.getSubString(
                                 shrinkedPurpText,
                                 shrinkedPurpText.indexOf(" IBAN+") + 6,
                                 shrinkedPurpText.indexOf(" ", shrinkedPurpText.indexOf(" IBAN+") + 6)
                              )
                              .replace(" ", "")
                        );
                        // Fork 1.0.8: iban-commons statt OBanToo (Issue #14)
                        Iban ibanObject = null;

                        try {
                           ibanObject = Iban.of(gegenkontoIBAN);
                        } catch (InvalidIbanException error) {
                           gegenkontoNummer = gegenkontoIBAN;
                           Logger.info("[WebSync:Santander] " + getLogMethod + "new IBAN error (set iban as useraccount-nr): " + error.getMessage());
                        }

                        if (ibanObject != null) {
                           if (!IbanTeile.hatBankUndKonto(ibanObject)) {
                              Logger.info("[WebSync:Santander] length of bank identifier unknown for this country, set iban as useraccount-nr");
                              gegenkontoNummer = gegenkontoIBAN;
                           } else {
                              gegenkontoNummer = IbanTeile.konto(ibanObject);
                              Logger.trace("[WebSync:Santander] " + getLogMethod + "Kontonummer aus IBAN: " + gegenkontoNummer);
                              gegenkontoBLZ = IbanTeile.blz(ibanObject);
                              Logger.trace("[WebSync:Santander] " + getLogMethod + "BLZ aus IBAN: " + gegenkontoBLZ);
                           }
                        }
                     }

                     if (shrinkedPurpText.contains(" BIC+")) {
                        gegenkontoBIC = StringCharUtils.getSubString(
                           shrinkedPurpText, shrinkedPurpText.indexOf(" BIC+") + 5, shrinkedPurpText.indexOf(" ", shrinkedPurpText.indexOf(" BIC+") + 5)
                        );
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoIBAN);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoBIC);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoName);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoNummer);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(gegenkontoBLZ);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     if (isCreditcard && !StringCharUtils.isNullOrEmptyOrNothing(dataResponseMatrixArray[i][6]) && !dataResponseMatrixArray[i][6].equals("EUR")
                        )
                      {
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              "Ursprünglicher Betrag: "
                                 + dataResponseMatrixArray[i][5].trim()
                                 + "\nUrsprüngliche Währung: "
                                 + dataResponseMatrixArray[i][6].trim()
                                 + "\nWechselkurs: "
                                 + dataResponseMatrixArray[i][7].trim()
                           );
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     String krefText = "";
                     if (shrinkedPurpText.contains("KREF+")) {
                        krefText = StringCharUtils.shrinkString(
                           StringCharUtils.getSubString(
                              shrinkedPurpText, shrinkedPurpText.indexOf("KREF+") + 5, shrinkedPurpText.indexOf(" ", shrinkedPurpText.indexOf("KREF+") + 5)
                           )
                        );
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(krefText);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     String erefText = "";
                     if (shrinkedPurpText.contains("EREF+")) {
                        erefText = StringCharUtils.shrinkString(
                           StringCharUtils.getSubString(
                              shrinkedPurpText, shrinkedPurpText.indexOf("EREF+") + 5, shrinkedPurpText.indexOf(" ", shrinkedPurpText.indexOf("EREF+") + 5)
                           )
                        );
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(erefText);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     String mrefText = "";
                     if (shrinkedPurpText.contains("MREF+")) {
                        mrefText = StringCharUtils.shrinkString(
                           StringCharUtils.getSubString(
                              shrinkedPurpText, shrinkedPurpText.indexOf("MREF+") + 5, shrinkedPurpText.indexOf(" ", shrinkedPurpText.indexOf("MREF+") + 5)
                           )
                        );
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(mrefText);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(transactionid);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:Santander] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     // Fork 1.0.24: DataWorker speichert markierte Umsätze nicht, rechnet sie aber in die Zwischensalden ein (Issue #21)
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(isCreditcard && dataResponseMatrixArray[i].length > 9 && Kartenabrechnung.GESPEICHERT.equals(";" + dataResponseMatrixArray[i][9]));
                     Logger.trace(
                        "[WebSync:Santander] "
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

            ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
               transactionDataList, false, "needTransDateAndOrValutaFusion"
            );
            ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
               "Santander", iban, amount, availableAmount, 0.0, fromDateSimple, toDateSimple, ""
            );
            sortetBankArrayListAndData.addAll(sortetTransactionDataList);
            return sortetBankArrayListAndData;
         } else {
            throw new Exception("Kontoauszug abholen fehlgeschlagen! Beinhaltet falsche Daten. Bitte neu versuchen.");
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
