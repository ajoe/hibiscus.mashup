/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.10): Tests für die Umrechnungen in WebPassportUtils (Beträge, Datum, Base64, Hex).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.manager;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.Date;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class WebPassportUtilsTest {

   /** Fehler des Originals, behoben in 1.0.10: das Ergebnis von setScale wurde verworfen. */
   @ParameterizedTest(name = "{0} -> {1}")
   @CsvSource({
      "7,       7.00",
      "12.345,  12.34",
      "12.355,  12.36",
      "-0.5,    -0.50",
   })
   void string2BigDecimalMitZweiNachkommastellen(String eingabe, String erwartet) {
      BigDecimal ergebnis = WebPassportUtils.string2BigDecimal(eingabe);
      assertEquals(2, ergebnis.scale());
      assertEquals(erwartet, ergebnis.toPlainString());
   }

   @Test
   void bigDecimal2StringMitPunkt() {
      assertEquals("1234.50", WebPassportUtils.bigDecimal2String(new BigDecimal("1234.5")));
      assertEquals("-0.01", WebPassportUtils.bigDecimal2String(new BigDecimal("-0.01")));
      assertEquals("0.00", WebPassportUtils.bigDecimal2String(BigDecimal.ZERO));
   }

   @Test
   @SuppressWarnings("deprecation")
   void value2StringUndZurueck() {
      assertEquals("-3.10", WebPassportUtils.value2String(-3.1));
      assertEquals(42.5, WebPassportUtils.string2Value("42.5"));
   }

   @Test
   void data2hex() {
      assertEquals("0a ff 00 7f ", WebPassportUtils.data2hex(new byte[] {0x0a, (byte)0xff, 0x00, 0x7f}));
      assertEquals("", WebPassportUtils.data2hex(new byte[0]));
   }

   /** Die eigene Base64-Umsetzung muss dasselbe liefern wie java.util.Base64. */
   @ParameterizedTest(name = "\"{0}\"")
   @ValueSource(strings = {"", "a", "ab", "abc", "abcd", "Überweisung 12,34 €", "Lorem ipsum dolor sit amet, consetetur"})
   void base64WieJdk(String text) throws Exception {
      byte[] daten = text.getBytes(StandardCharsets.UTF_8);
      String kodiert = WebPassportUtils.encodeBase64(daten);
      assertEquals(Base64.getEncoder().encodeToString(daten), kodiert);
      assertArrayEquals(daten, WebPassportUtils.decodeBase64(kodiert));
   }

   @Test
   void datumIso() throws Exception {
      Date d = WebPassportUtils.strings2DateTimeISO("2026-12-16", "13:45:07");
      assertEquals("2026-12-16 13:45:07", WebPassportUtils.datetime2StringISO(d));
      assertEquals("2026-12-16", WebPassportUtils.date2StringISO(d));
      assertEquals("13:45:07", WebPassportUtils.time2StringISO(d));
      assertEquals("2026-12-16", WebPassportUtils.date2StringISO(WebPassportUtils.string2DateISO("2026-12-16")));
      assertThrows(Exception.class, () -> WebPassportUtils.strings2DateTimeISO(null, "13:45:07"));
      assertThrows(Exception.class, () -> WebPassportUtils.string2DateISO("16.12.2026"));
   }

   /** Tests laufen mit deutschem Locale (argLine im pom.xml). */
   @Test
   void datumLokal() throws Exception {
      Date d = WebPassportUtils.string2DateISO("2026-12-16");
      assertEquals("16.12.26", WebPassportUtils.date2StringLocal(d));
      assertEquals(d, WebPassportUtils.string2DateLocal("16.12.26"));
      assertEquals(d, WebPassportUtils.strings2DateTimeLocal("16.12.26", null));
   }
}
