/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: lädt die Browser-Erweiterung Buster (dessant/buster, GPLv3) je Browser
 * (Chrome/Edge/Firefox) von der GitHub-Release, prüft die SHA-256-Prüfsumme und entpackt sie
 * beim ersten Camouflage-Start in den Cache. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import de.derrichter.finance.websync.connector.BrowserFactory.Browser;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.InputStream;
import java.net.ProxySelector;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.Enumeration;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Stellt die Camouflage-Erweiterung Buster bereit, ohne sie im Plugin mitzuliefern.
 *
 * <p>Die GitHub-Release liefert Buster nur als ZIP (keine signierte CRX), getrennt für
 * Chrome, Edge und Firefox. Beim ersten Camouflage-Start wird das ZIP des jeweiligen Browsers
 * von GitHub geladen, gegen die hier festgehaltene SHA-256-Prüfsumme verglichen und
 * in den Cache entpackt; danach wird der entpackte Ordner über {@code --load-extension}
 * geladen. Die Version ist festgehalten – ein Update der Erweiterung ist eine bewusste
 * Änderung hier (Version, Dateinamen und Prüfsummen aus der Release-API), keine
 * automatische Aktualisierung zur Laufzeit.
 */
public final class BusterErweiterung {
   /** Festgehaltene Buster-Version (Release v3.4.2 vom 16.11.2026). */
   static final String VERSION = "3.4.2";

   /** Grundadresse der Release-Assets auf GitHub. */
   static final String GRUND_URL = "https://github.com/dessant/buster/releases/download/v" + VERSION + "/";

   private static final String LOG_PREFIX = "[WebSync:Buster] ";
   private static final Object SCHLOSS = new Object();
   private static final String DATEINAME_CHROME = "buster_captcha_solver_for_humans-" + VERSION + "-chrome.zip";
   private static final String DATEINAME_EDGE = "buster_captcha_solver_for_humans-" + VERSION + "-edge.zip";
   private static final String DATEINAME_FIREFOX = "buster_captcha_solver_for_humans-" + VERSION + "-firefox.zip"; // Fork 1.0.25
   private static final String PRUEFSUMME_CHROME = "f58936352539db7af5b3236bec166229b6e399eb7a000329c023d7db067a104a";
   private static final String PRUEFSUMME_EDGE = "72055533544dfccbba62df3dc8954ed4db9be77f36b857ae40d42e04625279ab";
   private static final String PRUEFSUMME_FIREFOX = "b83b65079840b3e8aa9ad5c2a12c07750e5948bd9375936ca71ed0e824c31fc4"; // Fork 1.0.25

   private BusterErweiterung() {
   }

   /** Der entpackte Erweiterungsordner für den Browser, geladen und entpackt falls nötig. */
   public static File bereitstellen(Browser browser) throws Exception {
      // Fork 1.0.25: eigener Lock statt synchronisierter statischer Methode (SpotBugs USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION)
      synchronized (SCHLOSS) {
         return bereitstellenGesperrt(browser);
      }
   }

   private static File bereitstellenGesperrt(Browser browser) throws Exception {
      File cache = cacheverzeichnis();
      File versionsOrdner = new File(cache, VERSION);
      File ziel = new File(versionsOrdner, browserName(browser));
      if (new File(ziel, "manifest.json").isFile()) {
         Logger.debug(LOG_PREFIX + "Buster " + VERSION + " (" + browser + ") liegt bereits im Cache: " + ziel);
         return ziel;
      }

      Logger.info(LOG_PREFIX + "Buster " + VERSION + " wird für " + browser + " geholt ...");
      WebProgressMonitor.log("Buster-Erweiterung " + VERSION + " wird zum ersten Mal geladen ...");
      File archiv = Files.createTempFile("buster-", ".zip").toFile();
      try {
         ladeArchiv(browser, archiv);
         Path staging = Files.createTempDirectory(versionsOrdner.toPath(), "buster-");
         try {
            entpacke(archiv, staging.toFile());
            if (ziel.exists() && !org.apache.commons.io.FileUtils.deleteQuietly(ziel)) {
               throw new Exception("alter entpackter Ordner " + ziel + " konnte nicht entfernt werden");
            }
            Files.move(staging, ziel.toPath(), StandardCopyOption.REPLACE_EXISTING);
         } finally {
            org.apache.commons.io.FileUtils.deleteQuietly(staging.toFile());
         }
      } finally {
         if (!archiv.delete()) {
            archiv.deleteOnExit();
         }
      }

      Logger.info(LOG_PREFIX + "Buster " + VERSION + " liegt jetzt in " + ziel);
      return ziel;
   }

   /** Ordnername im Cache und ZIP-Suffix je Browser. */
   static String browserName(Browser browser) {
      // Fork 1.0.25: Firefox-ZIP hat den Suffix "firefox"
      if (browser == Browser.EDGE) {
         return "edge";
      }
      if (browser == Browser.FIREFOX) {
         return "firefox";
      }
      return "chrome";
   }

   static String dateiname(Browser browser) {
      // Fork 1.0.25
      if (browser == Browser.EDGE) {
         return DATEINAME_EDGE;
      }
      if (browser == Browser.FIREFOX) {
         return DATEINAME_FIREFOX;
      }
      return DATEINAME_CHROME;
   }

   static String pruefsumme(Browser browser) {
      // Fork 1.0.25
      if (browser == Browser.EDGE) {
         return PRUEFSUMME_EDGE;
      }
      if (browser == Browser.FIREFOX) {
         return PRUEFSUMME_FIREFOX;
      }
      return PRUEFSUMME_CHROME;
   }

   private static void ladeArchiv(Browser browser, File ziel) throws Exception {
      URI adresse = URI.create(GRUND_URL + dateiname(browser));
      // Fork 1.0.25: HttpClient ist erst ab JDK 21 AutoCloseable, das Plugin baut auf Java 17; der Client lebt nur für diesen Aufruf
      @SuppressWarnings("PMD.CloseResource")
      HttpClient client = HttpClient.newBuilder()
         .proxy(ProxySelector.getDefault())
         .followRedirects(HttpClient.Redirect.NORMAL)
         .connectTimeout(Duration.ofSeconds(15))
         .build();
      HttpResponse<Path> antwort = client.send(
         HttpRequest.newBuilder(adresse).timeout(Duration.ofMinutes(5)).GET().build(),
         HttpResponse.BodyHandlers.ofFile(ziel.toPath())
      );
      if (antwort.statusCode() != 200) {
         throw new Exception("HTTP-Status " + antwort.statusCode() + " beim Laden von " + adresse);
      }

      String tatsaechlich = SeleniumManagerResolver.sha256(ziel);
      if (!SeleniumManagerResolver.pruefsummenStimmen(pruefsumme(browser), tatsaechlich)) {
         throw new Exception("Prüfsumme von " + adresse + " stimmt nicht (erwartet " + pruefsumme(browser)
            + ", gefunden " + tatsaechlich + ")");
      }

      Logger.debug(LOG_PREFIX + adresse + " geladen (" + ziel.length() / 1024 + " kB, Prüfsumme " + tatsaechlich + ")");
   }

   /** Entpackt das ZIP vollständig in den Zielordner; Einträge außerhalb des Ziels werden abgelehnt. */
   static void entpacke(File archiv, File ziel) throws Exception {
      Path basis = ziel.toPath().normalize();
      Files.createDirectories(basis);
      boolean manifestGefunden = false;
      try (ZipFile zip = new ZipFile(archiv)) {
         Enumeration<? extends ZipEntry> eintraege = zip.entries();
         while (eintraege.hasMoreElements()) {
            ZipEntry eintrag = eintraege.nextElement();
            Path datei = basis.resolve(eintrag.getName()).normalize();
            if (!datei.startsWith(basis)) {
               throw new Exception("ZIP-Eintrag " + eintrag.getName() + " zeigt aus dem Zielordner hinaus");
            }
            if (eintrag.isDirectory()) {
               Files.createDirectories(datei);
               continue;
            }
            Path eltern = datei.getParent();
            if (eltern != null) {
               Files.createDirectories(eltern);
            }
            try (InputStream quelltext = zip.getInputStream(eintrag)) {
               Files.copy(quelltext, datei, StandardCopyOption.REPLACE_EXISTING);
            }
            if ("manifest.json".equals(eintrag.getName())) {
               manifestGefunden = true;
            }
         }
      }
      if (!manifestGefunden) {
         throw new Exception("in " + archiv.getName() + " fehlt manifest.json");
      }
   }

   // Fork 1.0.25: user.home und java.io.tmpdir kommen von der JVM, nicht von der Nutzereingabe; Pfad über Path aufbauen (kein PATH_TRAVERSAL_IN)
   /** {@code <Benutzerordner>/.cache/hibiscus-mashup/buster}, bei Bedarf im Temp-Ordner. */
   static File cacheverzeichnis() {
      // Fork 1.0.25: über Path aufbauen, sonst meldet FindSecBugs die JVM-Eigenschaften fälschlich als Nutzereingabe (PATH_TRAVERSAL_IN)
      File vorgeschlagen = Path.of(System.getProperty("user.home"), ".cache", "hibiscus-mashup", "buster").toFile();
      if (istSchreibbar(vorgeschlagen)) {
         return vorgeschlagen;
      }

      File auswahl = Path.of(System.getProperty("java.io.tmpdir"), "hibiscus-mashup", "buster").toFile();
      if (istSchreibbar(auswahl)) {
         Logger.warn(LOG_PREFIX + vorgeschlagen + " ist nicht beschreibbar - ausgewichen auf " + auswahl);
         return auswahl;
      }

      Logger.warn(LOG_PREFIX + "kein beschreibbarer Cache-Ordner gefunden - es wird " + vorgeschlagen + " versucht");
      return vorgeschlagen;
   }

   private static boolean istSchreibbar(File ordner) {
      return (ordner.isDirectory() || ordner.mkdirs()) && ordner.isDirectory() && ordner.canWrite();
   }
}
