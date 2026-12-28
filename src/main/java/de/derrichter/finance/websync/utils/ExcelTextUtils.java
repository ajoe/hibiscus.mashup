/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Liest das erste Arbeitsblatt eines Excel-Kontoauszugs (.xls oder .xlsx) in dasselbe
 * strichpunkt-getrennte Textformat, das die Institute weiterverarbeiten. Der Ablauf war dreimal
 * gleich in Barclays (WebPull_Kk, XSSF ohne shrinkString), Bank of Scotland (WebPull, HSSF mit
 * shrinkString) und SeleniumUtils.downloadStatementAndConvert (HSSF/XSSF mit shrinkString, von
 * Akbank benutzt) enthalten und liegt hier zentral, damit ein Austausch des Excel-Lesers nur eine
 * Stelle angeht. Ausgabe unverändert: Blatt 1, jede vorhandene Zelle in Spaltenreihenfolge, der
 * Zellwert durch Cell.toString(), die Felder durch ";" getrennt und je Zeile ein Umbruch.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.apache.poi.hssf.usermodel.HSSFWorkbook;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;

public class ExcelTextUtils {

   /** Schlüssel für den eigenen .xlsx-Leser: in den Plugin-Einstellungen und als Systemeigenschaft. */
   public static final String KEY_XLSX_EIGENER_LESER = "xlsx.eigener.leser";

   /** Excel-Dateiformat der heruntergeladenen Auswertung. */
   public enum Format {
      /** BIFF8 (.xls), bis 1.0.19 für Bank of Scotland. */
      XLS,
      /** Office-Open-XML (.xlsx), liest Barclays-Kreditkarte, Akbank und Bank of Scotland. */
      XLSX
   }

   /**
    * Ob eine .xlsx-Auswertung von {@link XlsxTextLeser} statt mit Apache POI gelesen wird. Einschaltbar auf
    * der Einstellungsseite des Plugins (Datei -&gt; Einstellungen -&gt; Mashup, dort gespeichert) oder beim Start
    * von Jameica mit {@code -Dxlsx.eigener.leser=true}.
    *
    * <p>Eine gespeicherte Einstellung gewinnt; ohne gespeicherte Einstellung entscheidet die
    * Systemeigenschaft. Standard ist false – der eigene Leser ist experimentell, bis Nutzer den Abruf mit
    * echten Kontoauszügen bestätigt haben. Erst dann kann die Voreinstellung umgestellt und poi-ooxml aus
    * dem Plugin genommen werden (siehe {@link XlsxTextLeser}).
    */
   public static boolean isEigenerLeser() {
      try {
         String gespeichert = new Settings(ExcelTextUtils.class).getString(KEY_XLSX_EIGENER_LESER, null);
         if (gespeichert != null) {
            return Boolean.parseBoolean(gespeichert);
         }
      } catch (Exception e) { // NOPMD - ohne gestartetes Jameica wirft Settings je nach Lage verschiedene Laufzeitfehler
         // Ohne gestartetes Jameica gibt es keine Einstellungen – zum Beispiel in Unit-Tests. Dann gilt
         // allein die Systemeigenschaft, die den Weg auch ohne Jameica einschaltet.
         Logger.debug("[WebSync:ExcelTextUtils] keine Einstellungen lesbar, nutze Systemeigenschaft "
            + KEY_XLSX_EIGENER_LESER);
      }

      return Boolean.parseBoolean(System.getProperty(KEY_XLSX_EIGENER_LESER, "false"));
   }

   /** Speichert den Schalter von der Einstellungsseite (siehe {@link #isEigenerLeser()}). */
   public static void setEigenerLeser(boolean aktivieren) {
      new Settings(ExcelTextUtils.class).setAttribute(KEY_XLSX_EIGENER_LESER, aktivieren);
   }

   /**
    * Liest das erste Arbeitsblatt und gibt den Text zurück, den die Institute parsen: je Zeile eine
    * Zeile Text, je gefundener Zelle ihr Text gefolgt von einem Semikolon, am Zeilenende ein Umbruch.
    *
    * @param datei
    *           die heruntergeladene Auswertung
    * @param format
    *           ".xls" oder ".xlsx" – es wird wie bisher anhand der Endung gelesen, nicht anhand des
    *           Inhalts
    * @param mitShrinkString
    *           true: Leerlauffolgen und Tabulatoren in einer Zelle werden auf ein Leerzeichen
    *           zusammengezogen (Bank of Scotland, Akbank); false: der Zelltext bleibt unverändert
    *           (Barclays-Kreditkarte)
    * @return der Text des ersten Arbeitsblatts
    * @throws Exception
    *            bei einer unlesbaren oder beschädigten Datei
    */
   public static String getSheetAsText(File datei, Format format, boolean mitShrinkString) throws Exception {
      boolean eigenerLeser = format == Format.XLSX && isEigenerLeser();
      if (eigenerLeser) {
         Logger.debug("[WebSync:ExcelTextUtils] .xlsx wird von XlsxTextLeser gelesen (ohne poi-ooxml)");
      }

      List<List<String>> zellen = eigenerLeser ? XlsxTextLeser.getZellen(datei)
         : zellenMitPoi(datei, format);

      StringBuilder doctext = new StringBuilder();
      for (List<String> zeile : zellen) {
         for (String text : zeile) {
            doctext.append(mitShrinkString ? StringCharUtils.shrinkString(text) : text).append(";");
         }
         doctext.append("\n");
      }
      return doctext.toString();
   }

   /**
    * Text einer Zelle wie {@code toString()} in POI 6. Ein Datum schreibt POI bis 5 dort immer als „05-Dez.-2026“ statt im Format der
    * Zelle. Diese Fassung wird geladen, wenn das alte Add-on hibiscus.scripting.poi installiert ist (Issue #38).
    */
   static String text(Cell zelle) {
      return zelle.getCellType() == CellType.NUMERIC && DateUtil.isCellDateFormatted(zelle) ? new DataFormatter().formatCellValue(zelle) : zelle.toString();
   }

   /**
    * Liest das erste Arbeitsblatt Zelle für Zelle, ohne den Umweg über strichpunkt-getrennten Text. Zellen,
    * die selbst ein Semikolon, Anführungszeichen, einen Backslash oder Umbruch enthalten, bleiben so eine
    * Spalte. Am Zeilenende steht wie beim Zerlegen von {@link #getSheetAsText} eine leere Spalte.
    */
   public static String[][] getSheetAsMatrix(File datei, Format format) throws Exception {
      List<List<String>> zellen = format == Format.XLSX && isEigenerLeser() ? XlsxTextLeser.getZellen(datei)
         : zellenMitPoi(datei, format);
      String[][] matrix = new String[zellen.size()][];
      for (int i = 0; i < matrix.length; i++) {
         List<String> zeile = new ArrayList<>(zellen.get(i));
         zeile.add("");
         matrix[i] = zeile.toArray(new String[0]);
      }
      return matrix;
   }

   /** Liest mit Apache POI, so wie die Institute es vor dem Fork getan haben. */
   private static List<List<String>> zellenMitPoi(File datei, Format format) throws Exception {
      List<List<String>> blatt = new ArrayList<>();

      try (InputStream fis = new FileInputStream(datei)) {
         Workbook workbook = format == Format.XLSX ? new XSSFWorkbook(fis) : new HSSFWorkbook(fis);
         try {
            for (Row row : workbook.getSheetAt(0)) {
               List<String> zeile = new ArrayList<>();
               for (Iterator<Cell> cellIterator = row.cellIterator(); cellIterator.hasNext();) {
                  zeile.add(text(cellIterator.next()));
               }
               blatt.add(zeile);
            }
         } finally {
            workbook.close();
         }
      }

      return blatt;
   }
}
