/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Neu im Fork, ersetzt den HAR-Mitschnitt über den BrowserUp-Proxy.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell, Urheberschaft siehe oben
 * (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0). Die Nennung begründet keine
 * Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.connector;

import de.willuhn.logging.Logger;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.HasCdp;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

/**
 * Liest Netzwerk-Antworten direkt aus dem Browser (Chrome DevTools Protocol), ohne Proxy.
 *
 * <p>Grundlage ist das Performance-Log, das {@link BrowserFactory} immer einschaltet: es enthält die
 * Ereignisse {@code Network.requestWillBeSent} und {@code Network.responseReceived}. Den Inhalt einer
 * Antwort liefert {@code Network.getResponseBody}, solange die Seite noch geöffnet ist.
 */
public final class NetworkCapture {
   private static final String LOG_PREFIX = "[WebSync:NetworkCapture] ";

   /** Eine mitgeschnittene Antwort. */
   public static final class Response {
      private final String requestId;
      private final String url;
      private final int status;
      private String method = "GET";
      private String body;

      Response(String requestId, String url, int status) {
         this.requestId = requestId;
         this.url = url;
         this.status = status;
      }

      public String getUrl() {
         return this.url;
      }

      public int getStatus() {
         return this.status;
      }

      public String getMethod() {
         return this.method;
      }

      /** Inhalt der Antwort oder {@code null}, wenn der Browser ihn nicht mehr vorhält. */
      public String getBody() {
         return this.body;
      }
   }

   /** Eine Anfrage der Seite. */
   public static final class Request {
      private final String url;
      private final JSONObject headers;

      Request(String url, JSONObject headers) {
         this.url = url;
         this.headers = headers;
      }

      public String getUrl() {
         return this.url;
      }

      /** Kopfzeilen, die die Seite selbst gesetzt hat. */
      public JSONObject getHeaders() {
         return this.headers;
      }
   }

   private NetworkCapture() {
   }

   /** Liefert die GET-Anfragen seit dem letzten Aufruf (bzw. {@link #reset}), deren URL den Filter erfüllt, ohne auf die Antwort zu warten. */
   public static List<Request> requests(WebDriver driver, Predicate<String> urlFilter) {
      List<Request> result = new ArrayList<>();
      for (LogEntry entry : driver.manage().logs().get(LogType.PERFORMANCE)) {
         JSONObject message = new JSONObject(entry.getMessage()).optJSONObject("message");
         if (message != null && "Network.requestWillBeSent".equals(message.optString("method"))) {
            JSONObject request = message.getJSONObject("params").getJSONObject("request");
            if ("GET".equals(request.optString("method")) && urlFilter.test(request.optString("url"))) {
               result.add(new Request(request.optString("url"), request.optJSONObject("headers", new JSONObject())));
            }
         }
      }

      return result;
   }

   /** Verwirft alle bisher protokollierten Netzwerk-Ereignisse (Beginn eines neuen Mitschnitts). */
   public static void reset(WebDriver driver) {
      driver.manage().logs().get(LogType.PERFORMANCE);
   }

   /**
    * Liefert alle seit dem letzten Aufruf (bzw. {@link #reset}) empfangenen Antworten, deren URL den
    * Filter erfüllt, jeweils mit Inhalt.
    */
   public static List<Response> responses(WebDriver driver, Predicate<String> urlFilter) {
      return responses(driver, urlFilter, mimeType -> true);
   }

   /** Wie {@link #responses(WebDriver, Predicate)}, aber nur Antworten mit passendem Medientyp, z. B. {@code application/json}. */
   public static List<Response> responses(WebDriver driver, Predicate<String> urlFilter, Predicate<String> mimeFilter) {
      Map<String, String> methods = new HashMap<>();
      List<Response> result = new ArrayList<>();
      for (LogEntry entry : driver.manage().logs().get(LogType.PERFORMANCE)) {
         JSONObject message = new JSONObject(entry.getMessage()).optJSONObject("message");
         if (message == null) {
            continue;
         }

         String event = message.optString("method");
         JSONObject params = message.optJSONObject("params");
         if (params == null) {
            continue;
         }

         if ("Network.requestWillBeSent".equals(event)) {
            methods.put(params.optString("requestId"), params.getJSONObject("request").optString("method", "GET"));
         } else if ("Network.responseReceived".equals(event)) {
            JSONObject response = params.getJSONObject("response");
            String url = response.optString("url");
            if (urlFilter.test(url) && mimeFilter.test(response.optString("mimeType"))) {
               result.add(new Response(params.optString("requestId"), url, response.optInt("status")));
            }
         }
      }

      for (Response response : result) {
         response.method = methods.getOrDefault(response.requestId, "GET");
         response.body = body(driver, response.requestId);
      }

      return result;
   }

   /** Für {@link Antwortsammler}: die Antwort mit Inhalt; aufrufen, sobald sie vollständig geladen ist. */
   static Response gelesen(WebDriver driver, String requestId, String url, int status, String method) {
      Response response = new Response(requestId, url, status);
      response.method = method;
      response.body = body(driver, requestId);
      return response;
   }

   private static String body(WebDriver driver, String requestId) {
      if (!(driver instanceof HasCdp)) {
         Logger.warn(LOG_PREFIX + "Browser unterstützt kein DevTools-Protokoll: " + driver.getClass().getName());
         return null;
      }

      Map<String, Object> params = new HashMap<>();
      params.put("requestId", requestId);

      try {
         Map<String, Object> result = ((HasCdp)driver).executeCdpCommand("Network.getResponseBody", params);
         String body = (String)result.get("body");
         if (body != null && Boolean.TRUE.equals(result.get("base64Encoded"))) {
            body = new String(Base64.getDecoder().decode(body), StandardCharsets.UTF_8);
         }

         return body;
      } catch (Exception e) {
         Logger.warn(LOG_PREFIX + "Inhalt der Antwort " + requestId + " nicht verfügbar: " + e.getMessage());
         return null;
      }
   }
}
