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
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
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
         monitor.setPercentComplete(3);
         ArrayList<Object> auszug = hole(konto, monitor, ctx_umsatz);
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");
         DataWorker.syncDataAndAccount(auszug, konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
      } catch (Exception fehler) { // NOPMD - DataWorker und WebPull melden jeden Fehler als Exception
         Logger.error(this.getShortName() + ": Abruf fehlgeschlagen", fehler);
         throw new ApplicationException(fehler.getMessage(), fehler);
      } finally {
         monitor.setPercentComplete(100);
      }
   }

   private ArrayList<Object> hole(Konto konto, ProgressMonitor monitor, boolean umsaetze) throws Exception {
      // Beim ersten Abruf alles, danach bis zwei Wochen vor dem letzten Abruf
      String von = DataWorker.getSimpleFromDate(konto, monitor, umsaetze, InstitutOptions.MAX_DATASYNC_TIME);
      LocalDate ab = umsaetze && DataWorker.isToDoFullSync(konto) ? null : LocalDate.parse(von, DateTimeFormatter.ofPattern("dd.MM.yyyy"));

      if (WebAuth.istBrauchbar(konto.getKundennummer(), konto.getKontonummer())) {
         ArrayList<Object> auszug = imBrowser(konto, monitor, ab, false);
         if (auszug != null) {
            return auszug;
         }
         monitor.log("Die Anmeldung im Hintergrund war nicht möglich, bitte melden Sie sich im Browserfenster an ...");
      } else {
         monitor.log("Für den Abruf im Hintergrund tragen Sie im Konto als Kundenkennung Ihre E-Mail-Adresse oder Online-Kundennummer von MEIN KONTO ein");
      }
      return imBrowser(konto, monitor, ab, true);
   }

   /** @return {@code null}, wenn die Anmeldung im Hintergrund an einer unbekannten Seite endet */
   private ArrayList<Object> imBrowser(Konto konto, ProgressMonitor monitor, LocalDate ab, boolean sichtbar) throws Exception {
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
         return WebPull.getTransData(browser, konto.getKontonummer(), konto.getUnterkonto(), ab);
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
