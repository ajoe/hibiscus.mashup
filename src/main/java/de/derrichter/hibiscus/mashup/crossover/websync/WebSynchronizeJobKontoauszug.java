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
import de.willuhn.jameica.hbci.SynchronizeOptions;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.jobs.SynchronizeJobKontoauszug;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import java.util.List;
import javax.annotation.Resource;

public class WebSynchronizeJobKontoauszug extends SynchronizeJobKontoauszug implements WebSynchronizeJob {
   @Resource
   private WebSynchronizeBackend backend = null;

   @Override
   public void execute(ProgressMonitor monitor) throws Exception {
      boolean isSelfException = false;

      try {
         Konto konto = (Konto)this.getContext("ctx.entity");
         Fehlerstelle.beginne(); // Fork 1.0.19: für den Diagnose-Bericht festhalten, woran ein Abruf scheitert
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
         } catch (Exception | LinkageError error) { // Fork 1.0.20: auch LinkageError, sonst blieb der Abruf ohne Meldung hängen (Issue #40)
            // Fork 1.0.19: Bericht ergänzen und Fenster „Problem melden“ zeigen
            String meldung = AddonKonflikt.meldung(error);
            Fehlerstelle.melde(konto, institut.getLongName(), meldung, List.of());
            isSelfException = true;
            throw new Exception(meldung);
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
               // Fork 1.0.12: Hinweis verweist auf GitHub-Issues und den Diagnose-Bericht statt auf Forum und Download von derrichter.de
               errMsg = errMsg + DiagnoseBericht.HINWEIS_BEI_FEHLER;
            }

            throw new Exception(errMsg);
         } else {
            Logger.error("Exception bei Job Kontoauszugsabruf! Stacktrace:\n", error);
            throw new Exception("Exception bei Job Kontoauszugsabruf! Fehlernachricht: " + error.getMessage());
         }
      }
   }
}
