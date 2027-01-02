/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: ersetzt persönliche Daten in Log-Zeilen für den Diagnose-Bericht. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import java.util.Collection;
import java.util.regex.Pattern;

/**
 * Ersetzt in einem Text alles, was nach persönlichen Daten aussieht, durch Platzhalter: IBAN, E-Mail-Adressen,
 * Beträge, lange Nummern (Konto-, Karten-, Kundennummern), Namen in Pfaden von Benutzerordnern und mitgegebene Wörter (z. B. den Benutzernamen
 * des Betriebssystems). Lieber zu viel als zu wenig: Versionsnummern mit drei Teilen (2.14.0), Datum und
 * Uhrzeit bleiben erhalten, zweiteilige Zahlen wie 4.39 gelten als Betrag.
 *
 * <p>Namen in freiem Text lassen sich so nicht erkennen – deshalb soll der Nutzer den Bericht vor dem
 * Veröffentlichen durchsehen.
 */
public final class DiagnoseMaskierung {
   /** Platzhalter für eine IBAN. */
   public static final String IBAN = "[IBAN]";
   /** Platzhalter für eine E-Mail-Adresse. */
   public static final String EMAIL = "[E-Mail]";
   /** Platzhalter für einen Betrag. */
   public static final String BETRAG = "[Betrag]";
   /** Platzhalter für eine lange Nummer. */
   public static final String NUMMER = "[Nummer]";
   /** Platzhalter für ein mitgegebenes Wort. */
   public static final String WORT = "[entfernt]";

   private static final Pattern IBAN_MUSTER = Pattern.compile("\\b[A-Z]{2}\\d{2}(?: ?[A-Z0-9]{4}){2,7}(?: ?[A-Z0-9]{1,4})?\\b");
   /** Gekürzte IBAN, wie sie in Kontobezeichnungen steht: Anfang und Ende, dazwischen Punkte oder Sterne. */
   private static final Pattern KURZE_IBAN_MUSTER = Pattern.compile("\\b[A-Z]{2}\\d{2}[A-Z0-9 ]{0,30}(?:\\.{2,}|…|\\*{2,}) ?[A-Z0-9]{2,}\\b");
   private static final Pattern EMAIL_MUSTER = Pattern.compile("[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}");
   /** 12,34 / -1.234,56 / 1234.5 – aber nicht 2.14.0 oder 16.12.2026. */
   private static final Pattern BETRAG_MUSTER = Pattern.compile("(?<![\\d.,])-?(?:\\d{1,3}(?:[.,]\\d{3})+|\\d+)[.,]\\d{1,2}(?![.,]?\\d)");
   /** Mindestens sechs Ziffern, auch in Gruppen mit Leerzeichen oder Bindestrich (Kartennummern). */
   private static final Pattern NUMMER_MUSTER = Pattern.compile("(?<![\\d.,])\\d(?:[ -]?\\d){5,}(?![\\d.,])");
   /** API-Schlüssel von Revolut Business (Fork 1.0.24). */
   private static final Pattern API_SCHLUESSEL_MUSTER = Pattern.compile("\\bsk_[A-Za-z0-9_-]{8,}");
   /** Kunden- und Anlagekennungen von Raisin in Gruppen zu drei Zeichen (Adresse der Seite) oder am Stück (Unterkonto). */
   private static final Pattern KENNUNG_MUSTER = Pattern.compile("(?<![A-Za-z0-9])[A-Z]{3}(?:(?:_[A-Z0-9]{3}){4}|\\d{12})(?![A-Za-z0-9])");
   /**
    * Name im Pfad eines Benutzerordners (Issue #74), auch mit Leerzeichen, z. B. {@code C:\\Users\\Erika Muster\\AppData}. Vor {@code /home} und
    * {@code /Users} steht kein Wortzeichen, damit Adressen wie bank.example/home/start lesbar bleiben.
    */
   private static final Pattern BENUTZERORDNER_MUSTER = Pattern.compile(
      "((?:\\b[A-Za-z]:[\\\\/]+Users|(?<![\\p{L}\\p{N}.-])/(?:home|Users))[\\\\/]+)(?:[^\\\\/:*?\"<>|\\r\\n]{1,40}(?=[\\\\/])|[^\\\\/\\s,;:\"')\\]}]+)"
   );
   /** Kürzere Wörter würden zu viel ersetzen; ersetzt wird ohnehin nur das ganze Wort. */
   private static final int MINDESTLAENGE_WORT = 3;

   private DiagnoseMaskierung() {
   }

   /**
    * Maskiert einen Text.
    *
    * @param text der Text, {@code null} ergibt einen leeren Text
    * @param woerter zusätzlich zu ersetzende Wörter, nur als ganzes Wort (ohne Beachtung der Groß-/Kleinschreibung);
    *        {@code null}, leere und sehr kurze Einträge werden übergangen
    * @return der maskierte Text
    */
   public static String maskieren(String text, Collection<String> woerter) {
      if (text == null) {
         return "";
      }

      String ergebnis = text;
      if (woerter != null) {
         for (String wort : woerter) {
            if (wort != null && wort.trim().length() >= MINDESTLAENGE_WORT) {
               ergebnis = Pattern.compile(
                     "(?<![\\p{L}\\p{N}])" + Pattern.quote(wort.trim()) + "(?![\\p{L}\\p{N}])",
                     Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE
                  )
                  .matcher(ergebnis)
                  .replaceAll(WORT);
            }
         }
      }

      ergebnis = BENUTZERORDNER_MUSTER.matcher(ergebnis).replaceAll("$1" + WORT);
      ergebnis = API_SCHLUESSEL_MUSTER.matcher(ergebnis).replaceAll(WORT);
      ergebnis = EMAIL_MUSTER.matcher(ergebnis).replaceAll(EMAIL);
      ergebnis = IBAN_MUSTER.matcher(ergebnis).replaceAll(IBAN);
      ergebnis = KURZE_IBAN_MUSTER.matcher(ergebnis).replaceAll(IBAN);
      ergebnis = KENNUNG_MUSTER.matcher(ergebnis).replaceAll(NUMMER);
      ergebnis = BETRAG_MUSTER.matcher(ergebnis).replaceAll(BETRAG);
      return NUMMER_MUSTER.matcher(ergebnis).replaceAll(NUMMER);
   }
}
