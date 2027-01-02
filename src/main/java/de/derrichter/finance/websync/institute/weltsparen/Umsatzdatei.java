/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: liest die Umsatzdatei (CSV) von Raisin über die Kopfzeile statt über feste Spalten (Issue #34).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.willuhn.logging.Logger;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.StringJoiner;
import java.util.TreeSet;
import java.util.function.Predicate;

/**
 * Bringt die Umsätze in die Spaltenfolge, mit der {@link WebPull} arbeitet: Buchung, Valuta, Name, IBAN, Verwendungszweck, Betrag.
 * Meldungen nennen Überschriften und die Art der Inhalte, nie die Inhalte selbst.
 */
final class Umsatzdatei {
   private static final int KEINE = -1;
   private static final Set<String> ABGANG = Set.of("s", "d", "soll", "debit", "dbit", "belastung", "lastschrift", "abbuchung", "ausgang", "auszahlung");
   private static final Set<String> ZUGANG = Set.of("h", "c", "haben", "credit", "crdt", "gutschrift", "eingang", "einzahlung");

   private final String[][] zeilen;
   private final List<String[]> umsaetze;
   private final String[] kopf;

   private Umsatzdatei(String[][] zeilen) {
      this.zeilen = zeilen;
      this.umsaetze = Arrays.stream(zeilen).filter(Umsatzdatei::istUmsatz).toList();
      this.kopf = kopfzeile(zeilen);
   }

   /**
    * @param kontostand Kontostand laut Umsatzseite; damit fällt auf, wenn die Datei Abgänge ohne Vorzeichen enthält
    * @return je Zeile der Datei ein Umsatz in fester Spaltenfolge oder null
    */
   static String[][] lies(String datei, double kontostand) throws Exception {
      // Mit unvollständigen Anführungszeichen käme der CSV-Leser durcheinander, dann wie früher ohne sie
      boolean paarig = datei.chars().filter(zeichen -> zeichen == '"').count() % 2 == 0;
      Umsatzdatei umsatzdatei = new Umsatzdatei(StringCharUtils.data2matrixArray(paarig ? datei : datei.replace("\"", ""), '"', ';'));
      return umsatzdatei.umsaetze.isEmpty() ? new String[0][] : umsatzdatei.ordne(BigDecimal.valueOf(kontostand));
   }

   private String[][] ordne(BigDecimal kontostand) throws Exception {
      List<BigDecimal> betraege = betraege(kontostand);
      int valuta = spalte(name -> enthaelt(name, "valuta", "wertstellung", "value"), Umsatzdatei::istDatum, 1);
      int iban = spalte(name -> name.contains("iban") && !enthaelt(name, "eigene", "own"), wert -> true, KEINE);
      if (iban == KEINE) {
         iban = spalte(name -> true, Umsatzdatei::istIban, KEINE);
      }
      int ibanSpalte = iban;
      int name = spalte(
         titel -> enthaelt(titel, "name", "auftraggeber", "empfänger", "gegenpartei", "counterparty", "partner") && !titel.contains("iban"), wert -> true, 2
      );
      int zweck = spalte(titel -> enthaelt(titel, "zweck", "purpose", "referen", "beschreibung", "description", "remittance"), wert -> true, 4);

      String[][] ergebnis = new String[zeilen.length][];
      int nummer = 0;
      int ohneBetrag = 0;
      for (int i = 0; i < zeilen.length; i++) {
         if (!istUmsatz(zeilen[i])) {
            continue;
         }
         BigDecimal betrag = betraege.get(nummer++);
         if (betrag == null) {
            ohneBetrag++;
            continue;
         }
         String buchung = zeilen[i][0].trim().substring(0, 10);
         String wertstellung = wert(zeilen[i], valuta);
         ergebnis[i] = new String[]{
            buchung,
            istDatum(wertstellung) ? wertstellung.substring(0, 10) : buchung,
            wert(zeilen[i], name),
            wert(zeilen[i], ibanSpalte).replace(" ", ""),
            wert(zeilen[i], zweck),
            betrag.setScale(2, RoundingMode.HALF_UP).toPlainString()
         };
      }
      if (ohneBetrag > 0) {
         Logger.warn("[WebSync:WeltSparen] " + ohneBetrag + " von " + umsaetze.size() + " Zeilen der Umsatzdatei ohne Betrag ausgelassen: " + aufbau());
      }
      return ergebnis;
   }

   /** Je Umsatz der Betrag mit Vorzeichen, null ohne Betrag. */
   private List<BigDecimal> betraege(BigDecimal kontostand) throws Exception {
      int betrag = spalte(titel -> enthaelt(titel, "betrag", "amount") && !istSaldo(titel) && istAbgang(titel) == istZugang(titel), Umsatzdatei::istBetrag, KEINE);
      int abgang = spalte(titel -> istAbgang(titel) && !istZugang(titel) && !istSaldo(titel), Umsatzdatei::istBetrag, KEINE);
      int zugang = spalte(titel -> istZugang(titel) && !istAbgang(titel) && !istSaldo(titel), Umsatzdatei::istBetrag, KEINE);
      if (istLeer(betrag) && istLeer(abgang) && istLeer(zugang)) {
         betrag = einzigeBetragsspalte();
      }

      List<BigDecimal> ergebnis = new ArrayList<>();
      for (String[] umsatz : umsaetze) {
         BigDecimal ab = zahl(wert(umsatz, abgang));
         BigDecimal zu = zahl(wert(umsatz, zugang));
         if (betrag != KEINE) {
            ergebnis.add(zahl(wert(umsatz, betrag)));
         } else if (ab == null) {
            ergebnis.add(zu);
         } else {
            ergebnis.add((zu == null ? BigDecimal.ZERO : zu).subtract(ab.abs()));
         }
      }
      return betrag == KEINE ? ergebnis : mitVorzeichen(ergebnis, kontostand);
   }

   /** Nur wenn genau eine Spalte Beträge mit Nachkommastellen enthält, ist sie auch ohne bekannte Überschrift eindeutig. */
   private int einzigeBetragsspalte() throws Exception {
      List<Integer> treffer = new ArrayList<>();
      for (int i = 1; i < spalten(); i++) {
         if (!istSaldo(titel(i)) && passt(i, wert -> istBetrag(wert) && wert.matches(".*[.,]\\d{1,2}\\D*")) && !istLeer(i)) {
            treffer.add(i);
         }
      }
      if (treffer.size() != 1) {
         throw new Exception("In der Umsatzdatei von Raisin ist keine Spalte mit dem Betrag erkennbar (" + aufbau() + "). " + EntwicklerHinweis.TEXT);
      }
      return treffer.get(0);
   }

   /** Stehen alle Beträge ohne Minus da, entscheidet eine Spalte mit Soll/Haben oder der Kontostand, ob das stimmt. */
   private List<BigDecimal> mitVorzeichen(List<BigDecimal> betraege, BigDecimal kontostand) throws Exception {
      if (betraege.stream().anyMatch(betrag -> betrag != null && betrag.signum() < 0)) {
         return betraege;
      }
      for (int i = 1; i < spalten(); i++) {
         int spalte = i;
         if (umsaetze.stream().map(umsatz -> wert(umsatz, spalte).toLowerCase(Locale.GERMAN)).allMatch(wert -> ABGANG.contains(wert) || ZUGANG.contains(wert))) {
            List<BigDecimal> ergebnis = new ArrayList<>();
            for (int n = 0; n < betraege.size(); n++) {
               BigDecimal betrag = betraege.get(n);
               boolean abgang = ABGANG.contains(wert(umsaetze.get(n), spalte).toLowerCase(Locale.GERMAN));
               ergebnis.add(abgang && betrag != null ? betrag.negate() : betrag);
            }
            return ergebnis;
         }
      }
      BigDecimal summe = betraege.stream().map(betrag -> betrag == null ? BigDecimal.ZERO : betrag).reduce(BigDecimal.ZERO, BigDecimal::add);
      if (summe.compareTo(kontostand) != 0) {
         throw new Exception(
            "In der Umsatzdatei von Raisin ist nicht erkennbar, welche Beträge Abgänge sind (" + aufbau() + "). " + EntwicklerHinweis.TEXT
         );
      }
      return betraege;
   }

   /** Erste Spalte mit passender Überschrift und passenden Inhalten (leere Felder zählen nicht), sonst der Ersatz. */
   private int spalte(Predicate<String> ueberschrift, Predicate<String> inhalt, int ersatz) {
      int leer = KEINE;
      for (int i = 1; i < spalten(); i++) {
         if (ueberschrift.test(titel(i)) && passt(i, inhalt)) {
            if (!istLeer(i)) {
               return i;
            }
            leer = leer == KEINE ? i : leer;
         }
      }
      return leer == KEINE || ersatz == KEINE ? ersatz : leer;
   }

   private boolean istLeer(int spalte) {
      return umsaetze.stream().allMatch(umsatz -> wert(umsatz, spalte).isEmpty());
   }

   private boolean passt(int spalte, Predicate<String> inhalt) {
      return umsaetze.stream().map(umsatz -> wert(umsatz, spalte)).filter(wert -> !wert.isEmpty()).allMatch(inhalt);
   }

   private int spalten() {
      return umsaetze.stream().mapToInt(umsatz -> umsatz.length).max().orElse(0);
   }

   private String titel(int spalte) {
      return wert(kopf, spalte).toLowerCase(Locale.GERMAN);
   }

   /** Überschriften mit der Art der Inhalte, z. B. „Valuta: Datum; Betrag: Betrag/leer“. */
   String aufbau() {
      StringJoiner text = new StringJoiner("; ");
      for (int i = 0; i < spalten(); i++) {
         Set<String> arten = new TreeSet<>();
         for (String[] umsatz : umsaetze) {
            arten.add(art(wert(umsatz, i)));
         }
         String titel = wert(kopf, i).replaceAll("\\d", "#");
         text.add((titel.isEmpty() ? "ohne Überschrift" : titel) + ": " + String.join("/", arten));
      }
      return text.toString();
   }

   private static String art(String wert) {
      if (wert.isEmpty()) {
         return "leer";
      } else if (istDatum(wert)) {
         return "Datum";
      } else if (istBetrag(wert)) {
         return "Betrag";
      }
      return istIban(wert) ? "IBAN" : "Text";
   }

   /** Die letzte Zeile vor dem ersten Umsatz, wenn sie gleich viele Spalten hat; sonst leer. */
   private static String[] kopfzeile(String[][] zeilen) {
      String[] vorige = new String[0];
      for (String[] zeile : zeilen) {
         if (istUmsatz(zeile)) {
            return vorige.length == zeile.length ? vorige : new String[0];
         }
         if (zeile.length > 1) {
            vorige = zeile;
         }
      }
      return new String[0];
   }

   private static boolean istUmsatz(String[] zeile) {
      return zeile.length > 1 && istDatum(wert(zeile, 0));
   }

   private static String wert(String[] zeile, int spalte) {
      return spalte < 0 || spalte >= zeile.length || zeile[spalte] == null ? "" : zeile[spalte].replace("\ufeff", "").replace('\u00a0', ' ').trim();
   }

   private static BigDecimal zahl(String wert) throws Exception {
      return wert.isEmpty() ? null : new BigDecimal(StringCharUtils.parseAndFormatAmount(wert.replace('\u2212', '-').replace("+", "")));
   }

   private static boolean istDatum(String wert) {
      return wert.matches("\\d{4}-\\d{2}-\\d{2}([T ].*)?");
   }

   private static boolean istBetrag(String wert) {
      return wert.matches("[+\u2212-]?\\s?\\d[\\d.,]*\\s?-?\\s?(€|EUR)?");
   }

   private static boolean istIban(String wert) {
      return wert.replace(" ", "").matches("[A-Z]{2}\\d{2}[A-Z0-9]{11,30}");
   }

   private static boolean istSaldo(String titel) {
      return enthaelt(titel, "saldo", "balance", "guthaben", "kontostand");
   }

   private static boolean istAbgang(String titel) {
      return enthaelt(titel, "soll", "debit", "belastung", "lastschrift", "abbuchung", "ausgang", "auszahlung");
   }

   private static boolean istZugang(String titel) {
      return enthaelt(titel, "haben", "credit", "gutschrift", "eingang", "einzahlung");
   }

   private static boolean enthaelt(String titel, String... woerter) {
      return Arrays.stream(woerter).anyMatch(titel::contains);
   }
}
