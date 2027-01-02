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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.weltsparen;

import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.weltsparen.WebAuth;
import de.derrichter.finance.websync.institute.weltsparen.WebPull;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.websync.AbrufRunde;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class Collector extends KontoSyncHandler {
   static final String PROP_CAMOUFLAGE_MODE = "Aktiviere den Camouflage-Modus (Erweiterung)";
   static final String PROP_CREATE_SCREENSHOT_ON_ERROR = "Erstelle einen Screenshot bei einem Websync-Fehler";
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   static final String PROP_POSTBOX = "Mitteilungen bzw. Postbox abrufen";
   private static WebDriver seleniumWebDriver = null;
   private static Exception LAST_ERROR_EXEPTION = new Exception("");

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> result = super.insertProperties(konto);
      result.add(0, "Aktiviere den Camouflage-Modus (Erweiterung) (true/false)");
      result.add(1, "Erstelle einen Screenshot bei einem Websync-Fehler (true/false)");
      result.add(2, "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)");
      return result;
   }

   @Override
   public String getShortName() {
      return "Raisin"; // Fork 1.0.22: neuer Name
   }

   @Override
   public String getLongName() {
      return "Raisin (früher WeltSparen)"; // Fork 1.0.19: neuer Name (Issue #34)
   }

   public String getLogoPath() {
      return "institutlogo-weltsparen.png";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      if (!SysUtils.hasRightKontoType(konto)) {
         return false;
      }

      if (!konto.getBLZ().equals("50330200") && !konto.getBic().toUpperCase().equals("MHBFDEFFXXX")) {
         return false;
      }

      if (konto.getMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "false").equals("false")) {
         konto.setMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "true");
      }

      return true;
   }

   // Fork 1.0.24: Eine Anmeldung reicht für das Raisin-Konto und alle Anlagen mit derselben Kundenkennung, sonst käme je Konto eine mTAN
   private boolean istSchonAbgerufen(Konto konto, ProgressMonitor monitor) throws ApplicationException {
      try {
         AbrufRunde runde = AbrufRunde.aktuelle();
         if (runde.istOffen(konto)) {
            return false;
         }
         String fehler = runde.fehlerVon(konto);
         if (fehler != null) {
            throw new ApplicationException(fehler);
         }
         Logger.info("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
         monitor.log("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
         return true;
      } catch (RemoteException fehler) {
         throw new ApplicationException("Das Konto ist nicht lesbar: " + fehler.getMessage(), fehler);
      }
   }

   private static ArrayList leseAuszug(Konto konto, ProgressMonitor monitor, boolean mitUmsatz) throws Exception {
      return WebPull.getTransData(
         seleniumWebDriver,
         konto.getKontonummer(),
         konto.getUnterkonto(),
         DataWorker.getSimpleFromDate(konto, monitor, mitUmsatz, 473040000000L),
         new SimpleDateFormat("dd.MM.yyyy").format(new Date())
      );
   }

   /** Liest die übrigen offenen Konten in derselben Sitzung. Scheitert eines, laufen die anderen weiter; sein Fehler erscheint bei seinem Abruf. */
   private Map<Konto, ArrayList> leseWeitere(Konto konto, ProgressMonitor monitor) throws Exception {
      AbrufRunde runde = AbrufRunde.aktuelle();
      Map<Konto, ArrayList> auszuege = new LinkedHashMap<>();
      for (Konto weiteres : runde.offeneKonten(konto, this)) {
         if (weiteres.getID().equals(konto.getID())) {
            continue;
         }
         try {
            monitor.log("Rufe in derselben Anmeldung auch das Konto „" + weiteres.getBezeichnung() + "“ ab ...");
            auszuege.put(weiteres, leseAuszug(weiteres, monitor, runde.mitUmsatz(weiteres)));
         } catch (Exception fehler) { // NOPMD - ein Konto darf die übrigen nicht verhindern
            Fehlerstelle.halteFest(weiteres, this.getShortName());
            Logger.error(this.getShortName() + ": Kontoauszug eines weiteren Kontos fehlgeschlagen", fehler);
            runde.fehlgeschlagen(weiteres, String.valueOf(fehler.getMessage()));
         }
      }
      return auszuege;
   }

   private void importiereWeitere(Map<Konto, ArrayList> auszuege, ProgressMonitor monitor) throws RemoteException {
      AbrufRunde runde = AbrufRunde.aktuelle();
      for (Map.Entry<Konto, ArrayList> eintrag : auszuege.entrySet()) {
         Konto weiteres = eintrag.getKey();
         try {
            monitor.log("Importiere Daten für das Konto „" + weiteres.getBezeichnung() + "“ ...");
            DataWorker.syncDataAndAccount(eintrag.getValue(), weiteres, monitor, runde.mitSaldo(weiteres), runde.mitUmsatz(weiteres), this.getShortName(), "");
            runde.erledigt(weiteres);
         } catch (Exception fehler) { // NOPMD - ein Konto darf die übrigen nicht verhindern
            Logger.error(this.getShortName() + ": Import eines weiteren Kontos fehlgeschlagen", fehler);
            runde.fehlgeschlagen(weiteres, String.valueOf(fehler.getMessage()));
         }
      }
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      if (istSchonAbgerufen(konto, monitor)) { // Fork 1.0.24
         return;
      }

      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;

      try {
         monitor.setPercentComplete(3);

         try {
            boolean camouflage = "true".equals(konto.getMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "false"));
            Logger.debug("Camouflage-Modus: " + camouflage);
            seleniumWebDriver = BrowserFactory.start(new BrowserOptions().disableWebSecurity().camouflage(camouflage));
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         boolean successfulLogin = false;

         ArrayList formatedWebSyncList;
         Map<Konto, ArrayList> weitereAuszuege; // Fork 1.0.24

         try {
            try {
               seleniumWebDriver = Auth.seleniumLogin(
                  // Fork 1.0.19: neue Adresse (Issue #34)
                  konto, monitor, seleniumWebDriver, this.getShortName(), this.getLogoPath(), "https://www.raisin.com/de-de/login/", WebAuth.class, "", 6, 99
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.info(this.getShortName() + "-Login war erfolgreich");
            monitor.log(this.getShortName() + "-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);
            Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");

            try {
               // Fork 1.0.24: auch einzelne Anlagen, danach die übrigen Raisin-Konten
               formatedWebSyncList = leseAuszug(konto, monitor, ctx_umsatz);
               weitereAuszuege = leseWeitere(konto, monitor);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (Exception error) {
            Logger.debug(
               "Erstelle einen Screenshot bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false")
            );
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

            Logger.debug(
               "Erstelle ein Support-Paket bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false")
            );
            if (konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false").equals("true")
               && !error.getMessage().contains("OperationCanceled")) {
               try {
                  String fileName = "Capture_Runtime_" + this.getShortName() + "-SyncError_" + new Date().getTime();
                  SeleniumUtils.takeSeleniumSnapshot(seleniumWebDriver, fileName);
               } catch (Exception errCreateSeleniumSnapshot) {
                  Logger.error("Selenium-Snapshot erstellen fehlerhaft:", errCreateSeleniumSnapshot);
                  monitor.log("Warnung: Selenium-Snapshot erstellen fehlerhaft: " + errCreateSeleniumSnapshot.getMessage());
               }
            }

            try {
               Logger.debug("Es ist ein Fehler beim Abruf aufgetreten, daher nun ...");
               Auth.resetPassword(konto, monitor, this.getShortName(), konto.getKundennummer());
               Logger.debug("Passwort-Reset erfolgreich");
            } catch (Exception authError) {
               Logger.error("Passwort-Reset fehlerhaft:", authError);
               monitor.log("Warnung: Passwort-Reset fehlerhaft: " + authError.getMessage());
            }

            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(error.getMessage());
         } finally {
            if (successfulLogin) {
               monitor.log("Web-Logout der aktuellen Online-Sitzung ...");

               try {
                  WebAuth.logoutWithSelenium(seleniumWebDriver, null);
                  monitor.log(this.getShortName() + "-Logout war erfolgreich");
               } catch (Exception error) {
                  Logger.error("Logout fehlerhaft; " + EntwicklerHinweis.TEXT + error.getMessage());
                  monitor.log("Warnung: " + this.getShortName() + "-Logout war fehlerhaft; " + EntwicklerHinweis.TEXT);
                  logoutHasErrors = true;
               }
            } else if (successfulLogin) {
            }

            try {
               if (!logoutHasErrors) {
                  SeleniumUtils.quitBrowserDriver(seleniumWebDriver);
               }
            } catch (Exception error) {
               Logger.error("SeleniumUtils.quitBrowserDriver fehlerhaft:\n", error);
            }

            monitor.setPercentComplete(60);
         }

         Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

         try {
            // Fork 1.0.24: erst die übrigen Konten, denn ein Fehler beim Import dieses Kontos beendet den Abruf
            importiereWeitere(weitereAuszuege, monitor);
            DataWorker.syncDataAndAccount(formatedWebSyncList, konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), "");
            AbrufRunde.aktuelle().erledigt(konto);
         } catch (Exception error) {
            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(error.getMessage());
         }
      } catch (Exception error) {
         LAST_ERROR_EXEPTION = error;
         if (isSelfException) {
            throw new ApplicationException(error.getMessage());
         }

         Logger.error(this.getShortName() + "-Collector verursachte einen Fehler! Stacktrace:" + ExceptionUtils.getStackTrace(error));
         throw new ApplicationException(error.getMessage());
      } finally {
         try {
            Logger.debug(
               "Erstelle ein Support-Paket bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false")
            );
            if (!syncHasErrors) {
               try {
                  File supportTemp = new File(SysUtils.SUPPORT_TEMP_PATH);
                  if (supportTemp.exists()) {
                     FileSysUtils.forceDeleteTarget(supportTemp);
                  }
               } catch (Exception errorDeleteSupport) {
                  Logger.error("Löschen des SupportPack-Temp fehlgeschlagen: " + errorDeleteSupport.getMessage());
               }
            }

            if (konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false").equals("true")
               && (syncHasErrors || logoutHasErrors)
               && !LAST_ERROR_EXEPTION.getMessage().contains("OperationCanceled")) {
               try {
                  SysUtils.createSupportPack(
                     seleniumWebDriver,
                     monitor,
                     true,
                     LAST_ERROR_EXEPTION,
                     this.getLogoPath(),
                     this.getShortName()
                  );
               } catch (Exception errCreateSupportPack) {
                  Logger.error("Support-Paket erstellen fehlerhaft:", errCreateSupportPack);
                  monitor.log("Warnung: Support-Paket erstellen fehlerhaft: " + errCreateSupportPack.getMessage());
               }
            }
         } catch (RemoteException supportPackError) {
            Logger.error("Vorausetzungen für SupportPack-Erstellung konnten nicht geprüft werden: ", supportPackError);
            monitor.log("Vorausetzungen für SupportPack-Erstellung konnten nicht geprüft werden: " + supportPackError.getMessage());
         }

         SysUtils.clearSupportPassCache();
         monitor.setPercentComplete(100);
      }
   }
}
