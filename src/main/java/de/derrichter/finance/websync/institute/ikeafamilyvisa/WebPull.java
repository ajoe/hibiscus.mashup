/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Abruf von Kontostand und Umsätzen der Ikea Family Visa. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.utils.ExcelTextUtils;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.willuhn.logging.Logger;
import java.io.File;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.openqa.selenium.WebDriver;

public final class WebPull {
   private WebPull() {
   }

   /** @return Kopf und Umsätze bis heute für {@code DataWorker}; ohne {@code mitUmsaetzen} nur der Kontostand */
   public static ArrayList<Object> getTransData(WebDriver browser, String kontonummer, String von, boolean mitUmsaetzen) throws Exception {
      return auszug(
         Kartenportal.der(browser), kontonummer, von, LocalDate.now().format(Umsatztabelle.DATUM), mitUmsaetzen, () -> FileSysUtils.lastFileModified(BrowserFactory.downloadDir())
      );
   }

   static ArrayList<Object> auszug(
      Kartenportal portal, String kontonummer, String von, String bis, boolean mitUmsaetzen, Supplier<File> neuesteDatei
   ) throws Exception {
      portal.waehleKarte(kontonummer);
      Kartenportal.Stand stand = portal.stand();
      BigDecimal saldo = Umsatztabelle.kartensaldo(stand.benutzt(), stand.verfuegbar(), stand.kreditrahmen(), stand.reserviert());
      List<Umsatztabelle.Buchung> buchungen = mitUmsaetzen
         ? umsaetze(portal, LocalDate.parse(von, Umsatztabelle.DATUM), LocalDate.parse(bis, Umsatztabelle.DATUM), neuesteDatei)
         : List.of();
      return Umsatztabelle.auszug(InstitutOptions.SHORT_NAME, kontonummer, saldo, stand.verfuegbar(), von, bis, buchungen);
   }

   private static List<Umsatztabelle.Buchung> umsaetze(Kartenportal portal, LocalDate von, LocalDate bis, Supplier<File> neuesteDatei) throws Exception {
      Optional<File> datei = portal.ladeExcel(von, bis, neuesteDatei);
      if (datei.isEmpty()) {
         Logger.info(InstitutOptions.LOGIDENT + "Laut Seite gibt es im Zeitraum keine Umsätze");
         return List.of();
      }
      try {
         List<Umsatztabelle.Buchung> alle = Umsatzdatei.lies(ExcelTextUtils.getSheetAsMatrix(datei.get()));
         List<Umsatztabelle.Buchung> auswahl = Umsatztabelle.zeitraum(alle, von, bis);
         Logger.info(
            InstitutOptions.LOGIDENT + "Umsätze in der Excel-Datei: " + alle.size() + ", davon im Zeitraum: " + auswahl.size()
               + (auswahl.isEmpty() ? "" : ", ältester vom " + auswahl.get(auswahl.size() - 1).datum())
         );
         return auswahl;
      } finally {
         FileSysUtils.forceDeleteTarget(datei.get());
      }
   }
}
