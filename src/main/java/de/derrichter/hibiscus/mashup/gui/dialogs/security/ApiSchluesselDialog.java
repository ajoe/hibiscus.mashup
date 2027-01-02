/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Fenster zum Einrichten eines API-Schlüssels. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs.security;

import de.derrichter.hibiscus.mashup.MashupSettings;
import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.internal.action.Program;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.layout.RowLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

/** Zeigt den öffentlichen Schlüssel zum Kopieren und fragt nach dem API-Schlüssel, den die Bank dafür ausstellt. */
public final class ApiSchluesselDialog extends AbstractDialog<String> {
   private static final int BREITE = 620;
   private static final int ZEILEN = 4;

   private final String erklaerung;
   private final String oeffentlicherSchluessel;
   private final String anleitung;
   private final int mindestlaenge;
   private final int hoechstlaenge;
   private Label hinweis;
   private String eingabe;

   /** @param anleitung Adresse der Anleitung der Bank */
   public ApiSchluesselDialog(String titel, String erklaerung, String oeffentlicherSchluessel, String anleitung, int mindestlaenge, int hoechstlaenge) {
      super(POSITION_CENTER);
      setTitle(titel);
      this.erklaerung = erklaerung;
      this.oeffentlicherSchluessel = oeffentlicherSchluessel;
      this.anleitung = anleitung;
      this.mindestlaenge = mindestlaenge;
      this.hoechstlaenge = hoechstlaenge;
   }

   @Override
   protected void paint(Composite eltern) {
      Composite flaeche = new Composite(eltern, SWT.NONE);
      flaeche.setLayout(new GridLayout(1, false));
      flaeche.setLayoutData(new GridData(SWT.FILL, SWT.FILL, true, true));
      text(flaeche, this.erklaerung);

      text(flaeche, MashupSettings.i18n().tr("api.schluessel.label"));
      Text schluessel = GUI.getStyleFactory().createText(flaeche, SWT.MULTI | SWT.READ_ONLY); // Fork 1.0.28: Standard-Font (createText setzt BORDER selbst)
      schluessel.setText(this.oeffentlicherSchluessel);
      GridData platz = breite();
      platz.heightHint = ZEILEN * schluessel.getLineHeight();
      schluessel.setLayoutData(platz);
      Composite hilfen = knopfzeile(flaeche, SWT.BEGINNING);
      knopf(hilfen, MashupSettings.i18n().tr("api.schluessel.kopieren"), this::kopiere);
      knopf(hilfen, MashupSettings.i18n().tr("api.schluessel.anleitung"), this::oeffneAnleitung);

      text(flaeche, MashupSettings.i18n().tr("api.schluessel.feld"));
      Text feld = GUI.getStyleFactory().createText(flaeche, SWT.SINGLE | SWT.PASSWORD); // Fork 1.0.28: Standard-Font (createText setzt BORDER selbst)
      feld.setLayoutData(breite());
      this.hinweis = text(flaeche, "");

      Composite knoepfe = knopfzeile(flaeche, SWT.END);
      knopf(knoepfe, MashupSettings.i18n().tr("api.schluessel.abbrechen"), () -> {
         throw new OperationCanceledException("Einrichten des API-Schlüssels abgebrochen");
      });
      getShell().setDefaultButton(knopf(knoepfe, MashupSettings.i18n().tr("api.schluessel.uebernehmen"), () -> uebernimm(feld.getText())));
      feld.setFocus();
   }

   private void uebernimm(String text) {
      String schluessel = text.trim();
      if (istBrauchbar(schluessel, this.mindestlaenge, this.hoechstlaenge)) {
         this.eingabe = schluessel;
         close();
      } else {
         this.hinweis.setText(MashupSettings.i18n().tr("api.schluessel.fehler"));
      }
   }

   /** Der Schlüssel geht in den Kopf jeder Anfrage, dort sind nur sichtbare ASCII-Zeichen erlaubt. */
   static boolean istBrauchbar(String schluessel, int mindestlaenge, int hoechstlaenge) {
      return schluessel.length() >= mindestlaenge && schluessel.length() <= hoechstlaenge && schluessel.chars().allMatch(z -> z > ' ' && z <= '~');
   }

   private void kopiere() {
      Clipboard zwischenablage = new Clipboard(getDisplay());
      try {
         zwischenablage.setContents(new Object[]{this.oeffentlicherSchluessel}, new Transfer[]{TextTransfer.getInstance()});
      } finally {
         zwischenablage.dispose();
      }
      this.hinweis.setText(MashupSettings.i18n().tr("api.schluessel.kopiert"));
   }

   private void oeffneAnleitung() {
      try {
         new Program().handleAction(this.anleitung);
      } catch (ApplicationException nichtGeoeffnet) {
         Logger.error("Anleitung nicht geöffnet", nichtGeoeffnet);
         this.hinweis.setText(MashupSettings.i18n().tr("api.schluessel.browser.fehler") + " " + this.anleitung);
      }
   }

   private static GridData breite() {
      GridData platz = new GridData(SWT.FILL, SWT.BEGINNING, true, false);
      platz.widthHint = SWTUtil.scaledPxWidthDPI(BREITE);
      return platz;
   }

   private static Label text(Composite eltern, String text) {
      Label label = GUI.getStyleFactory().createLabel(eltern, SWT.WRAP); // Fork 1.0.28: Standard-Font wie in Hibiscus
      label.setText(text);
      label.setLayoutData(breite());
      return label;
   }

   private static Composite knopfzeile(Composite eltern, int seite) {
      Composite zeile = new Composite(eltern, SWT.NONE);
      zeile.setLayout(new RowLayout());
      zeile.setLayoutData(new GridData(seite, SWT.CENTER, true, false));
      return zeile;
   }

   private static Button knopf(Composite zeile, String beschriftung, Runnable aktion) {
      Button knopf = GUI.getStyleFactory().createButton(zeile); // Fork 1.0.28: Standard-Button wie in Hibiscus
      knopf.setText(beschriftung);
      knopf.addListener(SWT.Selection, ereignis -> aktion.run());
      return knopf;
   }

   @Override
   protected String getData() {
      return this.eingabe;
   }
}
