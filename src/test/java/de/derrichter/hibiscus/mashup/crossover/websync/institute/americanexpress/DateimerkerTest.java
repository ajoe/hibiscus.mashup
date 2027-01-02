/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Tests für die gemerkte Dateiauswahl bei mehreren Amex-Karten. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.americanexpress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;

class DateimerkerTest {
   private static final Instant JETZT = Instant.parse("2026-09-06T10:00:00Z");
   private static final List<Path> AUSWAHL = List.of(Path.of("a.csv"), Path.of("b.csv"));

   private final Dateimerker merker = new Dateimerker();

   @Test
   void jedeKarteBekommtDieAuswahlNurEinmalUndNurKurz() {
      assertTrue(this.merker.fuer("11111", JETZT).isEmpty());

      this.merker.merke(AUSWAHL, JETZT);
      this.merker.erledigt("11111");
      assertTrue(this.merker.fuer("11111", JETZT).isEmpty(), "Ein neuer Abruf derselben Karte fragt wieder");
      assertEquals(AUSWAHL, this.merker.fuer("22222", JETZT.plus(Dateimerker.DAUER)));
      assertTrue(this.merker.fuer("22222", JETZT.plus(Dateimerker.DAUER).plusMillis(1)).isEmpty());
   }

   @Test
   void eineNeueAuswahlGiltWiederFuerAlleKarten() {
      this.merker.merke(AUSWAHL, JETZT);
      this.merker.erledigt("11111");
      this.merker.merke(AUSWAHL, JETZT);
      assertTrue(this.merker.fuer("11111", JETZT).isEmpty(), "dieselbe Auswahl, von der nächsten Karte bestätigt");

      this.merker.merke(List.of(Path.of("c.csv")), JETZT);
      assertEquals(List.of(Path.of("c.csv")), this.merker.fuer("11111", JETZT));
   }
}
