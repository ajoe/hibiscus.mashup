/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Menüpunkt „Diagnose-Bericht kopieren“ – legt einen anonymisierten Bericht für
 * Fehlermeldungen in die Zwischenablage. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.action;

import de.derrichter.hibiscus.mashup.diagnose.DiagnoseSammler;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.util.ApplicationException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.widgets.MessageBox;

/**
 * Menüpunkt „Diagnose-Bericht kopieren“: erstellt den {@code DiagnoseBericht} (Versionen, Mashup-Konten,
 * maskierte Warnungen und Fehler des Plugins) und legt ihn in die Zwischenablage – zum Einfügen in ein
 * GitHub-Issue. Es wird nichts gesendet.
 */
public class DiagnoseKopieren implements Action {
   @Override
   public void handleAction(Object context) throws ApplicationException {
      String bericht = DiagnoseSammler.erstellen();
      Clipboard zwischenablage = new Clipboard(GUI.getDisplay());
      try {
         zwischenablage.setContents(new Object[]{bericht}, new Transfer[]{TextTransfer.getInstance()});
      } finally {
         zwischenablage.dispose();
      }

      MessageBox hinweis = new MessageBox(GUI.getShell(), SWT.ICON_INFORMATION | SWT.OK);
      hinweis.setText("Diagnose-Bericht kopiert");
      hinweis.setMessage(
         "Der Diagnose-Bericht ist in der Zwischenablage.\n\n"
            + "Füge ihn im GitHub-Issue „Fehler beim Abruf“ in das Feld „Diagnose-Bericht“ ein.\n\n"
            + "IBAN, E-Mail-Adressen, Beträge, lange Nummern und dein Benutzername sind ersetzt. Namen in "
            + "Fehlermeldungen kann das Plugin nicht erkennen – bitte den Text vor dem Absenden durchsehen."
      );
      hinweis.open();
   }
}
