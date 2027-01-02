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
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public class WebPull {
   // Fork 1.0.24: Kontostand und Umsätze aus dem neuen Portal im Browser statt mit HtmlUnit (Issue #48)
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      return auszug(new Portal(seleniumWebDriver), kontonummer, fromDateSimple, toDateSimple, WebProgressMonitor::log);
   }

   static ArrayList<Object> auszug(Portal portal, String kontonummer, String von, String bis, Consumer<String> fortschritt) throws Exception {
      if (!Umsatzdaten.gehoertZu(portal.sitzung(), kontonummer)) {
         throw new Exception("Der Zugang gehört zu einem anderen Konto der Consors Finanz. Bitte prüfen Sie Kontonummer und Kundenkennung des Kontos in Hibiscus.");
      }
      JSONObject konto = portal.konto();
      double saldo = konto.getDouble("accountBalance");
      JSONArray umsaetze = portal.umsaetze();
      List<Umsatzdaten.Buchung> buchungen = Umsatzdaten.gebuchte(
         umsaetze, LocalDate.parse(von, Umsatzdaten.DATUM), LocalDate.parse(bis, Umsatzdaten.DATUM)
      );
      long vorgemerkte = Umsatzdaten.vorgemerkte(umsaetze);
      Logger.info(
         "[WebSync:ConsorsFinanz] Umsätze der Bank: " + umsaetze.length() + ", davon vorgemerkt: " + vorgemerkte + ", gebucht im Zeitraum: " + buchungen.size()
      );
      if (vorgemerkte > 0) {
         fortschritt.accept("Vorgemerkte Umsätze: " + vorgemerkte + ". Sie werden übernommen, sobald die Consors Finanz sie gebucht hat");
      }

      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(
            "ConsorsFinanz", kontonummer, saldo, konto.optDouble("availableAmount", saldo), 0.0, von, bis, ""
         )
      );
      auszug.addAll(StatementWorker.sortBankArrayList(Umsatzdaten.alsTabelle(buchungen), false, ""));
      return auszug;
   }
}
