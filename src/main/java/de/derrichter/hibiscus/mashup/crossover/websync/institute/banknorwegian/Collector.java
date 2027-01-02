/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.24): Abruf der Bank Norwegian (Kreditkarte und Sparkonto), Aufbau wie bei den übernommenen Instituten.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.banknorwegian;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.banknorwegian.InstitutOptions;
import de.derrichter.finance.websync.institute.banknorwegian.WebAuth;
import de.derrichter.finance.websync.institute.banknorwegian.WebPull;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.BrowserAbruf;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.VorgemerkteUmsaetze;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import org.openqa.selenium.WebDriver;

public class Collector extends BrowserAbruf<WebPull.Auszug> {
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
      return SysUtils.hasRightKontoType(konto)
         && (InstitutOptions.BLZ.equals(konto.getBLZ()) || InstitutOptions.BIC.equalsIgnoreCase(konto.getBic()));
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
   protected WebPull.Auszug lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      return WebPull.getTransData(
         browser, konto.getAccountType() == KontoType.KREDITKARTE.getValue(), konto.getKontonummer(), konto.getIban(),
         DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME),
         LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), mitUmsaetzen && VorgemerkteUmsaetze.isErwuenscht()
      );
   }

   @Override
   protected void importiere(WebPull.Auszug auszug, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception {
      if (mitUmsaetzen) {
         VorgemerkteUmsaetze.entferne(konto);
      }
      DataWorker.syncDataAndAccount(auszug.zeilen(), konto, monitor, mitSaldo, mitUmsaetzen, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
      if (mitUmsaetzen) {
         VorgemerkteUmsaetze.speichere(konto, auszug.vorgemerkte());
      }
   }

   @Override
   protected void abmelden(WebDriver browser) throws Exception {
      WebAuth.logoutWithSelenium(browser, null);
   }
}
