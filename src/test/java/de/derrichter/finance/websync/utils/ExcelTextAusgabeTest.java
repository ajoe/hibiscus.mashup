/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Goldene Ausgabe für das Auslesen von Excel-Kontoauszügen (.xlsx) mit XlsxTextLeser.
 * Drei Institute wandeln das erste Arbeitsblatt in Text um und parsen diesen Text weiter:
 * bankofscotland/WebPull.java (mit shrinkString), SeleniumUtils.downloadStatementAndConvert
 * (mit shrinkString, von Akbank benutzt) und barclays/WebPull_Kk.java (ohne
 * shrinkString). Der Test hält die exakte Textausgabe von POI 6 für alle heiklen Zelltypen fest,
 * damit ein Upgrade von POI – oder ein späterer Ersatz der Bibliothek – nachweisbar denselben Text
 * und damit dieselben Buchungen liefert. Alle Testdaten sind erfunden. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Iterator;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FormulaError;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ExcelTextAusgabeTest {

   /** Erfundener Kontoauszug mit allen Zelltypen, deren Textausgabe für die Buchungserkennung zählt. */
   private static final String ERWARTET_GEKURZT =
      "Datum;Betrag;Verwendungszweck;\n"
         + "05.12.2026;-1234.56;Miete Juli mit Tab;\n"
         + "06.12.2026;99.5;TRUE;\n"
         + "3+4;#DIV/0!;;\n"
         + "a;c;\n"
         + ";Sonder\"preis;Ähnlichöde übermäßig;\n";

   /** Wie oben, aber ohne shrinkString – so liest Barclays-Kreditkarte (WebPull_Kk) vor. */
   private static final String ERWARTET_ROH =
      "Datum;Betrag;Verwendungszweck;\n"
         + "05.12.2026;-1234.56;Miete   Juli\tmit  Tab;\n"
         + "06.12.2026;99.5;TRUE;\n"
         + "3+4;#DIV/0!;;\n"
         + "a;c;\n"
         + ";Sonder\"preis;Ähnlichöde  übermäßig;\n";

   @TempDir
   Path tmp;

   private File auszugSchreiben() throws Exception {
      Workbook workbook = new XSSFWorkbook();
      try {
         DataFormat formate = workbook.createDataFormat();
         CellStyle datumFormat = workbook.createCellStyle();
         datumFormat.setDataFormat(formate.getFormat("dd.mm.yyyy"));
         CellStyle betragFormat = workbook.createCellStyle();
         betragFormat.setDataFormat(formate.getFormat("#,##0.00"));

         Sheet blatt = workbook.createSheet("Blatt1");

         Row kopf = blatt.createRow(0);
         kopf.createCell(0).setCellValue("Datum");
         kopf.createCell(1).setCellValue("Betrag");
         kopf.createCell(2).setCellValue("Verwendungszweck");

         Row erster = blatt.createRow(1);
         Cell datum = erster.createCell(0);
         // fester Tag ohne Zeitanteil, damit das Ergebnis nicht von der Zeitzone abhängt
         datum.setCellValue(LocalDateTime.of(2026, 12, 5, 0, 0));
         datum.setCellStyle(datumFormat);
         Cell betrag = erster.createCell(1);
         betrag.setCellValue(-1234.56);
         betrag.setCellStyle(betragFormat);
         erster.createCell(2).setCellValue("Miete   Juli\tmit  Tab");

         Row zweiter = blatt.createRow(2);
         zweiter.createCell(0).setCellValue("06.12.2026");
         zweiter.createCell(1).setCellValue(99.5);
         zweiter.createCell(2).setCellValue(true);

         Row dritter = blatt.createRow(3);
         dritter.createCell(0).setCellFormula("3+4");
         dritter.createCell(1).setCellErrorValue(FormulaError.DIV0.getCode());
         dritter.createCell(2).setBlank();

         // Zeile mit Lücke: die mittlere Zelle fehlt, dadurch rücken die Spalten zusammen
         Row luecke = blatt.createRow(4);
         luecke.createCell(0).setCellValue("a");
         luecke.createCell(2).setCellValue("c");

         Row letzter = blatt.createRow(5);
         letzter.createCell(0).setCellValue("");
         letzter.createCell(1).setCellValue("Sonder\"preis");
         letzter.createCell(2).setCellValue("Ähnlichöde  übermäßig");

         File datei = tmp.resolve("auszug.xlsx").toFile();
         try (FileOutputStream fos = new FileOutputStream(datei)) {
            workbook.write(fos);
         }
         return datei;
      } finally {
         workbook.close();
      }
   }

   /**
    * Vergleichsbasis: liest die Datei direkt mit POI, so wie die Instituts-Klassen es vor dem Fork
    * getan haben – erst von der Platte, dann Blatt 1, jede Zelle mit cellIterator, Zellwert durch
    * Cell.toString(), getrennt durch ";" und je Zeile ein Umbruch.
    */
   private String textAuslesenMitPoi(File datei, boolean gekuerzt) throws Exception {
      Workbook workbook;
      try (FileInputStream fis = new FileInputStream(datei)) {
         workbook = new XSSFWorkbook(fis);
      }
      try {
         StringBuilder doctext = new StringBuilder();
         for (Row row : workbook.getSheetAt(0)) {
            Iterator<Cell> cellIterator = row.cellIterator();
            while (cellIterator.hasNext()) {
               Cell cell = cellIterator.next();
               doctext.append(gekuerzt ? StringCharUtils.shrinkString(cell.toString()) : cell.toString()).append(";");
            }
            doctext.append("\n");
         }
         return doctext.toString();
      } finally {
         workbook.close();
      }
   }

   /** So lesen die Institute heute: über den zentralen Helfer ExcelTextUtils. */
   private String textAuslesen(File datei, boolean gekuerzt) throws Exception {
      return ExcelTextUtils.getSheetAsText(datei, gekuerzt);
   }

   /**
    * So rechnen die Instituts-Klassen weiter: {@code String doctext = null;} und dann
    * {@code doctext = doctext + …}. In Java ergibt das am Anfang das Wort "null" – ein Fehler des
    * Originals, der absichtlich beibehalten wird, weil sich an der Ausgabe nichts ändern soll.
    */
   private static String wieDieInstitute(String excelText) {
      String doctext = null;
      if (!excelText.isEmpty()) {
         doctext = doctext + excelText;
      }
      return doctext;
   }

   @Test
   void textAusgabeDerZelltypen() throws Exception {
      String doctext = textAuslesen(auszugSchreiben(), true);

      assertEquals("05.12.2026", spalte(doctext, 1, 0), "datumsformatierte Zahl -> Text des Datumsformats");
      assertEquals("-1234.56", spalte(doctext, 1, 1), "Betrag mit Format -> Double.toString, kein Tausenderpunkt");
      assertEquals("Miete Juli mit Tab", spalte(doctext, 1, 2), "shrinkString macht aus Leerlauf und Tab ein Leerzeichen");
      assertEquals("99.5", spalte(doctext, 2, 1), "keine aufgefüllten Nachkommastellen");
      assertEquals("TRUE", spalte(doctext, 2, 2), "logischer Wert -> TRUE/FALSE");
      assertEquals("3+4", spalte(doctext, 3, 0), "Formel -> Formeltext, nicht das Ergebnis");
      assertEquals("#DIV/0!", spalte(doctext, 3, 1), "Fehlerzelle -> Fehlertext");
      assertEquals("", spalte(doctext, 3, 2), "leere Zelle -> leerer Text");
      assertEquals("a", spalte(doctext, 4, 0), "die erste Spalte bleibt an ihrem Platz");
      assertEquals("c", spalte(doctext, 4, 1), "fehlende Zelle in der Mitte: der Wert der dritten Spalte steht im zweiten Feld");
      assertEquals(ERWARTET_GEKURZT, doctext, "vollständige Textausgabe");
   }

   @Test
   void barclaysKreditkarteLaesstOhneShrinkString() throws Exception {
      File datei = auszugSchreiben();
      String roh = textAuslesen(datei, false);

      assertEquals(ERWARTET_ROH, roh, "ohne shrinkString bleiben Leerlauf und Tab in der Zelle");
      assertNotEquals(ERWARTET_GEKURZT, roh, "mit und ohne shrinkString sind nachweisbar verschiedene Texte");
      assertEquals("Miete   Juli\tmit  Tab", spalte(roh, 1, 2), "Tab überlebt ohne shrinkString");
   }

   @Test
   void excelTextUtilsLiefertDenselbenTextWiePoi() throws Exception {
      File datei = auszugSchreiben();

      assertEquals(textAuslesenMitPoi(datei, true), textAuslesen(datei, true), "mit shrinkString");
      assertEquals(textAuslesenMitPoi(datei, false), textAuslesen(datei, false), "ohne shrinkString");
   }

   @Test
   void institutsRechnungBeginntMitDemWortNull() throws Exception {
      String excelText = textAuslesen(auszugSchreiben(), true);

      assertEquals("null" + ERWARTET_GEKURZT, wieDieInstitute(excelText),
         "doctext ist in den Instituten noch null – die Ausgabe beginnt bis heute mit \"null\"");
   }

   @Test
   void leereAuswertungLiefertLeerenText() throws Exception {
      String leer = textAuslesen(leereAuswertungSchreiben(), true);

      assertEquals("", leer, "ohne Zeilen auch kein Text");
      assertNull(wieDieInstitute(leer), "bei leerem Text lassen die Institute doctext weiterhin null");
   }

   private File leereAuswertungSchreiben() throws Exception {
      Workbook workbook = new XSSFWorkbook();
      try {
         workbook.createSheet("Blatt1");
         File datei = tmp.resolve("leer.xlsx").toFile();
         try (FileOutputStream fos = new FileOutputStream(datei)) {
            workbook.write(fos);
         }
         return datei;
      } finally {
         workbook.close();
      }
   }

   @Test
   void weiterParsingEntferntAnfuehrungszeichenUndSchaerftSpalten() throws Exception {
      String doctext = textAuslesen(auszugSchreiben(), true);
      // so rufen es bankofscotland/WebPull.java und barclays/WebPull_Kk.java auf
      String[][] matrix = StringCharUtils.data2matrixArray(doctext.replace("\"", ""), '"', ';');

      assertEquals(6, matrix.length, "sechs Zeilen, die letzte wegen des Umbruchs am Ende");
      assertArrayEquals(new String[]{"Datum", "Betrag", "Verwendungszweck", ""}, matrix[0]);
      assertArrayEquals(new String[]{"05.12.2026", "-1234.56", "Miete Juli mit Tab", ""}, matrix[1]);
      assertArrayEquals(new String[]{"06.12.2026", "99.5", "TRUE", ""}, matrix[2]);
      assertArrayEquals(new String[]{"3+4", "#DIV/0!", "", ""}, matrix[3]);
      // Die Zeile mit der Lücke hat ein Feld weniger: die Spaltenzuordnung der Bank geht verloren
      assertArrayEquals(new String[]{"a", "c", ""}, matrix[4]);
      // Das Anfuehrungszeichen in "Sonder"preis" geht vor dem Parsen verloren
      assertArrayEquals(new String[]{"", "Sonderpreis", "Ähnlichöde übermäßig", ""}, matrix[5]);
   }

   /** Einzelnes Feld aus der Textausgabe (ohne das künstliche Feld hinter dem letzten Semikolon). */
   private static String spalte(String doctext, int zeile, int feld) {
      String[] spalten = doctext.split("\n", -1)[zeile].split(";", -1);
      return feld < spalten.length ? spalten[feld] : null;
   }
}
