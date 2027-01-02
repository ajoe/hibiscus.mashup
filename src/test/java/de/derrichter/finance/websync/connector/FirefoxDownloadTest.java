/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für FirefoxDownload (ohne Netzwerk): Versionserkennung aus der
 * Weiterleitungsadresse, OS-Parameter und Ausführungsdatei je Plattform.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.net.URI;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class FirefoxDownloadTest {

   @Test
   void versionWirdAusWeiterleitungsadresseErkannt() {
      assertEquals("162.0.2", FirefoxDownload.versionAusAdresse(URI.create(
         "https://download-installer.cdn.mozilla.net/pub/firefox/releases/162.0.2/mac/de/Firefox%20162.0.2.dmg")));
      assertEquals("150.0", FirefoxDownload.versionAusAdresse(URI.create(
         "https://example.invalid/pub/firefox/releases/150.0/linux-x86_64/de/firefox-150.0.tar.xz")));
      assertThrows(IllegalArgumentException.class,
         () -> FirefoxDownload.versionAusAdresse(URI.create("https://example.invalid/keine-version")));
   }

   @Test
   void osParameterUndAusfuehrbareDateiJePlattform() {
      assertEquals("osx", FirefoxDownload.osParameter(FirefoxDownload.Plattform.MACOS));
      assertEquals("win64", FirefoxDownload.osParameter(FirefoxDownload.Plattform.WINDOWS));
      Path basis = Path.of("/cache/firefox/162.0.2");
      assertEquals(basis.resolve("Firefox.app/Contents/MacOS/firefox"),
         FirefoxDownload.ausfuehrbareDatei(basis, FirefoxDownload.Plattform.MACOS));
      assertEquals(basis.resolve("firefox/firefox"),
         FirefoxDownload.ausfuehrbareDatei(basis, FirefoxDownload.Plattform.LINUX));
      assertEquals(basis.resolve("firefox.exe"),
         FirefoxDownload.ausfuehrbareDatei(basis, FirefoxDownload.Plattform.WINDOWS));
   }

   @Test
   void pruefsummeWirdAusSha256sumsListeGefunden() {
      // Fork 1.0.28: Zeilenform "<hex>  <relativer Pfad>", wie Mozilla sie veröffentlicht (erfundene Werte)
      String liste = "1111111111111111111111111111111111111111111111111111111111111111  linux-x86_64/de/firefox-150.0.tar.xz\n"
         + "2222222222222222222222222222222222222222222222222222222222222222  mac/de/Firefox 150.0.dmg\n";
      URI dmg = URI.create("https://download-installer.cdn.mozilla.net/pub/firefox/releases/150.0/mac/de/Firefox%20150.0.dmg");
      assertEquals("mac/de/Firefox 150.0.dmg", FirefoxDownload.relativerPfad(dmg));
      assertEquals("2222222222222222222222222222222222222222222222222222222222222222",
         FirefoxDownload.pruefsummeAusListe(liste, FirefoxDownload.relativerPfad(dmg)));
      assertEquals(null, FirefoxDownload.pruefsummeAusListe(liste, "linux-aarch64/de/firefox-150.0.tar.xz"));
      assertThrows(IllegalArgumentException.class,
         () -> FirefoxDownload.relativerPfad(URI.create("https://example.invalid/kein-release")));
   }

   @Test
   void cacheOrdnerEnthaeltFirefox() {
      assertEquals(true, FirefoxDownload.cacheOrdner().getFileName().toString().equals("firefox"));
   }
}
