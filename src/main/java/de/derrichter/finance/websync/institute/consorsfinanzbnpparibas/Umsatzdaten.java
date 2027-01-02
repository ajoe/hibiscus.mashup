/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Auswertung der Umsätze der Consors Finanz. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.IntStream;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Die Beträge sind Euro mit Vorzeichen, die Tage Millisekunden seit 1970; so zeigt das Portal sie auch an. */
final class Umsatzdaten {
   static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");
   private static final String GEBUCHT = "BOOKED";
   /** So kurz darf eine Kontonummer auf der Anmeldeseite sein. */
   private static final int MIN_ZIFFERN = 5;

   record Buchung(LocalDate datum, LocalDate valuta, BigDecimal betrag, String zweck) {
   }

   private Umsatzdaten() {
   }

   /** @return die gebuchten Umsätze des Zeitraums, neueste zuerst */
   static List<Buchung> gebuchte(JSONArray umsaetze, LocalDate von, LocalDate bis) throws Exception {
      List<Buchung> buchungen = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         if (GEBUCHT.equals(umsatz.optString("status"))) {
            buchungen.add(buchung(umsatz, i + 1));
         }
      }
      if (!buchungen.isEmpty() && buchungen.get(0).datum().isBefore(buchungen.get(buchungen.size() - 1).datum())) {
         Collections.reverse(buchungen);
      }
      buchungen.sort(Comparator.comparing(Buchung::datum).reversed());
      buchungen.removeIf(buchung -> buchung.datum().isBefore(von) || buchung.datum().isAfter(bis));
      return buchungen;
   }

   private static Buchung buchung(JSONObject umsatz, int nummer) throws Exception {
      try {
         LocalDate datum = tag(umsatz.getLong("bookingDate"));
         return new Buchung(
            datum, umsatz.isNull("valutaDate") ? datum : tag(umsatz.getLong("valutaDate")), umsatz.getBigDecimal("amount"), text(umsatz.optString("description"))
         );
      } catch (JSONException unlesbar) {
         throw new Exception("Ein Umsatz der Consors Finanz ist nicht lesbar (Nummer " + nummer + "). " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   private static LocalDate tag(long millisekunden) {
      return Instant.ofEpochMilli(millisekunden).atZone(BERLIN).toLocalDate();
   }

   /** Das Portal zeigt den Text als HTML an. */
   private static String text(String html) {
      return StringCharUtils.shrinkString(TextUmwandlung.unescapeHtml4(html.replaceAll("<[^>]*>", " ")).replaceAll("[\\s\u00a0]+", " "));
   }

   static long vorgemerkte(JSONArray umsaetze) {
      return IntStream.range(0, umsaetze.length()).filter(i -> !GEBUCHT.equals(umsaetze.getJSONObject(i).optString("status"))).count();
   }

   /**
    * Ein Zugang gehört zu genau einem Konto. In Hibiscus kann dessen Nummer mit führenden Nullen stehen, wie in der IBAN.
    *
    * @return auch dann wahr, wenn die Bank keine Nummer nennt
    */
   static boolean gehoertZu(JSONObject sitzung, String kontonummer) {
      String gesucht = ohneNullen(kontonummer);
      String nummer = ohneNullen(sitzung.optString("accountNumber"));
      String iban = ohneNullen(sitzung.optString("iban"));
      return nummer.isEmpty() && iban.isEmpty() || nummer.equals(gesucht) || gesucht.length() >= MIN_ZIFFERN && iban.endsWith(gesucht);
   }

   private static String ohneNullen(String nummer) {
      return nummer == null ? "" : nummer.replaceAll("\\s", "").replaceFirst("^0+", "");
   }

   /** Umsätze im Tabellenformat von {@code StatementWorker}. */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         ArrayList<Object> zeile = new ArrayList<>();
         zeile.add(Date.from(buchung.datum().atStartOfDay(ZoneId.systemDefault()).toInstant()));
         zeile.add(Date.from(buchung.valuta().atStartOfDay(ZoneId.systemDefault()).toInstant()));
         zeile.add(buchung.betrag().doubleValue());
         zeile.add(0.0);
         zeile.add("EUR");
         zeile.add(buchung.betrag().signum() < 0 ? "Belastung" : "Gutschrift");
         zeile.add(buchung.zweck());
         zeile.addAll(Collections.nCopies(11, "")); // Gegenkonto und Referenzen nennt die Bank nicht
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }
}
