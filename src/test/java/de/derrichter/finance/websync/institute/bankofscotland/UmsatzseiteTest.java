/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.20): Tests für die Umsatzdatei der Bank of Scotland (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bankofscotland;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.bankofscotland.Umsatzseite.Buchung;
import de.derrichter.finance.websync.utils.ExcelTextUtils;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UmsatzseiteTest {
   private static final String KOPF = "Buchungstag;Wertstellung;Umsatzart;Verwendungszweck;Betrag;\n";

   private static void zeile(Sheet blatt, String buchung, String art, String zweck, double betrag) {
      Row zeile = blatt.createRow(blatt.getLastRowNum() + 1);
      zeile.createCell(0).setCellValue(buchung);
      zeile.createCell(1).setCellValue(buchung);
      zeile.createCell(2).setCellValue(art);
      if (zweck != null) {
         zeile.createCell(3).setCellValue(zweck);
      }
      zeile.createCell(4).setCellValue(betrag);
   }

   private static File beispieldatei(Path ordner) throws IOException {
      Path datei = ordner.resolve("Umsätze_1.xlsx");
      try (XSSFWorkbook mappe = new XSSFWorkbook(); OutputStream ziel = Files.newOutputStream(datei)) {
         Sheet blatt = mappe.createSheet();
         Row kopf = blatt.createRow(0);
         String[] titel = KOPF.trim().split(";");
         for (int i = 0; i < titel.length; i++) {
            kopf.createCell(i).setCellValue(titel[i]);
         }
         zeile(blatt, "02.12.2026", "Gutschrift", "Sparen; Dezember", 100.0);
         zeile(blatt, "01.12.2026", "Überweisung", "Auszahlung auf Referenzkonto", -1234567.89);
         zeile(blatt, "30.11.2026", "Zinsen", "", 1.5);
         zeile(blatt, "30.11.2026", "Steuer", null, -0.38);
         mappe.write(ziel);
      }
      return datei.toFile();
   }

   @Test
   void liestDieExcelDateiMitVorzeichenUndLeeremZweck(@TempDir Path ordner) throws Exception {
      File datei = beispieldatei(ordner);
      List<Buchung> erwartet = List.of(
         new Buchung(LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 2), "Gutschrift", "Sparen; Dezember", new BigDecimal("100.0")),
         new Buchung(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), "Überweisung", "Auszahlung auf Referenzkonto", new BigDecimal("-1234567.89")),
         new Buchung(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 30), "Zinsen", "", new BigDecimal("1.5")),
         new Buchung(LocalDate.of(2026, 11, 30), LocalDate.of(2026, 11, 30), "Steuer", "", new BigDecimal("-0.38"))
      );
      for (String eigenerLeser : List.of("false", "true")) {
         System.setProperty(ExcelTextUtils.KEY_XLSX_EIGENER_LESER, eigenerLeser);
         try {
            List<Buchung> gelesen = Umsatzseite.lies(ExcelTextUtils.getSheetAsText(datei, ExcelTextUtils.Format.XLSX, true));
            assertEquals(erwartet.toString().replace("100.0", "100"), gelesen.toString().replace("100.0", "100").replaceAll("-1\\.23456789E\\+?6", "-1234567.89"));
            assertEquals(0, gelesen.get(1).betrag().compareTo(erwartet.get(1).betrag()));
         } finally {
            System.clearProperty(ExcelTextUtils.KEY_XLSX_EIGENER_LESER);
         }
      }
   }

   @Test
   void andererAufbauOderUnlesbarerBetragBrichtAb() {
      assertThrows(Exception.class, () -> Umsatzseite.lies("Datum;Text;Betrag;\n01.12.2026;Beispiel;1.0;\n"));
      Exception fehler = assertThrows(Exception.class, () -> Umsatzseite.lies(KOPF + "01.12.2026;01.12.2026;Gutschrift;Beispielname;abc;\n"));
      assertTrue(fehler.getMessage().contains("01.12.2026"), fehler.getMessage());
      assertFalse(fehler.getMessage().contains("Beispielname"), fehler.getMessage());
      assertThrows(Exception.class, () -> Umsatzseite.lies(KOPF + "01.12.2026;01.12.2026;Gutschrift;\n"));
   }

   @Test
   void unlesbaresDatumBrichtAbStattUmsaetzeAuszulassen() {
      assertThrows(Exception.class, () -> Umsatzseite.lies(KOPF + "15-Juni-2026;15-Juni-2026;Gutschrift;Beispiel;1.0;\n"));
   }

   @Test
   void fehlenderKontostandWirdNurHergeleitetWennErSicherIst() throws Exception {
      BigDecimal leer = new BigDecimal("0.00");
      BigDecimal betrag = new BigDecimal("12.50");
      assertEquals(0, Umsatzseite.leiteHer(leer, null).signum());
      assertEquals(0, Umsatzseite.leiteHer(betrag, leer).signum(), "nur Festgeld");
      assertEquals(betrag, Umsatzseite.leiteHer(betrag, new BigDecimal("12.5")));
      assertNull(Umsatzseite.leiteHer(betrag, new BigDecimal("2.50")));
      assertNull(Umsatzseite.leiteHer(betrag, null));
      assertNull(Umsatzseite.leiteHer(null, betrag));
      assertEquals(leer, Umsatzseite.summe(Umsatzseite.lies(
         KOPF + "03.12.2026;03.12.2026;Überweisung;A;-0.3;\n02.12.2026;02.12.2026;Gutschrift;B;0.1;\n01.12.2026;01.12.2026;Gutschrift;C;0.2;\n"
      )));
   }

   @Test
   void tabelleNurMitUmsaetzenAusDemZeitraum() throws Exception {
      List<Buchung> buchungen = Umsatzseite.lies(
         KOPF + "03.12.2026;04.12.2026;Gutschrift;A;1.0;\n02.12.2026;02.12.2026;Zinsen;;2.5;\n01.12.2026;01.12.2026;Gutschrift;C;3.0;\n"
      );
      List<? extends List<Object>> tabelle = Umsatzseite.alsTabelle(buchungen, LocalDate.of(2026, 12, 2), LocalDate.of(2026, 12, 3));
      assertEquals(2, tabelle.size());
      List<Object> zeile = tabelle.get(1);
      assertEquals(20, zeile.size());
      assertEquals(2.5, zeile.get(2));
      assertEquals("Zinsen", zeile.get(5));
      assertEquals("", zeile.get(6));
      assertEquals(2, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }

   @Test
   void gesamtzahlAusDerBlaetterzeile() {
      assertEquals(1253, Umsatzseite.anzahl("1 - 50 von 1.253", 50));
      assertEquals(7, Umsatzseite.anzahl("", 7));
   }
}
