/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Abruf der Ikea Family Visa, Aufbau wie bei den übernommenen Instituten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.ikeafamilyvisa;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.ikeafamilyvisa.InstitutOptions;
import de.derrichter.finance.websync.institute.ikeafamilyvisa.WebAuth;
import de.derrichter.finance.websync.institute.ikeafamilyvisa.WebPull;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.BrowserAbruf;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.util.ArrayList;
import org.openqa.selenium.WebDriver;

public class Collector extends BrowserAbruf<ArrayList<Object>> {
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
      return SysUtils.hasRightKontoType(konto) && InstitutOptions.BLZ.equals(konto.getBLZ());
   }

   @Override
   protected WebDriver starteBrowser() throws Exception {
      return BrowserFactory.start(new BrowserOptions());
   }

   @Override
   protected void anmelden(WebDriver browser, Konto konto, ProgressMonitor monitor) throws Exception {
      Auth.ohnePasswort(konto);
      WebAuth.anmelden(browser, konto.getKundennummer());
   }

   @Override
   protected ArrayList<Object> lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      String von = DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME);
      return WebPull.getTransData(browser, konto.getKontonummer(), von, mitUmsaetzen);
   }

   @Override
   protected void importiere(ArrayList<Object> auszug, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception {
      DataWorker.syncDataAndAccount(auszug, konto, monitor, mitSaldo, mitUmsaetzen, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
   }

   @Override
   protected void abmelden(WebDriver browser) throws Exception {
      WebAuth.abmelden(browser);
   }
}
