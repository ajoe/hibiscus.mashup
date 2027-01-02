/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.25): Gemeinsamer Ablauf der Abrufe mit Browser, bisher in jedem Collector einzeln. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.util.List;
import org.openqa.selenium.WebDriver;

/**
 * Abruf mit Browser: starten, anmelden, lesen, abmelden, importieren, Browser beenden. Bei einem Fehler entstehen auf Wunsch
 * Bildschirmfoto und Support-Paket, und das gespeicherte Passwort wird vergessen (nicht nach „Abbrechen“). Ein Institut liefert nur
 * die Schritte, die von der Bank abhängen.
 *
 * @param <A> was {@link #lese} liefert und {@link #importiere} übernimmt
 */
public abstract class BrowserAbruf<A> extends KontoSyncHandler {
   private static final String BILDSCHIRMFOTO = "Erstelle einen Screenshot bei einem Websync-Fehler";
   private static final String SUPPORT_PAKET = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   private static final String ABBRUCH = "OperationCanceled";

   public abstract String getLogoPath();

   protected abstract WebDriver starteBrowser() throws Exception;

   protected abstract void anmelden(WebDriver browser, Konto konto, ProgressMonitor monitor) throws Exception;

   protected abstract A lese(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception;

   /** Läuft nach der Abmeldung, der Browser ist noch offen. */
   protected abstract void importiere(A auszug, Konto konto, ProgressMonitor monitor, boolean mitSaldo, boolean mitUmsaetzen) throws Exception;

   protected abstract void abmelden(WebDriver browser) throws Exception;

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> result = super.insertProperties(konto);
      result.add(0, BILDSCHIRMFOTO + " (true/false)");
      result.add(1, SUPPORT_PAKET + " (true/false)");
      return result;
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      WebDriver browser = null;
      Exception fehler = null;
      try {
         monitor.setPercentComplete(3);
         browser = starteBrowser();
         A auszug = rufeAb(browser, konto, monitor, ctx_umsatz);
         monitor.setPercentComplete(60);
         melde(monitor, "Kontoauszug erfolgreich. Importiere Daten ...");
         importiere(auszug, konto, monitor, ctx_saldo, ctx_umsatz);
      } catch (Exception error) { // NOPMD - jeder Fehler beendet den Abruf mit seiner Meldung
         fehler = error;
         Logger.error(this.getShortName() + "-Collector verursachte einen Fehler", error);
         throw new ApplicationException(error.getMessage(), error);
      } finally {
         if (fehler != null && !istAbbruch(fehler)) {
            erstelleSupportPaket(browser, konto, monitor, fehler); // braucht die letzte Seite noch
         }
         if (browser != null) {
            beende(browser);
         }
         leereZwischenspeicher();
         monitor.setPercentComplete(100);
      }
   }

   private A rufeAb(WebDriver browser, Konto konto, ProgressMonitor monitor, boolean mitUmsaetzen) throws Exception {
      boolean angemeldet = false;
      try {
         anmelden(browser, konto, monitor);
         angemeldet = true;
         melde(monitor, this.getShortName() + "-Login war erfolgreich");
         monitor.setPercentComplete(30);
         melde(monitor, "Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
         return lese(browser, konto, monitor, mitUmsaetzen);
      } catch (Exception error) { // NOPMD - vor der Abmeldung, solange die Seite mit dem Fehler noch offen ist
         if (!istAbbruch(error)) { // nach „Abbrechen“ ist das Passwort nicht falsch
            erstelleBildschirmfoto(browser, konto, monitor);
            vergissPasswort(konto, monitor);
         }
         throw error;
      } finally {
         if (angemeldet) {
            meldeAb(browser, monitor);
         }
      }
   }

   private static boolean istAbbruch(Exception fehler) {
      return String.valueOf(fehler.getMessage()).contains(ABBRUCH);
   }

   private static void melde(ProgressMonitor monitor, String text) {
      Logger.info(text);
      monitor.log(text);
   }

   private void meldeAb(WebDriver browser, ProgressMonitor monitor) {
      monitor.log("Web-Logout der aktuellen Online-Sitzung ...");
      try {
         abmelden(browser);
         monitor.log(this.getShortName() + "-Logout war erfolgreich");
      } catch (Exception error) { // NOPMD - die Umsätze sind schon gelesen
         Logger.error("Logout fehlerhaft", error);
         monitor.log("Warnung: " + error.getMessage());
      }
   }

   void vergissPasswort(Konto konto, ProgressMonitor monitor) {
      try {
         Auth.resetPassword(konto, monitor, this.getShortName(), konto.getKundennummer());
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Passwort-Reset fehlerhaft", error);
         monitor.log("Warnung: Passwort-Reset fehlerhaft: " + error.getMessage());
      }
   }

   void erstelleBildschirmfoto(WebDriver browser, Konto konto, ProgressMonitor monitor) {
      try {
         if ("true".equals(konto.getMeta(BILDSCHIRMFOTO, "false"))) {
            SeleniumUtils.takeErrorScreenshotOnDesktop(
               browser, this.getLogoPath(), this.getShortName(), "HibiscusMashup-Fehler_" + this.getShortName() + "-Sync_" + System.currentTimeMillis()
            );
         }
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Screenshot erstellen fehlerhaft", error);
         monitor.log("Warnung: Screenshot erstellen fehlerhaft: " + error.getMessage());
      }
   }

   void erstelleSupportPaket(WebDriver browser, Konto konto, ProgressMonitor monitor, Exception fehler) {
      try {
         if ("true".equals(konto.getMeta(SUPPORT_PAKET, "false"))) {
            SysUtils.createSupportPack(browser, monitor, true, fehler, this.getLogoPath(), this.getShortName());
         }
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Support-Paket erstellen fehlerhaft", error);
         monitor.log("Warnung: Support-Paket erstellen fehlerhaft: " + error.getMessage());
      }
   }

   void leereZwischenspeicher() {
      SysUtils.clearSupportPassCache();
   }

   void beende(WebDriver browser) {
      try {
         SeleniumUtils.quitBrowserDriver(browser);
      } catch (Exception error) { // NOPMD - der eigentliche Fehler soll erhalten bleiben
         Logger.error("Browser beenden fehlerhaft", error);
      }
   }
}
