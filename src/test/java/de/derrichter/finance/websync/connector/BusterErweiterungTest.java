/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das dynamische Laden von Buster (ohne Netzwerk): Browser-Zuordnung,
 * Prüfsummen und das Entpacken eines erfundenen Archivs, inkl. Ablehnung von Einträgen
 * außerhalb des Zielordners. Nutzung, Veränderung und Weitergabe nur unentgeltlich und
 * nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.connector.BrowserFactory.Browser;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BusterErweiterungTest {

   @Test
   void browserWirdAufZipDateiUndPruefsummeAbgebildet() {
      assertEquals("chrome", BusterErweiterung.browserName(Browser.CHROME));
      assertEquals("edge", BusterErweiterung.browserName(Browser.EDGE));
      assertEquals("firefox", BusterErweiterung.browserName(Browser.FIREFOX));
      assertEquals("buster_captcha_solver_for_humans-3.4.2-chrome.zip", BusterErweiterung.dateiname(Browser.CHROME));
      assertEquals("buster_captcha_solver_for_humans-3.4.2-edge.zip", BusterErweiterung.dateiname(Browser.EDGE));
      assertEquals("buster_captcha_solver_for_humans-3.4.2-firefox.zip", BusterErweiterung.dateiname(Browser.FIREFOX));
      assertEquals(64, BusterErweiterung.pruefsumme(Browser.CHROME).length());
      assertEquals(64, BusterErweiterung.pruefsumme(Browser.EDGE).length());
      assertEquals(64, BusterErweiterung.pruefsumme(Browser.FIREFOX).length());
      assertTrue(!BusterErweiterung.pruefsumme(Browser.CHROME).equals(BusterErweiterung.pruefsumme(Browser.EDGE)));
      assertTrue(!BusterErweiterung.pruefsumme(Browser.FIREFOX).equals(BusterErweiterung.pruefsumme(Browser.CHROME)));
   }

   @Test
   void archivWirdEntpackt(@TempDir Path ordner) throws Exception {
      Path archiv = ordner.resolve("buster.zip");
      try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archiv))) {
         zip.putNextEntry(new ZipEntry("manifest.json"));
         zip.write("{\"manifest_version\":3}".getBytes(StandardCharsets.UTF_8));
         zip.closeEntry();
         zip.putNextEntry(new ZipEntry("src/"));
         zip.closeEntry();
         zip.putNextEntry(new ZipEntry("src/background/script.js"));
         zip.write("// erfundene Erweiterung".getBytes(StandardCharsets.UTF_8));
         zip.closeEntry();
      }

      File ziel = ordner.resolve("entpackt").toFile();
      BusterErweiterung.entpacke(archiv.toFile(), ziel);

      assertTrue(new File(ziel, "manifest.json").isFile());
      assertEquals("// erfundene Erweiterung", Files.readString(new File(ziel, "src/background/script.js").toPath()));
   }

   @Test
   void eintragAusserhalbDesZielordnersWirdAbgelehnt(@TempDir Path ordner) throws Exception {
      Path archiv = ordner.resolve("schlecht.zip");
      try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archiv))) {
         zip.putNextEntry(new ZipEntry("../aussen.txt"));
         zip.write("x".getBytes(StandardCharsets.UTF_8));
         zip.closeEntry();
      }

      assertThrows(Exception.class, () -> BusterErweiterung.entpacke(archiv.toFile(), ordner.resolve("ziel").toFile()));
      assertTrue(Files.notExists(ordner.resolve("aussen.txt")));
   }

   @Test
   void archivOhneManifestWirdAbgelehnt(@TempDir Path ordner) throws Exception {
      Path archiv = ordner.resolve("ohne-manifest.zip");
      try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(archiv))) {
         zip.putNextEntry(new ZipEntry("script.js"));
         zip.write("// ohne manifest".getBytes(StandardCharsets.UTF_8));
         zip.closeEntry();
      }

      assertThrows(Exception.class, () -> BusterErweiterung.entpacke(archiv.toFile(), ordner.resolve("ziel").toFile()));
   }

   @Test
   void cacheOrdnerLiegtUnterDemBenutzerordner() {
      File cache = BusterErweiterung.cacheverzeichnis();
      assertTrue(cache.getAbsolutePath().contains("hibiscus-mashup"));
      assertTrue(cache.getAbsolutePath().contains("buster"));
   }
}
