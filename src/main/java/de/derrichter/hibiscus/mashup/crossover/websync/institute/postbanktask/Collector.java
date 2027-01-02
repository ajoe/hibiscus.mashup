/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.postbanktask;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.postbanktask.InstitutOptions;
import de.derrichter.finance.websync.institute.postbanktask.WebAuth;
import de.derrichter.finance.websync.institute.postbanktask.WebPull;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.BrowserAbruf;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.util.ArrayList;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.WebDriver;

// Fork 1.0.28: auf den gemeinsamen Ablauf BrowserAbruf umgestellt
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
      return SysUtils.hasRightKontoType(konto)
         && konto.getUnterkonto().length() == 16
         && !StringUtils.isNumeric(konto.getKundennummer())
         && InstitutOptions.BLZ.contains(konto.getBLZ());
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
   protected ArrayList<Object> lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      String von = DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME_KREDITKARTE);
      return WebPull.getTransData(browser, konto.getUnterkonto(), von, mitUmsaetzen);
   }

   @Override
   protected void importiere(ArrayList<Object> auszug, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception {
      DataWorker.syncDataAndAccount(auszug, konto, monitor, mitSaldo, mitUmsaetzen, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
   }

   @Override
   protected void abmelden(WebDriver browser) throws Exception {
      WebAuth.logoutWithSelenium(browser, null);
   }
}
