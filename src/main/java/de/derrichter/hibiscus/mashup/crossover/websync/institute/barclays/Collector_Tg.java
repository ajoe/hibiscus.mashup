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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.barclays;

import de.derrichter.finance.websync.connector.HtmlUnitWebClientInit;
import de.derrichter.finance.websync.institute.barclays.WebAuth_Tg;
import de.derrichter.finance.websync.institute.barclays.WebPull_Tg;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.finance.websync.utils.webdrivertools.HTMLUnitUtils;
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
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;

public class Collector_Tg extends KontoSyncHandler {
   static final String PROP_CREATE_SCREENSHOT_ON_ERROR = "Erstelle einen Screenshot bei einem Websync-Fehler";
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   static final String PROP_POSTBOX = "Mitteilungen bzw. Postbox abrufen";
   private static WebClient mashupWebClient = null;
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
      return "easybank"; // Fork 1.0.22: neuer Name
   }

   @Override
   public String getLongName() {
      return "easybank (früher Barclays Bank Ireland PLC Hamburg)"; // Fork 1.0.22: neuer Name
   }

   public String getLogoPath() {
      return "institutlogo-barclays.png";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      if (!SysUtils.hasRightKontoType(konto)) {
         return false;
      } else {
         return konto.getUnterkonto() != null && (konto.getUnterkonto().equals("Tagesgeld") || konto.getUnterkonto().equals("Festgeld"))
            ? (konto.getBLZ().equals("20130600") || konto.getBic().toUpperCase().equals("BARCDEHAXXX"))
               && (konto.getUnterkonto().equals("Tagesgeld") || konto.getUnterkonto().equals("Festgeld"))
            : false;
      }
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;
      boolean logoutHasErrors = false;

      try {
         monitor.setPercentComplete(3);
         boolean appSysProxyUse = Application.getConfig().getUseSystemProxy();
         String appProxyHost = Application.getConfig().getProxyHost();
         int appProxyPort = Application.getConfig().getProxyPort();
         String appHttpsProxyHost = Application.getConfig().getHttpsProxyHost();
         int appHttpsProxyPort = Application.getConfig().getHttpsProxyPort();

         try {
            mashupWebClient = HtmlUnitWebClientInit.connConfig(
               false,
               true,
               true,
               false,
               false,
               false,
               false,
               true,
               appSysProxyUse,
               appProxyHost,
               appProxyPort,
               appHttpsProxyHost,
               appHttpsProxyPort,
               false,
               "",
               ""
            );
         } catch (Exception webClientError) {
            isSelfException = true;
            throw new Exception("HtmlUnitWebClientInit fehlerhaft: " + webClientError.getMessage());
         }

         boolean successfulLogin = false;

         ArrayList formatedWebSyncList;

         try {
            // Fork 1.0.19: neue Adresse (Issue #35)
            HtmlPage postLoginPage = Auth.htmlunitLogin(
               konto, monitor, mashupWebClient, this.getShortName(), this.getLogoPath(), "https://tagesgeld.easybank.de/", WebAuth_Tg.class, "", 8, 99
            );
            Logger.info(this.getShortName() + "-Login war erfolgreich");
            monitor.log(this.getShortName() + "-Login war erfolgreich");
            successfulLogin = true;
            monitor.setPercentComplete(15);
            Logger.info("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            monitor.log("Rufe Umsatzübersicht auf und starte Abruf des Kontoauszuges ...");
            formatedWebSyncList = WebPull_Tg.getTransData(
               mashupWebClient,
               konto.getUnterkonto(),
               DataWorker.getSimpleFromDate(konto, monitor, ctx_umsatz, 157680000000L),
               new SimpleDateFormat("dd.MM.yyyy").format(new Date()),
               postLoginPage
            );
         } catch (Exception error) {
            Logger.debug(
               "Erstelle einen Screenshot bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false")
            );
            if (konto.getMeta("Erstelle einen Screenshot bei einem Websync-Fehler", "false").equals("true")
               && !error.getMessage().contains("OperationCanceled")) {
               try {
                  String fileName = "HibiscusMashup-Fehler_" + this.getShortName() + "-Sync_" + new Date().getTime() + ".html";
                  String folderName = fileName.substring(0, fileName.lastIndexOf("."));
                  String folderPath = FileSysUtils.getUsersDesktop() + folderName;
                  File savePath = new File(folderPath + File.separator + fileName);
                  HTMLUnitUtils.saveCurrentPageAsScreenshotArchiv(
                     mashupWebClient, savePath, this.getLogoPath(), this.getShortName()
                  );
               } catch (Exception errScreenshot) {
                  Logger.error("Screenshot erstellen fehlerhaft:", errScreenshot);
               }
            }

            Logger.debug(
               "Erstelle ein Support-Paket bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false")
            );
            if (konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false").equals("true")
               && !error.getMessage().contains("OperationCanceled")) {
               try {
                  String fileName = "CodeCapture_Runtime_" + this.getShortName() + "-SyncError_" + new Date().getTime() + ".html";
                  String folderName = fileName.substring(0, fileName.lastIndexOf("."));
                  String folderPath = SysUtils.SUPPORT_TEMP_PATH + folderName;
                  File savePath = new File(folderPath + File.separator + fileName);
                  HTMLUnitUtils.saveCurrentPageAsScreenshot(
                     mashupWebClient, savePath, this.getLogoPath(), this.getShortName()
                  );
               } catch (Exception errScreenshot) {
                  Logger.error("Screenshot erstellen fehlerhaft:", errScreenshot);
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
                  WebAuth_Tg.logout(mashupWebClient, null);
                  monitor.log(this.getShortName() + "-Logout war erfolgreich");
               } catch (Exception error) {
                  Logger.error("Logout fehlerhaft; " + EntwicklerHinweis.TEXT + error.getMessage());
                  monitor.log("Warnung: " + this.getShortName() + "-Logout war fehlerhaft; " + EntwicklerHinweis.TEXT);
                  logoutHasErrors = true;
               }
            }

            try {
               if (!logoutHasErrors) {
                  mashupWebClient.close();
               }
            } catch (Exception errorQuitWebClient) {
               Logger.error("WebClient beenden fehlerhaft:\n", errorQuitWebClient);
            }

            monitor.setPercentComplete(60);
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
                     mashupWebClient,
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
