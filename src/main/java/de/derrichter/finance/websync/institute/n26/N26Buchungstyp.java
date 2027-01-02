/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: übersetzt die englischen Buchungstypen der N26-CSV ins Deutsche. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und
 * URHEBER.md).
 */
package de.derrichter.finance.websync.institute.n26;

/**
 * Die N26-CSV liefert in der Spalte {@code Type} englische Buchungstypen wie {@code Presentment}
 * (Kartenzahlung). Das Plugin übernimmt den Typ als Umsatzart und – wenn die Zahlungsreferenz leer
 * ist, wie bei Kartenzahlungen immer – auch als Verwendungszweck. Diese Klasse übersetzt die
 * bekannten Typen; unbekannte bleiben unverändert.
 */
public final class N26Buchungstyp {
   private N26Buchungstyp() {
   }

   /**
    * @param typ    Inhalt der CSV-Spalte {@code Type}
    * @param betrag Betrag der Buchung (für die Richtung einer Überweisung)
    * @return deutscher Buchungstyp oder {@code typ} unverändert, wenn er nicht bekannt ist
    */
   public static String deutsch(String typ, double betrag) {
      if (typ == null) {
         return null;
      }

      switch (typ.trim()) {
         case "Presentment":
            return "Kartenzahlung";
         case "Direct Debit":
            return "Lastschrift";
         case "Credit Transfer":
         case "Debit Transfer":
            return betrag < 0 ? "Überweisung" : "Gutschrift";
         default:
            return typ;
      }
   }
}
