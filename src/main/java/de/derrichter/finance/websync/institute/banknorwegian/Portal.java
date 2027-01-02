/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Zugriff auf die Daten im Portal der Bank Norwegian. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import de.derrichter.finance.websync.connector.NetworkCapture;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.json.JSONException;
import org.json.JSONTokener;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Das Portal lädt Kontostände und Umsätze als JSON. Die Adressen enthalten Versionsnummern, deshalb merkt sich der Abruf die Anfragen, die die
 * Seite selbst stellt, und stellt sie im Browser noch einmal, bei den Umsätzen mit dem gewünschten Zeitraum.
 */
class Portal {
   private static final long HOECHSTENS = 60L;
   private static final long NACHZUEGLER = 15L;
   private static final int OK = 200;
   private static final String HOLE = """
      const fertig = arguments[arguments.length - 1];
      fetch(arguments[0], {credentials: 'include', headers: JSON.parse(arguments[1])})
        .then(a => a.text().then(t => fertig([a.status, t]))).catch(f => fertig([0, String(f)]));
      """;

   private final WebDriver browser;
   private final String start;
   private final List<NetworkCapture.Request> anfragen = new ArrayList<>();

   /** @param start Adresse der Kontoübersicht */
   Portal(WebDriver browser, String start) {
      this.browser = browser;
      this.start = start;
   }

   WebDriver browser() {
      return browser;
   }

   String start() {
      return start;
   }

   /** Vor der Anmeldung leitet die Bank auf eine andere Adresse um. */
   boolean istAngemeldet() {
      return adresse().startsWith(start);
   }

   String adresse() {
      return String.valueOf(browser.getCurrentUrl());
   }

   void oeffne(String unterseite) {
      anfragen.clear();
      browser.get(start + unterseite);
   }

   /** @return die erste Anfrage der Seite an diese Adresse */
   NetworkCapture.Request anfrage(Predicate<String> adresse, String fehler) throws Exception {
      try {
         return warten(HOECHSTENS).until(b -> {
            anfragen.addAll(NetworkCapture.requests(b, a -> a.startsWith(start.replaceFirst("(://[^/]+/).*", "$1"))));
            return anfragen.stream().filter(anfrage -> adresse.test(anfrage.getUrl())).findFirst().orElse(null);
         });
      } catch (TimeoutException fehlt) {
         throw new Exception(fehler + " " + EntwicklerHinweis.TEXT, fehlt);
      }
   }

   /** @return die verschiedenen Anfragen der Seite an diese Adresse; die zweite kommt oft erst nach der Antwort auf die erste */
   List<NetworkCapture.Request> beideAnfragen(Predicate<String> adresse, String fehler) throws Exception {
      anfrage(adresse, fehler);
      Map<String, NetworkCapture.Request> verschiedene = new LinkedHashMap<>();
      try {
         warten(NACHZUEGLER).until(b -> {
            anfragen.addAll(NetworkCapture.requests(b, a -> a.startsWith(start.replaceFirst("(://[^/]+/).*", "$1"))));
            anfragen.stream().filter(anfrage -> adresse.test(anfrage.getUrl())).forEach(anfrage -> verschiedene.putIfAbsent(anfrage.getUrl(), anfrage));
            return verschiedene.size() > 1;
         });
      } catch (TimeoutException nurEine) {
         Logger.info(InstitutOptions.LOGIDENT + "Die Seite hat die Umsätze nur einmal abgefragt");
      }
      return new ArrayList<>(verschiedene.values());
   }

   /** @return JSONObject oder JSONArray */
   Object hole(String adresse, NetworkCapture.Request vorbild, String fehler) throws Exception {
      browser.manage().timeouts().scriptTimeout(Duration.ofSeconds(HOECHSTENS));
      Object antwort = ((JavascriptExecutor) browser).executeAsyncScript(HOLE, adresse, vorbild.getHeaders().toString());
      if (!(antwort instanceof List<?> teile) || !(teile.get(0) instanceof Number status) || status.intValue() != OK) {
         throw new Exception(fehler + " Antwort der Bank Norwegian: " + (antwort instanceof List<?> liste ? liste.get(0) : "keine") + ". " + EntwicklerHinweis.TEXT);
      }
      try {
         return new JSONTokener(String.valueOf(teile.get(1))).nextValue();
      } catch (JSONException unlesbar) {
         throw new Exception(fehler + " Die Antwort ist nicht lesbar. " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   Object js(String skript) {
      return ((JavascriptExecutor) browser).executeScript(skript);
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
