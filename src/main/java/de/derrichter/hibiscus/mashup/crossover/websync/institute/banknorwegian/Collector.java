/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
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
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.interact.VorgemerkteUmsaetze;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.openqa.selenium.WebDriver;

public class Collector extends KontoSyncHandler {
   private static final String BILDSCHIRMFOTO = "Erstelle einen Screenshot bei einem Websync-Fehler";
   private static final String SUPPORT_PAKET = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   private static final String ABBRUCH = "OperationCanceled";

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> result = super.insertProperties(konto);
      result.add(0, BILDSCHIRMFOTO + " (true/false)");
      result.add(1, SUPPORT_PAKET + " (true/false)");
      return result;
   }

   @Override
   public String getShortName() {
      return InstitutOptions.SHORT_NAME;
   }

   @Override
   public String getLongName() {
      return InstitutOptions.LONG_NAME;
   }

   public String getLogoPath() {
      return InstitutOptions.LOGO_PATH;
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return SysUtils.hasRightKontoType(konto)
         && (InstitutOptions.BLZ.equals(konto.getBLZ()) || InstitutOptions.BIC.equalsIgnoreCase(konto.getBic()));
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      WebDriver browser = null;
      Exception fehler = null;
      try {
         monitor.setPercentComplete(3);
         browser = BrowserFactory.start(new BrowserOptions());
         WebPull.Auszug auszug = rufeAb(browser, konto, monitor, ctx_umsatz);
         monitor.setPercentComplete(60);
         melde(monitor, "Kontoauszug erfolgreich. Importiere Daten ...");
         if (ctx_umsatz) {
            VorgemerkteUmsaetze.entferne(konto);
         }
         DataWorker.syncDataAndAccount(auszug.zeilen(), konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), InstitutOptions.INSTITUT_CHARACTERISTICS);
         if (ctx_umsatz) {
            VorgemerkteUmsaetze.speichere(konto, auszug.vorgemerkte());
         }
      } catch (Exception error) { // NOPMD - jeder Fehler beendet den Abruf mit seiner Meldung
         fehler = error;
         Logger.error(this.getShortName() + "-Collector verursachte einen Fehler", error);
         throw new ApplicationException(error.getMessage(), error);
      } finally {
         erstelleSupportPaket(browser, konto, monitor, fehler); // braucht die letzte Seite noch
         beende(browser);
         SysUtils.clearSupportPassCache();
         monitor.setPercentComplete(100);
      }
   }

   private WebPull.Auszug rufeAb(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      boolean angemeldet = false;
      try {
         Auth.seleniumLogin(
            konto, monitor, browser, this.getShortName(), this.getLogoPath(), InstitutOptions.LOGIN_URL, WebAuth.class, "", InstitutOptions.MIN_PASS_LENGTH,
            InstitutOptions.MAX_PASS_LENGTH
         );
         angemeldet = true;
         melde(monitor, this.getShortName() + "-Login war erfolgreich");
         monitor.setPercentComplete(30);
         melde(monitor, "Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
         return WebPull.getTransData(
            browser, konto.getAccountType() == KontoType.KREDITKARTE.getValue(), konto.getKontonummer(), konto.getIban(),
            DataWorker.getSimpleFromDate(konto, monitor, mitUmsaetzen, InstitutOptions.MAX_DATASYNC_TIME),
            LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), mitUmsaetzen && VorgemerkteUmsaetze.isErwuenscht()
         );
      } catch (Exception error) { // NOPMD - vor der Abmeldung, solange die Seite mit dem Fehler noch offen ist
         erstelleBildschirmfoto(browser, konto, monitor, error);
         if (!String.valueOf(error.getMessage()).contains(ABBRUCH)) { // nach „Abbrechen“ ist das Passwort nicht falsch
            setzePasswortZurueck(konto, monitor);
         }
         throw error;
      } finally {
         if (angemeldet) {
            meldeAb(browser, monitor);
         }
      }
   }

   private static void melde(ProgressMonitor monitor, String text) {
      Logger.info(text);
      monitor.log(text);
   }

   private void setzePasswortZurueck(Konto konto, ProgressMonitor monitor) {
      try {
         Auth.resetPassword(konto, monitor, this.getShortName(), konto.getKundennummer());
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Passwort-Reset fehlerhaft", error);
         monitor.log("Warnung: Passwort-Reset fehlerhaft: " + error.getMessage());
      }
   }

   private void meldeAb(WebDriver browser, ProgressMonitor monitor) {
      monitor.log("Web-Logout der aktuellen Online-Sitzung ...");
      try {
         WebAuth.logoutWithSelenium(browser, null);
         monitor.log(this.getShortName() + "-Logout war erfolgreich");
      } catch (Exception error) { // NOPMD - die Umsätze sind schon gelesen
         Logger.error("Logout fehlerhaft", error);
         monitor.log("Warnung: " + error.getMessage());
      }
   }

   private void erstelleBildschirmfoto(WebDriver browser, Konto konto, ProgressMonitor monitor, Exception fehler) {
      try {
         if ("true".equals(konto.getMeta(BILDSCHIRMFOTO, "false")) && !String.valueOf(fehler.getMessage()).contains(ABBRUCH)) {
            SeleniumUtils.takeErrorScreenshotOnDesktop(
               browser, this.getLogoPath(), this.getShortName(), "HibiscusMashup-Fehler_" + this.getShortName() + "-Sync_" + System.currentTimeMillis()
            );
         }
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Screenshot erstellen fehlerhaft", error);
         monitor.log("Warnung: Screenshot erstellen fehlerhaft: " + error.getMessage());
      }
   }

   private void erstelleSupportPaket(WebDriver browser, Konto konto, ProgressMonitor monitor, Exception fehler) {
      try {
         if (fehler != null && "true".equals(konto.getMeta(SUPPORT_PAKET, "false")) && !String.valueOf(fehler.getMessage()).contains(ABBRUCH)) {
            SysUtils.createSupportPack(browser, monitor, true, fehler, this.getLogoPath(), this.getShortName());
         }
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Support-Paket erstellen fehlerhaft", error);
         monitor.log("Warnung: Support-Paket erstellen fehlerhaft: " + error.getMessage());
      }
   }

   private static void beende(WebDriver browser) {
      try {
         if (browser != null) {
            SeleniumUtils.quitBrowserDriver(browser);
         }
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Browser beenden fehlerhaft", error);
      }
   }
}
