/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test der Umwandlung von Konten und Umsätzen von Revolut Business mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.revolut.Kontodaten.Bankverbindung;
import de.derrichter.finance.websync.institute.revolut.Umsatzdaten.Buchung;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class UmsatzdatenTest {
   private static final String KONTO = "konto-eur";

   private static JSONObject umsatz(String id, String art, String gebucht, JSONObject... teile) {
      return new JSONObject().put("id", id).put("type", art).put("state", "completed").put("created_at", "2026-11-02T10:00:00.123456Z")
         .put("completed_at", gebucht).put("legs", new JSONArray(List.of(teile)));
   }

   private static JSONObject teil(String konto, String betrag, String gebuehr, String saldo, String beschreibung) {
      return new JSONObject().put("leg_id", "teil-" + konto).put("account_id", konto).put("amount", new BigDecimal(betrag))
         .put("fee", new BigDecimal(gebuehr)).put("balance", new BigDecimal(saldo)).put("currency", "EUR").put("description", beschreibung);
   }

   @Test
   void uebernimmtKartenzahlungMitGebuehrAlsEigeneZeile() throws Exception {
      JSONObject zahlung = umsatz("u1", "card_payment", "2026-11-04T09:30:00Z", teil(KONTO, "-47.80", "0.66", "951.54", "Musterladen"))
         .put("merchant", new JSONObject().put("name", "Musterladen"))
         .put("card", new JSONObject().put("card_number", "123456******7890").put("first_name", "Erika"));
      zahlung.getJSONArray("legs").getJSONObject(0).put("bill_amount", -52.5).put("bill_currency", "USD");

      ArrayList<ArrayList<Object>> tabelle = Umsatzdaten.alsTabelle(Umsatzdaten.gebuchte(List.of(zahlung), KONTO), "EUR");

      assertEquals(2, tabelle.size());
      assertTrue(tabelle.stream().allMatch(zeile -> zeile.size() == 20));
      ArrayList<Object> gebuehr = tabelle.get(0);
      ArrayList<Object> karte = tabelle.get(1);
      assertEquals(-0.66, gebuehr.get(2));
      assertEquals("Gebühr", gebuehr.get(5));
      assertEquals(-47.8, karte.get(2));
      assertEquals("Kartenzahlung", karte.get(5));
      assertEquals("Musterladen", karte.get(9));
      assertEquals("Originalbetrag: -52,50 USD\nKarte: 123456******7890", karte.get(12));
      assertEquals("u1/teil-" + KONTO, karte.get(17));
      assertEquals("u1/teil-" + KONTO + "/fee", gebuehr.get(17));
   }

   @Test
   void nimmtNurGebuchteTeileDiesesKontos() throws Exception {
      JSONObject offen = umsatz("offen", "card_payment", "2026-11-05T09:00:00Z", teil(KONTO, "-5", "0", "95", "Musterladen")).put("state", "pending");
      offen.remove("completed_at");
      JSONObject umbuchung = umsatz(
         "umbuchung", "transfer", "2026-11-03T09:00:00Z", teil("konto-usd", "-10", "0", "0", "To Main"), teil(KONTO, "10", "0", "100", "From Reserve")
      );
      List<Buchung> buchungen = Umsatzdaten.gebuchte(List.of(offen, umbuchung), KONTO);
      assertEquals(1, buchungen.size());
      assertEquals(0, BigDecimal.TEN.compareTo(buchungen.get(0).betrag()));
      assertEquals("Reserve", buchungen.get(0).gegenkonto());
   }

   @Test
   void sortiertNachBuchungUndRechnetInDeutscheZeit() throws Exception {
      List<Buchung> buchungen = Umsatzdaten.gebuchte(
         List.of(
            umsatz("a", "topup", "2026-11-03T23:30:00Z", teil(KONTO, "1", "0", "1", "Payment from Erika Muster")).put("reference", "Rechnung 7"),
            umsatz("b", "transfer", "2026-11-09T08:00:00Z", teil(KONTO, "-1", "0", "0", "To Max Muster"))
         ), KONTO
      );
      assertEquals("Max Muster", buchungen.get(0).gegenkonto());
      assertEquals("Erika Muster", buchungen.get(1).gegenkonto());
      assertEquals("Rechnung 7 Payment from Erika Muster", buchungen.get(1).zweck());
      assertEquals(LocalDate.of(2026, 11, 4), buchungen.get(1).tag());
   }

   @Test
   void erkenntAnZwischensaldenObDieGebuehrImBetragSteckt() throws Exception {
      JSONObject davor = umsatz("a", "topup", "2026-11-01T08:00:00Z", teil(KONTO, "100", "0", "100", "Payment from Erika Muster"));
      JSONObject extra = umsatz("b", "transfer", "2026-11-02T08:00:00Z", teil(KONTO, "-10", "0.20", "89.80", "To Max Muster"));
      JSONObject imBetrag = umsatz("b", "transfer", "2026-11-02T08:00:00Z", teil(KONTO, "-10", "0.20", "90", "To Max Muster"));
      assertFalse(Umsatzdaten.istGebuehrImBetrag(Umsatzdaten.gebuchte(List.of(davor, extra), KONTO)));
      assertTrue(Umsatzdaten.istGebuehrImBetrag(Umsatzdaten.gebuchte(List.of(davor, imBetrag), KONTO)));
      assertFalse(Umsatzdaten.istGebuehrImBetrag(List.of()));
   }

   @Test
   void brichtBeiUnlesbaremUmsatzAb() {
      JSONObject ohneBetrag = umsatz("a", "topup", "2026-11-01T08:00:00Z", teil(KONTO, "1", "0", "1", "x"));
      ohneBetrag.getJSONArray("legs").getJSONObject(0).remove("amount");
      assertThrows(Exception.class, () -> Umsatzdaten.gebuchte(List.of(ohneBetrag), KONTO));
      JSONObject ohneTag = umsatz("a", "topup", "kein Datum", teil(KONTO, "1", "0", "1", "x"));
      assertThrows(Exception.class, () -> Umsatzdaten.gebuchte(List.of(ohneTag), KONTO));
   }

   @Test
   void liestKontenOhneKryptowaehrungen() throws Exception {
      List<Kontodaten> konten = Kontodaten.aus(new JSONArray("""
         [{"id":"1","name":"Main","balance":90.5,"current_balance":100.5,"currency":"EUR","created_at":"2025-03-01T08:00:00.1Z"},
          {"id":"2","balance":0.12345678,"currency":"BTC","created_at":"2025-03-01T08:00:00Z"},
          {"id":"3","balance":7,"currency":"USD","created_at":"2025-03-01T08:00:00Z"}]"""));
      assertEquals(List.of("Main (EUR)", "Konto ohne Namen (USD)"), konten.stream().map(Kontodaten::anzeige).toList());
      assertEquals(new BigDecimal("100.5"), konten.get(0).saldo());
      assertEquals(new BigDecimal("90.5"), konten.get(0).verfuegbar());
      assertEquals(konten.get(1).verfuegbar(), konten.get(1).saldo());
   }

   @Test
   void ordnetKontoNachIbanOderKontonummerZu() {
      List<Bankverbindung> banken = Kontodaten.bankverbindungen(
         new JSONArray("[{\"iban\":\"LT00 3250 0123 4567 8901\",\"bic\":\"REVOLT21\"},{\"account_no\":\"12345678\",\"sort_code\":\"000000\"}]")
      );
      assertEquals(1, banken.size());
      Bankverbindung bank = banken.get(0);
      assertTrue(Kontodaten.passt(bank, "lt00 3250 0123 4567 8901", "1"));
      assertFalse(Kontodaten.passt(bank, "LT003250099999999999", "2345678901"));
      assertTrue(Kontodaten.passt(bank, null, "2345678901"));
      assertFalse(Kontodaten.passt(bank, "", "8901"));
   }

   @Test
   void auszugHatKopfUndNurSaldo() throws Exception {
      Kontodaten konto = Kontodaten.aus(
         new JSONArray("[{\"id\":\"1\",\"balance\":90.5,\"current_balance\":100.5,\"currency\":\"EUR\",\"created_at\":\"2025-03-01T08:00:00Z\"}]")
      ).get(0);
      ArrayList<Object> auszug = Umsatzdaten.nurSaldo(konto, "1234567890");
      assertEquals(12, auszug.size());
      assertEquals(100.5, ((List<?>)auszug.get(4)).get(1));
      assertEquals(90.5, ((List<?>)auszug.get(5)).get(1));
   }
}
