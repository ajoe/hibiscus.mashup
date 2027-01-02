/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Melden vorgemerkter Umsätze der easybank-Kreditkarte. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.barclays;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.hibiscus.mashup.crossover.interact.VormerkungenMelder;
import de.willuhn.jameica.hbci.rmi.Konto;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class VormerkungenTest {
   private static String[] zeile(String datum, String betrag) {
      return new String[]{"R1", datum, "", betrag, "Testladen  Musterstadt", "Kauf", "Vorgemerkt", "**** 0000", "", "", "DE", "Erika Muster", "Visa", "Nein", ""};
   }

   private static Konto konto(String wert) {
      return (Konto) Proxy.newProxyInstance(VormerkungenTest.class.getClassLoader(), new Class<?>[]{Konto.class},
         (proxy, methode, args) -> "getMeta".equals(methode.getName()) && VormerkungenMelder.OPTION.equals(args[0]) && wert != null ? wert : args[1]);
   }

   @Test
   void belastungUndGutschrift() {
      List<Map<String, String>> liste = new ArrayList<>();
      WebPull_Kk.addVormerkung(liste, zeile("27.12.2026", "-1.053,88 €"));
      WebPull_Kk.addVormerkung(liste, zeile("05.01.2027", "+30,00 €"));

      assertEquals(Map.of("datum", "2026-12-27", "betrag", "-1053.88", "zweck", "Testladen Musterstadt", "art", "Kauf", "inhaber", "Erika Muster"),
         liste.get(0));
      assertEquals("2027-01-05", liste.get(1).get("datum"));
      assertEquals("30.0", liste.get(1).get("betrag"));
   }

   @Test
   void unlesbareZeileWirdAusgelassen() {
      List<Map<String, String>> liste = new ArrayList<>();
      WebPull_Kk.addVormerkung(liste, zeile("kein Datum", "-1,00 €"));
      WebPull_Kk.addVormerkung(liste, new String[]{"R1"});

      assertTrue(liste.isEmpty());
   }

   @Test
   void optionIstStandardmaessigAus() throws Exception {
      assertFalse(VormerkungenMelder.isAktiv(konto(null)));
      assertTrue(VormerkungenMelder.isAktiv(konto("true")));
      assertDoesNotThrow(() -> VormerkungenMelder.melde(konto(null), null));
   }
}
