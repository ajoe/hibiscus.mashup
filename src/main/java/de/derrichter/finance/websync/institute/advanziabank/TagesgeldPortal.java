/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Abruf von Saldo und Umsätzen aus dem neuen Kundenportal des Advanzia-Tagesgelds (mein.advanziakonto.com).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;

/**
 * Neues Kundenportal des Advanzia-Tagesgelds (Fork 1.0.19). Eine eigene Einzelseiten-Anwendung, fast ohne {@code data-testid};
 * erkannt wird sie am Kopf mit dem Kontostand. Saldo und Umsätze kommen aus ihren Schnittstellen; die Umsätze reichen Jahre zurück,
 * Kontoauszüge (PDF) werden deshalb nicht gebraucht. Den Text eines Umsatzes bildet das Portal aus seiner Art, das Plugin ebenso.
 */
final class TagesgeldPortal {
   static final String UEBERSICHT_PATH = "//*[contains(@class,'deposit-account-header')]";

   private static final String DETAILS = "/api/deposit/accounts/details";
   private static final DateTimeFormatter DATUM_LANG = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   /** Wie im Portal (transactionslist.filter.transactiontype). */
   private static final Map<String, String> ARTEN = Map.of("credit", "Einzahlung", "debit", "Auszahlung", "interest", "Zinsertrag", "tax", "Steuer");
   private static final String SONSTIGE = "Sonstige";

   private TagesgeldPortal() {
   }

   /** Ein Umsatz; die Referenz unterscheidet gleiche Buchungen am selben Tag. */
   record Buchung(LocalDate datum, double betrag, String zweck, String referenz) {
   }

   static boolean istAktiv(WebDriver browser) {
      return !browser.findElements(By.xpath(UEBERSICHT_PATH)).isEmpty();
   }

   static ArrayList<Object> getTransData(WebDriver browser, String bankArt, String von, String bis) throws Exception {
      browser.manage().timeouts().scriptTimeout(Duration.ofSeconds(60L));
      KartenUmsaetze.Quelle quelle = NeuesPortal.quelle((JavascriptExecutor) browser);
      double saldo = leseSaldo(quelle);
      WebProgressMonitor.setPercentComplete(30);
      List<Buchung> buchungen = leseBuchungen(quelle, LocalDate.parse(von, DATUM_LANG), LocalDate.parse(bis, DATUM_LANG), meldung -> {
         Logger.info("[WebSync:Advanzia] " + meldung);
         WebProgressMonitor.log(meldung);
      });
      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(WebUtils.getShortName(bankArt), bankArt, saldo, Double.NaN, 0.0, von, bis, "")
      );
      auszug.addAll(StatementWorker.sortBankArrayList(alsTabelle(buchungen), false, "needTransPurpFusion"));
      return auszug;
   }

   static double leseSaldo(KartenUmsaetze.Quelle quelle) throws Exception {
      JSONObject details = new JSONObject(quelle.json(DETAILS));
      if (!details.optString("currencyIso3").equals("EUR")) {
         throw new Exception("Das Tagesgeldkonto wird in '" + details.optString("currencyIso3") + "' geführt; unterstützt wird nur EUR");
      }
      return details.getDouble("currentBalance");
   }

   /** Liest Kalenderjahr für Kalenderjahr (Monate ab 1 in der Adresse) und behält nur Umsätze von {@code von} bis {@code bis}. */
   static List<Buchung> leseBuchungen(KartenUmsaetze.Quelle quelle, LocalDate von, LocalDate bis, Consumer<String> meldung) throws Exception {
      List<Buchung> buchungen = new ArrayList<>();
      for (int jahr = von.getYear(); jahr <= bis.getYear(); jahr++) {
         int erster = jahr == von.getYear() ? von.getMonthValue() : 1;
         int letzter = jahr == bis.getYear() ? bis.getMonthValue() : 12;
         JSONArray liste = new JSONObject(quelle.json("/api/deposit/transactions/" + jahr + "/" + erster + "/" + jahr + "/" + letzter)).getJSONArray("transactions");
         for (int i = 0; i < liste.length(); i++) {
            JSONObject umsatz = liste.getJSONObject(i);
            LocalDate datum = LocalDate.parse(umsatz.getString("transactionDate").substring(0, 10));
            if (datum.isBefore(von) || datum.isAfter(bis)) {
               continue;
            }
            String art = umsatz.optString("type");
            String zweck = ARTEN.get(art);
            if (zweck == null) {
               zweck = SONSTIGE;
               meldung.accept("Unbekannte Buchungsart '" + art + "' als '" + SONSTIGE + "' übernommen");
            }
            buchungen.add(new Buchung(datum, umsatz.getDouble("amount"), zweck, umsatz.optString("referenceNumber")));
         }
      }
      return buchungen;
   }

   /** Umsätze im Tabellenformat von {@link StatementWorker} (Spalten wie in {@link WebPull}); Referenz als Kundenreferenz. */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // Fork 1.0.19: StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         Date datum = Date.from(buchung.datum().atStartOfDay(ZoneId.systemDefault()).toInstant());
         ArrayList<Object> zeile = new ArrayList<>(List.of(datum, datum, buchung.betrag(), 0.0, "EUR", buchung.zweck(), buchung.zweck()));
         zeile.addAll(Collections.nCopies(7, ""));
         zeile.add(buchung.referenz());
         zeile.addAll(Collections.nCopies(3, ""));
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }
}
