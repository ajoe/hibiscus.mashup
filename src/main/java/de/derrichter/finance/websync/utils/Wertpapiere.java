/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Bestand und Aufträge eines Depots, gemeinsam für alle Institute. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.List;

public final class Wertpapiere {
   public static final String KAUF = "KAUF";
   public static final String VERKAUF = "VERKAUF";

   /** @param geschaetzt ohne aktuellen Kurs, bewertet zum durchschnittlichen Kaufkurs */
   public record Position(String isin, String name, BigDecimal anzahl, BigDecimal kurs, Instant zeitpunkt, boolean geschaetzt) {
      public BigDecimal wert() {
         return anzahl.multiply(kurs).setScale(2, RoundingMode.HALF_UP);
      }
   }

   /**
    * Ein Kauf, Verkauf, Ein- oder Ausgang von Wertpapieren.
    *
    * @param aktion so, wie hibiscus.depotviewer sie erwartet
    * @param betrag Kurswert ohne Gebühren und Steuern, beim Kauf negativ
    * @param gebuehren als Abzug positiv, ebenso die Steuern
    */
   public record Auftrag(
      String kennung, Instant zeitpunkt, String aktion, String isin, String name, BigDecimal anzahl, BigDecimal kurs, BigDecimal betrag, BigDecimal gebuehren,
      BigDecimal steuern
   ) {
   }

   private Wertpapiere() {
   }

   public static BigDecimal summe(List<Position> positionen) {
      return positionen.stream().map(Position::wert).reduce(BigDecimal.ZERO, BigDecimal::add);
   }
}
