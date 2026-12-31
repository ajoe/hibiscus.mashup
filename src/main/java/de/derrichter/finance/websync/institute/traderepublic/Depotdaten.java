/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Kontostand und Depotbestand von Trade Republic. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.json.JSONTokener;

public final class Depotdaten {
   private static final String KONTO = "cashAccountNumber";
   private static final String DEPOT = "securitiesAccountNumber";
   private static final String WERT = "value";
   private static final BigDecimal PROZENT = BigDecimal.valueOf(100L);

   /** @param geschaetzt ohne aktuellen Kurs, bewertet zum durchschnittlichen Kaufkurs */
   public record Position(String isin, String name, BigDecimal anzahl, BigDecimal kurs, Instant zeitpunkt, boolean geschaetzt) {
      public BigDecimal wert() {
         return anzahl.multiply(kurs).setScale(2, RoundingMode.HALF_UP);
      }
   }

   private record Bestand(String isin, String name, BigDecimal anzahl, BigDecimal einstand, boolean inProzent) {
   }

   private Depotdaten() {
   }

   public static BigDecimal summe(List<Position> positionen) {
      return positionen.stream().map(Position::wert).reduce(BigDecimal.ZERO, BigDecimal::add);
   }

   static BigDecimal kontostand(Zugang zugang, String kontonummer) throws Exception {
      JSONObject konto = konto(zugang, kontonummer);
      Object antwort = lies(zugang.frage(List.of(thema("cash"))).get(0), "Kontostand");
      JSONArray staende = antwort instanceof JSONArray liste ? liste : new JSONArray().put(antwort);
      for (int i = 0; i < staende.length(); i++) {
         JSONObject stand = staende.getJSONObject(i);
         String nummer = ohneNullen(stand.optString("accountNumber"));
         if (nummer.isEmpty() ? staende.length() == 1 : gehoertZu(konto, nummer)) {
            return stand.getBigDecimal("amount");
         }
      }
      // der Stand eines anderen Kontos darf hier nicht landen
      throw new Exception("Trade Republic nennt für das eingetragene Konto keinen Kontostand. " + EntwicklerHinweis.TEXT);
   }

   static List<Position> bestand(Zugang zugang, String depotnummer) throws Exception {
      String depot = konto(zugang, depotnummer).getString(DEPOT);
      JSONObject antwort = (JSONObject)lies(zugang.frage(List.of(thema("compactPortfolioByTypeV2").put("secAccNo", depot))).get(0), "Depotbestand");
      List<Bestand> bestaende = bestaende(antwort.getJSONArray("categories"));

      List<String> boersen = zugang.frage(bestaende.stream().map(b -> thema("homeInstrumentExchange").put("id", b.isin())).toList());
      List<JSONObject> themen = new ArrayList<>();
      for (int i = 0; i < bestaende.size(); i++) {
         String boerse = boersen.get(i) == null ? "LSX" : new JSONObject(boersen.get(i)).optString("exchangeId", "LSX");
         themen.add(thema("ticker").put("id", bestaende.get(i).isin() + "." + ("LUS".equals(boerse) ? "LSX" : boerse)));
      }
      List<String> kurse = zugang.frage(themen);

      List<Position> positionen = new ArrayList<>();
      for (int i = 0; i < bestaende.size(); i++) {
         positionen.add(position(bestaende.get(i), kurse.get(i)));
      }
      long geschaetzt = positionen.stream().filter(Position::geschaetzt).count();
      Logger.info(InstitutOptions.LOGIDENT + "Positionen im Depot: " + positionen.size() + ", davon ohne aktuellen Kurs: " + geschaetzt);
      return positionen;
   }

   /**
    * Das Konto mit dieser Konto- oder Depotnummer. Eine fremde Nummer bricht ab, auch wenn es nur ein Konto gibt: Sonst landeten dessen Daten
    * unbemerkt beim falschen Konto. Nur ohne Nummer gilt das einzige normale Konto.
    */
   private static JSONObject konto(Zugang zugang, String nummer) throws Exception {
      JSONObject liste = kontenliste(zugang);
      List<JSONObject> normale = normale(liste);
      String gesucht = ohneNullen(nummer);
      if (gesucht.isEmpty() && normale.size() == 1) {
         return normale.get(0);
      }
      for (JSONObject konto : normale) {
         if (!gesucht.isEmpty() && gehoertZu(konto, gesucht)) {
            return konto;
         }
      }
      if (enthaelt(liste, nummer)) { // z. B. ein Steuersparkonto im Ausland
         throw new Exception("Diese Art von Konto bei Trade Republic wird noch nicht unterstützt, nur Einzel- und Gemeinschaftskonto. " + EntwicklerHinweis.TEXT);
      }
      throw keinesPasst(List.of(liste));
   }

   /** Die Konto- und Depotnummern des Kontos, das in der Sitzung gerade offen ist. */
   static JSONObject kontenliste(Zugang zugang) throws Exception {
      return (JSONObject)lies(zugang.frage(List.of(thema("accountPairs"))).get(0), "Liste der Konten");
   }

   private static List<JSONObject> konten(JSONObject liste) {
      JSONArray angaben = liste.getJSONArray("accounts");
      List<JSONObject> konten = new ArrayList<>();
      for (int i = 0; i < angaben.length(); i++) {
         konten.add(angaben.getJSONObject(i));
      }
      return konten;
   }

   private static List<JSONObject> normale(JSONObject liste) {
      return konten(liste).stream().filter(konto -> "DEFAULT".equals(konto.optString("productType", "DEFAULT"))).toList();
   }

   static boolean enthaelt(JSONObject liste, String nummer) {
      String gesucht = ohneNullen(nummer);
      return !gesucht.isEmpty() && konten(liste).stream().anyMatch(konto -> gehoertZu(konto, gesucht));
   }

   static Exception keinesPasst(Collection<JSONObject> listen) {
      List<JSONObject> normale = listen.stream().flatMap(liste -> normale(liste).stream()).toList();
      return new Exception(
         "Trade Republic führt in diesem Zugang kein Konto mit der eingetragenen Kontonummer" + endungen(normale) + ". Bitte prüfen Sie die Nummer"
      );
   }

   private static boolean gehoertZu(JSONObject konto, String nummer) {
      return ohneNullen(konto.optString(KONTO)).endsWith(nummer) || ohneNullen(konto.optString(DEPOT)).endsWith(nummer);
   }

   /** Nur die letzten Ziffern, die Meldung steht auch im Protokoll. */
   private static String endungen(List<JSONObject> konten) {
      return konten.isEmpty() ? "" : " (vorhanden: " + konten.stream().map(k -> "Konto …" + ende(k, KONTO) + ", Depot …" + ende(k, DEPOT)).collect(Collectors.joining("; ")) + ")";
   }

   private static String ende(JSONObject konto, String feld) {
      String nummer = konto.optString(feld);
      return nummer.substring(Math.max(0, nummer.length() - 4));
   }

   static String ohneNullen(String nummer) {
      return nummer == null ? "" : nummer.replaceAll("\\D", "").replaceFirst("^0+", "");
   }

   private static List<Bestand> bestaende(JSONArray gruppen) {
      List<Bestand> bestaende = new ArrayList<>();
      for (int g = 0; g < gruppen.length(); g++) {
         JSONObject gruppe = gruppen.getJSONObject(g);
         JSONArray positionen = gruppe.getJSONArray("positions");
         for (int i = 0; i < positionen.length(); i++) {
            JSONObject position = positionen.getJSONObject(i);
            String isin = position.optString("isin", position.optString("instrumentId"));
            JSONObject einstand = position.optJSONObject("averageBuyIn");
            bestaende.add(
               new Bestand(
                  isin, position.optString("name", isin), position.getBigDecimal("netSize"),
                  einstand == null ? position.optBigDecimal("averageBuyIn", BigDecimal.ZERO) : einstand.getBigDecimal(WERT),
                  "bonds".equals(gruppe.optString("categoryType")) // Anleihen: Kurs in Prozent des Nennwerts
               )
            );
         }
      }
      bestaende.removeIf(bestand -> bestand.anzahl().signum() == 0);
      return bestaende;
   }

   private static Position position(Bestand bestand, String kurs) {
      JSONObject antwort = kurs == null ? new JSONObject() : new JSONObject(kurs);
      for (String art : new String[]{"last", "bid"}) {
         JSONObject angabe = antwort.optJSONObject(art);
         BigDecimal preis = angabe == null ? null : angabe.optBigDecimal("price", null);
         if (preis != null && preis.signum() > 0) {
            long zeit = angabe.optLong("time");
            return new Position(
               bestand.isin(), bestand.name(), bestand.anzahl(), proStueck(bestand, preis), zeit > 0L ? Instant.ofEpochMilli(zeit) : Instant.now(), false
            );
         }
      }
      return new Position(bestand.isin(), bestand.name(), bestand.anzahl(), proStueck(bestand, bestand.einstand()), Instant.now(), true);
   }

   private static BigDecimal proStueck(Bestand bestand, BigDecimal preis) {
      return bestand.inProzent() ? preis.divide(PROZENT) : preis;
   }

   private static JSONObject thema(String art) {
      return new JSONObject().put("type", art);
   }

   private static Object lies(String antwort, String was) throws Exception {
      try {
         if (antwort != null) {
            return new JSONTokener(antwort).nextValue();
         }
      } catch (JSONException unlesbar) {
         throw new Exception("Trade Republic: " + was + " nicht lesbar. " + EntwicklerHinweis.TEXT, unlesbar);
      }
      throw new Exception("Trade Republic: " + was + " nicht erhalten. " + EntwicklerHinweis.TEXT);
   }
}
