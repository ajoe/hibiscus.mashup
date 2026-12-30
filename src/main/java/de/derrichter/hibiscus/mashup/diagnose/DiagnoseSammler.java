/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: sammelt Versionen, Mashup-Konten und Log-Auszug für den Diagnose-Bericht. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend;
import de.derrichter.hibiscus.mashup.tools.LegacyAddonsMelder;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.KontoType;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.rmi.RemoteException;
import java.security.CodeSource;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import org.htmlunit.Version;
import org.htmlunit.WebClient;
import org.openqa.selenium.BuildInfo;

/**
 * Sammelt die Angaben für den {@link DiagnoseBericht} aus Jameica, Hibiscus und {@code jameica.log}.
 * Nichts davon verlässt den Rechner: Der Bericht landet nur in der Zwischenablage.
 */
public final class DiagnoseSammler {
   /** So viele Warnungen und Fehler kommen höchstens in den Bericht. */
   static final int MAX_LOG_EINTRAEGE = 20;
   /** So viele gelungene Abrufe kommen höchstens in den Bericht, mit höchstens so vielen Schritten. */
   private static final int MAX_ABRUFE = 5;
   private static final int MAX_SCHRITTE = 40;
   /** Vom Ende des Logs gelesen; genug für mehrere Abrufe auch mit TRACE. */
   private static final int MAX_LOG_BYTES = 4 * 1024 * 1024;
   private static final Charset WINDOWS_1252 = Charset.forName("windows-1252");
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy", Locale.GERMANY);
   private static final DateTimeFormatter DATUM_ZEIT = DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm", Locale.GERMANY);

   private DiagnoseSammler() {
   }

   /**
    * Erstellt den Diagnose-Bericht. Was sich nicht ermitteln lässt, steht als Hinweis im Bericht.
    *
    * @return der Bericht als Text
    */
   public static String erstellen() {
      Set<String> woerter = woerter();
      List<String> log = new ArrayList<>();
      List<String> gelungene = new ArrayList<>();
      try {
         List<String> zeilen = logZeilen();
         for (String eintrag : DiagnoseLogAuszug.auszug(zeilen, MAX_LOG_EINTRAEGE)) {
            log.add(DiagnoseMaskierung.maskieren(eintrag, woerter));
         }
         for (String abruf : DiagnoseLogAuszug.gelungeneAbrufe(zeilen, MAX_ABRUFE, MAX_SCHRITTE)) {
            gelungene.add(DiagnoseMaskierung.maskieren(abruf, woerter));
         }
      } catch (IOException e) {
         Logger.error("Diagnose-Bericht: jameica.log nicht lesbar", e);
         log.add("jameica.log nicht lesbar: " + e.getClass().getSimpleName());
      }

      return DiagnoseBericht.text(LocalDateTime.now().format(DATUM_ZEIT), umgebung(), konten(), Fehlerstelle.letzte(), gelungene, log);
   }

   /** Bericht zu einem Rundgang durch die Seiten einer Bank. */
   public static String rundgang(String protokoll) {
      return DiagnoseBericht.rundgang(LocalDateTime.now().format(DATUM_ZEIT), umgebung(), DiagnoseMaskierung.maskieren(protokoll, woerter()));
   }

   /** Wörter, die nirgends im Bericht stehen dürfen: Benutzer des Rechners sowie Inhaber und Kundenkennung der Mashup-Konten. */
   public static Set<String> woerter() {
      Set<String> woerter = new LinkedHashSet<>();
      woerter.add(System.getProperty("user.home"));
      woerter.add(System.getProperty("user.name"));
      woerter.addAll(Fehlerstelle.namen());
      try {
         for (Konto konto : mashupKonten()) {
            woerter.addAll(woerter(konto));
         }
      } catch (RemoteException e) {
         Logger.error("Diagnose-Bericht: Kontoinhaber nicht lesbar", e);
      }
      return woerter;
   }

   static List<String> woerter(Konto konto) throws RemoteException {
      List<String> woerter = new ArrayList<>();
      woerter.add(konto.getKundennummer());
      woerter.add(konto.getKontonummer());
      woerter.add(konto.getName());
      if (konto.getName() != null) {
         woerter.addAll(Arrays.asList(konto.getName().split("[^\\p{L}\\p{M}]+")));
      }
      woerter.removeIf(Objects::isNull);
      return woerter;
   }

   private static List<Konto> mashupKonten() throws RemoteException {
      List<Konto> konten = new ArrayList<>();
      DBIterator<Konto> liste = Settings.getDBService().createList(Konto.class);
      while (liste.hasNext()) {
         Konto konto = liste.next();
         if (WebSynchronizeBackend.class.getName().equals(konto.getBackendClass())) {
            konten.add(konto);
         }
      }
      return konten;
   }

   static Map<String, String> umgebung() {
      Map<String, String> werte = new LinkedHashMap<>();
      Manifest mashup = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getManifest();
      werte.put("Hibiscus Mashup", mashup.getVersion() + " (Build " + mashup.getBuildnumber() + ")");
      werte.put("Jameica", String.valueOf(Application.getManifest().getVersion()));
      werte.put("Hibiscus", String.valueOf(Application.getPluginLoader().getPlugin(HBCI.class).getManifest().getVersion()));
      werte.put("Java", System.getProperty("java.version") + " (" + System.getProperty("java.vendor") + ")");
      werte.put(
         "Betriebssystem",
         System.getProperty("os.name") + " " + System.getProperty("os.version") + " (" + System.getProperty("os.arch") + ")"
      );
      werte.put("Sprache, Zeitzone", Locale.getDefault() + ", " + ZoneId.systemDefault());
      werte.put("Log-Level", Application.getConfig().getLogLevel());
      werte.put("Browser (Einstellung)", BrowserFactory.configuredBrowser() + ", sichtbar: " + (BrowserFactory.isVisible() ? "ja" : "nein"));
      werte.put("Browser (zuletzt gestartet)", BrowserFactory.currentName().isEmpty() ? "keiner seit dem Start von Jameica" : BrowserFactory.currentName());
      werte.put("Selenium", new BuildInfo().getReleaseLabel() + quelle(BuildInfo.class));
      werte.put("HtmlUnit", Version.getProductVersion() + quelle(WebClient.class)); // Fork 1.0.20 (Issue #40)
      werte.put("Apache POI", org.apache.poi.Version.getVersion() + quelle(org.apache.poi.Version.class)); // Fork 1.0.22 (Issue #38)
      // Fork 1.0.13: Die früheren Add-ons können im gemeinsamen Classloader ältere Bibliotheken
      // mitbringen; ob das passiert, ist sonst nur aus dem Log ersichtlich (Issue #19).
      // Fork 1.0.20: samt der Plugins, die ein Add-on noch verlangen
      Map<String, String> addons = LegacyAddonsMelder.findAddons();
      werte.put("Frühere Add-ons", LegacyAddonsMelder.diagnoseZeile(addons, LegacyAddonsMelder.findVerlangt(addons.keySet())));
      return werte;
   }

   /**
    * Fork 1.0.13: Ort, aus dem die Klassen einer Bibliothek (Selenium, ab 1.0.20 auch HtmlUnit, ab 1.0.22 POI) geladen werden – zum Beispiel
    * das Plugin selbst oder ein altes Add-on „hibiscus.scripting.selenium“. Ohne den Benutzerordner, er gehört nicht in den Bericht.
    *
    * @return Ergänzung in Klammern oder ein leerer String, wenn die Herkunft nicht ermittelbar ist
    */
   static String quelle(Class<?> klasse) {
      try {
         CodeSource quelle = klasse.getProtectionDomain().getCodeSource();
         if (quelle == null || quelle.getLocation() == null) {
            return "";
         }

         return " (geladen aus " + pfadOhneBenutzerordner(Path.of(quelle.getLocation().toURI()).toString(), System.getProperty("user.home")) + ")";
      } catch (URISyntaxException | InvalidPathException e) {
         Logger.debug("Herkunft von " + klasse.getName() + " nicht ermittelbar: " + e.getMessage());
         return "";
      }
   }

   /**
    * Fork 1.0.13: Ersetzt den Anfang eines Pfades durch {@code ~}, damit der Bericht keinen
    * Benutzernamen enthält.
    */
   static String pfadOhneBenutzerordner(String pfad, String benutzerOrdner) {
      if (benutzerOrdner != null && !benutzerOrdner.isEmpty() && pfad.startsWith(benutzerOrdner)) {
         return "~" + pfad.substring(benutzerOrdner.length());
      }

      return pfad;
   }

   /** Je Mashup-Konto: BLZ, Kontoart, Tag des letzten Saldos – keine Bezeichnung, Nummer oder Inhaber. */
   private static List<String> konten() {
      List<String> zeilen = new ArrayList<>();
      try {
         for (Konto konto : mashupKonten()) {
            KontoType art = KontoType.find(konto.getAccountType());
            var saldoDatum = konto.getSaldoDatum();
            zeilen.add(
               "BLZ " + konto.getBLZ()
                  + ", " + (art == null ? "Kontoart unbekannt" : art.getName())
                  + ", letzter Saldo " + (saldoDatum == null ? "nie" : DATUM.format(Instant.ofEpochMilli(saldoDatum.getTime()).atZone(ZoneId.systemDefault())))
                  + (konto.hasFlag(Konto.FLAG_DISABLED) ? ", deaktiviert" : "")
            );
         }
      } catch (RemoteException e) {
         Logger.error("Diagnose-Bericht: Konten nicht lesbar", e);
         zeilen.add("Konten nicht lesbar: " + e.getClass().getSimpleName());
      }

      return zeilen;
   }

   /** Die Zeilen am Ende von jameica.log (höchstens {@link #MAX_LOG_BYTES}); die erste, angeschnittene fällt weg. */
   static List<String> logZeilen() throws IOException {
      Path datei = Path.of(Application.getConfig().getLogFile());
      try (SeekableByteChannel kanal = Files.newByteChannel(datei)) {
         long start = Math.max(0, kanal.size() - MAX_LOG_BYTES);
         kanal.position(start);
         ByteBuffer puffer = ByteBuffer.allocate((int)(kanal.size() - start));
         int gelesen;
         do {
            gelesen = kanal.read(puffer);
         } while (gelesen > 0 && puffer.hasRemaining());

         List<String> zeilen = zeilen(Arrays.copyOf(puffer.array(), puffer.position()));
         if (start > 0 && !zeilen.isEmpty()) {
            zeilen.remove(0);
         }

         return zeilen;
      }
   }

   /**
    * Zerlegt das Log in Zeilen. Jameica schreibt es im Zeichensatz des Systems, das ist nicht immer UTF-8. Falsch gelesene
    * Umlaute wären nicht nur unleserlich: Namen mit Umlauten blieben beim Maskieren unerkannt (Issue #53).
    */
   static List<String> zeilen(byte[] log) {
      List<String> zeilen = new ArrayList<>();
      for (String roh : new String(log, StandardCharsets.ISO_8859_1).split("\r?\n")) {
         byte[] zeile = roh.getBytes(StandardCharsets.ISO_8859_1);
         try {
            zeilen.add(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(zeile)).toString());
         } catch (CharacterCodingException keinUtf8) {
            zeilen.add(new String(zeile, WINDOWS_1252));
         }
      }

      return zeilen;
   }
}
