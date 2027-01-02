/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): hält fest, an welcher Seite und Datei ein Abruf gescheitert ist, für den Diagnose-Bericht.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.connector.HtmlUnitWebClientInit;
import de.derrichter.finance.websync.utils.SysUtils;
import de.derrichter.finance.websync.utils.aufbau.Anonym;
import de.derrichter.finance.websync.utils.aufbau.Dateiaufbau;
import de.derrichter.finance.websync.utils.aufbau.Seitenaufbau;
import de.derrichter.hibiscus.mashup.gui.dialogs.FehlerFenster;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Stream;
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;
import org.openqa.selenium.WebDriver;

/**
 * Der Ablauf: {@link #beginne()} vor dem Abruf, {@link #halteFest} nach einem Fehler, solange der Browser noch auf der Seite steht, und
 * {@link #melde}, wenn die Fehlermeldung feststeht. Seiten und Dateien werden nur ohne persönliche Inhalte beschrieben
 * ({@link Anonym}); die Beschreibung bleibt auf dem Rechner, bis der Nutzer sie selbst weitergibt.
 */
public final class Fehlerstelle {
   private static final int MAX_STELLEN = 2;
   private static final int MAX_SCHRITTE = 30;
   private static final int MAX_SEITE = 15_000;
   private static final int MAX_DATEI = 5_000;
   private static final String TRENNER = "\n%%%\n";
   private static final DateTimeFormatter ZEIT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss", Locale.GERMANY);
   private static final String DATEIARTEN = "csv|txt|sta|mt940|qif|json|xml|pdf|xls|xlsx|zip|htm|html|crdownload|tmp";

   private static final List<String> LETZTE = new ArrayList<>();
   private static final Set<String> NAMEN = new LinkedHashSet<>();
   private static final AtomicReference<String> AUFBAU = new AtomicReference<>();
   private static volatile long beginn;
   private static volatile String letzteAdresse = "";

   private Fehlerstelle() {
   }

   /** Vor jedem Abruf und Auftrag. */
   public static void beginne() {
      beginn = System.currentTimeMillis();
      AUFBAU.set(null);
   }

   /** Beschreibt die Seite und die letzte Datei des laufenden Abrufs. Wirft nie, damit die eigentliche Fehlermeldung erhalten bleibt. */
   public static void halteFest(Konto konto, String institut) {
      if (AUFBAU.get() == null) {
         AUFBAU.set(beschreibeAufbau(konto, institut));
      }
   }

   /** Nach einem Fehler beim Import: Der Browser ist dann schon zu, die heruntergeladene Datei liegt noch da. Wirft nie. */
   public static void halteDateiFest(Konto konto, String institut) {
      if (AUFBAU.get() == null) {
         AUFBAU.set(beschreibeDatei(konto, institut));
      }
   }

   private static String beschreibeDatei(Konto konto, String institut) {
      try {
         return "Fehler beim Import, Seite nicht mehr geöffnet\n\n" + datei(new Anonym(List.of(institut), DiagnoseSammler.woerter(konto)));
      } catch (RemoteException | RuntimeException | LinkageError fehler) { // NOPMD - die eigentliche Fehlermeldung darf dadurch nicht verloren gehen
         Logger.debug("Datei nicht beschrieben: " + fehler.getClass().getName());
         return "Fehler beim Import, Datei nicht lesbar (" + fehler.getClass().getSimpleName() + ")";
      }
   }

   private static String beschreibeAufbau(Konto konto, String institut) {
      try {
         Anonym anonym = new Anonym(List.of(institut), DiagnoseSammler.woerter(konto));
         return seite(anonym) + "\n\n" + datei(anonym);
      } catch (RemoteException | RuntimeException | LinkageError fehler) { // NOPMD - ein Browser in unbekanntem Zustand wirft Verschiedenes, HtmlUnit aus einem alten Add-on NoSuchMethodError (Issue #40)
         Logger.debug("Fehlerstelle nicht beschrieben: " + fehler.getClass().getName());
         return "Seite nicht lesbar (" + fehler.getClass().getSimpleName() + ")";
      }
   }

   private static String seite(Anonym anonym) {
      WebDriver browser = BrowserFactory.current();
      if (browser != null && BrowserFactory.currentSince() >= beginn) { // NOPMD - kein Singleton, hier wird nur die Adresse gemerkt
         String seite = new Seitenaufbau(anonym).von(browser, MAX_SEITE);
         letzteAdresse = browser.getCurrentUrl();
         int fenster = browser.getWindowHandles().size();
         return seite + (fenster > 1 ? "\n(" + fenster + " Fenster oder Reiter offen)" : "");
      }
      WebClient client = HtmlUnitWebClientInit.letzterClient(); // NOPMD - gehört dem Institut, das ihn auch schließt
      if (client == null || HtmlUnitWebClientInit.letzterStart() < beginn || client.getCurrentWindow() == null) {
         return "Keine Seite geöffnet";
      }
      Page seite = client.getCurrentWindow().getEnclosedPage();
      if (seite instanceof HtmlPage html) {
         letzteAdresse = String.valueOf(html.getUrl());
         return new Seitenaufbau(anonym).von(html, MAX_SEITE);
      }
      return seite == null ? "Keine Seite geöffnet" : "Antwort ohne HTML: " + seite.getWebResponse().getContentType() + ", Status " + seite.getWebResponse().getStatusCode();
   }

   /** Die neueste Datei aus dem Download-Ordner oder aus dem Ordner, in den die Institute sie nach dem Lesen kopieren. */
   private static String datei(Anonym anonym) {
      return datei(anonym, BrowserFactory.downloadDir(), SysUtils.SUPPORT_TEMP_PATH);
   }

   static String datei(Anonym anonym, String... ordnerListe) {
      Optional<File> neueste = Stream.of(ordnerListe).map(ordner -> Path.of(ordner).toFile().listFiles(File::isFile))
         .filter(dateien -> dateien != null).flatMap(Stream::of)
         .filter(datei -> datei.lastModified() >= beginn && datei.getName().toLowerCase(Locale.ROOT).matches(".*\\.(" + DATEIARTEN + ")"))
         .filter(datei -> !datei.getName().startsWith("Capture_")).max(Comparator.comparingLong(File::lastModified));
      return neueste.isEmpty() ? "Keine Datei heruntergeladen" : new Dateiaufbau(anonym).von(neueste.get(), MAX_DATEI);
   }

   /**
    * Übernimmt den Fehler in den Diagnose-Bericht und zeigt dem Nutzer das Fenster „Problem melden“. Ein Abbruch durch den Nutzer ist kein Fehler.
    *
    * @param namen weitere Namen, die im Bericht nicht stehen dürfen, z. B. der Empfänger einer Überweisung
    */
   public static void melde(Konto konto, String institut, String meldung, Collection<String> namen) {
      String text = String.valueOf(meldung);
      if (text.contains("OperationCanceled")) {
         return;
      }
      try {
         synchronized (Fehlerstelle.class) {
            Stream.of("user.home", "user.name").map(System::getProperty).filter(name -> name != null).forEach(NAMEN::add); // Issue #74
            namen.stream().filter(name -> name != null).forEach(NAMEN::add);
            NAMEN.addAll(DiagnoseSammler.woerter(konto));
            LETZTE.add(0, beschreibe(institut, konto.getBLZ(), text, Objects.requireNonNullElse(AUFBAU.get(), "Keine Seite festgehalten"), schritte()));
            LETZTE.subList(Math.min(MAX_STELLEN, LETZTE.size()), LETZTE.size()).clear();
            Files.writeString(speicher(), String.join(TRENNER, LETZTE));
         }
      } catch (IOException | RuntimeException fehler) { // NOPMD - die Fehlermeldung des Abrufs darf dadurch nicht verloren gehen
         Logger.error("Fehlerstelle nicht gespeichert", fehler);
      }
      FehlerFenster.zeige(institut, text);
   }

   private static List<String> schritte() throws IOException {
      try {
         Logger.flush();
      } catch (InterruptedException abgebrochen) {
         Thread.currentThread().interrupt();
      }
      return DiagnoseLogAuszug.schritte(DiagnoseSammler.logZeilen(), MAX_SCHRITTE);
   }

   private static String beschreibe(String institut, String blz, String meldung, String aufbau, List<String> schritte) {
      return beschreibe(LocalDateTime.now().format(ZEIT), institut + ", BLZ " + blz, BrowserFactory.currentSince() >= beginn ? BrowserFactory.currentName() : "", meldung, schritte, aufbau, NAMEN);
   }

   static String beschreibe(String zeit, String institut, String browser, String meldung, List<String> schritte, String aufbau, Collection<String> namen) {
      // Der Stacktrace steht im Log-Auszug des Berichts
      String kurz = meldung.split("\n\\s+at |\n\nTipp:", 2)[0].trim();
      return "Institut: " + institut + "\nZeit: " + zeit + "\nBrowser: " + (browser.isEmpty() ? "keiner" : browser)
         + "\nMeldung: " + DiagnoseMaskierung.maskieren(kurz, namen)
         + "\n\nSchritte:\n" + (schritte.isEmpty() ? "keine im Log (Log-Level INFO nötig)" : DiagnoseMaskierung.maskieren(String.join("\n", schritte), namen))
         + "\n\nAufbau ohne persönliche Inhalte (X = Wort, # = Zahl):\n" + aufbau;
   }

   /** Beschreibungen der letzten Fehler, neueste zuerst; nach einem Neustart von Jameica die gespeicherten. */
   static synchronized List<String> letzte() {
      try {
         if (LETZTE.isEmpty() && Files.exists(speicher())) {
            LETZTE.addAll(List.of(Files.readString(speicher()).split(TRENNER)));
         }
      } catch (IOException nichtLesbar) {
         Logger.warn("Fehlerstelle nicht lesbar: " + nichtLesbar.getClass().getSimpleName());
      }
      return List.copyOf(LETZTE);
   }

   static synchronized Set<String> namen() {
      return Set.copyOf(NAMEN);
   }

   /** Adresse der Bank, an der zuletzt ein Abruf scheiterte, z. B. {@code https://www.raisin.com/}; sonst leer. */
   public static String bankadresse() {
      return letzteAdresse.replaceAll("^(https?://[^/?#]+).*$", "$1/").replaceAll("^(?!https?://).*$", "");
   }

   private static Path speicher() {
      return Path.of(Application.getConfig().getWorkDir(), "mashup-fehlerstellen.txt");
   }
}
