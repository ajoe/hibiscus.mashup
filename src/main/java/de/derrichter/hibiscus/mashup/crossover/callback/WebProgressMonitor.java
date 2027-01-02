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
package de.derrichter.hibiscus.mashup.crossover.callback;

import de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;

public class WebProgressMonitor {
   public static void log(String message) {
      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      Logger.trace("MonitorLog-Invoke eingegangen - BeanService: " + service.toString());
      SynchronizeSession session = service.get(WebSynchronizeBackend.class).getCurrentSession();
      Logger.trace("MonitorLog-Invoke eingegangen - SynchronizeSession: ");
      if (session != null) {
         ProgressMonitor monitor = session.getProgressMonitor();
         monitor.log(message);
      } else {
         Logger.warn("SynchronizeSession ist null; daher kann keine MonitorLog ausgegeben werden");
      }
   }

   public static void setPercentComplete(int prozent) {
      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      SynchronizeSession session = service.get(WebSynchronizeBackend.class).getCurrentSession();
      if (session != null) {
         ProgressMonitor monitor = session.getProgressMonitor();
         Logger.trace("MonitorLog-Fortschritt wird per Invoke auf '" + prozent + "' Prozent gesetzt");
         monitor.setPercentComplete(prozent);
      } else {
         Logger.warn("SynchronizeSession ist null; daher kann kein Monitor-Fortschritt ausgegeben werden");
      }
   }
}
