/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Zugang zu den Daten von Trade Republic, für Tests austauschbar. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import java.util.List;
import org.json.JSONObject;

interface Zugang {
   /**
    * @param inhalt {@code null} für GET, sonst POST
    * @return der Text der Antwort
    */
   String hole(String pfad, JSONObject inhalt, String schritt);

   /** Fragt aktuelle Werte ab. @return die Antworten in der Reihenfolge der Themen; {@code null}, wo die Bank nicht oder mit einem Fehler antwortet */
   List<String> frage(List<JSONObject> themen);
}
