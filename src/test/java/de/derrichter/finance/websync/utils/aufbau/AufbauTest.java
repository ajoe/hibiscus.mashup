/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Tests für die Beschreibung von Bankseiten und Dateien ohne persönliche Inhalte (erfundene Daten).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.net.URI;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import org.htmlunit.MockWebConnection;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AufbauTest {
   private static final List<String> PERSOENLICH = List.of("Erika", "Beispielfrau", "Testmarkt", "DE00", "1.234", "56,78", "31.12", "4711", "geheim", "beispiel.de");
   private static final String SEITE = """
      <html><head><title>Konto von Erika Beispielfrau</title><script>var name = 'Erika';</script></head><body><div><div class='wrap'>
      <header id='kopf'><a class='nav' href='/logout?token=geheim'>Abmelden</a><a class='nav' href='/profil/erika-beispielfrau/4711'>Erika Beispielfrau</a></header>
      <form action='/suche'><label for='von'>Von</label><input id='von' name='uf[start]' type='text' value='geheim' placeholder='TT.MM.JJJJ'>
      <textarea name='notiz'>geheim</textarea><input type='submit' value='Suchen'></form>
      <span class='saldo text-nowrap'>1.234,56&nbsp;€</span>
      <div class='liste' data-besitzer='Erika' data-testid='umsatz-liste-4711'>
      <div class='umsatz-item'><b>31.12.2025</b><i>Testmarkt Filiale</i><u>-56,78 €</u></div>
      <div class='umsatz-item'><b>30.12.2025</b><i>Erika Beispielfrau</i><u>-6,78 €</u></div>
      <div class='umsatz-item'><b>29.12.2025</b><i>DE00 1234 5678 9012 3456 78</i><u>1.234,00 €</u></div>
      <div class='umsatz-item'><b>28.12.2025</b><i>a@beispiel.de</i><u>5,00 €</u></div>
      <div class='umsatz-item'><b>27.12.2025</b><i>Miete</i></div>
      <div class='umsatz-item'><b>26.12.2025</b></div></div>
      <div id='konto-DE00123456781234567890'>DE00123456781234567890</div></div></div></body></html>
      """;

   private static Anonym anonym() {
      return new Anonym(List.of("Raisin"), List.of("Erika Beispielfrau"));
   }

   private static void ohnePersoenliches(String aufbau) {
      for (String wort : PERSOENLICH) {
         assertFalse(aufbau.toLowerCase(Locale.GERMAN).contains(wort.toLowerCase(Locale.GERMAN)), wort + " in:\n" + aufbau);
      }
   }

   @Test
   void texteVerlierenAllesPersoenliche() {
      Anonym anonym = anonym();
      assertEquals("Saldo am TT.MM.JJJJ: -#,## €", anonym.text("Saldo am 31.12.2025: -1.234,56 €"));
      assertEquals("X-Konto: #.## EUR", anonym.text("Muster-Konto: 1234.56 EUR"));
      assertEquals("Raisin-Konto: #,##", anonym.text("Raisin-Konto: 0,00"));
      assertEquals("Überweisung an X, [IBAN]", anonym.text("Überweisung an Erika Beispielfrau, DE00 1234 5678 9012 3456 78"));
      assertEquals("JJJJ-MM-TT HH:MM [E-Mail] #", anonym.text("2025-12-31 23:59 erika@beispiel.de 4711"));
      assertEquals("TT.MM. TT.MM.JJ", anonym.text("31.12. 31.12.25"));
   }

   @Test
   void kennungenUndAdressen() {
      Anonym anonym = anonym();
      assertEquals("login-form_#", anonym.kennung("login-form_12"));
      assertEquals("konto-…", anonym.kennung("konto-DE00123456781234567890"));
      assertEquals("X-konto", anonym.kennung("erika-konto"));
      assertEquals("https://www.example.org/konto/#/umsatz?id&von", anonym.adresse("https://www.example.org/konto/4711/umsatz?id=4711&von=31.12.2025"));
      assertEquals("https://www.example.org/#/umsatz/#", anonym.adresse("https://www.example.org/#/umsatz/17"));
      assertEquals("https://www.example.org/", anonym.adresse("https://www.example.org/#geheim"));
   }

   @Test
   void seiteBehaeltAufbauAberKeineInhalte() throws Exception {
      try (WebClient browser = new WebClient()) {
         MockWebConnection bank = new MockWebConnection();
         bank.setDefaultResponse(SEITE, 200, "OK", "text/html;charset=UTF-8", Charset.forName("UTF-8"), List.of());
         browser.setWebConnection(bank);
         browser.getOptions().setJavaScriptEnabled(false);
         HtmlPage seite = browser.getPage(URI.create("https://bank.example.org/konto/4711?sitzung=geheim").toURL());

         String aufbau = new Seitenaufbau(anonym()).von(seite, 10_000);

         ohnePersoenliches(aufbau);
         for (String erwartet : List.of(
            "Seite https://bank.example.org/konto/#?sitzung „Konto von X“", "header#kopf", "a.nav[href=/logout?token] „Abmelden“", "a.nav[href=/profil/X-X/#] „X“",
            "input#von[name=uf[start]][type=text][placeholder=TT.MM.JJJJ]", "input[type=submit] „Suchen“", "span.saldo.text-nowrap „#,## €“",
            "div.liste[data-besitzer][data-testid=umsatz-liste-#]", "div.umsatz-item (2x)", "b „TT.MM.JJJJ“", "u „-#,## €“", "weitere div.umsatz-item"
         )) {
            assertTrue(aufbau.contains(erwartet), erwartet + " fehlt in:\n" + aufbau);
         }
         assertTrue(new Seitenaufbau(anonym()).von(seite, 200).endsWith("… gekürzt"));
      }
   }

   @Test
   void csvBehaeltUeberschriftenUndSpalten(@TempDir Path ordner) throws Exception {
      Path datei = ordner.resolve("Umsätze 4711.csv");
      Files.writeString(datei, """
         Kontoinhaber;Erika Beispielfrau

         Buchungstag;Zahlungspartner;Zweck;Währung;Wert in EUR
         31.12.2025;Testmarkt;Einkauf 4711;EUR;-56,78
         30.12.2025;Beispielfrau;;EUR;-6,78
         29.12.2025;Beispielfrau;;EUR;-7,78
         """, Charset.forName("windows-1252"));
      String aufbau = new Dateiaufbau(anonym()).von(datei.toFile(), 5000);
      ohnePersoenliches(aufbau);
      assertTrue(aufbau.contains("windows-1252"), aufbau);
      assertTrue(aufbau.contains("Kontoinhaber;X\nBuchungstag;Zahlungspartner;Zweck;Währung;Wert in EUR\nTT.MM.JJJJ;X;X #;EUR;-#,##\nTT.MM.JJJJ;X;;EUR;-#,## (2x)"), aufbau);
   }

   @Test
   void leereUndUnbekannteDateien(@TempDir Path ordner) throws Exception {
      File leer = Files.createFile(ordner.resolve("a.csv")).toFile();
      assertEquals("Datei a.csv: leer", new Dateiaufbau(anonym()).von(leer, 100));
      File kaputt = Files.writeString(ordner.resolve("b.pdf"), "geheim").toFile();
      assertTrue(new Dateiaufbau(anonym()).von(kaputt, 100).startsWith("Datei b.pdf: nicht lesbar"));
      File bild = Files.writeString(ordner.resolve("c.png"), "geheim").toFile();
      ohnePersoenliches(new Dateiaufbau(anonym()).von(bild, 100));
   }

   @Test
   void jsonBehaeltFeldnamenUndArtDerWerte() {
      String json = """
         {"konten": [{"iban": "DE00123456781234567890", "saldo": 1234.56, "aktiv": true}, {"iban": "DE00123456781234567891", "saldo": 56.78, "aktiv": true}],
          "inhaber": "Erika Beispielfrau", "stand": "2025-12-31", "art": "SAVINGS_ACCOUNT", "seite": 4711, "erika": null, "leer": ""}
         """;
      String aufbau = new Dateiaufbau(anonym()).json(json, 5000);
      ohnePersoenliches(aufbau);
      assertEquals(
         "{art: \"SAVINGS_ACCOUNT\", X: null, inhaber: \"X\", konten: [2x {aktiv: true, iban: \"[IBAN]\", saldo: Kommazahl}], leer: \"\", seite: Zahl, stand: \"JJJJ-MM-TT\"}", aufbau
      );
      assertEquals("kein lesbares JSON", new Dateiaufbau(anonym()).json("<html>", 100));
   }
}
