/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Meldungen bei fehlgeschlagenen Downloads vor dem Browserstart. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.net.ConnectException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.UnresolvedAddressException;
import java.nio.file.AccessDeniedException;
import java.util.List;
import javax.net.ssl.SSLHandshakeException;
import org.junit.jupiter.api.Test;

class DownloadFehlerTest {
   private static final String ARCHIV = SeleniumManagerResolver.archivAdresse(SeleniumManagerResolver.GRUND_URL, "4.55.0");
   private static final String BUILD = "\nBuild info: version: '4.55.0'\nDriver info: driver.version: unknown";

   /** Aufbau wie von Selenium 4.55 ohne Netz gemeldet. */
   private static String ohneNetz(String treiber, String adresse) {
      return "Unable to obtain: " + treiber + ", error Command failed with code: 65, executed \"/x/selenium-manager\" with arguments [--proxy, http://proxy.example.org:8080]"
         + "\nerror sending request for url (" + adresse + "): client error (Connect): tcp connect error" + BUILD;
   }

   @Test
   void fehlenderManagerNenntAdresseGrundUndOrdner() {
      File ziel = new File(new File("cache", "4.55.0"), "selenium-manager");
      String fehler = DownloadFehler.manager(ARCHIV, ziel, new HttpConnectTimeoutException("HTTP connect timed out"));
      String zeile = "CHROME: " + DownloadFehler.lesbar("Unable to obtain: chromedriver, error Unable to obtain Selenium Manager Binary" + BUILD);
      String meldung = DownloadFehler.erklaerung(fehler, List.of(zeile));

      assertEquals("CHROME: Selenium Manager fehlt", zeile);
      assertTrue(
         meldung.contains("\nAdresse: https://repo1.maven.org/maven2/org/seleniumhq/selenium/selenium-manager/4.55.0/selenium-manager-4.55.0.jar\n"), meldung
      );
      assertTrue(meldung.contains("\nGrund: Zeitüberschreitung beim Verbinden\n"), meldung);
      assertTrue(meldung.contains("\nZielordner: " + ziel.getParent() + "\n"), meldung);
      assertTrue(meldung.contains(DownloadFehler.ANLEITUNG), meldung);
   }

   @Test
   void fehlenderTreiberNenntDieAdressenBeiderHersteller() {
      String chrome = "https://googlechromelabs.github.io/chrome-for-testing/known-good-versions-with-downloads.json";
      String edge = "https://msedgedriver.microsoft.com/LATEST_RELEASE_159_MACOS";
      List<String> zeilen = List.of(
         "CHROME: " + DownloadFehler.lesbar(ohneNetz("chromedriver", chrome)), "EDGE: " + DownloadFehler.lesbar(ohneNetz("msedgedriver", edge))
      );
      String meldung = DownloadFehler.erklaerung("", zeilen);

      assertTrue(zeilen.get(0).startsWith("CHROME: Treiber nicht verfügbar: error sending request for url"), zeilen.get(0));
      assertTrue(meldung.contains("\nAdresse: " + chrome + "\nAdresse: " + edge + "\n"), meldung);
      assertFalse(meldung.contains("proxy.example.org"), meldung);
   }

   @Test
   void andereFehlerGeltenNichtAlsDownload() {
      String zeile = DownloadFehler.lesbar("session not created, see https://www.selenium.dev/documentation" + BUILD);
      assertEquals("session not created, see https://www.selenium.dev/documentation", zeile);
      assertEquals("", DownloadFehler.erklaerung("", List.of(zeile)));
      // Download gescheitert, der Browser fand seinen Treiber aber selbst und startete aus anderem Grund nicht
      assertEquals("", DownloadFehler.erklaerung("Fehler", List.of(zeile)));
      assertEquals("", DownloadFehler.lesbar(null));
   }

   @Test
   void grundInWorten() {
      assertEquals("Zeitüberschreitung beim Laden", DownloadFehler.grund(new HttpTimeoutException("request timed out")));
      ConnectException ohneDns = new ConnectException();
      ohneDns.initCause(new UnresolvedAddressException());
      assertEquals("Server nicht gefunden, vermutlich keine Internetverbindung", DownloadFehler.grund(ohneDns));
      ConnectException abgelehnt = new ConnectException();
      abgelehnt.initCause(new ClosedChannelException());
      assertEquals("Verbindung nicht möglich, der Server oder Proxy nimmt sie nicht an", DownloadFehler.grund(abgelehnt));
      assertTrue(DownloadFehler.grund(new IOException(new SSLHandshakeException("kein Vertrauen"))).endsWith("(TLS) nicht möglich: kein Vertrauen"));
      assertEquals("Datei oder Ordner nicht beschreibbar: ordner", DownloadFehler.grund(new AccessDeniedException("ordner")));
      assertEquals("HTTP-Status 404 beim Laden von https://x.example/a", DownloadFehler.grund(new Exception("HTTP-Status 404 beim Laden von https://ich:geheim@x.example/a")));
      assertEquals("IOException", DownloadFehler.grund(new IOException()));
   }
}
