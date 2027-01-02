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
package de.derrichter.finance.websync.institute.leaseplanbank;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import org.openqa.selenium.WebDriver;

public class WebPull {
   // Fork 1.0.19: Saldo und Umsätze von sparen.ayvensbank.de statt aus der PDF-Datei der abgeschalteten Seiten (Issue #33)
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String unterkonto,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      NeuesPortal portal = new NeuesPortal(seleniumWebDriver, NeuesPortal.BASIS, WebProgressMonitor::log);
      double amount = portal.saldo(kontonummer);
      LocalDate von = LocalDate.parse(fromDateSimple, DateTimeFormatter.ofPattern("dd.MM.yyyy"));
      ArrayList transactionDataList = new ArrayList<>(portal.umsaetze(von, kontonummer));
      ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, false, "");
      ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
         "LeasePlanBank", kontonummer, amount, amount, 0.0, fromDateSimple, toDateSimple, ""
      );
      sortetBankArrayListAndData.addAll(sortetTransactionDataList);
      return sortetBankArrayListAndData;
   }
}
