/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für das Lesen des neuen Advanzia-Kundenportals (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Ergebnis;
import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import java.time.Duration;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.support.ui.FluentWait;

class NeuesPortalTest {
   private static final LocalDate HEUTE = LocalDate.of(2027, 1, 10);
   private static final List<String> JANUAR = List.of("Beispielmarkt", "05.01.27", "-12,30 €", "Beispielmarkt 05.01.27 -12,30 €");
   private static final List<String> DEZEMBER_ALT = List.of("Musterladen", "03.12.26", "-1.234,56 €", "Musterladen 03.12.26 -1.234,56 €");
   private static final List<String> DEZEMBER = List.of("Einzahlung", "28.12.26", "100,00 €", "Einzahlung 28.12.26 100,00 €");
   private static final List<String> NOVEMBER = List.of("Testshop", "30.11.26", "-1,00 €", "Testshop 30.11.26 -1,00 €");

   private final List<String> meldungen = new ArrayList<>();

   /** Nachgebautes Portal: Nach jedem Wechsel sind noch {@code traege} Abfragen lang die alten Umsätze zu sehen. */
   private static final class Portal implements JavascriptExecutor {
      private final List<String> namen;
      private final List<List<List<String>>> monate;
      private final int traege;
      private int index;
      private int rest;

      Portal(int traege, List<String> namen, List<List<List<String>>> monate) {
         this.traege = traege;
         this.namen = namen;
         this.monate = monate;
      }

      @Override
      public Object executeScript(String skript, Object... args) {
         if (skript.equals(NeuesPortal.ZURUECK_SKRIPT)) {
            index++;
            rest = traege;
         }
         if (!skript.equals(NeuesPortal.STAND_SKRIPT)) {
            return null;
         }
         int liste = rest-- > 0 ? index - 1 : index;
         return Map.of("monat", namen.get(index), "zurueck", index < namen.size() - 1, "umsaetze", monate.get(liste));
      }

      @Override
      public Object executeAsyncScript(String skript, Object... args) {
         throw new UnsupportedOperationException();
      }
   }

   private Ergebnis lies(Portal portal, LocalDate von) throws Exception {
      FluentWait<JavascriptExecutor> warten = new FluentWait<JavascriptExecutor>(portal).withTimeout(Duration.ofSeconds(2L)).pollingEvery(Duration.ofMillis(1L));
      return NeuesPortal.leseUmsaetze(portal, warten, von, HEUTE, meldungen::add);
   }

   @Test
   void liestMonateBisZumAnfangsdatum() throws Exception {
      Portal portal = new Portal(6, List.of("Januar", "Dezember", "November"), List.of(List.of(JANUAR), List.of(DEZEMBER, DEZEMBER_ALT), List.of(NOVEMBER)));
      Ergebnis ergebnis = lies(portal, LocalDate.of(2026, 12, 10));
      assertEquals(
         List.of(new Umsatz(LocalDate.of(2027, 1, 5), -12.30, "Beispielmarkt"), new Umsatz(LocalDate.of(2026, 12, 28), 100.0, "Einzahlung")),
         ergebnis.umsaetze());
      assertEquals(1, portal.index, "der November wird nicht mehr gebraucht");
      assertTrue(meldungen.isEmpty(), meldungen.toString());
   }

   @Test
   void meldetWennDieBankNichtWeitGenugZurueckgeht() throws Exception {
      Portal portal = new Portal(0, List.of("Januar", "Dezember"), List.of(List.of(), List.of(DEZEMBER_ALT)));
      assertEquals(1, lies(portal, LocalDate.of(2026, 3, 1)).umsaetze().size());
      assertEquals(2, meldungen.size(), meldungen.toString());
      assertTrue(meldungen.get(0).contains("Januar") && meldungen.get(0).contains("keine Umsätze"));
      assertTrue(meldungen.get(1).contains("erst ab Dezember"));
   }

   @Test
   void umsaetzeOhneDatumGeltenAlsNichtGebucht() throws Exception {
      List<String> offen = List.of("Beispielmarkt", "Ausstehend", "-5,00 €", "Beispielmarkt Ausstehend -5,00 €");
      Ergebnis ergebnis = lies(new Portal(0, List.of("Januar"), List.of(List.of(offen, JANUAR))), LocalDate.of(2027, 1, 1));
      assertEquals(1, ergebnis.umsaetze().size());
      assertEquals(-5.0, ergebnis.nichtGebucht());

      Portal englisch = new Portal(0, List.of("Januar"), List.of(List.of(List.of("Shop", "1/5/27", "-5,00 €", ""))));
      assertThrows(Exception.class, () -> lies(englisch, LocalDate.of(2027, 1, 1)));
   }

   @Test
   void abgelehnteUmsaetzeWerdenNichtUebernommen() throws Exception {
      List<String> abgelehnt = List.of("Beispielmarkt", "06.01.27", "-20,00 €", "_transactions__item_1w5ue_12 Abgelehnt 06.01.27 -20,00 €");
      List<String> klasse = List.of("Testshop", "07.01.27", "-3,00 €", "_transactions__amount--declined_1w5ue_60 07.01.27 -3,00 €");
      List<String> haendler = List.of("Storno-Reisen", "08.01.27", "-4,00 €", "_transactions__item_1w5ue_12 Reisen 08.01.27 -4,00 €");
      Ergebnis ergebnis = lies(new Portal(0, List.of("Januar"), List.of(List.of(abgelehnt, klasse, haendler, JANUAR))), LocalDate.of(2027, 1, 1));
      assertEquals(List.of("Storno-Reisen", "Beispielmarkt"), ergebnis.umsaetze().stream().map(Umsatz::haendler).toList(), "der Händlername zählt nicht");
      assertEquals(0.0, ergebnis.nichtGebucht());
      assertEquals(List.of("2 abgelehnte Umsätze im Januar werden nicht übernommen"), meldungen);
   }

   @Test
   void haengenderMonatswechselBrichtAb() {
      Portal portal = new Portal(Integer.MAX_VALUE, List.of("Januar", "Dezember"), List.of(List.of(JANUAR), List.of(DEZEMBER)));
      assertThrows(Exception.class, () -> lies(portal, LocalDate.of(2026, 12, 1)));
   }

   @Test
   void unlesbarerBetragBrichtAb() {
      Portal portal = new Portal(0, List.of("Januar"), List.of(List.of(List.of("Shop", "05.01.27", "5.00 CHF", ""))));
      assertThrows(Exception.class, () -> lies(portal, LocalDate.of(2027, 1, 1)));
   }

   @Test
   void betraegeMitVorzeichen() {
      assertEquals(List.of(-1234.56, 5000.0, 3765.44), NeuesPortal.betraege("Saldo-1.234,56 €5.000,00 €Verfügbar3.765,44 €"));
      assertEquals(List.of(-9.99, 9.99), NeuesPortal.betraege("\u22129,99 € +9,99 €"), "auch das typografische Minus");
   }

   @Test
   void saldoUndVerfuegbarerBetrag() {
      assertEquals(List.of(-1234.56, 3765.44), NeuesPortal.salden(NeuesPortal.betraege("Saldo-1.234,56 €5.000,00 €Verfügbar3.765,44 €")));
      assertEquals(List.of(0.0, 5000.0), NeuesPortal.salden(NeuesPortal.betraege("Saldo5.000,00 €Verfügbar5.000,00 €")), "ohne offenen Saldo steht dort nur der Kreditrahmen");
      assertEquals(List.of(-0.1, 4999.9), NeuesPortal.salden(List.of(5000.0, 4999.9)));
      assertEquals(List.of(-12.3, 4987.7), NeuesPortal.salden(List.of(-12.3, 4987.7)));
      assertEquals(List.of(-12.3, Double.NaN), NeuesPortal.salden(List.of(-12.3)));
      assertEquals(List.of(), NeuesPortal.salden(List.of(5000.0)), "ein einzelner Kreditrahmen ist kein Saldo");
      assertEquals(List.of(), NeuesPortal.salden(List.of()));
   }

   @Test
   void monatsnameOhneJahr() throws Exception {
      assertEquals(YearMonth.of(2026, 12), NeuesPortal.angezeigterMonat("Dezember", YearMonth.of(2027, 1)));
      assertThrows(Exception.class, () -> NeuesPortal.angezeigterMonat("December", YearMonth.of(2027, 1)));
   }

   @Test
   void tabelleHatDieSpaltenVonWebPull() {
      List<Object> zeile = NeuesPortal.alsTabelle(List.of(new Umsatz(LocalDate.of(2027, 1, 5), -12.30, "Beispielmarkt"))).get(0);
      assertEquals(20, zeile.size());
      assertEquals(-12.30, zeile.get(2));
      assertEquals("Beispielmarkt", zeile.get(6));
      assertEquals(1, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }
}
