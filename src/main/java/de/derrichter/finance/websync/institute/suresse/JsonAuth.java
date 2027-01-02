/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.suresse;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.willuhn.logging.Logger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.util.AbstractMap.SimpleEntry;
import java.util.Map.Entry;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.json.JSONObject;

public class JsonAuth {
   public static Entry<HttpClient, JSONObject> getSession(
      String givenUsername,
      String givenPassword,
      HttpClient javaHttpClient,
      String optionalOptions
   ) throws Exception {
      if (!StringCharUtils.isNullOrEmptyOrNothing(givenUsername) && givenUsername.length() >= 4) {
         String getLogMethod = "[getSession] ";
         boolean isSelfException = false;

         try {
            String sessionData = "{\"language\":\"de\",\"securityContext\":{\"businessChannel\":\"B2C\",\"company\":7,\"authenticationType\":\"PWD\",\"communicationMode\":\"URL\",\"deviceType\":\"DSK\",\"project\":\"SOPRABANKING\"},\"user\":{\"loginName\":\""
               + givenUsername
               + "\"}}";
            HttpRequest sessionRequest = HttpRequest.newBuilder(URI.create("https://secure.suressedirektbank.de/xclde/webapi/login/1/usersession"))
               .header("content-type", "application/json")
               .POST(BodyPublishers.ofString(sessionData))
               .build();
            HttpResponse<String> sessionResponse = javaHttpClient.send(sessionRequest, BodyHandlers.ofString());
            Logger.trace("[WebSync:Suresse] " + getLogMethod + "Session-Request:");
            Logger.trace("[WebSync:Suresse] " + getLogMethod + sessionResponse);
            Logger.trace("[WebSync:Suresse] " + getLogMethod + sessionResponse.headers());
            Logger.trace("[WebSync:Suresse] " + getLogMethod + sessionResponse.body());
            String authData = "{\"dataMap\":{\"code\":\"" + givenPassword + "\"}}";
            HttpRequest authRequest = HttpRequest.newBuilder(URI.create("https://secure.suressedirektbank.de/xclde/webapi/login/1/usersession/authenticate"))
               .header("content-type", "application/json")
               .POST(BodyPublishers.ofString(authData))
               .build();
            HttpResponse<String> authResponse = javaHttpClient.send(authRequest, BodyHandlers.ofString());
            Logger.trace("[WebSync:Suresse] " + getLogMethod + "Authentication:");
            Logger.trace("[WebSync:Suresse] " + getLogMethod + authResponse);
            Logger.trace("[WebSync:Suresse] " + getLogMethod + authResponse.headers());
            Logger.trace("[WebSync:Suresse] " + getLogMethod + authResponse.body());
            JSONObject jsonObject = new JSONObject(authResponse.body());
            jsonObject = jsonObject.getJSONObject("UserSessionImpl");

            try {
               JsonUtils.checkJsonResponse(jsonObject);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler beim Authentifizieren: " + ExceptionUtils.getStackTrace(error));
            }

            return new SimpleEntry<>(javaHttpClient, jsonObject);
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage().replace(givenUsername, "*******").replace(givenPassword, "*******"));
            }

            Logger.error(
               "[WebSync:Suresse] "
                  + getLogMethod
                  + "Fehlermeldung/Exception des Systems:\n"
                  + ExceptionUtils.getStackTrace(error).replace(givenUsername, "*******").replace(givenPassword, "*******")
            );
            throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(givenUsername, "*******").replace(givenPassword, "*******"));
         }
      } else {
         throw new Exception("Die Login-Benutzername (Kundennummer) wurde nicht gesetzt");
      }
   }

   public static void closeSession(
      HttpClient javaHttpClient, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[closeSession] ";
      boolean isSelfException = false;

      try {
         Logger.info("[WebSync:Suresse] " + getLogMethod + "Abmelden aufrufen...");
         HttpRequest logoutRequest = HttpRequest.newBuilder(URI.create("https://secure.suressedirektbank.de/xclde/webapi/login/1/usersession/close"))
            .header("content-type", "application/json")
            .POST(BodyPublishers.ofString(""))
            .build();
         HttpResponse<String> logoutResponse = javaHttpClient.send(logoutRequest, BodyHandlers.ofString());
         JSONObject jsonObject = new JSONObject(logoutResponse.body());
         jsonObject = jsonObject.getJSONObject("UserSessionImpl");
         Logger.debug("[WebSync:Suresse] " + getLogMethod + "End Session (Logout):\n");
         Logger.debug("[WebSync:Suresse] " + getLogMethod + logoutResponse);
         Logger.debug("[WebSync:Suresse] " + getLogMethod + logoutResponse.headers());
         Logger.debug("[WebSync:Suresse] " + getLogMethod + logoutResponse.body());

         try {
            JsonUtils.checkJsonResponse(jsonObject);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler beim Beenden der Session: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:Suresse] " + getLogMethod + "Logout bei der '" + "Suresse Direkt Bank" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:Suresse] " + getLogMethod + "Session-Logout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Session-Logout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
