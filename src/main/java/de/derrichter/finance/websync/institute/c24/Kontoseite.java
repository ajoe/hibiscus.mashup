/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.22): Kontoseite der C24 Bank, vom Öffnen des Kontos bis zu den Umsätzen.
 * Nach dem C24-Plugin von cinatic (https://github.com/cinatic/SyncusGnampfusCehTwentyFortus), mit Erlaubnis vom 27.12.2026.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Die Seite lädt Kontokacheln, Saldo und Umsätze einzeln nach. Jeder Schritt wartet deshalb auf seinen Inhalt; fehlt er oder ist er nicht
 * lesbar, bricht der Abruf ab, statt falsche oder unvollständige Daten zu übernehmen.
 */
class Kontoseite {
   static final By KONTOLINKS = By.cssSelector("a[href*='/konto/intern/'][href*='/detail'], a[href*='/pocket/']");
   static final By SALDO = By.cssSelector("div.card-body.font-size-lg div.col-5 span");
   /** Kopf eines Pockets: Name, IBAN und Saldo; die vorgemerkten Zinsen stehen in der Fußzeile. */
   static final By SALDO_POCKET = By.cssSelector("app-account-pocket-fixed-deposit-header span:not(.card-footer *)");
   static final By LISTE = By.cssSelector("app-transaction-list");
   static final By UMSAETZE = By.cssSelector("app-transaction-list .transaction-link");
   /** Steht unter der Liste; kommt er ins Bild, lädt die Seite ältere Umsätze nach. */
   static final By ANKER = By.cssSelector("app-infinite-loading-anchor");

   private static final Pattern KONTOLINK = Pattern.compile("/konto/intern/([^/?#]+)/detail|/pocket/([^/?#]+)");
   private static final Pattern BETRAG = Pattern.compile("[+-]?(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}");
   private static final Pattern VORGEMERKT = Pattern.compile("(?i).*(vorgemerkt|vormerk|ausstehend|anstehend|geplant|demnächst|zukünftig).*");
   private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("d. MMMM yyyy", Locale.GERMAN);
   private static final int SEITEN_HOECHSTENS = 1000;

   private static final String LIES_UMSAETZE = """
      const text = e => e ? e.innerText.trim() : '';
      return JSON.stringify([...document.querySelectorAll('app-transaction-list .transaction-link')].map(zeile => {
        const link = zeile.querySelector('a.stretched-link');
        return {
          tag: text(zeile.parentElement.querySelector(':scope > div.small.text-black-50')),
          name: text(zeile.querySelector('div.ml-3 > span')),
          kategorie: text(zeile.querySelector('div.ml-3 .badge')),
          betrag: text(zeile.querySelector('div.ml-auto span')),
          link: link ? link.getAttribute('href') || '' : ''
        };
      }));
      """;

   private final WebDriver browser;

   Kontoseite(WebDriver browser) {
      this.browser = browser;
   }

   record Buchung(LocalDate tag, BigDecimal betrag, String name, String kategorie, String kennung) {
   }

   /** Öffnet genau das Konto aus Hibiscus, nie ersatzweise ein anderes. */
   void oeffne(String kontonummer, String iban) throws Exception {
      WebProgressMonitor.log("Öffne das Konto in der Übersicht der C24 Bank ...");
      WebElement link;
      String ziel;
      try {
         link = warten(30L).until(b -> kontolink(kontonummer, iban));
         ziel = pfad(link.getDomAttribute("href"));
      } catch (TimeoutException fehlt) {
         throw new Exception(
            "Das Konto ist in der Übersicht der C24 Bank nicht zu finden (Konten und Pockets dort: " + browser.findElements(KONTOLINKS).size()
               + "). Bitte prüfen Sie Kontonummer und IBAN in Hibiscus, ein Pocket hat eigene. Sind sie richtig: " + EntwicklerHinweis.TEXT, fehlt
         );
      }

      WebElement geklickt = link;
      for (int versuch = 1; !klicke(geklickt, ziel); versuch++) {
         if (versuch == 3) {
            throw new Exception("Die C24 Bank öffnet die Seite des Kontos nicht. " + EntwicklerHinweis.TEXT);
         }
         Logger.info("[WebSync:C24] Klick auf das Konto ohne Wirkung, versuche es erneut");
         WebElement neu = kontolink(kontonummer, iban);
         geklickt = neu == null ? geklickt : neu;
      }
      try {
         // Adresse und Inhalt wechseln nicht zugleich: Solange die Übersicht noch steht, wäre dort der Saldo eines anderen Kontos zu lesen
         warten(30L).until(ExpectedConditions.stalenessOf(geklickt));
         warten(30L).until(ExpectedConditions.presenceOfElementLocated(LISTE));
      } catch (TimeoutException laedtNicht) {
         throw new Exception("Die Seite des Kontos bei der C24 Bank wurde nicht vollständig geladen. " + EntwicklerHinweis.TEXT, laedtNicht);
      }
   }

   private boolean klicke(WebElement link, String ziel) {
      try {
         ((JavascriptExecutor)browser).executeScript("arguments[0].click();", link);
      } catch (StaleElementReferenceException ersetzt) {
         Logger.debug("[WebSync:C24] Kontokachel wurde beim Klick ersetzt");
      }
      try {
         warten(5L).until(b -> ziel.equals(pfad(b.getCurrentUrl())));
         return true;
      } catch (TimeoutException ohneWirkung) {
         return false;
      }
   }

   private WebElement kontolink(String kontonummer, String iban) {
      for (WebElement link : browser.findElements(KONTOLINKS)) {
         if (gehoertZu(link.getDomAttribute("href"), kontonummer, iban)) {
            return link;
         }
      }
      return null;
   }

   /** Der Link nennt die Kontonummer; Hibiscus führt sie mit oder ohne führende Nullen, sonst steht sie am Ende der IBAN. */
   static boolean gehoertZu(String href, String kontonummer, String iban) {
      Matcher link = KONTOLINK.matcher(href == null ? "" : href);
      if (!link.find()) {
         return false;
      }
      String nummer = ohneNullen(link.group(1) == null ? link.group(2) : link.group(1));
      String ausIban = iban == null ? "" : iban.replaceAll("\\s", "");
      return !nummer.isEmpty()
         && (nummer.equals(ohneNullen(kontonummer)) || ausIban.length() == 22 && nummer.equals(ohneNullen(ausIban.substring(12))));
   }

   private static String ohneNullen(String nummer) {
      return nummer == null ? "" : nummer.replaceAll("\\s", "").replaceFirst("^0+", "");
   }

   private static String pfad(String adresse) {
      Matcher link = KONTOLINK.matcher(adresse == null ? "" : adresse);
      return link.find() ? link.group() : "";
   }

   double saldo() throws Exception {
      try {
         BigDecimal saldo = warten(30L).until(b -> {
            if (pfad(b.getCurrentUrl()).startsWith("/pocket/")) {
               return einzigerBetrag(b.findElements(SALDO_POCKET).stream().map(WebElement::getText).toList());
            }
            List<WebElement> felder = b.findElements(SALDO);
            return felder.isEmpty() ? null : betrag(felder.get(0).getText());
         });
         return saldo.doubleValue();
      } catch (TimeoutException fehlt) {
         throw new Exception("Der Saldo auf der Seite des Kontos bei der C24 Bank ist nicht lesbar. " + EntwicklerHinweis.TEXT, fehlt);
      }
   }

   /** Bei mehreren verschiedenen Beträgen, zum Beispiel mit einem Sparziel, ist unklar, welcher der Saldo ist: dann {@code null}. */
   static BigDecimal einzigerBetrag(List<String> texte) {
      List<BigDecimal> betraege = texte.stream().map(Kontoseite::betrag).filter(Objects::nonNull).distinct().toList();
      return betraege.size() == 1 ? betraege.get(0) : null;
   }

   List<Buchung> umsaetze(double saldo, LocalDate von, LocalDate heute) throws Exception {
      try {
         warten(20L).until(ExpectedConditions.presenceOfElementLocated(UMSAETZE));
      } catch (TimeoutException keine) {
         if (saldo == 0.0) {
            WebProgressMonitor.log("Die C24 Bank zeigt für das Konto keine Umsätze an");
            return List.of();
         }
         throw new Exception("Die C24 Bank zeigt für das Konto keine Umsätze an, obwohl es einen Saldo hat. " + EntwicklerHinweis.TEXT, keine);
      }

      List<Buchung> buchungen = lies(json(), heute);
      for (int seite = 1; seite < SEITEN_HOECHSTENS && !reichtBis(buchungen, von) && ladeNach(istVollstaendig(buchungen, saldo) ? 3L : 8L); seite++) {
         buchungen = lies(json(), heute);
         WebProgressMonitor.log("Umsätze der C24 Bank geladen: " + buchungen.size());
      }
      if (von == null && !istVollstaendig(buchungen, saldo)) {
         WebProgressMonitor.log(
            "Warnung: Saldo und Umsätze der C24 Bank passen nicht zusammen, vermutlich zeigt sie ältere Umsätze nicht an. Bitte prüfen Sie das Konto"
         );
      }
      return buchungen;
   }

   private String json() {
      return String.valueOf(((JavascriptExecutor)browser).executeScript(LIES_UMSAETZE));
   }

   /**
    * @param sekunden Wartezeit je Versuch; kürzer, wenn die Umsätze schon den Saldo ergeben und vermutlich nichts mehr kommt
    * @return {@code false}, wenn die Seite keine weiteren Umsätze liefert
    */
   private boolean ladeNach(long sekunden) {
      int bisher = browser.findElements(UMSAETZE).size();
      for (int versuch = 1; versuch <= 2; versuch++) {
         List<WebElement> anker = browser.findElements(ANKER);
         if (anker.isEmpty()) {
            return false;
         }
         try {
            // Erst weg, dann hin: Die Seite reagiert nur, wenn der Anker neu ins Bild kommt
            ((JavascriptExecutor)browser).executeAsyncScript(
               "const fertig = arguments[1]; window.scrollTo(0, 0); setTimeout(() => { arguments[0].scrollIntoView({block: 'center'}); fertig(); }, 200);",
               anker.get(0)
            );
            warten(sekunden).until(b -> b.findElements(UMSAETZE).size() > bisher);
            return true;
         } catch (StaleElementReferenceException | TimeoutException nichtsNeues) {
            Logger.debug("[WebSync:C24] Nachladen: keine weiteren Umsätze (Versuch " + versuch + ")");
         }
      }
      return false;
   }

   static boolean reichtBis(List<Buchung> buchungen, LocalDate von) {
      return von != null && !buchungen.isEmpty() && buchungen.get(buchungen.size() - 1).tag().isBefore(von);
   }

   static boolean istVollstaendig(List<Buchung> buchungen, double saldo) {
      BigDecimal summe = buchungen.stream().map(Buchung::betrag).reduce(BigDecimal.ZERO, BigDecimal::add);
      return summe.compareTo(BigDecimal.valueOf(saldo)) == 0;
   }

   /** @param json Zeilen aus {@link #LIES_UMSAETZE}, neueste zuerst */
   static List<Buchung> lies(String json, LocalDate heute) throws Exception {
      JSONArray zeilen = new JSONArray(json);
      List<Buchung> buchungen = new ArrayList<>();
      int vorgemerkt = 0;
      LocalDate zuletzt = null;
      for (int i = 0; i < zeilen.length(); i++) {
         JSONObject zeile = zeilen.getJSONObject(i);
         String ueberschrift = zeile.getString("tag");
         if (VORGEMERKT.matcher(ueberschrift).matches()) {
            vorgemerkt++;
            continue;
         }
         LocalDate tag = tag(ueberschrift, zuletzt, heute);
         BigDecimal betrag = betrag(zeile.getString("betrag"));
         if (tag == null || betrag == null) {
            throw new Exception(
               (tag == null ? "Das Datum" : "Der Betrag") + " eines Umsatzes bei der C24 Bank ist nicht lesbar (Zeile " + (i + 1) + "). " + EntwicklerHinweis.TEXT
            );
         }
         zuletzt = tag;
         buchungen.add(new Buchung(tag, betrag, zeile.getString("name"), zeile.getString("kategorie"), kennung(zeile.getString("link"))));
      }
      if (vorgemerkt > 0) {
         Logger.info("[WebSync:C24] Vorgemerkte Umsätze nicht übernommen: " + vorgemerkt);
      }
      return buchungen;
   }

   /** „29. November 2025“ oder ohne Jahr; dann zählt das Datum darüber, denn die Liste läuft rückwärts. */
   static LocalDate tag(String text, LocalDate zuletzt, LocalDate heute) {
      String tag = text.replace('\u00a0', ' ').trim();
      if ("Heute".equalsIgnoreCase(tag)) {
         return heute;
      }
      if ("Gestern".equalsIgnoreCase(tag)) {
         return heute.minusDays(1L);
      }
      if (tag.matches(".*\\d{4}")) {
         return parse(tag);
      }
      LocalDate grenze = zuletzt == null ? heute.plusDays(1L) : zuletzt;
      // Der 29. Februar passt nur in Schaltjahre
      for (int jahr = grenze.getYear(); jahr > grenze.getYear() - 9; jahr--) {
         LocalDate kandidat = parse(tag + " " + jahr);
         if (kandidat != null && kandidat.getDayOfMonth() == tagImMonat(tag) && !kandidat.isAfter(grenze)) {
            return kandidat;
         }
      }
      return null;
   }

   private static int tagImMonat(String tag) {
      return Integer.parseInt(tag.substring(0, tag.indexOf('.')));
   }

   private static LocalDate parse(String tag) {
      try {
         return LocalDate.parse(tag, TAG);
      } catch (DateTimeParseException keinDatum) {
         return null;
      }
   }

   static BigDecimal betrag(String text) {
      String zahl = text == null ? "" : text.replaceAll("[\\s\u00a0\u202f€]", "").replace('\u2212', '-').replace('\u2013', '-');
      return BETRAG.matcher(zahl).matches() ? new BigDecimal(zahl.replace(".", "").replace(',', '.')) : null;
   }

   /** Letzter Teil des Links; Hibiscus erkennt daran Umsätze wieder, auch wenn sich die Kategorie ändert. */
   static String kennung(String link) {
      String pfad = link.replaceFirst("[?#].*", "");
      return pfad.substring(pfad.lastIndexOf('/') + 1);
   }

   /** Spalten wie in {@code StatementWorker.createBankArrayListHeader}; den Zwischensaldo berechnet {@code DataWorker}. */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         Date tag = Date.from(buchung.tag().atStartOfDay(ZoneId.systemDefault()).toInstant());
         String art = buchung.kategorie().isEmpty() ? buchung.name() : buchung.kategorie();
         ArrayList<Object> zeile = new ArrayList<>(List.of(tag, tag, buchung.betrag().doubleValue(), 0.0, "EUR", art, buchung.name(), "", "", buchung.name()));
         zeile.addAll(Collections.nCopies(7, ""));
         zeile.add(buchung.kennung());
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }

   private FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(300L))
         .ignoring(StaleElementReferenceException.class);
   }
}
