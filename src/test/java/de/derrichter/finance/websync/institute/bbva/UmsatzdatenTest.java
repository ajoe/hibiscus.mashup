/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test für Kontostand und Umsätze der BBVA mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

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

class UmsatzdatenTest {
   /** Erfunden, nur die Prüfziffern stimmen. */
   private static final String IBAN = "DE50500319000000000001";
   private static final String GEGENKONTO = "DE02120300000000202051";
   private static final String KONTO = "{'id':'KONTO-1','productType':'ACCOUNT','formats':[{'numberType':{'id':'BOCF'},'number':'0000000001'},"
      + "{'numberType':{'id':'IBAN'},'number':'" + IBAN + "'}],'detail':{'specificAmounts':["
      + "{'id':'availableBalance','amounts':[{'amount':1500.5,'currency':'EUR'}]},{'id':'currentBalance','amounts':[{'amount':1000.5,'currency':'EUR'}]}]}}";
   private static final String KARTE = "{'id':'KARTE-1','productType':'CARD','formats':[{'numberType':{'id':'PAN'},'number':'4000000000000002'}]}";
   private static final String KAUF_NEU = "{'id':'U-2','operationDate':'2026-12-12T00:00:00.000+0000','valueDate':'2026-12-13T00:00:00.000+0000',"
      + "'operationAmounts':[{'id':'LOCAL_AMOUNT','amount':-20,'currency':'USD'},{'id':'CONTRACT_AMOUNT','amount':-18.4,'currency':'EUR'}],"
      + "'moneyFlow':{'id':'EXPENSE'},'extendedConcept':'Beispiel Shop','transactionType':{'id':'PURCHASE','internalCode':{'name':'Kartenzahlung'}},"
      + "'additionalInformation':{'balances':[{'id':'ACCOUNTING_BALANCE','amount':981.6,'currency':'EUR'}],'additionalData':'Musterstadt'},"
      + "'detail':{'store':{'name':'BEISPIEL SHOP 12'}}}";
   private static final String GEHALT_NEU = "{'id':'U-1','operationDate':'2026-12-01T00:00:00.000+0000','valueDate':null,"
      + "'operationAmounts':[{'id':'CONTRACT_AMOUNT','amount':1000,'currency':'EUR'}],'extendedConcept':'Überweisung erhalten','concept':'Überweisung',"
      + "'additionalInformation':{'balances':[{'id':'ACCOUNTING_BALANCE','amount':1000,'currency':'EUR'}]},"
      + "'detail':{'transferDescription':'Gehalt Dezember','sender':{'fullName':'Beispiel GmbH','contract':{'number':'" + GEGENKONTO + "'}},"
      + "'receiver':{'fullName':'Erika Mustermann'}}}";

   private static JSONObject json(String text) {
      return new JSONObject(text);
   }

   private static List<JSONObject> konten() {
      return Umsatzdaten.konten(json("{'data':{'contracts':[" + KARTE + "," + KONTO + "]}}"));
   }

   private static List<Umsatzdaten.Umsatz> neue(String... umsaetze) throws Exception {
      return Umsatzdaten.umsaetze(List.of(json("{'data':[" + String.join(",", umsaetze) + "]}")));
   }

   @Test
   void findetDasKontoUeberIbanOderKontonummer() throws Exception {
      assertEquals("KONTO-1", Umsatzdaten.konto(konten(), IBAN.replaceAll("(.{4})", "$1 "), "").getString("id"));
      JSONObject langeNummer = json(KONTO.replace(IBAN, "DE23500319001234567890"));
      assertEquals("KONTO-1", Umsatzdaten.konto(List.of(langeNummer), "", "1234567890").getString("id"));
      assertThrows(Exception.class, () -> Umsatzdaten.konto(konten(), GEGENKONTO, "0000000001"), "die IBAN entscheidet");
      assertThrows(Exception.class, () -> Umsatzdaten.konto(konten(), "", "0000000001"), "zu wenige Ziffern");
      assertThrows(Exception.class, () -> Umsatzdaten.konto(konten(), "", "4000000000000002"), "Karten sind keine Konten");
   }

   @Test
   void liestKontostandUndVerfuegbarenBetrag() throws Exception {
      JSONObject konto = json(KONTO);

      assertEquals(new BigDecimal("1000.5"), Umsatzdaten.betrag(konto, "currentBalance"));
      assertEquals(new BigDecimal("1500.5"), Umsatzdaten.betrag(konto, "availableBalance"));
      assertThrows(Exception.class, () -> Umsatzdaten.betrag(json(KARTE), "currentBalance"));
      assertThrows(Exception.class, () -> Umsatzdaten.betrag(json(KONTO.replace("'EUR'", "'USD'")), "currentBalance"));
   }

   @Test
   void liestDasNeueFormat() throws Exception {
      List<Umsatzdaten.Umsatz> umsaetze = neue(KAUF_NEU, GEHALT_NEU);

      assertEquals(
         new Umsatztabelle.Buchung(
            LocalDate.of(2026, 12, 12), LocalDate.of(2026, 12, 13), new BigDecimal("-18.4"), "Kartenzahlung", "Beispiel Shop Musterstadt", "", "BEISPIEL SHOP 12", "U-2"
         ),
         umsaetze.get(0).buchung()
      );
      assertEquals(
         new Umsatztabelle.Buchung(
            LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 1), new BigDecimal("1000"), "", "Überweisung erhalten Gehalt Dezember", GEGENKONTO, "Beispiel GmbH",
            "U-1"
         ),
         umsaetze.get(1).buchung()
      );
      assertEquals(new BigDecimal("981.6"), umsaetze.get(0).saldo());
   }

   @Test
   void liestDasBisherigeFormat() throws Exception {
      JSONObject antwort = json(
         "{'accountTransactions':[{'id':'A-1','transactionDate':'2026-12-05T00:00:00.000+0100','valueDate':'2026-12-06T00:00:00.000+0100',"
            + "'amount':{'amount':-50,'currency':{'id':'EUR'}},'balance':{'accountingBalance':{'amount':950.5}},'concept':{'id':'1','name':'Überweisung'},"
            + "'humanConceptName':'Miete','extendedName':'Miete Dezember','wireTransactionDetail':{'description':'Wohnung 3',"
            + "'sender':{'person':{'name':'Erika Mustermann'}},'receiver':{'account':{'formats':{'iban':'" + GEGENKONTO + "'}},'person':{'name':'Max Beispiel'}}}},"
            + "{'id':'A-0','transactionDate':'2026-12-04','amount':{'amount':1,'currency':{'code':'EUR'}},'name':'Zinsen'}],'pagination':{}}"
      );

      List<Umsatzdaten.Umsatz> umsaetze = Umsatzdaten.umsaetze(List.of(antwort));

      assertEquals(
         new Umsatztabelle.Buchung(
            LocalDate.of(2026, 12, 5), LocalDate.of(2026, 12, 6), new BigDecimal("-50"), "Überweisung", "Miete Wohnung 3 Miete Dezember", GEGENKONTO, "Max Beispiel",
            "A-1"
         ),
         umsaetze.get(0).buchung()
      );
      assertEquals("Zinsen", umsaetze.get(1).buchung().zweck());
      assertNull(umsaetze.get(1).saldo());
   }

   @Test
   void brichtBeiUnlesbarenUmsaetzenAb() {
      assertThrows(Exception.class, () -> neue(KAUF_NEU.replace("CONTRACT_AMOUNT", "UNBEKANNT")));
      assertThrows(Exception.class, () -> neue(KAUF_NEU.replace("'amount':-18.4,'currency':'EUR'", "'amount':-18.4,'currency':'USD'")));
      assertThrows(Exception.class, () -> neue(KAUF_NEU.replace("2026-12-12T", "unbekannt")));
      assertThrows(Exception.class, () -> Umsatzdaten.umsaetze(List.of(json("{'movements':[]}"))));
   }

   @Test
   void einZeitraumOhneUmsaetzeIstKeinFehler() throws Exception {
      assertTrue(Umsatzdaten.umsaetze(List.of(new JSONObject(), json("{'data':[]}"), json("{'data':null}"), json("{'pagination':{}}"))).isEmpty());
   }

   @Test
   void erkenntWeitereSeiten() {
      assertTrue(Umsatzdaten.gehtWeiter(json("{'pagination':{'nextPage':'/x?paginationKey=2'}}")));
      assertTrue(Umsatzdaten.gehtWeiter(json("{'pagination':{'links':{'next':'/x?paginationKey=2'}}}")));
      assertFalse(Umsatzdaten.gehtWeiter(json("{'pagination':{'nextPage':null,'links':{'next':''}}}")));
      assertFalse(Umsatzdaten.gehtWeiter(new JSONObject()));
   }

   @Test
   void vergleichtBetraegeMitDenKontostaenden() throws Exception {
      assertEquals(0, Umsatzdaten.unstimmige(neue(KAUF_NEU, GEHALT_NEU)));
      assertEquals(1, Umsatzdaten.unstimmige(neue(KAUF_NEU.replace("-18.4", "18.4"), GEHALT_NEU)), "falsches Vorzeichen");
      assertEquals(0, Umsatzdaten.unstimmige(List.of()));
   }
}
