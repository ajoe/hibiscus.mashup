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
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobKontoauszug;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import javax.annotation.Resource;

public class WebSynchronizeJobKontoauszug extends SynchronizeJobKontoauszug implements WebSynchronizeJob {
   @Resource
   private WebSynchronizeBackend backend = null;

   @Override
   public void execute(ProgressMonitor monitor) throws Exception {
      boolean isSelfException = false;

      try {
         Konto konto = (Konto)this.getContext("ctx.entity");
         Logger.info("Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: " + this.backend.getName());
         KontoSyncHandler institut = MashupChecker.getWebSyncAbruf(konto);
         SynchronizeOptions syncoptions = new SynchronizeOptions(konto);

         boolean ctx_saldo;

         try {
            ctx_saldo = (Boolean)this.getContext("ctx.konto.saldo.force");
            Logger.debug("Abruf Erst-Einstellung zu 'ctx_saldo' für dieses Konto: " + ctx_saldo);
            Logger.debug("Initiale Syncaufgaben-Einstellung zu 'syncoptions.getSyncSaldo()' für dieses Konto: " + syncoptions.getSyncSaldo());
         } catch (NullPointerException error) {
            Logger.debug(
               "Abruf wohl über Startseite (Synchronisierungs-Aufgaben); Einstellung zu 'ctx_saldo' für dieses Konto die nun gesetzt wird: "
                  + syncoptions.getSyncSaldo()
            );
            ctx_saldo = syncoptions.getSyncSaldo();
         }

         boolean ctx_umsatz;

         try {
            ctx_umsatz = (Boolean)this.getContext("ctx.konto.umsatz.force");
            Logger.debug("Abruf Erst-Einstellung zu 'ctx_umsatz' für dieses Konto: " + ctx_umsatz);
            Logger.debug("Initiale Syncaufgaben-Einstellung zu 'syncoptions.getSyncSaldo()' für dieses Konto: " + syncoptions.getSyncSaldo());
         } catch (NullPointerException error) {
            Logger.debug(
               "Abruf wohl über Startseite (Synchronisierungs-Aufgaben); Einstellung zu 'ctx_umsatz' für dieses Konto die nun gesetzt wird: "
                  + syncoptions.getSyncKontoauszuege()
            );
            ctx_umsatz = syncoptions.getSyncKontoauszuege();
         }

         if (institut == null) {
            isSelfException = true;
            throw new Exception("Institut und Kontokonfiguration im non-HBCI Backend nicht gefunden! Einstellungen nicht korrekt oder Abruf nicht unterstüzt");
         }

         Logger.debug("Ermittelte Institut für die Synchronisationsart 'Kontoauszug/Umsätze': " + institut);
         Logger.info("Synchronisiere 'Umsätze' mit Institut und Umsetzung für: " + institut.getLongName());

         try {
            institut.run(konto, monitor, ctx_saldo, ctx_umsatz);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }
      } catch (Exception error) {
         if (isSelfException) {
            String errMsg = error.getMessage().replace("java.lang.Exception: ", "");
            errMsg = errMsg.replace("<input ", "<inpu t ");
            errMsg = errMsg.replace(
               "SeleniumWebDriverInit fehlerhaft: googlechromelabs.github.io",
               "SeleniumWebDriverInit fehlerhaft: googlechromelabs.github.io <-> Sie sind offline! Besteht eine Internetverbindung?"
            );
            if (!errMsg.contains("OperationCanceled")) {
               errMsg = errMsg
                  + "\n\nTipp: Sollten Sie mit dieser Fehlermeldung nichts anfangen können, bitte helfen Sie uns:\nInstallieren Sie alle Updates und verwenden für das Jameica-Upgrade das Rundum-Sorglos-Paket (https://hibiscus-mashup.derrichter.de/index.php/download)\nSuchen Sie diese im Support-Forum über Menü Mashup->Online-Supportforum (https://scripting-forum.derrichter.de/viewforum.php?f=34)\nIst keine Lösung vorhanden, kopieren Sie am besten gleich, mit einem Klick auf den 'Text kopieren'-Button, hier rechts in der Fensterleiste,\nden gesamten Inhalt dieses Status-Log, erstellen ein 'Neues Thema' im Forum und fügen dies in einem Code-Block ein. (Erst den </>-Button, dann Einfügen)\nZusätzlich können Sie in den Sync-Optionen des Kontos einen Fehler-Screenshot aktivieren und diesen bei Ihrem Beitrag als Dateianhang hinzufügen.\nDamit kann Ihnen geholfen werden und Sie weisen uns darauf hin. Vielen Dank";
            }

            throw new Exception(errMsg);
         } else {
            Logger.error("Exception bei Job Kontoauszugsabruf! Stacktrace:\n", error);
            throw new Exception("Exception bei Job Kontoauszugsabruf! Fehlernachricht: " + error.getMessage());
         }
      }
   }
}
