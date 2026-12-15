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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.lbb;

import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.lbb.WebAuth;
import de.derrichter.finance.websync.institute.lbb.WebPull;
import de.derrichter.finance.websync.institute.lbb.WebUtils;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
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

public class Collector extends KontoSyncHandler {
   static final String PROP_CREATE_SCREENSHOT_ON_ERROR = "Erstelle einen Screenshot bei einem Websync-Fehler";
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   static final String PROP_POSTBOX = "Mitteilungen bzw. Postbox abrufen";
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
      return "LBB";
   }

   @Override
   public String getLongName() {
      return "Landesbank Berlin";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return SysUtils.hasRightKontoType(konto)
         ? (
               konto.getBLZ().equals("10050000")
                  || konto.getBic().toUpperCase().equals("BELADEBEXXX")
                  || konto.getBLZ().equals("10050000")
                  || konto.getBic().toUpperCase().equals("BELADEBEXXX")
                  || konto.getBLZ().equals("10050000")
                  || konto.getBic().toUpperCase().equals("BELADEBEXXX")
            )
            && (konto.getUnterkonto().equals("Amazon") || konto.getUnterkonto().equals("LBB") || konto.getUnterkonto().equals("ADAC"))
         : false;
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;
      String thisBankArt = null;

      try {
         if (StringCharUtils.isNullOrEmptyOrNothing(konto.getUnterkonto())) {
            thisBankArt = "LBB";
         } else {
            thisBankArt = konto.getUnterkonto();
         }
      } catch (Exception logerror) {
         isSelfException = true;
         throw new ApplicationException("Setzen der Ident-Variablen 'thisBankArt' fehlerhaft: " + ExceptionUtils.getStackTrace(logerror));
      }

      try {
         monitor.setPercentComplete(3);

         try {
            seleniumWebDriver = BrowserFactory.start(new BrowserOptions());
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         boolean successfulLogin = false;

         ArrayList formatedWebSyncList;

         try {
            try {
               seleniumWebDriver = Auth.seleniumLogin(
                  konto,
                  monitor,
                  seleniumWebDriver,
                  WebUtils.getShortName(thisBankArt),
                  WebUtils.getLogoPath(thisBankArt),
                  WebUtils.getMainURL(thisBankArt),
                  WebAuth.class,
                  thisBankArt,
                  5,
                  99
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.info(WebUtils.getShortName(thisBankArt) + "-Login war erfolgreich");
            monitor.log(WebUtils.getShortName(thisBankArt) + "-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);
            Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");

            try {
               formatedWebSyncList = WebPull.getTransData(
                  seleniumWebDriver,
                  konto.getKontonummer(),
                  thisBankArt,
                  DataWorker.getSimpleFromDate(konto, monitor, ctx_umsatz, 315360000000L),
                  new SimpleDateFormat("dd.MM.yyyy").format(new Date())
               );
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
                  String fileName = "HibiscusMashup-Fehler_" + WebUtils.getShortName(thisBankArt) + "-Sync_" + new Date().getTime();
                  SeleniumUtils.takeErrorScreenshotOnDesktop(
                     seleniumWebDriver,
                     WebUtils.getLogoPath(thisBankArt),
                     WebUtils.getShortName(thisBankArt),
                     fileName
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
                  String fileName = "Capture_Runtime_" + WebUtils.getShortName(thisBankArt) + "-SyncError_" + new Date().getTime();
                  SeleniumUtils.takeSeleniumSnapshot(seleniumWebDriver, fileName);
               } catch (Exception errCreateSeleniumSnapshot) {
                  Logger.error("Selenium-Snapshot erstellen fehlerhaft:", errCreateSeleniumSnapshot);
                  monitor.log("Warnung: Selenium-Snapshot erstellen fehlerhaft: " + errCreateSeleniumSnapshot.getMessage());
               }
            }

            try {
               Logger.debug("Es ist ein Fehler beim Abruf aufgetreten, daher nun ...");
               Auth.resetPassword(konto, monitor, WebUtils.getShortName(thisBankArt), konto.getKundennummer());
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
                  WebAuth.logoutWithSelenium(seleniumWebDriver, thisBankArt);
                  monitor.log(WebUtils.getShortName(thisBankArt) + "-Logout war erfolgreich");
               } catch (Exception error) {
                  Logger.error("Logout fehlerhaft; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe. [" + error.getMessage() + "]");
                  monitor.log(
                     "Warnung: "
                        + WebUtils.getShortName(thisBankArt)
                        + "-Logout war fehlerhaft; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe."
                  );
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

            monitor.setPercentComplete(69);
         }

         Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

         try {
            DataWorker.syncDataAndAccount(formatedWebSyncList, konto, monitor, ctx_saldo, ctx_umsatz, WebUtils.getShortName(thisBankArt), "needTransPurpFusion");
         } catch (Exception error) {
            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(error.getMessage());
         }
      } catch (Exception e) {
         Exception error = e;
         LAST_ERROR_EXEPTION = e;
         if (isSelfException) {
            throw new ApplicationException(e.getMessage());
         }

         try {
            Logger.error(WebUtils.getShortName(thisBankArt) + "-Collector verursachte einen Fehler! Stacktrace:" + ExceptionUtils.getStackTrace(error));
         } catch (Exception getNameError) {
            Logger.error(
               this.getShortName()
                  + "-Collector konnte Name von Produkt nicht lesen! Stacktrace:"
                  + ExceptionUtils.getStackTrace(getNameError)
                  + "\nVerursachter Fehler war! Stacktrace:"
                  + ExceptionUtils.getStackTrace(e)
            );
         }

         throw new ApplicationException(e.getMessage());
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
                     WebUtils.getLogoPath(thisBankArt),
                     WebUtils.getShortName(thisBankArt)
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
