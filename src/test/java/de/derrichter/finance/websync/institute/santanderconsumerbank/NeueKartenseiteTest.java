/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die neue Kreditkartenseite und Postbox von Santander/Openbank (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlPage;
import org.json.JSONArray;
import org.junit.jupiter.api.Test;

class NeueKartenseiteTest {
   @Test
   void nurKartenReichenZweiJahreZurueck() {
      assertEquals(730L, java.time.Duration.ofMillis(InstitutOptions.maxAbrufzeit("4111 1111 1111 1111")).toDays());
      assertEquals(360L, java.time.Duration.ofMillis(InstitutOptions.maxAbrufzeit("Tagesgeldkonto")).toDays());
      assertEquals(360L, java.time.Duration.ofMillis(InstitutOptions.maxAbrufzeit(null)).toDays());
   }

   private static final String KARTE = "4111111111111111";

   /** IDs aller Treffer in der nachgebauten Seite. */
   private static List<String> treffer(String pfad) throws Exception {
      try (WebClient client = new WebClient(); InputStream datei = NeueKartenseiteTest.class.getResourceAsStream("/html/openbank-kreditkarte-beispiel.html")) {
         client.getOptions().setJavaScriptEnabled(false);
         HtmlPage seite = client.loadHtmlCodeIntoCurrentWindow(new String(datei.readAllBytes(), StandardCharsets.UTF_8));
         return seite.<DomElement>getByXPath(pfad).stream().map(DomElement::getId).toList();
      }
   }

   private static NeueKartenseite karte(String nummer) {
      return new NeueKartenseite(null, null, text -> { }, nummer);
   }

   private static String antwort(String marke, String gebucht) {
      return "{\"transactions\":{\"authorized\":[{\"transactionDate\":\"2026-12-24\",\"transactionDetails\":\"nur autorisiert\"}],\"pending\":[" + gebucht
         + "]},\"reposCard\":" + marke + "}";
   }

   private static String umsatz(String datum, String text) {
      return "{\"transactionDate\":\"" + datum + "\",\"transactionAmount\":{\"amount\":-1.0,\"currency\":\"EUR\"},\"originalAmount\":null,\"transactionDetails\":\"" + text + "\"}";
   }

   private static List<String> texte(JSONArray umsaetze) {
      List<String> texte = new ArrayList<>();
      umsaetze.forEach(umsatz -> texte.add(((org.json.JSONObject) umsatz).getString("transactionDetails")));
      return texte;
   }

   @Test
   void karteWirdAnAnfangUndEndeErkannt() throws Exception {
      assertEquals(List.of("karte1"), treffer(karte(KARTE).linkPath()));
      assertEquals(List.of("karte2"), treffer(karte("4111111111112222").linkPath()));
      assertEquals(List.of(), treffer(karte("4222221111111111").linkPath()), "andere Karte mit denselben letzten vier Ziffern");
   }

   @Test
   void abrechnungenNurVonDieserKarte() throws Exception {
      assertEquals(List.of("abrechnung1"), treffer(karte(KARTE).abrechnungPath()));
      assertEquals(List.of("abrechnung2"), treffer(karte("4111111111112222").abrechnungPath()));
   }

   @Test
   void elementeDerKartenseiteSindEindeutig() throws Exception {
      assertEquals(List.of("liste"), treffer(NeueKartenseite.GELADEN_PATH));
      assertEquals(List.of("nummer"), treffer(NeueKartenseite.KARTENNUMMER_PATH));
      assertEquals(List.of("saldo"), treffer(NeueKartenseite.SALDO_PATH));
      assertEquals(List.of("verfuegbar"), treffer(NeueKartenseite.VERFUEGBAR_PATH));
      assertEquals(List.of("umsatz"), treffer(NeueKartenseite.UMSATZ_PATH));
      assertEquals(List.of("datum"), treffer(NeueKartenseite.UMSATZDATUM_PATH));
      assertEquals(List.of("weitere"), treffer(NeueKartenseite.WEITERE_PATH));
   }

   @Test
   void alleSeitenNeuesteZuerstOhneAutorisierungen() {
      JSONArray umsaetze = NeueKartenseite.gebuchteUmsaetze(List.of(
         antwort("\"A\"", umsatz("2026-12-20", "zwei") + "," + umsatz("2026-12-22", "eins")), antwort("null", umsatz("2026-11-30", "drei"))));
      assertEquals(List.of("eins", "zwei", "drei"), texte(umsaetze));
      assertEquals("EUR", umsaetze.getJSONObject(0).getJSONObject("originalAmount").getString("currency"), "fehlender Originalbetrag heißt EUR");
   }

   @Test
   void wiederholteSeitenZaehlenNurEinmal() {
      String erste = antwort("\"A\"", umsatz("2026-12-22", "eins"));
      assertEquals(List.of("eins"), texte(NeueKartenseite.gebuchteUmsaetze(List.of(erste, erste, antwort("\"A\"", umsatz("2026-12-01", "Wiederholung"))))));
   }

   @Test
   void leereAntworten() {
      assertEquals(0, NeueKartenseite.gebuchteUmsaetze(List.of("", "{\"transactions\":null,\"reposCard\":null}")).length());
   }

   @Test
   void nurAdressenMitKartenumsaetzen() {
      assertTrue(NeueKartenseite.istUmsatzAdresse("https://api.bank.example/v1/my_cards/x/transactions?all=true"));
      assertFalse(NeueKartenseite.istUmsatzAdresse("https://api.bank.example/v1/my_cards/x"));
      assertFalse(NeueKartenseite.istUmsatzAdresse("https://api.bank.example/v1/my_accounts/x/transactions"));
   }
}
