/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für Trade Republic mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.finance.websync.utils.Wertpapiere;
import java.io.IOException;
import java.io.InputStream;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class TradeRepublicTest {
   private static final LocalDate BEGINN = LocalDate.of(2026, 1, 1);
   private static final String AKTIE = "DE000A0D6554";
   private static final String KONTEN =
      "{'accounts':[{'productType':'DEFAULT','securitiesAccountNumber':'0123456701','cashAccountNumber':'0123456702','currency':'EUR'}]}";

   /** Beantwortet Fragen nach Art und Kennung, Anfragen nach dem Ende der Adresse. */
   private static class Bank implements Zugang {
      private final Map<String, String> antworten = new HashMap<>();
      private final List<String> anfragen = new ArrayList<>();
      private int nochInArbeit;

      @Override
      public String hole(String pfad, JSONObject inhalt, String schritt) {
         anfragen.add(pfad + (inhalt == null ? "" : " ab " + inhalt.optString("from")));
         if (pfad.endsWith("request")) {
            return "{'jobId':'job-1','status':'PENDING'}";
         }
         return pfad.contains("status") ? "{'status':'" + (nochInArbeit-- > 0 ? "PENDING" : antworten.getOrDefault("status", "COMPLETED")) + "'}" : beispiel();
      }

      @Override
      public List<String> frage(List<JSONObject> themen) {
         List<String> texte = new ArrayList<>();
         themen.forEach(thema -> texte.add(antworten.get(thema.getString("type") + thema.optString("id"))));
         return texte;
      }

      long anfragenMit(String text) {
         return anfragen.stream().filter(anfrage -> anfrage.contains(text)).count();
      }

      Bank mit(String frage, String antwort) {
         antworten.put(frage, antwort);
         return this;
      }
   }

   private static String beispiel() {
      try (InputStream datei = TradeRepublicTest.class.getResourceAsStream("/csv/traderepublic-beispiel.csv")) {
         return new String(datei.readAllBytes(), StandardCharsets.UTF_8);
      } catch (IOException fehler) {
         throw new IllegalStateException(fehler);
      }
   }

   private static Umsatztabelle.Buchung buchung(String kennung) throws Exception {
      return Umsatzdaten.konto(Exportzeile.lies(beispiel())).stream().filter(b -> kennung.equals(b.nummer())).findFirst().orElseThrow();
   }

   private static BigDecimal zahl(String wert) {
      return new BigDecimal(wert);
   }

   @Test
   void rechnetGebuehrenUndSteuernEin() throws Exception {
      assertEquals(zahl("50.00"), buchung("n01").betrag());
      assertEquals(zahl("-251.00"), buchung("n03").betrag());
      assertEquals(zahl("113.72"), buchung("n06").betrag());
      assertEquals(zahl("2.21"), buchung("n09").betrag());
      assertEquals(zahl("0.79"), buchung("n10").betrag());
   }

   @Test
   void buchtNurWasDenKontostandAendert() throws Exception {
      List<String> kennungen = Umsatzdaten.konto(Exportzeile.lies(beispiel())).stream().map(Umsatztabelle.Buchung::nummer).toList();

      // ohne Einlieferung, Umzug und das fremde Konto, aber mit der unbekannten Art; neueste zuerst
      assertEquals(List.of("n12", "n10", "n09", "n06", "n05", "n04", "n03", "n02", "n01"), kennungen);
      assertEquals("SOMETHING_NEW", buchung("n12").art());
   }

   @Test
   void beschreibtDieUmsaetze() throws Exception {
      assertEquals(
         new Umsatztabelle.Buchung(
            LocalDate.of(2026, 1, 5), LocalDate.of(2026, 1, 5), zahl("600.00"), "Echtzeit-Überweisungseingang", "", "DE02120300000000202051", "Erika Beispiel", "n02"
         ),
         buchung("n02")
      );
      assertEquals("Beispielcafé, \"Mitte\" 10 USD", buchung("n05").zweck().replace(" Beispielcafé ", " "));
      assertEquals("1 Stück zu 120 EUR Beispiel AG DE000A0D6554 Gebühr 1 EUR Steuern 5,28 EUR", buchung("n06").zweck());
   }

   @Test
   void liestAuftraegeFuerDasDepot() throws Exception {
      List<Wertpapiere.Auftrag> auftraege = Umsatzdaten.depot(Exportzeile.lies(beispiel()), BEGINN);

      assertEquals(List.of("n07", "n06", "n04", "n03"), auftraege.stream().map(Wertpapiere.Auftrag::kennung).toList());
      assertEquals(
         new Wertpapiere.Auftrag(
            "n06", Instant.parse("2026-02-01T10:00:00Z"), "VERKAUF", AKTIE, "Beispiel AG", zahl("1.0000000000"), zahl("120.000000"), zahl("120.000000"),
            zahl("1.00"), zahl("5.28")
         ),
         auftraege.get(1)
      );
      assertEquals("XF000BTC0017", auftraege.get(2).isin());
      assertEquals(zahl("-250.000000"), auftraege.get(3).betrag());
      assertEquals("EINLIEFERUNG", auftraege.get(0).aktion());
      assertEquals(1, Umsatzdaten.depot(Exportzeile.lies(beispiel()), LocalDate.of(2026, 2, 2)).size());
   }

   @Test
   void liestAuchDieAndereFassungDesExports() throws Exception {
      String andere = "datetime;date;value_date;category;type;shares;price;amount;fee;tax;transaction_id\n2026-03-01T10:00:00Z;2026-03-01;2026-03-03;CASH;BONUS;;;5;;;x1\n\n";

      Umsatztabelle.Buchung buchung = Umsatzdaten.konto(Exportzeile.lies(andere)).get(0);

      assertEquals(LocalDate.of(2026, 3, 3), buchung.valuta());
      assertEquals("Bonus", buchung.art());
   }

   @Test
   void brichtBeiFremdemAufbauAb() {
      assertTrue(assertThrows(Exception.class, () -> Exportzeile.lies("a,b\n1,2\n")).getMessage().contains("neuen Aufbau"));
      String unlesbar = beispiel().replace("600.000000", "sechshundert");
      assertTrue(assertThrows(Exception.class, () -> Exportzeile.lies(unlesbar)).getMessage().contains("Zeile 2"));
   }

   @Test
   void wartetAufDenExport() throws Exception {
      Bank bank = new Bank();
      bank.nochInArbeit = 2;

      assertEquals(12, new WebPull(bank, Duration.ofMillis(1L)).export(LocalDate.of(2010, 1, 1)).size());

      assertTrue(bank.anfragen.get(0).endsWith("request ab 2019-01-01"), bank.anfragen.get(0));
      assertEquals(5, bank.anfragen.size());

      Bank fehler = new Bank().mit("status", "FAILED");
      assertTrue(assertThrows(Exception.class, () -> new WebPull(fehler, Duration.ofMillis(1L)).export(BEGINN)).getMessage().contains("FAILED"));
   }

   @Test
   void bautDenKontoauszug() throws Exception {
      Bank bank = new Bank().mit("accountPairs", KONTEN).mit("cash", "[{'accountNumber':'0123456702','currencyId':'EUR','amount':123.45}]");

      ArrayList<Object> auszug = new WebPull(bank, Duration.ZERO).konto(Exportzeile.lies(beispiel()), "0123456702", LocalDate.of(2026, 2, 1));

      assertEquals(123.45, ((List<?>)auszug.get(4)).get(1));
      assertEquals("n12", ((List<?>)auszug.get(12)).get(17));
      assertEquals(12 + 4, auszug.size());
   }

   @Test
   void bewertetDasDepot() throws Exception {
      Bank bank = new Bank().mit("accountPairs", KONTEN)
         .mit(
            "compactPortfolioByTypeV2",
            "{'categories':[{'categoryType':'stocksAndETFs','positions':[{'isin':'" + AKTIE + "','name':'Beispiel AG','netSize':'1.5','averageBuyIn':{'value':'100','currency':'EUR'}},"
               + "{'isin':'DE0005140008','name':'Leer','netSize':'0','averageBuyIn':{'value':'1'}}]},"
               + "{'categoryType':'bonds','positions':[{'isin':'DE0001102580','name':'Anleihe','netSize':'1000','averageBuyIn':{'value':'95','currency':'EUR'}}]},"
               + "{'categoryType':'privateMarkets','positions':[{'isin':'LU0000000001','name':'Fonds','netSize':'2','averageBuyIn':{'value':'10'}}]}]}"
         )
         .mit("homeInstrumentExchange" + AKTIE, "{'exchangeId':'LUS'}")
         .mit("ticker" + AKTIE + ".LSX", "{'last':{'time':1767225600000,'price':'120.10'},'bid':{'price':'119'}}")
         .mit("tickerDE0001102580.LSX", "{'bid':{'price':'98.5'}}");

      List<Wertpapiere.Position> positionen = new WebPull(bank, Duration.ZERO).bestand("");

      assertEquals(
         new Wertpapiere.Position(AKTIE, "Beispiel AG", zahl("1.5"), zahl("120.10"), Instant.ofEpochMilli(1767225600000L), false), positionen.get(0)
      );
      assertEquals(List.of(zahl("180.15"), zahl("985.00"), zahl("20.00")), positionen.stream().map(Wertpapiere.Position::wert).toList());
      assertEquals(List.of(false, false, true), positionen.stream().map(Wertpapiere.Position::geschaetzt).toList());
      assertEquals(zahl("1185.15"), Wertpapiere.summe(positionen));
   }

   @Test
   void liefertNieEinenUnvollstaendigenBestand() {
      Bank ohneBestand = new Bank().mit("accountPairs", KONTEN);
      assertTrue(assertThrows(Exception.class, () -> Depotdaten.bestand(ohneBestand, "")).getMessage().contains("nicht erhalten"));

      Bank mehrere = new Bank().mit("accountPairs", KONTEN.replace("]}", ",{'productType':'DEFAULT','cashAccountNumber':'9'}]}"));
      assertTrue(assertThrows(Exception.class, () -> Depotdaten.kontostand(mehrere, "555")).getMessage().contains("kein Konto mit der eingetragenen"));
   }

   @Test
   void nimmtNieDenStandEinesAnderenKontos() throws Exception {
      String einzeln = "[{'accountNumber':'0123456702','amount':123.45}]";
      Bank bank = new Bank().mit("accountPairs", KONTEN).mit("cash", einzeln);
      for (String nummer : List.of("0123456702", "123456702", "0123456701", "")) {
         assertEquals(zahl("123.45"), Depotdaten.kontostand(bank, nummer), nummer);
      }
      String fremd = assertThrows(Exception.class, () -> Depotdaten.kontostand(bank, "0999999902")).getMessage();
      assertTrue(fremd.contains("Konto …6702, Depot …6701"), fremd);
      assertThrows(Exception.class, () -> Depotdaten.bestand(bank, "0999999901"));

      Bank ausland = new Bank().mit("cash", einzeln)
         .mit("accountPairs", KONTEN.replace("]}", ",{'productType':'TAX_WRAPPER_FR','securitiesAccountNumber':'0999999901','cashAccountNumber':'0999999902'}]}"));
      assertEquals(zahl("123.45"), Depotdaten.kontostand(ausland, "0123456702"));
      String meldung = assertThrows(Exception.class, () -> Depotdaten.kontostand(ausland, "0999999902")).getMessage();
      assertTrue(meldung.contains("noch nicht unterstützt"), meldung);
   }

   /** Eine Anmeldung mit Einzel- und Gemeinschaftskonto; jede Antwort gilt nur für das gerade gewählte. */
   private static final class Haushalt extends Bank {
      private final List<String> wechsel = new ArrayList<>();
      private String offen = "ich";
      private boolean mitKennung = true;
      private boolean bleibtStehen;
      private String kontoart = "DEFAULT";

      @Override
      public String hole(String pfad, JSONObject inhalt, String schritt) {
         if (pfad.endsWith("/accounts/switchable")) {
            return "{'accounts':[{'accountId':'ich','accountType':'ADULT','status':'ACTIVE'},{'accountId':'kind','accountType':'CSA','status':'ACTIVE'},"
               + "{'accountId':'alt','accountType':'JOINT','status':'CLOSED'},{'accountId':'wir','accountType':'JOINT','status':'ACTIVE'}]}";
         }
         if (pfad.endsWith("/web/session")) {
            wechsel.add(inhalt.getString("subjectId"));
            offen = bleibtStehen ? offen : inhalt.getString("subjectId");
            return "";
         }
         String antwort = super.hole(pfad, inhalt, schritt);
         return pfad.contains("download") ? antwort.replace("\"n0", "\"" + offen + "0").replace("\"DEFAULT\"", "\"" + kontoart + "\"") : antwort;
      }

      @Override
      public List<String> frage(List<JSONObject> themen) {
         String ende = "ich".equals(offen) ? "1" : "2";
         mit("accountPairs", "{" + (mitKennung ? "'authAccountId':'" + offen + "'," : "") + "'accounts':[{'productType':'DEFAULT','securitiesAccountNumber':'080000000" + ende
            + "','cashAccountNumber':'070000000" + ende + "'}]}");
         mit("cash", "[{'accountNumber':'070000000" + ende + "','amount':" + ende + "00}]");
         return super.frage(themen);
      }
   }

   @Test
   void ruftEinzelUndGemeinschaftskontoGetrenntAb() throws Exception {
      for (boolean mitKennung : new boolean[]{true, false}) {
         Haushalt bank = new Haushalt();
         bank.mitKennung = mitKennung;
         WebPull abruf = new WebPull(bank, Duration.ofMillis(1L));
         List<String> ergebnis = new ArrayList<>();
         for (String nummer : List.of("0700000001", "0700000002", "0800000002", "0800000001", "")) {
            List<Exportzeile> zeilen = abruf.umsaetze(abruf.oeffne(nummer), BEGINN);
            String stand = Depotdaten.kontostand(bank, nummer).toString();
            ergebnis.add(stand + " " + zeilen.get(zeilen.size() - 1).text("transaction_id"));
         }

         assertEquals(List.of("100 ich01", "200 wir01", "200 wir01", "100 ich01", "100 ich01"), ergebnis);
         assertEquals(List.of("wir", "ich"), bank.wechsel);
         assertEquals(2, bank.anfragenMit("request"));
      }
   }

   @Test
   void wechseltNurWennEsNoetigIst() throws Exception {
      Haushalt bank = new Haushalt();
      new WebPull(bank, Duration.ZERO).oeffne("0700000001");
      assertEquals(List.of(), bank.wechsel);
   }

   @Test
   void meldetEineUnbekannteNummerMitAllenKonten() {
      Haushalt bank = new Haushalt();
      WebPull abruf = new WebPull(bank, Duration.ZERO);
      String meldung = assertThrows(Exception.class, () -> abruf.oeffne("0555555555")).getMessage();

      assertTrue(meldung.contains("Konto …0001") && meldung.contains("Konto …0002"), meldung);
      assertEquals(List.of("wir"), bank.wechsel);
   }

   @Test
   void brichtAbWennDerWechselNichtWirkt() {
      Haushalt bank = new Haushalt();
      bank.bleibtStehen = true;
      String meldung = assertThrows(Exception.class, () -> new WebPull(bank, Duration.ZERO).oeffne("0700000002")).getMessage();
      assertTrue(meldung.contains("nicht zum gewünschten Konto gewechselt"), meldung);
   }

   @Test
   void verschweigtKeineUmsaetzeDesGemeinschaftskontos() throws Exception {
      Haushalt bank = new Haushalt();
      bank.kontoart = "NEUE_ART";
      WebPull abruf = new WebPull(bank, Duration.ofMillis(1L));
      String kennung = abruf.oeffne("0700000002");
      assertTrue(assertThrows(Exception.class, () -> abruf.umsaetze(kennung, BEGINN)).getMessage().contains("NEUE_ART"));
   }

   @Test
   void nimmtDenStandOhneKontonummerNurAlsEinzigen() throws Exception {
      Bank bank = new Bank().mit("accountPairs", KONTEN).mit("cash", "{'amount':5}");
      assertEquals(zahl("5"), Depotdaten.kontostand(bank, "0123456702"));
      bank.mit("cash", "[{'amount':5},{'amount':6}]");
      assertThrows(Exception.class, () -> Depotdaten.kontostand(bank, "0123456702"));
   }

   @Test
   void wartetNachDemCodeAuchAufDieApp() throws Exception {
      assertEquals(List.of(WebAuth.Schritt.TOTP, WebAuth.Schritt.APP), schritte("TOTP:", "APP:", "ANGEMELDET:"));
      assertEquals(List.of(WebAuth.Schritt.APP), schritte("APP:", "ANGEMELDET:"));
      assertEquals(List.of(WebAuth.Schritt.SMS), schritte("SMS:", "FEHLER:Code falsch"));
      // verlangt die Bank denselben Schritt noch einmal, endet der Ablauf
      assertEquals(List.of(WebAuth.Schritt.TOTP, WebAuth.Schritt.APP), schritte("TOTP:", "APP:", "TOTP:"));
   }

   @Test
   void vergisstDiePinNurWennEsAnIhrLiegt() {
      for (String text : List.of("FEHLER:Falsche PIN/Telefonnummer", "FEHLER:Incorrect passcode or phone.", "FEHLER:etwas Neues")) {
         assertTrue(WebAuth.nachPin(WebAuth.Stand.aus(text)).contains(WebAuth.ABGELEHNT), text);
      }
      for (String text : List.of(
         "FEHLER:Erneut versuchen in 0:52.", "FEHLER:Try again in 0:52.", "FEHLER:Etwas ist schiefgelaufen. Bitte versuche es erneut.",
         "FEHLER:Something went wrong. Please try again.", "ENDE:Anmeldung nicht möglich"
      )) {
         String meldung = WebAuth.nachPin(WebAuth.Stand.aus(text));
         assertFalse(meldung.contains(WebAuth.ABGELEHNT), text);
         assertTrue(meldung.endsWith(text.substring(text.indexOf(':') + 1)), meldung);
      }
   }

   @Test
   void fragtNachTippfehlerNochmalNachDemCode() throws Exception {
      assertEquals(1, eingaben("APP:"));
      assertEquals(2, eingaben("FEHLER:Falscher Code.", "APP:"));
      assertEquals(3, eingaben("FEHLER:Incorrect code.", "FEHLER:Code bereits verwendet.", "FEHLER:Ungültiger Code.", "APP:"));
      assertEquals(1, eingaben("FEHLER:Erneut versuchen in 0:30.", "APP:"));
      assertEquals(1, eingaben("FEHLER:Zu viele Fehlversuche.", "APP:"));
      assertEquals(1, eingaben("ENDE:Etwas ist schiefgelaufen.", "APP:"));
   }

   /** @return wie oft der Nutzer einen Code eingeben musste */
   private static int eingaben(String... antworten) throws Exception {
      List<String> hinweise = new ArrayList<>();
      WebAuth.Stand ende = WebAuth.mitWiederholung(hinweis -> {
         hinweise.add(hinweis);
         return WebAuth.Stand.aus(antworten[hinweise.size() - 1]);
      });
      assertEquals(WebAuth.Stand.aus(antworten[hinweise.size() - 1]), ende);
      assertEquals("", hinweise.get(0));
      for (int i = 1; i < hinweise.size(); i++) {
         assertTrue(hinweise.get(i).contains(WebAuth.Stand.aus(antworten[i - 1]).meldung()), hinweise.get(i));
      }
      return hinweise.size();
   }

   /** @return die Schritte, die der Ablauf erledigt hat; am Ende steht er auf der letzten Seite */
   private static List<WebAuth.Schritt> schritte(String... seiten) throws Exception {
      List<WebAuth.Schritt> erledigt = new ArrayList<>();
      WebAuth.Stand ende = WebAuth.alleSchritte(WebAuth.Stand.aus(seiten[0]), stand -> {
         if (erledigt.size() == seiten.length - 1) {
            return stand;
         }
         erledigt.add(stand.schritt());
         return WebAuth.Stand.aus(seiten[erledigt.size()]);
      });
      assertEquals(WebAuth.Stand.aus(seiten[seiten.length - 1]), ende);
      return erledigt;
   }

   @Test
   void bringtDieMobilnummerInDieFormDerSeite() {
      for (String eingabe : List.of("0151 23456789", "+49 151 23456789", "0049151/23456789", "+49 (0) 151 23456789", "15123456789")) {
         assertEquals("15123456789", WebAuth.nummer(eingabe), eingabe);
      }
      assertEquals("+4366412345678", WebAuth.nummer("+43 664 12345678"));
   }

   @Test
   void liestDenStandDerAnmeldeseite() {
      assertEquals(new WebAuth.Stand(WebAuth.Schritt.FEHLER, "PIN falsch: noch 2"), WebAuth.Stand.aus("FEHLER:PIN falsch: noch 2"));
      assertEquals(WebAuth.Schritt.LEER, WebAuth.Stand.aus("null").schritt());
   }
}
