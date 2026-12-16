/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für das Nachladen des Selenium Managers (ohne Netzwerk): Betriebssystem-Zuordnung,
 * Cache-Ordner, Prüfsummenvergleich und das Entpacken eines erfundenen Archivs.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.connector.SeleniumManagerResolver.Plattform;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SeleniumManagerResolverTest {

   @Test
   void plattformWirdAusBetriebssystemErkannt() {
      assertEquals(Plattform.WINDOWS, Plattform.ermittle("Windows 11", "amd64"));
      assertEquals(Plattform.WINDOWS, Plattform.ermittle("Windows 11", "aarch64"));
      assertEquals(Plattform.MACOS, Plattform.ermittle("Mac OS X", "aarch64"));
      assertEquals(Plattform.MACOS, Plattform.ermittle("darwin", "x86_64"));
      assertEquals(Plattform.LINUX_X86_64, Plattform.ermittle("Linux", "amd64"));
      assertEquals(Plattform.LINUX_X86_64, Plattform.ermittle("Linux", "x86_64"));
      assertEquals(Plattform.LINUX_ARM64, Plattform.ermittle("Linux", "aarch64"));
      assertEquals(Plattform.LINUX_ARM64, Plattform.ermittle("Linux", "armv7l"));
      assertNull(Plattform.ermittle("SunOS", "amd64"));
      assertNull(Plattform.ermittle(null, null));
   }

   @Test
   void programmteilLiegtImJarWieBeiSelenium() {
      assertEquals("org/openqa/selenium/manager/windows/selenium-manager.exe", Plattform.WINDOWS.eintrag());
      assertEquals("org/openqa/selenium/manager/macos/selenium-manager", Plattform.MACOS.eintrag());
      assertEquals("org/openqa/selenium/manager/linux-x86_64/selenium-manager", Plattform.LINUX_X86_64.eintrag());
      assertEquals("org/openqa/selenium/manager/linux-arm64/selenium-manager", Plattform.LINUX_ARM64.eintrag());
   }

   @Test
   void zielDateiNutztDenOrdnerVonSelenium(@TempDir Path cache) {
      File datei = SeleniumManagerResolver.zielDatei(cache.toFile(), "4.55.0", Plattform.WINDOWS);
      assertEquals("selenium-manager.exe", datei.getName());
      assertEquals("4.55.0", datei.getParentFile().getName());
      assertEquals("manager", datei.getParentFile().getParentFile().getName());
      assertEquals(cache.toFile().getAbsolutePath(), datei.getParentFile().getParentFile().getParentFile().getAbsolutePath());

      assertEquals("selenium-manager", SeleniumManagerResolver.zielDatei(cache.toFile(), "4.55.0", Plattform.LINUX_ARM64).getName());
   }

   @Test
   void cacheverzeichnisNimmtDieSystemeigenschaft(@TempDir Path ordner) {
      String vorher = System.getProperty(SeleniumManagerResolver.EIGENSCHAFT_CACHE);
      try {
         System.setProperty(SeleniumManagerResolver.EIGENSCHAFT_CACHE, ordner.toString());
         assertEquals(ordner.toFile().getAbsolutePath(), SeleniumManagerResolver.cacheverzeichnis().getAbsolutePath());
      } finally {
         if (vorher == null) {
            System.clearProperty(SeleniumManagerResolver.EIGENSCHAFT_CACHE);
         } else {
            System.setProperty(SeleniumManagerResolver.EIGENSCHAFT_CACHE, vorher);
         }
      }
   }

   @Test
   void pruefsummenWerdenWieGeschriebenVerglichen() {
      String summe = "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad";
      assertTrue(SeleniumManagerResolver.pruefsummenStimmen(summe, summe));
      assertTrue(SeleniumManagerResolver.pruefsummenStimmen("  " + summe.toUpperCase() + "\n", summe));
      assertFalse(SeleniumManagerResolver.pruefsummenStimmen(summe, summe.substring(1)));
      assertFalse(SeleniumManagerResolver.pruefsummenStimmen("", summe));
      assertFalse(SeleniumManagerResolver.pruefsummenStimmen(null, summe));
   }

   @Test
   void sha256EinerDatei(@TempDir Path ordner) throws Exception {
      Path datei = ordner.resolve("abc.txt");
      Files.write(datei, "abc".getBytes(StandardCharsets.UTF_8));

      assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", SeleniumManagerResolver.sha256(datei.toFile()));
   }

   @Test
   void entpacktNurDasProgrammteilFuerDasEigeneSystem(@TempDir Path ordner) throws Exception {
      Path archiv = ordner.resolve("selenium-manager-0.0.1.jar");
      byte[] programm = "nur eine Attrappe, kein echtes Programm".getBytes(StandardCharsets.UTF_8);
      erzeugeArchiv(archiv, Plattform.WINDOWS.eintrag(), programm);

      File ziel = SeleniumManagerResolver.zielDatei(ordner.resolve("cache").toFile(), "0.0.1", Plattform.WINDOWS);
      assertFalse(ziel.exists());

      SeleniumManagerResolver.entpacke(archiv.toFile(), Plattform.WINDOWS, ziel);

      assertTrue(ziel.isFile());
      assertArrayEquals(programm, Files.readAllBytes(ziel.toPath()));
   }

   @Test
   void entpackenMeldetFehlendesProgrammteil(@TempDir Path ordner) throws Exception {
      Path archiv = ordner.resolve("selenium-manager-0.0.1.jar");
      erzeugeArchiv(archiv, Plattform.MACOS.eintrag(), "Attrappe".getBytes(StandardCharsets.UTF_8));

      File ziel = SeleniumManagerResolver.zielDatei(ordner.toFile(), "0.0.1", Plattform.LINUX_ARM64);
      Exception fehler = assertThrows(Exception.class, () -> SeleniumManagerResolver.entpacke(archiv.toFile(), Plattform.LINUX_ARM64, ziel));

      assertTrue(fehler.getMessage().contains(Plattform.LINUX_ARM64.eintrag()), fehler.getMessage());
      assertFalse(ziel.exists());
   }

   private static void erzeugeArchiv(Path archiv, String eintrag, byte[] inhalt) throws IOException {
      try (OutputStream strom = Files.newOutputStream(archiv); ZipOutputStream zip = new ZipOutputStream(strom)) {
         zip.putNextEntry(new ZipEntry("org/openqa/selenium/manager/SeleniumManager.class"));
         zip.write("Klassen-Attrappe".getBytes(StandardCharsets.UTF_8));
         zip.closeEntry();

         zip.putNextEntry(new ZipEntry(eintrag));
         zip.write(inhalt);
         zip.closeEntry();
      }
   }
}
