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
package de.derrichter.finance.websync.institute.ikanobank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.WebDriver;

public class WebPull {
   // Fork 1.0.24: Kontostand und Umsätze auf den neuen Seiten im Browser statt mit HtmlUnit (Issue #40)
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kundenummer,
      String kontonummer,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      Umsatzseite seite = new Umsatzseite(new Portalseite(seleniumWebDriver), WebProgressMonitor::log);
      double saldo = seite.kontostand().doubleValue();
      seite.oeffne();
      List<Umsatzseite.Buchung> buchungen = seite.umsaetze(
         LocalDate.parse(fromDateSimple, Umsatzseite.DATUM), LocalDate.parse(toDateSimple, Umsatzseite.DATUM)
      );

      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader("IkanoBank", kontonummer, saldo, saldo, 0.0, fromDateSimple, toDateSimple, "")
      );
      auszug.addAll(StatementWorker.sortBankArrayList(Umsatzseite.alsTabelle(buchungen, kundenummer, kontonummer), false, ""));
      return auszug;
   }
}
