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
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.crossover.utils.SyncPropertiesHelper;
import de.derrichter.hibiscus.mashup.utils.SysUtils;
import de.willuhn.jameica.hbci.rmi.AuslandsUeberweisung;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public abstract class KontoSyncHandler {
   public abstract String getLongName();

   public abstract String getShortName();

   public void run(Konto konto, ProgressMonitor monitor, boolean ctx_saldo, boolean ctx_umsatz) throws ApplicationException {
      this.handlePropertiesChanges(konto);
   }

   public void run(Konto konto, AuslandsUeberweisung sepaJob, ProgressMonitor monitor) throws ApplicationException {
   }

   public boolean isSupported(Konto konto) throws ApplicationException, RemoteException {
      return SysUtils.hasRightKontoType(konto);
   }

   public List<String> insertProperties(Konto konto) {
      this.handlePropertiesChanges(konto);
      List<String> result = new ArrayList<>();
      result.addAll(SyncPropertiesHelper.insertProperties());
      return result;
   }

   protected void handlePropertiesChanges(Konto konto) {
      try {
         int version = Integer.parseInt(konto.getMeta("mashupversion", "0"));
         List<String[]> changes = this.getPropertiesChanges(version);
         if (changes != null && changes.size() > 0) {
            Logger.warn("Passe Properties an ...");

            for (String[] change : changes) {
               if (!change[1].isEmpty()) {
                  String wert = konto.getMeta(change[0], null);
                  konto.setMeta(change[1], wert);
               }

               konto.setMeta(change[0], null);
               konto.setMeta("mashupversion", change[2]);
            }
         }
      } catch (RemoteException e) {
         Logger.error("Fehler beim Aktualisieren der Properties (Mashup)", e);
         e.printStackTrace();
      }
   }

   public void debug(List<String> seiten, Konto konto) throws RemoteException {
      SysUtils.debug(SysUtils.getWorkingDir(HibiscusMashup.class), this.getLongName(), konto.getMeta("zusätzliche Optionen", ""), seiten);
   }

   public List<String[]> getPropertiesChanges(int version) {
      return null;
   }
}
