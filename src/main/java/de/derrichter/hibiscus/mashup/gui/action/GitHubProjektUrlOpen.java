/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: öffnet die Projektseite des Forks auf GitHub (Releases, Issues, Quelltext).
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
 * Menüpunkt „Projektseite auf GitHub“: öffnet die Seite des Forks im Standard-Browser.
 */
public class GitHubProjektUrlOpen implements Action {
   /** Projektseite des Forks (Releases, Issues, Quelltext). */
   public static final String URL = "https://github.com/ajoe/hibiscus.mashup/";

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
