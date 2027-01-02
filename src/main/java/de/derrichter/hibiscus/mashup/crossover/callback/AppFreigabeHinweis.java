/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Hinweisfenster, solange eine Bank auf die Freigabe in ihrer App wartet. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.callback;

import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.logging.Logger;
import org.eclipse.swt.SWT;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;

/**
 * Nicht-modales Fenster „Bitte in der App bestätigen“ (Issue #28). Es blockiert den Abruf nicht, schließt sich mit
 * {@link #close()} von selbst und meldet über {@link #istAbgebrochen()}, ob der Nutzer abgebrochen hat. Ohne Oberfläche
 * (Tests, Server-Modus) passiert nichts.
 */
public final class AppFreigabeHinweis implements AutoCloseable {
   private final Display anzeige;
   private volatile Shell fenster;
   private volatile boolean abgebrochen;
   private volatile boolean geschlossen;

   private AppFreigabeHinweis(Display anzeige) {
      this.anzeige = anzeige;
   }

   /** Zeigt das Fenster; wirft nie, damit ein Fehler der Oberfläche den Abruf nicht stört. */
   public static AppFreigabeHinweis zeige(String titel, String text, String logo) {
      AppFreigabeHinweis hinweis = new AppFreigabeHinweis(anzeige());
      if (hinweis.anzeige != null) {
         hinweis.anzeige.asyncExec(() -> hinweis.oeffne(titel, text, logo));
      }
      return hinweis;
   }

   private static Display anzeige() {
      try {
         Display anzeige = GUI.getDisplay();
         return anzeige == null || anzeige.isDisposed() ? null : anzeige;
      } catch (Throwable keineOberflaeche) { // NOPMD - ohne laufendes Jameica (Tests) wirft GUI je nach Lage verschiedene Fehler
         return null;
      }
   }

   private void oeffne(String titel, String text, String logo) {
      if (this.geschlossen) {
         return;
      }
      try {
         Shell eltern = GUI.getShell();
         Shell neu = new Shell(eltern, SWT.DIALOG_TRIM | SWT.ON_TOP);
         neu.setText(titel);
         neu.setLayout(new GridLayout(2, false));
         if (logo != null) {
            Label bild = GUI.getStyleFactory().createLabel(neu, SWT.NONE); // Fork 1.0.28: Standard-Font wie in Hibiscus
            bild.setImage(SWTUtil.getImage(logo));
            bild.setLayoutData(new GridData(SWT.BEGINNING, SWT.BEGINNING, false, false));
         }
         Label beschriftung = GUI.getStyleFactory().createLabel(neu, SWT.WRAP); // Fork 1.0.28: Standard-Font wie in Hibiscus
         beschriftung.setText(text);
         GridData breite = new GridData(SWT.FILL, SWT.CENTER, true, false, logo == null ? 2 : 1, 1);
         breite.widthHint = de.derrichter.hibiscus.mashup.utils.SWTUtil.scaledPxWidthDPI(380);
         beschriftung.setLayoutData(breite);
         Button abbrechen = GUI.getStyleFactory().createButton(neu); // Fork 1.0.28: Standard-Button wie in Hibiscus
         abbrechen.setText("Abbrechen");
         abbrechen.setLayoutData(new GridData(SWT.END, SWT.CENTER, true, false, 2, 1));
         abbrechen.addListener(SWT.Selection, e -> neu.close());
         neu.addListener(SWT.Close, e -> this.abgebrochen = true); // nur Abbrechen und das Schließkreuz, nicht close()
         neu.pack();
         Rectangle mitte = eltern != null ? eltern.getBounds() : this.anzeige.getPrimaryMonitor().getBounds();
         Point groesse = neu.getSize();
         neu.setLocation(mitte.x + (mitte.width - groesse.x) / 2, mitte.y + (mitte.height - groesse.y) / 2);
         neu.open();
         neu.forceActive();
         this.fenster = neu;
      } catch (RuntimeException fehler) { // NOPMD - ein Fehler der Oberfläche darf den Bankabruf nicht abbrechen
         Logger.error("Hinweisfenster zur App-Freigabe nicht angezeigt", fehler);
      }
   }

   /** Ob der Nutzer das Fenster mit „Abbrechen“ oder dem Schließkreuz geschlossen hat. */
   public boolean istAbgebrochen() {
      return this.abgebrochen;
   }

   @Override
   public void close() {
      this.geschlossen = true;
      if (this.anzeige != null && !this.anzeige.isDisposed()) {
         this.anzeige.asyncExec(() -> {
            Shell offen = this.fenster;
            if (offen != null && !offen.isDisposed()) {
               offen.dispose();
            }
         });
      }
   }
}
