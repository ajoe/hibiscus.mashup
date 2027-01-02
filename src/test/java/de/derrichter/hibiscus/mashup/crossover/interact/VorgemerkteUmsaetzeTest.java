/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Prüft Speichern und Ersetzen vorgemerkter Umsätze mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBService;
import de.willuhn.jameica.hbci.messaging.ImportMessage;
import de.willuhn.jameica.hbci.messaging.ObjectDeletedMessage;
import de.willuhn.jameica.hbci.messaging.SaldoMessage;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.rmi.Umsatz;
import de.willuhn.jameica.messaging.Message;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VorgemerkteUmsaetzeTest {
   private final List<Map<String, Object>> gespeichert = new ArrayList<>();
   private final Map<String, Object> kontodaten = new HashMap<>();
   private final List<Message> nachrichten = new ArrayList<>();
   private final Konto konto = ersatz(Konto.class, (proxy, methode, args) -> switch (methode.getName()) {
      case "getUmsaetze" -> umsaetze();
      case "store" -> null;
      default -> feld(kontodaten, methode.getName(), args);
   });
   private final DBService datenbank = ersatz(DBService.class, (proxy, methode, args) -> umsatz(new HashMap<>()));

   private static <T> T ersatz(Class<T> art, InvocationHandler verhalten) {
      return art.cast(Proxy.newProxyInstance(VorgemerkteUmsaetzeTest.class.getClassLoader(), new Class<?>[]{art}, verhalten));
   }

   private static Object feld(Map<String, Object> daten, String methode, Object[] args) {
      String name = methode.substring(3);
      if (methode.startsWith("set")) {
         daten.put(name, args[0]);
         return null;
      }
      return daten.get(name);
   }

   private Umsatz umsatz(Map<String, Object> daten) {
      return ersatz(Umsatz.class, (proxy, methode, args) -> switch (methode.getName()) {
         case "store" -> {
            gespeichert.add(daten);
            yield null;
         }
         case "delete" -> {
            gespeichert.remove(daten);
            yield null;
         }
         case "hasFlag" -> ((Integer)daten.get("Flags") & (Integer)args[0]) != 0;
         default -> feld(daten, methode.getName(), args);
      });
   }

   private DBIterator<?> umsaetze() {
      Iterator<Map<String, Object>> alle = new ArrayList<>(gespeichert).iterator();
      return ersatz(DBIterator.class, (proxy, methode, args) -> "hasNext".equals(methode.getName()) ? alle.hasNext() : umsatz(alle.next()));
   }

   private static Umsatztabelle.Buchung buchung(int tag, String betrag, String zweck) {
      LocalDate datum = LocalDate.of(2026, 12, tag);
      return new Umsatztabelle.Buchung(datum, datum, new BigDecimal(betrag), "Kauf", zweck, "", "");
   }

   @BeforeEach
   void bestand() {
      gespeichert.add(new HashMap<>(Map.of("Flags", Umsatz.FLAG_CHECKED, "Betrag", -20.0, "Zweck", "gebucht")));
      kontodaten.putAll(Map.of("Saldo", -20.0, "SaldoDatum", new Date(0L)));
   }

   @Test
   void speichertUndErsetztNurVorgemerkte() throws Exception {
      VorgemerkteUmsaetze.speichere(konto, List.of(buchung(28, "-5.10", "Tankstelle"), buchung(27, "-0.2", "x".repeat(300))), datenbank, nachrichten::add);

      assertEquals(List.of("gebucht", "x".repeat(255), "Tankstelle"), gespeichert.stream().map(u -> u.get("Zweck")).toList());
      assertEquals(Umsatz.FLAG_NOTBOOKED, gespeichert.get(2).get("Flags"));
      assertEquals(0.0, gespeichert.get(2).get("Saldo"));
      assertEquals(-25.3, kontodaten.get("Saldo"));
      assertEquals(List.of(ImportMessage.class, ImportMessage.class, SaldoMessage.class), nachrichten.stream().map(Object::getClass).toList());

      nachrichten.clear();
      gespeichert.get(2).put("Flags", Umsatz.FLAG_NOTBOOKED | Umsatz.FLAG_CHECKED);
      VorgemerkteUmsaetze.entferne(konto, nachrichten::add);

      assertEquals(List.of("gebucht"), gespeichert.stream().map(u -> u.get("Zweck")).toList());
      assertEquals(-20.0, kontodaten.get("Saldo"));
      assertEquals(List.of(ObjectDeletedMessage.class, ObjectDeletedMessage.class), nachrichten.stream().map(Object::getClass).toList());
   }

   @Test
   void laesstDenKontostandAufWunschUnveraendert() throws Exception {
      VorgemerkteUmsaetze.lege(konto, List.of(buchung(28, "-5.10", "Tankstelle")), datenbank, nachrichten::add);

      assertEquals(2, gespeichert.size());
      assertEquals(-20.0, kontodaten.get("Saldo"));
      assertEquals(new BigDecimal("-5.1"), VorgemerkteUmsaetze.loesche(konto, nachrichten::add).stripTrailingZeros());
      assertEquals(1, gespeichert.size());
      assertEquals(-20.0, kontodaten.get("Saldo"));
   }

   @Test
   void laesstDasKontoOhneVorgemerkteUnveraendert() throws Exception {
      VorgemerkteUmsaetze.entferne(konto, nachrichten::add);
      VorgemerkteUmsaetze.speichere(konto, List.of(), datenbank, nachrichten::add);

      assertEquals(1, gespeichert.size());
      assertEquals(-20.0, kontodaten.get("Saldo"));
      assertTrue(nachrichten.isEmpty());
   }
}
