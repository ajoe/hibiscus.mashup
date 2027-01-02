/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für einzelne Tages- und Festgelder bei Raisin (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class EinlagendatenTest {
   private static final String KENNUNG = "ABC_111_222_333_444";
   private static final LocalDate ANFANG = LocalDate.of(2020, 1, 1);

   private static String umsatz(String nummer, String art, String betrag, String tag) {
      return """
         {"transaction_id": "%s", "type": "%s", "status": "COMPLETED", "transaction_reference": "", "value_date": "%s", "creation_datetime": "%sT08:15:00Z",
          "amount": {"denomination": "%s", "currency": "EUR"}}
         """.formatted(nummer, art, tag, tag, betrag);
   }

   private static String anlage(String saldo, String... umsaetze) {
      return """
         {"deposit": {"id": "%s", "deposit_state": "OPENED"},
          "accounting": {"balance": {"amount": {"denomination": "%s", "currency": "EUR"}},
                         "available_balance": {"amount": {"denomination": "5.00", "currency": "EUR"}}, "transactions": [%s]}}
         """.formatted(KENNUNG, saldo, String.join(",", umsaetze));
   }

   private static Einlagendaten lies(String antwort) throws Exception {
      return Einlagendaten.lies(antwort, KENNUNG, ANFANG);
   }

   private static List<String> betraege(Einlagendaten daten) {
      return daten.buchungen().stream().map(Umsatztabelle.Buchung::betrag).map(BigDecimal::toPlainString).toList();
   }

   private static String meldung(String antwort) {
      return assertThrows(Exception.class, () -> lies(antwort)).getMessage();
   }

   @ParameterizedTest
   @ValueSource(strings = {"ABC111222333444", "abc111222333444", " ABC 111 222 333 444 ", "ABC_111_222_333_444", "ABC-111-222-333-444"})
   void ergaenztDieUnterstricheDerKennung(String unterkonto) throws Exception {
      assertEquals(KENNUNG, Einlagendaten.kennung(unterkonto));
   }

   @ParameterizedTest
   @NullSource
   @ValueSource(strings = {"", "  ", "Anlagekonto"})
   void ohneKennungGiltDasRaisinKonto(String unterkonto) throws Exception {
      assertEquals("", Einlagendaten.kennung(unterkonto));
   }

   /** Sonst landeten bei einem Tippfehler die Umsätze des Raisin-Kontos im Konto der Anlage. */
   @ParameterizedTest
   @ValueSource(strings = {"ABC11122233344", "111222333444", "ABC1112223334445"})
   void falscheKennungBrichtAb(String unterkonto) {
      Exception fehler = assertThrows(Exception.class, () -> Einlagendaten.kennung(unterkonto));
      assertTrue(fehler.getMessage().contains("depositId="), fehler.getMessage());
      assertFalse(fehler.getMessage().contains(unterkonto), fehler.getMessage());
   }

   @Test
   void liestKontostandUndUmsaetze() throws Exception {
      Einlagendaten daten = lies(anlage("1010.00", umsatz("u1", "PAY IN", "1000.00", "2026-10-01"), umsatz("u2", "INTEREST BOOKING", "10.00", "2026-11-01")));

      assertEquals(new BigDecimal("1010.00"), daten.saldo());
      assertEquals(new BigDecimal("5.00"), daten.verfuegbar());
      assertTrue(daten.stimmig());
      Umsatztabelle.Buchung zins = daten.buchungen().get(0);
      assertEquals(LocalDate.of(2026, 11, 1), zins.datum());
      assertEquals("Zinsgutschrift", zins.art());
      assertEquals("Zinsgutschrift", zins.zweck());
      assertEquals("u2", zins.nummer());
   }

   @Test
   void abgaengeOhneMinusBekommenEins() throws Exception {
      Einlagendaten daten = lies(
         anlage(
            "0", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), umsatz("u2", "INTEREST BOOKING", "20.00", "2026-06-01"),
            umsatz("u3", "SOURCE TAX", "5.00", "2026-06-02"), umsatz("u4", "PRINCIPAL PAY OUT", "1015.00", "2026-06-03")
         )
      );
      assertEquals(List.of("-1015.00", "-5.00", "20.00", "1000.00"), betraege(daten));
      assertTrue(daten.stimmig());
   }

   @Test
   void gelieferteVorzeichenBleiben() throws Exception {
      Einlagendaten daten = lies(
         anlage("400.00", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), umsatz("u2", "WITHDRAWAL", "-550.00", "2026-02-01"), umsatz("u3", "CORRECTION", "-50.00", "2026-03-01"))
      );
      assertEquals(List.of("-50.00", "-550.00", "1000.00"), betraege(daten));
      assertTrue(daten.stimmig());
   }

   @Test
   void unstimmigerKontostandWirdGemeldet() throws Exception {
      Einlagendaten daten = lies(anlage("900.00", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), umsatz("u2", "WITHDRAWAL", "50.00", "2026-02-01")));
      assertEquals(List.of("-50.00", "1000.00"), betraege(daten));
      assertFalse(daten.stimmig());
   }

   @Test
   void unklareArtOhnePassendenKontostandBrichtAb() {
      String meldung = meldung(anlage("900.00", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), umsatz("u2", "NEUE ART", "77.00", "2026-02-01")));
      assertTrue(meldung.contains("(NEUE_ART)"), meldung);
      assertFalse(meldung.contains("77"), meldung);
   }

   @Test
   void nichtGebuchteUmsaetzeZaehlenNicht() throws Exception {
      Einlagendaten daten = lies(anlage("1000.00", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), umsatz("u2", "TOPUP", "50.00", "2026-02-01").replace("COMPLETED", "PENDING")));
      assertEquals(List.of("1000.00"), betraege(daten));
      assertEquals(1, daten.offene());
      assertTrue(daten.stimmig());
   }

   /** Zinsen bucht Raisin oft erst Tage nach der Wertstellung; ein Folgeabruf darf sie nicht übersehen. */
   @Test
   void spaetGebuchterUmsatzGehoertInDenZeitraum() throws Exception {
      String zins = umsatz("u2", "INTEREST BOOKING", "10.00", "2026-12-01").replace("\"2026-12-01T", "\"2026-12-20T");
      Einlagendaten daten = Einlagendaten.lies(anlage("1010.00", umsatz("u1", "PAY IN", "1000.00", "2026-01-01"), zins), KENNUNG, LocalDate.of(2026, 12, 15));
      assertEquals(List.of("10.00"), betraege(daten));
      assertEquals(LocalDate.of(2026, 12, 1), daten.buchungen().get(0).datum());
      assertTrue(daten.stimmig());
   }

   @Test
   void ohneUmsaetzeUndOhneVerfuegbarenBetrag() throws Exception {
      Einlagendaten daten = lies("{\"accounting\": {\"balance\": {\"amount\": {\"denomination\": \"0\"}}, \"available_balance\": null, \"transactions\": null}}");
      assertTrue(daten.buchungen().isEmpty() && daten.stimmig());
      assertEquals(BigDecimal.ZERO, daten.verfuegbar());
   }

   @Test
   void unpassendeAntwortenBrechenAb() {
      String umsatz = umsatz("u1", "PAY IN", "1000.00", "2026-01-01");
      assertTrue(meldung(anlage("1000.00", umsatz).replace(KENNUNG, "ABC_999_999_999_999")).contains("anderen Anlage"));
      assertTrue(meldung(anlage("1000.00", umsatz).replace("EUR", "USD")).contains("nicht in Euro"));
      assertTrue(meldung("{\"deposit\": {}, \"accounting\": null}").contains("keinen Kontostand"));
      assertTrue(meldung(anlage("1000.00", umsatz.replace("2026-01-01", "gestern"))).contains("Nummer 1"));
      assertTrue(meldung(anlage("1000.00", umsatz.replace("1000.00", "viel"))).contains("Nummer 1"));
      assertTrue(meldung("<html>").contains("nicht lesbar"));
   }

   @Test
   void erkenntDieAntwortZurAnlage() {
      String dienst = "https://api.example/dbff/v1/public/deposits/";
      assertTrue(NeueSeite.istAnlage(dienst + KENNUNG + "?customer_id=1&locale=de-DE", KENNUNG));
      assertFalse(NeueSeite.istAnlage(dienst + "ABC_999_999_999_999?customer_id=1", KENNUNG));
      assertFalse(NeueSeite.istAnlage("https://api.example/das/v1/deposits/" + KENNUNG, KENNUNG));
      assertTrue(NeueSeite.anlageFehlt(404).contains("Unterkonto"));
      assertTrue(NeueSeite.anlageFehlt(0).contains("keine Antwort"));
      assertTrue(NeueSeite.anlageFehlt(503).contains("Status 503"));
   }
}
