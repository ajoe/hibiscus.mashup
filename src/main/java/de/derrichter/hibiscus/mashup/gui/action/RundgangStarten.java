/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Menüpunkt „Rundgang durch umgebaute Bankseiten…“.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.action;

import de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend;
import de.derrichter.hibiscus.mashup.diagnose.DiagnoseSammler;
import de.derrichter.hibiscus.mashup.gui.dialogs.RundgangFenster;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;

public class RundgangStarten implements Action {
   @Override
   public void handleAction(Object context) throws ApplicationException {
      SynchronizeSession abruf = ((BeanService)Application.getBootLoader().getBootable(BeanService.class)).get(WebSynchronizeBackend.class).getCurrentSession();
      if (abruf != null && abruf.getStatus() == ProgressMonitor.STATUS_RUNNING) {
         throw new ApplicationException("Bitte warten, bis der laufende Abruf fertig ist");
      }
      RundgangFenster.oeffne(GUI.getShell(), DiagnoseSammler.woerter());
   }
}
