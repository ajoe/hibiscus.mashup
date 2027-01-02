/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Adressen für eine Meldung auf GitHub, mit Institut und Versionen vorausgefüllt.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/** Die Namen der Felder stehen in {@code .github/ISSUE_TEMPLATE/fehler.yml}. Der Bericht selbst kommt nie in die Adresse. */
public final class MeldeAdresse {
   private static final String ISSUES = "https://github.com/ajoe/hibiscus.mashup/issues";

   private MeldeAdresse() {
   }

   /** Das Formular „Fehler beim Abruf“. */
   public static String neu(String institut) {
      return neu(institut, DiagnoseSammler.umgebung());
   }

   static String neu(String institut, Map<String, String> umgebung) {
      Map<String, String> felder = new LinkedHashMap<>();
      felder.put("template", "fehler.yml");
      if (!institut.isEmpty()) {
         felder.put("title", "[" + institut + "] ");
         felder.put("institut", institut);
      }
      felder.put("plugin", umgebung.getOrDefault("Hibiscus.Mashup", ""));
      felder.put(
         "umgebung", "Jameica " + umgebung.get("Jameica") + ", Hibiscus " + umgebung.get("Hibiscus") + ", Java " + umgebung.get("Java") + ", " + umgebung.get("Betriebssystem")
      );
      return ISSUES + "/new?" + felder.entrySet().stream().map(feld -> feld.getKey() + "=" + kodiere(feld.getValue())).collect(Collectors.joining("&"));
   }

   /** Suche nach Meldungen zu einem Institut, ohne Institut alle. */
   public static String vorhandene(String institut) {
      return institut.isEmpty() ? ISSUES : ISSUES + "?q=" + kodiere("is:issue " + institut.split("[ (,]", 2)[0]);
   }

   private static String kodiere(String wert) {
      return URLEncoder.encode(wert, StandardCharsets.UTF_8);
   }
}
