/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Konten bei Revolut Business und ihre Zuordnung zum Konto in Hibiscus. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Currency;
import java.util.List;
import java.util.Locale;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Ein Konto bei Revolut hat genau eine Währung.
 *
 * @param saldo gebuchter Kontostand; durch offene Zahlungen blockierte Beträge sind noch enthalten
 * @param verfuegbar Kontostand ohne die blockierten Beträge
 * @param eroeffnet davor gibt es keine Umsätze
 */
public record Kontodaten(String id, String name, String waehrung, BigDecimal saldo, BigDecimal verfuegbar, Instant eroeffnet) {
   /** Kürzere Nummern passen zu leicht auf ein fremdes Konto. */
   private static final int MIN_ZIFFERN = 7;

   public record Bankverbindung(String iban, String bic) {
   }

   /** @return die Konten in Landeswährungen; Kryptowährungen haben mehr Nachkommastellen, als Hibiscus speichert */
   static List<Kontodaten> aus(JSONArray antwort) throws Exception {
      List<Kontodaten> konten = new ArrayList<>();
      try {
         for (int i = 0; i < antwort.length(); i++) {
            JSONObject konto = antwort.getJSONObject(i);
            String waehrung = konto.getString("currency");
            if (istLandeswaehrung(waehrung)) {
               BigDecimal verfuegbar = zahl(konto, "balance");
               konten.add(
                  new Kontodaten(
                     konto.getString("id"), konto.optString("name"), waehrung, konto.has("current_balance") ? zahl(konto, "current_balance") : verfuegbar,
                     verfuegbar, Instant.parse(konto.getString("created_at"))
                  )
               );
            }
         }
      } catch (JSONException | DateTimeException | NumberFormatException nichtLesbar) {
         throw new Exception("Die Konten von Revolut sind nicht lesbar. " + EntwicklerHinweis.TEXT, nichtLesbar);
      }
      return konten;
   }

   private static boolean istLandeswaehrung(String waehrung) {
      return Currency.getAvailableCurrencies().stream().anyMatch(bekannt -> bekannt.getCurrencyCode().equals(waehrung));
   }

   static BigDecimal zahl(JSONObject objekt, String feld) {
      return new BigDecimal(objekt.get(feld).toString());
   }

   static List<Bankverbindung> bankverbindungen(JSONArray antwort) {
      List<Bankverbindung> verbindungen = new ArrayList<>();
      for (int i = 0; i < antwort.length(); i++) {
         JSONObject verbindung = antwort.getJSONObject(i);
         String iban = ohneLeerzeichen(verbindung.optString("iban"));
         if (!iban.isEmpty()) {
            verbindungen.add(new Bankverbindung(iban, ohneLeerzeichen(verbindung.optString("bic"))));
         }
      }
      return verbindungen;
   }

   static String ohneLeerzeichen(String text) {
      return text == null ? "" : text.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
   }

   /** @return ob die Bankverbindung zu IBAN oder Kontonummer (Ende der IBAN) aus Hibiscus gehört */
   public static boolean passt(Bankverbindung verbindung, String iban, String kontonummer) {
      String gesucht = ohneLeerzeichen(iban);
      if (!gesucht.isEmpty()) {
         return verbindung.iban().equals(gesucht);
      }
      String nummer = ohneLeerzeichen(kontonummer).replaceFirst("^0+", "");
      return nummer.length() >= MIN_ZIFFERN && verbindung.iban().endsWith(nummer);
   }

   /** So steht das Konto in der Auswahl. */
   public String anzeige() {
      return (this.name.isBlank() ? "Konto ohne Namen" : this.name) + " (" + this.waehrung + ")";
   }
}
