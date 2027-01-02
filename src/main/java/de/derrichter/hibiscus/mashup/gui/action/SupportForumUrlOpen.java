/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Menüpunkt „Support“ – öffnet das homebanking-hilfe-Forum für Hibiscus und
 * damit auch für dieses Plugin im Standard-Browser.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.action;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.internal.action.Program;
import de.willuhn.jameica.messaging.StatusBarMessage;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;

/**
 * Menüpunkt „Support“: öffnet das Support-Forum auf homebanking-hilfe.de im Standard-Browser.
 */
public class SupportForumUrlOpen implements Action {
   /** Support-Forum (Fragen, Probleme, Rückmeldungen zum Plugin). */
   public static final String URL = "https://homebanking-hilfe.de/forum/index.php?f=33";

   @Override
   public void handleAction(Object context) throws ApplicationException {
      GUI.getDisplay().asyncExec(() -> {
         try {
            new Program().handleAction(URL);
         } catch (ApplicationException ae) {
            Application.getMessagingFactory().sendMessage(new StatusBarMessage(ae.getLocalizedMessage(), StatusBarMessage.TYPE_ERROR));
         }
      });
   }
}
