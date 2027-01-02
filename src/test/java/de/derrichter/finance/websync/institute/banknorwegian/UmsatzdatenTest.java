/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Auswertung der Bank Norwegian (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class UmsatzdatenTest {
   private static final LocalDate VON = LocalDate.of(2026, 1, 1);
   private static final LocalDate BIS = LocalDate.of(2026, 12, 31);
   private static final String IBAN = "NO9386011117947";
   private static final String KAUF = "{'accountTransactionId':7,'amount':-18.4,'currencyAmount':-20.5,'currencyCode':'USD','isCurrencyTx':true,'isBooked':true,"
      + "'isScheduledWithdrawal':false,'postingDate':'2026-12-12T00:00','valueDate':'2026-12-11T00:00','transactionText':'BEISPIEL SHOP','message':'',"
      + "'merchantCity':'Musterstadt','transactionTypeText':'Kauf','foreignAccountNo':null,'foreignNameAddress':null}";
   private static final String EINZAHLUNG = "{'accountTransactionId':8,'amount':100,'currencyAmount':100,'currencyCode':'EUR','isCurrencyTx':false,'isBooked':true,"
      + "'postingDate':'2026-12-01T00:00','valueDate':null,'transactionText':'Von Erika Beispiel','message':'Sparen','merchantCity':null,"
      + "'transactionTypeText':'Einzahlung','foreignAccountNo':'NO93 8601 1117 947','foreignNameAddress':'Erika Beispiel'}";
   private static final String OHNE_NUMMER = "{'accountTransactionId':null,'amount':-5,'isBooked':true,'postingDate':'2026-12-28T00:00','transactionText':'Tankstelle'}";
   private static final String GEPLANT = "{'accountTransactionId':9,'amount':-6,'isBooked':false,'postingDate':'2026-12-30T00:00','transactionText':'Dauerauftrag'}";

   private static JSONArray liste(String... umsaetze) {
      return new JSONArray("[" + String.join(",", umsaetze) + "]");
   }

   @Test
   void liestGebuchteOhneVorgemerkteUndGeplante() throws Exception {
      JSONArray umsaetze = liste(OHNE_NUMMER, GEPLANT, KAUF, EINZAHLUNG);

      assertEquals(
         List.of(
            new Umsatztabelle.Buchung(
               LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 11), new BigDecimal("-18.4"), "Kauf", "BEISPIEL SHOP Musterstadt 20,5 USD", "", ""
            ),
            new Umsatztabelle.Buchung(
               LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), new BigDecimal("100"), "Einzahlung", "Von Erika Beispiel Sparen", IBAN, "Erika Beispiel"
            )
         ),
         Umsatzdaten.gebuchte(umsaetze, VON, BIS)
      );
   }

   @Test
   void liestVorgemerkteAusAllenListenNurEinmal() throws Exception {
      Umsatztabelle.Buchung tankstelle = new Umsatztabelle.Buchung(
         LocalDate.of(2026, 12, 28), LocalDate.of(2026, 12, 28), new BigDecimal("-5"), "", "Tankstelle", "", ""
      );

      assertEquals(List.of(tankstelle), Umsatzdaten.vorgemerkte(List.of(liste(GEPLANT, KAUF), liste(OHNE_NUMMER), liste(KAUF, OHNE_NUMMER))));
      // zwei gleiche Käufe am selben Tag sind zwei Umsätze
      assertEquals(List.of(tankstelle, tankstelle), Umsatzdaten.vorgemerkte(List.of(liste(OHNE_NUMMER), liste(OHNE_NUMMER, OHNE_NUMMER))));
      assertEquals(List.of(), Umsatzdaten.vorgemerkte(List.of(liste(KAUF), liste())));
   }

   @Test
   void setztDenZeitraumInDieAbfrageEin() {
      LocalDate von = LocalDate.of(2025, 2, 3);
      LocalDate bis = LocalDate.of(2026, 12, 29);

      assertEquals(
         "https://b/api/v1/x?accountNo=1&getLastDays=false&dateFrom=2025-02-03T00:00:00&dateTo=2026-12-29&coreDown=false&includeFuture=true",
         Umsatzdaten.mitZeitraum("https://b/api/v1/x?accountNo=1&getLastDays=true&dateFrom=2026-10-01T00:00:00&dateTo=&coreDown=true&includeFuture=true", von, bis)
      );
      assertEquals("https://b/x?dateFrom=03.02.2025&dateTo=29.12.2026", Umsatzdaten.mitZeitraum("https://b/x?dateFrom=01.10.2026&dateTo=02.10.2026", von, bis));
      assertEquals("https://b/x?dateFrom=2025-02-03&dateTo=2026-12-29", Umsatzdaten.mitZeitraum("https://b/x", von, bis));
   }

   @Test
   void findetDasSparkonto() throws Exception {
      JSONArray konten = liste("{'accountNumber':'NO0012345678901','balance':1}", "{'accountNumber':'NO93 8601 1117 947','balance':2}");

      assertEquals(2, Umsatzdaten.sparkonto(konten, IBAN, "0000000000").getInt("balance"));
      assertEquals(2, Umsatzdaten.sparkonto(konten, null, "6011117947").getInt("balance"));
      assertEquals(2, Umsatzdaten.sparkonto(konten, "", "8601111794").getInt("balance"));
      assertTrue(assertThrows(Exception.class, () -> Umsatzdaten.sparkonto(konten, null, "0000000001")).getMessage().contains("gibt es im Zugang"));
      assertTrue(assertThrows(Exception.class, () -> Umsatzdaten.sparkonto(liste(), IBAN, null)).getMessage().contains("kein Sparkonto"));
   }

   @Test
   void brichtBeiUnlesbarenWertenAb() {
      for (String feld : List.of("amount", "postingDate")) {
         JSONArray unlesbar = new JSONArray().put(new JSONObject(EINZAHLUNG)).put(new JSONObject(KAUF).put(feld, "offen"));
         assertTrue(assertThrows(Exception.class, () -> Umsatzdaten.gebuchte(unlesbar, VON, BIS)).getMessage().contains("(Nummer 2)"), feld);
      }
      assertThrows(Exception.class, () -> Umsatzdaten.betrag(new JSONObject("{'balance':null}"), "balance"));
   }

   @Test
   void bringtDieMobilnummerInDieFormDerBank() {
      for (String eingabe : List.of("0170 1234567", "+49 170 1234567", "0049170/1234567", "+49 (0) 170 1234567", "1701234567")) {
         assertEquals("1701234567", WebAuth.nummer(eingabe), eingabe);
      }
   }
}
