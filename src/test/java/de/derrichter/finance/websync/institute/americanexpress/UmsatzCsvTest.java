/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die CSV-Datei von American Express (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.americanexpress;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.americanexpress.UmsatzCsv.Gespeichert;
import de.derrichter.finance.websync.utils.Umsatztabelle.Buchung;
import java.math.BigDecimal;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class UmsatzCsvTest {
   private static final String KURZ = "Datum,Beschreibung,Betrag\n";
   private static final String MIT_KARTE = "Datum,Beschreibung,Karteninhaber,Konto #,Betrag\n";
   private static final String ALLE_DETAILS =
      "Datum,Beschreibung,Karteninhaber,Konto #,Betrag,Weitere Details,Erscheint auf Ihrer Abrechnung als,Adresse,Stadt,PLZ,Land,Betreff,Kategorie\r\n";
   private static final String HAUPTKARTE = "11111";
   private static final String PARTNERKARTE = "22222";
   private static final LocalDate TAG = LocalDate.of(2026, 9, 6);

   private static String details(String datum, String text, String karte, String betrag, String referenz) {
      return datum + ",\"" + text + "\",ERIKA BEISPIEL,-" + karte + ",\"" + betrag + "\",,\"" + text + "   MUSTERSTADT\",\"WEG 1\nHAUS \\\",\"MUSTERSTADT\",00000,DE,'" + referenz
         + "',Beispiel-Kategorie\r\n";
   }

   private static List<Buchung> buchungen(String text) throws Exception {
      return UmsatzCsv.lies(text).stream().map(UmsatzCsv.Zeile::buchung).toList();
   }

   private static Gespeichert gespeichert(LocalDate tag, String betrag, String nummer) {
      return new Gespeichert(tag, tag, new BigDecimal(betrag), nummer);
   }

   private static String meldung(String text) {
      return assertThrows(IllegalArgumentException.class, () -> UmsatzCsv.lies(text)).getMessage();
   }

   @Test
   void liestAlleDetailsMitUmbruchUndBackslashInDerAdresse() throws Exception {
      List<UmsatzCsv.Zeile> zeilen = UmsatzCsv.lies(
         "\uFEFF" + ALLE_DETAILS + details("28/09/2026", "BEISPIEL  LADEN", HAUPTKARTE, "1.234,56", "R1")
            + details("06/09/2026", "ZAHLUNG ERHALTEN BESTEN DANK", HAUPTKARTE, "-17,99", "R2")
      );

      assertEquals(2, zeilen.size());
      assertEquals(HAUPTKARTE, zeilen.get(0).karte());
      assertEquals(
         new Buchung(
            LocalDate.of(2026, 9, 28), LocalDate.of(2026, 9, 28), new BigDecimal("-1234.56"), "Abrechnung", "BEISPIEL LADEN", "", "BEISPIEL LADEN MUSTERSTADT", "R1"
         ), zeilen.get(0).buchung()
      );
      assertEquals(new Buchung(TAG, TAG, new BigDecimal("17.99"), "Zahlung / Überweisung", "ZAHLUNG ERHALTEN BESTEN DANK", "", "", "R2"), zeilen.get(1).buchung());
   }

   @Test
   void findetDenBetragInJederFassungDerDatei() throws Exception {
      assertEquals(new BigDecimal("-5.00"), buchungen(KURZ + "06/09/2026,LADEN,\"5,00\"\n").get(0).betrag());
      assertEquals(new BigDecimal("-5.00"), buchungen(MIT_KARTE + "06/09/2026,LADEN,ERIKA BEISPIEL,-11111,\"5,00\"\n\n").get(0).betrag());
   }

   @Test
   void eineDateiOhneUmsaetzeIstErlaubt() throws Exception {
      assertTrue(UmsatzCsv.lies(KURZ).isEmpty());
      assertEquals(12, UmsatzCsv.auszug("1", null, BigDecimal.TEN, List.of(), List.of()).size());
   }

   @Test
   void lehntFremdeUndUnlesbareDateienAb() {
      assertTrue(meldung("").contains("keine Umsatzdatei"));
      assertTrue(meldung("Date,Description,Amount\n09/06/2026,SHOP,5.00\n").contains("deutschen Seite"));
      assertTrue(meldung(KURZ + "06/09/2026,\"LADEN,\"5,00").contains("CSV-Datei"));
      assertTrue(meldung(KURZ + "06/09/2026,LADEN,5,00\n").contains("4 statt 3 Spalten"));
   }

   /** Die Meldung landet im Diagnose-Bericht, deshalb nennt sie nur die Nummer des Umsatzes. */
   @ParameterizedTest
   @ValueSource(strings = {"31/09/2026,LADEN,\"5,00\"", "09/28/2026,LADEN,\"5,00\"", "06/09/2026,LADEN,5.00", "06/09/2026,LADEN,\"1,234.56\"", "06/09/2026,LADEN,"})
   void brichtBeiUnlesbaremDatumOderBetragAb(String zeile) {
      assertEquals("Umsatz 2 der Datei: Datum oder Betrag ist nicht lesbar", meldung(KURZ + "06/09/2026,LADEN,\"1,00\"\n" + zeile + "\n"));
   }

   @Test
   void liestUmlauteAuchNachDemSpeichernMitExcel(@TempDir Path ordner) throws Exception {
      String text = KURZ + "06/09/2026,BÄCKEREI,\"5,00\"\n";
      for (Charset zeichensatz : List.of(StandardCharsets.UTF_8, Charset.forName("windows-1252"))) {
         Path datei = Files.write(ordner.resolve("activity.csv"), text.getBytes(zeichensatz));
         assertEquals("BÄCKEREI", UmsatzCsv.lies(datei).get(0).buchung().zweck());
      }
   }

   @ParameterizedTest
   @CsvSource({"'1.234,56 €',1234.56", "'-5',-5.00", "'\u22125,1',-5.10", "'1234,00 EUR',1234.00"})
   void liestDenOffenenBetrag(String eingabe, String betrag) {
      assertEquals(new BigDecimal(betrag), UmsatzCsv.betrag(eingabe));
   }

   @ParameterizedTest
   @CsvSource(value = {"370000000011111,11111", "370000000011111-1,11111", "3700 000000 11111,11111", "11111,''", "NULL,''"}, nullValues = "NULL")
   void liestDieEndziffernAusDemUnterkonto(String unterkonto, String endziffern) {
      assertEquals(endziffern, UmsatzCsv.endziffern(unterkonto));
   }

   @Test
   void umsaetzeDerPartnerkarteGehoerenZurHauptkarteAusserSieHatEinEigenesKonto() throws Exception {
      List<UmsatzCsv.Zeile> zeilen = UmsatzCsv.lies(
         ALLE_DETAILS + details("06/09/2026", "LADEN A", HAUPTKARTE, "1,00", "R1") + details("06/09/2026", "LADEN B", PARTNERKARTE, "2,00", "R2")
      );

      assertEquals(2, UmsatzCsv.fuerKarte(zeilen, HAUPTKARTE, Set.of()).size());
      assertEquals(List.of("R1"), UmsatzCsv.fuerKarte(zeilen, HAUPTKARTE, Set.of(PARTNERKARTE)).stream().map(Buchung::nummer).toList());
      assertEquals(List.of("R2"), UmsatzCsv.fuerKarte(zeilen, PARTNERKARTE, Set.of(HAUPTKARTE)).stream().map(Buchung::nummer).toList());
      String meldung = assertThrows(IllegalArgumentException.class, () -> UmsatzCsv.fuerKarte(zeilen, "33333", Set.of())).getMessage();
      assertFalse(meldung.matches(".*\\d.*"));
   }

   @Test
   void erkenntGespeicherteNachReferenzUndSonstNachBetragUndTag() throws Exception {
      List<Buchung> neu = buchungen(
         ALLE_DETAILS + details("06/09/2026", "LADEN", HAUPTKARTE, "5,00", "R1") + details("06/09/2026", "LADEN", HAUPTKARTE, "5,00", "R2")
            + details("06/09/2026", "LADEN", HAUPTKARTE, "5,00", "R3")
      );

      assertArrayEquals(new boolean[]{false, true, false}, UmsatzCsv.bekannte(neu, List.of(gespeichert(TAG, "-5.00", "R2"))));
      assertArrayEquals(
         new boolean[]{true, true, false}, UmsatzCsv.bekannte(neu, List.of(gespeichert(TAG, "-5.00", ""), gespeichert(TAG, "-5.00", "R2")))
      );
      assertArrayEquals(new boolean[]{true, false, false}, UmsatzCsv.bekannte(neu, List.of(gespeichert(TAG, "-5.00", "anderes Add-on"))));
      assertArrayEquals(new boolean[]{false, false, false}, UmsatzCsv.bekannte(neu, List.of(gespeichert(TAG.plusDays(1), "-5.00", ""), gespeichert(TAG, "5.00", ""))));
   }

   private static Object wert(ArrayList<Object> auszug, int zeile, int spalte) {
      return ((List<?>)auszug.get(zeile)).get(spalte);
   }

   @Test
   void berechnetDenKontostandNurAusUmsaetzenSeitDemLetzten() throws Exception {
      // Amex zeigt den neuesten Umsatz zuerst
      List<Buchung> neu = buchungen(
         KURZ + "08/09/2026,NEU,\"3,00\"\n06/09/2026,GLEICHER TAG,\"2,00\"\n06/09/2026,BEKANNT,\"5,00\"\n01/09/2026,NACHGEHOLT,\"100,00\"\n"
      );
      ArrayList<Object> auszug = UmsatzCsv.auszug("1", null, new BigDecimal("-50.00"), neu, List.of(gespeichert(TAG, "-5.00", "")));

      assertEquals(-55.0, wert(auszug, 4, 1));
      assertEquals(Double.NaN, wert(auszug, 5, 1));
      assertEquals("01.09.2026 bis 08.09.2026", wert(auszug, 7, 1));
      assertEquals(List.of("NEU", "GLEICHER TAG", "BEKANNT", "NACHGEHOLT"), auszug.subList(12, 16).stream().map(zeile -> ((List<?>)zeile).get(6)).toList());
      assertEquals(List.of(false, false, true, false), auszug.subList(12, 16).stream().map(zeile -> ((List<?>)zeile).get(19)).toList());
   }

   @Test
   void einEingetragenerOffenerBetragGiltAlsSchuld() throws Exception {
      ArrayList<Object> auszug = UmsatzCsv.auszug("1", new BigDecimal("80.00"), BigDecimal.TEN, buchungen(KURZ + "06/09/2026,LADEN,\"5,00\"\n"), List.of());
      assertEquals(-80.0, wert(auszug, 4, 1));
   }
}
