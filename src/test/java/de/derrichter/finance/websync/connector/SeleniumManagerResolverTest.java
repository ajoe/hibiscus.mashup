/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Nachladen des Selenium Managers (ohne Netzwerk): Betriebssystem-Zuordnung,
 * Cache-Ordner, Prüfsummenvergleich, das Entpacken eines erfundenen Archivs und den Windows-7-Hinweis.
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

import com.sun.net.httpserver.HttpServer;
import de.derrichter.finance.websync.connector.SeleniumManagerResolver.Plattform;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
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
   void windows7WirdErkanntUndErklaert() {
      assertTrue(SeleniumManagerResolver.istWindows7OderAelter("6.1"));
      assertTrue(SeleniumManagerResolver.istWindows7OderAelter("6.1 (Build 7601)"));
      assertTrue(SeleniumManagerResolver.istWindows7OderAelter("6.0"));
      assertFalse(SeleniumManagerResolver.istWindows7OderAelter("6.2"));
      assertFalse(SeleniumManagerResolver.istWindows7OderAelter("10.0"));
      assertFalse(SeleniumManagerResolver.istWindows7OderAelter(null));
      assertFalse(SeleniumManagerResolver.istWindows7OderAelter(""));

      String vorherName = System.getProperty("os.name");
      String vorherVersion = System.getProperty("os.version");
      try {
         System.setProperty("os.name", "Windows 7");
         System.setProperty("os.version", "6.1");
         assertTrue(SeleniumManagerResolver.windows7Hinweis().contains("Windows 7"));
         assertTrue(SeleniumManagerResolver.windows7Hinweis().startsWith("\n"));

         System.setProperty("os.version", "10.0");
         assertEquals("", SeleniumManagerResolver.windows7Hinweis());

         // Linux-Kernel melden Versionen wie "6.1.0-18-amd64" - kein Windows, kein Hinweis
         System.setProperty("os.name", "Linux");
         System.setProperty("os.version", "6.1.0-18-amd64");
         assertEquals("", SeleniumManagerResolver.windows7Hinweis());
      } finally {
         if (vorherName == null) {
            System.clearProperty("os.name");
         } else {
            System.setProperty("os.name", vorherName);
         }

         if (vorherVersion == null) {
            System.clearProperty("os.version");
         } else {
            System.setProperty("os.version", vorherVersion);
         }
      }
   }

   @Test
   void programmteilLiegtImJarWieBeiSelenium() {
      assertEquals("org/openqa/selenium/manager/windows/selenium-manager.exe", Plattform.WINDOWS.eintrag());
      assertEquals("org/openqa/selenium/manager/macos/selenium-manager", Plattform.MACOS.eintrag());
      assertEquals("org/openqa/selenium/manager/linux-x86_64/selenium-manager", Plattform.LINUX_X86_64.eintrag());
      assertEquals("org/openqa/selenium/manager/linux-arm64/selenium-manager", Plattform.LINUX_ARM64.eintrag());
   }

   /** Selenium 4.34 aus einem alten Add-on: ein Programm für Linux, noch ohne Unterscheidung nach Prozessor. */
   @Test
   void programmAusAlterSeleniumFassungWirdErkannt() {
      String alt = "org/openqa/selenium/manager/linux/selenium-manager";
      assertTrue(SeleniumManagerResolver.stecktImJar(Plattform.LINUX_X86_64, alt::equals));
      assertFalse(SeleniumManagerResolver.stecktImJar(Plattform.LINUX_ARM64, alt::equals));
      assertFalse(SeleniumManagerResolver.stecktImJar(Plattform.WINDOWS, alt::equals));
      assertTrue(SeleniumManagerResolver.stecktImJar(Plattform.WINDOWS, Plattform.WINDOWS.eintrag()::equals));
      assertFalse(SeleniumManagerResolver.stecktImJar(Plattform.LINUX_X86_64, eintrag -> false));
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
   void ladenWirdNachAbbruchWiederholt() throws Exception {
      AtomicInteger anfragen = new AtomicInteger();
      HttpServer server = server(1, 200, anfragen);
      try {
         File archiv = SeleniumManagerResolver.ladeMitWiederholung(adresse(server), "1.0", meldung -> { });
         assertEquals("Archiv", Files.readString(archiv.toPath()));
         assertEquals(2, anfragen.get());
         Files.delete(archiv.toPath());
      } finally {
         server.stop(0);
      }
   }

   @Test
   void ladenGibtNachDreiAbbruechenAuf() throws Exception {
      AtomicInteger anfragen = new AtomicInteger();
      HttpServer server = server(Integer.MAX_VALUE, 200, anfragen);
      try {
         assertThrows(IOException.class, () -> SeleniumManagerResolver.ladeMitWiederholung(adresse(server), "1.0", meldung -> { }));
         assertEquals(SeleniumManagerResolver.VERSUCHE, anfragen.get());
      } finally {
         server.stop(0);
      }
   }

   @Test
   void fehlendesArchivWirdNichtErneutAngefragt() throws Exception {
      AtomicInteger anfragen = new AtomicInteger();
      HttpServer server = server(0, 404, anfragen);
      try {
         Exception fehler = assertThrows(Exception.class, () -> SeleniumManagerResolver.ladeMitWiederholung(adresse(server), "1.0", meldung -> { }));
         assertTrue(fehler.getMessage().contains("404"), fehler.getMessage());
         assertEquals(1, anfragen.get());
      } finally {
         server.stop(0);
      }
   }

   /** Bricht die ersten Downloads mitten in der Datei ab und zählt die Anfragen nach dem Archiv. */
   private static HttpServer server(int abbrueche, int status, AtomicInteger anfragen) throws IOException {
      byte[] archiv = "Archiv".getBytes(StandardCharsets.UTF_8);
      HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      server.createContext("/", austausch -> {
         try (austausch) {
            if (austausch.getRequestURI().getPath().endsWith(".sha256")) {
               byte[] summe = "2720743993329847ac3d7493467d158d45c3ee3b2a97d39772194aa858aaf75c".getBytes(StandardCharsets.UTF_8);
               austausch.sendResponseHeaders(200, summe.length);
               austausch.getResponseBody().write(summe);
               return;
            }
            boolean abbruch = anfragen.incrementAndGet() <= abbrueche;
            austausch.sendResponseHeaders(status, archiv.length);
            austausch.getResponseBody().write(archiv, 0, abbruch ? 2 : archiv.length);
            austausch.getResponseBody().flush();
         }
      });
      server.start();
      return server;
   }

   private static String adresse(HttpServer server) {
      return "http://" + server.getAddress().getHostString() + ":" + server.getAddress().getPort() + "/";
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
