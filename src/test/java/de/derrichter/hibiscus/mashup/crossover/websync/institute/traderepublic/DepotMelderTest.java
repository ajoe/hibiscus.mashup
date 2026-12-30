/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für Trade Republic mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.traderepublic;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derrichter.finance.websync.institute.traderepublic.Depotdaten;
import de.derrichter.finance.websync.institute.traderepublic.Umsatzdaten;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DepotMelderTest {
   private static final Instant ZEIT = Instant.parse("2026-02-01T10:00:00Z");

   private static Umsatzdaten.Auftrag auftrag(String kennung, String aktion, String betrag) {
      return new Umsatzdaten.Auftrag(
         kennung, ZEIT, aktion, "DE000A0D6554", "Beispiel AG", BigDecimal.ONE, BigDecimal.TEN, new BigDecimal(betrag), BigDecimal.ONE, BigDecimal.ZERO
      );
   }

   @Test
   void uebergibtAuftraegeAeltesteZuerst() {
      List<Map<String, Object>> liste = DepotMelder.auftraege(null, List.of(auftrag("2", "VERKAUF", "10"), auftrag("1", "KAUF", "-10")));

      assertEquals(List.of("1", "2"), liste.stream().map(eintrag -> eintrag.get("orderid")).toList());
      assertEquals(new BigDecimal("-10"), liste.get(0).get("kosten"));
      assertEquals(Date.from(ZEIT), liste.get(0).get("datetime"));
   }

   @Test
   void uebergibtDenBestandMitWert() {
      Map<String, Object> eintrag = DepotMelder.bestand(
         null, List.of(new Depotdaten.Position("DE000A0D6554", "Beispiel AG", new BigDecimal("1.5"), BigDecimal.TEN, ZEIT, false))
      ).get(0);

      assertEquals(new BigDecimal("15.00"), eintrag.get("wert"));
      assertEquals("EUR", eintrag.get("wertw"));
      assertEquals(Date.from(ZEIT), eintrag.get("bewertungszeitpunkt"));
   }
}
