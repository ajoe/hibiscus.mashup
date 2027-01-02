/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: wandelt die Umsätze von Revolut Business für Hibiscus um. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Was nicht eindeutig lesbar ist, bricht den Abruf ab, statt falsche oder unvollständige Daten zu übernehmen. */
public final class Umsatzdaten {
   /** So lange kann eine Kartenzahlung offen sein. Revolut sucht nach dem Tag der Zahlung, nicht nach dem der Buchung. */
   private static final long TAGE_BIS_ZUR_BUCHUNG = 31L;
   private static final Pattern GEGENKONTO = Pattern.compile("(?i)(?:(?:payment|money added|transfer|top-?up) )?(?:from|to) (.+)");
   private static final Map<String, String> ARTEN = Map.ofEntries(
      Map.entry("atm", "Bargeldauszahlung"),
      Map.entry("card_payment", "Kartenzahlung"),
      Map.entry("card_refund", "Kartenerstattung"),
      Map.entry("card_chargeback", "Rückbuchung Karte"),
      Map.entry("card_credit", "Kartengutschrift"),
      Map.entry("charge", "Belastung"),
      Map.entry("charge_refund", "Erstattung Belastung"),
      Map.entry("exchange", "Währungstausch"),
      Map.entry("transfer", "Überweisung"),
      Map.entry("loan", "Kredit"),
      Map.entry("fee", "Gebühr"),
      Map.entry("refund", "Erstattung"),
      Map.entry("topup", "Geldeingang"),
      Map.entry("topup_return", "Rückgabe Geldeingang"),
      Map.entry("tax", "Steuer"),
      Map.entry("tax_refund", "Steuererstattung"),
      Map.entry("rev_payment", "Revolut-Zahlung")
   );

   private Umsatzdaten() {
   }

   /** @param zwischensaldo Kontostand nach der Buchung oder {@code null}, wenn Revolut keinen nennt */
   record Buchung(
      Instant zeit, BigDecimal betrag, BigDecimal gebuehr, BigDecimal zwischensaldo, String art, String zweck, String gegenkonto, String kommentar, String kennung
   ) {
      LocalDate tag() {
         return this.zeit.atZone(ZoneId.systemDefault()).toLocalDate();
      }
   }

   /**
    * @param von ältester Buchungstag oder {@code null} für alle Umsätze seit Eröffnung des Kontos
    * @return Kontoauszug im Aufbau von {@link StatementWorker#createBankArrayListHeader}
    */
   public static ArrayList<Object> kontoauszug(ApiAbruf api, Kontodaten konto, String kontonummer, LocalDate von) throws Exception {
      Instant anfang = von == null ? konto.eroeffnet() : von.minusDays(TAGE_BIS_ZUR_BUCHUNG).atStartOfDay(ZoneId.systemDefault()).toInstant();
      List<JSONObject> antwort = api.umsaetze(konto.id(), anfang.isBefore(konto.eroeffnet()) ? konto.eroeffnet() : anfang, Instant.now());
      List<Buchung> buchungen = gebuchte(antwort, konto.id());
      if (istGebuehrImBetrag(buchungen)) {
         throw new Exception("Die Gebühren von Revolut passen nicht zu den Zwischensalden, deshalb wurde nichts übernommen. " + EntwicklerHinweis.TEXT);
      }
      List<Buchung> auswahl = buchungen.stream().filter(b -> von == null || !b.tag().isBefore(von)).toList();
      Logger.info(InstitutOptions.LOGIDENT + "Umsätze gelesen: " + antwort.size() + ", davon gebucht: " + buchungen.size() + ", im Zeitraum: " + auswahl.size());
      return auszug(konto, kontonummer, von, auswahl);
   }

   /** Nur Kontostand, keine Umsätze */
   public static ArrayList<Object> nurSaldo(Kontodaten konto, String kontonummer) throws Exception {
      return auszug(konto, kontonummer, LocalDate.now(), List.of());
   }

   private static ArrayList<Object> auszug(Kontodaten konto, String kontonummer, LocalDate von, List<Buchung> buchungen) throws Exception {
      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(
            InstitutOptions.SHORT_NAME, kontonummer, konto.saldo().doubleValue(), konto.verfuegbar().doubleValue(), 0.0,
            von == null ? "" : Umsatztabelle.DATUM.format(von), Umsatztabelle.DATUM.format(LocalDate.now()), ""
         )
      );
      auszug.addAll(StatementWorker.sortBankArrayList(alsTabelle(buchungen, konto.waehrung()), false, ""));
      return auszug;
   }

   /** @return die gebuchten Umsätze dieses Kontos, neueste zuerst */
   static List<Buchung> gebuchte(List<JSONObject> umsaetze, String konto) throws Exception {
      List<Buchung> buchungen = new ArrayList<>();
      try {
         for (JSONObject umsatz : umsaetze) {
            if (!"completed".equals(umsatz.getString("state"))) {
               continue;
            }
            JSONArray teile = umsatz.getJSONArray("legs");
            for (int i = 0; i < teile.length(); i++) {
               // Umbuchungen zwischen eigenen Konten haben zwei Teile, je Konto einen
               if (konto.equals(teile.getJSONObject(i).getString("account_id"))) {
                  buchungen.add(buchung(umsatz, teile.getJSONObject(i)));
               }
            }
         }
      } catch (JSONException | DateTimeException | NumberFormatException nichtLesbar) {
         throw new Exception("Ein Umsatz von Revolut ist nicht lesbar. " + EntwicklerHinweis.TEXT, nichtLesbar);
      }
      buchungen.sort(Comparator.comparing(Buchung::zeit).reversed());
      return buchungen;
   }

   private static Buchung buchung(JSONObject umsatz, JSONObject teil) {
      String art = umsatz.getString("type");
      String beschreibung = teil.optString("description");
      JSONObject haendler = umsatz.optJSONObject("merchant");
      Matcher gegenkonto = GEGENKONTO.matcher(beschreibung.trim());
      String name = haendler != null ? haendler.optString("name") : gegenkonto.matches() ? gegenkonto.group(1) : "";
      String zweck = Umsatztabelle.text(umsatz.optString("reference"), beschreibung);
      String anzeigeart = ARTEN.getOrDefault(art, art);
      return new Buchung(
         Instant.parse(umsatz.getString("completed_at")),
         Kontodaten.zahl(teil, "amount"),
         teil.isNull("fee") ? BigDecimal.ZERO : Kontodaten.zahl(teil, "fee"),
         teil.isNull("balance") ? null : Kontodaten.zahl(teil, "balance"),
         anzeigeart, zweck.isEmpty() ? anzeigeart : zweck, name, kommentar(umsatz, teil),
         umsatz.getString("id") + "/" + teil.getString("leg_id")
      );
   }

   private static String kommentar(JSONObject umsatz, JSONObject teil) {
      List<String> zeilen = new ArrayList<>();
      String waehrung = teil.optString("bill_currency");
      if (!waehrung.isEmpty() && !waehrung.equals(teil.getString("currency")) && !teil.isNull("bill_amount")) {
         zeilen.add("Originalbetrag: " + String.format(Locale.GERMANY, "%,.2f", Kontodaten.zahl(teil, "bill_amount")) + " " + waehrung);
      }
      JSONObject karte = umsatz.optJSONObject("card");
      if (karte != null && !karte.optString("card_number").isEmpty()) {
         zeilen.add("Karte: " + karte.getString("card_number"));
      }
      return String.join("\n", zeilen);
   }

   /**
    * Ob Gebühren im Betrag schon stecken, sagt die Beschreibung der API nicht. In ihrem Beispiel stecken sie nicht darin. Die Zwischensalden zweier
    * aufeinanderfolgender Buchungen zeigen es für die echten Umsätze.
    *
    * @param buchungen neueste zuerst
    * @return {@code true}, wenn die Zwischensalden überwiegend nur ohne eigene Gebühr aufgehen
    */
   static boolean istGebuehrImBetrag(List<Buchung> buchungen) {
      int imBetrag = 0;
      int extra = 0;
      for (int i = 0; i + 1 < buchungen.size(); i++) {
         Buchung buchung = buchungen.get(i);
         BigDecimal davor = buchungen.get(i + 1).zwischensaldo();
         if (buchung.gebuehr().signum() != 0 && buchung.zwischensaldo() != null && davor != null) {
            BigDecimal rest = buchung.zwischensaldo().subtract(davor).subtract(buchung.betrag());
            imBetrag += rest.signum() == 0 ? 1 : 0;
            extra += rest.compareTo(buchung.gebuehr().negate()) == 0 ? 1 : 0;
         }
      }
      return imBetrag > extra;
   }

   /** Spalten wie in {@code StatementWorker.createBankArrayListHeader}; den Zwischensaldo berechnet {@code DataWorker}. */
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen, String waehrung) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung b : buchungen) {
         if (b.gebuehr().signum() != 0) { // neueste zuerst: die Gebühr folgt auf die Zahlung
            Buchung gebuehr = new Buchung(b.zeit(), b.gebuehr().negate(), BigDecimal.ZERO, null, "Gebühr", "Gebühr: " + b.zweck(), "Revolut", "", b.kennung() + "/fee");
            tabelle.add(zeile(gebuehr, waehrung, tabelle.size() + 1));
         }
         tabelle.add(zeile(b, waehrung, tabelle.size() + 1));
      }
      return tabelle;
   }

   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   private static ArrayList<Object> zeile(Buchung b, String waehrung, int nummer) {
      Date tag = Date.from(b.tag().atStartOfDay(ZoneId.systemDefault()).toInstant());
      ArrayList<Object> zeile = new ArrayList<>(List.of(tag, tag, b.betrag().doubleValue(), 0.0, waehrung, b.art(), b.zweck(), "", "", b.gegenkonto()));
      zeile.addAll(List.of("", "", b.kommentar()));
      zeile.addAll(Collections.nCopies(4, ""));
      zeile.addAll(List.of(b.kennung(), nummer, Boolean.FALSE));
      return zeile;
   }
}
