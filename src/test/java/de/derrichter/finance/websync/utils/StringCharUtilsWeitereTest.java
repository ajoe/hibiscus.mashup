/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.10): weitere Tests für StringCharUtils (Listen, Meldungstexte, HTML-Entitäten,
 * Anführungszeichen in CSV-Feldern). Testdaten sind erfunden. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StringCharUtilsWeitereTest {

   @Test
   void leer() {
      assertTrue(StringCharUtils.isNullOrEmpty(null));
      assertTrue(StringCharUtils.isNullOrEmpty(""));
      assertFalse(StringCharUtils.isNullOrEmpty(" "));
   }

   @Test
   void oktalZeichen() {
      assertEquals("§ 3 Abs. 1", StringCharUtils.OctaltoChar("\\247 3 Abs. 1"));
      assertEquals("20 °C", StringCharUtils.OctaltoChar("20 \\260C"));
      assertEquals("ohne", StringCharUtils.OctaltoChar("ohne"));
   }

   @Test
   void gleicheListen() {
      assertTrue(StringCharUtils.equalLists(null, null));
      assertFalse(StringCharUtils.equalLists(new ArrayList<>(List.of("a")), null));
      assertFalse(StringCharUtils.equalLists(null, new ArrayList<>(List.of("a"))));
      assertTrue(StringCharUtils.equalLists(new ArrayList<>(List.of("a", "b")), new ArrayList<>(List.of("a", "b"))));
      assertFalse(StringCharUtils.equalLists(new ArrayList<>(List.of("a", "b")), new ArrayList<>(List.of("b", "a"))));
      assertFalse(StringCharUtils.equalLists(new ArrayList<>(List.of("a")), new ArrayList<>(List.of("a", "b"))));
   }

   /** deepCopyArrayList kopiert über Serialisierung: Änderungen an der Kopie lassen das Original unverändert. */
   @Test
   @SuppressWarnings("unchecked")
   void tiefeKopie() throws Exception {
      ArrayList<ArrayList<String>> original = new ArrayList<>();
      original.add(new ArrayList<>(List.of("16.12.2026", "-12.30", "Bäckerei")));
      ArrayList<ArrayList<String>> kopie = (ArrayList<ArrayList<String>>)StringCharUtils.deepCopyArrayList(original);
      assertEquals(original, kopie);
      assertNotSame(original.get(0), kopie.get(0));
      kopie.get(0).set(2, "geändert");
      assertEquals("Bäckerei", original.get(0).get(2));
   }

   @Test
   void listeFuerLog() {
      ArrayList<String> liste = new ArrayList<>(List.of("erste  Zeile", "zweite"));
      assertEquals("\n| 0000 |  erste Zeile\n| 0001 |  zweite", StringCharUtils.formatedArrayListForLog(liste));
   }

   /** Meldungen der Bankseiten: HTML-Tags, Schließen-Kreuz und OK-Knopf fallen weg. */
   @Test
   void meldungstext() throws Exception {
      assertEquals("Bitte prüfen Sie Ihre Eingabe.", StringCharUtils.formMessageText("[Test] ", "<p>Bitte  pr&uuml;fen Sie <b>Ihre</b> Eingabe.</p>\n×"));
      assertEquals("Sitzung abgelaufen", StringCharUtils.formMessageText("[Test] ", "Sitzung abgelaufen\nOK"));
   }

   @Test
   void htmlEntitaetenAuchInGrossbuchstaben() {
      assertEquals("äöü & ∗", StringCharUtils.unescapeHtml4("&AUML;&OUML;&UUML; &AMP; &LOWCAST;"));
      assertEquals("Größe", StringCharUtils.unescapeHtml4("Gr&ouml;&szlig;e"));
   }

   /** Anführungszeichen innerhalb eines CSV-Feldes werden zu Apostrophen, die Feldgrenzen bleiben. */
   @Test
   void anfuehrungszeichenImFeld() throws Exception {
      assertEquals("\"16.12.2026\";\"Kauf 'Bio' Markt\";\"-5,00\"",
         StringCharUtils.replaceDoubleQuotesInDoubleQuotes("\"16.12.2026\";\"Kauf \"Bio\" Markt\";\"-5,00\"", ";"));
      assertEquals("\"a\";\"b\"", StringCharUtils.replaceDoubleQuotesInDoubleQuotes("\"a\";\"b\"", ";"));
   }
}
