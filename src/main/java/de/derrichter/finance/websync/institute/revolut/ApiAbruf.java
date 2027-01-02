/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: liest Konten und Umsätze über die API von Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.io.IOException;
import java.net.ProxySelector;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Nur lesende Anfragen (GET). Beschreibung der API: https://github.com/revolut-engineering/revolut-openapi, Datei json/business.json. */
public final class ApiAbruf {
   private static final int OK = 200;
   private static final int SEITE = 1000;
   /** Zu große Zeiträume beantwortet Revolut mit einer Zeitüberschreitung. */
   private static final Duration FENSTER = Duration.ofDays(180);

   private final String adresse;
   private final String apiSchluessel;
   private final Signaturschluessel signatur;
   private final int seite;
   private final HttpClient client;

   public ApiAbruf(String adresse, String apiSchluessel, Signaturschluessel signatur) {
      this(adresse, apiSchluessel, signatur, SEITE);
   }

   ApiAbruf(String adresse, String apiSchluessel, Signaturschluessel signatur, int seite) {
      this.adresse = adresse;
      this.apiSchluessel = apiSchluessel;
      this.signatur = signatur;
      this.seite = seite;
      this.client = HttpClient.newBuilder().proxy(ProxySelector.getDefault()).connectTimeout(Duration.ofSeconds(30)).build();
   }

   public List<Kontodaten> konten() throws Exception {
      return Kontodaten.aus(hole("/api/1.0/accounts", ""));
   }

   /** @return Bankverbindungen (IBAN und BIC) des Kontos; leer, wenn es keine hat */
   public List<Kontodaten.Bankverbindung> bankverbindungen(Kontodaten konto) throws Exception {
      return Kontodaten.bankverbindungen(hole("/api/1.0/accounts/" + URLEncoder.encode(konto.id(), StandardCharsets.UTF_8) + "/bank-details", ""));
   }

   /** @return alle Umsätze des Kontos, die seit {@code von} angelegt wurden, auch noch nicht gebuchte */
   List<JSONObject> umsaetze(String konto, Instant von, Instant bis) throws Exception {
      Map<String, JSONObject> umsaetze = new LinkedHashMap<>();
      for (Instant ende = bis; ende.isAfter(von); ende = ende.minus(FENSTER)) {
         Instant anfang = ende.minus(FENSTER);
         sammle(konto, anfang.isBefore(von) ? von : anfang, ende, umsaetze);
      }
      return new ArrayList<>(umsaetze.values());
   }

   /** Revolut liefert die neuesten Umsätze zuerst. Die nächste Seite endet dort, wo die vorige aufhört. */
   private void sammle(String konto, Instant von, Instant bis, Map<String, JSONObject> umsaetze) throws Exception {
      Instant ende = bis;
      int gelesen;
      int bekannt;
      do {
         bekannt = umsaetze.size();
         JSONArray antwort = hole("/api/1.0/transactions", "account=" + kodiert(konto) + "&from=" + kodiert(von) + "&to=" + kodiert(ende) + "&count=" + this.seite);
         gelesen = antwort.length();
         for (int i = 0; i < gelesen; i++) {
            JSONObject umsatz = antwort.getJSONObject(i);
            umsaetze.putIfAbsent(umsatz.getString("id"), umsatz);
            // „to“ zählt nicht mehr mit: eine Mikrosekunde mehr, damit gleichzeitige Umsätze an der Seitengrenze nicht fehlen
            ende = Instant.parse(umsatz.getString("created_at")).plus(1L, ChronoUnit.MICROS);
         }
      } while (gelesen >= this.seite && umsaetze.size() > bekannt);
      if (gelesen >= this.seite) {
         throw new Exception("Revolut liefert mehr gleichzeitige Umsätze, als sich abrufen lassen. " + EntwicklerHinweis.TEXT);
      }
   }

   private static String kodiert(Object wert) {
      return URLEncoder.encode(String.valueOf(wert), StandardCharsets.UTF_8);
   }

   private JSONArray hole(String pfad, String abfrage) throws Exception {
      String zeitstempel = String.valueOf(System.currentTimeMillis());
      HttpRequest anfrage = HttpRequest.newBuilder(URI.create(this.adresse + pfad + (abfrage.isEmpty() ? "" : "?" + abfrage)))
         .timeout(Duration.ofMinutes(1))
         .header("Accept", "application/json")
         .header("Authorization", "Bearer " + this.apiSchluessel)
         .header("Revolut-Api-Timestamp", zeitstempel)
         .header("Revolut-Api-Signature", this.signatur.signiere(zeitstempel, "GET", pfad, abfrage))
         .GET()
         .build();
      HttpResponse<String> antwort;
      try {
         antwort = this.client.send(anfrage, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
      } catch (IOException nichtErreichbar) {
         throw new Exception("Revolut ist nicht erreichbar. Bitte prüfen Sie die Internetverbindung (" + nichtErreichbar + ")", nichtErreichbar);
      }
      Logger.debug(InstitutOptions.LOGIDENT + "HTTP " + antwort.statusCode());
      if (antwort.statusCode() != OK) {
         throw new ApiFehler(antwort.statusCode(), antwort.body());
      }
      try {
         return new JSONArray(antwort.body());
      } catch (JSONException keineListe) {
         throw new Exception("Die Antwort von Revolut ist nicht lesbar. " + EntwicklerHinweis.TEXT, keineListe);
      }
   }
}
