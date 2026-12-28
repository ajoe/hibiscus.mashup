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
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.text.SimpleDateFormat;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

// Fork 1.0.23: C24 Bank mit QR-Code Login, basiert auf C24-Plugin von cinatic (Playwright zu Selenium umgeschrieben)
public class WebPull {
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      boolean isSelfException = false;
      Logger.trace("[WebSync:C24] " + getLogMethod + "fromDateSimple: " + fromDateSimple);
      Logger.trace("[WebSync:C24] " + getLogMethod + "toDateSimple: " + toDateSimple);

      // Datum parsen und formatieren
      SimpleDateFormat sdf = new SimpleDateFormat("dd.MM.yyyy");
      Date dateFrom = sdf.parse(fromDateSimple);
      SimpleDateFormat edf = new SimpleDateFormat("yyyy-MM-dd");
      fromDateSimple = edf.format(dateFrom);
      toDateSimple = edf.format(System.currentTimeMillis());

      try {
         // Navigiere zur Konto-Detailseite
         Logger.info("[WebSync:C24] " + getLogMethod + "Navigiere zur Konto-Detailseite...");
         WebProgressMonitor.log("Rufe Konto-Details auf...");

         try {
            // Warte auf die Kontenübersicht
            wait10.until(ExpectedConditions.presenceOfElementLocated(
               By.xpath("//a[contains(@href,'/detail')] | //div[contains(@class,'card') and contains(.,'Konto')]")
            ));

            // Finde den Link zur Konto-Detailseite
            String accountNumber = kontonummer != null && !kontonummer.isBlank() ? kontonummer.trim() : null;
            WebElement targetLink = null;

            if (accountNumber != null && !accountNumber.isEmpty()) {
               try {
                  targetLink = seleniumWebDriver.findElement(
                     By.xpath("//a[contains(@href,'/konto/intern/" + accountNumber + "/detail')]")
                  );
               } catch (NoSuchElementException notFound) {
                  // Fallback: Nimm die erste Konten-Karte
               }
            }

            if (targetLink == null) {
               // Fork 1.0.23: Kein Fallback auf erstes Konto - stattdessen Fehler werfen
               isSelfException = true;
               throw new Exception("Das angegebene Konto (" + (accountNumber != null ? accountNumber : "unbekannt") + ") wurde nicht gefunden. Bitte prüfen Sie die Kontonummer. " + EntwicklerHinweis.TEXT);
            }

            if (targetLink != null) {
               Logger.info("[WebSync:C24] " + getLogMethod + "Öffne Konto-Detailseite per Klick...");
               ((JavascriptExecutor) seleniumWebDriver).executeScript("arguments[0].click();", targetLink);

               // Warte auf die Detailseite
               try {
                  wait10.until(ExpectedConditions.urlContains("/detail"));
               } catch (TimeoutException timeout) {
                  // Zweiter Klickversuch
                  try {
                     WebElement card = seleniumWebDriver.findElement(
                        By.xpath("//div[contains(@class,'card') and contains(.,'Konto')]")
                     );
                     ((JavascriptExecutor) seleniumWebDriver).executeScript("arguments[0].click();", card);
                     wait10.until(ExpectedConditions.urlContains("/detail"));
                  } catch (Exception error2) {
                     isSelfException = true;
                     throw new Exception("Konto-Detailseite konnte nicht geladen werden: " + error2.getMessage());
                  }
               }

               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.info("[WebSync:C24] " + getLogMethod + "C24 Detailseite geladen (" + seleniumWebDriver.getCurrentUrl() + ")");
            }
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler beim Navigieren zur Detailseite: " + error.getMessage());
         }

         // Extrahiere Saldo
         Double domSaldo = extractSaldoFromPage(seleniumWebDriver);
         Logger.info("[WebSync:C24] " + getLogMethod + "Saldo aus DOM extrahiert: " + domSaldo);

         // Extrahiere Transaktionen
         ArrayList transactions = extractTransactionsFromPage(seleniumWebDriver, kontonummer, domSaldo);
         Logger.info("[WebSync:C24] " + getLogMethod + "Transaktionen aus DOM extrahiert: " + transactions.size());

         // Erstelle vollständige Struktur mit Header für DataWorker
         if (domSaldo == null) {
            isSelfException = true;
            throw new Exception("Saldo konnte nicht gelesen werden. Bitte prüfen Sie, ob Sie sich erfolgreich eingeloggt haben. " + EntwicklerHinweis.TEXT);
         }

         ArrayList result = StatementWorker.createBankArrayListHeader(
            InstitutOptions.SHORT_NAME,
            kontonummer,
            domSaldo,
            domSaldo,
            0.0,
            fromDateSimple,
            toDateSimple,
            "C24 Bank - QR-Code Login"
         );

         // Füge Transaktionen hinzu
         result.addAll(transactions);

         return result;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:C24] " + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   private static Double extractSaldoFromPage(WebDriver seleniumWebDriver) {
      try {
         // Versuche erstes: Suche nach Saldo-Element
         try {
            WebElement saldoEl = seleniumWebDriver.findElement(
               By.xpath("//div[contains(@class,'card-body') and contains(@class,'font-size-lg')]//div[contains(@class,'col-5')]//span")
            );
            String saldoText = saldoEl.getText();
            Double parsed = parseGermanAmount(saldoText);
            if (parsed != null) {
               return parsed;
            }
         } catch (NoSuchElementException notFound) {
            // Fallback: Suche im Body-Text
         }

         // Fallback: Suche im Body-Text nach Betrag vor "Transaktionen"
         String bodyText = seleniumWebDriver.findElement(By.xpath("//main | //body")).getText().replace('\u00A0', ' ');
         int txIdx = bodyText.indexOf("Transaktionen");
         String headerText = txIdx > 0 ? bodyText.substring(0, txIdx) : bodyText;

         Pattern pattern = Pattern.compile("(-?\\d{1,3}(?:\\.\\d{3})*,\\d{2})\\s*€");
         Matcher matcher = pattern.matcher(headerText);
         if (matcher.find()) {
            String normalized = matcher.group(1).replace(".", "").replace(",", ".");
            return Double.parseDouble(normalized);
         }
      } catch (Exception e) {
         Logger.warn("[WebSync:C24] Fehler beim Auslesen des Saldos aus dem DOM: " + e.getMessage());
      }
      // Fork 1.0.23: Saldo konnte nicht gelesen werden - null zurückgeben, damit getTransData einen Fehler wirft
      return null;
   }

   private static ArrayList extractTransactionsFromPage(WebDriver seleniumWebDriver, String kontonummer, Double startSaldo) throws Exception {
      ArrayList result = new ArrayList();
      try {
         // Warte auf Transaktionsliste
         try {
            new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10))
               .until(ExpectedConditions.presenceOfElementLocated(By.xpath("//app-transaction-list")));
         } catch (TimeoutException timeout) {
            // Fork 1.0.23: Fehler werfen statt nur zu warnen - Import soll fehlschlagen
            throw new Exception("Transaktionsliste nicht gefunden. Bitte prüfen Sie die Bankseite. " + EntwicklerHinweis.TEXT);
         }

         // Infinite Scroll: Lade weitere Transaktionen
         int maxRounds = 30;
         int prevCount = seleniumWebDriver.findElements(By.xpath("//app-transaction-list//div[contains(@class,'transaction-link')]")).size();

         for (int round = 0; round < maxRounds; round++) {
            try {
               WebElement anchor = seleniumWebDriver.findElement(By.xpath("//app-infinite-loading-anchor"));
               ((JavascriptExecutor) seleniumWebDriver).executeScript("arguments[0].scrollIntoView({behavior: 'smooth', block: 'center'});", anchor);
               // Fork 1.0.22: Statt Thread.sleep WebDriverWait verwenden
               final int prevCountFinal = prevCount;
               new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1)).until(driver -> {
                  int count = driver.findElements(By.xpath("//app-transaction-list//div[contains(@class,'transaction-link')]")).size();
                  return count > prevCountFinal;
               });
               int newCount = seleniumWebDriver.findElements(By.xpath("//app-transaction-list//div[contains(@class,'transaction-link')]")).size();
               if (newCount <= prevCount) {
                  break;
               }
               prevCount = newCount;
            } catch (NoSuchElementException noAnchor) {
               break;
            } catch (Exception e) {
               Logger.debug("[WebSync:C24] Fehler beim Infinite Scroll: " + e.getMessage());
               break;
            }
         }

         // Extrahiere Transaktionen via JavaScript (wie im C24 Plugin)
         String jsonStr = (String) ((JavascriptExecutor) seleniumWebDriver).executeScript(
            "const list = [];" +
            "const groups = document.querySelectorAll('app-transaction-list div.d-flex.flex-column');" +
            "for (const g of groups) {" +
            "  const dateEl = g.querySelector(':scope > div.small.text-black-50');" +
            "  if (!dateEl) continue;" +
            "  const dateText = dateEl.innerText.trim();" +
            "  const links = g.querySelectorAll(':scope > div.transaction-link');" +
            "  for (const row of links) {" +
            "    const nameEl = row.querySelector('div.ml-3 > span');" +
            "    const catEl = row.querySelector('div.ml-3 .badge');" +
            "    const amtEl = row.querySelector('div.ml-auto span');" +
            "    const hrefEl = row.querySelector('a.stretched-link');" +
            "    const href = hrefEl ? (hrefEl.getAttribute('href') || '') : '';" +
            "    list.push({" +
            "      date: dateText," +
            "      name: nameEl ? nameEl.innerText.trim() : ''," +
            "      category: catEl ? catEl.innerText.trim() : ''," +
            "      amount: amtEl ? amtEl.innerText.trim() : ''," +
            "      href: href" +
            "    });" +
            "  }" +
            "}" +
            "return JSON.stringify(list);"
         );

         JSONArray items = new JSONArray(jsonStr);
         LocalDate previousDate = null;
         Double arbeitsSaldo = startSaldo;

         for (int i = 0; i < items.length(); i++) {
            JSONObject item = items.getJSONObject(i);
            LocalDate parsedDate = parseGermanC24Date(item.optString("date"), previousDate);
            if (parsedDate == null) {
               continue;
            }
            previousDate = parsedDate;
            Date datum = Date.from(parsedDate.atStartOfDay(ZoneId.systemDefault()).toInstant());

            Double betrag = parseGermanAmount(item.optString("amount"));
            if (betrag == null) {
               continue;
            }

            String href = item.optString("href", "");
            String txId = href.contains("/") ? href.substring(href.lastIndexOf('/') + 1) : null;
            String name = item.optString("name", "");
            String category = item.optString("category", "");

            // Erstelle Transaktions-ArrayList im Format für DataWorker (20 Elemente, Index 0-19)
            // Format: [0]Buchungsdatum, [1]Valuta, [2]Betrag, [3]Saldo, [4]Währung, [5]Umsatzart,
            // [6]Verwendungszweck, [7]IBAN, [8]BIC, [9]Gegenkonto-Name, [10]Gegenkonto-Nr, [11]Gegenkonto-BLZ,
            // [12]Kommentar, [13]Primanota, [14]Kundenreferenz, [15]EndToEnd, [16]Mandatsreferenz,
            // [17]TransactionId, [18]Zeilennummer, [19]Boolean-Marker
            ArrayList transaction = new ArrayList();
            transaction.add(datum); // [0] Buchungsdatum
            transaction.add(datum); // [1] Valuta-Datum
            transaction.add(betrag); // [2] Betrag
            transaction.add(arbeitsSaldo != null ? arbeitsSaldo : 0.0); // [3] Saldo
            transaction.add("EUR"); // [4] Währung
            transaction.add(category.isEmpty() ? name : category); // [5] Umsatzart
            transaction.add(name); // [6] Verwendungszweck
            transaction.add(""); // [7] IBAN
            transaction.add(""); // [8] BIC
            transaction.add(name); // [9] Gegenkonto-Name
            transaction.add(""); // [10] Gegenkonto-Nummer
            transaction.add(""); // [11] Gegenkonto-BLZ
            transaction.add(""); // [12] Kommentar
            transaction.add(""); // [13] Primanotakennzeichen
            transaction.add(""); // [14] Kundenreferenz
            transaction.add(""); // [15] End to End-Referenz
            transaction.add(""); // [16] Mandatsreferenz
            transaction.add(txId != null ? txId : ""); // [17] Transaktions-ID (für Duplikat-Erkennung)
            transaction.add(i + 1); // [18] Zeilennummer-Auszug (Integer)
            transaction.add(Boolean.FALSE); // [19] Boolean-Marker

            result.add(transaction);

            // Berechne laufenden Saldo (C24 zeigt Transaktionen newest-first)
            if (arbeitsSaldo != null) {
               arbeitsSaldo = Math.round((arbeitsSaldo - betrag) * 100.0) / 100.0;
            }
         }

         return result;
      } catch (Exception e) {
         // Fork 1.0.23: Fehler werfen statt nur zu warnen - Import soll fehlschlagen
         throw new Exception("Fehler beim Auslesen der Transaktionen: " + e.getMessage());
      }
   }

   private static LocalDate parseGermanC24Date(String raw, LocalDate previousDate) {
      if (raw == null || raw.isBlank()) {
         return null;
      }
      String cleaned = raw.trim();
      try {
         // Format mit Jahr, z.B. "29. November 2025"
         DateTimeFormatter withYear = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN);
         return LocalDate.parse(cleaned, withYear);
      } catch (Exception ignored) {
      }

      try {
         // Format ohne Jahr, z.B. "29. November"
         int year = previousDate != null ? previousDate.getYear() : LocalDate.now().getYear();
         LocalDate candidate = LocalDate.parse(cleaned + " " + year, DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN));
         if (previousDate != null && candidate.isAfter(previousDate)) {
            candidate = candidate.minusYears(1);
         } else if (previousDate == null && candidate.isAfter(LocalDate.now().plusDays(1))) {
            candidate = candidate.minusYears(1);
         }
         return candidate;
      } catch (Exception e) {
         Logger.debug("[WebSync:C24] Konnte Datum nicht parsen: " + raw);
         return null;
      }
   }

   private static Double parseGermanAmount(String raw) {
      if (raw == null || raw.isBlank()) {
         return null;
      }
      String cleaned = raw.replace("\u00A0", "")
         .replace("€", "")
         .replaceAll("\\s+", "")
         .replace(".", "")
         .replace(",", ".");
      try {
         return Double.parseDouble(cleaned);
      } catch (NumberFormatException e) {
         return null;
      }
   }
}
