/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: wechselt bei Trade Republic zwischen Einzel- und Gemeinschaftskonto. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.willuhn.logging.Logger;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Ein Gemeinschaftskonto hat eigene Konto- und Depotnummern, gehört aber zur selben Anmeldung. Wie die Kontoauswahl der Seite stellt eine Anfrage
 * die Sitzung um; danach gelten Kontonummern, Kontostand, Bestand und Export nur noch für das gewählte Konto.
 */
final class Kontowahl {
   private static final String AUSWAHL = "/api/v1/account-manager/accounts/switchable";
   private static final String WECHSEL = "/api/v2/auth/web/session";
   private static final String INHABER = "authAccountId";
   private static final String EINZELN = "ADULT";
   private static final String GEMEINSAM = "JOINT";

   private final Zugang zugang;
   /** Kennung bei der Bank und die Kontonummern dazu; das Konto, mit dem die Sitzung beginnt, steht vorn. */
   private final Map<String, JSONObject> bekannte = new LinkedHashMap<>();
   private final Set<String> gemeinsame = new HashSet<>();
   private String anfang;
   private String offen;

   Kontowahl(Zugang zugang) {
      this.zugang = zugang;
   }

   /** Stellt die Sitzung auf das Konto mit dieser Konto- oder Depotnummer um. @return Kennung des jetzt offenen Kontos */
   String oeffne(String nummer) throws Exception {
      if (anfang == null) {
         JSONObject nummern = Depotdaten.kontenliste(zugang);
         anfang = nummern.optString(INHABER);
         offen = anfang;
         bekannte.put(anfang, nummern);
      }
      if (Depotdaten.ohneNullen(nummer).isEmpty()) {
         return wechsle(anfang);
      }
      for (Map.Entry<String, JSONObject> konto : bekannte.entrySet()) {
         if (Depotdaten.enthaelt(konto.getValue(), nummer)) {
            return wechsle(konto.getKey());
         }
      }
      return suche(nummer);
   }

   boolean istGemeinsam(String kennung) {
      return gemeinsame.contains(kennung);
   }

   private String suche(String nummer) throws Exception {
      JSONArray auswahl = auswahl();
      for (int i = 0; i < auswahl.length(); i++) {
         JSONObject konto = auswahl.getJSONObject(i);
         String kennung = konto.getString("accountId");
         String art = konto.optString("accountType");
         boolean moeglich = GEMEINSAM.equals(art) || EINZELN.equals(art) && !anfang.isEmpty(); // ohne Kennung gilt das erste als Einzelkonto
         if (GEMEINSAM.equals(art)) {
            gemeinsame.add(kennung);
         }
         if (moeglich && !bekannte.containsKey(kennung) && "ACTIVE".equals(konto.optString("status", "ACTIVE"))) {
            wechsle(kennung);
            JSONObject nummern = Depotdaten.kontenliste(zugang);
            if (!kennung.equals(nummern.optString(INHABER, kennung))) {
               offen = null;
               throw new Exception("Trade Republic hat nicht zum gewünschten Konto gewechselt. Bitte später erneut versuchen");
            }
            bekannte.put(kennung, nummern);
            if (Depotdaten.enthaelt(nummern, nummer)) {
               return kennung;
            }
         }
      }
      throw Depotdaten.keinesPasst(bekannte.values());
   }

   private String wechsle(String kennung) throws Exception {
      if (!kennung.equals(offen)) {
         offen = null; // schlägt der Wechsel fehl, ist offen, welches Konto gilt
         zugang.hole(WECHSEL, new JSONObject().put("subjectId", kennung.isEmpty() ? einzelkonto() : kennung), "Wechsel des Kontos");
         offen = kennung;
         Logger.info(InstitutOptions.LOGIDENT + "Gewechselt zum " + (istGemeinsam(kennung) ? "Gemeinschaftskonto" : "Einzelkonto"));
      }
      return kennung;
   }

   private JSONArray auswahl() {
      return new JSONObject(zugang.hole(AUSWAHL, null, "Liste der wählbaren Konten")).getJSONArray("accounts");
   }

   private String einzelkonto() throws Exception {
      JSONArray auswahl = auswahl();
      for (int i = 0; i < auswahl.length(); i++) {
         if (EINZELN.equals(auswahl.getJSONObject(i).optString("accountType"))) {
            return auswahl.getJSONObject(i).getString("accountId");
         }
      }
      throw new Exception("Trade Republic nennt kein Einzelkonto, zu dem der Abruf zurückwechseln könnte");
   }
}
