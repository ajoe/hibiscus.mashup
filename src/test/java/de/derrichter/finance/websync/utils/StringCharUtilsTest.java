/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für StringCharUtils (Beträge, Texte, IBAN, CSV). Prüft das bestehende
 * Verhalten, ohne den Code zu ändern. Nutzung, Veränderung und Weitergabe nur unentgeltlich und
 * nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class StringCharUtilsTest {

   /** Beträge aus Bankseiten und CSV-Dateien werden in das Format "1234.56" gebracht. */
   @ParameterizedTest(name = "\"{0}\" -> {1}")
   @CsvSource(delimiter = '|', value = {
      "1.234,56 €        | 1234.56",
      "1,234.56          | 1234.56",
      "-12,30            | -12.30",
      "12,30-            | -12.30",
      "5,00              | 5.00",
      "-5,00             | -5.00",
      "1.000             | 1000",
      "12345             | 12345",
      "<b>1.234,56</b> EUR | 1234.56",
      "EUR -1.234.567,89 | -1234567.89",
   })
   void parseAndFormatAmount(String eingabe, String erwartet) throws Exception {
      assertEquals(erwartet, StringCharUtils.parseAndFormatAmount(eingabe));
   }

   @Test
   void shrinkWhitespaces() {
      assertEquals("a b c", StringCharUtils.shrinkWhitespaces("  a   b c  "));
   }

   @Test
   void shrinkString() {
      assertEquals("", StringCharUtils.shrinkString(null));
      assertEquals("Zeile 1 Zeile 2", StringCharUtils.shrinkString(" Zeile 1\n\t Zeile 2 "));
   }

   @Test
   void isNullOrEmptyOrNothing() {
      assertTrue(StringCharUtils.isNullOrEmptyOrNothing(null));
      assertTrue(StringCharUtils.isNullOrEmptyOrNothing(""));
      assertTrue(StringCharUtils.isNullOrEmptyOrNothing("  \t"));
      assertFalse(StringCharUtils.isNullOrEmptyOrNothing(" x "));
   }

   @Test
   void hexZeichenWerdenUmgewandelt() {
      assertEquals("Grüße", StringCharUtils.HEXtoChar("Gr\\xFC\\xDFe"));
      assertEquals("Bär & Söhne", StringCharUtils.HEXtoChar("B&#xE4;r & S&#xF6;hne"));
   }

   @Test
   void unescapeHtml4AuchInGrossbuchstaben() {
      assertEquals("München & Co", StringCharUtils.unescapeHtml4("M&UUML;nchen &AMP; Co"));
   }

   @Test
   void getSubString() {
      assertEquals("al", StringCharUtils.getSubString("Hallo", 1, 3));
      assertEquals("llo", StringCharUtils.getSubString("Hallo", 2, -1));
      assertEquals("", StringCharUtils.getSubString("Hallo", -1, 3));
      assertEquals("", StringCharUtils.getSubString(null, 0, 1));
      assertEquals("fail", StringCharUtils.getSubString("Hallo", 3, 1));
   }

   @Test
   void mathRound() {
      assertEquals(3.14, StringCharUtils.mathRound(3.14159, 2));
      assertEquals(3.0, StringCharUtils.mathRound(2.5, 0));
      assertThrows(IllegalArgumentException.class, () -> StringCharUtils.mathRound(1.0, -1));
   }

   @Test
   void ibanUndKontonummerFormatieren() {
      assertEquals("DE89 3704 0044 0532 0130 00", StringCharUtils.ibanAddSpaces("DE89370400440532013000"));
      assertEquals("0532 0130 00", StringCharUtils.banknumAddSpacesLikeIBAN("0532013000"));
      assertEquals("0532-0130-00", StringCharUtils.banknumAddCharLikeIBAN("0532013000", "-"));
      assertEquals("4111 1111 1111 1111", StringCharUtils.creditCardAddSpaces("4111111111111111"));
   }

   @Test
   void ibanLaenderstruktur() {
      assertTrue(StringCharUtils.isIbanCountryStructure("DE89370400440532013000"));
      assertTrue(StringCharUtils.isIbanCountryStructure("AT611904300234573201"));
      assertFalse(StringCharUtils.isIbanCountryStructure("DE8937040044053201300"));
      assertFalse(StringCharUtils.isIbanCountryStructure("Kartenzahlung"));
      // Fork 1.0.25: Grenzfälle der Tabelle
      assertTrue(StringCharUtils.isIbanCountryStructure(" NO9386011117947 "));
      assertTrue(StringCharUtils.isIbanCountryStructure("MT84MALT011000012345MTLCAST001S"));
      assertFalse(StringCharUtils.isIbanCountryStructure("de89370400440532013000"));
      assertFalse(StringCharUtils.isIbanCountryStructure("XX89370400440532013000"));
      assertFalse(StringCharUtils.isIbanCountryStructure("D"));
      assertFalse(StringCharUtils.isIbanCountryStructure(""));
      assertFalse(StringCharUtils.isIbanCountryStructure(null));
   }

   @Test
   void urlsFinden() {
      String text = "Details unter https://example.org/hilfe?x=1 oder http://example.com/";
      assertEquals("http://example.com/", StringCharUtils.extractUrl(text));
      assertNull(StringCharUtils.extractUrl("keine Adresse"));
   }

   @Test
   void md5() throws Exception {
      assertEquals("900150983cd24fb0d6963f7d28e17f72", StringCharUtils.createMD5Hash("abc"));
   }

   @Test
   void csvMitAnfuehrungszeichenUndSemikolon() throws Exception {
      String csv = "\"Datum\";\"Text\";\"Betrag\"\n\"01.12.2026\";\"Miete; Dezember\";\"-850,00\"\n";
      String[][] matrix = StringCharUtils.data2matrixArray(csv, '"', ';');
      assertEquals(2, matrix.length);
      assertArrayEquals(new String[] {"Datum", "Text", "Betrag"}, matrix[0]);
      assertArrayEquals(new String[] {"01.12.2026", "Miete; Dezember", "-850,00"}, matrix[1]);
   }
}
