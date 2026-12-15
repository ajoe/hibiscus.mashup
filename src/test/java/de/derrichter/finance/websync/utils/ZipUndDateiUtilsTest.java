/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für ZipFileUtils und FileSysUtils.getTheNewestFile(s), deren veraltete
 * Bibliotheksaufrufe in 1.0.8 ersetzt wurden. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ZipUndDateiUtilsTest {

   @TempDir
   Path tmp;

   @Test
   void packenUndEntpackenErgibtDieselbenDateien() throws Exception {
      Path quelle = Files.createDirectories(tmp.resolve("quelle"));
      Files.writeString(quelle.resolve("a.txt"), "Umsätze äöüß €", StandardCharsets.UTF_8);
      Path unter = Files.createDirectories(quelle.resolve("unter"));
      byte[] binaer = new byte[70_000];
      for (int i = 0; i < binaer.length; i++) {
         binaer[i] = (byte) (i * 31);
      }
      Files.write(unter.resolve("b.bin"), binaer);

      File zip = tmp.resolve("test.zip").toFile();
      ZipFileUtils.compressDirectory(quelle.toFile(), false, zip);
      assertTrue(zip.length() > 0);

      File ziel = tmp.resolve("ziel").toFile();
      ZipFileUtils.extractAll(zip, ziel);
      assertEquals("Umsätze äöüß €", Files.readString(ziel.toPath().resolve("a.txt"), StandardCharsets.UTF_8));
      assertArrayEquals(binaer, Files.readAllBytes(ziel.toPath().resolve("unter/b.bin")));

      File einzeln = tmp.resolve("einzeln").toFile();
      einzeln.mkdirs();
      ZipFileUtils.extract("a.txt", zip, einzeln);
      assertTrue(new File(einzeln, "a.txt").isFile());
   }

   @Test
   void neuesteDateiMitEndung() throws Exception {
      Path alt = Files.writeString(tmp.resolve("auszug-alt.csv"), "1");
      Path neu = Files.writeString(tmp.resolve("auszug-neu.csv"), "2");
      Path anders = Files.writeString(tmp.resolve("noch-neuer.pdf"), "3");
      Files.setLastModifiedTime(alt, FileTime.fromMillis(1_000_000_000_000L));
      Files.setLastModifiedTime(neu, FileTime.fromMillis(1_100_000_000_000L));
      Files.setLastModifiedTime(anders, FileTime.fromMillis(1_200_000_000_000L));

      assertEquals("auszug-neu.csv", FileSysUtils.getTheNewestFile(tmp.toString(), "csv").getName());
      File[] eins = FileSysUtils.getTheNewestFiles(tmp.toString(), "csv", 1);
      assertEquals(1, eins.length);
      assertEquals("auszug-neu.csv", eins[0].getName());
   }

   /**
    * Bekannter Fehler aus dem Original (nicht korrigiert, siehe AGENTS.md): Gibt es höchstens so viele
    * Dateien wie angefordert, bleibt der letzte Platz leer (null). Betrifft das Sammeln der
    * Log-Archive für die Support-Datei (SysUtils, 7 *.gz-Dateien).
    */
   @Test
   void neuesteDateienBeiZuWenigDateienEnthaeltNull() throws Exception {
      Files.writeString(tmp.resolve("a.csv"), "1");
      Files.writeString(tmp.resolve("b.csv"), "2");
      File[] ergebnis = FileSysUtils.getTheNewestFiles(tmp.toString(), "csv", 2);
      assertEquals(2, ergebnis.length);
      assertNotNull(ergebnis[0]);
      assertNull(ergebnis[1]);
   }
}
