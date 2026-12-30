/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Abruf der Bausparkasse Schwäbisch Hall. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.schwaebischhall;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.schwaebischhall.InstitutOptions;
import de.derrichter.finance.websync.institute.schwaebischhall.WebAuth;
import de.derrichter.finance.websync.institute.schwaebischhall.WebPull;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.websync.AbrufRunde;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import org.openqa.selenium.WebDriver;

public class Collector extends KontoSyncHandler {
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
      if (konto == null || !InstitutOptions.BLZ.equals(konto.getBLZ())) {
         return false;
      }
      // Bausparkonten und Darlehen kennt SysUtils.hasRightKontoType nicht; Offline-Konten bleiben ausgenommen
      KontoType art = KontoType.find(konto.getAccountType());
      return SysUtils.hasRightKontoType(konto) || !konto.hasFlag(Konto.FLAG_OFFLINE) && (art == KontoType.BAUSPAR || art == KontoType.DARLEHEN);
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      try {
         AbrufRunde runde = AbrufRunde.aktuelle();
         if (!runde.istOffen(konto)) {
            String fehler = runde.fehlerVon(konto);
            if (fehler != null) {
               throw new ApplicationException(fehler);
            }
            Logger.info("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
            monitor.log("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
            return;
         }
         monitor.setPercentComplete(3);
         List<Konto> konten = offeneKonten(konto, runde);
         Map<Konto, ArrayList<Object>> auszuege = hole(konto, konten, runde, monitor);
         for (Konto k : konten) {
            ArrayList<Object> auszug = auszuege.get(k);
            if (auszug == null) {
               continue; // Fehler dieses Kontos steht in der Runde, siehe imBrowser
            }
            try {
               monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");
               DataWorker.syncDataAndAccount(auszug, k, monitor, runde.mitSaldo(k), runde.mitUmsatz(k), this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
               runde.erledigt(k);
            } catch (Exception fehler) { // NOPMD - ein Konto darf die übrigen nicht verhindern
               Logger.error(this.getShortName() + ": Import fehlgeschlagen", fehler);
               runde.fehlgeschlagen(k, String.valueOf(fehler.getMessage()));
            }
         }
         String eigenerFehler = runde.fehlerVon(konto);
         if (eigenerFehler != null) {
            throw new ApplicationException(eigenerFehler);
         }
      } catch (Exception fehler) { // NOPMD - DataWorker und WebPull melden jeden Fehler als Exception
         Logger.error(this.getShortName() + ": Abruf fehlgeschlagen", fehler);
         throw new ApplicationException(fehler.getMessage(), fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   /** Das Konto dieses Abrufs zuerst, dahinter alle anderen offenen Bausparkonten mit derselben Anmeldekennung: eine Anmeldung für alle. */
   private List<Konto> offeneKonten(Konto konto, AbrufRunde runde) throws Exception {
      List<Konto> konten = new ArrayList<>(List.of(konto));
      DBIterator<Konto> liste = Settings.getDBService().createList(Konto.class);
      while (liste.hasNext()) {
         Konto andere = liste.next();
         if (!andere.getID().equals(konto.getID()) && Objects.equals(konto.getKundennummer(), andere.getKundennummer()) && isSupported(andere) && runde.istOffen(andere)) {
            konten.add(andere);
         }
      }
      return konten;
   }

   private Map<Konto, ArrayList<Object>> hole(Konto konto, List<Konto> konten, AbrufRunde runde, ProgressMonitor monitor) throws Exception {
      if (WebAuth.istBrauchbar(konto.getKundennummer(), konto.getKontonummer())) {
         Map<Konto, ArrayList<Object>> auszuege = imBrowser(konto, konten, runde, monitor, false);
         if (auszuege != null) {
            return auszuege;
         }
         monitor.log("Die Anmeldung im Hintergrund war nicht möglich, bitte melden Sie sich im Browserfenster an ...");
      } else {
         monitor.log("Für den Abruf im Hintergrund tragen Sie im Konto als Kundenkennung Ihre E-Mail-Adresse oder Online-Kundennummer von MEIN KONTO ein");
      }
      return imBrowser(konto, konten, runde, monitor, true);
   }

   /** @return {@code null}, wenn die Anmeldung im Hintergrund an einer unbekannten Seite endet */
   private Map<Konto, ArrayList<Object>> imBrowser(Konto konto, List<Konto> konten, AbrufRunde runde, ProgressMonitor monitor, boolean sichtbar) throws Exception {
      WebDriver browser = BrowserFactory.start(new BrowserOptions().headless(!sichtbar));
      boolean angemeldet = false;
      try {
         if (sichtbar) {
            WebAuth.anmelden(browser);
         } else {
            Auth.seleniumLogin(
               konto, monitor, browser, this.getShortName(), InstitutOptions.LOGO_PATH, InstitutOptions.LOGIN_URL, WebAuth.class, "",
               InstitutOptions.MIN_PASS_LENGTH, InstitutOptions.MAX_PASS_LENGTH
            );
            if (!WebAuth.istAngemeldet(browser)) {
               return null; // NOPMD - eine leere Liste hieße: keine Umsätze
            }
         }
         angemeldet = true;
         monitor.setPercentComplete(15);
         monitor.log("Anmeldung erkannt. Lese Kontostand und Umsätze ...");
         Map<Konto, ArrayList<Object>> auszuege = new LinkedHashMap<>();
         for (Konto k : konten) {
            try {
               auszuege.put(k, WebPull.getTransData(browser, k.getKontonummer(), k.getUnterkonto(), von(k, monitor, runde.mitUmsatz(k))));
            } catch (Exception fehler) { // NOPMD - ein Konto darf die übrigen nicht verhindern
               Fehlerstelle.halteFest(k, this.getShortName());
               Logger.error(this.getShortName() + ": Kontoauszug fehlgeschlagen", fehler);
               runde.fehlgeschlagen(k, String.valueOf(fehler.getMessage()));
            }
         }
         return auszuege;
      } catch (Exception fehler) { // NOPMD - für den Diagnose-Bericht, vor der Abmeldung
         Fehlerstelle.halteFest(konto, this.getShortName());
         if (String.valueOf(fehler.getMessage()).contains(WebAuth.ABGELEHNT)) {
            Auth.resetPassword(konto, monitor, this.getShortName(), konto.getKundennummer());
         }
         throw fehler;
      } finally {
         if (angemeldet) {
            meldeAb(browser, monitor);
         }
         BrowserFactory.quit(browser);
      }
   }

   /** Beim ersten Abruf alles, danach bis zwei Wochen vor dem letzten Abruf */
   private static LocalDate von(Konto konto, ProgressMonitor monitor, boolean umsaetze) throws Exception {
      String von = DataWorker.getSimpleFromDate(konto, monitor, umsaetze, InstitutOptions.MAX_DATASYNC_TIME);
      return umsaetze && DataWorker.isToDoFullSync(konto) ? null : LocalDate.parse(von, DateTimeFormatter.ofPattern("dd.MM.yyyy"));
   }

   private void meldeAb(WebDriver browser, ProgressMonitor monitor) {
      try {
         WebAuth.abmelden(browser);
         monitor.log(this.getShortName() + ": abgemeldet");
      } catch (Exception fehler) { // NOPMD - eine misslungene Abmeldung darf die gelesenen Umsätze nicht verwerfen
         Logger.error(this.getShortName() + ": Abmeldung fehlgeschlagen", fehler);
         monitor.log("Warnung: " + this.getShortName() + ": Abmeldung nicht bestätigt");
      }
   }
}
