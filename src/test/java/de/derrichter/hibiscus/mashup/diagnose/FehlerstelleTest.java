/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.19): Tests für die Beschreibung eines Fehlers, die Schritte des Abrufs und die Melde-Adressen (erfundene Daten).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.aufbau.Anonym;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FehlerstelleTest {
   private static final String JOB = "de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeJobKontoauszug.execute";
   private static final String INSTITUT = "de.derrichter.finance.websync.institute.beispiel.WebPull.getTransData";

   private static String zeile(String zeit, String stufe, String quelle, String text) {
      return "[Wed Dec 16 " + zeit + " CET 2026][" + stufe + "][bg-task:Worker][" + quelle + "] " + text;
   }

   @Test
   void schritteSeitBeginnDesLetztenAbrufs() {
      List<String> log = List.of(
         zeile("12:00:00", "INFO", JOB, "Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: X"),
         zeile("12:00:01", "INFO", INSTITUT, "alter Abruf"),
         zeile("12:10:00", "INFO", JOB, "Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: X"),
         zeile("12:10:01", "INFO", "de.willuhn.jameica.Foo.bar", "fremd"),
         zeile("12:10:02", "DEBUG", INSTITUT, "Einzelheit"),
         zeile("12:10:03", "INFO", INSTITUT, "Seite: https://bank.example.org/a?sitzung=geheim (offen)"),
         zeile("12:10:04", "INFO", INSTITUT, "Passwort-Reset zur Anmeldekennung erik*******"),
         zeile("12:10:05", "WARN", INSTITUT, "kein Saldo"),
         "\tat de.derrichter.finance.X.y(X.java:1)"
      );
      List<String> schritte = DiagnoseLogAuszug.schritte(log, 10);
      assertEquals(3, schritte.size(), schritte.toString());
      assertEquals("12:10:03 Seite: https://bank.example.org/a?… (offen)", schritte.get(1));
      assertEquals("12:10:05 WARN kein Saldo", schritte.get(2));
      assertEquals(1, DiagnoseLogAuszug.schritte(log, 1).size());
   }

   private static List<String> abruf(String stunde, String... meldungen) {
      List<String> log = new ArrayList<>();
      log.add(zeile(stunde + ":00:00", "INFO", JOB, "Synchronisierung der 'Umsätze/Kontoauszug' gestartet über Backend: X"));
      for (String meldung : meldungen) {
         log.add(zeile(stunde + ":00:01", "INFO", INSTITUT, meldung));
      }
      return log;
   }

   @Test
   void gelungeneAbrufeOhneFehlgeschlagene() {
      List<String> log = new ArrayList<>(abruf("10", "erster", "Ergebnis des Sync: Keine neuen Umsätze vorhanden"));
      log.addAll(abruf("11", "gescheitert"));
      log.addAll(abruf("12", "zweiter", "Ergebnis des Sync: Es wurden drei Umsätze übernommen"));
      log.add(zeile("13:00:00", "INFO", "de.derrichter.hibiscus.mashup.HibiscusMashup.init", "Neustart"));

      List<String> abrufe = DiagnoseLogAuszug.gelungeneAbrufe(log, 5, 40);

      assertEquals(2, abrufe.size(), abrufe.toString());
      assertTrue(abrufe.get(0).startsWith("Abruf vom Wed Dec 16 10:00:00 CET 2026\n") && abrufe.get(0).contains("erster"), abrufe.get(0));
      assertTrue(abrufe.get(1).endsWith("12:00:01 zweiter\n12:00:01 Ergebnis des Sync: Es wurden drei Umsätze übernommen"), abrufe.get(1));
      assertEquals(List.of(abrufe.get(1)), DiagnoseLogAuszug.gelungeneAbrufe(log, 1, 40));
      assertEquals(List.of(), DiagnoseLogAuszug.gelungeneAbrufe(abruf("11", "gescheitert"), 5, 40));
   }

   @Test
   void einzelneUmsaetzeZusammengefasstUndKontobezeichnungEntfernt() {
      String abruf = DiagnoseLogAuszug.gelungeneAbrufe(abruf(
         "12", "Konto 'Haushalt Tante Erna, Beispielbank wird synchronisiert ...", "[s3] Speichere Umsatz aus Original-Zeile 3. des Kontoauszuges ... vom Tag Montag",
         "[s3] Speichere Umsatz aus Original-Zeile 2. des Kontoauszuges ... vom Tag Dienstag", "Fusion: Umsatz aus Original-Zeile 1. des Kontoauszuges wurde fusioniert ...",
         "Ergebnis des Sync: Es wurden zwei Umsätze übernommen"
      ), 5, 40).get(0);

      assertTrue(abruf.endsWith("12:00:01 Konto … wird synchronisiert ...\n12:00:01 Speichere Umsatz: 2-mal\n12:00:01 Fusion: Umsatz: 1-mal\n"
         + "12:00:01 Ergebnis des Sync: Es wurden zwei Umsätze übernommen"), abruf);
   }

   /** Der Zeitraum steht am Anfang und das Ergebnis am Ende, beides muss auch bei vielen Schritten stehen bleiben. */
   @Test
   void langerAbrufBehaeltAnfangUndEnde() {
      List<String> meldungen = new ArrayList<>(List.of("Suche Umsätze im Zeitraum vom 01.12.2026 bis 16.12.2026"));
      IntStream.range(0, 100).forEach(i -> meldungen.add("Schritt " + i));
      meldungen.add("Ergebnis des Sync: Keine neuen Umsätze vorhanden");

      String[] zeilen = DiagnoseLogAuszug.gelungeneAbrufe(abruf("12", meldungen.toArray(new String[0])), 5, 40).get(0).split("\n");

      assertEquals(42, zeilen.length); // Zeitpunkt, 40 Schritte und der Hinweis auf die ausgelassenen
      assertEquals("12:00:01 Suche Umsätze im Zeitraum vom 01.12.2026 bis 16.12.2026", zeilen[2]);
      assertEquals("… 63 Schritte ausgelassen", zeilen[11]);
      assertTrue(zeilen[41].contains("Ergebnis des Sync"), zeilen[41]);
   }

   @Test
   void neuesteDateiOhneInhalte(@TempDir Path ordner) throws IOException {
      Anonym anonym = new Anonym(List.of("Beispielbank"), List.of());
      assertEquals("Keine Datei heruntergeladen", Fehlerstelle.datei(anonym, ordner.resolve("fehlt").toString(), ordner.toString()));

      Files.writeString(ordner.resolve("umsaetze.csv"), "Datum;Betrag;Verwendungszweck\n16.12.2026;-12,34;Geschenk Erna\n");
      String text = Fehlerstelle.datei(anonym, ordner.resolve("fehlt").toString(), ordner.toString());
      assertTrue(text.contains("Datum;Betrag;Verwendungszweck"), text);
      assertFalse(text.contains("Erna") || text.contains("12,34") || text.contains("16.12.2026"), text);
   }

   @Test
   void beschreibungOhneNamenUndStacktrace() {
      String text = Fehlerstelle.beschreibe(
         "27.12.2026 10:00:00", "Beispielbank, BLZ 10000000", "chrome 159.0", "Konto von Erika Beispielfrau fehlt\n\tat de.derrichter.X.y(X.java:1)",
         List.of("10:00:00 Anmeldung für Erika"), "Seite https://bank.example.org/", List.of("Erika", "Beispielfrau")
      );
      assertFalse(text.contains("Erika") || text.contains("Beispielfrau") || text.contains("X.java"), text);
      assertTrue(text.contains("Institut: Beispielbank") && text.contains("Browser: chrome 159.0") && text.contains("Seite https://bank.example.org/"), text);
   }

   @Test
   void meldeAdressen() {
      Map<String, String> umgebung = Map.of("Hibiscus.Mashup", "1.0.19 (Build 1)", "Jameica", "2.14.0", "Hibiscus", "2.14.0", "Java", "21", "Betriebssystem", "Windows 11");
      String neu = MeldeAdresse.neu("Raisin (früher WeltSparen)", umgebung);
      assertTrue(neu.startsWith("https://github.com/ajoe/hibiscus.mashup/issues/new?template=fehler.yml&title=%5BRaisin+"), neu);
      assertTrue(neu.contains("&plugin=1.0.19+%28Build+1%29&umgebung=Jameica+2.14.0%2C+Hibiscus+2.14.0"), neu);
      assertFalse(MeldeAdresse.neu("", umgebung).contains("institut="));
      assertEquals("https://github.com/ajoe/hibiscus.mashup/issues?q=is%3Aissue+Raisin", MeldeAdresse.vorhandene("Raisin (früher WeltSparen)"));
      assertEquals("https://github.com/ajoe/hibiscus.mashup/issues", MeldeAdresse.vorhandene(""));
   }
}
