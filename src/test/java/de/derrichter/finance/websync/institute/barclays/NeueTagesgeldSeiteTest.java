/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für den Abruf des easybank-Tagesgelds an nachgebauten Seiten. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.barclays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import org.htmlunit.MockWebConnection;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Alle Angaben sind erfunden; die Seiten nach der Anmeldung sind aus dem öffentlichen Stylesheet der Bank nachgebaut. */
class NeueTagesgeldSeiteTest {
   private static final String ADRESSE = "https://tagesgeld.easybank.de/";
   private static final String ANMELDUNG = "<form action='/start' method='post'><input name='login[b_usr]'><input type='password' name='login[b_pwd]'>"
      + "<button type='Submit' name='post' value='Login'>Gesicherter Login</button></form>";
   private static final String START = "<nav><a class='nav-link' href='/tagesgeld/index?_toktok_=abc'>Tagesgeld</a></nav>";
   private static final String SALDO = "<div class='uebersicht'><span class='saldo text-nowrap'>1.234,56 €</span></div>";
   private static final String FILTER = "<div id='kontofilter'><form action='/tagesgeld/umsatz/' method='get'><select id='duration_field' name='uf[duration]'>"
      + "<option value=''>Bitte wählen</option><option value='30' selected>30 Tage</option></select>"
      + "<input id='start_date_field' name='uf[start_date]'><input id='end_date_field' name='uf[end_date]'>"
      + "<button class='btn btn-primary btn-finder' type='submit'>Suchen</button></form></div>";
   private static final String ABMELDEN = "<a class='btn btn-logout' href='/abmelden'>Abmelden</a>";
   private static final String UMSATZ1 = umsatz("Erika Muster; Sparen", "02.03.2026", "03.03.2026", "+ 1.000,00 €");
   private static final String UMSATZ2 = umsatz("Überweisung Max Muster", "01.03.2026", "01.03.2026", "\u2212 50,25 €");

   private final WebClient browser = new WebClient();
   private final MockWebConnection bank = new MockWebConnection();

   @BeforeEach
   void verbinde() {
      browser.getOptions().setCssEnabled(false);
      browser.getOptions().setThrowExceptionOnScriptError(false);
      browser.setWebConnection(bank);
   }

   @AfterEach
   void schliesse() {
      browser.close();
   }

   @Test
   void ganzerAbrufMitSaldoNurAufDerUmsatzseite() throws Exception {
      antworte("", seite("login-page", ANMELDUNG));
      antworte("start", seite("", START + ABMELDEN));
      antworte("tagesgeld/index?_toktok_=abc", seite("", SALDO + FILTER + ABMELDEN));
      String suche = "tagesgeld/umsatz/?uf%5Bduration%5D=&uf%5Bstart_date%5D=01.01.2026&uf%5Bend_date%5D=31.03.2026";
      String blaettern = "<ul class='c-pagination__list'><li><a class='c-pagination__button' href='/tagesgeld/umsatz/%s'>%s</a></li></ul>";
      antworte(suche, seite("", SALDO + liste(UMSATZ1) + blaettern.formatted("?seite=2", "2") + ABMELDEN));
      antworte("tagesgeld/umsatz/?seite=2", seite("", SALDO + liste(UMSATZ2) + blaettern.formatted("?seite=1", "1") + ABMELDEN));
      antworte("abmelden", seite("logout-page", "<p>Auf Wiedersehen</p>"));

      HtmlPage start = WebAuth_Tg.loginWithHTMLUnit("nutzer", "geheim", browser, null);
      List<?> ergebnis = WebPull_Tg.getTransData(browser, "Tagesgeld", "01.01.2026", "31.03.2026", start);
      WebAuth_Tg.logout(browser, null);

      assertEquals("abmelden", bank.getLastWebRequest().getUrl().getPath().substring(1));
      String alles = ergebnis.toString();
      assertTrue(alles.contains("1234.56"), alles);
      List<?> umsaetze = ergebnis.stream().filter(teil -> teil instanceof List<?> zeile && !zeile.isEmpty() && zeile.get(0) instanceof Date).toList();
      assertEquals(2, umsaetze.size());
      SimpleDateFormat tag = new SimpleDateFormat("dd.MM.yyyy");
      List<?> erster = (List<?>)umsaetze.get(0);
      assertEquals("02.03.2026", tag.format(erster.get(0)));
      assertEquals("03.03.2026", tag.format(erster.get(1)));
      assertEquals(1000.0, erster.get(2));
      assertEquals("Erika Muster, Sparen", erster.get(6));
      List<?> zweiter = (List<?>)umsaetze.get(1);
      assertEquals(-50.25, zweiter.get(2));
      assertEquals("Max Muster", zweiter.get(6));
   }

   @Test
   void keineUmsaetzeLiefertNurDenSaldo() throws Exception {
      HtmlPage start = lade(START);
      antworte("tagesgeld/index?_toktok_=abc", seite("", SALDO + FILTER));
      standardAntwort(seite("", SALDO + "<p>Es liegen keine Umsätze vor.</p>"));
      String alles = WebPull_Tg.getTransData(browser, "Tagesgeld", "01.01.2026", "31.03.2026", start).toString();
      assertTrue(alles.contains("1234.56"), alles);
   }

   @Test
   void unbekannteUmsatzseiteBrichtAb() throws Exception {
      HtmlPage start = lade(START);
      antworte("tagesgeld/index?_toktok_=abc", seite("", SALDO + FILTER));
      standardAntwort(seite("", SALDO + "<p>Ganz anders</p>"));
      Exception fehler = assertThrows(Exception.class, () -> WebPull_Tg.getTransData(browser, "Tagesgeld", "01.01.2026", "31.03.2026", start));
      assertTrue(fehler.getMessage().contains("weder Umsätze noch"), fehler.getMessage());
   }

   @Test
   void saldoMitZinskampagneIstDieSumme() throws Exception {
      assertEquals("1.234,56", NeueTagesgeldSeite.saldo(lade(SALDO)));
      assertEquals("-3,00", NeueTagesgeldSeite.saldo(lade("<div class='saldo'>Saldo <span class='betrag'>\u2212 3,00 €</span></div>")));
      assertEquals(
         "300,00",
         NeueTagesgeldSeite.saldo(
            lade("<p class='saldo text-nowrap'>100,00 €</p><p class='saldo text-nowrap'>200,00 €</p><p class='gesamt saldo'><b class='betrag'>300,00 €</b></p>")
         )
      );
      assertNull(NeueTagesgeldSeite.saldo(lade("<p class='saldo text-nowrap'>100,00 €</p><p class='saldo text-nowrap'>200,00 €</p>")));
      assertNull(NeueTagesgeldSeite.saldo(lade(START)));
   }

   @Test
   void datumsfelderDesBrowsersBekommenIsoDatum() throws Exception {
      HtmlPage seite = lade("<form><input type='date' name='uf[start_date]'><input type='date' name='uf[end_date]'><button>Los</button></form>");
      assertEquals("Los", NeueTagesgeldSeite.setzeZeitraum(seite, "01.02.2026", "28.02.2026").getTextContent());
      assertEquals("2026-02-01", ((HtmlInput)seite.getElementByName("uf[start_date]")).getValue());
      assertThrows(Exception.class, () -> NeueTagesgeldSeite.setzeZeitraum(lade(START), "01.02.2026", "28.02.2026"));
   }

   @Test
   void spaltenAusKopfzeileUndDatumAusGruppe() throws Exception {
      String kopf = "<li class='umsatzliste-head umsatz-item'><div>Buchungstext</div><div>Buchungstag</div><div>Wertstellung</div><div>Betrag</div></li>";
      String ohneBuchung = "<li class='umsatz-item'><div>Zinsen</div><div></div><div>05.03.2026</div><div>1,00</div></li>";
      String gebucht = "<li class='umsatz-item'><div>Zinsen</div><div>04.03.2026</div><div>05.03.2026</div><div>1,00 EUR</div></li>";
      assertEquals(List.of("04.03.2026;05.03.2026;Zinsen;1,00;abgerechnet"), NeueTagesgeldSeite.umsaetze(lade("<ul>" + kopf + ohneBuchung + gebucht + "</ul>")));
      String gruppe = "<li class='header-date'>06.03.2026</li><li class='umsatz-item'><div>Zinsen</div><div class='betrag'>2,00</div></li>";
      assertEquals(List.of("06.03.2026;06.03.2026;Zinsen;2,00;abgerechnet"), NeueTagesgeldSeite.umsaetze(lade("<ul>" + gruppe + "</ul>")));
      assertFalse(NeueTagesgeldSeite.hatUmsatzliste(lade("<ul>" + kopf + "</ul>")));
   }

   @Test
   void unlesbarerUmsatzWirdNichtGeraten() throws Exception {
      HtmlPage ohneBetrag = lade(umsatz("Text", "01.03.2026", "01.03.2026", "50,25 € Soll"));
      assertThrows(Exception.class, () -> NeueTagesgeldSeite.umsaetze(ohneBetrag));
      HtmlPage ohneDatum = lade("<li class='umsatz-item'><div>gestern</div><div class='betrag'>1,00</div></li>");
      assertThrows(Exception.class, () -> NeueTagesgeldSeite.umsaetze(ohneDatum));
   }

   @Test
   void letzteSeiteHatKeineNaechste() throws Exception {
      String verweis = "<nav class='pagination'><a href='?p=1'>1</a><a %s>Weiter</a></nav>";
      assertEquals("?p=3", NeueTagesgeldSeite.naechsteSeite(lade(verweis.formatted("href='?p=3'")), 2).getHrefAttribute());
      assertNull(NeueTagesgeldSeite.naechsteSeite(lade(verweis.formatted("href='?p=3' aria-disabled='true'")), 2));
      assertNull(NeueTagesgeldSeite.naechsteSeite(lade(verweis.formatted("href='#'")), 2));
   }

   @Test
   void abmeldeKnopfAltUndNeu() throws Exception {
      assertEquals("input", NeueTagesgeldSeite.abmeldeKnopf(lade("<input type='submit' value='abmelden'>")).getTagName());
      assertEquals("a", NeueTagesgeldSeite.abmeldeKnopf(lade("<li class='btn-logout'><a href='/x'>Ende</a></li>")).getTagName());
      assertEquals("button", NeueTagesgeldSeite.abmeldeKnopf(lade("<button> Abmelden </button>")).getTagName());
      assertNull(NeueTagesgeldSeite.abmeldeKnopf(lade(START)));
   }

   @Test
   void aufbauEnthaeltKeinePersoenlichenDaten() throws Exception {
      String aufbau = NeueTagesgeldSeite.aufbau(lade("<a href='/konto/DE12AB/umsatz?_toktok_=geheim'>Konto</a><p id='k4711'>Erika Muster</p><b class='saldo'>Saldo 1.234,56 €</b>" + UMSATZ1));
      assertTrue(aufbau.contains("<a href=/konto/#/umsatz> Konto"), aufbau);
      assertTrue(aufbau.contains("<p id=k####> X <b class=saldo> Saldo #.#,# €"), aufbau);
      assertFalse(aufbau.contains("geheim") || aufbau.contains("Erika") || aufbau.contains("Muster") || aufbau.contains("4711") || aufbau.contains("1.000"), aufbau);
   }

   private static String umsatz(String zweck, String buchung, String valuta, String betrag) {
      String spalte = "<div class='%s'><span class='label'>%s</span><span>%s</span></div>";
      return "<li class='umsatz-item'>" + spalte.formatted("", "Verwendungszweck", zweck) + spalte.formatted("", "Buchungstag", buchung)
         + spalte.formatted("", "Valuta", valuta) + spalte.formatted("betrag", "Betrag", betrag) + "</li>";
   }

   private static String liste(String umsaetze) {
      return "<ul class='umsatzliste'>" + umsaetze + "</ul>";
   }

   private static String seite(String klasse, String inhalt) {
      return "<!DOCTYPE html><html><head><title>Test</title></head><body class='" + klasse + "'><main id='bob'>" + inhalt + "</main></body></html>";
   }

   private void antworte(String pfad, String html) throws Exception {
      bank.setResponse(URI.create(ADRESSE + pfad).toURL(), html, "text/html;charset=UTF-8", StandardCharsets.UTF_8);
   }

   private void standardAntwort(String html) {
      bank.setDefaultResponse(html.getBytes(StandardCharsets.UTF_8), 200, "OK", "text/html;charset=UTF-8");
   }

   private HtmlPage lade(String inhalt) throws Exception {
      return browser.loadHtmlCodeIntoCurrentWindow(seite("", inhalt));
   }
}
