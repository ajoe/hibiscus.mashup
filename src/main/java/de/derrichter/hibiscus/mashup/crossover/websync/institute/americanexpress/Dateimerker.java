/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Merkt sich kurz, welche CSV-Dateien der Nutzer ausgewählt hat. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.americanexpress;

import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Hibiscus ruft jede Karte einzeln ab und sagt nicht, welche Abrufe zusammengehören. Deshalb gilt eine Auswahl nur kurz und je Karte einmal. */
final class Dateimerker {
   static final Duration DAUER = Duration.ofMinutes(10);

   private final Set<String> erledigt = new HashSet<>();
   private List<Path> dateien = List.of();
   private Instant seit = Instant.EPOCH;

   synchronized void merke(List<Path> auswahl, Instant jetzt) {
      if (!auswahl.equals(this.dateien)) {
         this.erledigt.clear();
      }
      this.dateien = List.copyOf(auswahl);
      this.seit = jetzt;
   }

   synchronized void erledigt(String karte) {
      this.erledigt.add(karte);
   }

   /** @return leer, wenn die Karte schon dran war oder die Auswahl zu alt ist */
   synchronized List<Path> fuer(String karte, Instant jetzt) {
      return this.erledigt.contains(karte) || jetzt.isAfter(this.seit.plus(DAUER)) ? List.of() : this.dateien;
   }
}
