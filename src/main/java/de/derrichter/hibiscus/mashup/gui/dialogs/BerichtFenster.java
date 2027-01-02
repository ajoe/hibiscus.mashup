/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): zeigt einen Bericht zur Durchsicht und hilft, ihn auf GitHub zu melden.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.hibiscus.mashup.MashupSettings;
import de.derrichter.hibiscus.mashup.diagnose.MeldeAdresse;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.willuhn.jameica.gui.internal.action.Program;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.eclipse.swt.SWT;
import org.eclipse.swt.dnd.Clipboard;
import org.eclipse.swt.dnd.TextTransfer;
import org.eclipse.swt.dnd.Transfer;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.FileDialog;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;

/** Der Text ist bearbeitbar. Gesendet wird nichts: Der Bericht geht in die Zwischenablage oder in eine Datei, einfügen muss ihn der Nutzer selbst. */
public final class BerichtFenster {
   private static final int BREITE = 760;
   private static final int HOEHE = 420;
   /** GitHub nimmt höchstens 65.536 Zeichen je Beitrag an, das Formular braucht auch Platz. */
   private static final int MAX_ZWISCHENABLAGE = 60_000;
   private static final DateTimeFormatter DATEINAME = DateTimeFormatter.ofPattern("yyyy-MM-dd-HHmm", Locale.GERMANY);

   private final String institut;
   private final Shell fenster;
   private Text bericht;
   private Label hinweis;

   private BerichtFenster(Shell eltern, String institut) {
      this.institut = institut;
      this.fenster = Fenster.neu(eltern, MashupSettings.i18n().tr("bericht.titel"), SWT.RESIZE | SWT.MAX); // Fork 1.0.28: Plugin-i18n
   }

   /** Öffnet das Fenster; {@code institut} ist leer, wenn es keins gibt. Nur aus der Oberfläche aufrufen. */
   public static Shell oeffne(Shell eltern, String text, String institut) {
      BerichtFenster bericht = new BerichtFenster(eltern, institut);
      bericht.baue(text);
      Fenster.oeffne(bericht.fenster);
      return bericht.fenster;
   }

   private void baue(String text) {
      Fenster.text(
         this.fenster,
         MashupSettings.i18n().tr("bericht.hinweis"), // Fork 1.0.28: Plugin-i18n
         BREITE
      );
      this.bericht = new Text(this.fenster, SWT.MULTI | SWT.BORDER | SWT.V_SCROLL | SWT.H_SCROLL);
      this.bericht.setText(text);
      GridData platz = new GridData(SWT.FILL, SWT.FILL, true, true);
      platz.widthHint = SWTUtil.scaledPxWidthDPI(BREITE);
      platz.heightHint = SWTUtil.scaledPxWidthDPI(HOEHE);
      this.bericht.setLayoutData(platz);
      baueErsetzen();

      this.hinweis = Fenster.text(
         this.fenster,
         text.length() > MAX_ZWISCHENABLAGE
            ? MashupSettings.i18n().tr("bericht.zu.lang")
            : MashupSettings.i18n().tr("bericht.einfuegen") + " " + (this.institut.isEmpty() ? MashupSettings.i18n().tr("bericht.versionen") : MashupSettings.i18n().tr("bericht.institut.versionen")) + " " + MashupSettings.i18n().tr("bericht.dort.eingetragen"),
         BREITE
      );
      Composite knoepfe = Fenster.knopfzeile(this.fenster);
      Fenster.knopf(knoepfe, MashupSettings.i18n().tr("bericht.schliessen"), this.fenster::close); // Fork 1.0.28
      Fenster.knopf(knoepfe, MashupSettings.i18n().tr("bericht.speichern"), this::speichere);
      Composite kopieren = Fenster.knopfzeile(this.fenster); // Fork 1.0.28: Kopieren in eigener Zeile
       Fenster.knopf(kopieren, MashupSettings.i18n().tr("bericht.kopieren.vorhandene"), () -> kopiereUndOeffne(MeldeAdresse.vorhandene(this.institut)));
      this.fenster.setDefaultButton(Fenster.knopf(kopieren, MashupSettings.i18n().tr("bericht.kopieren.neu"), () -> kopiereUndOeffne(MeldeAdresse.neu(this.institut))));
   }

   private void baueErsetzen() {
      Composite zeile = new Composite(this.fenster, SWT.NONE);
      zeile.setLayout(new GridLayout(3, false));
      zeile.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
      new Label(zeile, SWT.NONE).setText(MashupSettings.i18n().tr("bericht.entfernen.label"));
      Text wort = new Text(zeile, SWT.BORDER);
      wort.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
      Fenster.knopf(zeile, MashupSettings.i18n().tr("bericht.entfernen"), () -> {
         this.bericht.setText(entferne(this.bericht.getText(), wort.getText()));
         wort.setText("");
      });
   }

   static String entferne(String text, String wort) {
      return wort.isBlank() ? text
         : Pattern.compile(Pattern.quote(wort.trim()), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(text).replaceAll(Matcher.quoteReplacement("[entfernt]"));
   }

   private void kopiereUndOeffne(String adresse) {
      if (this.bericht.getText().length() <= MAX_ZWISCHENABLAGE) {
         Clipboard zwischenablage = new Clipboard(this.fenster.getDisplay());
         try {
            zwischenablage.setContents(new Object[]{this.bericht.getText()}, new Transfer[]{TextTransfer.getInstance()});
         } finally {
            zwischenablage.dispose();
         }
         melde("Der Bericht ist kopiert. Bitte auf GitHub einfügen (Strg+V, am Mac Cmd+V).");
      } else {
         speichere();
      }
      try {
         new Program().handleAction(adresse);
      } catch (ApplicationException nichtGeoeffnet) {
         melde("Der Browser ließ sich nicht öffnen: " + nichtGeoeffnet.getMessage());
      }
   }

   private void speichere() {
      FileDialog dialog = new FileDialog(this.fenster, SWT.SAVE);
      dialog.setFilterPath(FileSysUtils.getUsersDesktop());
      dialog.setFileName("mashup-bericht-" + LocalDateTime.now().format(DATEINAME) + ".txt");
      dialog.setOverwrite(true);
      String ziel = dialog.open();
      if (ziel == null) {
         return;
      }
      try {
         Files.writeString(Path.of(ziel), this.bericht.getText());
         melde("Gespeichert: " + ziel);
      } catch (IOException nichtGespeichert) {
         Logger.error("Bericht nicht gespeichert", nichtGespeichert);
         melde("Speichern fehlgeschlagen: " + nichtGespeichert.getMessage());
      }
   }

   private void melde(String text) {
      this.hinweis.setText(text);
      this.fenster.layout();
   }
}
