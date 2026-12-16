/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.10): Tests für GenericObjectHashMap (Attribute für Jameica-Tabellen).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.sql;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class GenericObjectHashMapTest {

   /** Fehler des Originals, behoben in 1.0.10: (String[])keySet().toArray() warf immer eine ClassCastException. */
   @Test
   void attributNamen() throws Exception {
      GenericObjectHashMap o = new GenericObjectHashMap();
      o.setAttribute("name", "Girokonto");
      o.setAttribute("saldo", 12.5);
      String[] namen = o.getAttributeNames();
      Arrays.sort(namen);
      assertArrayEquals(new String[] {"name", "saldo"}, namen);
      assertEquals("Girokonto", o.getAttribute("name"));
      assertEquals(0, new GenericObjectHashMap().getAttributeNames().length);
   }

   @Test
   void gleichheit() throws Exception {
      GenericObjectHashMap a = new GenericObjectHashMap();
      GenericObjectHashMap b = new GenericObjectHashMap();
      a.setAttribute("x", 1);
      b.setAttribute("x", 1);
      assertTrue(a.equals(b));
      b.setAttribute("y", 2);
      assertFalse(a.equals(b));
   }
}
