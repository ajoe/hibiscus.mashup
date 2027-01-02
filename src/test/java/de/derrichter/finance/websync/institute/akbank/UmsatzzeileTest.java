/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für Umsatzzeile, mit erfundenen Umsätzen im Aufbau der Excel-Datei der AK Bank.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md
 * und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.akbank;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import de.derrichter.finance.websync.utils.ExcelTextUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UmsatzzeileTest {
   private static final String STEUER = "Kapitalertragsteuer; Acc.No:123 // Solidaritaetszuschlag; Acc.No:123 // Kirchensteuer; Acc.No:123";

   @Test
   void semikolonInDerBeschreibungVerschiebtNichts(@TempDir Path ordner) throws Exception {
      String[][] umsaetze = {
         {"30.11.2026", "30.11.2026", STEUER, "EUR", "Soll", "-1,23", "1.003,33"},
         {"30.11.2026", "30.11.2026", "Tagesgeldzins Gutschrift", "EUR", "Haben", "4,56", "1.004,56"}
      };
      Path datei = ordner.resolve("TransactionHistory_1.xlsx");
      try (XSSFWorkbook mappe = new XSSFWorkbook(); OutputStream ziel = Files.newOutputStream(datei)) {
         Sheet blatt = mappe.createSheet();
         for (int i = 0; i < umsaetze.length; i++) {
            Row zeile = blatt.createRow(i);
            for (int spalte = 0; spalte < umsaetze[i].length; spalte++) {
               zeile.createCell(spalte).setCellValue(umsaetze[i][spalte]);
            }
         }
         mappe.write(ziel);
      }

      // derselbe Weg wie in WebPull
      String text = ExcelTextUtils.getSheetAsText(datei.toFile(), true);
      String[][] matrix = StringCharUtils.data2matrixArray(text, '"', ';');
      assertEquals(11, matrix[0].length);
      assertArrayEquals(
         new String[]{"30.11.2026", "30.11.2026", STEUER, "EUR", "Soll", "-1,23", "1.003,33", ""}, Umsatzzeile.mitGanzerBeschreibung(matrix[0])
      );
      assertSame(matrix[1], Umsatzzeile.mitGanzerBeschreibung(matrix[1]));
   }
}
