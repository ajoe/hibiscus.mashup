/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests dafür, welche Konten ein Abruf mitnimmt. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.hibiscus.mashup.crossover.websync.AbrufRunde.Auftrag;
import de.willuhn.jameica.hbci.rmi.Konto;
import java.lang.reflect.Proxy;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AbrufRundeTest {
   /** Konto, von dem nur die ID gebraucht wird; jeder Aufruf liefert wie die Datenbank ein neues Objekt. */
   private static Konto konto(String id) {
      return (Konto)Proxy.newProxyInstance(AbrufRundeTest.class.getClassLoader(), new Class<?>[]{Konto.class}, (proxy, methode, args) -> {
         if (methode.getName().equals("getID")) {
            return id;
         }
         throw new UnsupportedOperationException(methode.getName());
      });
   }

   @Test
   void abrufAmKontoNimmtKeineAnderenKontenMit() throws Exception {
      AbrufRunde runde = new AbrufRunde(Map.of("1", new Auftrag(true, true)));
      assertTrue(runde.mitSaldo(konto("1")) && runde.mitUmsatz(konto("1")));
      assertFalse(runde.istOffen(konto("2")) || runde.mitSaldo(konto("2")) || runde.mitUmsatz(konto("2")));
   }

   @Test
   void sammelabrufHoltJedesKontoEinmal() throws Exception {
      AbrufRunde runde = new AbrufRunde(Map.of("1", new Auftrag(true, true), "2", new Auftrag(false, true)));
      runde.erledigt(konto("1"));
      assertFalse(runde.istOffen(konto("1")) || runde.mitSaldo(konto("1")));
      assertTrue(runde.istOffen(konto("2")) && runde.mitUmsatz(konto("2")));
      assertFalse(runde.mitSaldo(konto("2")));
   }

   @Test
   void zweiterAbrufHoltDasKontoErneut() throws Exception {
      Map<String, Auftrag> auftraege = Map.of("1", new Auftrag(true, true));
      new AbrufRunde(auftraege).erledigt(konto("1"));
      assertTrue(new AbrufRunde(auftraege).istOffen(konto("1")));
   }
}
