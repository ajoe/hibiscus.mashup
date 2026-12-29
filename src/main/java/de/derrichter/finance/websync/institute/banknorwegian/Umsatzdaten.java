/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Auswertung der Konten und Umsätze der Bank Norwegian. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.NummernPruefung;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.IntStream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Umsatzdaten {
   /** So lang ist „JJJJ-MM-TT“; dahinter kann eine Uhrzeit stehen. */
   private static final int TAG_LAENGE = 10;
   /** Kürzere Nummern passen zu leicht auf ein fremdes Konto. */
   private static final int MIN_ZIFFERN = 7;

   private Umsatzdaten() {
   }

   /** @return das Sparkonto mit dieser IBAN oder Kontonummer (Teil der IBAN, mit oder ohne Prüfziffer) */
   static JSONObject sparkonto(JSONArray konten, String iban, String kontonummer) throws Exception {
      String gesuchteIban = ohneLeerzeichen(iban);
      String gesuchteNummer = ohneLeerzeichen(kontonummer).replaceFirst("^0+", "");
      for (int i = 0; i < konten.length(); i++) {
         JSONObject konto = konten.getJSONObject(i);
         String nummer = ohneLeerzeichen(konto.optString("accountNumber"));
         if (nummer.equalsIgnoreCase(gesuchteIban) || gesuchteNummer.length() >= MIN_ZIFFERN && nummer.contains(gesuchteNummer)) {
            return konto;
         }
      }
      throw new Exception(
         konten.isEmpty()
            ? "Zu diesem Zugang gehört kein Sparkonto der Bank Norwegian."
            : "Das Sparkonto mit dieser Kontonummer gibt es im Zugang der Bank Norwegian nicht. Bitte prüfen Sie Kontonummer und IBAN des Kontos in Hibiscus."
      );
   }

   static String ohneLeerzeichen(String text) {
      return text == null ? "" : text.replaceAll("\\s", "");
   }

   /**
    * Setzt den Zeitraum in die Adresse einer Umsatzabfrage der Seite ein. „getLastDays“ und „coreDown“ stehen für die Abfrage der letzten
    * Tage und der noch nicht endgültig gebuchten Umsätze.
    */
   static String mitZeitraum(String adresse, LocalDate von, LocalDate bis) {
      return mitTag(mitTag(adresse, "dateFrom", von), "dateTo", bis).replaceAll("(?i)([?&](?:getLastDays|coreDown)=)true", "$1false");
   }

   private static String mitTag(String adresse, String feld, LocalDate tag) {
      Matcher stelle = Pattern.compile("([?&]" + feld + "=)([^&]*)").matcher(adresse);
      if (!stelle.find()) {
         return adresse + (adresse.contains("?") ? "&" : "?") + feld + "=" + tag;
      }
      String alt = stelle.group(2);
      String neu = alt.matches("\\d{2}\\.\\d{2}\\.\\d{4}.*") ? Umsatztabelle.DATUM.format(tag) : tag.toString();
      String uhrzeit = alt.matches("\\d{4}-\\d{2}-\\d{2}T.*") ? alt.substring(TAG_LAENGE) : "";
      return adresse.substring(0, stelle.start(2)) + neu + uhrzeit + adresse.substring(stelle.end(2));
   }

   /** Ohne „accountTransactionId“ hat die Bank einen Umsatz noch nicht endgültig verbucht; sein Text ändert sich danach. */
   private static boolean istGebucht(JSONObject umsatz) {
      return umsatz.optBoolean("isBooked") && !umsatz.isNull("accountTransactionId") && !umsatz.optBoolean("isScheduledWithdrawal");
   }

   static long offene(JSONArray umsaetze) {
      return IntStream.range(0, umsaetze.length()).filter(i -> !istGebucht(umsaetze.getJSONObject(i))).count();
   }

   /** @return die gebuchten Umsätze des Zeitraums, neueste zuerst */
   static List<Umsatztabelle.Buchung> gebuchte(JSONArray umsaetze, LocalDate von, LocalDate bis) throws Exception {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         try {
            if (istGebucht(umsatz)) {
               buchungen.add(buchung(umsatz));
            }
         } catch (JSONException | DateTimeException unlesbar) {
            throw new Exception("Ein Umsatz der Bank Norwegian ist nicht lesbar (Nummer " + (i + 1) + "). " + EntwicklerHinweis.TEXT, unlesbar);
         }
      }
      return Umsatztabelle.zeitraum(buchungen, von, bis);
   }

   private static Umsatztabelle.Buchung buchung(JSONObject umsatz) {
      LocalDate gebucht = Umsatztabelle.tag(umsatz.getString("postingDate"));
      String gegenkonto = ohneLeerzeichen(text(umsatz, "foreignAccountNo"));
      String fremdwaehrung = umsatz.optBoolean("isCurrencyTx") && !umsatz.isNull("currencyAmount")
         ? umsatz.getBigDecimal("currencyAmount").abs().toPlainString().replace('.', ',') + " " + text(umsatz, "currencyCode")
         : "";
      return new Umsatztabelle.Buchung(
         gebucht, umsatz.isNull("valueDate") ? gebucht : Umsatztabelle.tag(umsatz.getString("valueDate")), umsatz.getBigDecimal("amount"),
         text(umsatz, "transactionTypeText"),
         Umsatztabelle.text(text(umsatz, "transactionText"), text(umsatz, "message"), text(umsatz, "merchantCity"), fremdwaehrung),
         NummernPruefung.istGueltigeIban(gegenkonto) ? gegenkonto : "", Umsatztabelle.text(text(umsatz, "foreignNameAddress"))
      );
   }

   private static String text(JSONObject umsatz, String feld) {
      return umsatz.isNull(feld) ? "" : umsatz.optString(feld);
   }

   static BigDecimal betrag(JSONObject konto, String feld) throws Exception {
      try {
         return konto.getBigDecimal(feld);
      } catch (JSONException unlesbar) {
         throw new Exception("Der Kontostand der Bank Norwegian ist nicht lesbar. " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }
}
