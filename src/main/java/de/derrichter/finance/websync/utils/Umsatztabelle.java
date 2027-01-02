/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Umsätze im Tabellenformat von StatementWorker. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

/** Gemeinsame Ausgabe für Institute, die ihre Umsätze als JSON liefern. */
public final class Umsatztabelle {
   public static final DateTimeFormatter DATUM = DateTimeFormatter.ofPattern("dd.MM.yyyy");
   /** Länge von „JJJJ-MM-TT“; dahinter steht bei den Banken eine Uhrzeit ohne Zeitzone. */
   private static final int TAG_LAENGE = 10;

   /** @param nummer eindeutige Nummer des Umsatzes bei der Bank; daran erkennt Hibiscus ihn wieder. Leer, wenn die Bank keine nennt */
   public record Buchung(
      LocalDate datum, LocalDate valuta, BigDecimal betrag, String art, String zweck, String gegenkontoIban, String gegenkontoName, String nummer
   ) {
      public Buchung(LocalDate datum, LocalDate valuta, BigDecimal betrag, String art, String zweck, String gegenkontoIban, String gegenkontoName) {
         this(datum, valuta, betrag, art, zweck, gegenkontoIban, gegenkontoName, "");
      }
   }

   private Umsatztabelle() {
   }

   public static BigDecimal summe(List<Buchung> buchungen) {
      return buchungen.stream().map(Buchung::betrag).reduce(BigDecimal.ZERO, BigDecimal::add);
   }

   /** @return der Tag einer Angabe wie {@code 2026-12-29T00:00:00} */
   public static LocalDate tag(String zeitpunkt) {
      return LocalDate.parse(zeitpunkt.length() > TAG_LAENGE ? zeitpunkt.substring(0, TAG_LAENGE) : zeitpunkt);
   }

   /** Verbindet die Angaben zu einem Text; leere und schon enthaltene fallen weg. */
   public static String text(String... teile) {
      StringBuilder text = new StringBuilder();
      for (String teil : teile) {
         String sauber = teil == null ? "" : teil.replaceAll("[\\s\u00a0]+", " ").trim();
         if (!sauber.isEmpty() && !text.toString().contains(sauber)) {
            text.append(text.isEmpty() ? "" : " ").append(sauber);
         }
      }
      return text.toString();
   }

   /** @return die Umsätze des Zeitraums, neueste zuerst; innerhalb eines Tages bleibt die Reihenfolge der Bank */
   public static List<Buchung> zeitraum(List<Buchung> buchungen, LocalDate von, LocalDate bis) {
      List<Buchung> auswahl = new ArrayList<>(buchungen);
      if (!auswahl.isEmpty() && auswahl.get(0).datum().isBefore(auswahl.get(auswahl.size() - 1).datum())) {
         Collections.reverse(auswahl);
      }
      auswahl.sort(Comparator.comparing(Buchung::datum).reversed());
      auswahl.removeIf(buchung -> buchung.datum().isBefore(von) || buchung.datum().isAfter(bis));
      return auswahl;
   }

   /**
    * Manche Banken sagen nicht, ob der Saldo einer Kreditkarte Schulden oder Guthaben meint. Das Vorzeichen folgt deshalb aus dem verfügbaren
    * Betrag: Ist er kleiner als der Kreditrahmen, sind es Schulden.
    */
   public static BigDecimal kartensaldo(BigDecimal saldo, BigDecimal verfuegbar, BigDecimal rahmen, BigDecimal reserviert) {
      BigDecimal ohneReserviertes = verfuegbar.subtract(rahmen);
      BigDecimal mitReserviertem = ohneReserviertes.add(reserviert.abs());
      return Stream.of(mitReserviertem, ohneReserviertes)
         .filter(differenz -> differenz.abs().compareTo(saldo.abs()) == 0)
         .findFirst()
         .orElseGet(() -> ohneReserviertes.signum() == 0 ? saldo : saldo.abs().multiply(BigDecimal.valueOf(ohneReserviertes.signum())));
   }

   /** Kopf und Umsätze so, wie {@code DataWorker} sie erwartet. */
   public static ArrayList<Object> auszug(
      String institut, String kontonummer, BigDecimal saldo, BigDecimal verfuegbar, String von, String bis, List<Buchung> buchungen
   ) throws Exception {
      ArrayList<Object> auszug = new ArrayList<>(
         StatementWorker.createBankArrayListHeader(institut, kontonummer, saldo.doubleValue(), verfuegbar.doubleValue(), 0.0, von, bis, "")
      );
      auszug.addAll(StatementWorker.sortBankArrayList(zeilen(buchungen), false, ""));
      return auszug;
   }

   private static ArrayList<ArrayList<Object>> zeilen(List<Buchung> buchungen) {
      ArrayList<ArrayList<Object>> tabelle = new ArrayList<>();
      for (Buchung buchung : buchungen) {
         tabelle.add(zeile(buchung, tabelle.size() + 1));
      }
      return tabelle;
   }

   /** Die 20 Spalten einer Zeile; was die Banken hier nicht nennen (BIC, Kontonummer, BLZ, Kommentar, Referenzen), bleibt leer. */
   static ArrayList<Object> zeile(Buchung buchung, int nummer) {
      List<Object> anfang = List.of(datum(buchung.datum()), datum(buchung.valuta()), buchung.betrag().doubleValue(), 0.0, "EUR", buchung.art(), buchung.zweck());
      List<Object> gegenkonto = List.of(buchung.gegenkontoIban(), "", buchung.gegenkontoName());
      ArrayList<Object> zeile = new ArrayList<>(anfang);
      zeile.addAll(gegenkonto);
      zeile.addAll(Collections.nCopies(7, ""));
      zeile.addAll(List.of(buchung.nummer(), nummer, Boolean.FALSE));
      return zeile;
   }

   @SuppressWarnings("PMD.ReplaceJavaUtilDate") // StatementWorker und DataWorker erwarten java.util.Date in der Tabelle
   private static Date datum(LocalDate tag) {
      return Date.from(tag.atStartOfDay(ZoneId.systemDefault()).toInstant());
   }
}
