/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests zum Lesen der Umsatzliste der Ikano Bank mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikanobank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmsatzseiteTest {
   private static final String SPALTEN = "['Buchung','Wertstellung','Transaktion','Absender / Empfänger','Verwendungszweck','Betrag']";
   private static final String EINZAHLUNG = "[['02.11.2026'],['03.11.2026'],['Überweisung'],['Erika Beispiel','DE02120300000000202051/BYLADEM1001'],['Sparen 7'],['1.250,00 €']]";
   private static final String AUSZAHLUNG = "[['05.12.2026'],['05.12.2026'],['Auszahlung 4110049113'],['Erika Beispiel','DE02120300000000202051/BYLADEM1001'],['4711 Urlaub'],['-50,00 €']]";

   private static String json(String spalten, String... zeilen) {
      return "{'spalten':" + spalten + ",'zeilen':[" + String.join(",", zeilen) + "]}";
   }

   @Test
   void liestUmsaetze() throws Exception {
      List<Umsatzseite.Buchung> gelesen = Umsatzseite.lies(json(SPALTEN, EINZAHLUNG, AUSZAHLUNG));

      assertEquals(
         new Umsatzseite.Buchung(
            LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 3), "Überweisung", "Erika Beispiel", "DE02120300000000202051", "BYLADEM1001", "Sparen 7",
            new BigDecimal("1250.00")
         ),
         gelesen.get(0)
      );
      assertEquals(new BigDecimal("-50.00"), gelesen.get(1).betrag());
   }

   @Test
   void liestTabelleOhneWertstellungUndGegenkonto() throws Exception {
      String spalten = "['Buchung','Transaktion','Absender / Empfänger','Verwendungszweck','Betrag']";
      Umsatzseite.Buchung zinsen = Umsatzseite.lies(json(spalten, "[['31.12.2026'],['Zinsen'],['-'],[],['0,12 €']]")).get(0);

      assertEquals(zinsen.datum(), zinsen.valuta());
      assertEquals("", zinsen.name());
      assertEquals("", zinsen.konto());
      assertEquals("Zinsen", Umsatzseite.alsTabelle(List.of(zinsen), "4711", "4110049113").get(0).get(6));
   }

   @Test
   void liestFruehereSchreibweiseDesGegenkontos() throws Exception {
      Umsatzseite.Buchung alt = Umsatzseite.lies(json(SPALTEN, EINZAHLUNG.replace("'Erika Beispiel','DE02120300000000202051/BYLADEM1001'", "'Laden A - B - 1234567/12030000'")))
         .get(0);

      assertEquals("Laden A - B", alt.name());
      assertEquals("1234567", alt.konto());
      assertEquals("12030000", alt.blz());
   }

   @Test
   void brichtBeiUnlesbarenWertenAb() {
      String ohneBetrag = json(SPALTEN, EINZAHLUNG.replace("1.250,00 €", "offen"));
      assertTrue(assertThrows(Exception.class, () -> Umsatzseite.lies(ohneBetrag)).getMessage().startsWith("Der Betrag"));
      String ohneDatum = json(SPALTEN, EINZAHLUNG.replace("02.11.2026", "gestern"));
      assertTrue(assertThrows(Exception.class, () -> Umsatzseite.lies(ohneDatum)).getMessage().startsWith("Das Datum"));
      String andereSpalten = json("['Tag','Text']", "[['02.11.2026'],['Kauf']]");
      assertThrows(Exception.class, () -> Umsatzseite.lies(andereSpalten));
   }

   @Test
   void liestBetraege() {
      assertEquals(new BigDecimal("1234567.89"), Umsatzseite.betrag("1.234.567,89\u00a0€"));
      assertEquals(new BigDecimal("-3.00"), Umsatzseite.betrag("\u2212 3,00 €"));
      assertNull(Umsatzseite.betrag("-"));
      assertNull(Umsatzseite.betrag(null));
   }

   @Test
   void ordnetNeuesteZuerst() throws Exception {
      List<Umsatzseite.Buchung> aufsteigend = Umsatzseite.lies(json(SPALTEN, EINZAHLUNG, AUSZAHLUNG));
      List<Umsatzseite.Buchung> absteigend = Umsatzseite.lies(json(SPALTEN, AUSZAHLUNG, EINZAHLUNG));

      assertEquals(absteigend, Umsatzseite.neuesteZuerst(aufsteigend));
      assertEquals(absteigend, Umsatzseite.neuesteZuerst(absteigend));
      assertEquals(List.of(), Umsatzseite.neuesteZuerst(List.of()));
   }

   @Test
   void bautArtUndVerwendungszweckWieBisher() throws Exception {
      ArrayList<Object> zeile = Umsatzseite.alsTabelle(Umsatzseite.lies(json(SPALTEN, AUSZAHLUNG)), "4711", "4110049113").get(0);

      assertEquals(20, zeile.size());
      assertEquals(-50.0, zeile.get(2));
      assertEquals("Auszahlung ", zeile.get(5));
      assertEquals("Urlaub", zeile.get(6));
      assertEquals("DE02120300000000202051", zeile.get(7));
      assertEquals("BYLADEM1001", zeile.get(8));
      assertEquals("Erika Beispiel", zeile.get(9));
      assertEquals(1, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }
}
