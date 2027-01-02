/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Sortieren der abgerufenen Umsätze (neuester Tag zuerst, Reihenfolge
 * innerhalb eines Tages bleibt erhalten) und für SysUtils. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.TimeZone;
import org.junit.jupiter.api.Test;

class StatementWorkerTest {

   /** Umsatzzeile wie im Plugin: [Buchungsdatum, Valuta, Betrag, Saldo, …, Verwendungszweck an Stelle 6]. */
   @SuppressWarnings({"rawtypes", "unchecked"})
   private static ArrayList zeile(Date datum, String zweck) {
      return new ArrayList(Arrays.asList(datum, datum, "1.00", "0.00", "", "", zweck));
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static List<Object> zwecke(ArrayList liste) {
      List<Object> result = new ArrayList<>();
      for (Object z : liste) {
         result.add(((ArrayList)z).get(6));
      }
      return result;
   }

   @SuppressWarnings({"rawtypes", "unchecked"})
   private static String headerZelle(ArrayList liste, int zeile, int spalte) {
      return (String)((ArrayList)liste.get(zeile)).get(spalte);
   }

   @Test
   @SuppressWarnings({"rawtypes", "unchecked"})
   void neuesterTagZuerstReihenfolgeImTagBleibt() throws Exception {
      Date tag1 = SysUtils.getDate(2026, 11, 1);
      Date tag2 = SysUtils.getDate(2026, 11, 2);
      ArrayList umsaetze = new ArrayList(List.of(zeile(tag2, "A"), zeile(tag1, "B"), zeile(tag2, "C")));

      ArrayList sortiert = StatementWorker.sortBankArrayList(umsaetze, false, "");
      assertEquals(List.of("A", "C", "B"), zwecke(sortiert));
   }

   @Test
   @SuppressWarnings({"rawtypes", "unchecked"})
   void umgekehrteEingabe() throws Exception {
      Date tag1 = SysUtils.getDate(2026, 11, 1);
      Date tag2 = SysUtils.getDate(2026, 11, 2);
      ArrayList umsaetze = new ArrayList(List.of(zeile(tag2, "A"), zeile(tag1, "B"), zeile(tag2, "C")));

      ArrayList sortiert = StatementWorker.sortBankArrayList(umsaetze, true, "");
      assertEquals(List.of("C", "A", "B"), zwecke(sortiert));
   }

   @Test
   void zahlMitTausenderpunkt() {
      assertEquals(1234.56, SysUtils.getDoubleFromZahl("1.234,56"));
      assertEquals(-0.5, SysUtils.getDoubleFromZahl("-0,50"));
   }

   /** Fork 1.0.27: Charakterisierung des bisher locale- und zeitzonenabhängigen Auszugsdatums. */
   @Test
   @SuppressWarnings({"rawtypes", "unchecked"})
   void auszugsdatumVerwendetLocaleUndZeitzone() {
      Locale localeVorher = Locale.getDefault();
      TimeZone zeitzoneVorher = TimeZone.getDefault();
      try {
         TimeZone.setDefault(TimeZone.getTimeZone("UTC"));
         for (Locale locale : new Locale[]{Locale.UK, Locale.forLanguageTag("th-TH"), Locale.forLanguageTag("ja-JP-u-ca-japanese")}) {
            Locale.setDefault(locale);
            SimpleDateFormat format = new SimpleDateFormat();
            String vorAufruf = format.format(new Date());
            ArrayList header = StatementWorker.createBankArrayListHeader("Test", "000", 1.0, 1.0, 0.0, "", "", "");
            String nachAufruf = format.format(new Date());
            String auszugsdatum = headerZelle(header, 8, 1);
            assertTrue(auszugsdatum.equals(vorAufruf) || auszugsdatum.equals(nachAufruf), locale + ": " + auszugsdatum);
         }
      } finally {
         Locale.setDefault(localeVorher);
         TimeZone.setDefault(zeitzoneVorher);
      }
   }

   /** Monat wie bei java.util.Calendar ab 0 – die Aufrufer im Plugin ziehen deshalb 1 ab. */
   @Test
   void getDateMonatAbNull() throws Exception {
      assertEquals("01.12.2026", new java.text.SimpleDateFormat("dd.MM.yyyy").format(SysUtils.getDate(2026, 11, 1)));
   }

   /**
    * Zerlegt einen Text an Leerzeichen in Zeilen zu höchstens 27 Zeichen (bis 1.0.9 aus dem Original:
    * bis zu 28 Zeichen); die Methode wird im Plugin derzeit nicht aufgerufen.
    */
   @Test
   void verwendungszweckZerlegen() {
      String text = "Rechnung 4711 vom 01.12.2026 Kundennummer 0815 Vielen Dank fuer Ihren Einkauf";
      String[] teile = SysUtils.parse(text);
      assertTrue(teile.length > 1);
      for (String teil : teile) {
         assertTrue(teil.length() <= 27, "zu lang: " + teil);
      }
      assertEquals(text, String.join(" ", teile));
      assertEquals(0, SysUtils.parse("").length);
      assertEquals(List.of("kurz"), Arrays.asList(SysUtils.parse("kurz")));
   }
}
