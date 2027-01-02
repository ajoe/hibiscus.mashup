/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Prüft das Lesen der Kreditkartendaten der Postbank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.postbanktask;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

/** Alle Werte sind erfunden. */
class KartendatenTest {
   private static final String UEBERSICHT = "{'groups':[{'products':[{'id':'GIRO-1','category':'CURRENT_ACCOUNT','balance':{'balance':'1.00'}},"
      + "{'id':'KARTE-1','category':'CREDIT_CARD','details':{'creditCardNumber':'4000********0002'}},"
      + "{'id':'KARTE-2','category':'CREDIT_CARD','details':{'creditCardNumber':'4000********0010'}}]},{}]}";

   private static JSONObject json(String text) {
      return new JSONObject(text);
   }

   private static Umsatztabelle.Buchung umsatz(String felder) throws Exception {
      return Kartendaten.umsaetze(List.of(json("{'authorizations':[{'id':'VORGEMERKT'}],'bookedTransactions':[{" + felder + "}]}"))).get(0);
   }

   @Test
   void findetDieKarteMitVollerUndMaskierterNummer() throws Exception {
      List<JSONObject> karten = Kartendaten.karten(json(UEBERSICHT));

      assertEquals(2, karten.size(), "Girokonten zählen nicht");
      assertEquals("KARTE-2", Kartendaten.karte(karten, "4000123412340010").getString("id"));
      assertEquals("KARTE-1", Kartendaten.karte(karten, "4000********0002").getString("id"));
      assertEquals("KARTE-1", Kartendaten.karte(karten, "4000 **** **** 0002").getString("id"));
      Exception fehlt = assertThrows(Exception.class, () -> Kartendaten.karte(karten, "4000123412349999"));
      assertFalse(fehlt.getMessage().contains("9999"), "keine Kartennummer in der Meldung");
   }

   @Test
   void liestSaldoUndLimit() throws Exception {
      assertEquals(new BigDecimal("-12.34"), Kartendaten.saldo(json("{'bookedBalance':'-12.34','realtimeBalance':'-20','currencyCode':'EUR'}")));
      assertEquals(new BigDecimal("-20"), Kartendaten.saldo(json("{'bookedBalance':null,'realtimeBalance':'-20','currencyCode':'EUR'}")));
      assertThrows(Exception.class, () -> Kartendaten.saldo(json("{'bookedBalance':'1','currencyCode':'USD'}")));
      assertEquals(new BigDecimal("987.66"), Kartendaten.verfuegbar(json("{'creditLimit':{'available':{'currencyCode':'EUR','value':'987.66'}}}")));
      assertNull(Kartendaten.verfuegbar(json("{}")));
   }

   @Test
   void liestEinenUmsatzInFremdwaehrung() throws Exception {
      assertEquals(
         new Umsatztabelle.Buchung(
            LocalDate.of(2026, 12, 4), LocalDate.of(2026, 12, 3), new BigDecimal("-18.40"), "Kartenzahlung", "BEISPIEL SHOP, MUSTERSTADT (-20,00 USD, Kurs 1,08696)",
            "", "", "U-1"
         ),
         umsatz(
            "'id':'U-1','voucherDate':'2026-12-03','receiptDate':'2026-12-04','bookingDate':'2026-12-31','amount':'-18.40','currencyCode':'EUR',"
               + "'originalAmount':'-20.00','originalCurrencyCode':'USD','conversionRate':'1.08696','remittanceInformation':'BEISPIEL SHOP, MUSTERSTADT',"
               + "'transactionTypeLabel':'Kartenzahlung','counterPartyName':null"
         )
      );
   }

   @Test
   void kommtMitWenigenAngabenAus() throws Exception {
      Umsatztabelle.Buchung zinsen = umsatz("'id':'U-2','takenDate':'2026-12-05','amount':-1.5,'currencyCode':'EUR','transactionTypeLabel':'Sollzinsen'");

      assertEquals(LocalDate.of(2026, 12, 5), zinsen.datum());
      assertEquals(LocalDate.of(2026, 12, 5), zinsen.valuta());
      assertEquals("Sollzinsen", zinsen.zweck());
      assertThrows(Exception.class, () -> umsatz("'id':'U-3','amount':'1','currencyCode':'EUR'"), "ohne Datum");
      assertThrows(Exception.class, () -> umsatz("'id':'U-4','takenDate':'2026-12-05','currencyCode':'EUR'"), "ohne Betrag");
   }

   @Test
   void erkenntWeitereSeitenUndFehlendeFreigabe() {
      assertTrue(Kartendaten.gehtWeiter(json("{'next':'abc'}")));
      assertFalse(Kartendaten.gehtWeiter(json("{'next':null}")));
      assertFalse(Kartendaten.gehtWeiter(json("{}")));
      assertTrue(Kartendaten.istGekuerzt(json("{'messages':[{'type':'/transaction-overview/2fa-required-for-more-transactions'}]}")));
      assertFalse(Kartendaten.istGekuerzt(json("{'messages':[]}")));
      assertEquals(1L, Kartendaten.kuenftige(List.of(json("{'bookedTransactions':[{'bookingDate':'2027-01-31'},{'bookingDate':'2026-12-01'},{}]}")), LocalDate.of(2027, 1, 1)));
   }

   @Test
   void fragtHoechstensAchtzehnMonateAb() {
      LocalDate heute = LocalDate.of(2027, 1, 1);

      assertEquals(LocalDate.of(2026, 11, 17), WebPull.abfrageVon(LocalDate.of(2026, 12, 1), heute));
      assertEquals(LocalDate.of(2025, 7, 2), WebPull.abfrageVon(LocalDate.of(2012, 1, 1), heute));
   }
}
