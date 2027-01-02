/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Lesen der Vertragsdaten der Bausparkasse Schwäbisch Hall (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.schwaebischhall;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class VertragsdatenTest {
   private static final String VTN = "4711";

   private static String antwort(JSONObject daten) {
      return new JSONObject().put("status", "success").put("data", daten).toString();
   }

   private static JSONObject vertrag(String nummer, String bsn, String vtn) {
      return new JSONObject().put("contractnumber", nummer).put("bsn", bsn).put("vtn", vtn);
   }

   private static String vertraege(JSONObject... vertraege) {
      return antwort(new JSONObject().put("contracts", new JSONArray(List.of(vertraege))));
   }

   private static JSONObject zeile(int tag, String betrag, String text) {
      return new JSONObject().put("day", tag).put("amount", betrag).put("subject", text);
   }

   private static JSONObject monat(String name, JSONObject... zeilen) {
      return new JSONObject().put("fullname", name).put("entries", new JSONArray(List.of(zeilen)));
   }

   private static JSONObject jahr(int jahr, String saldo, JSONObject... monate) {
      return new JSONObject().put("year", jahr).put("saldo", saldo).put("month", new JSONArray(List.of(monate)));
   }

   private static String auszug(String saldo, JSONObject... jahre) {
      return antwort(
         new JSONObject().put("coredata", new JSONObject().put("vtn", VTN)).put("contract", new JSONObject().put("currentbalance", saldo))
            .put("transactions", new JSONArray(List.of(jahre)))
      );
   }

   private static String beispiel(String saldo) {
      return auszug(
         saldo, jahr(2026, "&#43; 1.140,00", monat("M&auml;rz", zeile(1, "&#43; 50,00", "Zahlung"), zeile(1, "&#43; 50,00", "Zahlung"))),
         jahr(2025, "&#43; 1.040,00", monat("Dezember", zeile(30, "- 10,00", "Entgelt<br />f&uuml;r Konto")), monat("Januar"))
      );
   }

   @Test
   void vertragWirdNurUeberDieNummerGefunden() throws Exception {
      String zwei = vertraege(vertrag("12345678", "12 345 678 A 01", "a"), vertrag("87654321", "87 654 321 A 01", "b"));
      assertEquals("a", Vertragsdaten.vertrag(zwei, "12345678", ""));
      assertEquals("b", Vertragsdaten.vertrag(zwei, "0087654321", ""));
      assertEquals("b", Vertragsdaten.vertrag(zwei, "87 654 321 01", ""));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(zwei, "2345678", ""));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(zwei, "", ""));
      String gleich = vertraege(vertrag("1", "12 345 678 A 01", "a"), vertrag("2", "12 345 678 A 02", "b"));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(gleich, "12345678", ""));
      assertEquals("b", Vertragsdaten.vertrag(gleich, "1234567802", ""));
   }

   @Test
   void unterkontoWaehltDenVertrag() throws Exception {
      String alle = vertraege(
         vertragMit("T", "03", "12345678 T 03", "Bausparvertrag Darlehensphase", "t3"),
         vertragMit("T", "04", "12345678 T 04", "Bausparvertrag Sparphase", "t4"),
         vertragMit("K", "01", "23456789 K 01", "Bausparvertrag Sparphase", "k1"),
         vertragMit("K", "01", "23456789 K 01", "Tilgungsaussetzungsdarlehen", "k5")
      );
      assertEquals("t4", Vertragsdaten.vertrag(alle, "12345678", "T04%Bausparvertrag Sparphase"));
      assertEquals("t4", Vertragsdaten.vertrag(alle, "12345678", "t 04"));
      assertEquals("t4", Vertragsdaten.vertrag(alle, "12345678", "T04%bausparvertrag SPARPHASE"));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(alle, "12345678", "T04%Sparphase"));
      assertEquals("t3", Vertragsdaten.vertrag(alle, "12345678", "T03%Bausparvertrag Darlehensph"));
      assertEquals("k1", Vertragsdaten.vertrag(alle, "23456789", "K01%Bausparvertrag"));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(alle, "23456789", "K01%Bausparvertrag Spar Ende"));
      assertEquals("k5", Vertragsdaten.vertrag(alle, "23456789", "K01%Tilgungsaussetzungsdarlehen"));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(alle, "12345678", ""));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(alle, "23456789", "K01"));
      assertThrows(Exception.class, () -> Vertragsdaten.vertrag(alle, "12345678", "T05%"));
   }

   private static JSONObject vertragMit(String buchstabe, String nummer, String bsn, String typ, String vtn) {
      return vertrag(nummer, bsn, vtn).put("contractletter", buchstabe).put("type", typ);
   }

   @Test
   void umsaetzeUndSaldo() throws Exception {
      Vertragsdaten.Auszug auszug = Vertragsdaten.auszug(beispiel("&#43; 1.140,00"), VTN);
      assertEquals(new BigDecimal("1140.00"), auszug.saldo());
      assertTrue(auszug.stimmig());
      assertEquals(
         List.of(
            new Vertragsdaten.Buchung(LocalDate.of(2026, 3, 1), new BigDecimal("50.00"), "Zahlung", "20260301/50.00/1"),
            new Vertragsdaten.Buchung(LocalDate.of(2026, 3, 1), new BigDecimal("50.00"), "Zahlung", "20260301/50.00/2"),
            new Vertragsdaten.Buchung(LocalDate.of(2025, 12, 30), new BigDecimal("-10.00"), "Entgelt für Konto", "20251230/-10.00/1")
         ), auszug.buchungen()
      );
      ArrayList<ArrayList<Object>> tabelle = Vertragsdaten.alsTabelle(auszug.buchungen());
      assertEquals(20, tabelle.get(0).size());
      assertEquals("20260301/50.00/1", tabelle.get(0).get(17));
      assertEquals("Entgelt für Konto", tabelle.get(2).get(6), "Verwendungszweck");
      assertEquals("", tabelle.get(2).get(9), "Gegenkonto-Name");
   }

   @Test
   void umsatzOhneBetragWirdAusgelassen() throws Exception {
      JSONObject ohneBetrag = new JSONObject().put("day", 2).put("amount", JSONObject.NULL).put("subject", "Ohne Betrag");
      Vertragsdaten.Auszug auszug = Vertragsdaten.auszug(auszug("0,00", jahr(2026, "0,00", monat("März", ohneBetrag, zeile(1, "1,00", "Gutschrift")))), VTN);
      assertEquals(List.of(new Vertragsdaten.Buchung(LocalDate.of(2026, 3, 1), new BigDecimal("1.00"), "Gutschrift", "20260301/1.00/1")), auszug.buchungen());
      assertEquals(1, auszug.ohneBetrag());
   }

   @Test
   void umsatzOhneBetragsfeldBrichtAb() {
      JSONObject ohneFeld = new JSONObject().put("day", 2).put("subject", "Ohne Feld");
      assertThrows(Exception.class, () -> Vertragsdaten.auszug(auszug("0,00", jahr(2026, "0,00", monat("März", ohneFeld))), VTN));
   }

   @Test
   void leererSaldoNimmtDenDesVorjahres() throws Exception {
      Vertragsdaten.Auszug auszug = Vertragsdaten.auszug(
         auszug("1.000,00", jahr(2026, ""), jahr(2025, "1.000,00", monat("Dezember", zeile(30, "1.000,00", "Einzahlung"))), jahr(2024, "0,00")), VTN
      );
      assertEquals(new BigDecimal("1000.00"), auszug.saldo());
      assertTrue(auszug.stimmig());
   }

   @Test
   void leererSaldoOhneUmsaetzeZaehltAlsNull() throws Exception {
      Vertragsdaten.Auszug auszug = Vertragsdaten.auszug(
         auszug("11.000,00", jahr(2026, "&#43; 11.000,00", monat("Dezember", zeile(30, "&#43; 11.000,00", "Umbuchung"))), jahr(2025, ""), jahr(2024, "")), VTN
      );
      assertTrue(auszug.stimmig());
      assertFalse(Vertragsdaten.auszug(auszug("11.000,00", jahr(2026, "&#43; 11.000,00", monat("Dezember", zeile(30, "&#43; 11.000,00", "Umbuchung"))), jahr(2025, "&#43; 5,00")), VTN).stimmig());
   }

   @Test
   void abweichungenFallenAuf() throws Exception {
      assertFalse(Vertragsdaten.auszug(beispiel("&#43; 1.139,00"), VTN).stimmig());
      assertTrue(Vertragsdaten.auszug(auszug("0,00"), VTN).stimmig());
      assertFalse(Vertragsdaten.auszug(auszug("5,00"), VTN).stimmig());
      assertThrows(Exception.class, () -> Vertragsdaten.auszug(beispiel("&#43; 1.140,00"), "andere"));
      assertThrows(Exception.class, () -> Vertragsdaten.auszug(beispiel("***"), VTN));
      assertThrows(Exception.class, () -> Vertragsdaten.auszug(auszug("1,00", jahr(2026, "1,00", monat("Brumaire", zeile(1, "1,00", "x")))), VTN));
      assertThrows(Exception.class, () -> Vertragsdaten.auszug(auszug("1,00", jahr(2026, "1,00", monat("Februar", zeile(30, "1,00", "x")))), VTN));
      assertThrows(Exception.class, () -> Vertragsdaten.auszug("{\"status\":\"error\"}", VTN));
      assertFalse(Vertragsdaten.istErfolg("<html>Login</html>"));
   }

   @Test
   void abfragenNurAufDemRechnerDerBausparkasse() {
      String rechner = "www.schwaebisch-hall.de";
      assertTrue(WebAuth.istRechner("https://www.schwaebisch-hall.de/mein-konto.html", rechner));
      assertFalse(WebAuth.istRechner("https://login.schwaebisch-hall.de/tfp/", rechner));
      assertFalse(WebAuth.istRechner("https://www.schwaebisch-hall.de.example.org/", rechner));
      assertFalse(WebAuth.istRechner(null, rechner));
   }

   @Test
   void vertragsnummerIstKeineAnmeldekennung() {
      assertTrue(WebAuth.istBrauchbar("erika@example.org", "0012345678"));
      assertTrue(WebAuth.istBrauchbar("9988776655", "0012345678"));
      assertFalse(WebAuth.istBrauchbar("12345678", "0012345678"));
      assertFalse(WebAuth.istBrauchbar("0012 345678", "12345678"));
      assertFalse(WebAuth.istBrauchbar("manuell", "12345678"));
      assertFalse(WebAuth.istBrauchbar("a@b", "12345678"));
      assertFalse(WebAuth.istBrauchbar(null, null));
   }

   @Test
   void meldungNenntDieStellen() {
      Exception fehler = assertThrows(Exception.class, () -> Vertragsdaten.vertrag(vertraege(vertrag("1", "12 345 678 A 01", "a")), "5", ""));
      assertTrue(fehler.getMessage().contains("8 Ziffern"));
   }
}
