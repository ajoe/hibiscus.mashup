/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Umsätze der Advanzia-Kreditkarten aus PDF-Rechnungen und Umsatz-Schnittstelle des neuen Kundenportals.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import de.derrichter.finance.websync.institute.advanziabank.RechnungsPdf.Rechnung;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Currency;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import org.json.JSONArray;
import org.json.JSONObject;

/**
 * Umsätze der Kreditkarte (Fork 1.0.19). Die Umsatz-Schnittstelle hat Vorrang: Für jeden Kalendermonat, für den sie Umsätze liefert,
 * gelten nur diese. Für frühere Monate, für die sie nichts liefert (sie reicht nur einige Monate zurück), kommen die Umsätze aus
 * den PDF-Rechnungen, die Jahre zurückreichen. Ein Fehler in den Monaten, die sie liefern muss, bricht den Abruf ab: Für die
 * jüngsten gibt es womöglich noch keine Rechnung, Umsätze würden unbemerkt fehlen. Der laufende Monat kommt immer aus der Schnittstelle; leer
 * heißt dort: noch keine Umsätze. Gebucht wird immer der Euro-Betrag; Fremdwährung, Kurs und Ort stehen im Kommentar.
 */
final class KartenUmsaetze {
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final String PROFIL = "/api/customers/profile/v2/";
   /** So viele Monate vor dem laufenden zeigt das Portal an; dort ist ein Fehler der Schnittstelle nie nur „zu alt“. */
   private static final int MONATE_IM_PORTAL = 5;

   private KartenUmsaetze() {
   }

   /** Die Schnittstelle hat mit einem Fehler geantwortet (z. B. für einen Monat, den sie nicht mehr liefert). */
   static final class Abruffehler extends Exception {
      private static final long serialVersionUID = 1L;

      Abruffehler(String meldung) {
         super(meldung);
      }
   }

   /** Zugriff auf das angemeldete Kundenportal; im Test nachgebaut. */
   interface Quelle {
      String json(String pfad) throws Exception;

      String pdfText(String pfad) throws Exception;
   }

   static List<Umsatz> lies(Quelle quelle, LocalDate von, LocalDate bis, Consumer<String> meldung) throws Exception {
      String konto = "/api/accounts/" + kontoId(quelle);
      JSONArray liste = new JSONArray(quelle.json(konto + "/statements"));
      Map<YearMonth, List<Umsatz>> portal = lesePortal(quelle, konto, von, bis, meldung);

      List<Umsatz> umsaetze = new ArrayList<>();
      portal.values().forEach(umsaetze::addAll);
      Set<YearMonth> ausRechnungen = new HashSet<>();
      for (YearMonth monat = YearMonth.from(bis).minusMonths(1L); !monat.isBefore(YearMonth.from(von)); monat = monat.minusMonths(1L)) {
         if (!portal.containsKey(monat)) {
            ausRechnungen.add(monat);
         }
      }
      if (!ausRechnungen.isEmpty()) {
         for (Rechnung rechnung : leseRechnungen(quelle, konto, liste, ausRechnungen)) {
            if (!rechnung.saldoStimmt()) {
               meldung.accept("Achtung: Die Umsätze aus der Rechnung vom " + rechnung.datum().format(DATUM) + " passen nicht zu deren Saldo. Bitte vergleichen, womöglich fehlen welche");
            }
            for (Umsatz umsatz : rechnung.umsaetze()) {
               if (ausRechnungen.contains(YearMonth.from(umsatz.datum()))) {
                  umsaetze.add(umsatz);
               }
            }
         }
      }

      YearMonth erster = portal.keySet().stream().min(Comparator.naturalOrder()).orElse(YearMonth.from(bis));
      for (int i = 0; i < liste.length(); i++) {
         YearMonth monat = monat(liste.getJSONObject(i));
         erster = monat.isBefore(erster) ? monat : erster;
      }
      if (erster.isAfter(YearMonth.from(von))) {
         meldung.accept("Die Bank zeigt Umsätze und Rechnungen erst ab " + name(erster) + " an. Ältere werden nicht abgerufen");
      }

      umsaetze.removeIf(umsatz -> umsatz.datum().isBefore(von) || umsatz.datum().isAfter(bis));
      return umsaetze;
   }

   private static String kontoId(Quelle quelle) throws Exception {
      JSONArray konten = new JSONObject(quelle.json(PROFIL)).getJSONObject("customerProfile").getJSONArray("accounts");
      if (konten.length() != 1) {
         throw new Exception("Im Kundenportal sind " + (konten.isEmpty() ? "keine" : "mehrere") + " Kreditkartenkonten vorhanden; das wird nicht unterstützt");
      }
      return konten.getJSONObject(0).getString("accountId");
   }

   /**
    * Rechnungen, die Umsätze der angegebenen Monate enthalten können: die, deren Abrechnungszeitraum in einem dieser Monate
    * beginnt ({@code forMonth}), die des Vormonats (der Zeitraum endet erst am Anfang des nächsten Monats, die Rechnung enthält also
    * dessen erste Tage) und die des Folgemonats (später gebuchte Umsätze).
    */
   private static List<Rechnung> leseRechnungen(Quelle quelle, String konto, JSONArray liste, Set<YearMonth> monate) throws Exception {
      List<JSONObject> passend = new ArrayList<>();
      for (int i = 0; i < liste.length(); i++) {
         JSONObject eintrag = liste.getJSONObject(i);
         YearMonth monat = monat(eintrag);
         if (monate.contains(monat) || monate.contains(monat.plusMonths(1L)) || monate.contains(monat.minusMonths(1L))) {
            passend.add(eintrag);
         }
      }
      passend.sort(Comparator.comparing(KartenUmsaetze::monat));
      List<Rechnung> rechnungen = new ArrayList<>();
      for (JSONObject eintrag : passend) {
         rechnungen.add(RechnungsPdf.lies(quelle.pdfText(konto + "/statements/" + eintrag.getString("statementId") + "/download")));
      }
      return rechnungen;
   }

   /**
    * Fragt jeden Monat von {@code bis} bis {@code von} ab und liefert die Monate, für die die Schnittstelle Umsätze hat (auch nur
    * abgelehnte; die gehen nicht in die Liste, der Monat gilt aber als geliefert). Der laufende Monat ({@code bis}) ist immer
    * enthalten, auch leer. Ein Fehler dort oder in den {@link #MONATE_IM_PORTAL} Monaten davor bricht ab, bei älteren wird er
    * gemeldet. Eine Antwort kann mehrere Monate enthalten ({@code months}); die werden nicht
    * noch einmal abgefragt.
    */
   private static Map<YearMonth, List<Umsatz>> lesePortal(Quelle quelle, String konto, LocalDate von, LocalDate bis, Consumer<String> meldung)
      throws Exception {
      YearMonth laufend = YearMonth.from(bis);
      Map<YearMonth, List<Umsatz>> monate = new LinkedHashMap<>();
      Map<String, Integer> nichtUebernommen = new LinkedHashMap<>();
      Set<YearMonth> abgefragt = new HashSet<>();
      List<YearMonth> fehlgeschlagen = new ArrayList<>();
      for (YearMonth monat = laufend; !monat.isBefore(YearMonth.from(von)); monat = monat.minusMonths(1L)) {
         if (abgefragt.contains(monat)) {
            continue;
         }
         JSONObject antwort;
         try {
            antwort = new JSONObject(quelle.json(konto + "/transactions/" + monat.getYear() + "/" + (monat.getMonthValue() - 1)));
         } catch (Abruffehler fehler) {
            if (!monat.isBefore(laufend.minusMonths(MONATE_IM_PORTAL))) {
               throw new Exception("Die Umsätze für " + name(monat) + " konnten im Kundenportal nicht abgerufen werden: " + fehler.getMessage(), fehler);
            }
            fehlgeschlagen.add(monat);
            continue;
         }
         abgefragt.add(monat);
         JSONArray enthalten = antwort.optJSONArray("months");
         for (int i = 0; enthalten != null && i < enthalten.length(); i++) {
            abgefragt.add(YearMonth.of(enthalten.getJSONObject(i).getInt("year"), enthalten.getJSONObject(i).getInt("monthStartingAtZero") + 1));
         }
         if (monat.equals(laufend)) {
            monate.put(laufend, new ArrayList<>());
         }
         JSONArray umsaetze = antwort.getJSONArray("transactions");
         for (int i = 0; i < umsaetze.length(); i++) {
            JSONObject umsatz = umsaetze.getJSONObject(i);
            YearMonth umsatzMonat = YearMonth.from(LocalDate.parse(umsatz.getString("transactionDate").substring(0, 10)));
            List<Umsatz> liste = monate.computeIfAbsent(umsatzMonat, leer -> new ArrayList<>());
            String status = umsatz.optString("status");
            if (!status.equals("APPROVED")) {
               nichtUebernommen.merge(status, 1, Integer::sum);
            } else {
               liste.add(umsatz(umsatz));
            }
         }
      }
      if (!fehlgeschlagen.isEmpty()) {
         meldung.accept("Die Umsatzliste antwortet für " + fehlgeschlagen.size() + " ältere Monate mit einem Fehler (zuletzt "
            + name(fehlgeschlagen.get(0)) + "). Deren Umsätze kommen nur aus den Rechnungen");
      }
      nichtUebernommen.forEach((status, anzahl) -> meldung.accept(anzahl + " Umsätze mit Status '" + status + "' werden nicht übernommen"));
      return monate;
   }

   private static Umsatz umsatz(JSONObject umsatz) {
      double betrag = umsatz.getDouble("amount");
      String kommentar = "";
      JSONObject fremd = umsatz.optJSONObject("foreignAmount");
      if (fremd != null) {
         String waehrung = fremd.getString("currency");
         NumberFormat betragFormat = NumberFormat.getNumberInstance(Locale.GERMANY);
         betragFormat.setMinimumFractionDigits(nachkommastellen(waehrung));
         betragFormat.setMaximumFractionDigits(nachkommastellen(waehrung));
         kommentar = "Betrag Fremdwährung: " + betragFormat.format(fremd.getDouble("amount")) + " " + waehrung
            + "\nWechselkurs: " + new DecimalFormat("0.0000", DecimalFormatSymbols.getInstance(Locale.GERMANY)).format(fremd.getDouble("conversionRate"));
      }
      return new Umsatz(LocalDate.parse(umsatz.getString("transactionDate").substring(0, 10)), betrag, umsatz.optString("merchantName"), kommentar);
   }

   private static int nachkommastellen(String waehrung) {
      try {
         return Math.max(0, Currency.getInstance(waehrung).getDefaultFractionDigits());
      } catch (IllegalArgumentException unbekannt) {
         return 2;
      }
   }

   private static YearMonth monat(JSONObject rechnung) {
      return YearMonth.of(rechnung.getInt("forYear"), rechnung.getInt("forMonth"));
   }

   private static String name(YearMonth monat) {
      return monat.getMonth().getDisplayName(TextStyle.FULL, Locale.GERMAN) + " " + monat.getYear();
   }
}
