/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Antworten der Ayvens Bank (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.leaseplanbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class NeuesPortalTest {
   private static final String KONTO = "1234567890";
   private static final String UMSAETZE = """
      [{"date":"2026-12-20T00:00:00","reference":"DE00 1234 5678 0000 0000 01","description":"Sparen<br>  Dezember","amount":250.5},
       {"date":"2026-12-10","reference":"NL00LPLN1234567890","description":"Zinsen November","amount":1.23},
       {"date":"2026-12-01","reference":"NL00ABCD0123456789","description":"Auszahlung","amount":-40},
       {"date":"2026-11-30","reference":null,"description":"zu alt","amount":-1}]
      """;

   @Test
   void umsaetzeImZeitraum() throws Exception {
      List<ArrayList<Object>> zeilen = NeuesPortal.umsaetze(UMSAETZE, LocalDate.of(2026, 12, 1), KONTO);
      assertEquals(3, zeilen.size(), "der Umsatz vor dem Zeitraum fehlt");
      zeilen.forEach(zeile -> assertEquals(20, zeile.size(), "Felder, die DataWorker erwartet"));

      ArrayList<Object> eingang = zeilen.get(0);
      assertEquals("20.12.2026", new SimpleDateFormat("dd.MM.yyyy").format(eingang.get(0)));
      assertEquals(250.5, eingang.get(2));
      assertEquals("Überweisung", eingang.get(5));
      assertEquals("Sparen Dezember", eingang.get(6));
      assertEquals("DE00123456780000000001", eingang.get(7));
      assertEquals("0000000001", eingang.get(10));
      assertEquals("12345678", eingang.get(11));
      assertEquals(1, eingang.get(18));
      assertEquals(Boolean.FALSE, eingang.get(19));

      ArrayList<Object> zinsen = zeilen.get(1);
      assertEquals("Zinszahlung", zinsen.get(5));
      assertEquals("", zinsen.get(7), "das eigene Konto ist kein Gegenkonto");
      assertEquals("", zinsen.get(10));

      ArrayList<Object> auszahlung = zeilen.get(2);
      assertEquals(-40.0, auszahlung.get(2));
      assertEquals("NL00ABCD0123456789", auszahlung.get(7));
      assertEquals("", auszahlung.get(11), "Bankleitzahl nur bei deutscher IBAN");
   }

   @Test
   void keineUmsaetze() throws Exception {
      assertTrue(NeuesPortal.umsaetze("[]", LocalDate.of(2026, 1, 1), KONTO).isEmpty());
   }

   @Test
   void datumInDeutscherZeit() {
      assertEquals(LocalDate.of(2026, 12, 20), NeuesPortal.tag("2026-12-19T23:00:00Z"));
      assertEquals(LocalDate.of(2026, 12, 20), NeuesPortal.tag("2026-12-20T00:00:00"));
      assertEquals(LocalDate.of(2026, 12, 20), NeuesPortal.tag("2026-12-20"));
   }

   @Test
   void saldoDesTagesgeldkontos() throws Exception {
      List<String> protokoll = new ArrayList<>();
      assertEquals(1234.5, NeuesPortal.saldo("{\"accounts\":[{\"iban\":\"NL00 LPLN 1234 5678 90\",\"amount\":1234.5}]}", KONTO, protokoll::add));
      assertTrue(protokoll.isEmpty());

      assertEquals(7.0, NeuesPortal.saldo("{\"accounts\":[{\"amount\":7}]}", KONTO, protokoll::add));
      assertEquals(1, protokoll.size(), "Hinweis, wenn die Bank die Kontonummer nicht nennt");
      assertFalse(protokoll.get(0).contains(KONTO));
   }

   @Test
   void mehrereKontenOhnePassendeNummerBrechenAb() {
      String json = "{\"accounts\":[{\"amount\":1},{\"amount\":2}]}";
      assertThrows(Exception.class, () -> NeuesPortal.saldo(json, KONTO, text -> { }));
      assertThrows(Exception.class, () -> NeuesPortal.saldo("{\"accounts\":[]}", KONTO, text -> { }));
   }

   @Test
   void unbekannterAufbauNenntFelderAberKeineInhalte() {
      Exception fehler = assertThrows(
         Exception.class, () -> NeuesPortal.umsaetze("[{\"bookingDate\":\"2026-12-01\",\"text\":\"Beispielmarkt\"}]", LocalDate.of(2026, 1, 1), KONTO)
      );
      assertTrue(fehler.getMessage().contains("bookingDate, text"), fehler.getMessage());
      assertFalse(fehler.getMessage().contains("Beispielmarkt"), fehler.getMessage());
   }

   @Test
   void angemeldetErstNachDemSmsCode() {
      assertTrue(NeuesPortal.istBestaetigt("{\"user\":{\"isOtpVerified\":true}}"));
      assertFalse(NeuesPortal.istBestaetigt("{\"user\":{\"isOtpVerified\":false}}"));
      assertFalse(NeuesPortal.istBestaetigt("{}"));
      assertFalse(NeuesPortal.istBestaetigt("null"));
      assertFalse(NeuesPortal.istBestaetigt("<html>"));
   }
}
