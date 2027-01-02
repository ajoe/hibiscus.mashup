/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: liest die Antworten von MEIN KONTO der Bausparkasse Schwäbisch Hall. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.schwaebischhall;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** Was nicht eindeutig lesbar ist, bricht den Abruf ab, statt falsche oder unvollständige Daten zu übernehmen. */
final class Vertragsdaten {
   private static final Pattern BETRAG = Pattern.compile("[+-]?(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}");
   private static final List<String> MONATE = List.of(
      "januar", "februar", "märz", "april", "mai", "juni", "juli", "august", "september", "oktober", "november", "dezember"
   );

   private Vertragsdaten() {
   }

   record Buchung(LocalDate tag, BigDecimal betrag, String text, String kennung) {
   }

   /**
    * @param stimmig ob Jahressalden, Umsätze und Kontostand rechnerisch zusammenpassen
    * @param ohneBetrag Anzahl der Umsätze, deren Betragsfeld leer war und deshalb ausgelassen wurde
    */
   record Auszug(BigDecimal saldo, List<Buchung> buchungen, boolean stimmig, int ohneBetrag) {
   }

   static boolean istErfolg(String json) {
      try {
         return "success".equals(new JSONObject(json).optString("status"));
      } catch (JSONException keineDaten) {
         return false;
      }
   }

   /**
    * @param unterkonto Code und Typ aus Hibiscus, z. B. „T04%Bausparvertrag Sparphase“; der Code (T 04) macht den Vertrag innerhalb der
    *                   Kernnummer eindeutig, der Typ trennt Spar- und Darlehensvertrag mit gleicher Nummer (K 01)
    * @return Kennung (vtn) des Vertrags mit der Nummer aus Hibiscus, nie ersatzweise ein anderer
    */
   static String vertrag(String json, String kontonummer, String unterkonto) throws Exception {
      JSONArray vertraege = daten(json).getJSONArray("contracts");
      String gesucht = ziffern(kontonummer);
      String[] teile = (unterkonto == null ? "" : unterkonto).split("%", 2);
      String code = teile[0].replaceAll("\\s", "").toUpperCase(Locale.GERMAN);
      String typ = teile.length > 1 ? teile[1].trim() : "";
      List<String> treffer = new ArrayList<>();
      for (int i = 0; i < vertraege.length(); i++) {
         JSONObject vertrag = vertraege.getJSONObject(i);
         String bausparnummer = vertrag.optString("bsn");
         List<String> nummern = List.of(
            ziffern(vertrag.optString("contractnumber")), ziffern(bausparnummer), nummerVorBuchstabe(vertrag)
         );
         boolean passtCode = code.isEmpty() || code.equals((vertrag.optString("contractletter") + vertrag.optString("contractnumber")).toUpperCase(Locale.GERMAN));
         boolean passtTyp = typ.isEmpty() || vertrag.optString("type").regionMatches(true, 0, typ, 0, typ.length());
         if (!gesucht.isEmpty() && nummern.contains(gesucht) && passtCode && passtTyp) {
            treffer.add(vertrag.getString("vtn"));
         }
      }
      if (treffer.size() != 1) {
         String stellen = vertraege.length() == 1 ? " Die Nummer dort hat " + nummerVorBuchstabe(vertraege.getJSONObject(0)).length() + " Ziffern vor dem Buchstaben." : "";
         throw new Exception(
            "Der Vertrag ist in MEIN KONTO der Bausparkasse Schwäbisch Hall nicht eindeutig zu finden (Verträge dort: " + vertraege.length() + ", passend: "
               + treffer.size() + "). Bitte prüfen Sie in Hibiscus die Kontonummer (Kernnummer, nur Ziffern) und das Unterkonto, z. B. „T04%Bausparvertrag Sparphase“." + stellen
         );
      }
      return treffer.get(0);
   }

   private static String nummerVorBuchstabe(JSONObject vertrag) {
      return ziffern(vertrag.optString("bsn").replaceFirst("\\p{L}.*", ""));
   }

   static Auszug auszug(String json, String vtn) throws Exception {
      JSONObject daten = daten(json);
      if (!vtn.equals(daten.getJSONObject("coredata").optString("vtn"))) {
         throw new Exception("Die Bausparkasse Schwäbisch Hall hat Daten eines anderen Vertrags geliefert. " + EntwicklerHinweis.TEXT);
      }
      BigDecimal saldo = betrag(daten.getJSONObject("contract").getString("currentbalance"), "Der Kontostand");
      JSONArray jahre = daten.getJSONArray("transactions");
      List<Buchung> buchungen = new ArrayList<>();
      Map<Integer, BigDecimal> salden = new HashMap<>();
      Map<Integer, BigDecimal> summen = new HashMap<>();
      Map<String, Integer> gleiche = new HashMap<>();
      List<Integer> leereJahre = new ArrayList<>();
      int ohneBetrag = 0;
      for (int i = 0; i < jahre.length(); i++) {
         JSONObject jahr = jahre.getJSONObject(i);
         int zahl = jahr.getInt("year");
         // Ein Jahr ohne Umsätze hat keinen Saldo: es gilt der Saldo des Vorjahres (unten)
         boolean ohneUmsaetze = jahr.getJSONArray("month").length() == 0;
         if (ohneUmsaetze && jahr.getString("saldo").isBlank()) {
            leereJahre.add(zahl);
         } else {
            salden.put(zahl, betrag(jahr.getString("saldo"), "Der Saldo eines Jahres"));
         }
         JSONArray monate = jahr.getJSONArray("month");
         for (int m = 0; m < monate.length(); m++) {
            JSONObject monat = monate.getJSONObject(m);
            JSONArray zeilen = monat.getJSONArray("entries");
            for (int z = 0; z < zeilen.length(); z++) {
               JSONObject zeile = zeilen.getJSONObject(z);
               if (zeile.has("amount") && zeile.isNull("amount")) {
                  Logger.warn(InstitutOptions.LOGIDENT + "Eintrag ohne Betrag ausgelassen");
                  ohneBetrag++;
                  continue;
               }
               Buchung buchung = buchung(zahl, monat.getString("fullname"), zeile, gleiche);
               summen.merge(zahl, buchung.betrag(), BigDecimal::add);
               buchungen.add(buchung);
            }
         }
      }
      for (int jahr : leereJahre.stream().sorted().toList()) {
         salden.put(jahr, salden.getOrDefault(jahr - 1, BigDecimal.ZERO));
      }
      buchungen.sort(Comparator.comparing(Buchung::tag).reversed());
      return new Auszug(saldo, buchungen, istStimmig(saldo, salden, summen), ohneBetrag);
   }

   private static Buchung buchung(int jahr, String monat, JSONObject zeile, Map<String, Integer> gleiche) throws Exception {
      LocalDate tag;
      try {
         tag = LocalDate.of(jahr, MONATE.indexOf(klartext(monat).toLowerCase(Locale.GERMAN)) + 1, zeile.getInt("day"));
      } catch (DateTimeException keinDatum) {
         throw new Exception("Das Datum eines Umsatzes bei der Bausparkasse Schwäbisch Hall ist nicht lesbar. " + EntwicklerHinweis.TEXT, keinDatum);
      }
      BigDecimal betrag = betrag(zeile.getString("amount"), "Der Betrag eines Umsatzes");
      // Die Bank liefert keine Kennung: Tag, Betrag und laufende Nummer, damit zwei gleiche Zahlungen eines Tages beide erhalten bleiben
      String kennung = DateTimeFormatter.BASIC_ISO_DATE.format(tag) + "/" + betrag.toPlainString();
      return new Buchung(tag, betrag, klartext(zeile.getString("subject")), kennung + "/" + gleiche.merge(kennung, 1, Integer::sum));
   }

   private static boolean istStimmig(BigDecimal saldo, Map<Integer, BigDecimal> salden, Map<Integer, BigDecimal> summen) {
      if (salden.isEmpty()) {
         return saldo.signum() == 0;
      }
      int neuestes = Collections.max(salden.keySet());
      int aeltestes = Collections.min(salden.keySet());
      boolean stimmig = salden.get(neuestes).compareTo(saldo) == 0;
      for (int jahr = neuestes; jahr > aeltestes; jahr--) {
         BigDecimal ende = salden.get(jahr);
         BigDecimal anfang = salden.get(jahr - 1);
         stimmig &= ende != null && anfang != null && anfang.add(summen.getOrDefault(jahr, BigDecimal.ZERO)).compareTo(ende) == 0;
      }
      return stimmig;
   }

   private static JSONObject daten(String json) throws Exception {
      if (!istErfolg(json)) {
         throw new Exception("Die Bausparkasse Schwäbisch Hall hat keine lesbaren Vertragsdaten geliefert. " + EntwicklerHinweis.TEXT);
      }
      return new JSONObject(json).getJSONObject("data");
   }

   /** „&amp;#43; 1.234,56“ oder „- 12,34“ */
   static BigDecimal betrag(String text, String was) throws Exception {
      String zahl = klartext(text).replaceAll("[\\s\u00a0\u202f€]", "").replace('\u2212', '-').replace('\u2013', '-');
      if (!BETRAG.matcher(zahl).matches()) {
         throw new Exception(was + " bei der Bausparkasse Schwäbisch Hall ist nicht lesbar. " + EntwicklerHinweis.TEXT);
      }
      return new BigDecimal(zahl.replace(".", "").replace(',', '.'));
   }

   private static String klartext(String text) {
      return TextUmwandlung.unescapeHtml4(text).replaceAll("<[^>]*>", " ").replaceAll("[\\s\u00a0]+", " ").trim();
   }

   private static String ziffern(String nummer) {
      return nummer == null ? "" : nummer.replaceAll("\\D", "").replaceFirst("^0+", "");
   }

   /** Spalten wie in {@code StatementWorker.createBankArrayListHeader}; den Zwischensaldo berechnet {@code DataWorker}. */
   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   static ArrayList<ArrayList<Object>> alsTabelle(List<Buchung> buchungen) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         Date tag = Date.from(buchung.tag().atStartOfDay(ZoneId.systemDefault()).toInstant());
         ArrayList<Object> zeile = new ArrayList<>(List.of(tag, tag, buchung.betrag().doubleValue(), 0.0, "EUR", buchung.text(), buchung.text(), "", "", ""));
         zeile.addAll(Collections.nCopies(7, ""));
         zeile.add(buchung.kennung());
         zeile.add(tabelle.size() + 1);
         zeile.add(Boolean.FALSE);
         tabelle.add(zeile);
      }
      return tabelle;
   }
}
