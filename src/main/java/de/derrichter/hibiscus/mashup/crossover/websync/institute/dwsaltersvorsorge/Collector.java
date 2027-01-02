/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Abruf des Altersvorsorgedepots der DWS. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.dwsaltersvorsorge;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.dwsaltersvorsorge.InstitutOptions;
import de.derrichter.finance.websync.institute.dwsaltersvorsorge.WebAuth;
import de.derrichter.finance.websync.institute.dwsaltersvorsorge.WebPull;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.BrowserAbruf;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.websync.DepotMelder;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import org.openqa.selenium.WebDriver;

public class Collector extends BrowserAbruf<WebPull.Depot> {
   @Override
   public String getShortName() {
      return InstitutOptions.SHORT_NAME;
   }

   @Override
   public String getLongName() {
      return InstitutOptions.LONG_NAME;
   }

   @Override
   public String getLogoPath() {
      return InstitutOptions.LOGO_PATH;
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      if (konto == null || !InstitutOptions.BLZ.equals(konto.getBLZ()) || konto.hasFlag(Konto.FLAG_DISABLED) || konto.hasFlag(Konto.FLAG_OFFLINE)) {
         return false;
      }
      KontoType art = KontoType.find(konto.getAccountType());
      return art == KontoType.WERTPAPIERDEPOT || art == KontoType.FONDSDEPOT;
   }

   @Override
   protected WebDriver starteBrowser() throws Exception {
      return BrowserFactory.start(new BrowserOptions());
   }

   @Override
   protected void anmelden(WebDriver browser, Konto konto, ProgressMonitor monitor) throws Exception {
      Auth.seleniumLogin(
         konto, monitor, browser, this.getShortName(), this.getLogoPath(), InstitutOptions.LOGIN_URL, WebAuth.class, "", InstitutOptions.MIN_PASS_LENGTH,
         InstitutOptions.MAX_PASS_LENGTH
      );
   }

   @Override
   protected WebPull.Depot lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      String von = DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME);
      return WebPull.lese(browser, konto.getKontonummer(), mitUmsaetzen ? LocalDate.parse(von, Umsatztabelle.DATUM) : LocalDate.now(), mitUmsaetzen);
   }

   @Override
   protected void importiere(WebPull.Depot depot, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception {
      if (DepotMelder.istInstalliert()) {
         DepotMelder.melde(konto, depot.auftraege(), depot.positionen());
         monitor.log("Depot: " + depot.positionen().size() + " Positionen und " + depot.auftraege().size() + " Aufträge an den Depot-Viewer übergeben");
      } else {
         monitor.log("Für die einzelnen Fonds installieren Sie bitte das Plugin hibiscus.depotviewer. Ohne dieses Plugin wird nur der Gesamtwert gespeichert");
      }
      if (!depot.unbekannt().isEmpty()) {
         monitor.log("Warnung: Nicht übernommen, weil Kauf oder Verkauf unklar ist: " + String.join(", ", depot.unbekannt()) + ". Bitte melden Sie diese Bezeichnungen auf GitHub");
      }
      if (mitSaldo) {
         konto.setSaldo(depot.wert().doubleValue());
         konto.store();
         Application.getMessagingFactory().sendMessage(new SaldoMessage(konto));
      }
   }

   @Override
   protected void abmelden(WebDriver browser) throws Exception {
      WebAuth.abmelden(browser);
   }
}
