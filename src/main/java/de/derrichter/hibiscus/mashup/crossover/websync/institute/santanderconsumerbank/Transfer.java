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
import de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions;
import de.derrichter.finance.websync.institute.santanderconsumerbank.WebAuth;
import de.derrichter.finance.websync.institute.santanderconsumerbank.WebPush;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.crossover.interact.Auth;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.AuslandsUeberweisung;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.server.VerwendungszweckUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.rmi.RemoteException;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class Transfer extends KontoSyncHandler {
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   private static WebDriver seleniumWebDriver = null;
   private static Exception LAST_ERROR_EXEPTION = new Exception("");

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
   public void run(Konto konto, AuslandsUeberweisung sepaUeberweisung, ProgressMonitor monitor) throws ApplicationException, OperationCanceledException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;

      try {
         Logger.debug("ist Terminüberweisung?: " + sepaUeberweisung.isTerminUeberweisung());
         Logger.debug("ist interne Umbuchung?: " + sepaUeberweisung.isUmbuchung());
         if (sepaUeberweisung.isTerminUeberweisung()) {
            isSelfException = true;
            throw new Exception("SEPA-Terminüberweisungen werden (noch) nicht unterstützt");
         }

         if (sepaUeberweisung.isUmbuchung()) {
            isSelfException = true;
            throw new Exception("interne SEPA-Umbuchungen werden nicht unterstützt");
         }

         monitor.setPercentComplete(3);

         try {
            seleniumWebDriver = BrowserFactory.start(new BrowserOptions());
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("SeleniumWebDriverInit fehlerhaft: " + webClientError.getMessage());
         }

         String metaIdentifier = "mashup."
            + "Santander".toLowerCase()
            + ".currentMetaDeviceID."
            + StringCharUtils.createMD5Hash("santander-" + konto.getKundennummer().toLowerCase());
         Logger.trace("current metaIdentifier for Device-ID: " + metaIdentifier);
         String deviceIdIdentifier = "Santander-Login-Transaction";
         String currentMetaDeviceIDinHibiscusAccount = konto.getMeta(metaIdentifier, "");
         String currentMetaDeviceIDinHibiscusSettings = Application.getPluginLoader()
            .getPlugin(HibiscusMashup.class)
            .getResources()
            .getSettings()
            .getString(metaIdentifier, "");
         Logger.trace("currentMetaDeviceIDinHibiscusAccount (for Cookie): " + currentMetaDeviceIDinHibiscusAccount);
         Logger.trace("currentMetaDeviceIDinHibiscusSettings (for Cookie): " + currentMetaDeviceIDinHibiscusSettings);
         StringCharUtils.isNullOrEmptyOrNothing(currentMetaDeviceIDinHibiscusSettings);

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

            String eigeneKontonummer = "";
            String gegenkontoName = "";
            String gegenkontoNUMMERoIBAN = "";
            String gegenkontoBLZoBIC = "";
            String betrag = "";
            String verwendungszweck = "";
            String termin = "";
            if (!StringCharUtils.isNullOrEmptyOrNothing(sepaUeberweisung.getKonto().getKontonummer())) {
               eigeneKontonummer = sepaUeberweisung.getKonto().getKontonummer();
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(sepaUeberweisung.getGegenkontoName())) {
               gegenkontoName = sepaUeberweisung.getGegenkontoName();
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(sepaUeberweisung.getGegenkontoNummer())) {
               gegenkontoNUMMERoIBAN = sepaUeberweisung.getGegenkontoNummer();
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(sepaUeberweisung.getGegenkontoBLZ())) {
               gegenkontoBLZoBIC = sepaUeberweisung.getGegenkontoBLZ();
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(HBCI.DECIMALFORMAT.format(sepaUeberweisung.getBetrag()))) {
               betrag = HBCI.DECIMALFORMAT.format(sepaUeberweisung.getBetrag()) + " " + sepaUeberweisung.getKonto().getWaehrung();
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(VerwendungszweckUtil.toString(sepaUeberweisung, "\n"))) {
               verwendungszweck = VerwendungszweckUtil.toString(sepaUeberweisung, "\n");
            }

            if (!StringCharUtils.isNullOrEmptyOrNothing(new SimpleDateFormat("dd.MM.yyyy").format(sepaUeberweisung.getTermin()))) {
               termin = new SimpleDateFormat("dd.MM.yyyy").format(sepaUeberweisung.getTermin());
            }

            try {
               WebPush.transfer(
                  seleniumWebDriver,
                  eigeneKontonummer,
                  gegenkontoName,
                  gegenkontoNUMMERoIBAN,
                  gegenkontoBLZoBIC,
                  betrag,
                  verwendungszweck,
                  termin
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }
         } catch (OperationCanceledException error) {
            throw new OperationCanceledException(error.getMessage());
         } catch (Exception e) {
            Exception error = e;
            Logger.debug(
               "Erstelle einen Screenshot bei einem Überweisungs-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle einen Screenshot bei einem Überweisungs-Fehler", "true")
            );
            if (konto.getMeta("Erstelle einen Screenshot bei einem Überweisungs-Fehler", "false").equals("true")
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
            monitor.setPercentComplete(97);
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

            monitor.setPercentComplete(100);
         }
      } catch (OperationCanceledException error) {
         throw new OperationCanceledException(error.getMessage());
      } catch (Exception error) {
         LAST_ERROR_EXEPTION = error;
         if (isSelfException) {
            throw new ApplicationException(error.getMessage());
         }

         Logger.error(this.getShortName() + "-Transfer verursachte einen Fehler! Stacktrace:" + ExceptionUtils.getStackTrace(error));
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
