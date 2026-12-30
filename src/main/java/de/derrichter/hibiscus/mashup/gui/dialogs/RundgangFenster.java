/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.19): Fenster zum Rundgang durch umgebaute Bankseiten: Adresse wählen, aufzeichnen, Ergebnis ansehen.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.BrowserOptions;
import de.derrichter.finance.websync.utils.aufbau.Anonym;
import de.derrichter.finance.websync.utils.aufbau.Rundgang;
import de.derrichter.hibiscus.mashup.diagnose.DiagnoseSammler;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.willuhn.logging.Logger;
import java.net.URI;
import java.nio.file.Path;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import org.openqa.selenium.remote.UnreachableBrowserException;

/** Der Browser gehört dem Nutzer, das Plugin schaut nur zu. Alle Zugriffe auf den Browser laufen nacheinander in {@link #helfer}. */
public final class RundgangFenster {
   private static final int BREITE = 460;
   private static final long PAUSE_MS = 1000L;

   private final Shell eltern;
   private final Shell fenster;
   private final Collection<String> namen;
   private final ScheduledExecutorService helfer = Executors.newSingleThreadScheduledExecutor(aufgabe -> {
      Thread faden = new Thread(aufgabe, "mashup-rundgang");
      faden.setDaemon(true);
      return faden;
   });
   private Label stand;
   private Button festhalten;
   private Button fertig;
   private WebDriver browser;
   private Rundgang rundgang;
   private boolean beendet;

   private RundgangFenster(Shell eltern, Collection<String> namen) {
      this.eltern = eltern;
      this.namen = namen;
      this.fenster = Fenster.neu(eltern, "Rundgang durch die Seiten der Bank", SWT.NONE);
   }

   /** Fragt nach der Adresse der Bank. Nur aus der Oberfläche aufrufen. */
   public static Shell oeffne(Shell eltern, Collection<String> namen) {
      RundgangFenster rundgang = new RundgangFenster(eltern, namen);
      rundgang.frageAdresse(Fehlerstelle.bankadresse());
      Fenster.oeffne(rundgang.fenster);
      return rundgang.fenster;
   }

   private void frageAdresse(String vorschlag) {
      Fenster.text(
         this.fenster,
         "Wenn eine Bank ihre Seiten umgebaut hat, hilft ein Rundgang: Sie bedienen die Bank im Browser wie gewohnt, das Plugin zeichnet nur den Aufbau der "
            + "Seiten auf. Eingaben wie Passwort und TAN liest es nicht, Namen, Beträge und Nummern ersetzt es. Am Ende sehen Sie alles, bevor Sie es weitergeben.\n\n"
            + "Bitte solange keinen Abruf starten. Adresse der Anmeldeseite:",
         BREITE
      );
      Text adresse = new Text(this.fenster, SWT.BORDER);
      adresse.setText(vorschlag.isEmpty() ? "https://" : vorschlag);
      adresse.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
      Label fehler = Fenster.text(this.fenster, "", BREITE);
      Composite knoepfe = Fenster.knopfzeile(this.fenster);
      Fenster.knopf(knoepfe, "Abbrechen", this.fenster::close);
      this.fenster.setDefaultButton(Fenster.knopf(knoepfe, "Browser öffnen", () -> {
         String ziel = pruefe(adresse.getText());
         if (ziel.isEmpty()) {
            fehler.setText("Bitte eine vollständige Adresse eingeben, z. B. https://www.meine-bank.de/");
         } else {
            zeigeSchritte();
            this.helfer.execute(() -> starte(ziel));
         }
      }));
      this.fenster.addListener(SWT.Dispose, ereignis -> beende());
   }

   /** Die Adresse mit https, leer, wenn sie keine Webadresse ist. */
   static String pruefe(String eingabe) {
      String adresse = eingabe.trim();
      String ziel = adresse.matches("(?i)https?://.*") ? adresse : "https://" + adresse;
      try {
         String rechner = URI.create(ziel).getHost();
         return rechner != null && (rechner.contains(".") || "localhost".equals(rechner)) ? ziel : "";
      } catch (IllegalArgumentException keineAdresse) {
         return "";
      }
   }

   private void zeigeSchritte() {
      List.of(this.fenster.getChildren()).forEach(kind -> kind.dispose());
      Fenster.text(
         this.fenster,
         "Bitte im Browserfenster der Reihe nach:\n\n1. anmelden, auch mit TAN\n2. das Konto oder die Karte öffnen\n3. die Umsätze anzeigen, am besten mit einem Zeitraum\n"
            + "4. die Umsätze herunterladen, falls die Bank das anbietet (CSV vor PDF)\n5. abmelden\n\nAuf jeder Seite kurz warten, bis sie hier gezählt ist. Danach auf „Fertig“ klicken.",
         BREITE
      );
      this.stand = Fenster.text(this.fenster, "Der Browser wird gestartet …", BREITE);
      Composite knoepfe = Fenster.knopfzeile(this.fenster);
      Fenster.knopf(knoepfe, "Abbrechen", this.fenster::close);
      this.festhalten = Fenster.knopf(knoepfe, "Diese Ansicht festhalten", () -> this.helfer.execute(() -> schaue(true)));
      this.fertig = Fenster.knopf(knoepfe, "Fertig", () -> {
         this.stand.setText("Der Bericht wird zusammengestellt …");
         this.helfer.execute(this::schliesseAb);
      });
      this.festhalten.setEnabled(false);
      this.fertig.setEnabled(false);
      this.fenster.pack();
   }

   private void starte(String adresse) {
      try {
         this.browser = BrowserFactory.start(new BrowserOptions().headless(false));
         this.rundgang = new Rundgang(this.browser, Path.of(BrowserFactory.downloadDir()).toFile(), new Anonym(List.of(), this.namen));
         this.rundgang.beginne(adresse);
         melde("Aufgezeichnet: noch nichts", true);
         this.helfer.scheduleWithFixedDelay(() -> schaue(false), PAUSE_MS, PAUSE_MS, TimeUnit.MILLISECONDS);
      } catch (Exception | LinkageError fehler) { // NOPMD - sonst bliebe das Fenster ohne Meldung bei „wird gestartet“ stehen
         Logger.error("Rundgang nicht gestartet", fehler);
         melde("Der Browser ließ sich nicht starten: " + fehler.getMessage(), false);
      }
   }

   private void schaue(boolean festhalten) {
      if (this.beendet) {
         return;
      }
      try {
         if (festhalten) {
            this.rundgang.halteFest();
         } else {
            this.rundgang.schaue();
         }
         melde("Aufgezeichnet: " + this.rundgang.stand(), true);
      } catch (NoSuchSessionException | NoSuchWindowException | UnreachableBrowserException geschlossen) {
         Logger.info("Rundgang beendet, Browser nicht mehr erreichbar: " + geschlossen.getClass().getSimpleName() + ": " + String.valueOf(geschlossen.getMessage()).lines().findFirst().orElse("")); // Fork 1.0.24
         schliesseAb();
      } catch (WebDriverException seiteWechselt) {
         if (String.valueOf(seiteWechselt.getMessage()).matches("(?s).*(?:disconnected|not reachable).*")) {
            Logger.info("Rundgang beendet, Verbindung zum Browser verloren: " + String.valueOf(seiteWechselt.getMessage()).lines().findFirst().orElse("")); // Fork 1.0.24
            schliesseAb();
            return;
         }
         Logger.debug("Rundgang: Ansicht gerade nicht lesbar (" + seiteWechselt.getClass().getSimpleName() + ")");
      } catch (RuntimeException fehler) { // NOPMD - sonst beendet der Zeitgeber die Aufzeichnung ohne Meldung
         Logger.error("Rundgang: Ansicht nicht aufgezeichnet", fehler);
      }
   }

   private void melde(String text, boolean bereit) {
      Fenster.inOberflaeche(() -> {
         if (!this.fenster.isDisposed()) {
            this.stand.setText(text);
            this.festhalten.setEnabled(bereit);
            this.fertig.setEnabled(bereit);
            this.fenster.layout();
         }
      });
   }

   /** Beendet den Browser und zeigt das Ergebnis; auch wenn der Nutzer das Browserfenster selbst geschlossen hat. */
   private void schliesseAb() {
      if (this.beendet) {
         return;
      }
      this.beendet = true;
      String protokoll = this.rundgang.protokoll();
      int ansichten = this.rundgang.anzahlSeiten();
      Fenster.inOberflaeche(() -> {
         if (this.fenster.isDisposed()) {
            return;
         }
         this.fenster.dispose();
         BerichtFenster.oeffne(this.eltern, DiagnoseSammler.rundgang(ansichten == 0 ? "Keine Ansicht aufgezeichnet" : protokoll), "");
      });
   }

   /** Beim Schließen des Fensters, egal auf welchem Weg: Browser und heruntergeladene Dateien verschwinden. */
   private void beende() {
      this.helfer.execute(() -> {
         this.beendet = true;
         if (this.browser != null) {
            BrowserFactory.quit(this.browser);
         }
      });
      this.helfer.shutdown();
   }
}
