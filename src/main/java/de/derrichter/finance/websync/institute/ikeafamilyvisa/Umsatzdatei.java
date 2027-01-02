/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Auswertung der Excel-Datei und der Beträge der Ikea Family Visa. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Die Datei hat keine Überschriften: In der ersten Zeile steht der Name, nach zwei leeren Zeilen folgen Datum, Text und Betrag. */
final class Umsatzdatei {
   private static final Pattern DATUM = Pattern.compile("\\d{1,2}[-.]\\d{1,2}[-.]\\d{4}");
   private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("d-M-yyyy");
   private static final int SPALTEN = 3;

   private Umsatzdatei() {
   }

   /** @param zeilen Zellen aus {@code ExcelTextUtils.getSheetAsMatrix} */
   static List<Umsatztabelle.Buchung> lies(String[][] zeilen) throws Exception {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      int gefuellt = 0;
      for (int i = 0; i < zeilen.length; i++) {
         if (String.join("", zeilen[i]).isBlank()) {
            continue;
         }
         gefuellt++;
         if (DATUM.matcher(zeilen[i][0].trim()).matches()) {
            buchungen.add(buchung(zeilen[i], i + 1));
         } else if (gefuellt > 1) { // nur vor den Umsätzen darf eine andere Zeile stehen, die mit dem Namen
            throw unlesbar(i + 1, null);
         }
      }
      return buchungen;
   }

   private static Umsatztabelle.Buchung buchung(String[] zellen, int zeile) throws Exception {
      if (zellen.length < SPALTEN) {
         throw unlesbar(zeile, null);
      }
      try {
         LocalDate tag = LocalDate.parse(zellen[0].trim().replace('.', '-'), TAG);
         return new Umsatztabelle.Buchung(tag, tag, betrag(zellen[2]), "", Umsatztabelle.text(zellen[1]), "", "");
      } catch (NumberFormatException | DateTimeException falsch) {
         throw unlesbar(zeile, falsch);
      }
   }

   private static Exception unlesbar(int zeile, Exception ursache) {
      return new Exception("Zeile " + zeile + " der Excel-Datei zur Ikea Family Visa ist nicht lesbar. " + EntwicklerHinweis.TEXT, ursache);
   }

   /** Liest Zahlen aus Excel ({@code -1234.5}) und Beträge der Seite ({@code -€ 1.234,50}). */
   static BigDecimal betrag(String text) {
      String zahl = text.replaceAll("[\\s\u00a0\u202f€]|EUR", "").replace('\u2212', '-');
      return new BigDecimal(zahl.contains(",") ? zahl.replace(".", "").replace(',', '.') : zahl);
   }
}
