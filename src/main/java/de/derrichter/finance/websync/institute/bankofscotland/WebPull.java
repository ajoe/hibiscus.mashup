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
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.ExcelTextUtils;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.io.File;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.WebDriver;

public class WebPull {
   // Fork 1.0.20: Kontostand und Umsätze im neuen Banking (Issue #38), die bisherigen Seiten gibt es nicht mehr
   public static ArrayList getTransData(
      WebDriver seleniumWebDriver,
      String kontonummer,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      Umsatzseite seite = new Umsatzseite(seleniumWebDriver, NeueAnmeldung.BASIS);
      seite.oeffne();
      int anzahl = seite.anzahl();
      File datei = seite.ladeExcel(() -> FileSysUtils.lastFileModified(BrowserFactory.downloadDir()));
      Logger.debug("[WebSync:BankOfScotland] downloaded file: " + datei.getAbsolutePath());
      FileUtils.copyFileToDirectory(datei, Path.of(SysUtils.SUPPORT_TEMP_PATH).toFile());
      List<Umsatzseite.Buchung> buchungen = Umsatzseite.lies(ExcelTextUtils.getSheetAsText(datei, true));
      FileSysUtils.forceDeleteTarget(datei);

      Logger.info("[WebSync:BankOfScotland] Umsätze laut Seite: " + anzahl + ", in der Excel-Datei: " + buchungen.size());
      if (buchungen.size() < anzahl) {
         WebProgressMonitor.log("Warnung: Die Excel-Datei enthält nur " + buchungen.size() + " von " + anzahl + " Umsätzen, bitte prüfen Sie das Konto");
      }
      // Fork 1.0.22: nach dem Lesen der Umsätze, weil die Bank den Kontostand nicht immer anzeigt (Issue #38)
      double saldo = seite.kontostand(buchungen.size() < anzahl ? null : Umsatzseite.summe(buchungen));

      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader("BankOfScotland", kontonummer, saldo, saldo, 0.0, fromDateSimple, toDateSimple, "")
      );
      auszug.addAll(
         StatementWorker.sortBankArrayList(
            Umsatzseite.alsTabelle(buchungen, LocalDate.parse(fromDateSimple, Umsatzseite.DATUM), LocalDate.parse(toDateSimple, Umsatzseite.DATUM)), false, ""
         )
      );
      return auszug;
   }
}
