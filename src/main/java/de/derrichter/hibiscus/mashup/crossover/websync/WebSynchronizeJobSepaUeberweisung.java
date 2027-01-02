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
package de.derrichter.hibiscus.mashup.crossover.websync;

import de.derrichter.finance.websync.connector.AddonKonflikt;
import de.derrichter.hibiscus.mashup.crossover.interact.KontoSyncHandler;
import de.derrichter.hibiscus.mashup.crossover.interact.MashupChecker;
import de.derrichter.hibiscus.mashup.diagnose.DiagnoseBericht;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.willuhn.jameica.hbci.messaging.ObjectChangedMessage;
import de.willuhn.jameica.hbci.rmi.AuslandsUeberweisung;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobSepaUeberweisung;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import java.util.Arrays;
import javax.annotation.Resource;

public class WebSynchronizeJobSepaUeberweisung extends SynchronizeJobSepaUeberweisung implements WebSynchronizeJob {
   @Resource
   private WebSynchronizeBackend backend = null;

   @Override
   public void execute(ProgressMonitor monitor) throws Exception {
      boolean isSelfException = false;

      try {
         Konto konto = this.getKonto();
         Fehlerstelle.beginne(); // Fork 1.0.19: für den Diagnose-Bericht festhalten, woran ein Auftrag scheitert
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
         } catch (Exception | LinkageError error) { // Fork 1.0.20: auch LinkageError, sonst bliebe der Auftrag ohne Meldung hängen (Issue #40)
            // Fork 1.0.19: Bericht ergänzen und Fenster „Problem melden“ zeigen; der Empfänger bleibt darin geheim
            String meldung = AddonKonflikt.meldung(error);
            Fehlerstelle.melde(
               konto, institut.getLongName(), meldung, Arrays.asList(sepaUeberweisung.getGegenkontoName(), sepaUeberweisung.getZweck())
            );
            String msg = i18n.tr("Fehler beim Ausführen des Auftrages an {0}: {1}", new String[]{sepaUeberweisung.getGegenkontoName(), meldung});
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
               // Fork 1.0.12: Hinweis verweist auf GitHub-Issues und den Diagnose-Bericht statt auf Forum und Download von derrichter.de
               errMsg = errMsg + DiagnoseBericht.HINWEIS_BEI_FEHLER;
            }

            throw new Exception(errMsg);
         } else {
            Logger.error("Exception bei Job SepaUeberweisung! Stacktrace:\n", error);
            throw new Exception("Exception bei Job SepaUeberweisung! Fehlernachricht: " + error.getMessage());
         }
      }
   }
}
