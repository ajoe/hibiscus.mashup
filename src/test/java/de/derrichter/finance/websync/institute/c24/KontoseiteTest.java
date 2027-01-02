/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Lesen der Kontoseite der C24 Bank (erfundene Daten). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.c24;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class KontoseiteTest {
   private static final LocalDate HEUTE = LocalDate.of(2027, 1, 2);

   private static JSONObject zeile(String tag, String betrag) {
      return new JSONObject().put("tag", tag).put("name", "Beispielladen").put("kategorie", "Einkauf").put("betrag", betrag)
         .put("link", "/konto/intern/1234567890/umsatz/abc-1?quelle=liste");
   }

   private static List<Kontoseite.Buchung> lies(JSONObject... zeilen) throws Exception {
      return Kontoseite.lies(new JSONArray(List.of(zeilen)).toString(), HEUTE);
   }

   @Test
   void kontoWirdNurUeberDieNummerGefunden() {
      String link = "/konto/intern/0012345678/detail";
      assertTrue(Kontoseite.gehoertZu(link, "0012345678", null));
      assertTrue(Kontoseite.gehoertZu("https://banking.c24.de" + link, "12345678", ""));
      assertTrue(Kontoseite.gehoertZu(link, "", "DE00 5002 4024 0012 3456 78"));
      assertFalse(Kontoseite.gehoertZu(link, "2345678", null));
      assertFalse(Kontoseite.gehoertZu(link, null, null));
      assertFalse(Kontoseite.gehoertZu("/konto/intern/uebersicht", "", ""));
      assertFalse(Kontoseite.gehoertZu(null, "0012345678", null));
   }

   @Test
   void pocketHatEineEigeneNummer() {
      assertTrue(Kontoseite.gehoertZu("/pocket/0012345679", "12345679", null));
      assertTrue(Kontoseite.gehoertZu("https://banking.c24.de/pocket/12345679?von=start", "", "DE00 5002 4024 0012 3456 79"));
      assertFalse(Kontoseite.gehoertZu("/pocket/0012345679", "0012345678", null));
      assertFalse(Kontoseite.gehoertZu("/pocket/anlegen", "0012345679", null));
      assertFalse(Kontoseite.gehoertZu("/pocket/", "", ""));
   }

   @Test
   void saldoDesPocketsMussEindeutigSein() {
      assertEquals(new BigDecimal("1234.56"), Kontoseite.einzigerBetrag(List.of("Urlaub", "DE00 5002 4024 0012 3456 79", "1.234,56 €", "1.234,56 €")));
      assertNull(Kontoseite.einzigerBetrag(List.of("Urlaub", "100,00 €", "500,00 €")));
      assertNull(Kontoseite.einzigerBetrag(List.of("Urlaub", "")));
   }

   @Test
   void betraege() {
      assertEquals(new BigDecimal("-1234.56"), Kontoseite.betrag("-1.234,56 €"));
      assertEquals(new BigDecimal("-12.30"), Kontoseite.betrag("\u2212 12,30\u00a0€"));
      assertEquals(new BigDecimal("1234.00"), Kontoseite.betrag("+1234,00 €"));
      assertNull(Kontoseite.betrag(""));
      assertNull(Kontoseite.betrag(null));
      assertNull(Kontoseite.betrag("12.30 €"));
      assertNull(Kontoseite.betrag("***"));
   }

   @Test
   void datumOhneJahrRichtetSichNachDerZeileDarueber() {
      assertEquals(LocalDate.of(2025, 11, 29), Kontoseite.tag("29. November 2025", null, HEUTE));
      assertEquals(LocalDate.of(2027, 1, 1), Kontoseite.tag("1. Januar", null, HEUTE));
      assertEquals(LocalDate.of(2026, 12, 31), Kontoseite.tag("31. Dezember", LocalDate.of(2027, 1, 1), HEUTE));
      assertEquals(LocalDate.of(2026, 12, 31), Kontoseite.tag("31. Dezember", null, HEUTE));
      assertEquals(LocalDate.of(2024, 2, 29), Kontoseite.tag("29. Februar", LocalDate.of(2025, 3, 1), HEUTE));
      assertEquals(HEUTE, Kontoseite.tag("Heute", null, HEUTE));
      assertEquals(LocalDate.of(2027, 1, 1), Kontoseite.tag("Gestern", HEUTE, HEUTE));
      assertNull(Kontoseite.tag("", null, HEUTE));
      assertNull(Kontoseite.tag("Neuigkeiten", null, HEUTE));
   }

   @Test
   void umsaetzeAlsTabelle() throws Exception {
      List<Kontoseite.Buchung> buchungen = lies(zeile("Vorgemerkt", "-5,00 €"), zeile("2. Januar", "-10,50 €"), zeile("30. Dezember", "100,00 €"));

      assertEquals(2, buchungen.size());
      assertEquals(LocalDate.of(2026, 12, 30), buchungen.get(1).tag());
      List<Object> zeile = Kontoseite.alsTabelle(buchungen).get(0);
      assertEquals(20, zeile.size());
      assertEquals(-10.5, zeile.get(2));
      assertEquals("Einkauf", zeile.get(5));
      assertEquals("Beispielladen", zeile.get(9));
      assertEquals("abc-1", zeile.get(17));
      assertEquals(1, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }

   @Test
   void unlesbaresBrichtAb() {
      assertTrue(assertThrows(Exception.class, () -> lies(zeile("2. Januar", "unbekannt"))).getMessage().startsWith("Der Betrag"));
      assertTrue(assertThrows(Exception.class, () -> lies(zeile("", "-1,00 €"))).getMessage().startsWith("Das Datum"));
   }

   @Test
   void endeDesNachladens() throws Exception {
      List<Kontoseite.Buchung> buchungen = lies(zeile("2. Januar", "-10,50 €"), zeile("30. Dezember", "100,00 €"));
      assertTrue(Kontoseite.reichtBis(buchungen, LocalDate.of(2026, 12, 31)));
      assertFalse(Kontoseite.reichtBis(buchungen, LocalDate.of(2026, 12, 30)));
      assertFalse(Kontoseite.reichtBis(buchungen, null));
      assertFalse(Kontoseite.reichtBis(List.of(), HEUTE));
      assertTrue(Kontoseite.istVollstaendig(buchungen, 89.5));
      assertFalse(Kontoseite.istVollstaendig(buchungen, 100.0));
   }
}
