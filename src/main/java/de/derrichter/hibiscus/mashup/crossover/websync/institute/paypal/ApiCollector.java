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
package de.derrichter.hibiscus.mashup.crossover.websync.institute.paypal;

import de.derrichter.finance.websync.connector.HtmlUnitWebClientInit;
import de.derrichter.finance.websync.institute.paypal.ApiPull;
import de.derrichter.hibiscus.mashup.crossover.interact.ApiAuth;
import de.derrichter.hibiscus.mashup.crossover.interact.DataWorker;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;

public class ApiCollector extends KontoSyncHandler {
   static final String PROP_ApiSyncOption = "API-Synchronisation aktivieren (kein ScreenScrapping)";
   static final String PROP_ApiUser = "API-Benutzername";
   static final String PROP_ApiSign = "API-Unterschrift";
   static final String PROP_ApiPeriod = "API-Abrufintervall (Std)";
   static final String PROP_CREATE_DEBUGPACK_ON_ERROR = "Erstelle ein Support-Paket bei einem Websync-Fehler";
   private static Exception LAST_ERROR_EXEPTION = new Exception("");

   @Override
   public List<String> insertProperties(Konto konto) {
      try {
         konto.setMeta("API-Synchronisation aktivieren (kein ScreenScrapping) (true/false)", null);
      } catch (Exception error) {
         Logger.error("Löschen der Meta für die API-Sync-Option in der alten Variante ist fehlerhaft verlaufen:\n", error);
      }

      List<String> result = super.insertProperties(konto);
      result.add(0, "API-Synchronisation aktivieren (kein ScreenScrapping) (true/false)");
      result.add(1, "API-Benutzername");
      result.add(2, "API-Unterschrift");
      result.add(3, "API-Abrufintervall (Std)");
      result.add(4, "Erstelle ein Support-Paket bei einem Websync-Fehler (true/false)");
      return result;
   }

   @Override
   public String getShortName() {
      return "PayPal";
   }

   @Override
   public String getLongName() {
      return "PayPal Pte. Ltd.";
   }

   public String getLogoPath() {
      return "institutlogo-paypal.png";
   }

   @Override
   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      if (!SysUtils.hasRightKontoType(konto)) {
         return false;
      } else if (!konto.getKontonummer().equals("6161604670")) {
         return false;
      } else {
         Logger.debug(
            "API-Synchronisation aktivieren (kein ScreenScrapping) ist hier im Moment: "
               + konto.getMeta("API-Synchronisation aktivieren (kein ScreenScrapping)", "false")
         );
         if (konto.getMeta("API-Synchronisation aktivieren (kein ScreenScrapping)", "false").equals("false")) {
            konto.setMeta("API-Synchronisation aktivieren (kein ScreenScrapping)", "true");
            return true;
         } else {
            return konto.getBLZ().equals("50110800")
               || konto.getBic().toUpperCase().equals("CHASDEFXXXX")
               || konto.getBic().toUpperCase().equals("CHASDEFXXXXXXX");
         }
      }
   }

   @Override
   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      boolean isSelfException = false;
      boolean syncHasErrors = false;

      try {
         monitor.setPercentComplete(3);
         boolean appSysProxyUse = Application.getConfig().getUseSystemProxy();
         String appProxyHost = Application.getConfig().getProxyHost();
         int appProxyPort = Application.getConfig().getProxyPort();
         String appHttpsProxyHost = Application.getConfig().getHttpsProxyHost();
         int appHttpsProxyPort = Application.getConfig().getHttpsProxyPort();

         WebClient mashupWebClient;

         try {
            mashupWebClient = HtmlUnitWebClientInit.connConfig(
               false,
               true,
               false,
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

         ArrayList formatedWebSyncList;

         try {
            String apiPassword = ApiAuth.getApiPassword(
               konto, monitor, this.getShortName(), this.getLogoPath(), konto.getMeta("API-Benutzername", ""), "https://api-3t.paypal.com/nvp?"
            );
            monitor.setPercentComplete(15);
            Logger.info("Rufe API-URLs auf und starte Aufbau des Kontoauszuges ...");
            monitor.log("Rufe API-URLs auf und starte Aufbau des Kontoauszuges ...");
            formatedWebSyncList = ApiPull.getTransData(
               mashupWebClient,
               konto.getKundennummer(),
               konto.getMeta("API-Benutzername", ""),
               konto.getMeta("API-Unterschrift", ""),
               apiPassword,
               konto.getMeta("API-Abrufintervall (Std)", ""),
               DataWorker.getSimpleFromDate(konto, monitor, ctx_umsatz, 94348800000L),
               new SimpleDateFormat("dd.MM.yyyy").format(new Date())
            );
         } catch (Exception error) {
            try {
               Logger.debug("Es ist ein Fehler beim Abruf aufgetreten, daher nun ...");
               ApiAuth.resetPassword(konto, monitor, this.getShortName(), konto.getMeta("API-Benutzername", ""));
               Logger.debug("Passwort-Reset erfolgreich");
            } catch (Exception authError) {
               Logger.error("Passwort-Reset fehlerhaft:", authError);
               monitor.log("Warnung: Passwort-Reset fehlerhaft: " + authError.getMessage());
            }

            syncHasErrors = true;
            isSelfException = true;
            throw new Exception(error.getMessage());
         } finally {
            mashupWebClient.close();
            monitor.setPercentComplete(60);
         }

         Logger.info("Kontoauszug erfolgreich. Importiere Daten ...");
         monitor.log("Kontoauszug erfolgreich. Importiere Daten ...");

         try {
            DataWorker.syncDataAndAccount(formatedWebSyncList, konto, monitor, ctx_saldo, ctx_umsatz, this.getShortName(), "inclInterBalace");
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

         Logger.error(this.getShortName() + "-ApiCollector verursachte einen Fehler! Stacktrace:" + ExceptionUtils.getStackTrace(error));
         throw new ApplicationException(error.getMessage());
      } finally {
         try {
            Logger.debug(
               "Erstelle ein Support-Paket bei einem Websync-Fehler ist hier im Moment: "
                  + konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false")
            );
            if (konto.getMeta("Erstelle ein Support-Paket bei einem Websync-Fehler", "false").equals("true")
               && syncHasErrors
               && !LAST_ERROR_EXEPTION.getMessage().contains("OperationCanceled")) {
               try {
                  SysUtils.createSupportPack(
                     null,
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
