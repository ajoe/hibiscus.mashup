/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.10): Tests für die Datumsfunktionen in finance.websync.utils.SysUtils.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import org.junit.jupiter.api.Test;

class SysUtilsDatumTest {

   private static final SimpleDateFormat FORMAT = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss");

   private static Date datum(String text) throws Exception {
      return FORMAT.parse(text);
   }

   @Test
   void bestandteile() throws Exception {
      Date d = datum("16.12.2026 09:41:07");
      assertEquals(Calendar.WEDNESDAY, SysUtils.getWeekDay(d));
      assertEquals(16, SysUtils.getDay(d));
      assertEquals(Calendar.DECEMBER, SysUtils.getMonth(d));
      assertEquals(2026, SysUtils.getYear(d));
      assertEquals(9, SysUtils.getHour(d));
      assertEquals(41, SysUtils.getMinutes(d));
      assertEquals(7, SysUtils.getSeconds(d));
   }

   @Test
   void setzen() throws Exception {
      Date d = datum("16.12.2026 09:41:07");
      assertEquals("16.12.2026 23:41:07", FORMAT.format(SysUtils.setHour(d, 23)));
      assertEquals("16.12.2026 09:00:07", FORMAT.format(SysUtils.setMinutes(d, 0)));
      assertEquals("16.12.2026 09:41:00", FORMAT.format(SysUtils.setSeconds(d, 0)));
      assertEquals("16.12.2026 00:00:00", FORMAT.format(SysUtils.setDateTimeToZero(d)));
   }

   /**
    * Bekannter Fehler aus dem Original (nicht korrigiert, siehe AGENTS.md, Abschnitt 6): getHour und
    * setDateTimeToZero verwenden Calendar.HOUR (12-Stunden-Uhr) statt HOUR_OF_DAY. Nachmittags liefert
    * getHour daher 3 statt 15, und setDateTimeToZero setzt auf 12:00 statt 00:00. Im Plugin ruft nur der
    * PayPal-Abruf getHour auf – mit einer Zeit, die vorher auf 0 Uhr gesetzt wurde, also ohne Auswirkung.
    */
   @Test
   void nachmittagsZwoelfStundenUhr() throws Exception {
      Date d = datum("16.12.2026 15:41:07");
      assertEquals(3, SysUtils.getHour(d));
      assertEquals("16.12.2026 12:00:00", FORMAT.format(SysUtils.setDateTimeToZero(d)));
   }
}
