/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: setzt eine Umsatzzeile der AK Bank wieder zusammen, deren Beschreibung Semikolons enthält.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md
 * und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.akbank;

import java.util.Arrays;

/** Eine Zeile aus {@code TransactionHistory.xlsx}, nachdem {@code WebPull} sie an den Semikolons zerlegt hat. */
final class Umsatzzeile {
   /** Datum, Wertstellung, Beschreibung, Währung, Soll/Haben, Betrag, Saldo und das leere Ende hinter dem letzten Semikolon. */
   private static final int SPALTEN = 8;

   private static final int BESCHREIBUNG = 2;

   private Umsatzzeile() {
   }

   /**
    * Fügt eine zerlegte Beschreibung wieder zusammen, z. B. {@code Kapitalertragsteuer; Acc.No:123}. Nur sie ist freier Text,
    * überzählige Spalten gehören also immer zu ihr. Andere Zeilen bleiben unverändert.
    */
   static String[] mitGanzerBeschreibung(String[] zeile) {
      int zusatz = zeile.length - SPALTEN;
      if (zusatz <= 0) {
         return zeile;
      }

      String[] ergebnis = new String[SPALTEN];
      System.arraycopy(zeile, 0, ergebnis, 0, BESCHREIBUNG);
      ergebnis[BESCHREIBUNG] = String.join(";", Arrays.copyOfRange(zeile, BESCHREIBUNG, BESCHREIBUNG + zusatz + 1));
      System.arraycopy(zeile, BESCHREIBUNG + zusatz + 1, ergebnis, BESCHREIBUNG + 1, SPALTEN - BESCHREIBUNG - 1);
      return ergebnis;
   }
}
