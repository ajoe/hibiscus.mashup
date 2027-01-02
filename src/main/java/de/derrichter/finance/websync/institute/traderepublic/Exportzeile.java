/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: eine Zeile aus dem Umsatz-Export (CSV) von Trade Republic. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.RFC4180ParserBuilder;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.io.StringReader;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/** Die Spalten werden über ihren Namen gelesen: Trade Republic hat ihre Zahl und Reihenfolge schon geändert. */
public record Exportzeile(Map<String, String> felder) {
   private static final List<String> NOETIG = List.of("datetime", "date", "category", "type", "shares", "price", "amount", "fee", "tax", "transaction_id");
   private static final List<String> ZAHLEN = List.of("shares", "price", "amount", "fee", "tax", "original_amount");

   /** @return die Zeilen des Exports, neueste zuerst */
   static List<Exportzeile> lies(String csv) throws Exception {
      String text = csv.startsWith("\uFEFF") ? csv.substring(1) : csv;
      String kopfzeile = text.lines().findFirst().orElse("");
      char trenner = kopfzeile.indexOf(';') >= 0 ? ';' : ',';
      List<Exportzeile> zeilen = new ArrayList<>();
      try (CSVReader datei = new CSVReaderBuilder(new StringReader(text)).withCSVParser(new RFC4180ParserBuilder().withSeparator(trenner).build()).build()) {
         String[] namen = datei.readNext();
         if (namen == null || !Arrays.asList(namen).containsAll(NOETIG)) {
            throw new Exception("Der Umsatz-Export von Trade Republic hat einen neuen Aufbau. " + EntwicklerHinweis.TEXT);
         }
         for (String[] werte = datei.readNext(); werte != null; werte = datei.readNext()) {
            Map<String, String> felder = new HashMap<>();
            for (int i = 0; i < Math.min(namen.length, werte.length); i++) {
               felder.put(namen[i], werte[i].trim());
            }
            if (werte.length > 1) { // sonst eine Leerzeile
               zeilen.add(new Exportzeile(felder).geprueft(zeilen.size() + 1));
            }
         }
      }
      zeilen.sort(Comparator.comparing(Exportzeile::zeitpunkt).reversed());
      return zeilen;
   }

   /** Liest jeden Wert einmal, damit ein unlesbarer den Abruf mit der Zeilennummer abbricht und nicht erst später auffällt. */
   private Exportzeile geprueft(int nummer) throws Exception {
      try {
         Objects.requireNonNull(zeitpunkt());
         Objects.requireNonNull(datum());
         Objects.requireNonNull(valuta());
         ZAHLEN.forEach(feld -> Objects.requireNonNull(betrag(feld)));
         return this;
      } catch (DateTimeException | NumberFormatException unlesbar) {
         throw new Exception("Der Umsatz-Export von Trade Republic ist nicht lesbar (Zeile " + nummer + "). " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   public String text(String feld) {
      return felder.getOrDefault(feld, "");
   }

   /** Zahlen stehen mit Dezimalpunkt im Export; ein leeres Feld heißt 0. */
   BigDecimal betrag(String feld) {
      return text(feld).isEmpty() ? BigDecimal.ZERO : new BigDecimal(text(feld));
   }

   /** Was sich auf dem Konto tut: Gebühren und Steuern stehen getrennt vom Betrag, Abzüge mit Minus. */
   BigDecimal wirkung() {
      return betrag("amount").add(betrag("fee")).add(betrag("tax"));
   }

   public Instant zeitpunkt() {
      return Instant.parse(text("datetime"));
   }

   LocalDate datum() {
      return LocalDate.parse(text("date"));
   }

   LocalDate valuta() {
      return text("value_date").isEmpty() ? datum() : LocalDate.parse(text("value_date"));
   }

   /** In anderen Ländern gibt es daneben Steuersparkonten. */
   boolean istHauptkonto() {
      return text("account_type").isEmpty() || "DEFAULT".equals(text("account_type"));
   }
}
