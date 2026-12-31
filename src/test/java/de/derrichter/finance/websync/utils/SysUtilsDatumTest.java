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
   void wochentag() throws Exception {
      assertEquals(Calendar.WEDNESDAY, SysUtils.getWeekDay(datum("16.12.2026 09:41:07")));
   }

   /** Der Monat zählt ab 0, die Uhrzeit ist immer 0 Uhr. */
   @Test
   void datumAusZahlen() throws Exception {
      assertEquals("16.12.2026 00:00:00", FORMAT.format(SysUtils.getDate(2026, 11, 16)));
   }
}
