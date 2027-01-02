/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: besorgt das Programm "Selenium Manager", das seit 1.0.9 nicht mehr im Plugin steckt
 * (der zugehörige jar enthält sonst Programme für Windows, macOS und Linux, rund 11 MB). Es wird vor
 * dem ersten Browser-Abruf von Maven Central in den Selenium-Cache gelegt, sofern dort nichts liegt.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.apache.commons.lang3.StringUtils;
import org.openqa.selenium.BuildInfo;
import org.openqa.selenium.manager.SeleniumManager;

/**
 * Holt das Programm "Selenium Manager", falls das Plugin es nicht mitliefert.
 *
 * <p>Selenium sucht das Programm an einer festen Stelle (Selenium 4.55, Klasse
 * {@code org.openqa.selenium.manager.SeleniumManager}): zuerst in der Umgebung
 * {@code SE_MANAGER_PATH}, danach unter {@code <Cache>/manager/<Selenium-Version>/selenium-manager[.exe]}.
 * Als Cache gilt die Systemeigenschaft {@code SE_CACHE_PATH}, sonst die Umgebung {@code SE_CACHE_PATH},
 * sonst {@code <Benutzerordner>/.cache/selenium}. Fehlt die Datei dort, entpackt Selenium sie aus dem
 * jar {@code selenium-manager-<Version>.jar} – und weil aus diesem jar im Plugin die Programmteile für
 * die anderen Betriebssysteme entfernt werden (und damit auch das eigene), muss es vorher hier abgelegt
 * werden. Selenium kann sonst nur noch melden: "Unable to obtain Selenium Manager Binary".
 *
 * <p>Ablauf: liegt nichts im Cache, wird {@code selenium-manager-<Version>.jar} von Maven Central geladen
 * und gegen die dort angebotene SHA-256-Prüfsumme verglichen. Entpackt wird nur das Programmteil für das
 * eigene Betriebssystem. Das dauert einmal je Selenium-Version einige Sekunden und etwa 11 MB; danach
 * liegt alles wie bei einer normalen Selenium-Installation.
 *
 * <p>Quelltext des Archivs ist die Maven-Artifact-Gruppe {@code org.seleniumhq.selenium:selenium-manager}
 * (Apache License 2.0). Die Download-Adresse lässt sich für Netze ohne direkten Zugang zu Maven Central
 * in {@code cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties} mit
 * {@code selenium.manager.url=https://spiegel.example.org/} ändern – der Spiegel muss dann dieselben
 * Dateien wie Maven Central enthalten (Archiv und {@code .sha256}).
 */
public final class SeleniumManagerResolver {
   /** Wo Maven Central die Archive ablegt (Ordner je Selenium-Version). */
   static final String GRUND_URL = "https://repo1.maven.org/maven2/org/seleniumhq/selenium/selenium-manager/";

   /** Einstellung in den Mashup-Einstellungen von BrowserFactory (siehe Klasse oben). */
   static final String EIGENSCHAFT_URL = "selenium.manager.url";

   /** Systemeigenschaft und Umgebung, aus denen Selenium seinen Cache liest. */
   static final String EIGENSCHAFT_CACHE = "SE_CACHE_PATH";

   /** Umgebung, mit der ein Nutzer ein eigenes Programm festlegt. */
   static final String EIGENSCHAFT_PROGRAMM = "SE_MANAGER_PATH";

   /** So oft wird das Laden versucht: Ein einzelner Aussetzer beim Verbinden soll nicht den ganzen Abruf kosten. */
   static final int VERSUCHE = 3;

   private static final String LOG_PREFIX = "[WebSync:SeleniumManager] ";

   private static volatile String fehler = "";

   private SeleniumManagerResolver() {
   }

   /** Warum der letzte Aufruf von {@link #bereitstellen} das Programm nicht holen konnte; sonst leer. */
   static String fehler() {
      return fehler;
   }

   /**
    * Legt das Programm für das aktuelle Betriebssystem in den Selenium-Cache, wenn es dort fehlt.
    * Lässt in jeder Problemsituation (kein Netz, falsche Prüfsumme, unbeschreibbarer Ordner) unverändert
    * Selenium selbst weitersuchen – der Grund steht im Protokoll und in {@link #fehler}.
    * Unter Windows 7 oder älter wird nichts geladen: Der Selenium Manager startet dort nicht (Issue #20).
    */
   public static synchronized void bereitstellen() {
      fehler = "";
      try {
         String eigenesProgramm = System.getenv(EIGENSCHAFT_PROGRAMM);
         if (StringUtils.isNotBlank(eigenesProgramm)) {
            if (new File(eigenesProgramm).isFile()) {
               Logger.debug(LOG_PREFIX + "eigenes Programm über " + EIGENSCHAFT_PROGRAMM + ": " + eigenesProgramm);
            } else {
               Logger.warn(LOG_PREFIX + EIGENSCHAFT_PROGRAMM + " zeigt auf eine fehlende Datei (" + eigenesProgramm
                  + ") – es wird nichts heruntergeladen");
               WebProgressMonitor.log("Warnung: Die Umgebungsvariable " + EIGENSCHAFT_PROGRAMM + " zeigt auf eine fehlende Datei: " + eigenesProgramm);
            }

            return;
         }

         Plattform plattform = Plattform.ermittle(System.getProperty("os.name"), System.getProperty("os.arch"));
         if (plattform == null) {
            Logger.warn(LOG_PREFIX + "für " + System.getProperty("os.name") + " (" + System.getProperty("os.arch")
               + ") gibt es keinen Selenium Manager – die Treibersuche bleibt Selenium überlassen");
            return;
         }

         if (plattform == Plattform.WINDOWS && istWindows7OderAelter(System.getProperty("os.version"))) {
            Logger.warn(LOG_PREFIX + "Windows 7 oder älter – der Selenium Manager startet dort nicht, ein Download bringt nichts");
            WebProgressMonitor.log(WINDOWS7_HINWEIS);
            return;
         }

         // Das Programm steckt seit 1.0.9 nicht mehr im Plugin. Mit
         // -Dselenium.manager.binaries.mitliefern=true ist es im jar; dann entpackt Selenium
         // den Programmteil selbst aus dem jar – hier wird nichts von Maven Central geladen
         // (wichtig für Netze ohne Zugang dorthin, siehe AGENTS.md).
         // Ebenso bei einem alten Add-on hibiscus.scripting.selenium, dessen Fassung Vorrang hat.
         if (stecktImJar(plattform, eintrag -> SeleniumManager.class.getResource("/" + eintrag) != null)) {
            Logger.debug(LOG_PREFIX + "Selenium Manager für " + plattform + " steckt schon im jar – Selenium entpackt ihn selbst");
            return;
         }

         String version = new BuildInfo().getReleaseLabel();
         if (StringUtils.isBlank(version) || "unknown".equalsIgnoreCase(version.trim())) {
            Logger.warn(LOG_PREFIX + "Selenium-Version nicht ermittelt – Selenium Manager wird nicht geladen");
            return;
         }

         File cache = cacheverzeichnis();
         File ziel = zielDatei(cache, version, plattform);
         if (ziel.isFile()) {
            Logger.debug(LOG_PREFIX + "Selenium Manager " + version + " liegt bereits im Cache: " + ziel);
            return;
         }

         Logger.info(LOG_PREFIX + "Selenium Manager " + version + " wird für " + plattform + " geholt ...");
         WebProgressMonitor.log("Treiber-Programm (Selenium Manager " + version + ") wird zum ersten Mal geladen ...");

         long anfang = System.currentTimeMillis();
         String grund = downloadAdresse();
         File archiv = null;
         try {
            archiv = ladeMitWiederholung(grund, version, WebProgressMonitor::log);
            entpacke(archiv, plattform, ziel);
         } catch (Exception e) {
            fehler = DownloadFehler.manager(archivAdresse(grund, version), ziel, e);
            throw e;
         } finally {
            if (archiv != null && !archiv.delete()) {
               archiv.deleteOnExit();
            }
         }

         Logger.info(LOG_PREFIX + "Selenium Manager " + version + " liegt jetzt in " + ziel + " (" + ziel.length() / 1024
            + " kB, " + (System.currentTimeMillis() - anfang) / 1000 + " s)");
      } catch (Exception e) {
         Logger.warn(LOG_PREFIX + "Selenium Manager konnte nicht vorbereitet werden - Selenium sucht selbst weiter: "
            + StringUtils.substringBefore(String.valueOf(e), "\n") + (fehler.isEmpty() ? "" : "\n" + fehler));
         WebProgressMonitor.log("Warnung: " + (fehler.isEmpty() ? "Der Selenium Manager konnte nicht vorbereitet werden: " + DownloadFehler.grund(e) : fehler));
      }
   }

   /** Ob das jar der geladenen Selenium-Fassung das Programm enthält. Ältere Fassungen (z. B. 4.34) kennen für Linux nur den Ordner „linux“. */
   static boolean stecktImJar(Plattform plattform, Predicate<String> vorhanden) {
      return vorhanden.test(plattform.eintrag())
         || plattform == Plattform.LINUX_X86_64 && vorhanden.test("org/openqa/selenium/manager/linux/selenium-manager");
   }

   /**
    * Der Ordner, in dem Selenium seine Programme ablegt: zuerst die Systemeigenschaft
    * {@code SE_CACHE_PATH}, dann die Umgebung, dann {@code <Benutzerordner>/.cache/selenium}.
    * Ist letzteres nicht beschreibbar (z. B. eingeschränktes Benutzerkonto), wird in den
    * temporären Ordner ausgewichen und die Systemeigenschaft gesetzt, damit Selenium denselben
    * Ordner benutzt.
    */
   static File cacheverzeichnis() {
      String gesetzt = System.getProperty(EIGENSCHAFT_CACHE);
      if (StringUtils.isBlank(gesetzt)) {
         gesetzt = System.getenv(EIGENSCHAFT_CACHE);
      }

      if (StringUtils.isNotBlank(gesetzt)) {
         return new File(ersetzeTilde(gesetzt.trim()));
      }

      File vorgeschlagen = new File(ersetzeTilde("~") + File.separator + ".cache" + File.separator + "selenium");
      if (istSchreibbar(vorgeschlagen)) {
         return vorgeschlagen;
      }

      File auswahl = new File(System.getProperty("java.io.tmpdir"), "selenium");
      if (istSchreibbar(auswahl)) {
         Logger.warn(LOG_PREFIX + vorgeschlagen + " ist nicht beschreibbar - ausgewichen auf " + auswahl);
         System.setProperty(EIGENSCHAFT_CACHE, auswahl.getAbsolutePath());
         return auswahl;
      }

      Logger.warn(LOG_PREFIX + "kein beschreibbarer Cache-Ordner gefunden - es wird " + vorgeschlagen + " versucht");
      return vorgeschlagen;
   }

   /** {@code <Cache>/manager/<Selenium-Version>/selenium-manager[.exe]}, so wie Selenium es bildet. */
   static File zielDatei(File cache, String version, Plattform plattform) {
      return new File(new File(new File(cache, "manager"), version), plattform.dateiname());
   }

   /** Lädt das Archiv und versucht es bei Netzfehlern erneut; eine falsche Prüfsumme oder ein HTTP-Fehler gilt sofort. */
   static File ladeMitWiederholung(String grund, String version, Consumer<String> fortschritt) throws Exception {
      for (int versuch = 1; ; versuch++) {
         try {
            return ladeArchiv(grund, version);
         } catch (IOException netzfehler) {
            if (versuch == VERSUCHE) {
               throw netzfehler;
            }

            Logger.warn(LOG_PREFIX + "Laden fehlgeschlagen (Versuch " + versuch + " von " + VERSUCHE + "): " + netzfehler);
            fortschritt.accept("Treiber-Programm: Download klappt noch nicht, neuer Versuch (" + (versuch + 1) + " von " + VERSUCHE + ") ...");
         }
      }
   }

   private static String downloadAdresse() {
      String grund = GRUND_URL;
      try {
         String eingestellt = new Settings(BrowserFactory.class).getString(EIGENSCHAFT_URL, GRUND_URL);
         if (StringUtils.isNotBlank(eingestellt)) {
            grund = eingestellt.trim();
         }
      } catch (Exception e) {
         Logger.debug(LOG_PREFIX + "eingestellte Download-Adresse nicht lesbar, Standard wird verwendet: " + e.getMessage());
      }

      return grund.endsWith("/") ? grund : grund + "/";
   }

   static String archivAdresse(String grund, String version) {
      return grund + version + "/selenium-manager-" + version + ".jar";
   }

   private static File ladeArchiv(String grund, String version) throws Exception {
      URI archivUrl = URI.create(archivAdresse(grund, version));
      Path temporar = Files.createTempFile("selenium-manager-", ".jar");
      try {
         // Der HTTP-Client wird erst hier gebaut und nicht schon beim Laden der Klasse.
         // Schlägt das Bauen fehl (z. B. weil die Proxy-Konfiguration nicht lesbar ist),
         // fängt die try/catch in bereitstellen() die Meldung ab – nur eine Warnung im
         // Protokoll, der Sync läuft weiter.
         HttpClient client = HttpClient.newBuilder()
            .proxy(ProxySelector.getDefault())
            .followRedirects(HttpClient.Redirect.NORMAL)
            // gilt einschließlich TLS-Aufbau und Zertifikatsprüfung durch Jameica
            .connectTimeout(Duration.ofSeconds(15))
            .build();

         HttpResponse<Path> antwort = client.send(
            HttpRequest.newBuilder(archivUrl).timeout(Duration.ofMinutes(5)).GET().build(),
            HttpResponse.BodyHandlers.ofFile(temporar)
         );

         if (antwort.statusCode() != 200) {
            throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Laden von " + archivUrl);
         }

         String erwartet = ladeText(client, URI.create(archivUrl + ".sha256"));
         String tatsaechlich = sha256(temporar.toFile());
         if (!pruefsummenStimmen(erwartet, tatsaechlich)) {
            throw new Exception("Prüfsumme von " + archivUrl + " stimmt nicht (erwartet " + erwartet + ", gefunden " + tatsaechlich + ")");
         }

         Logger.debug(LOG_PREFIX + archivUrl + " geladen (" + temporar.toFile().length() / 1024 + " kB, Prüfsumme " + tatsaechlich + ")");
         return temporar.toFile();
      } catch (Exception e) {
         Files.deleteIfExists(temporar);
         throw e;
      }
   }

   private static String ladeText(HttpClient client, URI url) throws Exception {
      HttpResponse<String> antwort = client.send(
         HttpRequest.newBuilder(url).timeout(Duration.ofSeconds(30)).GET().build(),
         HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
      );

      if (antwort.statusCode() != 200) {
         throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Laden von " + url);
      }

      return antwort.body();
   }

   /** Holt das Programmteil für das eigene Betriebssystem aus dem Archiv an die Stelle, die Selenium sucht. */
   static void entpacke(File archiv, Plattform plattform, File ziel) throws Exception {
      try (ZipFile zip = new ZipFile(archiv)) {
         ZipEntry eintrag = zip.getEntry(plattform.eintrag());
         if (eintrag == null) {
            throw new Exception("in " + archiv.getName() + " fehlt " + plattform.eintrag());
         }

         Path ordner = ziel.getParentFile().toPath();
         Files.createDirectories(ordner);

         Path temporar = Files.createTempFile(ordner, "manager-", ".tmp");
         try (InputStream quelltext = zip.getInputStream(eintrag)) {
            Files.copy(quelltext, temporar, StandardCopyOption.REPLACE_EXISTING);
         } catch (Exception e) {
            Files.deleteIfExists(temporar);
            throw e;
         }

         if (Files.size(temporar) == 0) {
            Files.deleteIfExists(temporar);
            throw new Exception(plattform.eintrag() + " in " + archiv.getName() + " ist leer");
         }

         temporar.toFile().setExecutable(true, true);
         Files.move(temporar, ziel.toPath(), StandardCopyOption.REPLACE_EXISTING);
      }
   }

   /** Die Hex-Darstellung der SHA-256-Prüfsumme einer Datei. */
   static String sha256(File datei) throws IOException, NoSuchAlgorithmException {
      MessageDigest meldung = MessageDigest.getInstance("SHA-256");
      byte[] puffer = new byte[8192];
      try (InputStream quelltext = Files.newInputStream(datei.toPath())) {
         for (int gelesen = quelltext.read(puffer); gelesen > 0; gelesen = quelltext.read(puffer)) {
            meldung.update(puffer, 0, gelesen);
         }
      }

      return HexFormat.of().formatHex(meldung.digest());
   }

   /** Vergleicht zwei Prüfsummen unabhängig von Groß- und Kleinschreibung sowie Leerzeichen. */
   static boolean pruefsummenStimmen(String erwartet, String tatsaechlich) {
      if (StringUtils.isBlank(erwartet) || StringUtils.isBlank(tatsaechlich)) {
         return false;
      }

      return erwartet.trim().toLowerCase(Locale.ROOT).equals(tatsaechlich.trim().toLowerCase(Locale.ROOT));
   }

   private static boolean istSchreibbar(File ordner) {
      return (ordner.isDirectory() || ordner.mkdirs()) && ordner.isDirectory() && ordner.canWrite();
   }

   /** Ersetzt ein führendes Tildenzeichen durch den Benutzerordner (Selenium macht es genauso). */
   private static String ersetzeTilde(String pfad) {
      if (!pfad.startsWith("~")) {
         return pfad;
      }

      return System.getProperty("user.home") + pfad.substring(1);
   }

   /**
    * Erklärung für Rechner mit Windows 7 oder älter: Dort startet der Selenium Manager nicht
    * (Programmabbruch 0xC0000005, von Java als -1073741819 gemeldet); Google Chrome und Microsoft
    * Edge laufen dort ebenfalls nicht mehr in aktuellen Versionen (Issue #20).
    */
   static final String WINDOWS7_HINWEIS = "Dieser Rechner läuft mit Windows 7 oder älter: Der Selenium Manager startet dort nicht "
      + "(Programmabbruch mit Fehlercode -1073741819), und Google Chrome (seit Version 110) bzw. Microsoft Edge laufen unter "
      + "Windows 7 nicht mehr. Browser-Abrufe sind auf diesem Betriebssystem daher nicht möglich – bitte ein aktuelleres Windows verwenden.";

   /** Der Hinweis oben mit vorangestelltem Zeilenumbruch, bei Windows 7 oder älter; sonst der leere String. */
   static String windows7Hinweis() {
      // über Plattform geprüft: "darwin" enthält sonst ebenfalls "win", und Linux-Kernel melden "6.1.x"
      if (Plattform.ermittle(System.getProperty("os.name"), System.getProperty("os.arch")) != Plattform.WINDOWS) {
         return "";
      }

      return istWindows7OderAelter(System.getProperty("os.version")) ? "\n" + WINDOWS7_HINWEIS : "";
   }

   /** Ob die Betriebssystem-Version unterhalb von Windows 8 liegt (Windows 7 = "6.1", Vista = "6.0"); os.name nicht geprüft. */
   static boolean istWindows7OderAelter(String osVersion) {
      String version = StringUtils.trimToEmpty(osVersion);
      return version.startsWith("6.0") || version.startsWith("6.1");
   }

   /** Die vier Betriebssysteme, für die Selenium ein Programm ausliefert. */
   enum Plattform {
      WINDOWS("windows", "selenium-manager.exe"),
      MACOS("macos", "selenium-manager"),
      LINUX_X86_64("linux-x86_64", "selenium-manager"),
      LINUX_ARM64("linux-arm64", "selenium-manager");

      private final String ordner;
      private final String dateiname;

      Plattform(String ordner, String dateiname) {
         this.ordner = ordner;
         this.dateiname = dateiname;
      }

      String dateiname() {
         return this.dateiname;
      }

      /** Der Pfad des Programmteils innerhalb des jars. */
      String eintrag() {
         return "org/openqa/selenium/manager/" + this.ordner + "/" + this.dateiname;
      }

      /** Das Betriebssystem, für das Selenium ein Programm mitliefert (null bei unbekanntem System). */
      static Plattform ermittle(String name, String architektur) {
         String n = StringUtils.lowerCase(StringUtils.defaultString(name), Locale.ROOT);
         String a = StringUtils.lowerCase(StringUtils.defaultString(architektur), Locale.ROOT);

         if (n.contains("mac") || n.contains("darwin")) {
            // zuerst: "darwin" enthält auch "win"
            return MACOS;
         }

         if (n.contains("win")) {
            return WINDOWS;
         }

         if (n.contains("linux")) {
            return a.contains("aarch64") || a.contains("arm") ? LINUX_ARM64 : LINUX_X86_64;
         }

         return null;
      }
   }
}
