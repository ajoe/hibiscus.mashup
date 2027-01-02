/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest Kartenabrechnungen (PDF) und beschreibt ihren Aufbau ohne persönliche Daten. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.MonthDay;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * Kartenabrechnungen aus der Postbox (Issue #21). Kann der Abruf eine nicht lesen, steht ihr Aufbau im Log und damit im
 * Diagnose-Bericht. So lässt sich das Lesen anpassen, ohne dass jemand seine Abrechnung herausgeben muss.
 */
final class Kartenabrechnung {
   private static final int MAX_ZEICHEN = 6000;
   private static final Pattern BETRAG = Pattern.compile("(?<![\\d.,])\\d[\\d.]*,\\d{2}(?!\\d)");
   private static final Pattern LANGE_ZIFFERNFOLGE = Pattern.compile("\\d{5,}");
   private static final Pattern WORT = Pattern.compile("\\p{L}[\\p{L}\\p{M}]*");
   private static final Pattern WORTFOLGE = Pattern.compile("X[X .,/*'?\\-]*X");
   private static final Pattern UNBEKANNTES_ZEICHEN = Pattern.compile("[^\\p{L}\\p{M}\\p{N} .,;:/()+*#%€'\\-]");
   /** Nur diese Wörter bleiben lesbar: Überschriften und Kennzeichen, die auf jeder Abrechnung stehen können. */
   private static final Set<String> UEBERSCHRIFTEN = Set.of(
      "abrechnung", "abrechnungsdatum", "abrechnungszeitraum", "aktueller", "alter", "am", "auslandseinsatzentgelt", "bargeld", "beleg", "belegdatum",
      "beschreibung", "betrag", "betreff", "bis", "buchung", "buchungsdatum", "buchungstag", "buchungstext", "datum", "der", "des", "einreicher", "eur", "euro",
      "fälligkeit", "finanzierungsgebühr", "fremdwährung", "gebühr", "gesamt", "gesamtbetrag", "gesamtsaldo", "guthaben", "gutschrift", "h", "haben", "ihr",
      "ihre", "im", "in", "karte", "kartenabrechnung", "karteninhaber", "kartennummer", "kartenumsätze", "kontostand", "kreditkarte", "kreditkartenabrechnung",
      "kreditrahmen", "kurs", "lastschrift", "letzte", "letzten", "letzter", "mastercard", "mindestbetrag", "neuer", "nr", "ort", "rechnung", "rechnungsbetrag",
      "rechnungsdatum", "rechnungsnummer", "s", "saldo", "saldovortrag", "saldoübertrag", "seite", "soll", "sollzinsen", "summe", "tag", "transaktion",
      "transaktionen", "transaktionsdatum", "umrechnungskurs", "umsatz", "umsatzübersicht", "umsätze", "ursprungsbetrag", "valuta", "verfügbar", "verfügbarer",
      "verwendungszweck", "visa", "vom", "von", "vorheriger", "vortrag", "wechselkurs", "wert", "wertstellung", "währung", "zahlung", "zahlungen",
      "zahlungseingang", "zeitraum", "zins", "zinsen", "zwischensumme", "übertrag"
   );

   private static final String GELD = "(\\d[\\d.]*,\\d{2})(?: ?([HS]))?";
   /** Umsatzdatum (TTMM), Text, Buchungsdatum (TTMM), Betrag in Euro; „H“ steht bei Gutschriften. */
   private static final Pattern UMSATZ = Pattern.compile("(\\d{4}) (.+) (\\d{4}) " + GELD);
   private static final Pattern FREMDWAEHRUNG = Pattern.compile("(.+) ([A-Z]{3}) (\\d[\\d.]*,\\d{2}) (?:\\d+,\\d+ ?% ?)?(\\d+[.,]\\d+)");
   /** Letzte Spalte einer Zeile, deren Umsatz schon in Hibiscus steht. */
   static final String GESPEICHERT = ";gespeichert";
   private static final Pattern OHNE_DATUM = Pattern.compile("(\\D+) " + GELD);
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   /** So viele Tage darf ein Umsatz nach dem Datum der Abrechnung liegen, sonst gehört er ins Vorjahr. */
   private static final long TAGE_NACH_ABRECHNUNG = 31L;

   private Kartenabrechnung() {
   }

   /** Ein Umsatz der Abrechnung; Käufe sind negativ. Fremdbetrag, Währung und Kurs sind bei Umsätzen in Euro leer. */
   record Umsatz(LocalDate datum, LocalDate valuta, BigDecimal betrag, String zweck, String fremdbetrag, String waehrung, String kurs, String art) {
      /** Zeile für {@code WebPull}, Spalten wie bei den Umsätzen der Kartenseite. */
      String alsZeile(boolean gespeichert) {
         return String.join(
            ";", datum.format(DATUM), valuta.format(DATUM), betrag.toPlainString().replace('.', ','), "", zweck.replace(';', ',').replace("\"", ""), fremdbetrag,
            waehrung, kurs, art
         ) + (gespeichert ? GESPEICHERT : "") + "\n";
      }

      /** Text und genaue Lage der beiden Daten können abweichen, deshalb zählen Betrag und Zeitraum vom Umsatz bis zur Buchung. */
      private boolean gleicht(BekannterUmsatz bekannt) {
         return betrag.compareTo(bekannt.betrag()) == 0 && (liegtDazwischen(bekannt.datum()) || liegtDazwischen(bekannt.valuta()));
      }

      private boolean liegtDazwischen(LocalDate tag) {
         LocalDate anfang = valuta.isBefore(datum) ? valuta : datum;
         LocalDate ende = valuta.isBefore(datum) ? datum : valuta;
         return !tag.isBefore(anfang) && !tag.isAfter(ende);
      }
   }

   /**
    * Liest die Umsätze zwischen „SALDOVORTRAG“ und „NEUER SALDO IN EURO“.
    *
    * @param rechnungsdatum Datum aus der Postbox; die Umsätze nennen nur Tag und Monat
    * @throws IllegalStateException wenn die Umsätze nicht genau vom alten zum neuen Saldo führen; der Text enthält keine persönlichen Daten
    */
   static List<Umsatz> lies(PDDocument pdf, LocalDate rechnungsdatum) throws IOException {
      return lies(text(pdf), rechnungsdatum);
   }

   static List<Umsatz> lies(String text, LocalDate rechnungsdatum) {
      List<Umsatz> umsaetze = new ArrayList<>();
      BigDecimal summe = null;
      for (String zeile : text.lines().map(z -> z.replaceAll("[\\s\u00a0]+", " ").trim()).toList()) {
         Matcher ohneDatum = OHNE_DATUM.matcher(zeile);
         String titel = ohneDatum.matches() ? ohneDatum.group(1).replace(" ", "").toUpperCase(Locale.GERMAN) : "";
         if (summe == null) {
            summe = "SALDOVORTRAG".equals(titel) ? betrag(ohneDatum.group(2), ohneDatum.group(3)) : null;
            continue;
         }
         if ("NEUERSALDOINEURO".equals(titel)) {
            if (summe.compareTo(betrag(ohneDatum.group(2), ohneDatum.group(3))) != 0) {
               throw new IllegalStateException("die " + umsaetze.size() + " gelesenen Umsätze ergeben nicht den neuen Saldo");
            }
            return umsaetze;
         }

         Matcher umsatz = UMSATZ.matcher(zeile);
         Umsatz gelesen = null;
         if (umsatz.matches()) {
            gelesen = umsatz(umsatz, rechnungsdatum);
         } else if ("FINANZIERUNGSGEBÜHR".equals(titel)) {
            BigDecimal zinsen = betrag(ohneDatum.group(2), ohneDatum.group(3));
            gelesen = new Umsatz(rechnungsdatum, rechnungsdatum, zinsen, "Finanzierungsgebühr", "", "EUR", "", "Zinsen/Finanzierungsgebühr");
         }
         if (gelesen != null) {
            umsaetze.add(gelesen);
            summe = summe.add(gelesen.betrag());
         }
      }
      throw new IllegalStateException(summe == null ? "SALDOVORTRAG nicht gefunden" : "NEUER SALDO IN EURO nicht gefunden");
   }

   private static Umsatz umsatz(Matcher zeile, LocalDate rechnungsdatum) {
      BigDecimal betrag = betrag(zeile.group(4), zeile.group(5));
      LocalDate valuta = tag(zeile.group(1), rechnungsdatum);
      LocalDate datum = tag(zeile.group(3), rechnungsdatum);
      Matcher fremd = FREMDWAEHRUNG.matcher(zeile.group(2));
      if (fremd.matches()) {
         return new Umsatz(datum, valuta, betrag, fremd.group(1), fremd.group(3), fremd.group(2), fremd.group(4), "Kauf Fremdwährung");
      }
      String art = betrag.signum() < 0 ? "Kauf EURO" : "Gutschrift/Einzahlung/Zahlung Lastschrift";
      return new Umsatz(datum, valuta, betrag, zeile.group(2), "", "EUR", "", art);
   }

   private static BigDecimal betrag(String text, String kennzeichen) {
      BigDecimal betrag = new BigDecimal(text.replace(".", "").replace(',', '.'));
      return "H".equals(kennzeichen) ? betrag : betrag.negate();
   }

   private static LocalDate tag(String tagMonat, LocalDate rechnungsdatum) {
      try {
         MonthDay tag = MonthDay.of(Integer.parseInt(tagMonat.substring(2)), Integer.parseInt(tagMonat.substring(0, 2)));
         LocalDate imJahr = tag.atYear(rechnungsdatum.getYear());
         return imJahr.isAfter(rechnungsdatum.plusDays(TAGE_NACH_ABRECHNUNG)) ? tag.atYear(rechnungsdatum.getYear() - 1) : imJahr;
      } catch (DateTimeException keinDatum) {
         throw new IllegalStateException("Datum eines Umsatzes nicht lesbar", keinDatum);
      }
   }

   /** Umsätze der Abrechnung, die nicht auch auf der Kartenseite stehen. Jeder zählt nur einmal, zwei gleiche Käufe an einem Tag bleiben also zwei. */
   static List<Umsatz> ohneKartenseite(List<Umsatz> umsaetze, List<BekannterUmsatz> kartenseite) {
      List<BekannterUmsatz> uebrig = new ArrayList<>(kartenseite);
      return umsaetze.stream().filter(umsatz -> !entferneErsten(uebrig.iterator(), umsatz::gleicht)).toList();
   }

   /**
    * Sucht einen Umsatz der Kartenseite unter den gespeicherten und nimmt ihn dort heraus, damit er kein zweites Mal zählt. Der Text
    * zählt nicht: Er kann anders lauten, wenn der gespeicherte Umsatz aus einer Abrechnung stammt oder die Bank ihn geändert hat.
    */
   static boolean istGespeichert(BekannterUmsatz neu, List<BekannterUmsatz> gespeichert) {
      return entferneErsten(gespeichert.iterator(), alt -> alt.betrag().compareTo(neu.betrag()) == 0
         && (alt.datum().equals(neu.datum()) || alt.valuta().equals(neu.datum())));
   }

   private static boolean entferneErsten(Iterator<BekannterUmsatz> bekannt, Predicate<BekannterUmsatz> gesucht) {
      while (bekannt.hasNext()) {
         if (gesucht.test(bekannt.next())) {
            bekannt.remove();
            return true;
         }
      }
      return false;
   }

   /**
    * Zeilen für {@code WebPull}. Die Abrechnung beginnt mit dem ältesten Umsatz, die Kartenseite und {@code DataWorker} mit dem neuesten.
    * Schon gespeicherte bleiben mit Kennzeichen erhalten, sonst fehlten ihre Beträge in den Zwischensalden der älteren.
    */
   static List<String> alsZeilen(List<Umsatz> umsaetze, List<BekannterUmsatz> gespeichert) {
      List<Umsatz> neuesteZuerst = new ArrayList<>(umsaetze);
      Collections.reverse(neuesteZuerst);
      return neuesteZuerst.stream().map(umsatz -> umsatz.alsZeile(entferneErsten(gespeichert.iterator(), umsatz::gleicht))).toList();
   }

   /** Ein Zeilenmuster und wie oft es unmittelbar hintereinander vorkommt. */
   private record Muster(String zeile, int anzahl) {
      @Override
      public String toString() {
         return anzahl > 1 ? "(" + anzahl + "x) " + zeile : zeile;
      }
   }

   /** Zeilen der PDF von oben nach unten: Ziffern als #, Beträge als #,##, alle Wörter außer den Überschriften als X. */
   static String aufbau(PDDocument pdf) {
      try {
         String text = text(pdf);
         return pdf.getNumberOfPages() + " Seiten: " + (text.isBlank() ? "kein Text enthalten" : aufbau(text));
      } catch (IOException nichtLesbar) {
         return "nicht lesbar (" + nichtLesbar.getClass().getSimpleName() + ")";
      }
   }

   private static String text(PDDocument pdf) throws IOException {
      PDFTextStripper leser = new PDFTextStripper();
      leser.setSortByPosition(true);
      return leser.getText(pdf);
   }

   static String aufbau(String text) {
      List<Muster> muster = new ArrayList<>();
      for (String zeile : text.lines().map(Kartenabrechnung::anonym).filter(zeile -> !zeile.isEmpty()).toList()) {
         int letztes = muster.size() - 1;
         if (letztes >= 0 && muster.get(letztes).zeile().equals(zeile)) {
            muster.set(letztes, new Muster(zeile, muster.get(letztes).anzahl() + 1));
         } else {
            muster.add(new Muster(zeile, 1));
         }
      }
      String ergebnis = String.join(" | ", muster.stream().map(Muster::toString).toList());
      return ergebnis.length() > MAX_ZEICHEN ? ergebnis.substring(0, MAX_ZEICHEN) + " …" : ergebnis;
   }

   private static String anonym(String zeile) {
      String ohneSonderzeichen = UNBEKANNTES_ZEICHEN.matcher(zeile.replaceAll("\\s", " ")).replaceAll("?");
      String ohneWoerter = WORT.matcher(ohneSonderzeichen).replaceAll(
         wort -> UEBERSCHRIFTEN.contains(wort.group().toLowerCase(Locale.GERMAN)) ? Matcher.quoteReplacement(wort.group()) : "X"
      );
      String ohneBetraege = BETRAG.matcher(WORTFOLGE.matcher(ohneWoerter).replaceAll("X")).replaceAll("#,##");
      return LANGE_ZIFFERNFOLGE.matcher(ohneBetraege).replaceAll("#####").replaceAll("\\p{N}", "#").replaceAll(" +", " ").trim();
   }

   /** Schließt und löscht eine nicht zu Ende gelesene Abrechnung; der Abruf der nächsten Karte hielte sie sonst für seine. */
   static void raeumeAuf(PDDocument pdf, File datei) {
      try {
         if (pdf != null) {
            pdf.close();
         }
         if (datei != null) {
            Files.deleteIfExists(datei.toPath());
         }
      } catch (IOException nichtGeloescht) {
         Logger.warn("[WebSync:Santander] Kartenabrechnung im Download-Ordner ließ sich nicht löschen (" + nichtGeloescht.getClass().getSimpleName() + ")");
      }
   }
}
