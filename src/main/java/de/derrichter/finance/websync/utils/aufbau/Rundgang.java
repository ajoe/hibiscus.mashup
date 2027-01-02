/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): zeichnet auf, wie ein Nutzer durch die Seiten seiner Bank geht, ohne persönliche Inhalte.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import de.derrichter.finance.websync.connector.NetworkCapture;
import java.io.File;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.ChromiumDriver;

/**
 * Rundgang durch umgebaute Bankseiten: Der Nutzer bedient den Browser, {@link #schaue()} hält jede neue Seite, die Klicks, die JSON-Antworten
 * der Bank und heruntergeladene Dateien fest. Eingaben werden nicht gelesen. Nicht threadsicher, alle Aufrufe aus demselben Thread.
 */
public final class Rundgang {
   private static final int MAX_SEITE = 15_000;
   private static final int MAX_DATEI = 5_000;
   private static final int MAX_JSON = 2_500;
   private static final int MAX_GESAMT = 400_000;
   /** Ab diesem Anteil gleicher Zeilen gilt eine Ansicht als schon aufgezeichnet. */
   private static final double AEHNLICH = 0.9;
   private static final String FERTIGE_DATEI = "(?i).*\\.(csv|txt|sta|mt940|qif|json|xml|pdf|xls|xlsx|zip)";

   /**
    * Merkt sich angeklickte Knöpfe und Links im Speicher des Reiters, der eine neue Seite derselben Bank übersteht. Die Texte werden beim Abholen
    * unkenntlich gemacht, das Browserprofil verschwindet beim Beenden.
    */
   static final String JS_KLICKS_MERKEN = """
      (function() {
         if (window.__mashupRundgang) { return; }
         window.__mashupRundgang = true;
         window.addEventListener('click', function(ereignis) {
            if (!ereignis.isTrusted) { return; }
            try {
               var ziel = ereignis.composedPath().filter(function(e) { return e.nodeType === 1; });
               var e = ziel.find(function(k) { return k.matches('a,button,input,select,label,summary,[role],[onclick]'); }) || ziel[0];
               if (!e) { return; }
               var m = {};
               ['id', 'class', 'name', 'type', 'role', 'href', 'aria-label', 'title', 'data-testid', 'data-test-id', 'data-test', 'data-qa', 'data-cy'].forEach(function(n) {
                  if (e.hasAttribute(n)) { m[n] = e.getAttribute(n).slice(0, 300); }
               });
               var text = /^(input|select|textarea)$/.test(e.localName) ? '' : (e.innerText || '').trim().slice(0, 100);
               var alt = JSON.parse(sessionStorage.getItem('mashupRundgang') || '[]');
               alt.push([e.localName, m, text]);
               sessionStorage.setItem('mashupRundgang', JSON.stringify(alt.slice(-50)));
            } catch (gesperrt) { }
         }, true);
      })();
      """;

   private static final String JS_KLICKS_HOLEN = JS_KLICKS_MERKEN + """
      try {
         var klicks = JSON.parse(sessionStorage.getItem('mashupRundgang') || '[]');
         sessionStorage.removeItem('mashupRundgang');
         return klicks;
      } catch (gesperrt) { return []; }
      """;

   private final WebDriver browser;
   private final File downloads;
   private final Anonym anonym;
   private final Seitenaufbau seiten;
   private final Dateiaufbau dateien;
   private final StringBuilder protokoll = new StringBuilder(); // NOPMD - höchstens MAX_GESAMT Zeichen, lebt nur während des Rundgangs
   private final List<Set<String>> bekannteSeiten = new ArrayList<>();
   private final Set<String> bekannteAntworten = new HashSet<>();
   private final Map<String, Long> bekannteDateien = new LinkedHashMap<>();
   private String vorige = "";
   private List<String> bekannteReiter = List.of();
   private int anzahlSeiten;
   private int anzahlKlicks;
   private int anzahlDateien;

   public Rundgang(WebDriver browser, File downloads, Anonym anonym) {
      this.browser = browser;
      this.downloads = downloads;
      this.anonym = anonym;
      this.seiten = new Seitenaufbau(anonym);
      this.dateien = new Dateiaufbau(anonym);
   }

   /** Öffnet die Seite der Bank. */
   public void beginne(String adresse) {
      if (this.browser instanceof ChromiumDriver chromium) {
         chromium.executeCdpCommand("Page.addScriptToEvaluateOnNewDocument", Map.of("source", JS_KLICKS_MERKEN));
      }
      this.browser.get(adresse);
   }

   /**
    * Hält fest, was seit dem letzten Aufruf dazugekommen ist. Etwa einmal in der Sekunde aufrufen: Eine Seite wird erst aufgezeichnet, wenn sie
    * sich zwischen zwei Aufrufen nicht mehr verändert.
    */
   public void schaue() {
      try {
         wechsleZumNeuestenReiter();
         klicks();
         antworten();
         seite(false);
      } catch (JavascriptException seiteWechselt) {
         this.vorige = "";
      } catch (NoSuchWindowException reiterZu) {
         weiterMitAnderemReiter(reiterZu); // Fork 1.0.24: Downloads öffnen oft kurz einen eigenen Reiter
      }
      neueDateien();
   }

   /** Zeichnet die Seite auf, die gerade zu sehen ist, auch wenn sie einer früheren gleicht. */
   public void halteFest() {
      try {
         klicks();
         seite(true);
      } catch (NoSuchWindowException reiterZu) {
         weiterMitAnderemReiter(reiterZu); // Fork 1.0.24
         klicks();
         seite(true);
      }
   }

   /** Fork 1.0.24: Schließt sich nur ein Reiter, geht der Rundgang im letzten verbliebenen weiter; ohne Reiter ist der Browser zu. */
   private void weiterMitAnderemReiter(NoSuchWindowException reiterZu) {
      List<String> reiter = new ArrayList<>(this.browser.getWindowHandles());
      if (reiter.isEmpty()) {
         throw reiterZu;
      }
      this.browser.switchTo().window(reiter.get(reiter.size() - 1));
      this.bekannteReiter = reiter;
      this.vorige = "";
   }

   private void wechsleZumNeuestenReiter() {
      List<String> reiter = new ArrayList<>(this.browser.getWindowHandles());
      if (!reiter.isEmpty() && !reiter.equals(this.bekannteReiter)) {
         this.browser.switchTo().window(reiter.get(reiter.size() - 1));
         this.vorige = "";
      }
      this.bekannteReiter = reiter;
   }

   @SuppressWarnings("unchecked")
   private void klicks() {
      List<List<Object>> klicks = (List<List<Object>>)((JavascriptExecutor)this.browser).executeScript(JS_KLICKS_HOLEN);
      for (List<Object> klick : klicks == null ? List.<List<Object>>of() : klicks) {
         this.anzahlKlicks++;
         schreibe("Klick: " + this.seiten.zeile(new Seitenaufbau.Element((String)klick.get(0), true, (Map<String, String>)klick.get(1), (String)klick.get(2))));
      }
   }

   private void antworten() {
      for (NetworkCapture.Response antwort : NetworkCapture.responses(this.browser, adresse -> adresse.startsWith("http"), art -> art.contains("json"))) {
         if (antwort.getBody() == null || antwort.getBody().isBlank()) {
            continue;
         }
         String zeile = "Antwort: " + antwort.getMethod() + " " + this.anonym.adresse(antwort.getUrl()) + " " + antwort.getStatus() + " " + this.dateien.json(antwort.getBody(), MAX_JSON);
         if (this.bekannteAntworten.add(zeile)) {
            schreibe(zeile);
         }
      }
   }

   private void seite(boolean immer) {
      String seite = this.seiten.von(this.browser, MAX_SEITE);
      boolean ruhig = seite.equals(this.vorige);
      this.vorige = seite;
      if (!immer && (!ruhig || istBekannt(seite))) {
         return;
      }
      this.bekannteSeiten.add(zeilen(seite));
      this.anzahlSeiten++;
      schreibe("\n== Ansicht " + this.anzahlSeiten + "\n" + seite + "\n");
   }

   private boolean istBekannt(String seite) {
      Set<String> zeilen = zeilen(seite);
      return this.bekannteSeiten.stream().anyMatch(bekannt -> {
         long gemeinsam = zeilen.stream().filter(bekannt::contains).count();
         return gemeinsam >= AEHNLICH * Math.max(zeilen.size(), bekannt.size());
      });
   }

   /** Unterschiedliche Zeilen; die Adresse steht in der ersten und macht allein noch keine neue Ansicht. */
   private static Set<String> zeilen(String seite) {
      return new HashSet<>(seite.lines().skip(1).toList());
   }

   private void neueDateien() {
      File[] gefunden = this.downloads.listFiles(datei -> datei.isFile() && datei.getName().matches(FERTIGE_DATEI));
      if (gefunden == null) {
         return;
      }
      for (File datei : gefunden) {
         Long groesse = this.bekannteDateien.put(datei.getName(), datei.length());
         // Erst wenn die Datei nicht mehr wächst; -1 = schon aufgezeichnet
         if (groesse != null && groesse == -1L) {
            this.bekannteDateien.put(datei.getName(), -1L);
         } else if (groesse != null && groesse == datei.length()) {
            this.bekannteDateien.put(datei.getName(), -1L);
            this.anzahlDateien++;
            schreibe(this.dateien.von(datei, MAX_DATEI));
         }
      }
   }

   private void schreibe(String text) {
      if (this.protokoll.length() < MAX_GESAMT) {
         this.protokoll.append(text).append('\n');
      }
   }

   public int anzahlSeiten() {
      return this.anzahlSeiten;
   }

   /** Zum Beispiel „3 Ansichten, 5 Klicks, 1 Datei“. */
   public String stand() {
      return this.anzahlSeiten + (this.anzahlSeiten == 1 ? " Ansicht, " : " Ansichten, ") + this.anzahlKlicks + (this.anzahlKlicks == 1 ? " Klick, " : " Klicks, ")
         + this.anzahlDateien + (this.anzahlDateien == 1 ? " Datei" : " Dateien");
   }

   /** Alles bisher Aufgezeichnete. */
   public String protokoll() {
      return this.protokoll.toString().trim() + (this.protokoll.length() >= MAX_GESAMT ? "\n… gekürzt" : "");
   }
}
