/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Fehlermeldung der API von Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import org.json.JSONException;
import org.json.JSONObject;

/** Revolut hat eine Anfrage abgelehnt. Die Meldung nennt den Grund von Revolut und was hilft. */
public class ApiFehler extends Exception {
   private static final long serialVersionUID = 1L;
   private static final int UNGUELTIG = 401;
   private static final int VERBOTEN = 403;
   private static final int ZU_VIELE = 429;
   private static final int ZU_LANGE = 504;
   private static final int MAX_GRUND = 200;

   private final int status;

   ApiFehler(int status, String antwort) {
      super(hilfe(status) + " (HTTP " + status + grund(antwort) + ")");
      this.status = status;
   }

   /** @return ob Revolut den API-Schlüssel oder die Signatur nicht annimmt */
   public boolean istSchluesselAbgelehnt() {
      return this.status == UNGUELTIG;
   }

   private static String hilfe(int status) {
      return switch (status) {
         case UNGUELTIG ->
            "Revolut nimmt den API-Schlüssel nicht an. Er ist falsch, abgelaufen oder gelöscht, der öffentliche Schlüssel aus Hibiscus fehlt in der API-Konsole, "
               + "oder die Uhr dieses Rechners geht falsch";
         case VERBOTEN ->
            "Der API-Schlüssel darf Konten oder Umsätze nicht lesen. Er braucht in der API-Konsole von Revolut unter „Accounts“ das Leserecht für "
               + "„Accounts“ und „Transactions“. Sind dort IP-Adressen eingetragen, muss Ihre dabei sein";
         case ZU_VIELE -> "Revolut nimmt gerade keine weiteren Anfragen an. Bitte rufen Sie das Konto später noch einmal ab";
         case ZU_LANGE -> "Revolut hat zu lange für die Antwort gebraucht. Bitte rufen Sie das Konto später noch einmal ab";
         default -> "Revolut hat die Anfrage nicht beantwortet";
      };
   }

   private static String grund(String antwort) {
      try {
         String grund = new JSONObject(antwort).optString("message").replaceAll("\\s+", " ").trim();
         return grund.isEmpty() ? "" : ": " + grund.substring(0, Math.min(grund.length(), MAX_GRUND));
      } catch (JSONException keinJson) {
         return "";
      }
   }
}
