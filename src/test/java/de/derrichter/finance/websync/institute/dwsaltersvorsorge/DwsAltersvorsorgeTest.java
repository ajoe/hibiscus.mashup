/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Test zum Abruf des Altersvorsorgedepots der DWS mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dwsaltersvorsorge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Wertpapiere;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DwsAltersvorsorgeTest {
   private static final String FONDS = "DE0001234561";
   private static final String ANDERER = "LU0001234562";
   private static final LocalDate AB = LocalDate.of(2026, 3, 1);
   private static final String DEPOTS = "[{'customerId':'R0001234','id':77,'primary':true},{'customerId':'R0005678','id':78,'primary':false}]";
   private static final String UMSAETZE = """
      {'transactions':[
       {'isin':'DE0001234561','pending':false,'reference':'A1','typeDescription':'Kauf aus Zulage',
        'details':{'amount':175.0,'currency':'EUR','priceDay':'2026-03-10','unitPrice':50.0,'units':3.5}},
       {'isin':'DE0001234561','pending':false,'reference':'A2','typeDescription':'Umschichtung Verkauf',
        'details':{'amount':100.0,'currency':'EUR','priceDay':'2026-04-10','unitPrice':50.0,'units':2}},
       {'isin':'LU0001234562','pending':false,'reference':'A2','typeDescription':'Umschichtung Kauf',
        'details':{'amount':100.0,'currency':'EUR','priceDay':'2026-04-10','unitPrice':25.0,'units':4}},
       {'isin':'LU0001234562','pending':false,'reference':'A3','typeDescription':'Sonderfall',
        'details':{'amount':1.0,'currency':'EUR','priceDay':'2026-04-11','unitPrice':25.0,'units':0.04}},
       {'isin':'LU0001234562','pending':true,'reference':'A4','typeDescription':'Kauf'}]}
      """;

   /** Antwortet auf den Pfad ohne Zeitraum. */
   private static class Bank implements Zugang {
      private final Map<String, String> antworten = new LinkedHashMap<>();
      private final List<String> anfragen = new ArrayList<>();

      Bank() {
         String depot = "/api/iks-depot-service/v1/depots/77";
         antworten.put("/api/iks-depot-service/v1/depots", DEPOTS);
         antworten.put(depot, "{'balance':1100.5,'currency':'EUR'}");
         antworten.put(depot + "/portfolios", "[{'id':'9'}]");
         antworten.put(
            depot + "/portfolios/9/investmentAccounts",
            "[" + konto(FONDS, "EUR", "0", "0") + "," + konto(FONDS, "EUR", "10", "500") + "," + konto(FONDS, "EUR", "2.01", "100.5") + "," + konto(ANDERER, "USD", "4", "500") + "]"
         );
         antworten.put("/api/iks-transaction-service/v1/depots/77/history", UMSAETZE);
      }

      private static String konto(String isin, String waehrung, String anteile, String wert) {
         return "{'balance':" + wert + ",'currency':'EUR','units':" + anteile + ",'fund':{'currency':'" + waehrung + "','description':'Fonds " + isin.charAt(0) + "','isin':'" + isin
            + "','priceDay':'2026-12-30','unitPrice':50.0}}";
      }

      @Override
      public String hole(String pfad, String schritt) {
         anfragen.add(pfad);
         return antworten.get(pfad.replaceFirst("\\?.*", ""));
      }
   }

   private static BigDecimal zahl(String wert) {
      return new BigDecimal(wert);
   }

   @Test
   void liestGesamtwertUndFasstUnterkontenZusammen() throws Exception {
      WebPull.Depot depot = WebPull.lese(new Bank(), "1234", AB, false);

      assertEquals(zahl("1100.5"), depot.wert());
      assertEquals(List.of(FONDS, ANDERER), depot.positionen().stream().map(Wertpapiere.Position::isin).toList());
      assertEquals(0, zahl("12.01").compareTo(depot.positionen().get(0).anzahl()));
      assertEquals(List.of(zahl("600.50"), zahl("500.00")), depot.positionen().stream().map(Wertpapiere.Position::wert).toList());
      assertEquals(Instant.parse("2026-12-29T23:00:00Z"), depot.positionen().get(0).zeitpunkt());
      assertTrue(depot.auftraege().isEmpty());
   }

   @Test
   void uebernimmtNurUmsaetzeMitKlarerRichtung() throws Exception {
      Bank bank = new Bank();
      WebPull.Depot depot = WebPull.lese(bank, "0001234", AB, true);

      List<Wertpapiere.Auftrag> auftraege = depot.auftraege();
      assertEquals(List.of("VERKAUF", "KAUF", "KAUF"), auftraege.stream().map(Wertpapiere.Auftrag::aktion).toList());
      assertEquals(List.of(0, 0, 0), List.of(
         zahl("100").compareTo(auftraege.get(0).betrag()), zahl("-100").compareTo(auftraege.get(1).betrag()), zahl("-175").compareTo(auftraege.get(2).betrag())
      ));
      assertEquals(List.of("Sonderfall"), depot.unbekannt());
      assertTrue(bank.anfragen.stream().anyMatch(pfad -> pfad.contains("history?since=2026-01-30&until=")));
   }

   @Test
   void kennungBleibtGleichUndTrenntDieTeileEinerUmschichtung() throws Exception {
      List<Wertpapiere.Auftrag> einmal = WebPull.lese(new Bank(), "1234", AB, true).auftraege();
      List<Wertpapiere.Auftrag> nochmal = WebPull.lese(new Bank(), "1234", AB, true).auftraege();

      assertEquals(einmal, nochmal);
      assertNotEquals(einmal.get(0).kennung(), einmal.get(1).kennung());
      assertTrue(einmal.get(0).kennung().length() <= 50);
   }

   @Test
   void erkenntDieRichtungAusDerBezeichnung() {
      assertEquals("VERKAUF", WebPull.aktion("Verkauf", BigDecimal.ONE));
      assertEquals("VERKAUF", WebPull.aktion("Umschichtung", BigDecimal.ONE.negate()));
      assertEquals("VERKAUF", WebPull.aktion("Verwaltungskosten d. Vertrages", BigDecimal.ONE));
      assertEquals("KAUF", WebPull.aktion("Wiederanlage", BigDecimal.ONE));
      assertEquals("", WebPull.aktion("Erstattung Verwaltungskosten", BigDecimal.ONE));
      assertEquals("", WebPull.aktion("Umschichtung", BigDecimal.ONE));
      assertEquals("", WebPull.aktion("Rückzahlung Zulage", BigDecimal.ONE));
      assertEquals("", WebPull.aktion("Storno Kauf", BigDecimal.ONE));
   }

   @Test
   void meldetFalscheNummerFremdeWaehrungUndAnderenAufbau() {
      assertTrue(assertThrows(Exception.class, () -> WebPull.lese(new Bank(), "999", AB, false)).getMessage().contains("keines mit der eingetragenen"));

      Bank dollar = new Bank();
      dollar.antworten.put("/api/iks-depot-service/v1/depots/77", "{'balance':1,'currency':'USD'}");
      assertTrue(assertThrows(Exception.class, () -> WebPull.lese(dollar, "1234", AB, false)).getMessage().contains("nur Euro"));

      Bank anders = new Bank();
      anders.antworten.put("/api/iks-transaction-service/v1/depots/77/history", "{}");
      assertTrue(assertThrows(Exception.class, () -> WebPull.lese(anders, "1234", AB, true)).getMessage().contains("nicht im erwarteten Aufbau"));
   }

   @Test
   void einEinzelnesDepotBrauchtKeineGenaueNummer() throws Exception {
      Bank bank = new Bank();
      bank.antworten.put("/api/iks-depot-service/v1/depots", "[{'customerId':'R0001234','id':77}]");
      assertEquals(zahl("1100.5"), WebPull.lese(bank, "999", AB, false).wert());
   }

   @Test
   void schreibtNurDieVertragsnummerGross() {
      assertEquals("R1234567", WebAuth.kennung(" r123 4567 "));
      assertEquals("max@example.org", WebAuth.kennung("max@example.org "));
   }
}
