/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.22): Saldo und Umsätze der C24 Bank.
 * Nach dem C24-Plugin von cinatic (https://github.com/cinatic/SyncusGnampfusCehTwentyFortus), mit Erlaubnis vom 27.12.2026.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.willuhn.logging.Logger;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.openqa.selenium.WebDriver;

public class WebPull {
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");

   /**
    * @param von ältester Tag, bis zu dem Umsätze nachgeladen werden, oder {@code null} für alle
    * @return Kontoauszug im Aufbau von {@link StatementWorker#createBankArrayListHeader}
    */
   public static ArrayList<Object> getTransData(WebDriver browser, String kontonummer, String iban, LocalDate von) throws Exception {
      LocalDate heute = LocalDate.now();
      Kontoseite seite = new Kontoseite(browser);
      seite.oeffne(kontonummer, iban);
      double saldo = seite.saldo();
      List<Kontoseite.Buchung> buchungen = seite.umsaetze(saldo, von, heute);
      Logger.info("[WebSync:C24] [getTransData] Umsätze gelesen: " + buchungen.size());

      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(
            InstitutOptions.SHORT_NAME, kontonummer, saldo, saldo, 0.0, von == null ? "" : DATUM.format(von), DATUM.format(heute), ""
         )
      );
      auszug.addAll(StatementWorker.sortBankArrayList(Kontoseite.alsTabelle(buchungen), false, ""));
      return auszug;
   }
}
