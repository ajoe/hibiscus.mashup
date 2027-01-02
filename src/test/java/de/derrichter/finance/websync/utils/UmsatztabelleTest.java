/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die gemeinsame Umsatztabelle (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class UmsatztabelleTest {
   private static Umsatztabelle.Buchung buchung(int tag, String zweck) {
      LocalDate datum = LocalDate.of(2026, 12, tag);
      return new Umsatztabelle.Buchung(datum, datum.minusDays(1), new BigDecimal("-12.34"), "Kauf", zweck, "", "Beispielmarkt");
   }

   private static BigDecimal saldo(String saldo, String verfuegbar, String rahmen, String reserviert) {
      return Umsatztabelle.kartensaldo(new BigDecimal(saldo), new BigDecimal(verfuegbar), new BigDecimal(rahmen), new BigDecimal(reserviert));
   }

   @Test
   void leitetDasVorzeichenDesKartensaldosAb() {
      assertEquals(new BigDecimal("-150.00"), saldo("150.00", "850.00", "1000", "0").setScale(2));
      assertEquals(new BigDecimal("-150.00"), saldo("-150.00", "850.00", "1000", "0").setScale(2));
      assertEquals(new BigDecimal("-150.00"), saldo("150.00", "820.00", "1000", "30.00").setScale(2));
      assertEquals(new BigDecimal("50.00"), saldo("50.00", "1050.00", "1000", "0").setScale(2));
      assertEquals(new BigDecimal("50.00"), saldo("50.00", "1020.00", "1000", "30.00").setScale(2));
      assertEquals(0, saldo("0", "1000", "1000", "0").signum());
   }

   @Test
   void nimmtBeiUnbekanntenAbzuegenDieRichtungDesVerfuegbarenBetrags() {
      assertEquals(new BigDecimal("-150.00"), saldo("150.00", "840.00", "1000", "0"));
      assertEquals(new BigDecimal("20.00"), saldo("20.00", "1000", "1000", "0"));
   }

   @Test
   void verbindetTexteOhneWiederholung() {
      assertEquals("Beispielmarkt Musterstadt 12,00 USD", Umsatztabelle.text(" Beispielmarkt \n Musterstadt", "Musterstadt", null, "", "12,00 USD"));
   }

   @Test
   void liestDenTagOhneUhrzeit() {
      assertEquals(LocalDate.of(2026, 12, 29), Umsatztabelle.tag("2026-12-29T23:59"));
      assertEquals(LocalDate.of(2026, 12, 29), Umsatztabelle.tag("2026-12-29"));
   }

   @Test
   void liefertDenZeitraumNeuesteZuerst() {
      List<Umsatztabelle.Buchung> aufsteigend = List.of(buchung(1, "alt"), buchung(10, "morgens"), buchung(10, "abends"), buchung(20, "neu"));

      assertEquals(
         List.of("abends", "morgens", "alt"),
         Umsatztabelle.zeitraum(aufsteigend, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 19)).stream().map(Umsatztabelle.Buchung::zweck).toList()
      );
   }

   @Test
   void bautDieZeilen() {
      ArrayList<Object> zeile = Umsatztabelle.zeile(buchung(10, "Einkauf"), 1);

      assertEquals(20, zeile.size());
      assertEquals(-12.34, zeile.get(2));
      assertEquals("Kauf", zeile.get(5));
      assertEquals("Einkauf", zeile.get(6));
      assertEquals("Beispielmarkt", zeile.get(9));
      assertEquals(1, zeile.get(18));
      assertEquals(Boolean.FALSE, zeile.get(19));
   }

   @Test
   void nummerDerBankStehtInDerSpalteDerTransaktionsId() {
      LocalDate tag = LocalDate.of(2026, 12, 10);
      ArrayList<Object> zeile = Umsatztabelle.zeile(new Umsatztabelle.Buchung(tag, tag, BigDecimal.ONE, "Zins", "Zins", "", "", "u1"), 1);

      assertEquals(20, zeile.size());
      assertEquals("u1", zeile.get(17));
      assertEquals("", Umsatztabelle.zeile(buchung(10, "Einkauf"), 1).get(17));
   }
}
