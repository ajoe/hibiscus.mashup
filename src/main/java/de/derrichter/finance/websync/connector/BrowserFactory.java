/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Neu im Fork, ersetzt ChromeDriverWebClientInit, GeckoDriverWebClientInit,
 * PhantomJSWebClientInit sowie den eigenen Chromium-Download samt Prüfsummen-Server. Übernommen aus dem
 * Original: Browser-Argumente, Einstellungen und Camouflage-Modus. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026,
 * ergänzend zu CC BY-NC-ND 4.0). Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung
 * durch den Originalautor.
 */
package de.derrichter.finance.websync.connector;

import de.derrichter.finance.websync.utils.FileSysUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Config;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.SystemUtils;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.PageLoadStrategy;
import org.openqa.selenium.Proxy;
import org.openqa.selenium.Proxy.ProxyType;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeDriverService;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.chromium.ChromiumOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeDriverService;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxDriverService;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.openqa.selenium.firefox.GeckoDriverService;
import org.openqa.selenium.firefox.HasExtensions;
import org.openqa.selenium.logging.LogType;
import org.openqa.selenium.logging.LoggingPreferences;
import org.openqa.selenium.remote.RemoteWebDriver;
import org.openqa.selenium.remote.service.DriverFinder;
import org.openqa.selenium.remote.service.DriverService;

/**
 * Startet den Browser für die Selenium-Institute.
 *
 * <p>Verwendet wird der auf dem System installierte Google Chrome, Microsoft Edge oder Firefox. Den passenden
 * Treiber (chromedriver, msedgedriver bzw. geckodriver) besorgt der Selenium Manager direkt vom Hersteller und legt
 * ihn unter {@code ~/.cache/selenium} ab. Ist kein Chrome installiert, lädt Selenium Manager
 * "Chrome for Testing" von Google; schlägt Chrome fehl, wird Edge und dann Firefox versucht. Firefox
 * wird, falls nicht installiert, von Mozilla heruntergeladen (siehe {@link FirefoxDownload}).
 *
 * <p>Das Programm des Selenium Managers wird nicht mehr mit ausgeliefert, sondern beim ersten Abruf
 * von Maven Central in denselben Cache geholt (siehe {@link SeleniumManagerResolver}); danach ist für
 * diese Selenium-Version kein Download mehr nötig.
 *
 * <p>Die Reihenfolge lässt sich in {@code cfg/de.derrichter.finance.websync.connector.BrowserFactory.properties}
 * mit {@code browser=auto|chrome|edge|firefox} festlegen.
 */
public final class BrowserFactory {
   /** Bevorzugter Browser. */
   public enum Browser {
      AUTO,
      CHROME,
      EDGE,
      FIREFOX // Fork 1.0.25
   }

   private static final String LOG_PREFIX = "[WebSync:BrowserFactory] ";
   private static final Settings SETTINGS = new Settings(BrowserFactory.class);
   private static final File DOWNLOAD_DIR = new File(System.getProperty("java.io.tmpdir"), "chromedriver-downloads");

   private static volatile WebDriver current; // Fork 1.0.19: volatile, weil der Diagnose-Bericht ihn aus anderen Threads liest
   private static volatile String currentName = "";
   private static volatile long currentSince;

   private BrowserFactory() {
   }

   /** Ordner, in den der Browser Dateien (Kontoauszüge, CSV-Exporte) herunterlädt. */
   public static String downloadDir() {
      return DOWNLOAD_DIR.getAbsolutePath();
   }

   /** Der in den Einstellungen gewählte Browser (Standard: automatisch). */
   public static Browser configuredBrowser() {
      String value = SETTINGS.getString("browser", Browser.AUTO.name());

      try {
         return Browser.valueOf(value.trim().toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException e) {
         Logger.warn(LOG_PREFIX + "unbekannter Wert browser=" + value + ", verwende AUTO");
         return Browser.AUTO;
      }
   }

   /**
    * Ob der Browser zur Fehlersuche sichtbar (ohne {@code --headless}) gestartet wird. Gilt für alle Konten;
    * einstellbar unter Datei → Einstellungen → Mashup (Issue #6).
    */
   public static boolean isVisible() {
      return SETTINGS.getBoolean("visible", false);
   }

   /** Speichert, ob der Browser sichtbar gestartet wird (siehe {@link #isVisible()}). */
   public static void setVisible(boolean visible) {
      SETTINGS.setAttribute("visible", visible);
   }

   /**
    * Beendet einen eventuell noch laufenden Browser und startet einen neuen.
    *
    * @return der gestartete Browser
    * @throws Exception wenn weder Chrome noch Edge gestartet werden konnte
    */
   public static synchronized WebDriver start(BrowserOptions options) throws Exception {
      quitCurrent();
      prepareDownloadDir();
      if (options.isHeadless() && isVisible()) {
         options.headless(false);
         Logger.info(LOG_PREFIX + "Einstellung \"Browser sichtbar starten\" ist aktiv: Abruf läuft mit sichtbarem Browserfenster");
         WebProgressMonitor.log("Browser wird sichtbar gestartet (Einstellung zur Fehlersuche, Datei -> Einstellungen -> Mashup)");
      }

      Logger.info(LOG_PREFIX + "Browser wird vorbereitet: " + options);

      // Fork 1.0.9: Selenium Manager steckt nicht mehr im Plugin -> vor der Treibersuche besorgen
      SeleniumManagerResolver.bereitstellen();

      Browser wanted = configuredBrowser();
      List<String> failures = new ArrayList<>();
      for (Browser browser : order(wanted)) {
         // Fork 1.0.20: den Wechsel im Fortschritt begründen, bisher stand der Grund nur im Protokoll (Issue #34)
         if (!failures.isEmpty()) {
            WebProgressMonitor.log("Warnung: " + browserName(order(wanted).get(0)) + " ließ sich nicht starten, versuche " + browserName(browser) + ". Grund: " + failures.get(0)); // Fork 1.0.25: Firefox als dritter Versuch
         }

         try {
            WebDriver driver = launch(browser, options);
            current = driver;
            currentName = describe(driver).replaceAll(" \\(Session .*", "");
            currentSince = System.currentTimeMillis();
            Logger.info(LOG_PREFIX + "Browser gestartet: " + describe(driver));
            return driver;
         } catch (Exception e) {
            Logger.error(LOG_PREFIX + browser + " konnte nicht gestartet werden", e);
            failures.add(browser + ": " + DownloadFehler.lesbar(e.getMessage())); // Fork 1.0.24: mit Grund und Adresse bei Download-Fehlern
         }
      }

      // Fork 1.0.24: Lag es an einem Download, erklärt die Meldung ihn und nennt die Adresse
      String download = DownloadFehler.erklaerung(SeleniumManagerResolver.fehler(), failures);
      throw new Exception(
         "Es konnte kein Browser gestartet werden. "
            + (download.isEmpty()
               ? "Benötigt wird Google Chrome, Microsoft Edge oder Firefox (der passende Treiber wird automatisch geladen, Firefox falls nötig von Mozilla, dafür ist beim ersten Start eine Internetverbindung nötig)."
               : download)
            + "\n" + String.join("\n", failures)
            // Fork 1.0.13: unter Windows 7 erklärt die Meldung den echten Grund (Issue #20)
            + SeleniumManagerResolver.windows7Hinweis()
      );
   }

   /** Der zuletzt gestartete Browser oder {@code null}; er kann schon beendet sein. */
   public static WebDriver current() {
      return current;
   }

   /** Name und Version des zuletzt gestarteten Browsers, leer vor dem ersten Start. */
   public static String currentName() {
      return currentName;
   }

   /** Startzeit des zuletzt gestarteten Browsers (Millisekunden), 0 vor dem ersten Start. */
   public static long currentSince() {
      return currentSince;
   }

   /** Beendet den zuletzt gestarteten Browser, falls er noch läuft. */
   public static synchronized void quitCurrent() {
      if (current == null) {
         return;
      }

      try {
         current.quit();
      } catch (Exception e) {
         Logger.debug(LOG_PREFIX + "Browser war bereits beendet: " + e.getMessage());
      } finally {
         current = null;
      }
   }

   /** Beendet diesen Browser und löscht seine Downloads, außer es läuft inzwischen ein anderer. */
   public static void quit(WebDriver driver) {
      if (current == driver) { // NOPMD - gemeint ist genau dieser Browser
         quitCurrent();
         FileUtils.deleteQuietly(DOWNLOAD_DIR);
      }
   }

   private static List<Browser> order(Browser wanted) {
      switch (wanted) {
         case CHROME:
            return Arrays.asList(Browser.CHROME);
         case EDGE:
            return Arrays.asList(Browser.EDGE);
         case FIREFOX: // Fork 1.0.25
            return Arrays.asList(Browser.FIREFOX);
         default:
            return Arrays.asList(Browser.CHROME, Browser.EDGE, Browser.FIREFOX); // Fork 1.0.25: Firefox als letzter Versuch
      }
   }

   private static String browserName(Browser browser) {
      switch (browser) {
         case EDGE:
            return "Microsoft Edge";
         case FIREFOX:
            return "Firefox";
         default:
            return "Google Chrome";
      }
   }

   private static WebDriver launch(Browser browser, BrowserOptions options) throws Exception {
      if (browser == Browser.FIREFOX) { // Fork 1.0.25
         return launchFirefox(options);
      }
      WebProgressMonitor.log("Browser (" + (browser == Browser.EDGE ? "Microsoft Edge" : "Google Chrome") + ") wird gestartet ...");
      ChromiumOptions<?> browserOptions = browser == Browser.EDGE ? new EdgeOptions() : new ChromeOptions();
      configure(browser, browserOptions, options, null);

      File patchedDriver = null;
      if (options.isCamouflage()) {
         DriverFinder finder = new DriverFinder(defaultService(browser), browserOptions);
         patchedDriver = camouflageDriver(new File(finder.getDriverPath()));
         if (finder.hasBrowserPath()) {
            browserOptions.setBinary(finder.getBrowserPath());
         }
      }

      WebDriver driver = newDriver(browser, browserOptions, patchedDriver);
      // Fork 1.0.20: Scheitert der Start erst nach dem Öffnen, den Browser wieder schließen. Bisher blieb sein Fenster
      // stehen, während der Abruf mit Edge weiterlief (Issue #34).
      try {
         if (options.isCamouflage()) {
            // Zweiter Start mit dem User-Agent ohne "Headless", wie im Original
            String userAgent = String.valueOf(((JavascriptExecutor)driver).executeScript("return navigator.userAgent"));
            driver.quit();
            configure(browser, browserOptions, options, userAgent.replace("Headless", ""));
            driver = newDriver(browser, browserOptions, patchedDriver);
            // Fork 1.0.5: aus Nightly 0.9.83 übernommen – Automatisierungsmerkmal ausblenden
            ((JavascriptExecutor)driver).executeScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
         }

         warteUndTimeouts(driver);
         return driver;
      } catch (Exception startFehler) {
         try {
            driver.quit();
         } catch (Exception schonBeendet) {
            Logger.debug(LOG_PREFIX + "Browser war bereits beendet: " + schonBeendet.getMessage());
         }

         throw startFehler;
      }
   }

   /** Fork 1.0.25: gemeinsamer Abschluss für Chromium- und Firefox-Start. */
   private static void warteUndTimeouts(WebDriver driver) throws InterruptedException {
      TimeUnit.SECONDS.sleep(2L);
      driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(60L));
      driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(120L));
   }

   /** Fork 1.0.25: Firefox-Start. Geckodriver enthält kein "cdc_"-Merkmal, daher kein gepatchter Treiber. */
   private static WebDriver launchFirefox(BrowserOptions options) throws Exception {
      WebProgressMonitor.log("Browser (Firefox) wird gestartet ...");
      FirefoxOptions firefoxOptions = new FirefoxOptions();
      configureFirefox(firefoxOptions, options, null);
      WebDriver driver = newDriverFirefox(firefoxOptions);
      try {
         if (options.isCamouflage()) {
            String userAgent = String.valueOf(((JavascriptExecutor)driver).executeScript("return navigator.userAgent"));
            driver.quit();
            configureFirefox(firefoxOptions, options, userAgent.replace("Headless", ""));
            driver = newDriverFirefox(firefoxOptions);
            // Fork 1.0.25: Buster für Firefox nach dem Start installieren (Firefox kennt kein --load-extension)
            ((HasExtensions)driver).installExtension(BusterErweiterung.bereitstellen(Browser.FIREFOX).toPath());
            ((JavascriptExecutor)driver).executeScript("Object.defineProperty(navigator, 'webdriver', {get: () => undefined})");
         }
         warteUndTimeouts(driver);
         return driver;
      } catch (Exception startFehler) {
         try {
            driver.quit();
         } catch (Exception schonBeendet) {
            Logger.debug(LOG_PREFIX + "Browser war bereits beendet: " + schonBeendet.getMessage());
         }
         throw startFehler;
      }
   }

   private static void configureFirefox(FirefoxOptions target, BrowserOptions options, String userAgent) throws Exception {
      if (userAgent != null) {
         target.addPreference("general.useragent.override", userAgent);
         return;
      }
      target.setBinary(FirefoxDownload.bereitstellen().toPath());
      target.setAcceptInsecureCerts(options.isAcceptInsecureCerts());
      target.setPageLoadStrategy(PageLoadStrategy.NONE);
      target.setProxy(jameicaProxy());
      target.addPreference("browser.download.dir", DOWNLOAD_DIR.getAbsolutePath());
      target.addPreference("browser.download.folderList", 2);
      target.addPreference("browser.helperApps.neverAsk.saveToDisk", "application/octet-stream,text/csv,application/pdf");
      target.addPreference("intl.accept_languages", "de-DE,de,en-US,en");
      if (options.isCamouflage()) {
         target.addPreference("dom.webdriver.enabled", false);
         target.addPreference("marionette.enabled", false);
      }
      if (options.isHeadless()) {
         target.addArguments("-headless");
      }
      if (!options.isWebSecurity()) {
         target.addArguments("--disable-web-security");
      }
   }

   private static WebDriver newDriverFirefox(FirefoxOptions options) {
      File logFile = Path.of(Application.getConfig().getWorkDir()).resolve("geckodriver.log").toFile(); // Fork 1.0.25: über Path, sonst PATH_TRAVERSAL_IN
      GeckoDriverService.Builder builder = new GeckoDriverService.Builder().withLogFile(logFile);
      return new FirefoxDriver(builder.build(), options);
   }

   private static DriverService defaultService(Browser browser) {
      return browser == Browser.EDGE ? EdgeDriverService.createDefaultService() : ChromeDriverService.createDefaultService();
   }

   private static WebDriver newDriver(Browser browser, ChromiumOptions<?> options, File driverExecutable) {
      File logFile = new File(Application.getConfig().getWorkDir(), "chromedriver.log");
      if (browser == Browser.EDGE) {
         EdgeDriverService.Builder builder = new EdgeDriverService.Builder().withLogFile(logFile);
         if (driverExecutable != null) {
            builder.usingDriverExecutable(driverExecutable);
         }

         return new EdgeDriver(builder.build(), (EdgeOptions)options);
      }

      ChromeDriverService.Builder builder = new ChromeDriverService.Builder().withLogFile(logFile);
      if (driverExecutable != null) {
         builder.usingDriverExecutable(driverExecutable);
      }

      return new ChromeDriver(builder.build(), (ChromeOptions)options);
   }

   /**
    * Überträgt die Einstellungen auf die Browser-Optionen. Bei einem zweiten Aufruf (Camouflage)
    * werden die Argumente neu gesetzt; ChromiumOptions hängt Argumente nur an, daher werden die
    * Optionen in diesem Fall nur um den User-Agent ergänzt.
    */
   private static void configure(Browser browser, ChromiumOptions<?> target, BrowserOptions options, String userAgent) throws Exception {
      if (userAgent != null) {
         target.addArguments("--user-agent=" + userAgent);
         return;
      }

      target.setAcceptInsecureCerts(options.isAcceptInsecureCerts());
      target.setPageLoadStrategy(PageLoadStrategy.NONE);
      target.setProxy(jameicaProxy());

      Map<String, Object> prefs = new HashMap<>();
      prefs.put("profile.default_content_settings.popups", 0);
      prefs.put("credentials_enable_service", false);
      prefs.put("profile.password_manager_enabled", false);
      prefs.put("download.prompt_for_download", false);
      prefs.put("download.directory_upgrade", true);
      // Fork 1.0.19: sonst blockiert Chrome ab der zweiten Datei, die ohne echten Mausklick lädt (Kartenabrechnungen von Santander, Issue #21)
      prefs.put("profile.default_content_setting_values.automatic_downloads", 1);
      prefs.put("download.default_directory", DOWNLOAD_DIR.getAbsolutePath());
      prefs.put("intl.accept_languages", "de-DE,de,en-US,en");

      List<String> args = new ArrayList<>(Arrays.asList(
         "--lang=de-DE",
         "--disable-geolocation",
         "--disable-password-generation",
         "--no-default-browser-check",
         "--no-first-run",
         "--disable-search-engine-choice-screen",
         "--deny-permission-prompts",
         "--disable-browser-side-navigation",
         "--disable-sync",
         "--enable-features=NetworkServiceInProcess",
         "--disable-features=NetworkService",
         "--check-for-update-interval=0",
         "--disable-component-update",
         "--extensions-update-frequency=0",
         "--window-size=1900,1000",
         "--start-maximized",
         "--dns-prefetch-disable",
         "--no-sandbox",
         "--disable-setuid-sandbox",
         "--disable-dev-shm-usage"
      ));

      if (options.isCamouflage()) {
         target.setExperimentalOption("useAutomationExtension", false);
         target.setExperimentalOption("excludeSwitches", Arrays.asList("enable-automation"));
         // Fork 1.0.25: Buster-ZIP je Browser von GitHub laden und entpacken statt CRX mitliefern
         File erweiterung = BusterErweiterung.bereitstellen(browser);
         args.add("--load-extension=" + erweiterung.getAbsolutePath());
         args.add("--disable-extensions-except=" + erweiterung.getAbsolutePath());
         args.add("--disable-blink-features=AutomationControlled");
      } else {
         prefs.put("plugins.always_open_pdf_externally", true);
         args.add("--disable-notifications");
         args.add("--disable-extensions");
      }

      if (options.isHeadless()) {
         args.add("--headless=new");
         // Fork 1.0.5: laut Nightly 0.9.83 – feste Bildschirmgröße für den Headless-Modus
         args.add("--screen-info={0,0 1920x1080}");
      }

      if (!options.isWebSecurity()) {
         args.add("--disable-web-security");
      }

      target.setExperimentalOption("prefs", prefs);
      target.addArguments(args);

      // Netzwerk-Ereignisse mitschreiben (für NetworkCapture)
      LoggingPreferences logPrefs = new LoggingPreferences();
      logPrefs.enable(LogType.PERFORMANCE, Level.ALL);
      target.setCapability(browser == Browser.EDGE ? "ms:loggingPrefs" : "goog:loggingPrefs", logPrefs);
   }

   /** Proxy aus den Jameica-Einstellungen; "Systemproxy verwenden" überlässt die Wahl dem Browser. */
   private static Proxy jameicaProxy() {
      Config config = Application.getConfig();
      Proxy proxy = new Proxy();
      if (config.getUseSystemProxy()) {
         proxy.setProxyType(ProxyType.SYSTEM);
         return proxy;
      }

      String httpHost = config.getProxyHost();
      int httpPort = config.getProxyPort();
      String httpsHost = config.getHttpsProxyHost();
      int httpsPort = config.getHttpsProxyPort();
      boolean http = StringUtils.isNotBlank(httpHost) && httpPort > 0;
      boolean https = StringUtils.isNotBlank(httpsHost) && httpsPort > 0;
      if (!http && !https) {
         proxy.setProxyType(ProxyType.DIRECT);
         return proxy;
      }

      proxy.setProxyType(ProxyType.MANUAL);
      if (http) {
         proxy.setHttpProxy(httpHost + ":" + httpPort);
      }

      if (https) {
         proxy.setSslProxy(httpsHost + ":" + httpsPort);
      } else {
         proxy.setSslProxy(httpHost + ":" + httpPort);
      }

      return proxy;
   }

   /**
    * Kopiert den Treiber und ersetzt die verräterische Kennung "cdc_..." (Camouflage-Modus des Originals).
    * Die Kopie liegt im Temp-Ordner, der Treiber im Cache von Selenium Manager bleibt unverändert.
    */
   private static File camouflageDriver(File driver) throws Exception {
      File dir = new File(System.getProperty("java.io.tmpdir"), "mashup-driver-camouflage");
      Files.createDirectories(dir.toPath());
      File copy = new File(dir, driver.getName());
      Files.copy(driver.toPath(), copy.toPath(), StandardCopyOption.REPLACE_EXISTING);
      if (!copy.canExecute() && !copy.setExecutable(true)) {
         throw new IOException("Treiber-Kopie kann nicht ausführbar gemacht werden: " + copy);
      }

      FileSysUtils.replaceKeyWithRadndomInBinary(copy.getAbsolutePath(), "cdc_", 22);
      signiereAufMac(copy);
      return copy;
   }

   /**
    * Fork 1.0.20: Die geänderte Kopie hat keine gültige Signatur mehr; macOS beendet sie dann auf Apple-Prozessoren
    * sofort (Exit-Code 137). Eine lokale Signatur ohne Zertifikat genügt.
    */
   @SuppressWarnings("PMD.CloseResource") // Fork 1.0.20: Process.close() gibt es nicht in der Java-17-API; der Prozess ist nach waitFor/destroy beendet
   private static void signiereAufMac(File copy) throws IOException, InterruptedException {
      if (!SystemUtils.IS_OS_MAC) {
         return;
      }

      String name = "msedgedriver".equals(copy.getName()) ? "msedgedriver" : "chromedriver";
      Process codesign = new ProcessBuilder("/usr/bin/codesign", "--force", "--sign", "-", name)
         .directory(copy.getParentFile())
         .redirectErrorStream(true)
         .redirectOutput(ProcessBuilder.Redirect.DISCARD)
         .start();
      if (!codesign.waitFor(30L, TimeUnit.SECONDS) || codesign.exitValue() != 0) {
         codesign.destroy();
         Logger.warn(LOG_PREFIX + "Treiber-Kopie konnte nicht signiert werden, der Browser startet vermutlich nicht");
      }
   }

   private static void prepareDownloadDir() throws IOException {
      if (DOWNLOAD_DIR.exists()) {
         FileUtils.forceDelete(DOWNLOAD_DIR);
      }

      FileUtils.forceMkdir(DOWNLOAD_DIR);
   }

   private static String describe(WebDriver driver) {
      if (driver instanceof RemoteWebDriver) {
         RemoteWebDriver remote = (RemoteWebDriver)driver;
         return remote.getCapabilities().getBrowserName() + " " + remote.getCapabilities().getBrowserVersion() + " (Session " + remote.getSessionId() + ")";
      }

      return driver.toString();
   }
}
