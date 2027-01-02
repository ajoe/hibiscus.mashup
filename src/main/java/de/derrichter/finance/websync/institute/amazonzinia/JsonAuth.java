/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: An- und Abmeldung bei der Amazon VISA (Zinia). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.util.AbstractMap.SimpleEntry;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;
import org.json.JSONArray;
import org.json.JSONObject;

public final class JsonAuth {
   /** Steht in jeder Meldung, nach der das gespeicherte Passwort nicht mehr stimmt. */
   public static final String ABGELEHNT = "Zinia hat die Anmeldung abgelehnt";
   static final String TOKEN = "accessToken";
   static final String VORGANG = "progressId";
   private static final String ANMELDUNG = "/cb-api-auth/authentication/";

   /** Fragt den Nutzer nach dem Code aus der SMS. */
   @FunctionalInterface
   interface Codefrage {
      String code(String text) throws Exception;
   }

   private JsonAuth() {
   }

   /** Von {@code Auth.jsonLogin} aufgerufen; die Antwort enthält den Zugriffsschlüssel dieser Sitzung. */
   public static Entry<HttpClient, JSONObject> getSession(String benutzer, String pin, HttpClient client, String optionen) throws Exception {
      return new SimpleEntry<>(client, new JSONObject().put(TOKEN, meldeAn(Verbindung.ueber(client), benutzer, pin, JsonAuth::frage)));
   }

   public static void closeSession(HttpClient client, JSONObject sitzung) throws Exception {
      Verbindung.Antwort antwort = Verbindung.ueber(client).sende(ANMELDUNG + "logout", Map.of(TOKEN, sitzung.getString(TOKEN)), sitzung);
      if (antwort.status() / 100 != 2) {
         throw new Exception("Zinia hat die Abmeldung nicht bestätigt (Status " + antwort.status() + ")");
      }
   }

   static String frage(String text) throws Exception {
      try {
         return WebDialogs.askSecCode("SMS-Code", text, 4, 10, InstitutOptions.LOGO_PATH);
      } catch (OperationCanceledException abbruch) {
         throw new Exception("Abbruch der Code-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
      }
   }

   static String meldeAn(Verbindung verbindung, String benutzer, String pin, Codefrage frage) throws Exception {
      if (benutzer == null || !benutzer.contains("@")) {
         throw new Exception("Bitte tragen Sie im Konto als Kundenkennung Ihre E-Mail-Adresse bei Zinia ein");
      }
      if (pin == null || !pin.matches("\\d{4}")) {
         throw new Exception(ABGELEHNT + ": Die PIN besteht aus 4 Ziffern");
      }
      String name = benutzer.trim();
      Verbindung.Antwort stellen = verbindung.sende(
         ANMELDUNG + "users/password-positions", Map.of(), new JSONObject().put("documentType", "email").put("username", name)
      );
      pruefe(stellen, "Abfrage der PIN-Stellen");

      JSONObject anmeldung = anmeldung(name, pin, stellen.inhalt().getJSONArray("positions"));
      Verbindung.Antwort antwort = verbindung.sende(ANMELDUNG + "login", Map.of(), anmeldung);
      if (antwort.status() == Verbindung.VERWEIGERT && antwort.inhalt().has("otpId")) {
         Logger.info(InstitutOptions.LOGIDENT + "Zinia verlangt für die Anmeldung einen Code");
         String vorgang = bestaetige(verbindung, Map.of(), antwort.inhalt(), "Zinia hat Ihnen für die Anmeldung einen Code per SMS geschickt.", frage);
         antwort = verbindung.sende(ANMELDUNG + "login", Map.of(VORGANG, vorgang), anmeldung);
      }
      pruefe(antwort, "Anmeldung");
      return antwort.inhalt().getString(TOKEN);
   }

   private static JSONObject anmeldung(String name, String pin, JSONArray stellen) throws Exception {
      StringBuilder ziffern = new StringBuilder();
      for (int i = 0; i < stellen.length(); i++) {
         int stelle = stellen.getInt(i);
         if (stelle < 1 || stelle > pin.length()) {
            throw new Exception("Zinia fragt nach einer PIN-Stelle, die es nicht gibt (" + stelle + ")");
         }
         ziffern.append(pin.charAt(stelle - 1));
      }
      // gleichbleibende Gerätekennung, damit Zinia nicht bei jedem Abruf ein neues Gerät sieht
      String geraet = UUID.nameUUIDFromBytes(("hibiscus.mashup:" + name.toLowerCase(Locale.ROOT)).getBytes(StandardCharsets.UTF_8)).toString();
      return new JSONObject()
         .put("deviceInformation", new JSONObject().put("deviceUUID", geraet).put("webDeviceInfo", new JSONObject().put("version", "Hibiscus.Mashup")))
         .put("language", "de-DE")
         .put("documentType", "email")
         .put("isRememberMe", false)
         .put("password", ziffern.toString())
         .put("passwordPosition", stellen)
         .put("username", name)
         .put("customerSessionId", JSONObject.NULL);
   }

   /** @return Nummer des bestätigten Vorgangs, die in die nächste Anfrage gehört */
   static String bestaetige(Verbindung verbindung, Map<String, String> kopfzeilen, JSONObject verlangt, String text, Codefrage frage) throws Exception {
      String vorgang = verlangt.getString(VORGANG);
      String code = frage.code(text);
      if (code == null || code.isBlank()) {
         throw new Exception("Abbruch der Code-Eingabe durch Benutzer (OperationCanceledException)");
      }
      Map<String, String> mitVorgang = new HashMap<>(kopfzeilen);
      mitVorgang.put(VORGANG, vorgang);
      Verbindung.Antwort antwort = verbindung.sende(
         "/mb-api-sss-authr/authorize/otp/verify", mitVorgang, new JSONObject().put("id", verlangt.getString("otpId")).put("value", code.trim())
      );
      if (antwort.status() != Verbindung.ANGELEGT || !"None".equals(antwort.inhalt().optString("nextChallengeType"))) {
         throw new Exception("Zinia hat den Code aus der SMS nicht angenommen (Status " + antwort.status() + ")");
      }
      return vorgang;
   }

   /** Meldet nur den Status: Die Antworten von Zinia können persönliche Angaben enthalten. */
   private static void pruefe(Verbindung.Antwort antwort, String schritt) throws Exception {
      int status = antwort.status();
      if (status == Verbindung.ZU_VIELE) {
         throw new Exception("Zinia nimmt gerade keine weiteren Anmeldungen an. Bitte später erneut versuchen");
      }
      if (status / 100 == 4) {
         throw new Exception(ABGELEHNT + " (" + schritt + ", Status " + status + "): Bitte prüfen Sie E-Mail-Adresse und PIN");
      }
      if (status != Verbindung.OK) {
         throw new Exception("Zinia: " + schritt + " fehlgeschlagen (Status " + status + ")");
      }
   }
}
