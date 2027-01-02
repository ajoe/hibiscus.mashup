/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.tfbank;

import de.derrichter.finance.websync.connector.NetworkCapture;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

public class WebPull {
   private static final String KEINE_UMSAETZE = "return document.body.innerText.includes('noch keine getätigten Transaktionen');";
   private static final String UMSAETZE_GELADEN = "return document.querySelector('.overview') !== null && document.querySelector('.transactions table') !== null;";
   /** Schließt die Fenster, die sich nach der Anmeldung über die Seite legen, und liefert ihre Überschriften. */
   private static final String MELDUNGEN = """
      const fenster = [...document.querySelectorAll('.modal-dialog-centered')];
      const texte = fenster.map(f => f.querySelector('.modal-title')).filter(t => t).map(t => t.textContent.replace(/\\s+/g, ' ').trim()).filter(t => t);
      fenster.map(f => f.querySelector('button[class*="close"]')).filter(k => k).forEach(k => k.click());
      return texte.join(' – ');
      """;

   // Fork 1.0.24: Kontostand und Umsätze aus den Daten, die die Startseite nach der Anmeldung lädt; damit auch für die Kreditkarte (Issue #52)
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String unterkonto,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      return auszug(seleniumWebDriver, kontonummer, fromDateSimple, toDateSimple, 60L, WebProgressMonitor::log);
   }

   static ArrayList<Object> auszug(
      WebDriver browser, String kontonummer, String von, String bis, long sekunden, Consumer<String> fortschritt
   ) throws Exception {
      TimeoutException nichtGeladen = warteAufUmsaetze(browser, sekunden);
      boolean ohneUmsaetze = Boolean.TRUE.equals(js(browser, KEINE_UMSAETZE));
      JSONObject konto = null;
      JSONArray umsaetze = ohneUmsaetze ? new JSONArray() : null;
      for (NetworkCapture.Response antwort : NetworkCapture.responses(browser, WebPull::istKontoOderUmsaetze, art -> art.contains("json"))) {
         String inhalt = antwort.getBody() == null ? "" : antwort.getBody().trim();
         if (antwort.getUrl().contains("/transactions?") && inhalt.startsWith("[")) {
            umsaetze = new JSONArray(inhalt);
         } else if (!antwort.getUrl().contains("/transactions?") && inhalt.startsWith("{") && new JSONObject(inhalt).has("balance")) {
            konto = new JSONObject(inhalt);
         }
      }
      if (konto == null || umsaetze == null) {
         throw new Exception(
            (konto == null ? "Der Kontostand der TF Bank ließ sich nicht laden. " : "Die Umsätze der TF Bank ließen sich nicht laden. ") + EntwicklerHinweis.TEXT,
            nichtGeladen
         );
      }

      String meldungen = String.valueOf(js(browser, MELDUNGEN));
      if (!meldungen.isEmpty()) {
         fortschritt.accept("Meldung der TF Bank: " + meldungen);
      }

      BigDecimal saldo = Kontodaten.saldo(konto);
      List<Umsatztabelle.Buchung> buchungen = Kontodaten.gebuchte(
         umsaetze, Kontodaten.istKarte(konto), LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      long reservierte = Kontodaten.reservierte(umsaetze);
      Logger.info(
         "[WebSync:TFBank] " + (Kontodaten.istKarte(konto) ? "Kreditkarte" : "Tagesgeld") + ", Umsätze der Bank: " + umsaetze.length() + ", davon vorgemerkt: "
            + reservierte + ", gebucht im Zeitraum: " + buchungen.size()
      );
      if (reservierte > 0) {
         fortschritt.accept("Vorgemerkte Umsätze: " + reservierte + ". Sie werden übernommen, sobald die TF Bank sie gebucht hat");
      }
      return Umsatztabelle.auszug("TFBank", kontonummer, saldo, Kontodaten.verfuegbar(konto, saldo), von, bis, buchungen);
   }

   /** Der Inhalt einer Antwort ist erst lesbar, wenn sie vollständig ist, also wenn die Seite ihn anzeigt. */
   private static TimeoutException warteAufUmsaetze(WebDriver browser, long sekunden) {
      try {
         new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(300L)).ignoring(JavascriptException.class)
            .until(b -> Boolean.TRUE.equals(js(b, UMSAETZE_GELADEN)) || Boolean.TRUE.equals(js(b, KEINE_UMSAETZE)));
         return null;
      } catch (TimeoutException nichtErkannt) {
         return nichtErkannt; // Vielleicht hat sich nur die Seite geändert, deshalb trotzdem in den Antworten nachsehen
      }
   }

   private static boolean istKontoOderUmsaetze(String adresse) {
      return adresse.contains("/api/creditcard/creditcard?") || adresse.contains("/api/deposit/agreement?")
         || adresse.contains("/api/creditcard/transactions?") || adresse.contains("/api/deposit/transactions?");
   }

   private static Object js(WebDriver browser, String skript) {
      return ((JavascriptExecutor) browser).executeScript(skript);
   }
}
