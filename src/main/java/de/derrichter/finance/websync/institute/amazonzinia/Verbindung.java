/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Anfragen an die Schnittstelle der Amazon VISA (Zinia). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

/** Eine Anfrage an Zinia. Als Schnittstelle, damit sich der Ablauf ohne Bank testen lässt. */
@FunctionalInterface
interface Verbindung {
   int OK = 200;
   int ANGELEGT = 201;
   int VERWEIGERT = 403;
   int ZU_VIELE = 429;

   record Antwort(int status, JSONObject inhalt) {
   }

   /** @param inhalt {@code null} für GET, sonst POST */
   Antwort sende(String pfad, Map<String, String> kopfzeilen, JSONObject inhalt) throws Exception;

   static Verbindung ueber(HttpClient client) {
      return (pfad, kopfzeilen, inhalt) -> {
         HttpRequest.Builder anfrage = HttpRequest.newBuilder(URI.create(InstitutOptions.LOGIN_URL + pfad))
            .timeout(Duration.ofSeconds(60))
            .header("Accept", "*/*")
            .header("Accept-Language", "de-DE")
            .header("applicationLocale", "de-DE")
            .header("Content-Type", "application/json");
         kopfzeilen.forEach(anfrage::header);
         if (inhalt != null) {
            anfrage.POST(HttpRequest.BodyPublishers.ofString(inhalt.toString()));
         }
         try {
            HttpResponse<String> antwort = client.send(anfrage.build(), HttpResponse.BodyHandlers.ofString());
            return new Antwort(antwort.statusCode(), lies(antwort.body()));
         } catch (IOException fehler) {
            throw new Exception("Zinia ist nicht erreichbar (" + fehler.getClass().getSimpleName() + ")", fehler);
         }
      };
   }

   private static JSONObject lies(String text) {
      try {
         return new JSONObject(text);
      } catch (JSONException keinJson) { // NOPMD - z. B. eine Wartungsseite; der Status steht in der Fehlermeldung
         return new JSONObject();
      }
   }
}
