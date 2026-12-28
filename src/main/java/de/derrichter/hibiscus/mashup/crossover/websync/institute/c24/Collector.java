/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.c24;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.institute.c24.InstitutOptions;
import de.derrichter.finance.websync.institute.c24.WebAuth;
import de.derrichter.finance.websync.institute.c24.WebPull;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.rmi.RemoteException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

// Fork 1.0.23: C24 Bank mit QR-Code Login und Session-Persistenz, basiert auf C24-Plugin von cinatic
public class Collector extends KontoSyncHandler {
   private static WebDriver seleniumWebDriver = null;
   private static Exception LAST_ERROR_EXEPTION = new Exception("");

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> result = super.insertProperties(konto);
      result.add(0, "Erstelle einen Screenshot bei einem Websync-Fehler (true/false)");
      result.add(1, "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)");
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
      return SysUtils.hasRightKontoType(konto) ? konto.getBLZ().equals(InstitutOptions.BLZ) : false;
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;
      boolean successfulLogin = false;
      ArrayList formatedWebSyncList = null;

      try {
         monitor.setPercentComplete(3);

         // Browser starten - SICHTBAR für QR-Code Login (nicht headless)
         try {
            BrowserOptions options = new BrowserOptions();
            options.headless(false); // Fork 1.0.23: Browser sichtbar für QR-Code Scan
            seleniumWebDriver = BrowserFactory.start(options);
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         try {
            // Versuchen, gespeicherte Session zu laden (vermeidet QR-Code Scan bei gültiger Session)
            String kontoId = konto.getKontonummer() != null && !konto.getKontonummer().isBlank()
               ? konto.getKontonummer()
               : (konto.getIban() != null ? konto.getIban().replaceAll("\\s+", "") : "default");
            WebAuth.loadSessionState(seleniumWebDriver, kontoId);

            // C24 verwendet QR-Code Login - direkt WebAuth aufrufen
            WebAuth.loginWithSelenium(
               konto.getKundennummer(),
               "", // Kein Passwort für QR-Code Login
               seleniumWebDriver,
               kontoId // Session-ID für Persistenz
            );

            Logger.info(this.getShortName() + "-Login war erfolgreich");
            monitor.log(this.getShortName() + "-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);

            Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");

            // Transaktionen abrufen
            formatedWebSyncList = WebPull.getTransData(
               seleniumWebDriver,
               konto.getKontonummer(),
               new SimpleDateFormat("dd.MM.yyyy").format(new Date(System.currentTimeMillis() - InstitutOptions.MAX_DATASYNC_TIME)),
               new SimpleDateFormat("dd.MM.yyyy").format(new Date())
            );
         } catch (Exception error) {
            isSelfException = true;
            syncHasErrors = true;

            // Screenshot bei Fehler erstellen
            if (konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false").equals("true")
               && !error.getMessage().contains("OperationCanceled")) {
               try {
                  String fileName = "HibiscusMashup-Fehler_" + this.getShortName() + "-Sync_" + new Date().getTime();
                  SeleniumUtils.takeErrorScreenshotOnDesktop(
                     seleniumWebDriver, this.getLogoPath(), this.getShortName(), fileName
                  );
               } catch (Exception errCreateScreenshot) {
                  Logger.error("Screenshot erstellen fehlerhaft:", errCreateScreenshot);
                  monitor.log("Warnung: Screenshot erstellen fehlerhaft: " + errCreateScreenshot.getMessage());
               }
            }

            throw new Exception(error.getMessage());
         } finally {
            // Fork 1.0.23: Immer abmelden nach erfolgreichem Abruf (Sicherheit)
            if (successfulLogin) {
               monitor.log("Web-Logout der aktuellen Online-Sitzung ...");
               try {
                  WebAuth.logoutWithSelenium(seleniumWebDriver, konto.getKontonummer());
                  monitor.log(this.getShortName() + "-Logout war erfolgreich");
               } catch (Exception error) {
                  Logger.error("Logout fehlerhaft: " + error.getMessage());
                  monitor.log("Warnung: " + this.getShortName() + "-Logout war fehlerhaft");
                  logoutHasErrors = true;
               }
            }
         }

         // Daten importieren (nach Logout, Browser noch geöffnet für Support-Paket)
         Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

         try {
            DataWorker.syncDataAndAccount(
               formatedWebSyncList,
               konto,
               monitor,
               ctx_saldo,
               ctx_umsatz,
               this.getShortName(),
               InstitutOptions.INSTITUT_CHARACTERISTICS
            );
         } catch (Exception error) {
            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(error.getMessage());
         }
      } catch (Exception error) {
         LAST_ERROR_EXEPTION = error;
         Logger.error(this.getShortName() + "-Collector verursachte einen Fehler!\n" + ExceptionUtils.getStackTrace(error));
         throw new ApplicationException(error.getMessage());
      } finally {
         // Browser immer schließen
         try {
            SeleniumUtils.quitBrowserDriver(seleniumWebDriver);
         } catch (Exception error) {
            Logger.error("SeleniumUtils.quitBrowserDriver fehlerhaft:", error);
         }

         // Support-Paket bei Fehlern
         try {
            if (konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false").equals("true")
               && (syncHasErrors || logoutHasErrors)
               && !LAST_ERROR_EXEPTION.getMessage().contains("OperationCanceled")) {
               SysUtils.createSupportPack(
                  seleniumWebDriver,
                  monitor,
                  true,
                  LAST_ERROR_EXEPTION,
                  this.getLogoPath(),
                  this.getShortName()
               );
            }
         } catch (RemoteException supportPackError) {
            Logger.error("Voraussetzungen für SupportPack-Erstellung konnten nicht geprüft werden:", supportPackError);
         } catch (Exception supportPackError) {
            Logger.error("Support-Paket erstellen fehlerhaft:", supportPackError);
         }

         // Cleanup
         try {
            if (!syncHasErrors) {
               File supportTemp = new File(SysUtils.SUPPORT_TEMP_PATH);
               if (supportTemp.exists()) {
                  FileSysUtils.forceDeleteTarget(supportTemp);
               }
            }
         } catch (Exception errorDeleteSupport) {
            Logger.error("Löschen des SupportPack-Temp fehlgeschlagen: " + errorDeleteSupport.getMessage());
         }

         SysUtils.clearSupportPassCache();
         monitor.setPercentComplete(100);
      }
   }
}
