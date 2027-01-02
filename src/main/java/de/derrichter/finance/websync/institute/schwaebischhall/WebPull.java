/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontostand und Umsätze der Bausparkasse Schwäbisch Hall. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.schwaebischhall;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.FluentWait;

public class WebPull {
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   /** Die Seite des Vertrags fragt ihre Daten selbst ab; diese Adresse wird übernommen, statt sie nachzubauen. */
   private static final String ADRESSE_DER_DATEN = """
      const abfrage = performance.getEntriesByType('resource').map(e => e.name).filter(n => n.includes('.account_details.json')).pop();
      const bereich = document.querySelector('.mod-myaccount-accountdetails[data-url*="account_details"]');
      return abfrage || (bereich ? bereich.dataset.url : null);
      """;

   /**
    * @param unterkonto Unterkonto aus Hibiscus, wählt den Vertrag (siehe {@link Vertragsdaten#vertrag})
    * @param von ältester Tag oder {@code null} für alle Umsätze, die MEIN KONTO zeigt (laufendes Jahr und zwei Jahre davor)
    * @return Kontoauszug im Aufbau von {@link StatementWorker#createBankArrayListHeader}
    */
   public static ArrayList<Object> getTransData(WebDriver browser, String kontonummer, String unterkonto, LocalDate von) throws Exception {
      return getTransData(browser, kontonummer, unterkonto, von, InstitutOptions.TRANSDOWNLOAD_URL);
   }

   static ArrayList<Object> getTransData(WebDriver browser, String kontonummer, String unterkonto, LocalDate von, String seite) throws Exception {
      String vtn = Vertragsdaten.vertrag(WebAuth.lade(browser, WebAuth.VERTRAEGE), kontonummer, unterkonto);
      String parameter = "vtn=" + URLEncoder.encode(vtn, StandardCharsets.UTF_8);
      browser.get(seite + "?" + parameter);
      Vertragsdaten.Auszug auszug = Vertragsdaten.auszug(WebAuth.lade(browser, adresseDerDaten(browser, parameter)), vtn);
      if (!auszug.stimmig()) {
         WebProgressMonitor.log("Warnung: Kontostand und Umsätze der Bausparkasse Schwäbisch Hall passen nicht zusammen. Bitte prüfen Sie das Konto");
      }
      if (auszug.ohneBetrag() > 0) {
         WebProgressMonitor.log("Warnung: " + auszug.ohneBetrag() + " Umsätze ohne Betrag bei der Bausparkasse Schwäbisch Hall wurden ausgelassen. Bitte prüfen Sie das Konto");
      }
      List<Vertragsdaten.Buchung> buchungen = auszug.buchungen().stream().filter(b -> von == null || !b.tag().isBefore(von)).toList();
      Logger.info(InstitutOptions.LOGIDENT + "Umsätze gelesen: " + auszug.buchungen().size() + ", im Zeitraum: " + buchungen.size());

      double saldo = auszug.saldo().doubleValue();
      ArrayList<Object> ergebnis = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(
            InstitutOptions.SHORT_NAME, kontonummer, saldo, saldo, 0.0, von == null ? "" : DATUM.format(von), DATUM.format(LocalDate.now()), ""
         )
      );
      ergebnis.addAll(StatementWorker.sortBankArrayList(Vertragsdaten.alsTabelle(buchungen), false, ""));
      return ergebnis;
   }

   private static String adresseDerDaten(WebDriver browser, String parameter) throws Exception {
      try {
         String adresse = new FluentWait<>(browser).withTimeout(Duration.ofSeconds(30L)).pollingEvery(Duration.ofMillis(500L))
            .until(b -> (String)((JavascriptExecutor)b).executeScript(ADRESSE_DER_DATEN));
         // Nur der Pfad: Gefragt wird immer der Rechner, bei dem der Nutzer angemeldet ist
         return URI.create(adresse).getRawPath() + "?" + parameter;
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Seite des Vertrags bei der Bausparkasse Schwäbisch Hall wurde nicht vollständig geladen. " + EntwicklerHinweis.TEXT, fehlt);
      }
   }
}
