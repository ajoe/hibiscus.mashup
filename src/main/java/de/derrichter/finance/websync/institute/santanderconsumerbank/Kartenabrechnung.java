/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Beschreibt den Aufbau einer Kartenabrechnung (PDF) ohne persönliche Daten. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import de.willuhn.logging.Logger;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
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

   private Kartenabrechnung() {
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
         PDFTextStripper leser = new PDFTextStripper();
         leser.setSortByPosition(true);
         String text = leser.getText(pdf);
         return pdf.getNumberOfPages() + " Seiten: " + (text.isBlank() ? "kein Text enthalten" : aufbau(text));
      } catch (IOException nichtLesbar) {
         return "nicht lesbar (" + nichtLesbar.getClass().getSimpleName() + ")";
      }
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
