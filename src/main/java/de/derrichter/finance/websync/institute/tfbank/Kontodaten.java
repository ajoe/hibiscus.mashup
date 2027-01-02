/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Auswertung von Kontostand und Umsätzen der TF Bank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.tfbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Eine Kundennummer gehört zu genau einem Vertrag: Kreditkarte oder Tagesgeld. Nur die Karte hat einen Kreditrahmen. */
final class Kontodaten {
   private static final String KREDITRAHMEN = "creditLimit";
   private static final String KEINE_BESCHREIBUNG = "None";
   private static final String AUSZAHLUNG = "Sofortgeld";

   private Kontodaten() {
   }

   static boolean istKarte(JSONObject konto) {
      return konto.has(KREDITRAHMEN);
   }

   static BigDecimal saldo(JSONObject konto) throws Exception {
      try {
         BigDecimal saldo = konto.getBigDecimal("balance");
         return istKarte(konto)
            ? Umsatztabelle.kartensaldo(
               saldo, konto.getBigDecimal("availableCreditAmount"), konto.getBigDecimal(KREDITRAHMEN), konto.optBigDecimal("reservedAmount", BigDecimal.ZERO)
            )
            : saldo;
      } catch (JSONException unlesbar) {
         throw new Exception("Der Kontostand der TF Bank ist nicht lesbar. " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   static BigDecimal verfuegbar(JSONObject konto, BigDecimal saldo) {
      return istKarte(konto) ? konto.optBigDecimal("availableCreditAmount", saldo) : saldo;
   }

   static long reservierte(JSONArray umsaetze) {
      return IntStream.range(0, umsaetze.length()).filter(i -> istReserviert(umsaetze.getJSONObject(i))).count();
   }

   private static boolean istReserviert(JSONObject umsatz) {
      return umsatz.optBoolean("isBlockedAuthorization");
   }

   /** @return die gebuchten Umsätze des Zeitraums, neueste zuerst */
   static List<Umsatztabelle.Buchung> gebuchte(JSONArray umsaetze, boolean karte, LocalDate von, LocalDate bis) throws Exception {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         try {
            if (!istReserviert(umsatz)) {
               buchungen.add(karte ? kartenumsatz(umsatz) : tagesgeldumsatz(umsatz));
            }
         } catch (JSONException | DateTimeException unlesbar) {
            throw new Exception("Ein Umsatz der TF Bank ist nicht lesbar (Nummer " + (i + 1) + "). " + EntwicklerHinweis.TEXT, unlesbar);
         }
      }
      return Umsatztabelle.zeitraum(buchungen, von, bis);
   }

   private static Umsatztabelle.Buchung kartenumsatz(JSONObject umsatz) {
      LocalDate gebucht = Umsatztabelle.tag(umsatz.getString("bookingDate"));
      String beschreibung = text(umsatz, "description");
      String zweck = Umsatztabelle.text(
         text(umsatz, "vendor"), KEINE_BESCHREIBUNG.equals(beschreibung) ? "" : beschreibung, text(umsatz, "vendorLocation"), text(umsatz, "vendorCountry"),
         fremdwaehrung(umsatz)
      );
      return new Umsatztabelle.Buchung(
         gebucht, umsatz.isNull("transactionDate") ? gebucht : Umsatztabelle.tag(umsatz.getString("transactionDate")),
         umsatz.getBigDecimal("invoiceAmount"), text(umsatz, "transactionTypeUiString"), zweck, "", ""
      );
   }

   /** Datum, Art und Zweck wie beim bisherigen Abruf von der Seite, damit gespeicherte Umsätze nicht doppelt kommen. */
   private static Umsatztabelle.Buchung tagesgeldumsatz(JSONObject umsatz) {
      LocalDate datum = Umsatztabelle.tag(umsatz.getString("transactionDate"));
      String art = Umsatztabelle.text(text(umsatz, "transactionTypeUiString"));
      BigDecimal betrag = umsatz.getBigDecimal("amount");
      return new Umsatztabelle.Buchung(datum, datum, art.contains(AUSZAHLUNG) ? betrag.abs().negate() : betrag, art, art, "", "");
   }

   private static String fremdwaehrung(JSONObject umsatz) {
      String waehrung = text(umsatz, "currency");
      return waehrung.isEmpty() || waehrung.equals(text(umsatz, "billingCurrency")) || umsatz.isNull("amount")
         ? ""
         : umsatz.getBigDecimal("amount").abs().toPlainString().replace('.', ',') + " " + waehrung;
   }

   private static String text(JSONObject umsatz, String feld) {
      return umsatz.isNull(feld) ? "" : umsatz.optString(feld);
   }
}
