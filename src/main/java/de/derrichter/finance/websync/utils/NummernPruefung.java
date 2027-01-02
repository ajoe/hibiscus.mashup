/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Prüft IBAN, Kontonummer und Kreditkartennummer für den Konto-Assistenten
 * (AccountCreator). Er ersetzt die Bibliothek commons-validator (203 kB), von der bisher nur drei
 * Routinen benutzt wurden (IBANCheckDigit, LongValidator, CreditCardValidator(7L), alle in Version
 * 1.11). Bereiche und Prüfschritte sind die der bisherigen Routinen und wurden gegen sie verglichen:
 * 320 000 systematisch erzeugte Kartennummern und 104 445 IBAN-Texte (gültige IBANen aus allen 127
 * Ländern des IBAN-Registers, verfälschte Formen und 100 000 zufällige Texte) ohne abweichendes
 * Ergebnis; bei den Zahlen weichen nur Dezimaltexte wie „1.234“ ab (siehe NummernPruefung und
 * ChangeLog 1.0.9).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.util.regex.Pattern;

/**
 * Prüft Nummern, die der Nutzer im Konto-Assistenten eingibt: IBAN, Kontonummer und
 * Kreditkartennummer. Alle Methoden geben false zurück, wenn der Text fehlt oder leer ist.
 */
public class NummernPruefung {

   /** Visa: 13 oder 16 Ziffern, Anfang 4 */
   private static final Pattern VISA = Pattern.compile("^(4)(\\d{12}|\\d{15})$");

   /** Mastercard: 16 Ziffern, Anfang 51 bis 55 oder 2221 bis 2720 */
   private static final Pattern MASTERCARD = Pattern
      .compile("^(5[1-5]\\d{14})$|^(2221\\d{12})$|^(222[2-9]\\d{12})$|^(22[3-9]\\d{13})$|^(2[3-6]\\d{14})$|^(27[01]\\d{13})$|^(2720\\d{12})$");

   /** American Express: 15 Ziffern, Anfang 34 oder 37 */
   private static final Pattern AMERICAN_EXPRESS = Pattern.compile("^(3[47]\\d{13})$");

   /**
    * Prüft eine IBAN: Groß- und Kleinschreibung ist gleichgültig, alle Zeichen müssen Buchstabe oder
    * Ziffer des lateinischen Alphabets sein, und die zweistellige Prüfziffer an dritter und vierter
    * Stelle muss nach dem Nächstliegendes-Verfahren (mod 97) stimmen; die Werte 00, 01 und 99 sind
    * ausgeschlossen. Wie die bisher benutzte IBANCheckDigit von commons-validator werden der
    * länderspezifische Aufbau der IBAN also <em>nicht</em> geprüft und es gibt keine Obergrenze für
    * die Länge.
    *
    * @param text
    *            die IBAN; Leerschritte machen sie ungültig, deshalb sollten sie vorher entfernt
    *            werden
    * @return true, wenn die Prüfziffer zur IBAN passt
    */
   public static boolean istGueltigeIban(String text) {
      if (text == null || text.length() < 5) {
         return false;
      }

      String pruefziffer = text.substring(2, 4);
      if (pruefziffer.equals("00") || pruefziffer.equals("01") || pruefziffer.equals("99")) {
         return false;
      }

      // wie im ISO-13616-Entwurf: die ersten vier Zeichen (Land und Prüfziffer) stehen am Ende,
      // Buchstaben zählen als zweistellige Werte (A = 10 … Z = 35). Das Ergebnis muss den Rest 1
      // lassen. Der Rest wird zwischendurch gebildet, damit die Zahl in einen long passt.
      long summe = 0;
      for (int i = 0; i < text.length(); i++) {
         char zeichen = text.charAt((i + 4) % text.length());

         int wert;
         if (zeichen >= '0' && zeichen <= '9') {
            wert = zeichen - '0';
         } else if (zeichen >= 'A' && zeichen <= 'Z') {
            wert = zeichen - 'A' + 10;
         } else if (zeichen >= 'a' && zeichen <= 'z') {
            wert = zeichen - 'a' + 10;
         } else {
            return false;
         }

         summe = summe * (wert > 9 ? 100 : 10) + wert;
         if (summe > 999_999_999L) {
            summe %= 97;
         }
      }

      return summe % 97 == 1;
   }

   /**
    * Prüft, ob der Text eine ganze Zahl bis zur Größe eines long ist – wie vorher
    * LongValidator.isValid(): führende und abschließende Leerzeichen sind erlaubt, ein Minus vor der
    * Zahl auch, ein Plus nicht. Gegenüber der bisherigen Prüfung anders sind Dezimalzahlen wie
    * „1.234“ oder „12.0“: die alte Prüfung deutete sie wegen der eingestellten Sprache um und ließ
    * sie durch, der Aufruf von Long.parseLong kurz danach hätte sie aber abgelehnt.
    *
    * @param text
    *            zum Beispiel eine Kontonummer
    * @return true, wenn eine ganze Zahl daraus wird
    */
   public static boolean istGueltigeZahl(String text) {
      if (text == null) {
         return false;
      }

      String zahl = text.trim();
      if (zahl.isEmpty() || zahl.charAt(0) == '+') {
         return false;
      }

      try {
         Long.parseLong(zahl);
         return true;
      } catch (NumberFormatException keineZahl) {
         return false;
      }
   }

   /**
    * Prüft eine Kreditkartennummer auf Visa, Mastercard oder American Express: Nummernbereich, Länge
    * und Luhn-Prüfziffer – wie vorher CreditCardValidator(7L) von commons-validator. Trennzeichen
    * zwischen den Zifferngruppen (Bindestrich, Leerschritt) werden nicht entfernt; führende und
    * abschließende Leerzeichen dagegen wie beim Vorbild ignoriert.
    *
    * @param text
    *            die Kartennummer
    * @return true, wenn Nummer, Bereich und Prüfziffer passen
    */
   public static boolean istGueltigeKreditkartennummer(String text) {
      if (text == null) {
         return false;
      }

      String nummer = text.trim();
      if (nummer.isEmpty()) {
         return false;
      }

      return (VISA.matcher(nummer).matches() || MASTERCARD.matcher(nummer).matches() || AMERICAN_EXPRESS.matcher(nummer).matches())
         && hatLuhnPruefziffer(nummer);
   }

   /**
    * Prüft die Luhn-Prüfziffer (mod 10), wie sie Kreditkartennummern verwenden: von rechts wird jede
    * zweite Ziffer verdoppelt, Zahlen über 9 werden um 9 vermindert; die Quersumme muss durch 10
    * teilbar und größer als 0 sein.
    *
    * @param ziffern
    *            der Text mit der Prüfziffer am Ende
    * @return true, wenn nur Ziffern darin sind und die Prüfziffer stimmt
    */
   public static boolean hatLuhnPruefziffer(String ziffern) {
      if (ziffern == null || ziffern.isEmpty()) {
         return false;
      }

      int quersumme = 0;
      boolean verdoppeln = false;

      for (int i = ziffern.length() - 1; i >= 0; i--) {
         char zeichen = ziffern.charAt(i);
         if (zeichen < '0' || zeichen > '9') {
            return false;
         }

         int ziffer = zeichen - '0';
         if (verdoppeln) {
            ziffer *= 2;
            if (ziffer > 9) {
               ziffer -= 9;
            }
         }

         quersumme += ziffer;
         verdoppeln = !verdoppeln;
      }

      // wie das Vorbild: eine Summe von 0 gilt als ungültig (commons-validator wirft dafür eine
      // CheckDigitException – abgelehnt werden also „0“, „00“ oder „000000“). Bei Kartennummern macht
      // das keinen Unterschied, weil Bereiche wie 4… oder 51… eine lauter-Nullen-Nummern nicht zulassen.
      return quersumme != 0 && quersumme % 10 == 0;
   }
}
