/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: stellt Anfragen an Trade Republic aus der angemeldeten Seite heraus. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/** Die Anfragen laufen im Browser und nutzen dessen Anmeldung; der Abruf bekommt keine Zugriffsschlüssel zu sehen. */
class Seite implements Zugang {
   static final String BANK = "https://api.traderepublic.com";
   private static final long ANTWORT = 60L;
   private static final int OK = 200;
   private static final String HOLE = """
      const fertig = arguments[arguments.length - 1];
      const inhalt = arguments[1];
      fetch(arguments[0], {
        method: inhalt === null ? 'GET' : 'POST', credentials: 'include', body: inhalt === null ? undefined : inhalt,
        headers: {'Accept': 'application/json, text/plain, */*', 'Content-Type': 'application/json', 'X-Tr-Platform': 'web-pro'}
      }).then(a => a.text().then(t => fertig([a.status, t]))).catch(f => fertig([0, String(f)]));
      """;
   /** Eigene Verbindung wie die der Seite: Anmeldung, je Thema eine Frage, die erste Antwort (A) oder der Fehler (E) zählt. */
   private static final String FRAGE = """
      const fertig = arguments[arguments.length - 1];
      const themen = JSON.parse(arguments[0]);
      const version = document.querySelector('meta[name="app-version"]')?.content || '1.0.0';
      const antworten = themen.map(() => null);
      const erledigt = new Set();
      const leitung = new WebSocket('wss://api.traderepublic.com');
      const ende = () => { clearTimeout(uhr); leitung.onclose = null; leitung.close(); fertig(JSON.stringify(antworten)); };
      const uhr = setTimeout(ende, 30000);
      leitung.onopen = () => leitung.send('connect 35 ' + JSON.stringify(
        {locale: 'de', platformId: 'webtrading', platformVersion: 'hibiscus', clientId: 'app.traderepublic.com', clientVersion: version}));
      leitung.onerror = ende;
      leitung.onclose = ende;
      leitung.onmessage = nachricht => {
        const text = String(nachricht.data);
        if (text === 'connected') {
          themen.forEach((thema, i) => leitung.send('sub ' + (i + 1) + ' ' + JSON.stringify(thema)));
          return;
        }
        const teile = /^(\\d+) ([AE]) ?([\\s\\S]*)$/.exec(text);
        if (!teile || erledigt.has(teile[1])) return;
        erledigt.add(teile[1]);
        if (teile[2] === 'A') antworten[teile[1] - 1] = teile[3];
        if (erledigt.size === themen.length) ende();
      };
      """;

   private final WebDriver browser;

   Seite(WebDriver browser) {
      this.browser = browser;
      browser.manage().timeouts().scriptTimeout(Duration.ofSeconds(ANTWORT));
   }

   WebDriver browser() {
      return browser;
   }

   @Override
   public String hole(String pfad, JSONObject inhalt, String schritt) {
      Object antwort = ((JavascriptExecutor) browser).executeAsyncScript(HOLE, BANK + pfad, inhalt == null ? null : inhalt.toString());
      if (antwort instanceof List<?> teile && teile.get(0) instanceof Number status && status.intValue() / 100 == OK / 100) {
         return String.valueOf(teile.get(1));
      }
      throw new IllegalStateException(
         "Trade Republic: " + schritt + " fehlgeschlagen (Status " + (antwort instanceof List<?> teile ? teile.get(0) : "unbekannt") + "). " + EntwicklerHinweis.TEXT
      );
   }

   @Override
   public List<String> frage(List<JSONObject> themen) {
      if (themen.isEmpty()) {
         return List.of();
      }
      JSONArray antworten = new JSONArray(String.valueOf(((JavascriptExecutor) browser).executeAsyncScript(FRAGE, new JSONArray(themen).toString())));
      List<String> texte = new ArrayList<>();
      for (int i = 0; i < antworten.length(); i++) {
         texte.add(antworten.isNull(i) ? null : antworten.getString(i));
      }
      Logger.info(InstitutOptions.LOGIDENT + "Fragen: " + themen.size() + ", ohne Antwort: " + texte.stream().filter(text -> text == null).count());
      return texte;
   }

   String js(String skript) {
      return String.valueOf(((JavascriptExecutor) browser).executeScript(skript));
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class).ignoring(NoSuchElementException.class);
   }
}
