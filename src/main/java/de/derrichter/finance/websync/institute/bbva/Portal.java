/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontoübersicht und Umsatzsuche der BBVA im Browser. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

import de.derrichter.finance.websync.connector.Antwortsammler;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import org.json.JSONException;
import org.json.JSONObject;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Das Portal (Ember) lädt alles als JSON. Seine Anfragen tragen Kopfzeilen, die nur die Seite selbst bilden kann. Der Abruf ruft deshalb die
 * Seiten über ihre Adresse hinter dem {@code #} auf und liest die Antworten mit.
 */
class Portal {
   private static final String UEBERSICHT = "/financial-overview";
   private static final List<String> UMSATZSUCHE = List.of(
      "/accountTransactionsAdvancedSearch", "/transactions/extended-search", "/account-transactions-search"
   );
   private static final long HOECHSTENS = 60L;
   private static final int FEHLER_AB = 400;
   private static final JSONObject RUECKFRAGE = new JSONObject();
   /** Sichtbare Fenster der Seite: Fehlermeldungen und Rückfragen. */
   private static final String FENSTER = """
      return [...document.querySelectorAll('.modal-base')].filter(f => f.getClientRects().length > 0)
        .map(f => [...new Set([...f.querySelectorAll('p')].map(e => e.textContent.replace(/\\s+/g, ' ').trim()))].filter(t => t).join(' – ')
          || f.textContent.replace(/\\s+/g, ' ').trim()).join(' – ');
      """;
   /** Weitere Umsätze lädt die Seite, wenn man ans Ende rollt. Steht sie schon dort, muss sie erst ein Stück zurück. */
   private static final String ROLLE = """
      const zeilen = document.querySelectorAll('[data-id^="movementDraggable_"]');
      let e = zeilen.length ? zeilen[zeilen.length - 1] : document.body;
      for (; e; e = e.parentElement || (e.getRootNode().host ?? null)) {
        if (e.scrollHeight > e.clientHeight + 1) { e.scrollTop = arguments[0] ? e.scrollHeight : Math.max(0, e.scrollTop - 400); }
      }
      """;

   private final WebDriver browser;
   private final String start;
   private final long geduld;
   private final Antwortsammler sammler;
   private final List<Antwortsammler.Antwort> antworten = new ArrayList<>();

   /**
    * @param start  Adresse des Portals, endet mit einem Schrägstrich
    * @param geduld Sekunden, die der Nutzer für eine Rückfrage der Bank im Browserfenster hat
    */
   Portal(WebDriver browser, String start, long geduld) {
      this.browser = browser;
      this.start = start;
      this.geduld = geduld;
      this.sammler = new Antwortsammler(browser, adresse -> adresse.contains(UEBERSICHT) || istUmsatzsuche(adresse));
   }

   private static boolean istUmsatzsuche(String adresse) {
      return UMSATZSUCHE.stream().anyMatch(adresse::contains);
   }

   WebDriver browser() {
      return browser;
   }

   String start() {
      return start;
   }

   long geduld() {
      return geduld;
   }

   /** Die Stelle hinter dem {@code #}, zum Beispiel {@code #/login}. */
   String seite() {
      return String.valueOf(js("return location.hash;"));
   }

   /** Bis zum Ende der Anmeldung, auch beim SMS-Code, bleibt die Seite unter „#/login“. */
   boolean istAngemeldet() {
      return seite().startsWith("#/") && !seite().startsWith("#/login") && String.valueOf(browser.getCurrentUrl()).startsWith(start);
   }

   String fenster() {
      return String.valueOf(js(FENSTER));
   }

   void oeffne(String seite) {
      js("location.hash = arguments[0];", seite);
   }

   /** @return die Konten des Kunden. Zeigt die Bank nach der Anmeldung etwas anderes an, zum Beispiel Einwilligungen, hilft der Weg über „Konten“ */
   List<JSONObject> konten() throws Exception {
      for (String seite : new String[]{"", "#/accounts"}) {
         if (!seite.isEmpty()) {
            oeffne(seite);
         }
         try {
            return warten(HOECHSTENS / 2).until(b -> {
               sammle();
               List<JSONObject> konten = antworten.stream().filter(a -> a.antwort().getUrl().contains(UEBERSICHT)).flatMap(a -> Umsatzdaten.konten(inhalt(a)).stream()).toList();
               return konten.isEmpty() ? null : konten;
            });
         } catch (TimeoutException fehlt) {
            if (!seite.isEmpty()) {
               throw new Exception("Die Kontoübersicht der BBVA ließ sich nicht laden. " + EntwicklerHinweis.TEXT, fehlt);
            }
         }
      }
      return List.of();
   }

   /** @return die Antworten der Umsatzsuche für den Zeitraum, neueste zuerst */
   List<JSONObject> umsaetze(String konto, LocalDate von, LocalDate bis, Consumer<String> fortschritt) throws Exception {
      antworten.clear();
      oeffne("#/accounts/" + kodiert(konto) + "/finder?fromDate=" + von + "&toDate=" + bis + "&operationType=incomeAndExpenses");
      Set<String> gelesen = new HashSet<>();
      List<JSONObject> seiten = new ArrayList<>();
      do {
         seiten.add(naechste(von, gelesen, !seiten.isEmpty(), fortschritt));
      } while (Umsatzdaten.gehtWeiter(seiten.get(seiten.size() - 1)));
      return seiten;
   }

   private JSONObject naechste(LocalDate von, Set<String> gelesen, boolean rollen, Consumer<String> fortschritt) throws Exception {
      boolean[] amEnde = {false};
      try {
         JSONObject gefunden = warten(HOECHSTENS).until(b -> {
            JSONObject antwort = suche(von, gelesen, rollen, amEnde);
            return antwort == null && !fenster().isEmpty() ? RUECKFRAGE : antwort;
         });
         if (gefunden != RUECKFRAGE) { // NOPMD - dasselbe Objekt ist gemeint
            return gefunden;
         }
      } catch (TimeoutException fehlt) {
         throw new Exception(
            "Die Umsätze der BBVA ließen sich nicht " + (rollen ? "vollständig " : "") + "laden. Antworten der Bank: " + status() + ". " + EntwicklerHinweis.TEXT, fehlt
         );
      }

      fortschritt.accept("Die BBVA zeigt eine Rückfrage, zum Beispiel nach einem SMS-Code. Bitte beantworten Sie sie im Browserfenster ...");
      try {
         return warten(geduld).until(b -> suche(von, gelesen, rollen, amEnde));
      } catch (TimeoutException unbeantwortet) {
         throw new Exception("Die Rückfrage der BBVA im Browserfenster wurde nicht rechtzeitig beantwortet, die Umsätze fehlen deshalb.", unbeantwortet);
      }
   }

   private JSONObject suche(LocalDate von, Set<String> gelesen, boolean rollen, boolean[] amEnde) {
      sammle();
      for (Antwortsammler.Antwort antwort : antworten) {
         JSONObject inhalt = istGesucht(antwort, von) ? inhalt(antwort) : null;
         if (inhalt != null && gelesen.add(antwort.antwort().getUrl() + antwort.anfrage())) {
            return inhalt;
         }
      }
      if (rollen && fenster().isEmpty()) {
         amEnde[0] = !amEnde[0];
         js(ROLLE, amEnde[0]);
      }
      return null;
   }

   /** Die Seite kann nebenbei auch die neuesten Umsätze ohne Zeitraum laden. In UTC kann der erste Tag schon am Vorabend beginnen. */
   private static boolean istGesucht(Antwortsammler.Antwort antwort, LocalDate von) {
      return istUmsatzsuche(antwort.antwort().getUrl()) && (antwort.anfrage().contains(von.toString()) || antwort.anfrage().contains(von.minusDays(1L).toString()));
   }

   private void sammle() {
      antworten.addAll(sammler.neue());
   }

   private String status() {
      String status = String.join(", ", antworten.stream().map(antwort -> String.valueOf(antwort.antwort().getStatus())).toList());
      return status.isEmpty() ? "keine" : status;
   }

   /** @return der Inhalt oder {@code null}, wenn die Bank einen Fehler meldet oder etwas anderes als JSON schickt */
   private static JSONObject inhalt(Antwortsammler.Antwort antwort) {
      String text = antwort.antwort().getBody();
      if (text == null || antwort.antwort().getStatus() >= FEHLER_AB) {
         return null;
      }
      try {
         return text.isBlank() ? new JSONObject() : new JSONObject(text); // Ohne Treffer darf die Antwort leer sein
      } catch (JSONException keinJson) {
         return null;
      }
   }

   private static String kodiert(String wert) {
      return URLEncoder.encode(wert, StandardCharsets.UTF_8);
   }

   Object js(String skript, Object... werte) {
      return ((JavascriptExecutor) browser).executeScript(skript, werte);
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(400L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
