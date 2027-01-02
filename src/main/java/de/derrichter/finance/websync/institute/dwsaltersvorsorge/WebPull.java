/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Gesamtwert, Bestand und Aufträge des Altersvorsorgedepots der DWS. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dwsaltersvorsorge;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.derrichter.finance.websync.utils.Wertpapiere;
import de.derrichter.finance.websync.utils.Wertpapiere.Auftrag;
import de.derrichter.finance.websync.utils.Wertpapiere.Position;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.stream.Stream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public final class WebPull {
   private static final String DEPOTS = "/api/iks-depot-service/v1/depots";
   private static final String UMSAETZE = "/api/iks-transaction-service/v1/depots/";
   private static final String EURO = "EUR";
   private static final String ANTEILE = "units";
   private static final String WAEHRUNG = "currency";
   private static final String WERT = "balance";
   private static final int STELLEN = 8;
   /** Fonds rechnet die Bank Tage nach dem Preistag ab; doppelt Gelesenes erkennt der Depot-Viewer an der Kennung. */
   private static final long NACHLAUF = 30L;
   private static final List<String> UNKLAR = List.of("storno", "rückzahlung", "rückforderung", "erstattung", "korrektur");
   /** „Verwaltungskosten d. Vertrages“ bucht die Bank mit positiven Anteilen, entnimmt sie aber dem Depot. */
   private static final List<String> VERKAEUFE = List.of("verkauf", "rücknahme", "entnahme", "abgang", "auszahlung", "entgelt", "gebühr", "kosten");
   private static final List<String> KAEUFE = List.of("kauf", "anlage", "zulage", "zugang", "einzahlung", "sparplan", "ausschüttung");

   /** @param unbekannt Arten von Umsätzen, deren Richtung nicht sicher ist; sie fehlen in den Aufträgen */
   public record Depot(BigDecimal wert, List<Position> positionen, List<Auftrag> auftraege, List<String> unbekannt) {
   }

   private WebPull() {
   }

   public static Depot lese(WebDriver browser, String vertragsnummer, LocalDate ab, boolean mitUmsaetzen) throws Exception {
      return lese(new Seite(browser), vertragsnummer, ab, mitUmsaetzen);
   }

   static Depot lese(Zugang zugang, String vertragsnummer, LocalDate ab, boolean mitUmsaetzen) throws Exception {
      try {
         String depot = "/" + depotnummer(new JSONArray(zugang.hole(DEPOTS, "Liste der Depots")), vertragsnummer);
         JSONObject angaben = new JSONObject(zugang.hole(DEPOTS + depot, "Gesamtwert"));
         pruefeWaehrung(angaben.optString(WAEHRUNG, EURO));
         List<Position> positionen = bestand(zugang, DEPOTS + depot);
         BigDecimal wert = angaben.getBigDecimal(WERT);
         BigDecimal abweichung = wert.subtract(Wertpapiere.summe(positionen)).abs();
         Logger.info(InstitutOptions.LOGIDENT + "Positionen im Depot: " + positionen.size() + ", Summe " + (abweichung.compareTo(BigDecimal.ONE) < 0 ? "stimmt" : "weicht ab"));

         TreeSet<String> unbekannt = new TreeSet<>();
         List<Auftrag> auftraege = mitUmsaetzen ? auftraege(zugang, depot.substring(1), ab, namen(positionen), unbekannt) : List.of();
         return new Depot(wert, positionen, auftraege, List.copyOf(unbekannt));
      } catch (JSONException unlesbar) {
         throw new Exception("Die DWS liefert die Daten nicht im erwarteten Aufbau. " + EntwicklerHinweis.TEXT, unlesbar);
      }
   }

   /** Wer nur ein Depot hat, muss die Nummer nicht genau treffen; bei mehreren entscheidet sie. */
   private static String depotnummer(JSONArray depots, String vertragsnummer) throws Exception {
      String gesucht = ziffern(vertragsnummer);
      for (int i = 0; i < depots.length(); i++) {
         JSONObject depot = depots.getJSONObject(i);
         if (!gesucht.isEmpty() && gesucht.equals(ziffern(depot.optString("customerId")))) {
            return String.valueOf(depot.getLong("id"));
         }
      }
      if (depots.length() == 1) {
         return String.valueOf(depots.getJSONObject(0).getLong("id"));
      }
      throw new Exception("Die DWS führt in diesem Zugang " + depots.length() + " Depots, aber keines mit der eingetragenen Vertragsnummer. Bitte prüfen Sie die Kontonummer");
   }

   private static String ziffern(String nummer) {
      return nummer == null ? "" : nummer.replaceAll("\\D", "").replaceFirst("^0+", "");
   }

   /** Derselbe Fonds kann in mehreren Unterkonten liegen; der Depot-Viewer führt ihn als eine Position. */
   private static List<Position> bestand(Zugang zugang, String depot) throws Exception {
      Map<String, Position> positionen = new LinkedHashMap<>();
      JSONArray portfolios = new JSONArray(zugang.hole(depot + "/portfolios", "Liste der Portfolios"));
      for (int p = 0; p < portfolios.length(); p++) {
         String portfolio = portfolios.getJSONObject(p).get("id").toString();
         JSONArray konten = new JSONArray(zugang.hole(depot + "/portfolios/" + portfolio + "/investmentAccounts", "Depotbestand"));
         for (int k = 0; k < konten.length(); k++) {
            JSONObject konto = konten.getJSONObject(k);
            if (konto.getBigDecimal(ANTEILE).signum() != 0) {
               Position position = position(konto);
               positionen.merge(position.isin(), position, WebPull::zusammen);
            }
         }
      }
      return new ArrayList<>(positionen.values());
   }

   private static Position zusammen(Position a, Position b) {
      return new Position(a.isin(), a.name(), a.anzahl().add(b.anzahl()), a.kurs(), a.zeitpunkt(), false);
   }

   private static Position position(JSONObject konto) throws Exception {
      pruefeWaehrung(konto.optString(WAEHRUNG, EURO));
      JSONObject fonds = konto.getJSONObject("fund");
      BigDecimal anzahl = konto.getBigDecimal(ANTEILE);
      BigDecimal kurs = EURO.equals(fonds.optString(WAEHRUNG, EURO))
         ? fonds.getBigDecimal("unitPrice") : konto.getBigDecimal(WERT).divide(anzahl, STELLEN, RoundingMode.HALF_UP);
      return new Position(fonds.getString("isin"), fonds.optString("description", fonds.getString("isin")), anzahl, kurs, zeitpunkt(fonds.getString("priceDay")), false);
   }

   private static void pruefeWaehrung(String waehrung) throws Exception {
      if (!EURO.equals(waehrung)) {
         throw new Exception("Die DWS führt dieses Depot in " + waehrung + ", der Abruf kennt nur Euro. " + EntwicklerHinweis.TEXT);
      }
   }

   private static Map<String, String> namen(List<Position> positionen) {
      Map<String, String> namen = new LinkedHashMap<>();
      positionen.forEach(position -> namen.put(position.isin(), position.name()));
      return namen;
   }

   /** @return neueste zuerst; ohne offene Aufträge und ohne Umsätze, deren Richtung nicht sicher ist */
   private static List<Auftrag> auftraege(Zugang zugang, String depot, LocalDate ab, Map<String, String> namen, TreeSet<String> unbekannt) throws Exception {
      String zeitraum = "?since=" + ab.minusDays(NACHLAUF) + "&until=" + LocalDate.now();
      JSONArray umsaetze = new JSONObject(zugang.hole(UMSAETZE + depot + "/history" + zeitraum, "Transaktionsübersicht")).getJSONArray("transactions");
      List<Auftrag> auftraege = new ArrayList<>();
      for (int i = 0; i < umsaetze.length(); i++) {
         JSONObject umsatz = umsaetze.getJSONObject(i);
         JSONObject einzelheiten = umsatz.optJSONObject("details", new JSONObject());
         BigDecimal anzahl = einzelheiten.optBigDecimal(ANTEILE, BigDecimal.ZERO);
         String art = umsatz.optString("typeDescription");
         if (umsatz.optBoolean("pending") || anzahl.signum() == 0) {
            ausgelassen(umsatz.optBoolean("pending") ? "noch offen" : "ohne Anteile", art, einzelheiten);
            continue;
         }
         pruefeWaehrung(einzelheiten.optString(WAEHRUNG, EURO));
         String aktion = aktion(art, anzahl);
         if (aktion.isEmpty()) {
            unbekannt.add(art.isEmpty() ? "ohne Angabe" : art);
            ausgelassen("Kauf oder Verkauf unklar", art, einzelheiten);
         } else {
            auftraege.add(auftrag(umsatz, einzelheiten, aktion, namen));
         }
      }
      auftraege.sort((a, b) -> b.zeitpunkt().compareTo(a.zeitpunkt()));
      Logger.info(InstitutOptions.LOGIDENT + "Umsätze: " + umsaetze.length() + ", davon übernommen: " + auftraege.size());
      return auftraege;
   }

   /** Nur Bezeichnung, Vorzeichen und Feldnamen: Beträge und Anteile gehören nicht ins Protokoll. */
   private static void ausgelassen(String grund, String art, JSONObject einzelheiten) {
      Logger.warn(
         InstitutOptions.LOGIDENT + "Umsatz nicht übernommen (" + grund + "): Bezeichnung „" + art + "“, Vorzeichen Anteile "
            + einzelheiten.optBigDecimal(ANTEILE, BigDecimal.ZERO).signum() + ", Vorzeichen Betrag " + einzelheiten.optBigDecimal("amount", BigDecimal.ZERO).signum()
            + ", credit " + (einzelheiten.opt("credit") instanceof Boolean gutschrift ? gutschrift : "kein Ja/Nein-Wert") + ", Felder " + new TreeSet<>(einzelheiten.keySet())
      );
   }

   /** Die Bezeichnungen der Bank sind nicht vollständig bekannt. Was sich nicht zuordnen lässt, wird gemeldet statt geraten. */
   static String aktion(String art, BigDecimal anzahl) {
      String text = art.toLowerCase(Locale.GERMAN);
      if (UNKLAR.stream().anyMatch(text::contains)) {
         return "";
      }
      if (anzahl.signum() < 0 || VERKAEUFE.stream().anyMatch(text::contains)) {
         return Wertpapiere.VERKAUF;
      }
      return KAEUFE.stream().anyMatch(text::contains) ? Wertpapiere.KAUF : "";
   }

   private static Auftrag auftrag(JSONObject umsatz, JSONObject einzelheiten, String aktion, Map<String, String> namen) {
      String isin = umsatz.getString("isin");
      String tag = einzelheiten.getString("priceDay");
      BigDecimal anzahl = einzelheiten.getBigDecimal(ANTEILE).abs();
      BigDecimal kurs = einzelheiten.getBigDecimal("unitPrice");
      BigDecimal betrag = einzelheiten.optBigDecimal("amount", anzahl.multiply(kurs).setScale(2, RoundingMode.HALF_UP)).abs();
      return new Auftrag(
         kennung(umsatz.optString("reference"), umsatz.optString("investmentAccountId"), umsatz.optString("typeDescription"), isin, tag, anzahl.stripTrailingZeros().toPlainString()),
         zeitpunkt(tag), aktion, isin, namen.getOrDefault(isin, isin), anzahl, kurs, Wertpapiere.KAUF.equals(aktion) ? betrag.negate() : betrag, BigDecimal.ZERO, BigDecimal.ZERO
      );
   }

   /** Eine Umschichtung hat mehrere Umsätze mit derselben Auftragsreferenz; der Depot-Viewer speichert höchstens 50 Zeichen. */
   private static String kennung(String... angaben) {
      return UUID.nameUUIDFromBytes(Stream.of(angaben).reduce("", (a, b) -> a + "|" + b).getBytes(StandardCharsets.UTF_8)).toString();
   }

   private static Instant zeitpunkt(String tag) {
      return Umsatztabelle.tag(tag).atStartOfDay(ZoneId.systemDefault()).toInstant();
   }
}
