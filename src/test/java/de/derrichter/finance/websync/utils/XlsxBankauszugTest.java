/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest erfundene Auszüge im Aufbau der drei Banken mit .xlsx (Barclays-Kreditkarte, Akbank,
 * Bank of Scotland) mit XlsxTextLeser und mit Apache POI und vergleicht jede Zelle, auch in den Schreibweisen
 * anderer Excel-Programme. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.UnaryOperator;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.streaming.SXSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class XlsxBankauszugTest {
   private static final LocalDate TAG = LocalDate.of(2026, 12, 5);

   /** Aufbau der Auszüge, wie ihn die Institute auslesen. */
   enum Bank {
      BARCLAYS(new Object[][]{
         {"Kontoübersicht"}, {}, {null, "Stand", "05.12.2026"},
         {"Referenznummer", "Buchungsdatum", "Buchungsdatum", "Betrag", "Beschreibung", "Typ", "Status"},
         {"R0001", "05.12.2026", "06.12.2026", "-1.234,56 €", "Beispielladen; Filiale \"Nord\"  Musterstadt", "Zahlung", "Berechnet"},
         {"R0002", "04.12.2026", "", "+20,00 €", "Zeile 1\nZeile 2 C\\D", "Gutschrift", "Vorgemerkt"}}),
      AKBANK(new Object[][]{
         {"Datum", "Valuta", "Beschreibung", "Währung", "Soll/Haben", "Betrag", "Saldo"},
         {"30.11.2026", "30.11.2026", "Kapitalertragsteuer; Acc.No:123 // Kirchensteuer; Acc.No:123", "EUR", "Soll", "-1,23", "1.003,33"},
         {"30.11.2026", "30.11.2026", "Tagesgeldzins  Gutschrift", "EUR", "Haben", 4.56, 1004.56}}),
      BANK_OF_SCOTLAND(new Object[][]{
         {"Buchungstag", "Wertstellung", "Umsatzart", "Verwendungszweck", "Betrag"},
         {TAG, TAG, "Überweisung", "Auszahlung & Übertrag <Sparen>", -1234567.89},
         {TAG, "05.12.2026", "Steuer", null, -0.38}});

      private final Object[][] zeilen;

      Bank(Object[][] zeilen) {
         this.zeilen = zeilen;
      }
   }

   @TempDir
   Path ordner;

   @ParameterizedTest
   @EnumSource(Bank.class)
   void gemeinsameTexteWieVonExcel(Bank bank) throws Exception {
      vergleiche(schreibe(new XSSFWorkbook(), bank));
   }

   @ParameterizedTest
   @EnumSource(Bank.class)
   void texteInDerZelleWieVonServerprogrammen(Bank bank) throws Exception {
      vergleiche(schreibe(new SXSSFWorkbook(), bank));
   }

   @ParameterizedTest
   @EnumSource(Bank.class)
   void elementeMitNamensraumPraefix(Bank bank) throws Exception {
      File datei = schreibe(new XSSFWorkbook(), bank);
      vergleiche(aendere(datei, "xl/worksheets/sheet1.xml", xml -> xml.replaceAll("<(/?)([a-zA-Z])", "<$1x:$2").replace("xmlns=", "xmlns:x=")));
   }

   @ParameterizedTest
   @EnumSource(Bank.class)
   void datumsangabenAb1904(Bank bank) throws Exception {
      File datei = schreibe(new XSSFWorkbook(), bank);
      vergleiche(aendere(datei, "xl/workbook.xml", xml -> xml.replaceFirst("<workbookPr[^>]*/>", "<workbookPr date1904=\"true\"/>")));
   }

   @Test
   void maskierteSteuerzeichenImText() throws Exception {
      File datei = schreibe(new XSSFWorkbook(), Bank.BARCLAYS);
      vergleiche(aendere(datei, "xl/sharedStrings.xml", xml -> xml.replace("Zeile 1", "Zeile 1_x000D_").replace("Zahlung", "Zah_x005F_x0041_lung")));
      File inDerZelle = schreibe(new SXSSFWorkbook(), Bank.BARCLAYS);
      vergleiche(aendere(inDerZelle, "xl/worksheets/sheet1.xml", xml -> xml.replace("Zeile 1", "Zeile 1_x000D_")));
   }

   @Test
   void zelleMitLeeremWert() throws Exception {
      for (String zelle : List.of("<c r=\"B1\"><v></v></c>", "<c r=\"B1\"><v/></c>", "<c r=\"B1\" t=\"n\"><v/></c>", "<c r=\"B1\" t=\"n\"/>", "<c r=\"B1\"/>",
         "<c r=\"B1\" t=\"str\"/>", "<c r=\"B1\" t=\"str\"><v></v></c>", "<c r=\"B1\" t=\"inlineStr\"/>", "<c r=\"B1\" t=\"s\"/>", "<c r=\"B1\" t=\"e\"><v>#N/A</v></c>",
         "<c r=\"B1\" t=\"str\"><f>A1</f><v>x</v></c>", "<c r=\"B1\" t=\"inlineStr\"><v>x</v></c>", "<c r=\"B1\"><v> 12.50 </v></c>")) {
         File datei = schreibe(new XSSFWorkbook(), Bank.AKBANK);
         vergleiche(aendere(datei, "xl/worksheets/sheet1.xml", xml -> xml.replaceFirst("<c r=\"B1\".*?</c>", zelle)));
      }
   }

   @Test
   void leerzeichenOhneAusdruecklichenVermerk() throws Exception {
      File datei = schreibe(new XSSFWorkbook(), Bank.AKBANK);
      vergleiche(aendere(datei, "xl/sharedStrings.xml", xml -> xml.replace(">Datum<", ">  Datum \r\n <")));
   }

   private static void vergleiche(File datei) throws IOException {
      assertEquals(mitPoi(datei).toString(), XlsxTextLeser.getZellen(datei).toString());
   }

   private static List<List<String>> mitPoi(File datei) throws IOException {
      List<List<String>> blatt = new ArrayList<>();
      try (InputStream quelle = Files.newInputStream(datei.toPath()); Workbook mappe = new XSSFWorkbook(quelle)) {
         for (Row row : mappe.getSheetAt(0)) {
            List<String> zeile = new ArrayList<>();
            for (Cell zelle : row) {
               zeile.add(zelle.toString());
            }
            blatt.add(zeile);
         }
      }
      return blatt;
   }

   private File schreibe(Workbook neu, Bank bank) throws IOException {
      Path datei = Files.createTempFile(this.ordner, "auszug", ".xlsx");
      try (Workbook mappe = neu; OutputStream ziel = Files.newOutputStream(datei)) {
         CellStyle datum = mappe.createCellStyle();
         datum.setDataFormat(mappe.createDataFormat().getFormat("dd.mm.yyyy"));
         Sheet blatt = mappe.createSheet("Umsätze");
         for (int i = 0; i < bank.zeilen.length; i++) {
            Row zeile = blatt.createRow(i);
            for (int spalte = 0; spalte < bank.zeilen[i].length; spalte++) {
               Object wert = bank.zeilen[i][spalte];
               if (wert instanceof LocalDate tag) {
                  zeile.createCell(spalte).setCellValue(tag);
                  zeile.getCell(spalte).setCellStyle(datum);
               } else if (wert instanceof Double zahl) {
                  zeile.createCell(spalte).setCellValue(zahl);
               } else if (wert != null) {
                  zeile.createCell(spalte).setCellValue(wert.toString());
               }
            }
         }
         mappe.write(ziel);
      }
      return datei.toFile();
   }

   /** Schreibt die Datei mit einem geänderten Teil neu, so wie ihn ein anderes Programm erzeugt hätte. */
   private File aendere(File datei, String teil, UnaryOperator<String> aenderung) throws IOException {
      Path neu = Files.createTempFile(this.ordner, "geaendert", ".xlsx");
      boolean geaendert = false;
      try (ZipFile alt = new ZipFile(datei); ZipOutputStream ziel = new ZipOutputStream(Files.newOutputStream(neu))) {
         for (ZipEntry eintrag : Collections.list(alt.entries())) {
            byte[] inhalt = alt.getInputStream(eintrag).readAllBytes();
            if (eintrag.getName().equals(teil)) {
               String vorher = new String(inhalt, StandardCharsets.UTF_8);
               String nachher = aenderung.apply(vorher);
               geaendert = !nachher.equals(vorher);
               inhalt = nachher.getBytes(StandardCharsets.UTF_8);
            }
            ziel.putNextEntry(new ZipEntry(eintrag.getName()));
            ziel.write(inhalt);
         }
      }
      assertTrue(geaendert, teil + " wurde nicht geändert");
      return neu.toFile();
   }
}
