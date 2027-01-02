/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest Datum und Umsätze aus dem Text einer PDF-Rechnung der Advanzia-Kreditkarten. Nutzung, Veränderung
 * und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

/**
 * PDF-Rechnung der Advanzia-Kreditkarten (Fork 1.0.19). Erwartet den Text von PDFBox mit „;“ zwischen den Spalten; die
 * Umsatztabelle ist seit Jahren gleich aufgebaut ({@code Datum;Beschreibung;[Ort;]Betrag EUR}), nur die Kopfzeile wechselt.
 */
final class RechnungsPdf {
   private static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   private static final Pattern RECHNUNG_VOM = Pattern.compile("Rechnung vom (\\d{2}\\.\\d{2}\\.\\d{4})");
   private static final Pattern ZEILENDATUM = Pattern.compile("\\d{2}\\.\\d{2}\\.\\d{4}");
   private static final Pattern BETRAG = Pattern.compile("-?\\d{1,3}(?:\\.\\d{3})*,\\d{2}");
   /** Gierig, damit bei „NAME - EU1 - USD 0,90 (KURS 1,0588)“ nur der letzte Teil als Fremdwährung gilt. */
   private static final Pattern FREMDWAEHRUNG = Pattern.compile("^(.*) - ([A-Z]{3}) (\\d[\\d.]*(?:,\\d+)?) \\(KURS (\\d+(?:,\\d+)?)\\)$");

   private RechnungsPdf() {
   }

   /** {@code saldoStimmt} ist nur dann falsch, wenn beide Salden lesbar sind und alter Saldo und Umsätze nicht den neuen ergeben. */
   record Rechnung(LocalDate datum, List<Umsatz> umsaetze, boolean saldoStimmt) {
   }

   static String text(byte[] pdf) throws IOException {
      try (PDDocument dokument = Loader.loadPDF(pdf)) {
         PDFTextStripper stripper = new PDFTextStripper();
         stripper.setWordSeparator(";");
         stripper.setSortByPosition(true);
         return stripper.getText(dokument);
      }
   }

   static Rechnung lies(String text) throws Exception {
      Matcher vom = RECHNUNG_VOM.matcher(text.replace(';', ' '));
      if (!vom.find()) {
         throw new Exception("In der PDF-Rechnung wurde kein Rechnungsdatum gefunden");
      }
      LocalDate datum = LocalDate.parse(vom.group(1), DATUM);
      String[] zeilen = text.split("\\R");
      int start = 0;
      while (start < zeilen.length && !zeilen[start].startsWith("Datum;Beschreibung")) {
         start++;
      }
      if (start == zeilen.length) {
         throw new Exception("In der PDF-Rechnung vom " + vom.group(1) + " wurde keine Umsatztabelle gefunden");
      }

      List<Umsatz> umsaetze = new ArrayList<>();
      double alterSaldo = Double.NaN;
      double neuerSaldo = Double.NaN;
      double summe = 0.0;
      for (int i = start + 1; i < zeilen.length && !zeilen[i].startsWith("Kreditlimit"); i++) {
         String[] spalten = zeilen[i].trim().split(";");
         if (zeilen[i].contains("ALTER SALDO;")) {
            alterSaldo = saldo(spalten);
         } else if (zeilen[i].contains("NEUER SALDO;")) {
            neuerSaldo = saldo(spalten);
         }
         if (spalten.length < 3 || !ZEILENDATUM.matcher(spalten[0]).matches() || spalten[1].endsWith(" SALDO")) {
            continue;
         }
         String betrag = spalten[spalten.length - 1];
         if (!BETRAG.matcher(betrag).matches()) {
            throw new Exception("Der Betrag '" + betrag + "' in der PDF-Rechnung vom " + vom.group(1) + " ist nicht lesbar");
         }
         // Die Rechnung zeigt Belastungen positiv, Gutschriften negativ
         double wert = -zahl(betrag);
         summe -= wert;
         String ort = String.join(" ", Arrays.copyOfRange(spalten, 2, spalten.length - 1));
         umsaetze.add(umsatz(LocalDate.parse(spalten[0], DATUM), wert, spalten[1], ort));
      }
      // Mit NaN (Saldo nicht gefunden) ist der Vergleich falsch und die Rechnung gilt als stimmig
      return new Rechnung(datum, umsaetze, !(Math.abs(alterSaldo + summe - neuerSaldo) > 0.005));
   }

   private static double saldo(String[] spalten) {
      String betrag = spalten[spalten.length - 1];
      return BETRAG.matcher(betrag).matches() ? zahl(betrag) : Double.NaN;
   }

   private static double zahl(String betrag) {
      return Double.parseDouble(betrag.replace(".", "").replace(',', '.'));
   }

   private static Umsatz umsatz(LocalDate datum, double betrag, String beschreibung, String ort) {
      String haendler = beschreibung;
      List<String> kommentar = new ArrayList<>();
      Matcher fremd = FREMDWAEHRUNG.matcher(beschreibung);
      if (fremd.matches()) {
         haendler = fremd.group(1);
         kommentar.add("Betrag Fremdwährung: " + (betrag < 0 ? "-" : "") + fremd.group(3) + " " + fremd.group(2));
         kommentar.add("Wechselkurs: " + fremd.group(4));
      }
      if (!ort.isBlank()) {
         kommentar.add("Ort: " + ort);
      }
      return new Umsatz(datum, betrag, haendler, String.join("\n", kommentar));
   }
}
