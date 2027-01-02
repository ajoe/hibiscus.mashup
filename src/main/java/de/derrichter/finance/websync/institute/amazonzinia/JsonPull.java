/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontostand und Umsätze der Amazon VISA (Zinia). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import org.json.JSONObject;

public final class JsonPull {
   private static final String KARTEN =
      "/cb-api-cards/v3/cards?getMenus=EXPANDED&cardStatusCode=ACTIVE,INACTIVE,LOCKED,TEMPORARILY_BLOCKED,BLOCKED,CANCELED";
   private static final String UMSAETZE = "/cb-api-cards/v4/cards/transactions?limit=25&epp=true&cursor=";
   private static final int MAX_SEITEN = 400;

   /** @param vorgemerkte neueste zuerst; im Kontostand sind sie nicht enthalten */
   public record Auszug(ArrayList<Object> zeilen, List<Umsatztabelle.Buchung> vorgemerkte) {
   }

   private final Verbindung verbindung;
   private final Map<String, String> kopfzeilen = new HashMap<>();
   private final JsonAuth.Codefrage frage;

   JsonPull(Verbindung verbindung, String token, JsonAuth.Codefrage frage) {
      this.verbindung = verbindung;
      this.kopfzeilen.put(JsonAuth.TOKEN, token);
      this.frage = frage;
   }

   public static Auszug getTransData(
      Entry<HttpClient, JSONObject> sitzung, String kontonummer, String unterkonto, String von, String bis, boolean mitUmsaetzen
   ) throws Exception {
      return new JsonPull(Verbindung.ueber(sitzung.getKey()), sitzung.getValue().getString(JsonAuth.TOKEN), JsonAuth::frage)
         .auszug(Umsatzdaten.endziffern(kontonummer, unterkonto), von, bis, mitUmsaetzen);
   }

   Auszug auszug(String endziffern, String von, String bis, boolean mitUmsaetzen) throws Exception {
      JSONObject karte = Umsatzdaten.karte(hole(KARTEN, "Abruf der Karten").getJSONArray("elements"), endziffern);
      JSONObject kredit = karte.getJSONObject("creditDetails");
      BigDecimal saldo = kredit.getBigDecimal("currentBalance").negate(); // Zinia nennt Schulden positiv
      BigDecimal verfuegbar = kredit.optBigDecimal("cashCreditAvail", BigDecimal.ZERO);
      LocalDate ab = LocalDate.parse(von, Umsatztabelle.DATUM);
      List<JSONObject> elemente = mitUmsaetzen ? umsaetze(ab) : List.of();
      List<Umsatztabelle.Buchung> gebuchte = Umsatztabelle.zeitraum(
         Umsatzdaten.buchungen(elemente, karte.getString("id"), false), ab, LocalDate.parse(bis, Umsatztabelle.DATUM)
      );
      Logger.info(InstitutOptions.LOGIDENT + "Umsätze im Zeitraum: " + gebuchte.size());
      return new Auszug(
         Umsatztabelle.auszug(InstitutOptions.SHORT_NAME, endziffern, saldo, verfuegbar, von, bis, gebuchte),
         Umsatzdaten.buchungen(elemente, karte.getString("id"), true)
      );
   }

   /**
    * Die Umsätze aller Karten, neueste zuerst. Ohne Code gibt Zinia nur die letzten 90 Tage heraus und meldet am Ende {@code hasPendingRecords}.
    * Nach dem Code aus der SMS beginnt die Liste mit {@code includeAllRecords} von vorn.
    */
   List<JSONObject> umsaetze(LocalDate ab) throws Exception {
      List<JSONObject> alle = new ArrayList<>();
      String zeiger = "";
      boolean freigegeben = false;
      for (int seite = 0; seite < MAX_SEITEN; seite++) {
         JSONObject antwort = hole(UMSAETZE + codiert(zeiger) + (freigegeben ? "&includeAllRecords=true" : ""), "Abruf der Umsätze");
         List<JSONObject> neue = Umsatzdaten.liste(antwort.getJSONArray("elements"));
         alle.addAll(neue);
         if (!neue.isEmpty() && neue.stream().allMatch(umsatz -> Umsatzdaten.datum(umsatz).isBefore(ab))) {
            return alle;
         }
         JSONObject angaben = antwort.getJSONObject("metadata");
         if (angaben.optBoolean("hasPendingRecords")) {
            if (freigegeben) {
               throw new Exception("Zinia gibt die älteren Umsätze trotz Code nicht heraus");
            }
            gibFrei(zeiger);
            freigegeben = true;
            alle.clear();
            zeiger = "";
            continue;
         }
         String naechster = angaben.isNull("nextCursor") ? "" : angaben.optString("nextCursor");
         if (naechster.isEmpty() || naechster.equals(zeiger)) {
            return alle;
         }
         zeiger = naechster;
      }
      throw new Exception("Zinia liefert mehr Seiten als erwartet. Bitte den Zeitraum verkürzen");
   }

   private void gibFrei(String zeiger) throws Exception {
      String pfad = UMSAETZE + codiert(zeiger) + "&includeAllRecords=true";
      Verbindung.Antwort antwort = verbindung.sende(pfad, kopfzeilen, null);
      if (antwort.status() != Verbindung.VERWEIGERT || !antwort.inhalt().has("otpId")) {
         pruefe(antwort, "Freigabe der älteren Umsätze");
         return; // ohne Code freigegeben
      }
      String vorgang = JsonAuth.bestaetige(
         verbindung, kopfzeilen, antwort.inhalt(), "Zinia hat Ihnen für die Umsätze, die älter als 90 Tage sind, einen Code per SMS geschickt.", frage
      );
      Map<String, String> einmalig = new HashMap<>(kopfzeilen);
      einmalig.put(JsonAuth.VORGANG, vorgang);
      pruefe(verbindung.sende(pfad, einmalig, null), "Freigabe der älteren Umsätze");
   }

   private JSONObject hole(String pfad, String schritt) throws Exception {
      Verbindung.Antwort antwort = verbindung.sende(pfad, kopfzeilen, null);
      pruefe(antwort, schritt);
      return antwort.inhalt();
   }

   private static void pruefe(Verbindung.Antwort antwort, String schritt) throws Exception {
      if (antwort.status() != Verbindung.OK) {
         throw new Exception("Zinia: " + schritt + " fehlgeschlagen (Status " + antwort.status() + ")");
      }
   }

   private static String codiert(String zeiger) {
      return URLEncoder.encode(zeiger, StandardCharsets.UTF_8);
   }
}
