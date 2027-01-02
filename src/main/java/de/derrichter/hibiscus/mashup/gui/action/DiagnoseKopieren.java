/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Menüpunkt „Diagnose-Bericht“ – zeigt einen anonymisierten Bericht für
 * Fehlermeldungen (seit 1.0.19 mit Durchsicht). Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.action;

import de.derrichter.hibiscus.mashup.diagnose.DiagnoseSammler;
import de.derrichter.hibiscus.mashup.gui.dialogs.BerichtFenster;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.util.ApplicationException;

/** Zeigt den Diagnose-Bericht zur Durchsicht; von dort geht er in die Zwischenablage, in eine Datei oder ins Formular auf GitHub. */
public class DiagnoseKopieren implements Action {
   @Override
   public void handleAction(Object context) throws ApplicationException {
      BerichtFenster.oeffne(GUI.getShell(), DiagnoseSammler.erstellen(), "");
   }
}
