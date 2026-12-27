/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.19): Fenster nach einem fehlgeschlagenen Abruf mit dem Knopf „Problem melden…“.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.hibiscus.mashup.diagnose.DiagnoseSammler;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.system.Settings;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Shell;

/** Scheitern mehrere Abrufe nacheinander, nennt ein einziges Fenster alle. */
public final class FehlerFenster {
   private static final Settings EINSTELLUNGEN = new Settings(FehlerFenster.class);
   private static final int BREITE = 460;
   private static final int MAX_MELDUNG = 300;

   private static Shell offen;
   private static final Map<String, String> MELDUNGEN = new LinkedHashMap<>();

   private FehlerFenster() {
   }

   /** Ob das Fenster nach einem Fehler erscheint; einstellbar unter Datei → Einstellungen → Mashup. */
   public static boolean istAktiv() {
      return EINSTELLUNGEN.getBoolean("aktiv", true);
   }

   public static void setAktiv(boolean aktiv) {
      EINSTELLUNGEN.setAttribute("aktiv", aktiv);
   }

   /** Zeigt den Fehler an, ohne den Abruf aufzuhalten. */
   public static void zeige(String institut, String meldung) {
      Fenster.inOberflaeche(() -> {
         if (istAktiv()) {
            oeffne(GUI.getShell(), institut, meldung);
         }
      });
   }

   static Shell oeffne(Shell eltern, String institut, String meldung) {
      if (offen == null || offen.isDisposed()) {
         MELDUNGEN.clear();
      } else {
         offen.dispose();
      }
      String kurz = meldung.split("\n\\s+at |\n\nTipp:", 2)[0].trim();
      MELDUNGEN.put(institut, kurz.length() > MAX_MELDUNG ? kurz.substring(0, MAX_MELDUNG) + "…" : kurz);

      Shell fenster = Fenster.neu(eltern, "Abruf fehlgeschlagen", SWT.NONE);
      Fenster.text(fenster, MELDUNGEN.entrySet().stream().map(eintrag -> eintrag.getKey() + ":\n" + eintrag.getValue()).collect(Collectors.joining("\n\n")), BREITE);
      Fenster.text(
         fenster,
         "Stimmen die Zugangsdaten und klappt die Anmeldung im Browser, hat die Bank vermutlich ihre Seiten geändert. Dann hilft eine Meldung: "
            + "Das Plugin hat den Aufbau der Seite schon festgehalten, ohne Namen, Beträge und Kontonummern. Vor dem Absenden sehen Sie alles.",
         BREITE
      );
      Button aus = new Button(fenster, SWT.CHECK);
      aus.setText("Dieses Fenster nicht mehr zeigen");
      aus.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, false, false));
      aus.addListener(SWT.Selection, ereignis -> setAktiv(!aus.getSelection()));

      Composite knoepfe = Fenster.knopfzeile(fenster);
      Fenster.knopf(knoepfe, "Schließen", fenster::close);
      fenster.setDefaultButton(Fenster.knopf(knoepfe, "Problem melden…", () -> {
         fenster.close();
         BerichtFenster.oeffne(eltern, DiagnoseSammler.erstellen(), institut);
      }));
      offen = fenster;
      Fenster.oeffne(fenster);
      return fenster;
   }
}
