/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Liest Karten, Salden und Umsätze aus den Daten der Postbank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.json.JSONArray;
import org.json.JSONObject;

/** Die Namen der Felder stammen aus dem Skript der Seite und aus einem Rundgang mit einer Karte ohne Umsätze. */
final class Kartendaten {
   private static final String WAEHRUNG = "currencyCode";
   private static final String EURO = "EUR";
   private static final int SICHTBARE_ZIFFERN = 4;

   private Kartendaten() {
   }

   private static List<JSONObject> liste(JSONObject von, String feld) {
      JSONArray liste = von.optJSONArray(feld);
      return liste == null ? List.of() : IntStream.range(0, liste.length()).mapToObj(liste::getJSONObject).toList();
   }

   /** @return die Kreditkarten der Finanzübersicht */
   static List<JSONObject> karten(JSONObject uebersicht) {
      return liste(uebersicht, "groups").stream().flatMap(gruppe -> liste(gruppe, "products").stream()).filter(produkt -> !kartennummer(produkt).isEmpty()).toList();
   }

   private static String kartennummer(JSONObject produkt) {
      return produkt.optJSONObject("details", new JSONObject()).optString("creditCardNumber");
   }

   /** @param nummer vollständig oder maskiert; die Bank zeigt nur die ersten und letzten vier Ziffern */
   static JSONObject karte(List<JSONObject> karten, String nummer) throws Exception {
      return karten.stream().filter(karte -> enden(kartennummer(karte)).equals(enden(nummer))).findFirst().orElseThrow(
         () -> new Exception(
            "Die Kreditkarte aus dem Feld „Unterkonto“ gibt es in der Finanzübersicht der Postbank nicht. Die Bank zeigt dort " + karten.size()
               + " Kreditkarte(n). Nach einem Kartentausch bitte die neue Nummer eintragen."
         )
      );
   }

   private static String enden(String nummer) {
      String ohneLeerzeichen = nummer.replaceAll("\\s", "");
      int laenge = ohneLeerzeichen.length();
      return laenge < 2 * SICHTBARE_ZIFFERN ? ohneLeerzeichen : ohneLeerzeichen.substring(0, SICHTBARE_ZIFFERN) + ohneLeerzeichen.substring(laenge - SICHTBARE_ZIFFERN);
   }

   /** Der gebuchte Saldo passt zu den Umsätzen, der Echtzeitsaldo kann vorgemerkte enthalten. */
   static BigDecimal saldo(JSONObject salden) throws Exception {
      return betrag(salden, salden.isNull("bookedBalance") ? "realtimeBalance" : "bookedBalance");
   }

   /** @return der verfügbare Betrag oder {@code null}, wenn die Bank keinen in Euro nennt */
   static BigDecimal verfuegbar(JSONObject limits) {
      JSONObject verfuegbar = limits.optJSONObject("creditLimit", new JSONObject()).optJSONObject("available", new JSONObject());
      return EURO.equals(verfuegbar.optString(WAEHRUNG)) ? verfuegbar.optBigDecimal("value", null) : null;
   }

   private static BigDecimal betrag(JSONObject von, String feld) throws Exception {
      BigDecimal betrag = von.optBigDecimal(feld, null);
      if (betrag == null || !EURO.equals(von.optString(WAEHRUNG))) {
         throw new Exception("Ein Betrag der Postbank („" + feld + "“) fehlt oder ist nicht in Euro. " + EntwicklerHinweis.TEXT);
      }
      return betrag;
   }

   /** @return die gebuchten Umsätze; vorgemerkte stehen in anderen Listen und fehlen hier */
   static List<Umsatztabelle.Buchung> umsaetze(List<JSONObject> antworten) throws Exception {
      List<Umsatztabelle.Buchung> umsaetze = new ArrayList<>();
      for (JSONObject antwort : antworten) {
         for (JSONObject umsatz : liste(antwort, "bookedTransactions")) {
            umsaetze.add(umsatz(umsatz));
         }
      }
      return umsaetze;
   }

   /** Die Seite nennt Umsätze mit künftigem Buchungstag „vorgebucht“. Sie bleiben im Abruf, weil sie bei monatlicher Abrechnung sonst fehlen könnten. */
   static long kuenftige(List<JSONObject> antworten, LocalDate heute) {
      return antworten.stream().flatMap(antwort -> liste(antwort, "bookedTransactions").stream()).map(umsatz -> umsatz.optString("bookingDate"))
         .filter(tag -> !tag.isEmpty() && Umsatztabelle.tag(tag).isAfter(heute)).count();
   }

   private static Umsatztabelle.Buchung umsatz(JSONObject umsatz) throws Exception {
      LocalDate eingang = tag(umsatz, "receiptDate", "bookingDate", "takenDate", "voucherDate");
      String art = umsatz.optString("transactionTypeLabel");
      String name = umsatz.optString("counterPartyName");
      String zweck = Umsatztabelle.text(umsatz.optString("remittanceInformation"), fremdwaehrung(umsatz));
      return new Umsatztabelle.Buchung(
         eingang, tag(umsatz, "voucherDate", "takenDate", "receiptDate", "bookingDate"), betrag(umsatz, "amount"), art,
         zweck.isEmpty() ? Umsatztabelle.text(name, art) : zweck, "", name, umsatz.optString("id")
      );
   }

   private static LocalDate tag(JSONObject umsatz, String... felder) throws Exception {
      return Stream.of(felder).map(umsatz::optString).filter(text -> !text.isEmpty()).findFirst().map(Umsatztabelle::tag)
         .orElseThrow(() -> new Exception("Ein Umsatz der Postbank hat kein Datum. " + EntwicklerHinweis.TEXT));
   }

   private static String fremdwaehrung(JSONObject umsatz) {
      String waehrung = umsatz.optString("originalCurrencyCode");
      BigDecimal betrag = umsatz.optBigDecimal("originalAmount", null);
      if (betrag == null || waehrung.isEmpty() || EURO.equals(waehrung)) {
         return "";
      }
      String kurs = umsatz.optString("conversionRate");
      return "(" + deutsch(betrag.toPlainString()) + " " + waehrung + (kurs.isEmpty() ? "" : ", Kurs " + deutsch(kurs)) + ")";
   }

   private static String deutsch(String zahl) {
      return zahl.replace('.', ',');
   }

   /** @return ob es unter „Weitere Umsätze laden“ noch mehr gibt */
   static boolean gehtWeiter(JSONObject antwort) {
      return !antwort.optString("next").isEmpty();
   }

   /** @return ob die Bank ältere Umsätze zurückhält, bis sie erneut freigegeben werden */
   static boolean istGekuerzt(JSONObject antwort) {
      return liste(antwort, "messages").stream().anyMatch(meldung -> meldung.optString("type").contains("2fa-required"));
   }
}
