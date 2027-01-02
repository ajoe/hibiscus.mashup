/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Auswertung der TF Bank (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.tfbank;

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

class KontodatenTest {
   private static final LocalDate VON = LocalDate.of(2026, 1, 1);
   private static final LocalDate BIS = LocalDate.of(2026, 12, 31);
   private static final String KAUF = "{'amount':20.5,'currency':'USD','billingAmount':18.4,'billingCurrency':'EUR','invoiceAmount':-18.4,"
      + "'bookingDate':'2026-12-12T00:00','transactionDate':'2026-12-10T18:30','description':'BEISPIEL SHOP','vendor':'BEISPIEL SHOP 12','vendorLocation':'Musterstadt',"
      + "'vendorCountry':'US','transactionTypeUiString':'Einkauf','isBlockedAuthorization':false}";
   private static final String ZAHLUNG = "{'amount':100,'currency':'EUR','billingCurrency':'EUR','invoiceAmount':100,'bookingDate':'2026-12-01T00:00',"
      + "'transactionDate':null,'description':'','vendor':'Zahlung','vendorLocation':null,'transactionTypeUiString':'Zahlung','isBlockedAuthorization':false}";
   private static final String RESERVIERT = "{'invoiceAmount':-5,'bookingDate':null,'vendor':'Tankstelle','description':'None','isBlockedAuthorization':true}";

   private static JSONArray liste(String... umsaetze) {
      return new JSONArray("[" + String.join(",", umsaetze) + "]");
   }

   @Test
   void liestDieGebuchtenKartenumsaetze() throws Exception {
      JSONArray umsaetze = liste(RESERVIERT, KAUF, ZAHLUNG);

      List<Umsatztabelle.Buchung> gebucht = Kontodaten.gebuchte(umsaetze, true, VON, BIS);

      assertEquals(
         List.of(
            new Umsatztabelle.Buchung(
               LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 10), new BigDecimal("-18.4"), "Einkauf", "BEISPIEL SHOP 12 Musterstadt US 20,5 USD", "", ""
            ),
            new Umsatztabelle.Buchung(LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), new BigDecimal("100"), "Zahlung", "Zahlung", "", "")
         ),
         gebucht
      );
      assertEquals(1, Kontodaten.reservierte(umsaetze));
   }

   @Test
   void liestDasTagesgeldWieBisherVonDerSeite() throws Exception {
      JSONArray umsaetze = liste(
         "{'amount':50,'transactionDate':'2026-12-05T00:00','transactionTypeUiString':'Sofortgeld Auszahlung'}",
         "{'amount':75.5,'transactionDate':'2026-12-02T00:00','transactionTypeUiString':'Einzahlung'}"
      );

      List<Umsatztabelle.Buchung> gebucht = Kontodaten.gebuchte(umsaetze, false, VON, BIS);

      assertEquals(new BigDecimal("-50"), gebucht.get(0).betrag());
      assertEquals("Einzahlung", gebucht.get(1).zweck());
      assertEquals("Einzahlung", gebucht.get(1).art());
      assertEquals(LocalDate.of(2026, 12, 2), gebucht.get(1).valuta());
   }

   @Test
   void bestimmtSaldoUndVerfuegbarenBetrag() throws Exception {
      JSONObject karte = new JSONObject("{'balance':200,'availableCreditAmount':1290,'creditLimit':1500,'reservedAmount':10}");
      JSONObject tagesgeld = new JSONObject("{'balance':200}");

      assertEquals(0, new BigDecimal("-200").compareTo(Kontodaten.saldo(karte)));
      assertEquals(new BigDecimal("1290"), Kontodaten.verfuegbar(karte, Kontodaten.saldo(karte)));
      assertEquals(new BigDecimal("200"), Kontodaten.saldo(tagesgeld));
      assertEquals(new BigDecimal("200"), Kontodaten.verfuegbar(tagesgeld, Kontodaten.saldo(tagesgeld)));
      assertThrows(Exception.class, () -> Kontodaten.saldo(new JSONObject("{'balance':'offen'}")));
   }

   @Test
   void brichtBeiUnlesbarenWertenAb() {
      for (String feld : List.of("invoiceAmount", "bookingDate")) {
         JSONArray unlesbar = new JSONArray().put(new JSONObject(ZAHLUNG)).put(new JSONObject(KAUF).put(feld, "offen"));
         assertTrue(assertThrows(Exception.class, () -> Kontodaten.gebuchte(unlesbar, true, VON, BIS)).getMessage().contains("(Nummer 2)"), feld);
      }
   }
}
