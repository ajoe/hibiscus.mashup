/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Auswertung der Umsätze der Consors Finanz (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class UmsatzdatenTest {
   private static final LocalDate VON = LocalDate.of(2026, 1, 1);
   private static final LocalDate BIS = LocalDate.of(2026, 12, 31);
   private static final String KAUF = umsatz("BOOKED", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9), "-1234.5", "BEISPIELMARKT 09.12. 1234.50\\n09.12.2026 18:33 K&amp;K<br>STADT");
   private static final String ZAHLUNG = umsatz("BOOKED", LocalDate.of(2026, 11, 2), LocalDate.of(2026, 11, 2), "50", "Zahlung");
   private static final String OFFEN = umsatz("PENDING", LocalDate.of(2026, 12, 11), LocalDate.of(2026, 12, 11), "-7", "Tankstelle");

   private static String umsatz(String status, LocalDate datum, LocalDate valuta, String betrag, String text) {
      return "{'status':'" + status + "','type':'DEBIT','timestamp':0,'bookingDate':" + millisekunden(datum) + ",'valutaDate':" + millisekunden(valuta) + ",'amount':" + betrag
         + ",'description':'" + text + "'}";
   }

   private static long millisekunden(LocalDate tag) {
      return tag.atStartOfDay(ZoneId.of("Europe/Berlin")).toInstant().toEpochMilli();
   }

   private static JSONArray liste(String... umsaetze) {
      return new JSONArray("[" + String.join(",", umsaetze) + "]");
   }

   @Test
   void liestNurGebuchteUmsaetze() throws Exception {
      JSONArray umsaetze = liste(OFFEN, KAUF, ZAHLUNG);

      List<Umsatzdaten.Buchung> gebucht = Umsatzdaten.gebuchte(umsaetze, VON, BIS);

      assertEquals(2, gebucht.size());
      assertEquals(
         new Umsatzdaten.Buchung(
            LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 9), new BigDecimal("-1234.5"), "BEISPIELMARKT 09.12. 1234.50 09.12.2026 18:33 K&K STADT"
         ),
         gebucht.get(0)
      );
      assertEquals(1, Umsatzdaten.vorgemerkte(umsaetze));
      assertEquals(List.of(), Umsatzdaten.gebuchte(liste(), VON, BIS));
   }

   @Test
   void ordnetNeuesteZuerstUndHaeltDieReihenfolgeEinesTages() throws Exception {
      String morgens = umsatz("BOOKED", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10), "-1", "morgens");
      String abends = umsatz("BOOKED", LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 10), "-2", "abends");
      List<String> erwartet = List.of("abends", "morgens", "Zahlung");

      assertEquals(erwartet, Umsatzdaten.gebuchte(liste(abends, morgens, ZAHLUNG), VON, BIS).stream().map(Umsatzdaten.Buchung::zweck).toList());
      assertEquals(erwartet, Umsatzdaten.gebuchte(liste(ZAHLUNG, morgens, abends), VON, BIS).stream().map(Umsatzdaten.Buchung::zweck).toList());
   }

   @Test
   void begrenztAufDenZeitraum() throws Exception {
      assertEquals(1, Umsatzdaten.gebuchte(liste(KAUF, ZAHLUNG), LocalDate.of(2026, 11, 3), BIS).size());
      assertEquals(2, Umsatzdaten.gebuchte(liste(KAUF, ZAHLUNG), LocalDate.of(2026, 11, 2), LocalDate.of(2026, 12, 10)).size());
   }

   @Test
   void nimmtOhneValutaDenBuchungstag() throws Exception {
      JSONObject ohneValuta = new JSONObject(KAUF).put("valutaDate", JSONObject.NULL);

      assertEquals(LocalDate.of(2026, 12, 10), Umsatzdaten.gebuchte(new JSONArray().put(ohneValuta), VON, BIS).get(0).valuta());
   }

   @Test
   void brichtBeiUnlesbarenWertenAb() {
      for (String feld : List.of("amount", "bookingDate")) {
         JSONArray unlesbar = new JSONArray().put(new JSONObject(ZAHLUNG)).put(new JSONObject(KAUF).put(feld, "offen"));
         assertTrue(assertThrows(Exception.class, () -> Umsatzdaten.gebuchte(unlesbar, VON, BIS)).getMessage().contains("(Nummer 2)"), feld);
      }
   }

   @Test
   void erkenntDasKontoDerSitzung() {
      JSONObject sitzung = new JSONObject("{'accountNumber':'12345678','iban':'DE00 7002 0300 0012 3456 78'}");

      assertTrue(Umsatzdaten.gehoertZu(sitzung, "12345678"));
      assertTrue(Umsatzdaten.gehoertZu(sitzung, "0012345678"));
      assertTrue(Umsatzdaten.gehoertZu(new JSONObject("{'iban':'DE00700203000012345678'}"), "12345678"));
      assertFalse(Umsatzdaten.gehoertZu(sitzung, "12345679"));
      assertFalse(Umsatzdaten.gehoertZu(sitzung, "678"));
      assertFalse(Umsatzdaten.gehoertZu(sitzung, null));
      assertTrue(Umsatzdaten.gehoertZu(new JSONObject(), "12345678"));
   }

   @Test
   void bautDieTabelle() throws Exception {
      ArrayList<ArrayList<Object>> tabelle = Umsatzdaten.alsTabelle(Umsatzdaten.gebuchte(liste(KAUF, ZAHLUNG), VON, BIS));

      assertEquals(20, tabelle.get(0).size());
      assertEquals(-1234.5, tabelle.get(0).get(2));
      assertEquals("Belastung", tabelle.get(0).get(5));
      assertEquals("Gutschrift", tabelle.get(1).get(5));
      assertEquals("Zahlung", tabelle.get(1).get(6));
      assertEquals(2, tabelle.get(1).get(18));
      assertEquals(Boolean.FALSE, tabelle.get(1).get(19));
   }
}
