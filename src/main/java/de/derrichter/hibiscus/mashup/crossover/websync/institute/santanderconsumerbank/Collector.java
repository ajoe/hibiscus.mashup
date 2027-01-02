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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.santanderconsumerbank;

import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.santanderconsumerbank.BekannterUmsatz;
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
import de.derrichter.hibiscus.mashup.crossover.websync.AbrufRunde;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBObject;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.hbci.server.HBCIDBServiceImpl;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.rmi.RemoteException;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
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
      return "Santander"; // Fork 1.0.22: Name bleibt vorerst, Umstellung auf Openbank geplant
   }

   @Override
   public String getLongName() {
      return "Santander Consumer Bank AG (heute: Openbank)"; // Fork 1.0.22: Hinweis auf Umbenennung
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
      AbrufRunde runde = AbrufRunde.aktuelle(); // Fork 1.0.19

      try {
         // Fork 1.0.19: gilt nur innerhalb eines Abrufs, bisher bis zum nächsten Abruf derselben Sitzung (Issue #21)
         if (!runde.istOffen(konto)) {
            Logger.info("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
            monitor.log("Dieses Konto wurde in diesem Abruf bereits mit abgerufen");
            return;
         }
      } catch (RemoteException error) {
         Logger.error("Konto für den Abruf nicht lesbar", error);
         throw new ApplicationException("Konto für den Abruf nicht lesbar", error);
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
            Logger.info("Device-ID von Hibiscus.Mashup gefunden -> erzeuge Cookie...");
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
               Logger.info("Device-ID von Cookie nach Login unterscheidet sich von Hibiscus.Mashup -> Speichere neue ID ...");
               konto.setMeta(metaIdentifier, currentCookieDeviceID);
               Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings().setAttribute(metaIdentifier, currentCookieDeviceID);
            }

            String logUserString = konto.getKundennummer().substring(0, 3) + "*******";
            Logger.info(
               "INFO: Es werden nun gleich alle für diesen Abruf ausgewählten Santander-Konten zur Anmeldekennung '"
                  + logUserString
                  + "' abgearbeitet ..."
            );
            monitor.log(
               "INFO: Es werden nun gleich alle für diesen Abruf ausgewählten Santander-Konten zur Anmeldekennung '"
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
                  // Fork 1.0.19: nur Konten dieses Abrufs, nicht alle mit eingeschalteten Sync-Optionen (Issue #21)
                  ctx_saldo = runde.mitSaldo(checkkonto);
                  ctx_umsatz = runde.mitUmsatz(checkkonto);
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
                           DataWorker.getSimpleFromDate(
                              checkkonto, monitor, ctx_umsatz, InstitutOptions.maxAbrufzeit(checkkonto.getUnterkonto()) // Fork 1.0.24: Karten 24 Monate (Issue #21)
                           ),
                           new SimpleDateFormat("dd.MM.yyyy").format(new Date()),
                           gespeicherteUmsaetze(checkkonto) // Fork 1.0.20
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

                     runde.erledigt(checkkonto); // Fork 1.0.19
                  }
               }
            }

            Logger.info(
               "INFO: Es wurden alle für diesen Abruf ausgewählten "
                  + this.getShortName()
                  + "-Konten zur Anmeldekennung '"
                  + logUserString
                  + "' synchronisiert"
            );
            monitor.log(
               "INFO: Es wurden alle für diesen Abruf ausgewählten "
                  + this.getShortName()
                  + "-Konten zur Anmeldekennung '"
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
                  Logger.info("Angeblich falsches Lesezeichen aufgerufen: Device-ID von Cookie von Hibiscus.Mashup wird zurückgesetzt ...");
                  monitor.log("Angeblich falsches Lesezeichen aufgerufen: Device-ID von Cookie von Hibiscus.Mashup wird zurückgesetzt ...");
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

   // Fork 1.0.20: Abrechnungen enthalten auch Umsätze, die schon von der Kartenseite gespeichert sind (Issue #21)
   private static List<BekannterUmsatz> gespeicherteUmsaetze(Konto konto) throws RemoteException {
      List<BekannterUmsatz> gespeichert = new ArrayList<>();
      DBIterator umsaetze = konto.getUmsaetze();
      while (umsaetze.hasNext()) {
         Umsatz umsatz = (Umsatz)umsaetze.next();
         LocalDate datum = tag(umsatz.getDatum().getTime());
         LocalDate valuta = umsatz.getValuta() == null ? datum : tag(umsatz.getValuta().getTime());
         gespeichert.add(new BekannterUmsatz(datum, valuta, BigDecimal.valueOf(umsatz.getBetrag()).setScale(2, RoundingMode.HALF_UP)));
      }
      return gespeichert;
   }

   private static LocalDate tag(long zeitpunkt) {
      return Instant.ofEpochMilli(zeitpunkt).atZone(ZoneId.systemDefault()).toLocalDate();
   }
}
