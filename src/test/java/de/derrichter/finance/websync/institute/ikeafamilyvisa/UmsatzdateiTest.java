/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Tests für Excel-Datei, Beträge und Kartenauswahl der Ikea Family Visa (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.ExcelTextUtils;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.io.File;
import java.io.OutputStream;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class UmsatzdateiTest {
   /** @param alsText Datum als Text statt als Excel-Datum; welches von beiden die Bank liefert, ist nicht bekannt */
   private static File datei(Path ordner, boolean alsText) throws Exception {
      Path datei = ordner.resolve("Transaction.xlsx");
      try (XSSFWorkbook mappe = new XSSFWorkbook(); OutputStream ziel = Files.newOutputStream(datei)) {
         Sheet blatt = mappe.createSheet();
         CellStyle tag = mappe.createCellStyle();
         tag.setDataFormat(mappe.createDataFormat().getFormat("dd-mm-yyyy"));
         blatt.createRow(0).createCell(0).setCellValue("Max Muster");
         blatt.createRow(1).createCell(0).setCellValue("");
         for (int i = 0; i < 4; i++) {
            (i == 0 ? blatt.createRow(2) : blatt.getRow(2)).createCell(i).setCellValue("");
         }
         zeile(blatt, tag, alsText, LocalDate.of(2026, 12, 28), "Händler; Filiale 1", -1234.5);
         zeile(blatt, tag, alsText, LocalDate.of(2026, 12, 9), "Zahlungseingang", 1234567.89);
         mappe.write(ziel);
      }
      return datei.toFile();
   }

   private static void zeile(Sheet blatt, CellStyle format, boolean alsText, LocalDate datum, String text, double betrag) {
      Row zeile = blatt.createRow(blatt.getLastRowNum() + 1);
      if (alsText) {
         zeile.createCell(0).setCellValue("%02d-%02d-%d".formatted(datum.getDayOfMonth(), datum.getMonthValue(), datum.getYear()));
      } else {
         zeile.createCell(0).setCellValue(datum);
         zeile.getCell(0).setCellStyle(format);
      }
      zeile.createCell(1).setCellValue(text);
      zeile.createCell(2).setCellValue(betrag);
      zeile.createCell(3).setCellValue("");
   }

   private static void pruefe(List<Umsatztabelle.Buchung> buchungen) {
      assertEquals(2, buchungen.size());
      assertEquals(LocalDate.of(2026, 12, 28), buchungen.get(0).datum());
      assertEquals("Händler; Filiale 1", buchungen.get(0).zweck());
      assertEquals(0, new BigDecimal("-1234.5").compareTo(buchungen.get(0).betrag()));
      assertEquals(LocalDate.of(2026, 12, 9), buchungen.get(1).datum());
      assertEquals(0, new BigDecimal("1234567.89").compareTo(buchungen.get(1).betrag()));
   }

   @Test
   void liestDatumAlsTextUndAlsExcelDatum(@TempDir Path ordner) throws Exception {
      pruefe(Umsatzdatei.lies(ExcelTextUtils.getSheetAsMatrix(datei(ordner, true))));
      pruefe(Umsatzdatei.lies(ExcelTextUtils.getSheetAsMatrix(datei(ordner, false))));
   }

   @Test
   void nurDerNameHeisstKeineUmsaetze() throws Exception {
      assertTrue(Umsatzdatei.lies(new String[][]{{"Max Muster", ""}, {"", ""}, {"", "", "", "", ""}}).isEmpty());
   }

   @Test
   void unbekannteZeilenBrechenAbStattUmsaetzeAuszulassen() {
      String[] umsatz = {"28-12-2026", "Händler", "-1.0", "", ""};
      for (String[] falsch : List.of(
         new String[]{"28. Dezember", "Beispielname", "-1.0", ""}, new String[]{"28-12-2026", "Beispielname", "abc", ""},
         new String[]{"31-02-2026x", "Beispielname", "1.0", ""}, new String[]{"28-12-2026", ""}, new String[]{"12-28-2026", "Beispielname", "1.0", ""}
      )) {
         Exception fehler = assertThrows(Exception.class, () -> Umsatzdatei.lies(new String[][]{{"Max Muster", ""}, umsatz, falsch}));
         assertTrue(fehler.getMessage().contains("Zeile 3"), fehler.getMessage());
         assertFalse(fehler.getMessage().contains("Beispielname"), fehler.getMessage());
      }
   }

   @Test
   void betraegeDerSeiteUndDerDatei() {
      assertEquals(new BigDecimal("1234.50"), Umsatzdatei.betrag("€ 1.234,50"));
      assertEquals(new BigDecimal("-5.00"), Umsatzdatei.betrag("-€\u00a05,00"));
      assertEquals(new BigDecimal("-5.00"), Umsatzdatei.betrag("\u22125,00 €"));
      assertEquals(new BigDecimal("-1234.5"), Umsatzdatei.betrag("-1234.5"));
      assertThrows(NumberFormatException.class, () -> Umsatzdatei.betrag(""));
   }

   @Test
   void beiMehrerenKartenEntscheidenDieEndziffern() throws Exception {
      List<String> karten = List.of("Karte 1 **** **** **** 1111", "Karte 2 **** **** **** 0222");
      assertEquals(1, Kartenportal.karte(karten, "0000000222"));
      assertEquals(0, Kartenportal.karte(karten.subList(0, 1), "0000009999"));
      assertThrows(Exception.class, () -> Kartenportal.karte(karten, "0000009999"));
      assertThrows(Exception.class, () -> Kartenportal.karte(karten, "222"));
   }
}
