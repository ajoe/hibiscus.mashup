/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Datumswerte aus Excel-Dateien im Format ihrer Zelle ausgeben, mit java.time statt Apache
 * POI. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md
 * und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Excel speichert ein Datum als Zahl der Tage, die Uhrzeit als Bruchteil. Dass es ein Datum ist, sagt nur das
 * Zellformat, zum Beispiel {@code dd.mm.yyyy;@}. Das Ergebnis entspricht {@code DataFormatter} von Apache POI,
 * Abweichungen stehen in {@code ExcelDatumTest}.
 */
final class ExcelDatum {
   private static final long MILLIS_JE_TAG = 86_400_000L;
   private static final long MILLIS_JE_SEKUNDE = 1000L;

   /** Erster Wert nach dem 31.12.9999, dem letzten Tag, den Excel kennt. */
   private static final double ENDE = 2_958_466.0;

   /** Die eingebauten Formate für Datum und Uhrzeit nach ihrer Nummer; alle anderen Nummern sind keine. */
   private static final Map<Integer, String> EINGEBAUT = Map.ofEntries(
      Map.entry(14, "m/d/yy"), Map.entry(15, "d-mmm-yy"), Map.entry(16, "d-mmm"), Map.entry(17, "mmm-yy"), Map.entry(18, "h:mm AM/PM"),
      Map.entry(19, "h:mm:ss AM/PM"), Map.entry(20, "h:mm"), Map.entry(21, "h:mm:ss"), Map.entry(22, "m/d/yy h:mm"), Map.entry(45, "mm:ss"),
      Map.entry(46, "[h]:mm:ss"), Map.entry(47, "mm:ss.0")
   );

   /** Bausteine eines Formats. */
   private enum Art {
      TEXT, JAHR, MONAT, TAG, STUNDE, MINUTE, SEKUNDE, BRUCHTEIL, TAGESHAELFTE, DAUER_STUNDEN, DAUER_MINUTEN, DAUER_SEKUNDEN
   }

   /** @param text der Text selbst oder die Zeichen des Bausteins, bei {@code dd} also zwei */
   private record Teil(Art art, String text) {
      private int laenge() {
         return this.text.length();
      }
   }

   private ExcelDatum() {
   }

   /** Das eingebaute Format zur Nummer; für Zahlen und Text „General“. */
   static String eingebautesFormat(int nummer) {
      return EINGEBAUT.getOrDefault(nummer, "General");
   }

   /**
    * Der Text des Datums; leer, wenn das Format keines für Datum oder Uhrzeit ist oder die Zahl kein Datum sein kann.
    *
    * @param ab1904 ob die Mappe die Tage ab dem 01.01.1904 zählt
    */
   static Optional<String> text(double zahl, String format, boolean ab1904) {
      List<Teil> teile = zerlege(format);
      if (teile.isEmpty() || !(zahl >= 0 && zahl < ENDE)) {
         return Optional.empty();
      }
      int stellen = teile.stream().filter(teil -> teil.art() == Art.BRUCHTEIL).mapToInt(Teil::laenge).findFirst().orElse(0);
      long tage = (long)zahl;
      long einheit = Math.max(1L, MILLIS_JE_SEKUNDE / Math.round(Math.pow(10, stellen)));
      // erst auf Millisekunden, dann auf die kleinste Einheit, die das Format zeigt
      long millis = Math.round((double)Math.round((zahl - tage) * MILLIS_JE_TAG) / einheit) * einheit;
      LocalDateTime zeit = ersterTag(tage, ab1904).plusDays(tage).atStartOfDay().plus(millis, ChronoUnit.MILLIS);
      long sekunden = (tage * MILLIS_JE_TAG + millis) / MILLIS_JE_SEKUNDE;

      boolean zwoelfStunden = teile.stream().anyMatch(teil -> teil.art() == Art.TAGESHAELFTE);
      StringBuilder text = new StringBuilder();
      for (Teil teil : teile) {
         text.append(ausgabe(teil, zeit, sekunden, zwoelfStunden));
      }
      return Optional.of(text.toString());
   }

   /** Der Tag mit der Nummer 0. Excel kennt einen 29.02.1900 (Nummer 60), den es nicht gab. */
   private static LocalDate ersterTag(long tage, boolean ab1904) {
      if (ab1904) {
         return LocalDate.of(1904, 1, 1);
      }
      return tage <= 60 ? LocalDate.of(1899, 12, 31) : LocalDate.of(1899, 12, 30);
   }

   private static String ausgabe(Teil teil, LocalDateTime zeit, long sekunden, boolean zwoelfStunden) {
      return switch (teil.art()) {
         case TEXT -> teil.text();
         case JAHR -> name(zeit, teil.laenge() <= 2 ? "yy" : "yyyy");
         case MONAT -> name(zeit, switch (teil.laenge()) {
            case 1 -> "M";
            case 2 -> "MM";
            case 3 -> "MMM";
            case 5 -> "MMMMM";
            default -> "MMMM";
         });
         case TAG -> name(zeit, switch (teil.laenge()) {
            case 1 -> "d";
            case 2 -> "dd";
            case 3 -> "EEE";
            default -> "EEEE";
         });
         case STUNDE -> ziffern(zwoelfStunden ? (zeit.getHour() + 11) % 12 + 1L : zeit.getHour(), teil);
         case MINUTE -> ziffern(zeit.getMinute(), teil);
         case SEKUNDE -> ziffern(zeit.getSecond(), teil);
         case BRUCHTEIL -> "%09d".formatted(zeit.getNano()).substring(0, Math.min(9, teil.laenge()));
         case TAGESHAELFTE -> (zeit.getHour() < 12 ? "AM" : "PM").substring(0, teil.laenge() / 2);
         case DAUER_STUNDEN -> ziffern(sekunden / 3600, teil);
         case DAUER_MINUTEN -> ziffern(sekunden / 60, teil);
         case DAUER_SEKUNDEN -> ziffern(sekunden, teil);
      };
   }

   private static String name(LocalDateTime zeit, String muster) {
      return DateTimeFormatter.ofPattern(muster, Locale.getDefault()).format(zeit);
   }

   private static String ziffern(long zahl, Teil teil) {
      String text = Long.toString(zahl);
      return teil.laenge() > 1 && text.length() < 2 ? "0" + text : text;
   }

   /** Zerlegt den ersten Abschnitt des Formats; leer, wenn es kein Format für Datum oder Uhrzeit ist. */
   private static List<Teil> zerlege(String format) {
      List<Teil> teile = new ArrayList<>();
      int i = 0;
      while (i < format.length() && format.charAt(i) != ';') {
         char zeichen = format.charAt(i);
         int ende = i + 1;
         if (zeichen == '"') { // Text in Anführungszeichen
            ende = bis(format, '"', i);
            teile.add(new Teil(Art.TEXT, format.substring(i + 1, Math.max(i + 1, ende - 1))));
         } else if (zeichen == '\\') { // das nächste Zeichen gilt als Text
            ende = Math.min(format.length(), i + 2);
            teile.add(new Teil(Art.TEXT, format.substring(i + 1, ende)));
         } else if (zeichen == '_' || zeichen == '*') { // Abstand oder Füllzeichen, beides ohne Ausgabe
            ende = i + 2;
         } else if (zeichen == '[') { // Dauer wie [h], sonst Farbe, Sprache oder Bedingung
            ende = bis(format, ']', i);
            dauer(format.substring(i + 1, Math.max(i + 1, ende - 1))).ifPresent(teile::add);
         } else if (tageshaelfte(format, i) > 0) {
            ende = i + tageshaelfte(format, i);
            teile.add(new Teil(Art.TAGESHAELFTE, format.substring(i, ende - 1)));
         } else if (zeichen == '0' && nachSekundenpunkt(teile)) {
            ende = i + laenge(format, i);
            teile.add(new Teil(Art.BRUCHTEIL, format.substring(i, ende)));
         } else if (art(zeichen) != Art.TEXT) {
            ende = i + laenge(format, i);
            teile.add(new Teil(art(zeichen), format.substring(i, ende)));
         } else if (istZahlOderFremd(format, i)) {
            return List.of();
         } else {
            teile.add(new Teil(Art.TEXT, String.valueOf(zeichen)));
         }
         i = ende;
      }
      if (teile.stream().allMatch(teil -> teil.art() == Art.TEXT)) {
         return List.of();
      }
      return mitMinuten(teile);
   }

   private static int bis(String format, char zeichen, int ab) {
      int stelle = format.indexOf(zeichen, ab + 1);
      return stelle < 0 ? format.length() : stelle + 1;
   }

   private static int laenge(String format, int ab) {
      int ende = ab;
      while (ende < format.length() && Character.toLowerCase(format.charAt(ende)) == Character.toLowerCase(format.charAt(ab))) {
         ende++;
      }
      return ende - ab;
   }

   private static Art art(char zeichen) {
      return switch (zeichen) {
         case 'y', 'Y' -> Art.JAHR;
         case 'm', 'M' -> Art.MONAT;
         case 'd', 'D' -> Art.TAG;
         case 'h', 'H' -> Art.STUNDE;
         case 's', 'S' -> Art.SEKUNDE;
         default -> Art.TEXT;
      };
   }

   private static Optional<Teil> dauer(String klammer) {
      if (klammer.isEmpty() || laenge(klammer, 0) != klammer.length()) {
         return Optional.empty();
      }
      return switch (art(klammer.charAt(0))) {
         case STUNDE -> Optional.of(new Teil(Art.DAUER_STUNDEN, klammer));
         case MONAT -> Optional.of(new Teil(Art.DAUER_MINUTEN, klammer));
         case SEKUNDE -> Optional.of(new Teil(Art.DAUER_SEKUNDEN, klammer));
         default -> Optional.empty();
      };
   }

   /** Länge von {@code AM/PM} oder {@code A/P} an dieser Stelle, sonst 0. */
   private static int tageshaelfte(String format, int ab) {
      for (String angabe : List.of("AM/PM", "A/P")) {
         if (format.regionMatches(true, ab, angabe, 0, angabe.length())) {
            return angabe.length();
         }
      }
      return 0;
   }

   private static boolean nachSekundenpunkt(List<Teil> teile) {
      int anzahl = teile.size();
      return anzahl >= 2 && List.of(".", ",").contains(teile.get(anzahl - 1).text())
         && (teile.get(anzahl - 2).art() == Art.SEKUNDE || teile.get(anzahl - 2).art() == Art.DAUER_SEKUNDEN);
   }

   /** Platzhalter für Zahlen und Text sowie Buchstaben, die nicht zu einem Datum gehören; nur das T vor der Uhrzeit ist Text. */
   private static boolean istZahlOderFremd(String format, int stelle) {
      char zeichen = format.charAt(stelle);
      if (zeichen == 'T' && stelle + 1 < format.length() && art(format.charAt(stelle + 1)) == Art.STUNDE) {
         return false;
      }
      return "0123456789#?@%".indexOf(zeichen) >= 0 || zeichen >= 'A' && zeichen <= 'Z' || zeichen >= 'a' && zeichen <= 'z';
   }

   /** {@code m} und {@code mm} sind Minuten, wenn sie nach einer Stunde oder vor einer Sekunde stehen, sonst Monate. */
   private static List<Teil> mitMinuten(List<Teil> teile) {
      List<Teil> ergebnis = new ArrayList<>();
      Art vorher = Art.TEXT;
      for (int i = 0; i < teile.size(); i++) {
         Teil teil = teile.get(i);
         if (teil.art() == Art.MONAT && teil.laenge() <= 2) {
            Art nachher = teile.stream().skip(i + 1L).map(Teil::art).filter(art -> art != Art.TEXT).findFirst().orElse(Art.TEXT);
            if (vorher == Art.STUNDE || vorher == Art.DAUER_STUNDEN || nachher == Art.SEKUNDE || nachher == Art.DAUER_SEKUNDEN) {
               teil = new Teil(Art.MINUTE, teil.text());
            }
         }
         if (teil.art() != Art.TEXT) {
            vorher = teil.art();
         }
         ergebnis.add(teil);
      }
      return ergebnis;
   }
}
