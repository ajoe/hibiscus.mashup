/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für ExcelTextUtils.getSheetAsMatrix. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExcelMatrixTest {
   @TempDir
   Path ordner;

   @Test
   void sonderzeichenVerschiebenKeineSpalten() throws Exception {
      String[] zellen = {"R1", "A; B", "sagt \"Hallo\"", "C\\D", "Zeile 1\nZeile 2", "Vorgemerkt"};
      File datei = ordner.resolve("auszug.xlsx").toFile();
      try (XSSFWorkbook mappe = new XSSFWorkbook(); OutputStream aus = Files.newOutputStream(datei.toPath())) {
         Row zeile = mappe.createSheet().createRow(0);
         for (int i = 0; i < zellen.length; i++) {
            zeile.createCell(i).setCellValue(zellen[i]);
         }
         mappe.write(aus);
      }

      String[][] matrix = ExcelTextUtils.getSheetAsMatrix(datei);

      assertArrayEquals(new String[][]{{"R1", "A; B", "sagt \"Hallo\"", "C\\D", "Zeile 1\nZeile 2", "Vorgemerkt", ""}}, matrix);
   }
}
