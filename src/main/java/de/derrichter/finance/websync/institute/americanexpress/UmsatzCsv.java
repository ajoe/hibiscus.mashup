/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Liest die CSV-Datei, die American Express zum Herunterladen anbietet. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.americanexpress;

import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;
import com.opencsv.RFC4180Parser;
import com.opencsv.exceptions.CsvException;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.io.IOException;
import java.io.StringReader;
import java.math.BigDecimal;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.regex.Pattern;

/**
 * Amex bietet die Datei mit und ohne „alle Details“ an, und die Spalten haben sich schon geändert. Gelesen wird deshalb nach den
 * Überschriften. Ist eine Zeile nicht lesbar, wird nichts übernommen; die Meldungen enthalten keine Inhalte der Datei.
 */
public final class UmsatzCsv {
   private static final String DATUM = "datum";
   private static final String BESCHREIBUNG = "beschreibung";
   private static final String BETRAG = "betrag";
   private static final String KARTE = "konto #";
   private static final String HAENDLER = "erscheint auf ihrer abrechnung als";
   private static final String REFERENZ = "betreff";

   private static final DateTimeFormatter TAG = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT);
   private static final Pattern DEUTSCHER_BETRAG = Pattern.compile("-?(?:\\d{1,3}(?:\\.\\d{3})+|\\d+)(?:,\\d{1,2})?");
   /** Eine Kartennummer hat 15 Ziffern; die Datei nennt nur die letzten fünf. */
   private static final int KARTE_LAENGE = 15;
   private static final int ENDZIFFERN = 5;
   /** Vor den Umsätzen stehen in der Tabelle für {@code DataWorker} zwölf Kopfzeilen. */
   private static final int KOPFZEILEN = 12;
   private static final int SPALTE_ZEILENNUMMER = 18;
   private static final int SPALTE_GESPEICHERT = 19;

   /** @param karte Endziffern der Karte, leer ohne diese Spalte */
   public record Zeile(String karte, Umsatztabelle.Buchung buchung) {
   }

   /** Ein Umsatz, der schon in Hibiscus steht. */
   public record Gespeichert(LocalDate datum, LocalDate valuta, BigDecimal betrag, String nummer) {
   }

   private UmsatzCsv() {
   }

   public static List<Zeile> lies(Path datei) throws IOException {
      byte[] inhalt = Files.readAllBytes(datei);
      try {
         return lies(StandardCharsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(inhalt)).toString());
      } catch (CharacterCodingException keinUtf8) { // NOPMD - z. B. nach dem Speichern mit Excel
         return lies(new String(inhalt, Charset.forName("windows-1252")));
      }
   }

   static List<Zeile> lies(String text) throws IOException {
      List<String[]> tabelle;
      // Anders als der Standard-Leser von opencsv behandelt dieser „\“ in Adressen als normales Zeichen
      try (CSVReader leser = new CSVReaderBuilder(new StringReader(text.replace("\uFEFF", ""))).withCSVParser(new RFC4180Parser()).build()) {
         tabelle = leser.readAll();
      } catch (CsvException | IOException keineTabelle) {
         throw new IllegalArgumentException("Die Datei ist keine vollständige CSV-Datei", keineTabelle);
      }

      List<String> spalten = tabelle.isEmpty() ? List.of() : Arrays.stream(tabelle.get(0)).map(titel -> titel.trim().toLowerCase(Locale.GERMAN)).toList();
      if (!spalten.containsAll(List.of(DATUM, BESCHREIBUNG, BETRAG))) {
         throw new IllegalArgumentException(
            "Das ist keine Umsatzdatei von American Express: Die Spalten „Datum“, „Beschreibung“ und „Betrag“ fehlen. Bitte auf der deutschen Seite als CSV herunterladen"
         );
      }
      List<Zeile> zeilen = new ArrayList<>();
      for (int i = 1; i < tabelle.size(); i++) {
         String[] felder = tabelle.get(i);
         if (Arrays.stream(felder).allMatch(String::isBlank)) {
            continue;
         }
         if (felder.length != spalten.size()) {
            throw new IllegalArgumentException("Umsatz " + i + " der Datei hat " + felder.length + " statt " + spalten.size() + " Spalten");
         }
         try {
            zeilen.add(zeile(spalten, felder));
         } catch (DateTimeException | IllegalArgumentException nichtLesbar) {
            throw new IllegalArgumentException("Umsatz " + i + " der Datei: Datum oder Betrag ist nicht lesbar", nichtLesbar);
         }
      }
      return zeilen;
   }

   private static Zeile zeile(List<String> spalten, String[] felder) {
      LocalDate tag = LocalDate.parse(feld(spalten, felder, DATUM).replace('/', '.'), TAG);
      BigDecimal betrag = betrag(feld(spalten, felder, BETRAG)).negate(); // Amex zeigt Ausgaben ohne Minus
      boolean ausgabe = betrag.signum() < 0;
      return new Zeile(
         endeDer(ziffern(feld(spalten, felder, KARTE))),
         new Umsatztabelle.Buchung(
            tag, tag, betrag, ausgabe ? "Abrechnung" : "Zahlung / Überweisung", feld(spalten, felder, BESCHREIBUNG), "",
            ausgabe ? feld(spalten, felder, HAENDLER) : "", feld(spalten, felder, REFERENZ).replace("'", "")
         )
      );
   }

   private static String feld(List<String> spalten, String[] felder, String titel) {
      int spalte = spalten.indexOf(titel);
      return spalte < 0 ? "" : Umsatztabelle.text(felder[spalte]);
   }

   /** @throws IllegalArgumentException wenn das kein Betrag in deutscher Schreibweise ist */
   public static BigDecimal betrag(String text) {
      String sauber = text.replaceAll("[\\s\u00a0€]|EUR", "").replace('\u2212', '-');
      if (!DEUTSCHER_BETRAG.matcher(sauber).matches()) {
         throw new IllegalArgumentException("Kein Betrag wie 1.234,56");
      }
      return new BigDecimal(sauber.replace(".", "").replace(',', '.')).setScale(2);
   }

   /** @return die Endziffern der Karte aus dem Unterkonto, leer, wenn dort keine ganze Kartennummer steht */
   public static String endziffern(String unterkonto) {
      String nummer = ziffern(unterkonto == null ? "" : unterkonto);
      return nummer.length() < KARTE_LAENGE ? "" : endeDer(nummer.substring(0, KARTE_LAENGE)); // dahinter kann „-1“ stehen
   }

   private static String ziffern(String text) {
      return text.replaceAll("\\D", "");
   }

   private static String endeDer(String nummer) {
      return nummer.substring(Math.max(0, nummer.length() - ENDZIFFERN));
   }

   /**
    * Die Datei einer Hauptkarte enthält auch die Umsätze der Partnerkarten. Sie gehören dazu, außer die Partnerkarte hat ein eigenes
    * Konto in Hibiscus.
    *
    * @param eigeneKonten Endziffern der anderen Amex-Karten in Hibiscus
    * @throws IllegalArgumentException wenn die Datei zu einer anderen Karte gehört
    */
   public static List<Umsatztabelle.Buchung> fuerKarte(List<Zeile> zeilen, String karte, Set<String> eigeneKonten) {
      Set<String> karten = new HashSet<>(zeilen.stream().map(Zeile::karte).filter(nummer -> !nummer.isEmpty()).toList());
      if (!karten.isEmpty() && !karten.contains(karte)) {
         throw new IllegalArgumentException("Die Datei enthält keinen Umsatz der Karte dieses Kontos. Bitte Karte und Zeitraum prüfen");
      }
      return zeilen.stream().filter(zeile -> zeile.karte().equals(karte) || !eigeneKonten.contains(zeile.karte())).map(Zeile::buchung).toList();
   }

   /**
    * @param offen der offene Betrag, wie Amex ihn zeigt; {@code null}, wenn der Kontostand aus dem bisherigen und den neuen Umsätzen folgen soll
    * @return Kopf und Umsätze für {@code DataWorker}; schon gespeicherte sind markiert
    */
   public static ArrayList<Object> auszug(
      String kartennummer, BigDecimal offen, BigDecimal bisher, List<Umsatztabelle.Buchung> umsaetze, List<Gespeichert> gespeichert
   ) throws Exception {
      LocalDate von = umsaetze.stream().map(Umsatztabelle.Buchung::datum).min(Comparator.naturalOrder()).orElseGet(LocalDate::now);
      LocalDate bis = umsaetze.stream().map(Umsatztabelle.Buchung::datum).max(Comparator.naturalOrder()).orElse(von);
      List<Umsatztabelle.Buchung> buchungen = Umsatztabelle.zeitraum(umsaetze, von, bis);
      boolean[] bekannt = bekannte(buchungen, gespeichert);
      BigDecimal kontostand = offen == null ? bisher.add(neueSumme(buchungen, bekannt, gespeichert)) : offen.negate();

      ArrayList<Object> auszug = Umsatztabelle.auszug(
         InstitutOptions.SHORT_NAME, kartennummer, kontostand, BigDecimal.ZERO, von.format(Umsatztabelle.DATUM), bis.format(Umsatztabelle.DATUM), buchungen
      );
      setze(auszug.get(5), 1, Double.NaN); // Die Datei nennt keinen verfügbaren Betrag
      for (Object zeile : auszug.subList(KOPFZEILEN, auszug.size())) {
         setze(zeile, SPALTE_GESPEICHERT, bekannt[(Integer)((List<?>)zeile).get(SPALTE_ZEILENNUMMER) - 1]);
      }
      return auszug;
   }

   @SuppressWarnings("unchecked") // jede Zeile der Tabelle ist eine ArrayList<Object>
   private static void setze(Object zeile, int spalte, Object wert) {
      ((List<Object>)zeile).set(spalte, wert);
   }

   /**
    * Zuerst zählt die Referenz von Amex. Umsätze aus dem früheren Browserabruf oder einem anderen Add-on haben keine oder eine andere, dort
    * zählen Betrag und Tag. Jeder gespeicherte Umsatz passt nur einmal, zwei gleiche Käufe an einem Tag bleiben also zwei.
    */
   static boolean[] bekannte(List<Umsatztabelle.Buchung> buchungen, List<Gespeichert> gespeichert) {
      boolean[] bekannt = new boolean[buchungen.size()];
      List<Gespeichert> uebrig = new ArrayList<>(gespeichert);
      markiere(buchungen, uebrig, bekannt, (neu, alt) -> !neu.nummer().isEmpty() && neu.nummer().equals(alt.nummer()));
      markiere(buchungen, uebrig, bekannt, (neu, alt) -> neu.betrag().compareTo(alt.betrag()) == 0
         && (neu.datum().equals(alt.datum()) || neu.datum().equals(alt.valuta())));
      return bekannt;
   }

   private static void markiere(
      List<Umsatztabelle.Buchung> buchungen, List<Gespeichert> uebrig, boolean[] bekannt, BiPredicate<Umsatztabelle.Buchung, Gespeichert> gleich
   ) {
      for (int i = 0; i < bekannt.length; i++) {
         Umsatztabelle.Buchung neu = buchungen.get(i);
         Gespeichert treffer = bekannt[i] ? null : uebrig.stream().filter(alt -> gleich.test(neu, alt)).findFirst().orElse(null);
         if (treffer != null) {
            uebrig.remove(treffer);
            bekannt[i] = true;
         }
      }
   }

   /** Nachgeholte ältere Umsätze ändern den Kontostand nicht, sie stecken schon darin. So rechnet auch {@code DataWorker}. */
   private static BigDecimal neueSumme(List<Umsatztabelle.Buchung> buchungen, boolean[] bekannt, List<Gespeichert> gespeichert) {
      LocalDate letzter = gespeichert.stream().map(Gespeichert::datum).max(Comparator.naturalOrder()).orElse(LocalDate.MIN);
      BigDecimal summe = BigDecimal.ZERO;
      for (int i = 0; i < bekannt.length; i++) {
         if (!bekannt[i] && !buchungen.get(i).datum().isBefore(letzter)) {
            summe = summe.add(buchungen.get(i).betrag());
         }
      }
      return summe;
   }
}
