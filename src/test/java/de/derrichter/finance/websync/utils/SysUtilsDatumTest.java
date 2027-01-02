/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.10): Tests für die Datumsfunktionen in finance.websync.utils.SysUtils.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;

class SysUtilsDatumTest {

   private static final SimpleDateFormat FORMAT = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");

   private static Date datum(String text) throws Exception {
      return FORMAT.parse(text);
   }

   private static String formatDatum(Date date) {
      SimpleDateFormat format = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");
      format.setTimeZone(TimeZone.getDefault());
      return format.format(date);
   }

   /** Referenz für die bisherige Implementierung; sie bleibt auch bei anderen Kalendern maßgeblich. */
   private static Date legacyDatum(int year, int month, int day) throws Exception {
      Calendar cal = Calendar.getInstance();
      cal.set(1, year);
      cal.set(2, month);
      cal.set(5, day);
      Date dateRepresentation = cal.getTime();
      SimpleDateFormat formatter = new SimpleDateFormat("dd.MM.yyyy");
      return formatter.parse(formatter.format(dateRepresentation));
   }

   @Test
   void wochentag() throws Exception {
      assertEquals(Calendar.WEDNESDAY, SysUtils.getWeekDay(datum("16.12.2026 09:41:07")));
   }

   /** Der Monat zählt ab 0, die Uhrzeit ist immer 0 Uhr. */
   @Test
   void datumAusZahlen() throws Exception {
      assertEquals("16.12.2026 00:00:00", FORMAT.format(SysUtils.getDate(2026, 11, 16)));
   }

   /** Fork 1.0.27: Calendar rechnet ungültige Monats- und Tagesangaben nach; das bleibt erhalten. */
   @Test
   void ungueltigeDatenBleibenNachsichtig() throws Exception {
      assertEquals("01.03.2023 00:00:00", FORMAT.format(SysUtils.getDate(2023, 1, 29)));
      assertEquals("01.01.2027 00:00:00", FORMAT.format(SysUtils.getDate(2026, 12, 1)));
      assertEquals("30.11.2026 00:00:00", FORMAT.format(SysUtils.getDate(2026, 11, 0)));
   }

   /**
    * Fork 1.0.27: Auch bei buddhistischem und japanischem Kalender müssen die bisherigen Date-Werte
    * erhalten bleiben. Eine direkte Umstellung auf LocalDate würde diese Kalender nicht nachbilden.
    */
   @Test
   void datumBleibtBeiAbweichendenKalandernUnveraendert() throws Exception {
      Locale localeVorher = Locale.getDefault();
      TimeZone zeitzoneVorher = TimeZone.getDefault();
      try {
         TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
         for (String locale : new String[]{"th-TH", "ja-JP-u-ca-japanese"}) {
            Locale.setDefault(Locale.forLanguageTag(locale));
            assertEquals(legacyDatum(2026, 11, 16), SysUtils.getDate(2026, 11, 16), locale);
            assertEquals(legacyDatum(2023, 1, 29), SysUtils.getDate(2023, 1, 29), locale);
         }
      } finally {
         Locale.setDefault(localeVorher);
         TimeZone.setDefault(zeitzoneVorher);
      }
   }

   /** Fork 1.0.27: Auch Datum und Wochentag müssen die Standardzeitzone des Rechners nutzen. */
   @Test
   void datumUndWochentagUtilisierenDieStandardzeitzone() throws Exception {
      TimeZone vorher = TimeZone.getDefault();
      try {
         TimeZone.setDefault(TimeZone.getTimeZone("Pacific/Auckland"));
         Date datum = SysUtils.getDate(2026, 11, 16);
         assertEquals("16.12.2026 00:00:00", formatDatum(datum));

         Date mitternachtInAuckland = Date.from(
            java.time.LocalDate.of(2026, 12, 16)
               .atStartOfDay(java.time.ZoneId.of("Pacific/Auckland"))
               .toInstant()
         );
         assertEquals(Calendar.WEDNESDAY, SysUtils.getWeekDay(mitternachtInAuckland));
      } finally {
         TimeZone.setDefault(vorher);
      }
   }
}
