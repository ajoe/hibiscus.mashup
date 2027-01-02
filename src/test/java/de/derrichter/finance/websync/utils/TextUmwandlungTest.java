/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Vergleicht TextUmwandlung mit commons-text, das sie im Plugin ersetzt. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Map;
import java.util.Random;
import org.apache.commons.text.StringEscapeUtils;
import org.apache.commons.text.WordUtils;
import org.apache.commons.text.translate.EntityArrays;
import org.junit.jupiter.api.Test;

class TextUmwandlungTest {

   @Test
   void beispiele() {
      assertEquals("Größe & 5 € für „A“", TextUmwandlung.unescapeHtml4("Gr&ouml;&szlig;e &amp; 5 &euro; f&#252;r &bdquo;A&#x201C;"));
      assertEquals("&auml;", TextUmwandlung.unescapeHtml4("&amp;auml;"));
      assertNull(TextUmwandlung.unescapeHtml4(null));
      assertNull(TextUmwandlung.umbrechen(null, 10, "\n", true));
   }

   /** Diese Namen kennt HTML 4 nicht. Sie bleiben stehen, damit Umsatztexte gleich bleiben. */
   @Test
   void unbekanntesBleibtStehen() {
      for (String text : List.of("&apos;", "&plus;", "&quest;", "&AUML;", "&unbekannt;", "&auml", "&#228", "&#;", "&#x;", "&#12ab;", "&;", "A & B; C&",
         "&#99999999999;")) {
         assertEquals(text, TextUmwandlung.unescapeHtml4(text));
         assertEquals(StringEscapeUtils.unescapeHtml4(text), TextUmwandlung.unescapeHtml4(text));
      }
      // hier bricht commons-text mit einer Ausnahme ab
      assertEquals("&#1114112;", TextUmwandlung.unescapeHtml4("&#1114112;"));
   }

   @Test
   void alleNamenWieCommonsText() {
      int anzahl = 0;
      for (Map<CharSequence, CharSequence> namen : List.of(EntityArrays.BASIC_UNESCAPE, EntityArrays.ISO8859_1_UNESCAPE,
         EntityArrays.HTML40_EXTENDED_UNESCAPE)) {
         for (Map.Entry<CharSequence, CharSequence> name : namen.entrySet()) {
            assertEquals("a$1\\" + name.getValue() + ";", TextUmwandlung.unescapeHtml4("a$1\\" + name.getKey() + ";"));
            anzahl++;
         }
      }
      assertEquals(252, anzahl);
   }

   @Test
   void alleNummernWieCommonsText() {
      for (int nummer = 0; nummer <= Character.MAX_CODE_POINT; nummer += nummer < 0x3000 ? 1 : 97) {
         for (String text : List.of("&#" + nummer + ";", "&#x" + Integer.toHexString(nummer) + ";", "&#X00" + Integer.toHexString(nummer) + ";")) {
            assertEquals(StringEscapeUtils.unescapeHtml4(text), TextUmwandlung.unescapeHtml4(text), text);
         }
      }
   }

   @Test
   void zufaelligeTexteWieCommonsText() {
      String[] teile = {"&", "#", "x", ";", "auml", "amp", "sup", "sup2", "228", "E4", " ", "a", "&lt;", "&#8364;", "\n", "$", "\\"};
      Random zufall = new Random(1);
      for (int i = 0; i < 50_000; i++) {
         String text = zufallstext(teile, zufall, 12);
         assertEquals(StringEscapeUtils.unescapeHtml4(text), TextUmwandlung.unescapeHtml4(text), text);
      }
   }

   @Test
   void umbrechenWieCommonsText() {
      String[] teile = {" ", " ", "a", "bc", "Wort", "Kontonummer", "Bindestrich-Wort", "\n", "  ", "ä."};
      Random zufall = new Random(1);
      for (int i = 0; i < 50_000; i++) {
         String text = zufallstext(teile, zufall, 20);
         int breite = zufall.nextInt(20) - 1;
         assertEquals(WordUtils.wrap(text, breite, "\n", true), TextUmwandlung.umbrechen(text, breite, "\n", true), "[" + text + "] " + breite);
         assertEquals(WordUtils.wrap(text, breite), TextUmwandlung.umbrechen(text, breite, System.lineSeparator(), false), "[" + text + "] " + breite);
      }
   }

   private static String zufallstext(String[] teile, Random zufall, int hoechstens) {
      StringBuilder text = new StringBuilder();
      for (int i = zufall.nextInt(hoechstens + 1); i > 0; i--) {
         text.append(teile[zufall.nextInt(teile.length)]);
      }
      return text.toString();
   }
}
