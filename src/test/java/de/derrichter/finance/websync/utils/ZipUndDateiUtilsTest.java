/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für ZipFileUtils und FileSysUtils.getTheNewestFiles, deren veraltete
 * Bibliotheksaufrufe in 1.0.8 ersetzt wurden. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ZipUndDateiUtilsTest {

   @TempDir
   Path tmp;

   /** Fork 1.0.25: gepackt wird mit java.util.zip statt commons-compress. */
   @Test
   void packenErgibtDieselbenDateien() throws Exception {
      Path quelle = Files.createDirectories(tmp.resolve("quelle"));
      Path text = Files.writeString(quelle.resolve("Umsätze ß.txt"), "Umsätze äöüß €", StandardCharsets.UTF_8);
      Files.setLastModifiedTime(text, FileTime.fromMillis(1_100_000_000_000L));
      Files.writeString(quelle.resolve(".DS_Store"), "x");
      Files.createDirectories(quelle.resolve("leer"));
      Path unter = Files.createDirectories(quelle.resolve("unter"));
      byte[] binaer = new byte[70_000];
      for (int i = 0; i < binaer.length; i++) {
         binaer[i] = (byte) (i * 31);
      }
      Files.write(unter.resolve("b.bin"), binaer);

      File zip = tmp.resolve("test.zip").toFile();
      ZipFileUtils.compressDirectory(quelle.toFile(), false, zip);

      try (ZipFile archiv = new ZipFile(zip)) {
         assertEquals(Set.of("Umsätze ß.txt", "leer/", "unter/", "unter/b.bin"), namen(archiv));
         ZipEntry eintrag = archiv.getEntry("Umsätze ß.txt");
         assertEquals(FileTime.fromMillis(1_100_000_000_000L), eintrag.getLastModifiedTime());
         assertEquals("Umsätze äöüß €", new String(archiv.getInputStream(eintrag).readAllBytes(), StandardCharsets.UTF_8));
         assertArrayEquals(binaer, archiv.getInputStream(archiv.getEntry("unter/b.bin")).readAllBytes());
      }
   }

   /** Fork 1.0.25: So packt HTMLUnitUtils das Screenshot-Archiv: Der Ordner selbst steht mit im Archiv. */
   @Test
   void packenMitOrdnerImArchiv() throws Exception {
      Path quelle = Files.createDirectories(tmp.resolve("quelle"));
      Files.writeString(quelle.resolve("a.html"), "A");

      File zip = tmp.resolve("test.zip").toFile();
      ZipFileUtils.compressDirectory(quelle.toFile(), true, zip);

      try (ZipFile archiv = new ZipFile(zip)) {
         assertEquals(Set.of("quelle/", "quelle/a.html"), namen(archiv));
      }
   }

   private static Set<String> namen(ZipFile archiv) {
      return archiv.stream().map(ZipEntry::getName).collect(Collectors.toSet());
   }

   /** Fork 1.0.20: Die Kennung steht im Treiber als Name in JavaScript, vorn darf deshalb keine Ziffer stehen (Issue #34). */
   @Test
   void zufallskennungIstEinGueltigerName() throws Exception {
      Path treiber = tmp.resolve("treiber.bin");
      for (int i = 0; i < 200; i++) {
         Files.writeString(treiber, "window.cdc_adoQpoasnfa76pfcZLmcfl_Array;", StandardCharsets.US_ASCII);
         FileSysUtils.replaceKeyWithRadndomInBinary(treiber.toString(), "cdc_", 22);
         String neu = Files.readString(treiber, StandardCharsets.US_ASCII);
         assertTrue(neu.matches("window\\.[a-zA-Z][a-zA-Z0-9]{2}_[a-zA-Z0-9]{22}_Array;"), neu);
      }
   }

   @Test
   void neuesteDateiMitEndung() throws Exception {
      Path alt = Files.writeString(tmp.resolve("auszug-alt.csv"), "1");
      Path neu = Files.writeString(tmp.resolve("auszug-neu.csv"), "2");
      Path anders = Files.writeString(tmp.resolve("noch-neuer.pdf"), "3");
      Files.setLastModifiedTime(alt, FileTime.fromMillis(1_000_000_000_000L));
      Files.setLastModifiedTime(neu, FileTime.fromMillis(1_100_000_000_000L));
      Files.setLastModifiedTime(anders, FileTime.fromMillis(1_200_000_000_000L));

      File[] eins = FileSysUtils.getTheNewestFiles(tmp.toString(), "csv", 1);
      assertEquals(1, eins.length);
      assertEquals("auszug-neu.csv", eins[0].getName());
   }

   /**
    * Fehler des Originals, behoben in 1.0.10: Gab es höchstens so viele Dateien wie angefordert, blieb
    * der letzte Platz leer (null) – beim Sammeln der Log-Archive für die Support-Datei (SysUtils,
    * 7 *.gz-Dateien) drohte dann eine NullPointerException.
    */
   @Test
   void neuesteDateienBeiGleichVielenDateien() throws Exception {
      Files.writeString(tmp.resolve("a.csv"), "1");
      Files.writeString(tmp.resolve("b.csv"), "2");
      File[] ergebnis = FileSysUtils.getTheNewestFiles(tmp.toString(), "csv", 2);
      assertEquals(2, ergebnis.length);
      assertNotNull(ergebnis[0]);
      assertNotNull(ergebnis[1]);
   }

   @Test
   void neuesteDateienBeiZuWenigDateienOhneLeerePlaetze() throws Exception {
      Files.writeString(tmp.resolve("a.gz"), "1");
      Files.writeString(tmp.resolve("b.gz"), "2");
      Files.writeString(tmp.resolve("c.gz"), "3");
      File[] ergebnis = FileSysUtils.getTheNewestFiles(tmp.toString(), "gz", 7);
      assertEquals(3, ergebnis.length);
      for (File f : ergebnis) {
         assertNotNull(f);
      }
   }

   /** Fork 1.0.10: zuletzt geänderte Datei eines Ordners (Unterordner zählen nicht). */
   @Test
   void zuletztGeaenderteDatei() throws Exception {
      Files.writeString(tmp.resolve("alt.pdf"), "1");
      Files.writeString(tmp.resolve("neu.pdf"), "2");
      Files.createDirectories(tmp.resolve("ordner"));
      Files.setLastModifiedTime(tmp.resolve("alt.pdf"), FileTime.fromMillis(1_000_000_000_000L));
      Files.setLastModifiedTime(tmp.resolve("neu.pdf"), FileTime.fromMillis(1_100_000_000_000L));
      Files.setLastModifiedTime(tmp.resolve("ordner"), FileTime.fromMillis(1_200_000_000_000L));
      assertEquals("neu.pdf", FileSysUtils.lastFileModified(tmp.toString()).getName());
   }

   /** Fork 1.0.27: Charakterisierung des bisher unveränderten Löschablaufs. */
   @Test
   void forceDeleteTargetEntferntDateiUndOrdner() throws Exception {
      Path datei = Files.writeString(tmp.resolve("datei.txt"), "x");
      FileSysUtils.forceDeleteTarget(datei.toFile());
      assertTrue(Files.notExists(datei));

      Path ordner = Files.createDirectories(tmp.resolve("ordner"));
      Files.writeString(Files.createDirectories(ordner.resolve("unter")).resolve("datei.txt"), "x");
      FileSysUtils.forceDeleteTarget(ordner.toFile());
      assertTrue(Files.notExists(ordner));
   }

   /** Fork 1.0.27: Charakterisierung der binären Ersetzung vor der Stream-Bereinigung. */
   @Test
   void zufallskennungLaesstUmgebungstextUnveraendert() throws Exception {
      Path treiber = tmp.resolve("treiber.bin");
      Files.writeString(treiber, "vor window.cdc_adoQpoasnfa76pfcZLmcfl_Array nach", StandardCharsets.US_ASCII);
      FileSysUtils.replaceKeyWithRadndomInBinary(treiber.toString(), "cdc_", 22);
      String neu = Files.readString(treiber, StandardCharsets.US_ASCII);
      assertTrue(neu.matches("vor window\\.[a-zA-Z][a-zA-Z0-9]{2}_[a-zA-Z0-9]{22}_Array nach"), neu);
   }
}
