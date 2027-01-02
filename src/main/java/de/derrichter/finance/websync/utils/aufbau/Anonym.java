/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): macht Texte und Kennungen von Bankseiten unkenntlich, bevor sie in einen Aufbau kommen.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import java.util.Arrays;
import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Lesbar bleiben nur Wörter aus dem {@link Wortschatz} und dem Namen des Instituts. Alles andere wird durch seine Art ersetzt: Wörter durch X,
 * Beträge durch #,##, Datum durch TT.MM.JJJJ, sonstige Zahlen durch #.
 */
public final class Anonym {
   private static final int MAX_TEXT = 120;
   /** Kürzere Wörter kommen zufällig auch in technischen Kennungen vor. */
   private static final int MIN_WORT_IN_KENNUNG = 4;
   private static final int MAX_KENNUNGSTEIL = 24;

   private static final Pattern TEILE = Pattern.compile(
      "(?<mail>[\\p{L}\\d._%+-]{1,64}@[\\p{L}\\d.-]{1,190})|(?<iban>\\b[A-Z]{2}\\d{2}[A-Z0-9 ]{10,38})|(?<iso>\\d{4}-\\d{2}-\\d{2})"
         + "|(?<lang>\\d{1,2}\\. ?\\d{1,2}\\. ?\\d{4})|(?<kurz>\\d{1,2}\\.\\d{1,2}\\.(?:\\d{2})?(?!\\d))|(?<zeit>\\d{1,2}:\\d{2}(?::\\d{2})?)"
         + "|(?<betrag>\\d[\\d.,']{0,20}[.,]\\d{2}(?!\\d))|(?<zahl>\\d+)|(?<wort>\\p{L}[\\p{L}\\p{M}]*)|(?<zeichen>[^\\s\\p{L}\\d.,;:/()+*#%€$\"'|_=<>!?&…„“”–\\-])"
   );
   private static final Pattern UNBEKANNTE_FOLGE = Pattern.compile("X[X .,/*'?&\\-]*X");
   private static final Pattern FRAGEZEICHEN = Pattern.compile("\\?[? ]*\\?");
   private static final Pattern TRENNER = Pattern.compile("(?<=[-_./: ])|(?=[-_./: ])");

   private final Set<String> bekannt;
   private final Set<String> verboten;

   /**
    * @param bekannt zusätzliche Wörter, die lesbar bleiben, z. B. der Name des Instituts
    * @param verboten Wörter, die auch in Kennungen nicht vorkommen dürfen, z. B. der Kontoinhaber
    */
   public Anonym(Collection<String> bekannt, Collection<String> verboten) {
      this.verboten = woerter(verboten);
      this.bekannt = woerter(bekannt);
      this.bekannt.removeAll(this.verboten);
   }

   private static Set<String> woerter(Collection<String> texte) {
      return texte.stream().filter(text -> text != null).flatMap(text -> Arrays.stream(text.toLowerCase(Locale.GERMAN).split("[^\\p{L}\\p{M}\\d]+")))
         .filter(wort -> wort.length() > 2).collect(Collectors.toCollection(HashSet::new));
   }

   /** Merkt sich die unbekannten Wörter eines sichtbaren Textes: Ein Name von der Seite darf auch in ihren Kennungen nicht auftauchen. */
   void merke(String text) {
      Arrays.stream(text.split("[^\\p{L}\\p{M}]+")).filter(wort -> wort.length() >= MIN_WORT_IN_KENNUNG && !istLesbar(wort))
         .forEach(wort -> this.verboten.add(wort.toLowerCase(Locale.GERMAN)));
   }

   private boolean istLesbar(String wort) {
      String klein = wort.toLowerCase(Locale.GERMAN);
      return this.bekannt.contains(klein) || Wortschatz.enthaelt(wort) && !this.verboten.contains(klein);
   }

   boolean enthaeltVerbotenes(String text) {
      return Arrays.stream(text.toLowerCase(Locale.GERMAN).split("[^\\p{L}\\p{M}\\d]+")).anyMatch(this.verboten::contains);
   }

   /** Der Text ohne persönliche Inhalte, in einer Zeile und höchstens 120 Zeichen lang. */
   public String text(String text) {
      String ergebnis = zeile(text);
      return ergebnis.length() > MAX_TEXT ? ergebnis.substring(0, MAX_TEXT) + "…" : ergebnis;
   }

   /** Wie {@link #text}, aber ungekürzt. */
   String zeile(String text) {
      Matcher teile = TEILE.matcher(text.replace('\u2212', '-').replaceAll("[\\s\\p{Z}]+", " ").trim());
      StringBuilder ergebnis = new StringBuilder();
      while (teile.find()) {
         teile.appendReplacement(ergebnis, Matcher.quoteReplacement(ersatz(teile)));
      }
      teile.appendTail(ergebnis);
      return FRAGEZEICHEN.matcher(UNBEKANNTE_FOLGE.matcher(ergebnis).replaceAll("X")).replaceAll("?");
   }

   private String ersatz(Matcher teil) {
      if (teil.group("wort") != null) {
         return istLesbar(teil.group()) ? teil.group() : "X";
      } else if (teil.group("betrag") != null) {
         return teil.group().charAt(teil.group().length() - 3) == ',' ? "#,##" : "#.##";
      } else if (teil.group("zahl") != null) {
         return "#";
      } else if (teil.group("iso") != null) {
         return "JJJJ-MM-TT";
      } else if (teil.group("lang") != null) {
         return "TT.MM.JJJJ";
      } else if (teil.group("kurz") != null) {
         return teil.group().endsWith(".") ? "TT.MM." : "TT.MM.JJ";
      } else if (teil.group("zeit") != null) {
         return "HH:MM";
      } else if (teil.group("iban") != null) {
         return "[IBAN]" + (teil.group().endsWith(" ") ? " " : "");
      }
      return teil.group("mail") != null ? "[E-Mail]" : "?";
   }

   /** Eine technische Kennung (id, class, Pfad): Ziffern werden #, lange Zufallsfolgen und Wörter von der Seite fallen weg. */
   String kennung(String wert) {
      if (!wert.matches("[A-Za-z0-9_./:=\\[\\]#@{}$~-]*") || wert.contains("@")) {
         return text(wert);
      }
      StringBuilder ergebnis = new StringBuilder();
      for (String teil : TRENNER.split(wert)) {
         boolean zufall = teil.length() > MAX_KENNUNGSTEIL || teil.length() >= 8 && teil.replaceAll("\\D", "").length() >= 3 && teil.matches(".*[A-Za-z].*");
         ergebnis.append(zufall ? "…" : this.verboten.contains(teil.toLowerCase(Locale.GERMAN)) ? "X" : teil.replaceAll("\\d+", "#"));
      }
      return ergebnis.toString();
   }

   /** Eine Adresse ohne die Werte ihrer Parameter. */
   public String adresse(String adresse) {
      String ohneAnker = adresse.split("#", 2)[0];
      String[] teile = ohneAnker.split("\\?", 2);
      Matcher rechner = Pattern.compile("^(https?://[A-Za-z0-9.:-]+)(.*)$").matcher(teile[0]);
      String ergebnis = rechner.matches() ? rechner.group(1) + kennung(rechner.group(2)) : kennung(teile[0]);
      if (teile.length == 2) {
         ergebnis += "?" + Arrays.stream(teile[1].split("&")).map(parameter -> kennung(parameter.split("=", 2)[0])).collect(Collectors.joining("&"));
      }
      String anker = adresse.length() > ohneAnker.length() ? adresse.substring(ohneAnker.length() + 1) : "";
      return anker.startsWith("/") || anker.startsWith("!/") ? ergebnis + "#" + adresse(anker) : ergebnis;
   }
}
