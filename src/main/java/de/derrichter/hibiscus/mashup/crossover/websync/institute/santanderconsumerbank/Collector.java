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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions;
import de.derrichter.finance.websync.institute.santanderconsumerbank.WebAuth;
import de.derrichter.finance.websync.institute.santanderconsumerbank.WebPull;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBObject;
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.server.HBCIDBServiceImpl;
import de.willuhn.jameica.system.Application;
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
import org.openqa.selenium.Cookie;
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
      result.add(1, "Erstelle einen Screenshot bei einem Überweisungs-Fehler (true/false)");
      result.add(2, "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)");
      return result;
   }

   @Override
   public String getShortName() {
      return "Santander";
   }

   @Override
   public String getLongName() {
      return "Santander Consumer Bank AG";
   }

   public String getLogoPath() {
      return "institutlogo-santanderconsumerbank.png";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      // Fork 1.0.10: BLZ-Liste mit contains statt equals (String mit Liste verglichen war immer false), wie bei Postbank
      return SysUtils.hasRightKontoType(konto) ? InstitutOptions.BLZ.contains(konto.getBLZ()) || konto.getBic().toUpperCase().equals("SCFBDE33XXX") : false;
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;

      try {
         if (konto.getMeta("hasAlreadySynced", "FALSE").equals("TRUE")) {
            Logger.info("Dieses Konto wird einmal ausgelassen da es in dieser Sitzung bereits synchronisiert wurde");
            monitor.log("Dieses Konto wird einmal ausgelassen da es in dieser Sitzung bereits synchronisiert wurde");
            konto.setMeta("hasAlreadySynced", "FALSE");
            return;
         }
      } catch (RemoteException error) {
         Logger.error("hasAlreadySynced konnte nicht gesetzt werden", error);
         throw new ApplicationException("hasAlreadySynced konnte nicht gesetzt werden");
      }

      try {
         monitor.setPercentComplete(3);

         try {
            seleniumWebDriver = BrowserFactory.start(new BrowserOptions().acceptInsecureCerts(true).disableWebSecurity());
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         String metaIdentifier = "mashup."
            + "Santander".toLowerCase()
            + ".currentMetaDeviceID."
            + StringCharUtils.createMD5Hash("santander-" + konto.getKundennummer().toLowerCase());
         Logger.trace("metaIdentifier for Device-ID: " + metaIdentifier);
         String deviceIdIdentifier = "Santander-Login-Transaction";
         String currentMetaDeviceIDinHibiscusAccount = konto.getMeta(metaIdentifier, "");
         String currentMetaDeviceIDinHibiscusSettings = Application.getPluginLoader()
            .getPlugin(HibiscusMashup.class)
            .getResources()
            .getSettings()
            .getString(metaIdentifier, "");
         Logger.trace("currentMetaDeviceIDinHibiscusAccount (for Cookie): " + currentMetaDeviceIDinHibiscusAccount);
         Logger.trace("currentMetaDeviceIDinHibiscusSettings (for Cookie): " + currentMetaDeviceIDinHibiscusSettings);
         if (!StringCharUtils.isNullOrEmptyOrNothing(currentMetaDeviceIDinHibiscusSettings)) {
            Logger.info("Device-ID von Hibiscus Mashup gefunden -> erzeuge Cookie...");
            seleniumWebDriver.get("https://meine.santander.de/olb");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, "", "", true);

            try {
               seleniumWebDriver.manage().addCookie(new Cookie(deviceIdIdentifier, currentMetaDeviceIDinHibiscusSettings));
               seleniumWebDriver.manage().getCookieNamed(deviceIdIdentifier).isSecure();
               seleniumWebDriver.manage().getCookieNamed(deviceIdIdentifier).isHttpOnly();
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Cookie mit gespeicherter DeviceID konnte in der aktuellen Browser-Sitzung nicht erstellt werden: " + ExceptionUtils.getStackTrace(error)
               );
            }
         }

         boolean successfulLogin = false;

         try {
            try {
               seleniumWebDriver = Auth.seleniumLogin(
                  konto, monitor, seleniumWebDriver, this.getShortName(), this.getLogoPath(), "https://meine.santander.de/olb", WebAuth.class, "", 7, 99
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.info("Santander-Login war erfolgreich");
            monitor.log("Santander-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);
            String currentCookieDeviceID = "";

            try {
               currentCookieDeviceID = seleniumWebDriver.manage().getCookieNamed(deviceIdIdentifier).getValue();
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Aktuelle DeviceID konnte nicht aus dem Cookie gelesen werden: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.trace("currentMetaDeviceIDinHibiscusAccount (last stored): " + currentMetaDeviceIDinHibiscusAccount);
            Logger.trace("currentMetaDeviceIDinHibiscusSettings (last stored): " + currentMetaDeviceIDinHibiscusSettings);
            Logger.trace("currentCookieDeviceID (after login in Cookie): " + currentCookieDeviceID);
            if (!currentCookieDeviceID.equals(currentMetaDeviceIDinHibiscusSettings)) {
               Logger.info("Device-ID von Cookie nach Login unterscheidet sich von Hibiscus Mashup -> Speichere neue ID ...");
               konto.setMeta(metaIdentifier, currentCookieDeviceID);
               Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute(metaIdentifier, currentCookieDeviceID);
            }

            String logUserString = konto.getKundennummer().substring(0, 3) + "*******";
            Logger.info(
               "INFO: Es werden nun gleich alle aktive Santander-Konten, mit aktivierter Sync-Option, zur Anmeldekennung '"
                  + logUserString
                  + "' abgearbeitet ..."
            );
            monitor.log(
               "INFO: Es werden nun gleich alle aktive Santander-Konten, mit aktivierter Sync-Option, zur Anmeldekennung '"
                  + logUserString
                  + "' abgearbeitet ..."
            );

            HBCIDBServiceImpl db;

            try {
               db = (HBCIDBServiceImpl)Application.getServiceFactory().lookup(Class.forName("de.willuhn.jameica.hbci.HBCI"), "database");
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Kein Datenbankzugriff für  möglich. Abfrage von zutreffenden Konten nicht möglich");
            }

            String anmeldekennung = konto.getKundennummer();
            // Fork 1.0.18: Für das Konto, an dem der Abruf gestartet wurde, gelten die übergebenen Werte. „Saldo/Umsätze abrufen“
            // am Konto verlangt beides auch dann, wenn die Sync-Optionen aus sind; bisher wurde es stillschweigend übergangen (Issue #26)
            boolean startSaldo = ctx_saldo;
            boolean startUmsatz = ctx_umsatz;
            DBIterator<DBObject> kontolist = db.createList((Class<? extends DBObject>) Class.forName("de.willuhn.jameica.hbci.rmi.Konto"));

            while (kontolist.hasNext()) {
               monitor.setPercentComplete(20);
               Konto checkkonto = (Konto)kontolist.next();
               Logger.trace("geprüft für den Sync wird nun Konto #" + checkkonto.getID() + "\t: " + checkkonto.getLongName() + "\t: " + checkkonto.getBic());
               if (StringCharUtils.isNullOrEmptyOrNothing(checkkonto.getIban())) {
                  checkkonto.setIban("");
               }

               if (StringCharUtils.isNullOrEmptyOrNothing(checkkonto.getBLZ())) {
                  checkkonto.setBLZ("");
               }

               if (StringCharUtils.isNullOrEmptyOrNothing(checkkonto.getBic())) {
                  checkkonto.setBic("");
               }

               if (StringCharUtils.isNullOrEmptyOrNothing(checkkonto.getKundennummer())) {
                  checkkonto.setKundennummer("");
               }

               if (StringCharUtils.isNullOrEmptyOrNothing(checkkonto.getUnterkonto())) {
                  checkkonto.setUnterkonto("");
               }

               if (!checkkonto.hasFlag(1)
                  // Fork 1.0.10: BLZ-Liste mit contains statt equals (String mit Liste verglichen war immer false), wie bei Postbank
                  && (InstitutOptions.BLZ.contains(checkkonto.getBLZ()) || checkkonto.getBic().toUpperCase().equals("SCFBDE33XXX"))
                  && checkkonto.getKundennummer().equals(anmeldekennung)) {
                  SynchronizeOptions options = new SynchronizeOptions(checkkonto);
                  boolean istStartkonto = checkkonto.getID().equals(konto.getID()); // Fork 1.0.18
                  ctx_saldo = istStartkonto ? startSaldo : options.getSyncSaldo(); // Fork 1.0.18
                  ctx_umsatz = istStartkonto ? startUmsatz : options.getSyncKontoauszuege(); // Fork 1.0.18
                  if (ctx_saldo || ctx_umsatz) {
                     Logger.info("Konto '" + checkkonto.getLongName() + " wird synchronisiert ...");
                     monitor.log("Konto '" + checkkonto.getLongName() + " wird synchronisiert ...");
                     Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
                     monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
                     Logger.trace("set Iban: " + konto.getIban());
                     Logger.trace("set Unterkonto: " + konto.getUnterkonto());

                     ArrayList formatedWebSyncList;

                     try {
                        formatedWebSyncList = WebPull.getTransData(
                           seleniumWebDriver,
                           checkkonto.getIban(),
                           checkkonto.getUnterkonto(),
                           DataWorker.getSimpleFromDate(checkkonto, monitor, ctx_umsatz, 31104000000L),
                           new SimpleDateFormat("dd.MM.yyyy").format(new Date())
                        );
                     } catch (Exception error) {
                        isSelfException = true;
                        throw new Exception(error.getMessage());
                     }

                     Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
                     monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

                     try {
                        DataWorker.syncDataAndAccount(
                           formatedWebSyncList, checkkonto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), "needTransDateAndOrValutaFusion"
                        );
                     } catch (Exception error) {
                        syncHasErrors = true;
                        isSelfException = true;
                        throw new Exception(error.getMessage());
                     }

                     checkkonto.setMeta("hasAlreadySynced", "TRUE");
                  }
               }
            }

            Logger.info(
               "INFO: Es wurden alle aktive "
                  + this.getShortName()
                  + "-Konten, mit aktivierter Sync-Option, zur Anmeldekennung '"
                  + logUserString
                  + "' synchronisiert"
            );
            monitor.log(
               "INFO: Es wurden alle aktive "
                  + this.getShortName()
                  + "-Konten, mit aktivierter Sync-Option, zur Anmeldekennung '"
                  + logUserString
                  + "' synchronisiert"
            );
         } catch (Exception e) {
            Exception error = e;
            Logger.debug(
               "Erstelle einen Screenshot bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false")
            );
            if (konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false").equals("true")
               && !e.getMessage().contains("OperationCanceled")) {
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
               && !e.getMessage().contains("OperationCanceled")) {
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
               if (error.getMessage().contains("das Online Banking über ein Lesezeichen aufgerufen")) {
                  Logger.info("Angeblich falsches Lesezeichen aufgerufen: Device-ID von Cookie von Hibiscus Mashup wird zurückgesetzt ...");
                  monitor.log("Angeblich falsches Lesezeichen aufgerufen: Device-ID von Cookie von Hibiscus Mashup wird zurückgesetzt ...");
                  konto.setMeta(metaIdentifier, "");
                  Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute(metaIdentifier, "");
               }
            } catch (Exception authError) {
               Logger.error("Passwort-Reset fehlerhaft:", authError);
               monitor.log("Warnung: Passwort-Reset fehlerhaft: " + authError.getMessage());
            }

            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(e.getMessage());
         } finally {
            if (successfulLogin) {
               monitor.log("Web-Logout der aktuellen Online-Sitzung ...");

               try {
                  WebAuth.logoutWithSelenium(seleniumWebDriver, "");
                  monitor.log(this.getShortName() + "-Logout war erfolgreich");
               } catch (Exception error) {
                  Logger.error("Logout fehlerhaft; " + EntwicklerHinweis.TEXT + " [" + error.getMessage() + "]");
                  monitor.log("Warnung: " + this.getShortName() + "-Logout war fehlerhaft; " + EntwicklerHinweis.TEXT);
                  logoutHasErrors = true;
               }
            } else if (successfulLogin) {
            }

            try {
               if (!logoutHasErrors) {
                  SeleniumUtils.quitBrowserDriver(seleniumWebDriver);
               }
            } catch (Exception quitError) {
               Logger.error("SeleniumUtils.quitBrowserDriver fehlerhaft:\n", quitError);
            }

            SysUtils.clearSupportPassCache();
            monitor.setPercentComplete(100);
         }
      } catch (Exception e2) {
         Exception error = e2;
         LAST_ERROR_EXEPTION = e2;
         if (isSelfException) {
            throw new ApplicationException(e2.getMessage());
         }

         try {
            Logger.error(this.getShortName() + "-Collector verursachte einen Fehler! Stacktrace:" + ExceptionUtils.getStackTrace(error));
         } catch (Exception ignored) {
         }

         throw new ApplicationException(e2.getMessage());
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
