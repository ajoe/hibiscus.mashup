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
import de.willuhn.jameica.hbci.messaging.ObjectChangedMessage;
import de.willuhn.jameica.hbci.rmi.AuslandsUeberweisung;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobSepaUeberweisung;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import javax.annotation.Resource;

public class WebSynchronizeJobSepaUeberweisung extends SynchronizeJobSepaUeberweisung implements WebSynchronizeJob {
   @Resource
   private WebSynchronizeBackend backend = null;

   @Override
   public void execute(ProgressMonitor monitor) throws Exception {
      boolean isSelfException = false;

      try {
         Konto konto = this.getKonto();
         Logger.info("Führe Auftrag über Backend: " + this.backend.getName() + " aus ...");
         KontoSyncHandler institut = MashupChecker.getWebSyncTransfer(konto);
         if (institut == null) {
            isSelfException = true;
            throw new Exception("Geschäftsvorfall wird von diesem Institut nicht unterstüzt");
         }

         Logger.debug("Ermittelte Transfer-Klasse für den Geschäftsvorfall 'SynchronizeJobSepaUeberweisung': " + institut);
         Logger.info("Führe Auftrag 'SynchronizeJobSepaUeberweisung' für Institut '" + institut.getLongName() + "' aus ...");
         Logger.trace("SynchronizeJobSepaUeberweisung mit Context: " + this.getContext("ctx.entity"));
         AuslandsUeberweisung sepaUeberweisung = (AuslandsUeberweisung)this.getContext("ctx.entity");

         try {
            institut.run(konto, sepaUeberweisung, monitor);
         } catch (OperationCanceledException error) {
            String msg = i18n.tr("Ausführung des Auftrages an {0} abgebrochen: {1}", new String[]{sepaUeberweisung.getGegenkontoName(), error.getMessage()});
            konto.addToProtokoll(msg, 2);
            isSelfException = true;
            throw new Exception(msg);
         } catch (Exception error) {
            String msg = i18n.tr("Fehler beim Ausführen des Auftrages an {0}: {1}", new String[]{sepaUeberweisung.getGegenkontoName(), error.getMessage()});
            konto.addToProtokoll(msg, 2);
            isSelfException = true;
            throw new Exception(msg);
         }

         sepaUeberweisung.setAusgefuehrt(true);
         Application.getMessagingFactory().sendMessage(new ObjectChangedMessage(sepaUeberweisung));
         konto.addToProtokoll(i18n.tr("SEPA-überweisung über Mashup ausgeführt an: {0}", sepaUeberweisung.getGegenkontoNummer()), 1);
         Logger.info("foreign transfer over mashup submitted successfully");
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
            Logger.error("Exception bei Job SepaUeberweisung! Stacktrace:\n", error);
            throw new Exception("Exception bei Job SepaUeberweisung! Fehlernachricht: " + error.getMessage());
         }
      }
   }
}
