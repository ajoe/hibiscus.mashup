/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: sucht einen installierten Firefox oder lädt die offizielle Firefox-Version
 * von Mozilla (download.mozilla.org) in den Cache, damit BrowserFactory auch ohne
 * vorherige Installation Firefox nutzen kann. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.SystemUtils;

/**
 * Stellt die Firefox-Ausführungsdatei bereit: zuerst ein installierter Firefox,
 * sonst die offizielle Version von Mozilla im Cache
 * ({@code ~/.cache/hibiscus-mashup/firefox/<Version>/}).
 *
 * <p>Linux liefert Mozilla als {@code .tar.xz} und macOS als {@code .dmg}; beide werden
 * mit den Systemwerkzeugen {@code tar} bzw. {@code hdiutil} entpackt. Für Windows gibt es
 * nur einen Installer ({@code .exe}); der wird nicht automatisch ausgeführt – dort muss
 * Firefox einmal manuell installiert werden.
 */
public final class FirefoxDownload {
   private static final String LOG_PREFIX = "[WebSync:Firefox] ";
   private static final String HERUNTERLADEN = "https://download.mozilla.org/?product=firefox-latest-ssl&lang=de";
   private static final Pattern VERSION = Pattern.compile("releases/(\\d+\\.\\d+(?:\\.\\d+)?)/");
   private static final Object SCHLOSS = new Object();

   private FirefoxDownload() {
   }

   /** Ausführungsdatei eines installierten Firefox oder {@code null}. */
   public static File installierterFirefox() {
      for (Path pfad : bekanntePfade()) {
         if (Files.isExecutable(pfad)) {
            return pfad.toFile();
         }
      }
      return null;
   }

   /** Installierte Ausführungsdatei oder die heruntergeladene und entpackte Version. */
   public static File bereitstellen() throws Exception {
      // Fork 1.0.25: eigener Lock statt synchronisierter statischer Methode (SpotBugs USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION)
      synchronized (SCHLOSS) {
         return bereitstellenGesperrt();
      }
   }

   private static File bereitstellenGesperrt() throws Exception {
      File installiert = installierterFirefox();
      if (installiert != null) {
         Logger.debug(LOG_PREFIX + "Firefox gefunden: " + installiert);
         return installiert;
      }

      Plattform plattform = plattform();
      if (plattform == Plattform.WINDOWS) {
         throw new Exception("Firefox ist nicht installiert und wird für Windows nur als Installer angeboten "
            + "(der wird nicht automatisch ausgeführt). Bitte Firefox einmal von https://www.mozilla.org/firefox/ installieren.");
      }

      String version = aktuelleVersion(plattform);
      Path zielOrdner = cacheOrdner().resolve(version);
      Path ausfuehrbar = ausfuehrbareDatei(zielOrdner, plattform);
      if (Files.isExecutable(ausfuehrbar)) {
         Logger.debug(LOG_PREFIX + "Firefox " + version + " liegt bereits im Cache: " + ausfuehrbar);
         return ausfuehrbar.toFile();
      }

      WebProgressMonitor.log("Firefox " + version + " wird zum ersten Mal von Mozilla geladen ...");
      Logger.info(LOG_PREFIX + "Firefox " + version + " wird für " + plattform + " heruntergeladen ...");
      Path archiv = Files.createTempFile("firefox-", ".download").toFile().toPath();
      try {
         URI zielAdresse = ladeDatei(plattform, archiv);
         // Fork 1.0.28: vor dem Entpacken gegen die SHA256SUMS des Releases prüfen (wie SeleniumManagerResolver/BusterErweiterung)
         pruefePruefsumme(version, zielAdresse, archiv);
         entpacke(archiv, zielOrdner, plattform);
      } finally {
         FileUtils.deleteQuietly(archiv.toFile());
      }
      if (!Files.isExecutable(ausfuehrbar)) {
         throw new Exception("Firefox " + version + " wurde nach dem Entpacken nicht gefunden: " + ausfuehrbar);
      }
      Logger.info(LOG_PREFIX + "Firefox " + version + " liegt jetzt in " + ausfuehrbar);
      return ausfuehrbar.toFile();
   }

   /** Betriebssysteme, für die Mozilla eine entpackbare Fassung anbietet. */
   enum Plattform {
      MACOS,
      LINUX,
      WINDOWS
   }

   static Plattform plattform() {
      if (SystemUtils.IS_OS_MAC) {
         return Plattform.MACOS;
      }
      if (SystemUtils.IS_OS_WINDOWS) {
         return Plattform.WINDOWS;
      }
      return Plattform.LINUX;
   }

   /** Download-Parameter für {@code download.mozilla.org} je Plattform. */
   static String osParameter(Plattform plattform) {
      switch (plattform) {
         case MACOS:
            return "osx";
         case WINDOWS:
            return "win64";
         default:
            return System.getProperty("os.arch", "").equals("aarch64") ? "linux-aarch64" : "linux64";
      }
   }

   static Path ausfuehrbareDatei(Path versionsOrdner, Plattform plattform) {
      if (plattform == Plattform.MACOS) {
         return versionsOrdner.resolve("Firefox.app").resolve("Contents").resolve("MacOS").resolve("firefox");
      }
      if (plattform == Plattform.WINDOWS) {
         return versionsOrdner.resolve("firefox.exe");
      }
      return versionsOrdner.resolve("firefox").resolve("firefox");
   }

   /** Version aus der Weiterleitungs-Zieladresse, z. B. {@code .../releases/162.0.2/mac/de/...}. */
   static String versionAusAdresse(URI adresse) {
      Matcher treffer = VERSION.matcher(adresse.toString());
      if (!treffer.find()) {
         throw new IllegalArgumentException("keine Firefox-Version in Adresse: " + adresse);
      }
      return treffer.group(1);
   }

   static Path cacheOrdner() {
      Path vorgeschlagen = Path.of(System.getProperty("user.home"), ".cache", "hibiscus-mashup", "firefox");
      if (istSchreibbar(vorgeschlagen)) {
         return vorgeschlagen;
      }
      Path auswahl = Path.of(System.getProperty("java.io.tmpdir"), "hibiscus-mashup", "firefox");
      if (istSchreibbar(auswahl)) {
         Logger.warn(LOG_PREFIX + vorgeschlagen + " ist nicht beschreibbar - ausgewichen auf " + auswahl);
         return auswahl;
      }
      Logger.warn(LOG_PREFIX + "kein beschreibbarer Cache-Ordner gefunden - es wird " + vorgeschlagen + " versucht");
      return vorgeschlagen;
   }

   private static boolean istSchreibbar(Path pfad) {
      return (Files.isDirectory(pfad) || pfad.toFile().mkdirs()) && Files.isDirectory(pfad) && Files.isWritable(pfad);
   }

   private static List<Path> bekanntePfade() {
      List<Path> pfade = new ArrayList<>();
      if (SystemUtils.IS_OS_MAC) {
         pfade.add(Path.of("/Applications/Firefox.app/Contents/MacOS/firefox"));
      } else if (SystemUtils.IS_OS_WINDOWS) {
         for (String umgebung : new String[] {"ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"}) {
            String basis = System.getenv(umgebung);
            if (basis != null) {
               pfade.add(Path.of(basis, "Mozilla Firefox", "firefox.exe"));
            }
         }
      } else {
         pfade.add(Path.of("/usr/bin/firefox"));
         pfade.add(Path.of("/usr/local/bin/firefox"));
         pfade.add(Path.of("/snap/bin/firefox"));
         pfade.add(Path.of("/opt/firefox/firefox"));
      }
      String ausUmgebung = System.getenv("FIREFOX_BIN");
      if (ausUmgebung != null && !ausUmgebung.isBlank()) {
         pfade.add(0, Path.of(ausUmgebung));
      }
      return pfade;
   }

   private static HttpClient client() {
      // Fork 1.0.25: HttpClient ist erst ab JDK 21 AutoCloseable, das Plugin baut auf Java 17
      @SuppressWarnings("PMD.CloseResource")
      HttpClient client = HttpClient.newBuilder()
         .proxy(ProxySelector.getDefault())
         .followRedirects(HttpClient.Redirect.NORMAL)
         .connectTimeout(Duration.ofSeconds(15))
         .build();
      return client;
   }

   private static String aktuelleVersion(Plattform plattform) throws Exception {
      URI adresse = URI.create(HERUNTERLADEN + "&os=" + osParameter(plattform));
      HttpResponse<Void> antwort = client().send(
         HttpRequest.newBuilder(adresse).timeout(Duration.ofSeconds(30)).method("HEAD", HttpRequest.BodyPublishers.noBody()).build(),
         HttpResponse.BodyHandlers.discarding()
      );
      if (antwort.statusCode() != 200) {
         throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Ermitteln der Firefox-Version (" + adresse + ")");
      }
      return versionAusAdresse(antwort.uri());
   }

   private static URI ladeDatei(Plattform plattform, Path ziel) throws Exception {
      URI adresse = URI.create(HERUNTERLADEN + "&os=" + osParameter(plattform));
      HttpResponse<Path> antwort = client().send(
         HttpRequest.newBuilder(adresse).timeout(Duration.ofMinutes(10)).GET().build(),
         HttpResponse.BodyHandlers.ofFile(ziel)
      );
      if (antwort.statusCode() != 200) {
         throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Laden von Firefox (" + adresse + ")");
      }
      return antwort.uri();
   }

   // Fork 1.0.28: SHA-256-Prüfung wie bei SeleniumManagerResolver/BusterErweiterung; Mozilla veröffentlicht
   // pro Release eine SHA256SUMS-Liste unter ftp.mozilla.org/pub/firefox/releases/<Version>/.
   private static void pruefePruefsumme(String version, URI zielAdresse, Path archiv) throws Exception {
      URI listeAdresse = URI.create("https://ftp.mozilla.org/pub/firefox/releases/" + version + "/SHA256SUMS");
      HttpResponse<String> antwort = client().send(
         HttpRequest.newBuilder(listeAdresse).timeout(Duration.ofSeconds(30)).GET().build(),
         HttpResponse.BodyHandlers.ofString(java.nio.charset.StandardCharsets.UTF_8)
      );
      if (antwort.statusCode() != 200) {
         throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Laden der Prüfsummenliste " + listeAdresse);
      }
      String erwartet = pruefsummeAusListe(antwort.body(), relativerPfad(zielAdresse));
      if (erwartet == null) {
         throw new Exception("Für " + zielAdresse + " steht keine Prüfsumme in " + listeAdresse);
      }
      String tatsaechlich = SeleniumManagerResolver.sha256(archiv.toFile());
      if (!SeleniumManagerResolver.pruefsummenStimmen(erwartet, tatsaechlich)) {
         throw new Exception("Prüfsumme von " + zielAdresse + " stimmt nicht (erwartet " + erwartet + ", gefunden " + tatsaechlich + ")");
      }
      Logger.debug(LOG_PREFIX + zielAdresse + " geladen (" + archiv.toFile().length() / 1024 + " kB, Prüfsumme " + tatsaechlich + ")");
   }

   /** Pfad hinter {@code /releases/<Version>/} in der Weiterleitungs-Zieladresse, z. B. {@code mac/de/Firefox 162.0.2.dmg}. */
   static String relativerPfad(URI adresse) {
      String pfad = adresse.getPath();
      int index = pfad.indexOf("/releases/");
      if (index < 0) {
         throw new IllegalArgumentException("kein Release-Pfad in Adresse: " + adresse);
      }
      String rest = pfad.substring(index + "/releases/".length());
      int trennstelle = rest.indexOf('/');
      if (trennstelle < 0) {
         throw new IllegalArgumentException("kein Dateipfad in Adresse: " + adresse);
      }
      return rest.substring(trennstelle + 1);
   }

   /** Prüfsumme einer Zeile {@code <hex>  <relativer Pfad>} aus einer SHA256SUMS-Liste, sonst {@code null}. */
   static String pruefsummeAusListe(String liste, String relativerPfad) {
      for (String zeile : liste.split("\\R")) {
         String[] teile = zeile.trim().split("\\s+", 2);
         if (teile.length == 2 && teile[1].equals(relativerPfad)) {
            return teile[0];
         }
      }
      return null;
   }

   private static void entpacke(Path archiv, Path zielOrdner, Plattform plattform) throws Exception {
      Files.createDirectories(zielOrdner);
      if (plattform == Plattform.LINUX) {
         // tar.xz wird mit dem System-tar entpackt; das Archiv enthält den Ordner "firefox/"
         fuehreAus("tar", "-xJf", archiv.toString(), "-C", zielOrdner.toString());
         return;
      }
      if (plattform == Plattform.MACOS) {
         Path einhaengepunkt = Files.createTempDirectory("firefox-dmg-");
         try {
            fuehreAus("hdiutil", "attach", "-nobrowse", "-mountpoint", einhaengepunkt.toString(), archiv.toString());
            try {
               Path quelle = einhaengepunkt.resolve("Firefox.app");
               if (!Files.isDirectory(quelle)) {
                  throw new Exception("Firefox.app nicht im DMG gefunden: " + archiv);
               }
               Files.move(quelle, zielOrdner.resolve("Firefox.app"), StandardCopyOption.REPLACE_EXISTING);
            } finally {
               fuehreAusIgnoriert("hdiutil", "detach", einhaengepunkt.toString());
            }
         } finally {
            FileUtils.deleteQuietly(einhaengepunkt.toFile());
         }
         return;
      }
      throw new Exception("Entpacken für " + plattform + " wird nicht unterstützt");
   }

   @SuppressWarnings("PMD.CloseResource") // Fork 1.0.25: Process.close() gibt es nicht in der Java-17-API
   private static void fuehreAus(String... befehle) throws IOException, InterruptedException {
      Process prozess = new ProcessBuilder(befehle).redirectErrorStream(true).start();
      String ausgabe = new String(prozess.getInputStream().readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
      if (!prozess.waitFor(10L, java.util.concurrent.TimeUnit.MINUTES) || prozess.exitValue() != 0) {
         prozess.destroy();
         throw new IOException("Befehl fehlgeschlagen (" + String.join(" ", befehle) + "): " + ausgabe.trim());
      }
   }

   private static void fuehreAusIgnoriert(String... befehle) {
      try {
         fuehreAus(befehle);
      } catch (IOException | InterruptedException e) {
         Logger.warn(LOG_PREFIX + "Befehl fehlgeschlagen (ignoriert): " + String.join(" ", befehle) + " - " + e.getMessage());
      }
   }
}
