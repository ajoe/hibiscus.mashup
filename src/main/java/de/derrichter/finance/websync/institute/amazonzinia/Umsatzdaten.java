/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: liest die Antworten der Amazon VISA (Zinia). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

final class Umsatzdaten {
   private static final int ENDZIFFERN = 4;
   private static final String WAEHRUNG = "currency";

   private Umsatzdaten() {
   }

   /** Das Plugin hibiscus.syncNorthTommy legt die Endziffern im Unterkonto ab, der Assistent hier in der Kontonummer. */
   static String endziffern(String kontonummer, String unterkonto) throws Exception {
      for (String angabe : new String[]{unterkonto, kontonummer}) {
         String ziffern = angabe == null ? "" : angabe.replaceAll("\\D", "");
         if (ziffern.length() >= ENDZIFFERN) {
            return ziffern.substring(ziffern.length() - ENDZIFFERN);
         }
      }
      throw new Exception("Bitte tragen Sie im Konto als Kontonummer die letzten 4 Ziffern der Kartennummer ein");
   }

   static JSONObject karte(JSONArray karten, String endziffern) throws Exception {
      for (JSONObject karte : liste(karten)) {
         if (endziffern.equals(karte.optString("last4DigitsPan"))) {
            return karte;
         }
      }
      throw new Exception(
         "Eine Karte mit den im Konto eingetragenen letzten 4 Ziffern gibt es in diesem Zugang nicht (" + karten.length()
            + " gefunden). Haben Sie eine neue Karte bekommen, tragen Sie deren letzte 4 Ziffern als Kontonummer ein"
      );
   }

   static List<JSONObject> liste(JSONArray angaben) {
      List<JSONObject> liste = new ArrayList<>();
      for (int i = 0; i < angaben.length(); i++) {
         liste.add(angaben.getJSONObject(i));
      }
      return liste;
   }

   static LocalDate datum(JSONObject umsatz) {
      return Umsatztabelle.tag(umsatz.getString("dateTime"));
   }

   /** Umsätze einer Karte. Einträge ohne Betragsart sind nur Punkte-Gutschriften und keine Umsätze. */
   static List<Umsatztabelle.Buchung> buchungen(List<JSONObject> umsaetze, String karte, boolean vorgemerkte) throws Exception {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < umsaetze.size(); i++) {
         JSONObject umsatz = umsaetze.get(i);
         boolean vorgemerkt = "AUTHORIZED".equalsIgnoreCase(umsatz.optString("transactionStatusCode"));
         if (!karte.equals(umsatz.optString("cardId")) || leer(umsatz, "transactionTypeCode") || vorgemerkt != vorgemerkte) {
            continue;
         }
         try {
            buchungen.add(buchung(umsatz));
         } catch (JSONException | DateTimeException fehler) {
            throw new Exception("Ein Umsatz von Zinia ist nicht lesbar (Nummer " + (i + 1) + ")", fehler);
         }
      }
      return buchungen;
   }

   private static Umsatztabelle.Buchung buchung(JSONObject umsatz) {
      LocalDate datum = datum(umsatz);
      JSONObject betrag = euro(umsatz.getJSONArray("amounts"));
      JSONObject haendler = umsatz.optJSONObject("merchantDetails", new JSONObject());
      String waehrung = betrag.optString(WAEHRUNG, "EUR");
      BigDecimal wert = betrag.getBigDecimal("totalAmount");
      return new Umsatztabelle.Buchung(
         datum,
         leer(umsatz, "settlementDate") ? datum : Umsatztabelle.tag(umsatz.getString("settlementDate")),
         wert,
         "",
         Umsatztabelle.text(umsatz.optString("description"), "EUR".equals(waehrung) ? "" : waehrung),
         "",
         leer(haendler, "name") ? "" : haendler.getString("name").trim(),
         umsatz.optString("id")
      );
   }

   private static JSONObject euro(JSONArray betraege) {
      return liste(betraege).stream().filter(betrag -> "EUR".equals(betrag.optString(WAEHRUNG))).findFirst().orElseGet(() -> betraege.getJSONObject(0));
   }

   private static boolean leer(JSONObject angaben, String feld) {
      return angaben.isNull(feld) || angaben.optString(feld).isBlank();
   }
}
