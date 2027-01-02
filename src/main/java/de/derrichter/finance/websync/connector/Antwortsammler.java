/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Netzwerk-Antworten sammeln, sobald sie vollständig geladen sind. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.logging.LogEntry;
import org.openqa.selenium.logging.LogType;

/**
 * Für Seiten ohne Merkmal, an dem man fertig geladene Daten erkennt. {@link NetworkCapture#responses} liest eine Antwort schon bei ihrem
 * Beginn und bekommt dann keinen Inhalt; hier wartet sie bis {@code Network.loadingFinished}, auch über mehrere Aufrufe hinweg.
 *
 * <p>Das Protokoll des Browsers wird beim Lesen geleert. Neben einem Sammler darf deshalb niemand sonst {@link NetworkCapture} benutzen.
 */
public final class Antwortsammler {
   /** @param anfrage Inhalt der Anfrage, leer bei GET */
   public record Antwort(NetworkCapture.Response antwort, String anfrage) {
   }

   private record Offen(String methode, String anfrage, String adresse, int status) {
   }

   private final WebDriver browser;
   private final Predicate<String> adressen;
   private final Map<String, Offen> offene = new LinkedHashMap<>();

   public Antwortsammler(WebDriver browser, Predicate<String> adressen) {
      this.browser = browser;
      this.adressen = adressen;
   }

   /** @return die seit dem letzten Aufruf fertig geladenen Antworten passender Adressen, auch Fehlerantworten */
   public List<Antwort> neue() {
      List<Antwort> fertige = new ArrayList<>();
      for (LogEntry eintrag : browser.manage().logs().get(LogType.PERFORMANCE)) {
         JSONObject meldung = new JSONObject(eintrag.getMessage()).optJSONObject("message", new JSONObject());
         JSONObject werte = meldung.optJSONObject("params", new JSONObject());
         String kennung = werte.optString("requestId");
         switch (meldung.optString("method")) {
            case "Network.requestWillBeSent" -> merke(kennung, werte.getJSONObject("request"));
            case "Network.responseReceived" -> offene.computeIfPresent(
               kennung, (k, offen) -> new Offen(offen.methode(), offen.anfrage(), offen.adresse(), werte.getJSONObject("response").optInt("status"))
            );
            case "Network.loadingFinished" -> {
               Offen offen = offene.remove(kennung);
               if (offen != null) {
                  fertige.add(new Antwort(NetworkCapture.gelesen(browser, kennung, offen.adresse(), offen.status(), offen.methode()), offen.anfrage()));
               }
            }
            case "Network.loadingFailed" -> offene.remove(kennung);
            default -> { }
         }
      }
      return fertige;
   }

   private void merke(String kennung, JSONObject anfrage) {
      String methode = anfrage.optString("method", "GET");
      if (adressen.test(anfrage.optString("url")) && !"OPTIONS".equals(methode)) {
         offene.put(kennung, new Offen(methode, anfrage.optString("postData"), anfrage.optString("url"), 0));
      }
   }
}
