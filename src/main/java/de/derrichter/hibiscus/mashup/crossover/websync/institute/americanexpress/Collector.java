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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.americanexpress;

import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.americanexpress.WebAuth;
import de.derrichter.finance.websync.institute.americanexpress.WebPull;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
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
   static final String PROP_CAMOUFLAGE_MODE = "Aktiviere den Camouflage-Modus (Erweiterung)";
   static final String PROP_FORCE_ALTERNATE_2FA = "Erzwinge E-Mail als 2FA-Verfahren (kein smsCode-2FA wenn aktiv)";
   static final String PROP_CREATE_SCREENSHOT_ON_ERROR = "Erstelle einen Screenshot bei einem Websync-Fehler";
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   static final String PROP_POSTBOX = "Mitteilungen bzw. Postbox abrufen";
   static final String PROP_ACCOUNT_INFO = "Punktestand aus Kontoauszug als Notiz eintragen";
   private static WebDriver seleniumWebDriver = null;
   private static Exception LAST_ERROR_EXEPTION = new Exception("");

   @Override
   public List<String> insertProperties(Konto konto) {
      List<String> result = super.insertProperties(konto);
      result.add(0, "Aktiviere den Camouflage-Modus (Erweiterung) (true/false)");
      result.add(1, "Erzwinge E-Mail als 2FA-Verfahren (kein smsCode-2FA wenn aktiv) (true/false)");
      result.add(2, "Erstelle einen Screenshot bei einem Websync-Fehler (true/false)");
      result.add(3, "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)");
      result.add(4, "Punktestand aus Kontoauszug als Notiz eintragen (true/false)");
      result.add(0, CsvAbruf.OPTION + " (true/false)"); // Fork 1.0.24: Anmeldung im eigenen Browser (Issue #55)
      return result;
   }

   @Override
   public String getShortName() {
      return "AMEX";
   }

   @Override
   public String getLongName() {
      return "American Express";
   }

   public String getLogoPath() {
      return "institutlogo-americanexpress.png";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      if (!SysUtils.hasRightKontoType(konto)) {
         return false;
      }

      if (konto.getUnterkonto() != null
         && (
            konto.getUnterkonto().length() == 15
               || konto.getUnterkonto().length() == 17
               || konto.getUnterkonto().endsWith("-1")
               || konto.getUnterkonto().endsWith("-2")
               || konto.getUnterkonto().endsWith("-3")
         )) {
         if (!konto.getBLZ().equals("50070010") && !konto.getBic().toUpperCase().equals("DEUTDEFFXXX")) {
            return false;
         }

         if (konto.getMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "false").equals("false")) {
            konto.setMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "true");
         }

         return true;
      } else {
         return false;
      }
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      // Fork 1.0.24: Umsätze aus einer CSV-Datei statt mit dem gesteuerten Browser, wenn am Konto eingestellt (Issue #55)
      try {
         if (CsvAbruf.isAktiv(konto)) {
            CsvAbruf.run(konto, monitor, ctx_saldo, ctx_umsatz);
            return;
         }
      } catch (RemoteException error) {
         throw new ApplicationException("Synchronisierungsoptionen des Kontos nicht lesbar", error);
      }

      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;

      try {
         monitor.setPercentComplete(3);
         boolean useRememberSecCookies = true;

         try {
            boolean camouflage = "true".equals(konto.getMeta("Aktiviere den Camouflage-Modus (Erweiterung)", "false"));
            Logger.debug("Camouflage-Modus: " + camouflage);
            seleniumWebDriver = BrowserFactory.start(new BrowserOptions().disableWebSecurity().camouflage(camouflage));
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         String metaIdentifier1 = null;
         String metaIdentifier2 = null;
         String deviceIdIdentifier = "";
         String agentIdIdentifier = "";
         String currentMetaDeviceIDinHibiscusSettings = null;
         String currentMetaAgentIDinHibiscusSettings = null;
         if (useRememberSecCookies) {
            metaIdentifier1 = "mashup."
               + "AMEX".toLowerCase()
               + ".currentMetaDeviceID."
               + StringCharUtils.createMD5Hash("amex-device-" + konto.getKundennummer().toLowerCase());
            Logger.trace("metaIdentifier for Device-ID: " + metaIdentifier1);
            metaIdentifier2 = "mashup."
               + "AMEX".toLowerCase()
               + ".currentMetaAgentID."
               + StringCharUtils.createMD5Hash("amex-agent-" + konto.getKundennummer().toLowerCase());
            Logger.trace("metaIdentifier for Agent-ID: " + metaIdentifier2);
            deviceIdIdentifier = "device-id";
            agentIdIdentifier = "agent-id";
            currentMetaDeviceIDinHibiscusSettings = Application.getPluginLoader()
               .getPlugin(HibiscusMashup.class)
               .getResources()
               .getSettings()
               .getString(metaIdentifier1, "");
            Logger.trace("currentMetaDeviceIDinHibiscusSettings (for Cookie): " + currentMetaDeviceIDinHibiscusSettings);
            if (!StringCharUtils.isNullOrEmptyOrNothing(currentMetaDeviceIDinHibiscusSettings)) {
               Logger.info("Device-ID von Hibiscus.Mashup gefunden -> erzeuge Cookie...");
               seleniumWebDriver.get("https://www.americanexpress.com/de-de/account/login/");

               try {
                  seleniumWebDriver.manage()
                     .addCookie(new Cookie(deviceIdIdentifier, currentMetaDeviceIDinHibiscusSettings, ".americanexpress.com", "/", null, true, true));
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Cookie mit gespeicherter DeviceID konnte nicht in der aktuellen Browser-Sitzung nicht erstellt werden: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }
            }

            currentMetaAgentIDinHibiscusSettings = Application.getPluginLoader()
               .getPlugin(HibiscusMashup.class)
               .getResources()
               .getSettings()
               .getString(metaIdentifier2, "");
            Logger.trace("currentMetaAgentIDinHibiscusSettings (for Cookie): " + currentMetaAgentIDinHibiscusSettings);
            if (!StringCharUtils.isNullOrEmptyOrNothing(currentMetaAgentIDinHibiscusSettings)) {
               Logger.info("Agent-ID von Hibiscus.Mashup gefunden -> erzeuge Cookie...");
               seleniumWebDriver.get("https://www.americanexpress.com/de-de/account/login/");

               try {
                  seleniumWebDriver.manage()
                     .addCookie(new Cookie(agentIdIdentifier, currentMetaAgentIDinHibiscusSettings, ".americanexpress.com", "/", null, true, true));
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Cookie mit gespeicherter AgentID konnte nicht in der aktuellen Browser-Sitzung nicht erstellt werden: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }
            }
         }

         boolean successfulLogin = false;

         ArrayList formatedWebSyncList;

         try {
            Logger.debug(
               "Erzwinge E-Mail als 2FA-Verfahren (kein smsCode-2FA wenn aktiv) ist hier im Moment: "
                  + konto.getMeta("Erzwinge E-Mail als 2FA-Verfahren (kein smsCode-2FA wenn aktiv)", "false")
            );

            try {
               seleniumWebDriver = Auth.seleniumLogin(
                  konto,
                  monitor,
                  seleniumWebDriver,
                  this.getShortName(),
                  this.getLogoPath(),
                  "https://www.americanexpress.com/de-de/account/login/",
                  WebAuth.class,
                  konto.getMeta("Erzwinge E-Mail als 2FA-Verfahren (kein smsCode-2FA wenn aktiv)", "false"),
                  8,
                  20
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  CsvAbruf.mitHinweis(error.getMessage()) // Fork 1.0.24: Ausweg nennen (Issue #55)
                     .replace(
                        "aktivieren Sie den Camouflage-Modus. Ansonsten: " + EntwicklerHinweis.TEXT,
                        "aktivieren Sie den Camouflage-Modus. Ansonsten: " + EntwicklerHinweis.TEXT + "\n(In den Synchronisierungsoptionen des Kontos die Checkbox aktivieren)"
                     )
               );
            }

            Logger.info(this.getShortName() + "-Login war erfolgreich");
            monitor.log(this.getShortName() + "-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);
            if (successfulLogin && useRememberSecCookies) {
               String currentCookieDeviceID = "";
               String currentCookieAgentID = "";

               try {
                  currentCookieDeviceID = seleniumWebDriver.manage().getCookieNamed(deviceIdIdentifier).getValue();
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Aktuelle DeviceID konnte nicht aus dem Cookie gelesen werden: " + ExceptionUtils.getStackTrace(error));
               }

               Logger.trace("currentMetaDeviceIDinHibiscusSettings (last stored): " + currentMetaDeviceIDinHibiscusSettings);
               Logger.trace("currentCookieDeviceID (after login in Cookie): " + currentCookieDeviceID);
               if (!currentCookieDeviceID.equals(currentMetaDeviceIDinHibiscusSettings)) {
                  Logger.info("Device-ID von Cookie nach Login unterscheidet sich von Hibiscus.Mashup -> Speichere neue ID ...");
                  Application.getPluginLoader()
                     .getPlugin(HibiscusMashup.class)
                     .getResources()
                     .getSettings()
                     .setAttribute(metaIdentifier1, currentCookieDeviceID);
               }

               try {
                  currentCookieAgentID = seleniumWebDriver.manage().getCookieNamed(agentIdIdentifier).getValue();
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Aktuelle AgentID konnte nicht aus dem Cookie gelesen werden: " + ExceptionUtils.getStackTrace(error));
               }

               Logger.trace("currentMetaAgentIDinHibiscusSettings (last stored): " + currentMetaAgentIDinHibiscusSettings);
               Logger.trace("currentCookieAgentID (after login in Cookie): " + currentCookieAgentID);
               if (!currentCookieAgentID.equals(currentMetaAgentIDinHibiscusSettings)) {
                  Logger.info("Agent-ID von Cookie nach Login unterscheidet sich von Hibiscus.Mashup -> Speichere neue ID ...");
                  Application.getPluginLoader()
                     .getPlugin(HibiscusMashup.class)
                     .getResources()
                     .getSettings()
                     .setAttribute(metaIdentifier2, currentCookieAgentID);
               }
            }

            Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");

            try {
               formatedWebSyncList = WebPull.getTransData(
                  seleniumWebDriver,
                  konto.getUnterkonto(),
                  DataWorker.getSimpleFromDate(konto, monitor, ctx_umsatz, 63072000000L),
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

         Logger.debug(
            "Punktestand aus Kontoauszug als Notiz eintragen ist hier im Moment: " + konto.getMeta("Punktestand aus Kontoauszug als Notiz eintragen", "false")
         );
         if (konto.getMeta("Punktestand aus Kontoauszug als Notiz eintragen", "false").equals("true")) {
            try {
               Logger.trace("0: " + String.valueOf(formatedWebSyncList.get(0)));
               konto.setKommentar(String.valueOf(((ArrayList)formatedWebSyncList.get(9)).get(1)));
               konto.store();
            } catch (Exception error) {
               Logger.error("Konto Notiz/Kommentar speichern fehlerhaft:", error);
               monitor.log("Konto Notiz/Kommentar speichern fehlerhaft: " + error.getMessage());
            }
         }

         Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

         try {
            DataWorker.syncDataAndAccount(formatedWebSyncList, konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), "");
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
