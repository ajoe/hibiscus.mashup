/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Grundlage für die eigenständigen Fenster zu Fehlermeldung, Diagnose-Bericht und Rundgang.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/** Die Fenster sind nicht modal, damit weitere Abrufe weiterlaufen und Hibiscus bedienbar bleibt. */
final class Fenster {
   private Fenster() {
   }

   /** Führt etwas in der Oberfläche aus. Ohne Oberfläche (Server, Tests) passiert nichts, ein Fehler darin kommt nur ins Log. */
   static void inOberflaeche(Runnable aktion) {
      Display anzeige;
      try {
         anzeige = Application.inServerMode() ? null : GUI.getDisplay();
      } catch (Throwable keineOberflaeche) { // NOPMD - ohne laufendes Jameica wirft GUI je nach Lage verschiedene Fehler
         return;
      }
      if (anzeige != null && !anzeige.isDisposed()) {
         anzeige.asyncExec(() -> {
            try {
               aktion.run();
            } catch (RuntimeException fehler) { // NOPMD - ein Fehler in einem Hinweisfenster darf Jameica nicht stören
               Logger.error("Fenster nicht angezeigt", fehler);
            }
         });
      }
   }

   static Shell neu(Shell eltern, String titel, int stil) {
      Shell fenster = new Shell(eltern, SWT.SHELL_TRIM & ~SWT.MIN & ~SWT.MAX & ~SWT.RESIZE | stil);
      fenster.setText(titel);
      fenster.setLayout(new GridLayout(1, false));
      return fenster;
   }

   static Label text(Composite eltern, String text, int breite) {
      Label label = GUI.getStyleFactory().createLabel(eltern, SWT.WRAP); // Fork 1.0.28: Standard-Font wie in Hibiscus
      label.setText(text);
      GridData platz = new GridData(SWT.FILL, SWT.BEGINNING, true, false);
      platz.widthHint = SWTUtil.scaledPxWidthDPI(breite);
      label.setLayoutData(platz);
      return label;
   }

   static Composite knopfzeile(Composite eltern) {
      Composite zeile = new Composite(eltern, SWT.NONE);
      RowLayout layout = new RowLayout(); // Fork 1.0.28: umbrechen statt überlaufen, Abstand statt Leerzeichen in Beschriftungen
      layout.wrap = true;
      layout.spacing = 8;
      zeile.setLayout(layout);
      zeile.setLayoutData(new GridData(SWT.END, SWT.END, true, false));
      return zeile;
   }

   static Button knopf(Composite zeile, String beschriftung, Runnable aktion) {
      Button knopf = GUI.getStyleFactory().createButton(zeile); // Fork 1.0.28: Standard-Button wie in Hibiscus
      knopf.setText(beschriftung);
      knopf.addListener(SWT.Selection, ereignis -> aktion.run());
      return knopf;
   }

   static void oeffne(Shell fenster) {
      fenster.pack();
      Rectangle mitte = fenster.getParent() instanceof Shell eltern ? eltern.getBounds() : fenster.getDisplay().getPrimaryMonitor().getBounds();
      Point groesse = fenster.getSize();
      fenster.setLocation(mitte.x + (mitte.width - groesse.x) / 2, mitte.y + (mitte.height - groesse.y) / 2);
      fenster.open();
   }
}
