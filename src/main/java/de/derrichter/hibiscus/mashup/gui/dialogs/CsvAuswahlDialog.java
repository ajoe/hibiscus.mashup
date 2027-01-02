/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Fragt während eines Abrufs nach einer CSV-Datei, die der Nutzer selbst bei der Bank heruntergeladen hat. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.hibiscus.mashup.MashupSettings;
import de.willuhn.jameica.gui.internal.action.Program;
import de.willuhn.util.ApplicationException;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Function;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

/** Das Ergebnis ist {@code null}, wenn der Nutzer das Fenster schließt. */
public final class CsvAuswahlDialog extends AbstractDialog<CsvAuswahlDialog.Auswahl> {
   private static final int BREITE = 520;

   private final String anleitung;
   private final String adresse;
   private final Pruefung pruefung;
   private final Function<String, BigDecimal> betragLeser;
   private Label stand;
   private Text betrag;
   private Button uebernehmen;
   private Path datei;
   private Auswahl auswahl;

   /** @param betrag {@code null}, wenn der Nutzer nichts eingetragen hat */
   public record Auswahl(Path datei, BigDecimal betrag) {
   }

   /** Beschreibt den Inhalt der Datei; eine {@link IllegalArgumentException} nennt dem Nutzer den Grund, warum sie nicht passt. */
   @FunctionalInterface
   public interface Pruefung {
      String beschreibe(Path datei) throws IOException;
   }

   public CsvAuswahlDialog(String titel, String anleitung, String adresse, Pruefung pruefung, Function<String, BigDecimal> betragLeser) {
      super(POSITION_CENTER);
      this.setTitle(titel);
      this.anleitung = anleitung;
      this.adresse = adresse;
      this.pruefung = pruefung;
      this.betragLeser = betragLeser;
   }

   /** Hibiscus bleibt bedienbar, während der Nutzer im Browser ist. */
   @Override
   protected boolean isModeless() {
      return true;
   }

   @Override
   protected void paint(Composite eltern) {
      Fenster.text(eltern, this.anleitung, BREITE);
      Composite schritte = Fenster.knopfzeile(eltern);
      schritte.setLayoutData(new GridData(SWT.BEGINNING, SWT.CENTER, true, false));
      Fenster.knopf(schritte, MashupSettings.i18n().tr("csv.bank.seite"), this::oeffneBank);
      Fenster.knopf(schritte, MashupSettings.i18n().tr("csv.datei.auswaehlen"), this::waehle);
      this.stand = Fenster.text(eltern, MashupSettings.i18n().tr("csv.noch.keine") + "\n ", BREITE);
      Fenster.text(eltern, MashupSettings.i18n().tr("csv.betrag.hinweis"), BREITE);
      this.betrag = new Text(eltern, SWT.BORDER);
      this.betrag.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
       this.betrag.setFocus(); // Fork 1.0.28: Eingabefeld sofort bedienbar
      Composite knoepfe = Fenster.knopfzeile(eltern);
      Fenster.knopf(knoepfe, MashupSettings.i18n().tr("csv.abbrechen"), this::close);
      this.uebernehmen = Fenster.knopf(knoepfe, MashupSettings.i18n().tr("csv.umsatz.uebernehmen"), this::uebernimm);
      this.uebernehmen.setEnabled(false);
   }

   private void oeffneBank() {
      try {
         new Program().handleAction(this.adresse);
      } catch (ApplicationException nichtGeoeffnet) {
         melde(MashupSettings.i18n().tr("csv.browser.fehler") + " " + this.adresse);
      }
   }

   private void waehle() {
      FileDialog dialog = new FileDialog(this.getShell(), SWT.OPEN);
      dialog.setText(MashupSettings.i18n().tr("csv.datei.titel"));
      dialog.setFilterExtensions(new String[]{"*.csv;*.CSV", "*.*"});
      Path downloads = Path.of(System.getProperty("user.home"), "Downloads");
      if (Files.isDirectory(downloads)) {
         dialog.setFilterPath(downloads.toString());
      }
      String gewaehlt = dialog.open();
      if (gewaehlt == null) {
         return;
      }
      this.datei = null;
      try {
         Path kandidat = Path.of(gewaehlt);
         melde(kandidat.getFileName() + "\n" + this.pruefung.beschreibe(kandidat));
         this.datei = kandidat;
      } catch (IOException nichtLesbar) {
         melde("Die Datei ließ sich nicht lesen (" + nichtLesbar.getClass().getSimpleName() + ")");
      } catch (IllegalArgumentException unpassend) {
         melde(unpassend.getMessage());
      }
      this.uebernehmen.setEnabled(this.datei != null);
   }

   private void uebernimm() {
      String eingabe = this.betrag.getText();
      try {
         this.auswahl = new Auswahl(this.datei, eingabe.isBlank() ? null : this.betragLeser.apply(eingabe));
         this.close();
      } catch (IllegalArgumentException keinBetrag) {
         melde(MashupSettings.i18n().tr("csv.betrag.fehler"));
         this.betrag.setFocus();
      }
   }

   private void melde(String text) {
      this.stand.setText(text);
      this.getShell().layout(true, true);
      this.getShell().pack();
   }

   @Override
   protected Auswahl getData() {
      return this.auswahl;
   }
}
