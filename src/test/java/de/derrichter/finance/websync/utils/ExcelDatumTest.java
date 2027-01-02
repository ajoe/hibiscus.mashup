/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Vergleicht ExcelDatum mit DataFormatter und DateUtil von Apache POI und hält die
 * Abweichungen fest. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Random;
import org.apache.poi.hssf.usermodel.HSSFDataFormat;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.DateUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ExcelDatumTest {
   private static final double TAG = 46361; // 05.12.2026
   private static final double[] RANDWERTE = {0, 0.5, 1, 59, 60, 61, TAG, TAG + 0.75, 46387.999994, TAG + 0.5006944, 2958465, 2958466, -1, 1E20, 1E-7};

   private static Optional<String> poi(double zahl, int nummer, String format, boolean ab1904) {
      return DateUtil.isADateFormat(nummer, format) && DateUtil.isValidExcelDate(zahl)
         ? Optional.of(new DataFormatter().formatRawCellContents(zahl, nummer, format, ab1904)) : Optional.empty();
   }

   private static void vergleiche(double zahl, int nummer, String format) {
      for (boolean ab1904 : new boolean[]{false, true}) {
         if (ab1904 && zahl == 2958465) {
            continue; // läge im Jahr 10004
         }
         assertEquals(poi(zahl, nummer, format, ab1904), ExcelDatum.text(zahl, format, ab1904), format + " mit " + zahl + ", ab 1904: " + ab1904);
      }
   }

   @ParameterizedTest
   @ValueSource(strings = {
      "dd.mm.yyyy", "dd.mm.yyyy;@", "dd\\.mm\\.yyyy", "dd\\.mm\\.yyyy;@", "[$-407]dd.mm.yyyy", "[$-407]d. mmmm yyyy;@", "[$-F800]dddd, mmmm dd, yyyy", "d.m.yy",
      "dd/mm/yyyy", "mm/dd/yy;@", "yyyy-mm-dd", "yyyy\\-mm\\-dd", "yyyy/mm/dd", "dd-mm-yyyy", "DD.MM.YYYY", "dd.mm.yyyy hh:mm", "dd.mm.yyyy\\ hh:mm:ss",
      "yyyy-mm-dd\"T\"hh:mm:ss", "hh:mm", "h:mm AM/PM", "mm:ss", "dd.mmm.yyyy", "dd mmm yy", "mmmm yyyy", "ddd dd.mm.yy", "dddd", "d\". \"mm\". \"yyyy",
      "[Red]dd.mm.yyyy", "d", "m", "y", "yyy", "mmmmm", "dd.mm.yyyy hh:mm:ss.000", "dd.mm.yyyy h", "yyyy年m月d日", "dd.mm.yyyy \"um\" hh",
      "General", "0.00", "#,##0.00", "#,##0.00 €", "#,##0.00\\ \"€\";[Red]\\-#,##0.00\\ \"€\"", "@", "0.00_);(0.00)", "0%", "0.00E+00", "TT.MM.JJJJ", "dd.mm.@ \"Uhr\"", "0"
   })
   void wiePoi(String format) {
      for (double wert : RANDWERTE) {
         vergleiche(wert, 200, format);
      }
      Random zufall = new Random(25);
      for (int i = 0; i < 2000; i++) {
         int sekunde = i % 2 == 0 ? 0 : zufall.nextInt(86400);
         if (sekunde / 3600 != 2) { // POI verschiebt 2 bis 3 Uhr am Tag der Zeitumstellung, siehe abweichungenVonPoi
            vergleiche(20000 + zufall.nextInt(40000) + sekunde / 86400.0, 200, format);
         }
      }
   }

   @Test
   void eingebauteFormateWiePoi() {
      List<String> formate = HSSFDataFormat.getBuiltinFormats();
      for (int nummer = 0; nummer < formate.size(); nummer++) {
         boolean datum = DateUtil.isADateFormat(nummer, formate.get(nummer));
         assertEquals(datum ? formate.get(nummer) : "General", ExcelDatum.eingebautesFormat(nummer), "Nummer " + nummer);
         if (nummer != 46 && nummer != 47) { // siehe abweichungenVonPoi
            for (double wert : RANDWERTE) {
               vergleiche(wert, nummer, ExcelDatum.eingebautesFormat(nummer));
            }
         }
      }
      assertEquals("General", ExcelDatum.eingebautesFormat(200));
   }

   /** Hier rechnet POI falsch oder erkennt das Format nicht; ausgegeben wird, was Excel anzeigt. */
   @Test
   void abweichungenVonPoi() {
      // 2 bis 3 Uhr gibt es am Tag der Zeitumstellung nicht, in der Datei steht es trotzdem so
      double umstellung = 46110 + 2.5 / 24; // 29.03.2026
      assertEquals(Optional.of("29.03.2026 03:30"), poi(umstellung, 200, "dd.mm.yyyy hh:mm", false));
      assertEquals(Optional.of("29.03.2026 02:30"), ExcelDatum.text(umstellung, "dd.mm.yyyy hh:mm", false));
      // Dauer: POI rechnet mit gerundeten Zahlen und liegt dann um eine Stunde daneben
      vergleiche(0.5, 46, "[h]:mm:ss");
      vergleiche(TAG, 46, "[h]:mm:ss");
      assertEquals(Optional.of("1113312:59:59"), poi(46387.999994, 46, "[h]:mm:ss", false));
      assertEquals(Optional.of("1113311:59:59"), ExcelDatum.text(46387.999994, "[h]:mm:ss", false));
      assertEquals(Optional.of("26:30:00"), ExcelDatum.text(26.5 / 24, "[h]:mm:ss", false));
      assertEquals(Optional.of("90:05"), ExcelDatum.text(5405 / 86400.0, "[mm]:ss", false));
      // Zehntel: POI hängt die gerundeten Millisekunden an
      assertEquals(Optional.of("00:59.10"), poi(TAG + 0.5006944, 47, "mm:ss.0", false));
      assertEquals(Optional.of("01:00.0"), ExcelDatum.text(TAG + 0.5006944, "mm:ss.0", false));
      // Text am Anfang: POI gibt die Zahl aus; Abstandshalter: POI erkennt kein Datum; zweiter Abschnitt: POI hängt ihn an
      assertEquals(Optional.of("Tag 05.12.2026"), ExcelDatum.text(TAG, "\"Tag\" dd.mm.yyyy", false));
      assertEquals(Optional.of("05.12.2026"), ExcelDatum.text(TAG, "_-dd.mm.yyyy_-", false));
      assertEquals(Optional.of("05.12.2026"), ExcelDatum.text(TAG, "dd.mm.yyyy;[Red]-0", false));
   }

   @Test
   void unvollstaendigeFormateBrechenNichtAb() {
      for (String format : List.of("", ";", "\"", "\\", "[", "[]", "_", "*", "dd\"", "dd\\", "dd[h", "dd_", "\"nur Text\"", "[Red]", "s.", "s.0")) {
         ExcelDatum.text(TAG, format, false);
      }
      assertEquals(Optional.of("05"), ExcelDatum.text(TAG, "dd\\", false));
      assertEquals(Optional.empty(), ExcelDatum.text(TAG, "\"nur Text\"", false));
      assertEquals(Optional.empty(), ExcelDatum.text(Double.NaN, "dd.mm.yyyy", false));
   }

   @Test
   void monatsnamenInDerSpracheDesRechners() {
      Locale vorher = Locale.getDefault();
      try {
         Locale.setDefault(Locale.UK);
         vergleiche(TAG, 200, "d mmmm yyyy");
         assertEquals(Optional.of("5 December 2026"), ExcelDatum.text(TAG, "d mmmm yyyy", false));
      } finally {
         Locale.setDefault(vorher);
      }
   }
}
