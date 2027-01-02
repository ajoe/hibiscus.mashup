/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Zugriff auf die geöffnete Seite der DWS. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dwsaltersvorsorge;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

/** Die Anfragen laufen im Browser und nutzen dessen Anmeldung; der Abruf bekommt keine Zugriffsschlüssel zu sehen. */
class Seite implements Zugang {
   private static final int OK = 200;
   private static final String HOLE = """
      const fertig = arguments[arguments.length - 1];
      let schluessel = '';
      try { schluessel = JSON.parse(sessionStorage.getItem('accessToken')) || ''; } catch (fehlt) { }
      fetch(arguments[0], {
        headers: {'Accept': 'application/json', 'Accept-Language': 'de', 'Authorization': schluessel, 'x-tenant': 'dws'}
      }).then(a => a.text().then(t => fertig([a.status, t]))).catch(f => fertig([0, String(f)]));
      """;

   private final WebDriver browser;

   Seite(WebDriver browser) {
      this.browser = browser;
      browser.manage().timeouts().scriptTimeout(Duration.ofSeconds(60L));
   }

   WebDriver browser() {
      return browser;
   }

   @Override
   public String hole(String pfad, String schritt) {
      Object antwort = ((JavascriptExecutor) browser).executeAsyncScript(HOLE, pfad);
      Object status = antwort instanceof List<?> teile ? teile.get(0) : "unbekannt";
      if (antwort instanceof List<?> teile && status instanceof Number zahl && zahl.intValue() == OK) {
         return String.valueOf(teile.get(1));
      }
      throw new IllegalStateException("DWS: " + schritt + " fehlgeschlagen (Status " + status + "). " + EntwicklerHinweis.TEXT);
   }

   String js(String skript) {
      return String.valueOf(((JavascriptExecutor) browser).executeScript(skript));
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class).ignoring(NoSuchElementException.class);
   }
}
