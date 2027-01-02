/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test der Anfragen an Revolut Business gegen einen lokalen Server mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ApiAbrufTest {
   private static final String SCHLUESSEL = "sk_erfundener_schluessel";
   private static final Instant BIS = Instant.parse("2026-12-30T12:00:00Z");

   private final List<JSONObject> umsaetze = new ArrayList<>();
   private final List<URI> anfragen = new ArrayList<>();
   private final List<Boolean> signiert = new ArrayList<>();
   private Signaturschluessel signatur;
   private HttpServer server;
   private int status = 200;
   private String antwort;

   @BeforeEach
   void starte() throws Exception {
      this.signatur = Signaturschluessel.neu();
      this.server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
      this.server.createContext("/", this::beantworte);
      this.server.start();
   }

   @AfterEach
   void beende() {
      this.server.stop(0);
   }

   private ApiAbruf api(int seite) {
      return new ApiAbruf("http://localhost:" + this.server.getAddress().getPort(), SCHLUESSEL, this.signatur, seite);
   }

   private void beantworte(HttpExchange anfrage) throws IOException {
      URI adresse = anfrage.getRequestURI();
      this.anfragen.add(adresse);
      String abfrage = adresse.getRawQuery() == null ? "" : adresse.getRawQuery();
      try {
         String erwartet = this.signatur.signiere(anfrage.getRequestHeaders().getFirst("Revolut-Api-Timestamp"), "GET", adresse.getRawPath(), abfrage);
         this.signiert.add(
            erwartet.equals(anfrage.getRequestHeaders().getFirst("Revolut-Api-Signature"))
               && ("Bearer " + SCHLUESSEL).equals(anfrage.getRequestHeaders().getFirst("Authorization"))
         );
      } catch (java.security.GeneralSecurityException fehler) {
         throw new IOException(fehler);
      }
      byte[] text = (this.antwort == null ? seite(abfrage) : this.antwort).getBytes(StandardCharsets.UTF_8);
      anfrage.sendResponseHeaders(this.status, text.length);
      anfrage.getResponseBody().write(text);
      anfrage.close();
   }

   /** Wie Revolut: neueste zuerst, „from“ zählt mit, „to“ nicht. */
   private String seite(String abfrage) {
      Instant von = Instant.parse(wert(abfrage, "from"));
      Instant bis = Instant.parse(wert(abfrage, "to"));
      List<JSONObject> treffer = this.umsaetze.stream()
         .filter(u -> !angelegt(u).isBefore(von) && angelegt(u).isBefore(bis))
         .sorted(Comparator.comparing(ApiAbrufTest::angelegt).reversed())
         .limit(Long.parseLong(wert(abfrage, "count")))
         .toList();
      return new JSONArray(treffer).toString();
   }

   private static Instant angelegt(JSONObject umsatz) {
      return Instant.parse(umsatz.getString("created_at"));
   }

   private static String wert(String abfrage, String name) {
      String[] teile = ("&" + abfrage).split("&" + name + "=", 2);
      return URLDecoder.decode(teile[1].split("&", 2)[0], StandardCharsets.UTF_8);
   }

   private void lege(String id, Instant angelegt) {
      this.umsaetze.add(new JSONObject().put("id", id).put("created_at", angelegt.toString()));
   }

   @Test
   void liestAlleSeitenOhneDoppelte() throws Exception {
      IntStream.range(0, 25).forEach(i -> lege("tag" + i, BIS.minusSeconds(86_400L * i + 60)));
      // gleichzeitig angelegt, an einer Seitengrenze
      lege("zugleich1", BIS.minusSeconds(86_400L * 3 + 60));
      lege("zugleich2", BIS.minusSeconds(86_400L * 3 + 60));

      List<JSONObject> gelesen = api(5).umsaetze("konto-1", BIS.minusSeconds(86_400L * 30), BIS);

      assertEquals(27, gelesen.size());
      assertEquals(27, gelesen.stream().map(u -> u.getString("id")).distinct().count());
      assertFalse(this.signiert.contains(false), "Signatur oder API-Schlüssel falsch");
      assertTrue(this.anfragen.stream().allMatch(a -> "konto-1".equals(wert(a.getRawQuery(), "account"))));
   }

   @Test
   void teiltLangeZeitraeumeOhneLuecke() throws Exception {
      Instant von = BIS.minusSeconds(86_400L * 400);
      lege("neu", BIS.minusSeconds(1));
      lege("grenze", BIS.minusSeconds(86_400L * 180));
      lege("alt", von);

      assertEquals(3, api(1000).umsaetze("konto-1", von, BIS).size());
      assertEquals(3, this.anfragen.size());
   }

   @Test
   void meldetZuVieleGleichzeitigeUmsaetze() {
      IntStream.range(0, 6).forEach(i -> lege("zugleich" + i, BIS.minusSeconds(60)));
      assertThrows(Exception.class, () -> api(5).umsaetze("konto-1", BIS.minusSeconds(3600), BIS));
   }

   @Test
   void erklaertAbgelehntenSchluessel() {
      this.status = 401;
      this.antwort = "{\"message\":\"The request should be authorized.\"}";
      ApiFehler fehler = assertThrows(ApiFehler.class, () -> api(5).konten());
      assertTrue(fehler.istSchluesselAbgelehnt());
      assertTrue(fehler.getMessage().contains("The request should be authorized."));
      assertFalse(fehler.getMessage().contains(SCHLUESSEL));
   }

   @Test
   void unterscheidetFehlendeRechteUndStoerungen() {
      this.antwort = "<html>kein JSON</html>";
      for (int code : new int[]{403, 429, 500, 504}) {
         this.status = code;
         ApiFehler fehler = assertThrows(ApiFehler.class, () -> api(5).konten());
         assertFalse(fehler.istSchluesselAbgelehnt());
         assertTrue(fehler.getMessage().endsWith("(HTTP " + code + ")"), fehler.getMessage());
      }
   }

   @Test
   void meldetUnlesbareAntwort() {
      this.antwort = "<html>Wartung</html>";
      assertThrows(Exception.class, () -> api(5).konten());
   }
}
