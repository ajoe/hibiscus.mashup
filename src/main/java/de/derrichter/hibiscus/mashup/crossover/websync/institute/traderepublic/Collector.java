/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): Abruf von Trade Republic (Konto und Depot). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.traderepublic;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.traderepublic.Exportzeile;
import de.derrichter.finance.websync.institute.traderepublic.InstitutOptions;
import de.derrichter.finance.websync.institute.traderepublic.WebAuth;
import de.derrichter.finance.websync.institute.traderepublic.WebPull;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.finance.websync.utils.Wertpapiere;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.websync.AbrufRunde;
import de.derrichter.hibiscus.mashup.crossover.websync.DepotMelder;
import de.derrichter.hibiscus.mashup.crossover.websync.GemeinsameAnmeldung;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.openqa.selenium.WebDriver;

/** Konto und Depot, auch die eines Gemeinschaftskontos, gehören zu einer Anmeldung und werden zusammen abgerufen, damit der Nutzer sie nur einmal freigeben muss. */
public class Collector extends KontoSyncHandler {
   /** Der zweite Teil eines Abrufs: was nach dem Schließen des Browsers in Hibiscus zu speichern ist. */
   @FunctionalInterface
   private interface Import {
      void speichere() throws Exception;
   }

   @Override
   public String getShortName() {
      return InstitutOptions.SHORT_NAME;
   }

   @Override
   public String getLongName() {
      return InstitutOptions.LONG_NAME;
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return konto != null && InstitutOptions.BLZ.equals(konto.getBLZ())
         && (SysUtils.hasRightKontoType(konto) || istDepot(konto) && !konto.hasFlag(Konto.FLAG_DISABLED) && !konto.hasFlag(Konto.FLAG_OFFLINE));
   }

   private static boolean istDepot(Konto konto) throws RemoteException {
      return KontoType.find(konto.getAccountType()) == KontoType.WERTPAPIERDEPOT;
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      AbrufRunde runde = AbrufRunde.aktuelle();
      try {
         if (GemeinsameAnmeldung.istErledigt(konto, runde, monitor)) {
            return;
         }
         monitor.setPercentComplete(3);
         Map<Konto, Import> importe = hole(GemeinsameAnmeldung.offeneKonten(konto, runde, this), runde, monitor);
         monitor.setPercentComplete(60);
         monitor.log("Abruf erfolgreich. Importiere Daten ...");
         for (Map.Entry<Konto, Import> eintrag : importe.entrySet()) {
            GemeinsameAnmeldung.fuerKonto(eintrag.getKey(), runde, this.getShortName() + ": Import fehlgeschlagen", () -> {
               eintrag.getValue().speichere();
               runde.erledigt(eintrag.getKey());
            });
         }
         GemeinsameAnmeldung.pruefe(konto, runde);
      } catch (Exception fehler) { // NOPMD - jeder Fehler beendet den Abruf mit seiner Meldung
         Logger.error(this.getShortName() + ": Abruf fehlgeschlagen", fehler);
         throw new ApplicationException(fehler.getMessage(), fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   /** Immer im sichtbaren Fenster: Einem unsichtbaren Browser liefert Trade Republic die Anmeldeseite nicht aus. */
   private Map<Konto, Import> hole(List<Konto> konten, AbrufRunde runde, ProgressMonitor monitor) throws Exception {
      Konto erstes = konten.get(0);
      WebDriver browser = BrowserFactory.start(new BrowserOptions().headless(false));
      boolean angemeldet = false;
      try {
         Auth.seleniumLogin(
            erstes, monitor, browser, this.getShortName(), InstitutOptions.LOGO_PATH, InstitutOptions.LOGIN_URL, WebAuth.class, "",
            InstitutOptions.MIN_PASS_LENGTH, InstitutOptions.MAX_PASS_LENGTH
         );
         angemeldet = true;
         monitor.setPercentComplete(30);
         monitor.log("Anmeldung war erfolgreich. Lese Umsätze und Bestände ...");
         return lies(new WebPull(browser), konten, runde, monitor);
      } catch (Exception fehler) { // NOPMD - für den Diagnose-Bericht, solange die Seite noch offen ist
         Fehlerstelle.halteFest(erstes, this.getShortName());
         if (String.valueOf(fehler.getMessage()).contains(WebAuth.ABGELEHNT)) {
            Auth.resetPassword(erstes, monitor, this.getShortName(), erstes.getKundennummer());
         }
         throw fehler;
      } finally {
         if (angemeldet) {
            meldeAb(browser, monitor);
         }
         BrowserFactory.quit(browser);
      }
   }

   private Map<Konto, Import> lies(WebPull bank, List<Konto> konten, AbrufRunde runde, ProgressMonitor monitor) throws Exception {
      Map<Konto, LocalDate> beginn = new LinkedHashMap<>();
      for (Konto konto : konten) {
         String von = DataWorker.getSimpleFromDate(konto, monitor, runde.mitUmsatz(konto), InstitutOptions.MAX_DATASYNC_TIME);
         beginn.put(konto, runde.mitUmsatz(konto) ? LocalDate.parse(von, Umsatztabelle.DATUM) : LocalDate.now());
      }
      LocalDate ab = beginn.values().stream().min(LocalDate::compareTo).orElseThrow();

      Map<Konto, Import> importe = new LinkedHashMap<>();
      for (Konto konto : konten) {
         GemeinsameAnmeldung.fuerKonto(konto, runde, this.getShortName() + ": Abruf fehlgeschlagen", () -> {
            try {
               String kennung = bank.oeffne(konto.getKontonummer());
               List<Exportzeile> eigene = runde.mitUmsatz(konto) ? bank.umsaetze(kennung, ab) : List.of();
               importe.put(
                  konto, istDepot(konto) ? depot(bank, konto, eigene, beginn.get(konto), runde, monitor) : giro(bank, konto, eigene, beginn.get(konto), runde, monitor)
               );
            } catch (Exception fehler) { // NOPMD - für den Diagnose-Bericht, solange die Seite noch offen ist
               Fehlerstelle.halteFest(konto, this.getShortName());
               throw fehler;
            }
         });
      }
      return importe;
   }

   private Import giro(WebPull bank, Konto konto, List<Exportzeile> zeilen, LocalDate von, AbrufRunde runde, ProgressMonitor monitor) throws Exception {
      ArrayList<Object> auszug = bank.konto(zeilen, konto.getKontonummer(), von);
      return () -> DataWorker.syncDataAndAccount(
         auszug, konto, monitor, runde.mitSaldo(konto), runde.mitUmsatz(konto), this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS
      );
   }

   private static Import depot(WebPull bank, Konto konto, List<Exportzeile> zeilen, LocalDate von, AbrufRunde runde, ProgressMonitor monitor) throws Exception {
      List<Wertpapiere.Auftrag> auftraege = bank.auftraege(zeilen, von);
      List<Wertpapiere.Position> positionen = bank.bestand(konto.getKontonummer());
      long geschaetzt = positionen.stream().filter(Wertpapiere.Position::geschaetzt).count();
      if (geschaetzt > 0L) {
         monitor.log("Für " + geschaetzt + " Position(en) nennt Trade Republic keinen aktuellen Kurs. Sie sind mit dem durchschnittlichen Kaufkurs bewertet");
      }
      return () -> {
         if (DepotMelder.istInstalliert()) {
            DepotMelder.melde(konto, auftraege, positionen);
            monitor.log("Depot: " + positionen.size() + " Positionen und " + auftraege.size() + " Aufträge an den Depot-Viewer übergeben");
         } else {
            monitor.log("Für die einzelnen Wertpapiere installieren Sie bitte das Plugin hibiscus.depotviewer. Ohne dieses Plugin wird nur der Gesamtwert gespeichert");
         }
         if (runde.mitSaldo(konto)) {
            konto.setSaldo(Wertpapiere.summe(positionen).doubleValue());
            konto.store();
            Application.getMessagingFactory().sendMessage(new SaldoMessage(konto));
         }
      };
   }

   private void meldeAb(WebDriver browser, ProgressMonitor monitor) {
      try {
         WebAuth.abmelden(browser);
         monitor.log(this.getShortName() + ": abgemeldet");
      } catch (RuntimeException fehler) { // NOPMD - eine misslungene Abmeldung darf die gelesenen Daten nicht verwerfen
         Logger.error(this.getShortName() + ": Abmeldung fehlgeschlagen", fehler);
         monitor.log("Warnung: " + this.getShortName() + ": Abmeldung nicht bestätigt");
      }
   }
}
