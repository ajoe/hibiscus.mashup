/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Umsatzdatei von Raisin (erfundene Daten). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class UmsatzdateiTest {
   private static final String IBAN = "DE00123456780000000000";
   private static final String[] EINGANG = {"2026-12-01", "2026-12-02", "Beispielmarkt", IBAN, "Sparen", "1000.00"};

   private static String[] zeile(String datei, int zeile) throws Exception {
      return Umsatzdatei.lies(datei, 0)[zeile];
   }

   @Test
   void bisherigerAufbauBleibtLesbar() throws Exception {
      String datei = "Buchung;Valuta;Name;IBAN;Zweck;Betrag\n2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;1000.00\n"
         + "2026-12-03;2026-12-03;Beispielbank;;Festgeld;-1000.00\n";
      assertNull(zeile(datei, 0));
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertArrayEquals(new String[]{"2026-12-03", "2026-12-03", "Beispielbank", "", "Festgeld", "-1000.00"}, zeile(datei, 2));
   }

   @Test
   void waehrungVorDemBetragUndAndereReihenfolge() throws Exception {
      String datei = "\ufeff\"Buchungsdatum\";\"Wertstellungsdatum\";\"Verwendungszweck\";\"Name\";\"IBAN\";\"Währung\";\"Betrag\";\"Saldo\"\n"
         + "\"2026-12-01\";\"2026-12-02\";\"Sparen\";\"Beispielmarkt\";\"" + IBAN + "\";\"EUR\";\"1.000,00\";\"1.000,00\"\n"
         + "\"2026-12-03\";\"2026-12-03\";\"Fest; geld\";\"Beispielbank\";\"\";\"EUR\";\"-1.000,00\";\"0,00\"\n";
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertArrayEquals(new String[]{"2026-12-03", "2026-12-03", "Beispielbank", "", "Fest; geld", "-1000.00"}, zeile(datei, 2));
   }

   @Test
   void sollUndHabenInEigenenSpalten() throws Exception {
      String datei = "Booking date;Value date;Counterparty name;Counterparty IBAN;Reference;Debit;Credit;Balance\n"
         + "2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;;1000.00;1000.00\n2026-12-03;2026-12-03;Beispielbank;;Festgeld;400.00;;600.00\n";
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertEquals("-400.00", zeile(datei, 2)[5]);
   }

   @Test
   void kennzeichenFuerAbgaenge() throws Exception {
      String datei = "Datum;Valuta;Name;IBAN;Zweck;Art;Betrag\n2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;Haben;1000,00\n"
         + "2026-12-03;2026-12-03;Beispielbank;;Festgeld;Soll;400,00\n";
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertEquals("-400.00", zeile(datei, 2)[5]);
   }

   @Test
   void unbekannteUeberschriftMitEinerBetragsspalte() throws Exception {
      String datei = "a;b;c;d;e;f;g\n2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;EUR;1000.00\n2026-12-03;;Beispielbank;;Festgeld;EUR;-1000.00\n";
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertEquals("2026-12-03", zeile(datei, 2)[1]);
   }

   @Test
   void zeileOhneBetragWirdAusgelassen() throws Exception {
      String datei = "Buchung;Valuta;Name;IBAN;Zweck;Betrag\n2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;1000.00\n"
         + "2026-12-02;2026-12-02;Beispielbank;;Hinweis;\n2026-12-03;2026-12-03;Beispielbank;;Festgeld;-1000.00\n";
      assertArrayEquals(EINGANG, zeile(datei, 1));
      assertNull(zeile(datei, 2));
      assertEquals("-1000.00", zeile(datei, 3)[5]);
   }

   @Test
   void ohneErkennbarenBetragNenntDieMeldungNurDenAufbau() {
      String datei = "Datum;Valuta;Name;IBAN;Info 1;x\n2026-12-01;2026-12-02;Beispielmarkt;" + IBAN + ";Sparen;\n";
      String meldung = assertThrows(Exception.class, () -> Umsatzdatei.lies(datei, 0)).getMessage();
      assertTrue(meldung.contains("Datum: Datum; Valuta: Datum; Name: Text; IBAN: IBAN; Info #: Text; x: leer"), meldung);
      assertThrows(Exception.class, () -> Umsatzdatei.lies(datei.replace(";x", ";Betrag"), 0));
      assertFalse(meldung.contains("Beispielmarkt") || meldung.contains(IBAN), meldung);
   }

   @Test
   void betraegeOhneVorzeichenMuessenZumKontostandPassen() throws Exception {
      String datei = "Datum;Valuta;Name;IBAN;Zweck;Betrag\n2026-12-01;2026-12-02;Beispielmarkt;;Sparen;1000.00\n2026-12-03;2026-12-03;Beispielbank;;Festgeld;400.00\n";
      assertThrows(Exception.class, () -> Umsatzdatei.lies(datei, 600));
      assertEquals("400.00", Umsatzdatei.lies(datei, 1400)[2][5]);
   }

   @Test
   void dateiOhneUmsaetze() throws Exception {
      assertEquals(0, Umsatzdatei.lies("", 0).length);
      assertEquals(0, Umsatzdatei.lies("Buchung;Valuta;Name\n", 0).length);
   }
}
