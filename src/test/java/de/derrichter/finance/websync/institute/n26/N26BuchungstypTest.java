/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Übersetzung der N26-Buchungstypen (1.0.4), auch anhand einer
 * erfundenen Beispiel-CSV im Format der N26-Exportdatei. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.n26;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.derrichter.finance.websync.utils.StringCharUtils;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class N26BuchungstypTest {

   @ParameterizedTest(name = "{0} ({1}) -> {2}")
   @CsvSource({
      "Presentment,      -23.45, Kartenzahlung",
      "Direct Debit,     -61.00, Lastschrift",
      "Credit Transfer,   50.00, Gutschrift",
      "Debit Transfer,   -30.00, Überweisung",
      "Debit Transfer,    30.00, Gutschrift",
      "' Presentment ',   -1.00, Kartenzahlung",
      "MasterCard Payment, -1.00, MasterCard Payment",
   })
   void deutsch(String typ, double betrag, String erwartet) {
      assertEquals(erwartet, N26Buchungstyp.deutsch(typ, betrag));
   }

   @Test
   void nullBleibtNull() {
      assertNull(N26Buchungstyp.deutsch(null, 0));
   }

   /** Liest die Beispiel-CSV wie das Plugin (Komma, Anführungszeichen) und übersetzt die Spalte "Type". */
   @Test
   void beispielCsv() throws Exception {
      String csv;
      try (InputStream in = getClass().getResourceAsStream("/csv/n26-beispiel.csv")) {
         csv = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      }

      String[][] zeilen = StringCharUtils.data2matrixArray(csv, '"', ',');
      assertEquals(7, zeilen.length);
      assertEquals("Type", zeilen[0][4]);
      assertEquals("Geschenk \"Weihnachten\"", zeilen[3][5]);
      assertEquals("Rückzahlung, danke", zeilen[2][5]);

      List<String> arten = new ArrayList<>();
      for (int i = 1; i < zeilen.length; i++) {
         arten.add(N26Buchungstyp.deutsch(zeilen[i][4], Double.parseDouble(zeilen[i][7])));
      }

      assertEquals(
         List.of("Kartenzahlung", "Gutschrift", "Überweisung", "Lastschrift", "Kartenzahlung", "Unbekannter Typ"),
         arten
      );
   }
}
