/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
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
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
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
    * Setzt den Zeitraum in die Adresse einer Umsatzabfrage der Seite ein. „getLastDays“ und „coreDown“ gehören zur Abfrage der letzten
    * Tage und werden deshalb ausgeschaltet.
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

   /** Geplante Umsätze stehen noch nicht im Kontostand. */
   private static boolean istGeplant(JSONObject umsatz) {
      return !umsatz.optBoolean("isBooked") || umsatz.optBoolean("isScheduledWithdrawal");
   }

   private static boolean istGebucht(JSONObject umsatz) {
      return !istGeplant(umsatz) && !umsatz.isNull("accountTransactionId");
   }

   /** Ohne „accountTransactionId“ steht ein Umsatz schon im Kontostand, die Bank hat ihn aber noch nicht endgültig verbucht. */
   private static boolean istVorgemerkt(JSONObject umsatz) {
      return !istGeplant(umsatz) && umsatz.isNull("accountTransactionId");
   }

   /** @return die gebuchten Umsätze des Zeitraums, neueste zuerst */
   static List<Umsatztabelle.Buchung> gebuchte(JSONArray umsaetze, LocalDate von, LocalDate bis) throws Exception {
      return Umsatztabelle.zeitraum(buchungen(umsaetze, Umsatzdaten::istGebucht), von, bis);
   }

   /** @return die vorgemerkten Umsätze aller Listen, neueste zuerst; was in mehreren Listen steht, zählt nur einmal */
   static List<Umsatztabelle.Buchung> vorgemerkte(List<JSONArray> listen) throws Exception {
      List<Umsatztabelle.Buchung> alle = new ArrayList<>();
      for (JSONArray liste : listen) {
         List<Umsatztabelle.Buchung> bekannt = new ArrayList<>(alle);
         for (Umsatztabelle.Buchung buchung : buchungen(liste, Umsatzdaten::istVorgemerkt)) {
            if (!bekannt.remove(buchung)) {
               alle.add(buchung);
            }
         }
      }
      return Umsatztabelle.zeitraum(alle, LocalDate.MIN, LocalDate.MAX);
   }

   private static List<Umsatztabelle.Buchung> buchungen(JSONArray umsaetze, Predicate<JSONObject> auswahl) throws Exception {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         try {
            if (auswahl.test(umsatz)) {
               buchungen.add(buchung(umsatz));
            }
         } catch (JSONException | DateTimeException unlesbar) {
            throw new Exception("Ein Umsatz der Bank Norwegian ist nicht lesbar (Nummer " + (i + 1) + "). " + EntwicklerHinweis.TEXT, unlesbar);
         }
      }
      return buchungen;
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
