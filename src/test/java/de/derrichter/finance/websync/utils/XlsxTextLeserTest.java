/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Vergleicht den eigenen .xlsx-Leser XlsxTextLeser Zell für Zell mit Apache POI –
 * über alle Zellarten und alle eingebauten sowie viele eigenen Zellformate. Damit ist abgesichert,
 * dass das Plugin die Excel-Auswertungen der Institute auch ohne die großen Excel-Bibliotheken
 * genauso liest wie vorher.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.poi.hssf.usermodel.HSSFDataFormat;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.DataFormat;
import org.apache.poi.ss.usermodel.FormulaError;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFFont;
import org.apache.poi.xssf.usermodel.XSSFRichTextString;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prüft {@link XlsxTextLeser} gegen Apache POI: Was POI als Zelltext liefert, muss der eigene Leser
 * ebenfalls liefern – sonst lesen die Institute ihre Kontoauszüge anders als vorher.
 */
class XlsxTextLeserTest {

   @TempDir
   Path tmp;

   /** Werte, die mit Zellformaten zusammenspielen: Datum, Nachkommastellen, Null, Negatives, Klein. */
   private static final double[] WERTE = new double[] {46361.0, -1234.5678, 0.0, 1.5, 1234567.891, 1E-7, 1E20};

   // --------------------------------------------------------------------------------------------
   // Zellarten
   // --------------------------------------------------------------------------------------------

   @Test
   void eigenerLeserLiefertBeiAllenZellartenDenTextVonPoi() throws Exception {
      File datei = tmp.resolve("zellarten.xlsx").toFile();
      try (XSSFWorkbook workbook = new XSSFWorkbook()) {
         Sheet blaett = workbook.createSheet("Blatt1");
         CellStyle datum = stil(workbook, "dd.mm.yyyy");

         // erste Zeile: alle Zellarten, wie die Institute sie in Auswertungen antreffen
         Row zeile = blaett.createRow(0);
         setze(zeile, 0, zelle -> zelle.setCellValue("Kontoauszug"));
         setze(zeile, 1, zelle -> zelle.setCellValue("Sonderzeichen äöüÄÖÜß &<>\"'"));
         setze(zeile, 2, zelle -> zelle.setCellValue("  Rand mit Leerzeichen  "));
         setze(zeile, 3, zelle -> zelle.setCellValue(""));
         setze(zeile, 4, zelle -> zelle.setCellValue(1234.5678));
         setze(zeile, 5, zelle -> zelle.setCellValue(-1234.5678));
         setze(zeile, 6, zelle -> zelle.setCellValue(0.0));
         setze(zeile, 7, zelle -> {
            zelle.setCellValue(46361.0);
            zelle.setCellStyle(datum);
         });
         setze(zeile, 8, zelle -> zelle.setCellValue(true));
         setze(zeile, 9, zelle -> zelle.setCellValue(false));
         setze(zeile, 10, zelle -> zelle.setCellFormula("3+4"));
         setze(zeile, 11, zelle -> zelle.setCellFormula("SUM(B1:B9)"));
         setze(zeile, 12, zelle -> zelle.setCellErrorValue(FormulaError.DIV0.getCode()));
         setze(zeile, 13, zelle -> zelle.setCellErrorValue(FormulaError.NAME.getCode()));
         setze(zeile, 14, zelle -> zelle.setCellValue(gemeinsamerTextMitZweiLaufen(workbook)));
         setze(zeile, 15, zelle -> zelle.setCellStyle(datum)); // ohne Inhalt, aber mit Format

         // zweite Zeile: Lücke in der Mitte – die Zellen dahinter rücken nicht nach
         Row lueckenhaft = blaett.createRow(1);
         setze(lueckenhaft, 0, zelle -> zelle.setCellValue("a"));
         setze(lueckenhaft, 2, zelle -> zelle.setCellValue("c"));

         // dritte Zeile: ganz ohne Zellen
         blaett.createRow(2);

         // vierte Zeile: Text, der wie eine Zahl aussieht
         Row lang = blaett.createRow(3);
         setze(lang, 0, zelle -> zelle.setCellValue("0012345"));
         setze(lang, 1, zelle -> zelle.setCellValue("46361.0"));

         schreibe(workbook, datei);
      }

      vergleicheAlleZeilen(zellenMitPoi(datei), XlsxTextLeser.getZellen(datei), "Zellarten");
   }

   // --------------------------------------------------------------------------------------------
   // Zellformate
   // --------------------------------------------------------------------------------------------

   @Test
   void eigenerLeserLiefertBeiJedemEingebautenZellformatDenTextVonPoi() throws Exception {
      List<String> eingebaut = HSSFDataFormat.getBuiltinFormats();

      File datei = tmp.resolve("eingebaute-formate.xlsx").toFile();
      try (XSSFWorkbook workbook = new XSSFWorkbook()) {
         Sheet blaett = workbook.createSheet("Blatt1");

         int zeilennummer = 0;
         for (int index = 0; index < eingebaut.size(); index++) {
            if (eingebaut.get(index) == null) {
               continue; // diesen Index gibt es in der Tabelle nicht
            }
            CellStyle stil = workbook.createCellStyle();
            stil.setDataFormat((short) index);
            Row zeile = blaett.createRow(zeilennummer++);
            for (int spalte = 0; spalte < WERTE.length; spalte++) {
               final double wert = WERTE[spalte];
               setze(zeile, spalte, zelle -> {
                  zelle.setCellValue(wert);
                  zelle.setCellStyle(stil);
               });
            }
         }

         schreibe(workbook, datei);
      }

      List<List<String>> poi = zellenMitPoi(datei);
      List<List<String>> eigener = XlsxTextLeser.getZellen(datei);
      int zeilennummer = 0;
      for (int index = 0; index < eingebaut.size(); index++) {
         if (eingebaut.get(index) == null) {
            continue;
         }
         vergleicheZeile(poi, eigener, "eingebautes Format " + index + " \"" + eingebaut.get(index) + "\"",
            zeilennummer++);
      }
   }

   @Test
   void eigenerLeserLiefertBeiJedemEigenenZellformatDenTextVonPoi() throws Exception {
      String[] eigene = {"General", "#,##0.00", "0.00", "#,##0", "0.00;-0.00", "0.00_);(0.00)", "0%", "0.00%",
         "0.00E+00", "#,##0.00 €", "\"Tag\" dd.mm.yyyy", "dd.mm.yyyy", "d.m.yy", "dd/mm/yyyy", "yyyy-mm-dd",
         "dd.mm.yyyy hh:mm", "hh:mm", "hh:mm:ss", "dd.mmmm yyyy", "d mmm yy", "m/d/yy h:mm", "mm:ss", "[h]:mm",
         "d\". \"mm\". \"yyyy", "@", "dd.mm.@ \"Uhr\""};

      File datei = tmp.resolve("eigene-formate.xlsx").toFile();
      try (XSSFWorkbook workbook = new XSSFWorkbook()) {
         Sheet blaett = workbook.createSheet("Blatt1");
         DataFormat formate = workbook.createDataFormat();

         for (int zeilennummer = 0; zeilennummer < eigene.length; zeilennummer++) {
            CellStyle stil = workbook.createCellStyle();
            stil.setDataFormat(formate.getFormat(eigene[zeilennummer]));
            Row zeile = blaett.createRow(zeilennummer);
            for (int spalte = 0; spalte < WERTE.length; spalte++) {
               final double wert = WERTE[spalte];
               setze(zeile, spalte, zelle -> {
                  zelle.setCellValue(wert);
                  zelle.setCellStyle(stil);
               });
            }
         }

         schreibe(workbook, datei);
      }

      List<List<String>> poi = zellenMitPoi(datei);
      List<List<String>> eigener = XlsxTextLeser.getZellen(datei);
      for (int zeilennummer = 0; zeilennummer < eigene.length; zeilennummer++) {
         vergleicheZeile(poi, eigener, "eigenes Format \"" + eigene[zeilennummer] + "\"", zeilennummer);
      }
   }

   // --------------------------------------------------------------------------------------------
   // Von Hand geschriebene Dateien
   // --------------------------------------------------------------------------------------------

   @Test
   void eigenerLeserLiestEineVonHandGeschriebeneDatei() throws Exception {
      Map<String, String> teile = new LinkedHashMap<>();
      teile.put("[Content_Types].xml",
         "<?xml version=\"1.0\"?><Types xmlns=\"http://schemas.openxmlformats.org/package/2006/content-types\"/>");
      // Über die Reihenfolge in workbook.xml entscheidet sich, welches Blatt das erste ist – nicht
      // über den Dateiname im ZIP. Das Ziel der Beziehung ist hier absolut angegeben.
      teile.put("xl/workbook.xml", "<?xml version=\"1.0\"?><workbook xmlns=\"http://schemas.openxmlformats.org/"
         + "spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/"
         + "relationships\"><sheets><sheet name=\"Zweit\" sheetId=\"2\" r:id=\"rId9\"/>"
         + "<sheet name=\"Erst\" sheetId=\"1\" r:id=\"rId7\"/></sheets></workbook>");
      teile.put("xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\"?><Relationships xmlns=\"http://"
         + "schemas.openxmlformats.org/package/2006/relationships\">"
         + "<Relationship Id=\"rId9\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
         + "relationships/worksheet\" Target=\"worksheets/sheet2.xml\"/>"
         + "<Relationship Id=\"rId7\" Type=\"http://schemas.openxmlformats.org/officeDocument/2006/"
         + "relationships/worksheet\" Target=\"/xl/worksheets/sheet1.xml\"/></Relationships>");
      teile.put("xl/styles.xml",
         "<?xml version=\"1.0\"?><styleSheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<numFmts count=\"1\"><numFmt numFmtId=\"164\" formatCode=\"dd.mm.yyyy\"/></numFmts>"
            + "<cellXfs count=\"2\"><xf numFmtId=\"0\"/><xf numFmtId=\"164\"/></cellXfs></styleSheet>");
      // Gemeinsamer Text mit Aussprache-Hinweis (<rPh>) und aufgeteilter Text in zwei Stücken.
      teile.put("xl/sharedStrings.xml",
         "<?xml version=\"1.0\"?><sst xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<si><t>Bank</t><rPh sb=\"0\" eb=\"4\"><t>Banken</t></rPh></si>"
            + "<si><r><t>Hibiscus </t></r><r><t>Mashup</t></r></si></sst>");
      // Das gemeinte Blatt ist das zweite: Die Mappe nennt es zuerst, ihr Dateiname lautet anders.
      teile.put("xl/worksheets/sheet1.xml",
         "<?xml version=\"1.0\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<sheetData><row r=\"1\"><c t=\"inlineStr\"><is><t>das falsche Blatt</t></is></c>"
            + "</row></sheetData></worksheet>");
      // Zeilen in anderer Reihenfolge, Zellen ohne r-Angabe, Text in der Zelle, Zahl ohne Wert.
      teile.put("xl/worksheets/sheet2.xml",
         "<?xml version=\"1.0\"?><worksheet xmlns=\"http://schemas.openxmlformats.org/spreadsheetml/2006/main\">"
            + "<dimension ref=\"A1:D20\"/><sheetViews/><sheetData>"
            + "<row r=\"5\"><c r=\"A5\" t=\"s\"><v>0</v></c><c r=\"C5\"><v>46361</v></c>"
            + "<c s=\"1\"><v>46361</v></c></row>"
            + "<row r=\"2\"><c t=\"inlineStr\"><is><t>Inlin</t><t>eText</t></is></c>"
            + "<c t=\"b\"><v>1</v></c><c t=\"str\"><v>cached</v></c><c t=\"e\"><v>7</v></c></row>"
            + "<row r=\"3\"><c t=\"n\"/><c r=\"B3\" t=\"s\"><v>1</v></c>"
            + "<c r=\"C3\" t=\"inlineStr\"><is><t xml:space=\"preserve\"> Rand </t></is></c></row>"
            + "</sheetData></worksheet>");

      File datei = xlsxSchreiben("von-hand.xlsx", teile);

      List<List<String>> erwartet = new ArrayList<>();
      // Zeile 2 – steht in der Datei zuerst, wird aber nach ihrer Nummer einsortiert
      erwartet.add(List.of("InlineText", "TRUE", "cached", "#DIV/0!"));
      // Zeile 3: Zahl ohne Wert ist die Null, gemeinsamer Text, Text mit Leerzeichen
      erwartet.add(List.of("0.0", "Hibiscus Mashup", " Rand "));
      // Zeile 5: gemeinsamer Text ohne Aussprache-Hinweis, Zahl, Zahl mit Datumsformat
      erwartet.add(List.of("Bank", "46361.0", "05.12.2026"));

      assertEquals(erwartet, XlsxTextLeser.getZellen(datei));
   }

   @Test
   void eigenerLeserLehntDateienAbDieKeineArbeitsmappeSind() throws Exception {
      File datei = tmp.resolve("keine-mappe.xlsx").toFile();
      try (OutputStream out = new FileOutputStream(datei)) {
         out.write("das hier ist keine .xlsx".getBytes(StandardCharsets.UTF_8));
      }

      assertThrows(IOException.class, () -> XlsxTextLeser.getZellen(datei));
   }

   @Test
   void eigenerLeserFindetEinFehlendesArbeitsblatt() throws Exception {
      Map<String, String> teile = new LinkedHashMap<>();
      teile.put("xl/workbook.xml", "<?xml version=\"1.0\"?><workbook xmlns=\"http://schemas.openxmlformats.org/"
         + "spreadsheetml/2006/main\" xmlns:r=\"http://schemas.openxmlformats.org/officeDocument/2006/"
         + "relationships\"><sheets><sheet name=\"Blatt1\" sheetId=\"1\" r:id=\"rId1\"/></sheets></workbook>");
      teile.put("xl/_rels/workbook.xml.rels", "<?xml version=\"1.0\"?><Relationships xmlns=\"http://"
         + "schemas.openxmlformats.org/package/2006/relationships\"><Relationship Id=\"rId1\" "
         + "Target=\"worksheets/fehlend.xml\"/></Relationships>");

      IOException fehler = assertThrows(IOException.class,
         () -> XlsxTextLeser.getZellen(xlsxSchreiben("fehlend.xlsx", teile)));
      assertTrue(fehler.getMessage().contains("fehlt"), "unerwartete Meldung: " + fehler.getMessage());
   }

   /** Der Helfer muss denselben Text liefern wie POI, wenn der eigene Leser eingeschaltet ist. */
   @Test
   void hilferLiefertMitEigenemLeserDenTextVonPoi() throws Exception {
      File datei = tmp.resolve("hilfer.xlsx").toFile();
      try (XSSFWorkbook workbook = new XSSFWorkbook()) {
         Sheet blaett = workbook.createSheet("Blatt1");
         Row zeile = blaett.createRow(0);
         setze(zeile, 0, zelle -> zelle.setCellValue("Datum"));
         setze(zeile, 1, zelle -> {
            zelle.setCellValue(46361.0);
            zelle.setCellStyle(stil(workbook, "dd.mm.yyyy"));
         });
         setze(zeile, 2, zelle -> zelle.setCellValue(-1234.5678));
         schreibe(workbook, datei);
      }

      String mitPoi = ExcelTextUtils.getSheetAsText(datei, ExcelTextUtils.Format.XLSX, false);
      String mitEigenemLeser;
      System.setProperty("xlsx.eigener.leser", "true");
      try {
         mitEigenemLeser = ExcelTextUtils.getSheetAsText(datei, ExcelTextUtils.Format.XLSX, false);
      } finally {
         System.clearProperty("xlsx.eigener.leser");
      }

      assertEquals("Datum;05.12.2026;-1234.5678;\n", mitPoi, "POI liest wie bisher");
      assertEquals(mitPoi, mitEigenemLeser, "der eigene Leser muss denselben Text liefern wie POI");
   }

   /**
    * Der Schalter steht standardmäßig auf POI. In den Unit-Tests läuft kein Jameica, also ist die auf der
    * Einstellungsseite gespeicherte Einstellung nicht lesbar – genau dieser Fall muss auf die
    * Systemeigenschaft und zuletzt auf POI zurückfallen.
    */
   @Test
   void eigenerLeserIstStandardmaessigAus() {
      assertFalse(ExcelTextUtils.isEigenerLeser(), "ohne Einstellung und ohne Systemeigenschaft liest POI");

      System.setProperty(ExcelTextUtils.KEY_XLSX_EIGENER_LESER, "true");
      assertTrue(ExcelTextUtils.isEigenerLeser(), "die Systemeigenschaft schaltet den eigenen Leser ein");

      System.setProperty(ExcelTextUtils.KEY_XLSX_EIGENER_LESER, "false");
      assertFalse(ExcelTextUtils.isEigenerLeser(), "mit false liest wieder POI");

      System.clearProperty(ExcelTextUtils.KEY_XLSX_EIGENER_LESER);
      assertFalse(ExcelTextUtils.isEigenerLeser(), "nach dem Löschen der Systemeigenschaft wieder POI");
   }

   // --------------------------------------------------------------------------------------------
   // Helfer
   // --------------------------------------------------------------------------------------------

   /** Liest mit POI – die Referenz, an der sich der eigene Leser messen muss. */
   private static List<List<String>> zellenMitPoi(File datei) throws IOException {
      List<List<String>> blatt = new ArrayList<>();
      try (FileInputStream fis = new FileInputStream(datei); Workbook workbook = new XSSFWorkbook(fis)) {
         for (Row row : workbook.getSheetAt(0)) {
            List<String> zeile = new ArrayList<>();
            for (Iterator<Cell> zellen = row.cellIterator(); zellen.hasNext();) {
               zeile.add(zellen.next().toString());
            }
            blatt.add(zeile);
         }
      }
      return blatt;
   }

   private void vergleicheAlleZeilen(List<List<String>> poi, List<List<String>> eigener, String beschreibung) {
      assertEquals(poi.size(), eigener.size(), beschreibung + ": unterschiedlich viele Zeilen");
      for (int zeile = 0; zeile < poi.size(); zeile++) {
         vergleiche(poi.get(zeile), eigener.get(zeile), beschreibung + ", Zeile " + (zeile + 1));
      }
   }

   private void vergleicheZeile(List<List<String>> poi, List<List<String>> eigener, String beschreibung, int zeile) {
      assertTrue(zeile < poi.size(), beschreibung + ": POI hat weniger Zeilen als erwartet");
      assertTrue(zeile < eigener.size(), beschreibung + ": der eigene Leser hat weniger Zeilen als erwartet");
      vergleiche(poi.get(zeile), eigener.get(zeile), beschreibung);
   }

   private void vergleiche(List<String> poi, List<String> eigener, String beschreibung) {
      assertEquals(poi.size(), eigener.size(),
         beschreibung + ": unterschiedlich viele Zellen – POI " + poi + " / eigener Leser " + eigener);
      for (int spalte = 0; spalte < poi.size(); spalte++) {
         assertEquals(poi.get(spalte), eigener.get(spalte),
            beschreibung + ", Spalte " + (spalte + 1) + " (Wert " + WERTE[Math.min(spalte, WERTE.length - 1)] + ")");
      }
   }

   private interface SetzeZelle {
      void setze(Cell zelle);
   }

   private static void setze(Row zeile, int spalte, SetzeZelle inhalt) {
      inhalt.setze(zeile.createCell(spalte));
   }

   /** Gemeinsamer Text mit zwei Schriftläufen – POI schreibt ihn als zwei {@code <t>}-Stücke. */
   private static XSSFRichTextString gemeinsamerTextMitZweiLaufen(XSSFWorkbook workbook) {
      XSSFRichTextString text = new XSSFRichTextString("Hibiscus Mashup");
      XSSFFont fett = workbook.createFont();
      fett.setBold(true);
      text.applyFont(0, 8, fett);
      return text;
   }

   private static CellStyle stil(Workbook workbook, String formatkette) {
      CellStyle stil = workbook.createCellStyle();
      stil.setDataFormat(workbook.createDataFormat().getFormat(formatkette));
      return stil;
   }

   private static void schreibe(Workbook workbook, File datei) throws IOException {
      try (FileOutputStream fos = new FileOutputStream(datei)) {
         workbook.write(fos);
      }
   }

   private File xlsxSchreiben(String name, Map<String, String> teile) throws IOException {
      File datei = tmp.resolve(name).toFile();
      try (ZipOutputStream zip = new ZipOutputStream(new FileOutputStream(datei), StandardCharsets.UTF_8)) {
         for (Map.Entry<String, String> teil : teile.entrySet()) {
            zip.putNextEntry(new ZipEntry(teil.getKey()));
            zip.write(teil.getValue().getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
         }
      }
      return datei;
   }
}
