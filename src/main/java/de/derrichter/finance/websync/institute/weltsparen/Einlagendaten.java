/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Auswertung einzelner Tages- und Festgelder bei Raisin. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Kontostand und Umsätze einer Anlage aus der Antwort, die ihre Seite bei Raisin lädt. Meldungen nennen nie Beträge oder die Kennung.
 *
 * @param buchungen gebuchte Umsätze, neueste zuerst
 * @param offene    Zahl der Umsätze, die noch nicht gebucht sind; sie fehlen in den Buchungen
 * @param stimmig   ob alle gebuchten Umsätze zusammen den Kontostand ergeben
 */
record Einlagendaten(BigDecimal saldo, BigDecimal verfuegbar, List<Umsatztabelle.Buchung> buchungen, int offene, boolean stimmig) {
   private static final String WAEHRUNG = "EUR";
   private static final Set<String> NICHT_GEBUCHT = Set.of("PENDING", "CANCELLED", "REJECTED", "FAILED");

   /** Bezeichnungen wie auf der Seite von Raisin. */
   private static final Map<String, String> ZUGANG = Map.of(
      "PAY_IN", "Initiale Einzahlung", "TOPUP", "Einzahlung", "RENEWAL_PRINCIPAL_CREDIT", "Initiale Einzahlung", "INTEREST_BOOKING", "Zinsgutschrift",
      "DAILY_INTEREST_ACCRUAL", "Tägliche Zinszahlung"
   );
   private static final Map<String, String> ABGANG = Map.ofEntries(
      Map.entry("PAY_OUT", "Auszahlung"), Map.entry("WITHDRAWAL", "Auszahlung"), Map.entry("PRINCIPAL_PAY_OUT", "Auszahlung Anlagebetrag"),
      Map.entry("PARTIAL_PRINCIPAL_PAY_OUT", "Teilauszahlung"), Map.entry("RENEWAL_PRINCIPAL_DEBIT", "Auszahlung initialer Anlagebetrag"),
      Map.entry("NET_INTEREST_PAY_OUT", "Zinszahlung"), Map.entry("RENEWAL_INTEREST_DEBIT", "Zinsauszahlung"),
      Map.entry("INTERNATIONAL_TAX", "Quellensteuer"), Map.entry("SOURCE_TAX", "Quellensteuer"),
      Map.entry("PENALTY_CHARGE", "Gebühr für vorzeitige Kündigung")
   );
   /** Bei diesen Arten sagt der Name nicht, ob es ein Zugang oder ein Abgang ist. */
   private static final Map<String, String> UNKLAR = Map.of("CANCELLATION", "Widerruf", "PARTIAL_CANCELLATION", "Teilwiderruf", "CORRECTION", "Korrektur");

   /** Ein gebuchter Umsatz; {@code bekannt} ist der spätere Tag aus Wertstellung und Buchung bei Raisin. */
   private record Posten(LocalDate tag, LocalDate bekannt, BigDecimal betrag, String art, String zweck, String nummer) {
      BigDecimal nachArt() {
         return ABGANG.containsKey(art) ? betrag.abs().negate() : betrag;
      }
   }

   Einlagendaten {
      buchungen = List.copyOf(buchungen);
   }

   /**
    * Die Kennung steht in der Adresse der Anlage bei Raisin, z. B. {@code ABC_123_456_789_012}. Hibiscus lässt im Feld „Unterkonto“ keine
    * Unterstriche zu, deshalb fehlen sie dort.
    *
    * @return die Kennung mit Unterstrichen; leer für das Raisin-Konto selbst
    */
   static String kennung(String unterkonto) throws Exception {
      String zeichen = unterkonto == null ? "" : unterkonto.replaceAll("[^\\p{L}\\p{N}]", "").toUpperCase(Locale.ROOT);
      // Bis 1.0.23 spielte das Feld keine Rolle, dort kann also ein beliebiges Wort stehen
      if (zeichen.chars().noneMatch(Character::isDigit)) {
         return "";
      }
      if (!zeichen.matches("[A-Z]{3}[A-Z0-9]{12}")) {
         throw new Exception(
            "Das Unterkonto in den Kontodaten von Hibiscus ist keine Kennung einer Anlage bei Raisin. Sie hat 3 Buchstaben und 12 weitere Zeichen und steht "
               + "in der Adresse der Seite, wenn Sie die Anlage bei Raisin öffnen (hinter „depositId=“). Für das Raisin-Konto selbst bleibt das Feld leer."
         );
      }
      return zeichen.replaceAll("(.{3})(?=.)", "$1_");
   }

   /** @param von nur Umsätze, die seit diesem Tag gebucht oder wertgestellt sind */
   static Einlagendaten lies(String antwort, String kennung, LocalDate von) throws Exception {
      try {
         JSONObject daten = new JSONObject(antwort);
         JSONObject anlage = daten.optJSONObject("deposit", new JSONObject());
         if (!anlage.isNull("id") && !kennung.equals(anlage.getString("id"))) {
            throw new Exception("Raisin hat die Daten einer anderen Anlage geliefert. " + EntwicklerHinweis.TEXT);
         }
         JSONObject konto = daten.optJSONObject("accounting");
         if (konto == null || konto.isNull("balance")) {
            throw new Exception("Raisin nennt für diese Anlage keinen Kontostand. Vielleicht ist sie noch nicht eröffnet. " + EntwicklerHinweis.TEXT);
         }
         BigDecimal saldo = betrag(konto.getJSONObject("balance").getJSONObject("amount"));
         BigDecimal verfuegbar = konto.isNull("available_balance") ? saldo : betrag(konto.getJSONObject("available_balance").getJSONObject("amount"));
         return aus(saldo, verfuegbar, konto.isNull("transactions") ? new JSONArray() : konto.getJSONArray("transactions"), von);
      } catch (JSONException unlesbar) {
         throw new Exception("Die Daten der Anlage bei Raisin sind nicht lesbar. " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   private static Einlagendaten aus(BigDecimal saldo, BigDecimal verfuegbar, JSONArray umsaetze, LocalDate von) throws Exception {
      List<Posten> posten = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         if (!NICHT_GEBUCHT.contains(text(umsatz, "status").toUpperCase(Locale.ROOT))) {
            try {
               posten.add(posten(umsatz));
            } catch (JSONException | DateTimeException unlesbar) {
               throw new Exception("Ein Umsatz der Anlage bei Raisin ist nicht lesbar (Nummer " + (i + 1) + "). " + EntwicklerHinweis.TEXT, unlesbar);
            }
         }
      }

      boolean nachArt = brauchtVorzeichen(posten, saldo);
      List<Umsatztabelle.Buchung> alle = posten.stream().filter(p -> !p.bekannt().isBefore(von)).map(p -> buchung(p, nachArt)).toList();
      return new Einlagendaten(
         saldo, verfuegbar, Umsatztabelle.zeitraum(alle, LocalDate.MIN, LocalDate.MAX), umsaetze.length() - posten.size(),
         summe(posten, nachArt).compareTo(saldo) == 0
      );
   }

   /**
    * Ob Raisin Abgänge mit Minus liefert, ist nicht bekannt; die Seite zeigt die Beträge so, wie sie kommen. Deshalb entscheidet der
    * Kontostand. Hilft er nicht weiter, zählt die Art des Umsatzes.
    */
   private static boolean brauchtVorzeichen(List<Posten> posten, BigDecimal saldo) throws Exception {
      if (summe(posten, false).compareTo(saldo) == 0) {
         return false;
      }
      if (summe(posten, true).compareTo(saldo) == 0) {
         return true;
      }
      if (posten.stream().anyMatch(p -> p.betrag().signum() < 0)) {
         return false;
      }
      Set<String> unklar = new TreeSet<>();
      posten.stream().map(Posten::art).filter(art -> !ZUGANG.containsKey(art) && !ABGANG.containsKey(art)).forEach(unklar::add);
      if (!unklar.isEmpty()) {
         throw new Exception(
            "Bei der Anlage von Raisin ist nicht erkennbar, welche Umsätze Abgänge sind (" + String.join(", ", unklar) + "). " + EntwicklerHinweis.TEXT
         );
      }
      return true;
   }

   private static BigDecimal summe(List<Posten> posten, boolean nachArt) {
      return posten.stream().map(p -> nachArt ? p.nachArt() : p.betrag()).reduce(BigDecimal.ZERO, BigDecimal::add);
   }

   private static Posten posten(JSONObject umsatz) throws Exception {
      String wertstellung = text(umsatz, "value_date");
      String buchung = text(umsatz, "creation_datetime");
      LocalDate tag = Umsatztabelle.tag(wertstellung.isEmpty() ? buchung : wertstellung);
      LocalDate gebucht = buchung.isEmpty() ? tag : Umsatztabelle.tag(buchung);
      return new Posten(
         tag, gebucht.isAfter(tag) ? gebucht : tag, betrag(umsatz.getJSONObject("amount")),
         text(umsatz, "type").trim().toUpperCase(Locale.ROOT).replaceAll("[ -]+", "_"), text(umsatz, "transaction_reference"), text(umsatz, "transaction_id")
      );
   }

   private static Umsatztabelle.Buchung buchung(Posten posten, boolean nachArt) {
      String art = posten.art();
      String name = ZUGANG.getOrDefault(art, ABGANG.getOrDefault(art, UNKLAR.getOrDefault(art, art.isEmpty() ? "Umsatz" : art)));
      // Das Datum der Wertstellung, weil Raisin nur dieses anzeigt
      return new Umsatztabelle.Buchung(
         posten.tag(), posten.tag(), nachArt ? posten.nachArt() : posten.betrag(), name, Umsatztabelle.text(name, posten.zweck()), "", "", posten.nummer()
      );
   }

   private static BigDecimal betrag(JSONObject betrag) throws Exception {
      if (!betrag.isNull("currency") && !WAEHRUNG.equals(betrag.getString("currency"))) {
         throw new Exception("Diese Anlage bei Raisin wird nicht in Euro geführt. Das unterstützt der Abruf nicht.");
      }
      return betrag.getBigDecimal("denomination");
   }

   private static String text(JSONObject daten, String feld) {
      return daten.isNull(feld) ? "" : daten.optString(feld);
   }
}
