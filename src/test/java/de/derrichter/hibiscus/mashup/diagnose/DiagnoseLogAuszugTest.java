/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.12): Tests für den Log-Auszug im Diagnose-Bericht und den Berichtstext. Alle Daten sind
 * erfunden. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md
 * und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class DiagnoseLogAuszugTest {
   private static final String ZEIT = "[Wed Dec 16 12:51:36 CET 2026]";

   private static String zeile(String stufe, String quelle, String text) {
      return ZEIT + "[" + stufe + "][bg-task:Worker][" + quelle + "] " + text;
   }

   @Test
   void warnungenBeimSpeichernDesPassworts() {
      String wallet = "de.willuhn.jameica.security.WalletFormat.setXmlProperty";
      List<String> log = List.of(
         zeile("WARN", "de.derrichter.hibiscus.mashup.X.y", "wichtig"),
         zeile("WARN", wallet, "xml feature not supported"),
         "org.xml.sax.SAXNotRecognizedException: Property is not recognized.",
         "\tat de.derrichter.hibiscus.mashup.crossover.interact.Auth.resetPassword(Auth.java:1)"
      );

      assertEquals(List.of(ZEIT + "[WARN][de.derrichter.hibiscus.mashup.X.y] wichtig"), DiagnoseLogAuszug.auszug(log, 1));
   }

   @Test
   void nurWarnungenUndFehlerDesPluginsMitGekuerztemStacktrace() {
      List<String> log = List.of(
         zeile("INFO", "de.derrichter.finance.websync.A.b", "Abruf gestartet"),
         zeile("WARN", "de.willuhn.jameica.Foo.bar", "fremde Warnung"),
         zeile("ERROR", "de.derrichter.finance.websync.institute.n26.WebPull.run", "Abruf fehlgeschlagen"),
         "java.lang.IllegalStateException: Element fehlt",
         "\tat org.openqa.selenium.remote.RemoteWebDriver.findElement(RemoteWebDriver.java:1)",
         "\tat org.openqa.selenium.support.ui.FluentWait.until(FluentWait.java:2)",
         "\tat de.derrichter.finance.websync.institute.n26.WebPull.run(WebPull.java:3)",
         "\tat java.base/java.lang.Thread.run(Thread.java:4)",
         "Caused by: java.io.IOException: Verbindung weg",
         "\tat sun.nio.ch.Net.connect(Net.java:5)",
         "\tat sun.nio.ch.Net.connect0(Net.java:6)",
         "",
         zeile("INFO", "de.derrichter.finance.websync.A.b", "Abruf beendet"),
         zeile("WARN", "de.derrichter.hibiscus.mashup.X.y", "zweite Warnung")
      );

      List<String> auszug = DiagnoseLogAuszug.auszug(log, 10);

      assertEquals(2, auszug.size());
      assertEquals(
         String.join("\n",
            ZEIT + "[ERROR][de.derrichter.finance.websync.institute.n26.WebPull.run] Abruf fehlgeschlagen",
            "java.lang.IllegalStateException: Element fehlt",
            "\tat org.openqa.selenium.remote.RemoteWebDriver.findElement(RemoteWebDriver.java:1)",
            "\tat de.derrichter.finance.websync.institute.n26.WebPull.run(WebPull.java:3)",
            "Caused by: java.io.IOException: Verbindung weg",
            "\tat sun.nio.ch.Net.connect(Net.java:5)",
            "\t… 3 weitere Zeilen"),
         auszug.get(0)
      );
      assertEquals(ZEIT + "[WARN][de.derrichter.hibiscus.mashup.X.y] zweite Warnung", auszug.get(1));
   }

   /** Fehler beim Abruf protokolliert meist Hibiscus; sie gehören dazu, wenn der Stacktrace durch das Plugin läuft. */
   @Test
   void fremderFehlerMitPluginImStacktrace() {
      List<String> log = List.of(
         zeile("ERROR", "de.willuhn.jameica.hbci.synchronize.SynchronizeSession.run", "Synchronisierung fehlgeschlagen"),
         "java.rmi.RemoteException: Abruf abgebrochen",
         "\tat de.derrichter.hibiscus.mashup.crossover.websync.institute.n26.Collector.run(Collector.java:7)",
         "\tat de.willuhn.jameica.hbci.synchronize.SynchronizeSession.run(SynchronizeSession.java:8)",
         zeile("ERROR", "de.willuhn.jameica.services.Foo.bar", "ohne Bezug zum Plugin"),
         "java.lang.IllegalStateException: anderes Problem",
         "\tat de.willuhn.jameica.services.Foo.bar(Foo.java:9)"
      );

      assertEquals(List.of(String.join("\n",
         ZEIT + "[ERROR][de.willuhn.jameica.hbci.synchronize.SynchronizeSession.run] Synchronisierung fehlgeschlagen",
         "java.rmi.RemoteException: Abruf abgebrochen",
         "\tat de.derrichter.hibiscus.mashup.crossover.websync.institute.n26.Collector.run(Collector.java:7)",
         "\t… 1 weitere Zeile")),
         DiagnoseLogAuszug.auszug(log, 10));
   }

   @Test
   void nurDieNeuestenEintraege() {
      List<String> log = new ArrayList<>();
      for (int i = 1; i <= 30; i++) {
         log.add(zeile("ERROR", "de.derrichter.A.b", "Fehler " + i));
      }

      List<String> auszug = DiagnoseLogAuszug.auszug(log, 3);

      assertEquals(List.of(
         ZEIT + "[ERROR][de.derrichter.A.b] Fehler 28",
         ZEIT + "[ERROR][de.derrichter.A.b] Fehler 29",
         ZEIT + "[ERROR][de.derrichter.A.b] Fehler 30"), auszug);
   }

   @Test
   void langerStacktraceWirdBegrenzt() {
      List<String> log = new ArrayList<>();
      log.add(zeile("ERROR", "de.derrichter.A.b", "tief"));
      log.add("java.lang.StackOverflowError");
      for (int i = 0; i < 40; i++) {
         log.add("\tat de.derrichter.A.b(A.java:" + i + ")");
      }

      String eintrag = DiagnoseLogAuszug.auszug(log, 1).get(0);

      assertEquals(DiagnoseLogAuszug.MAX_STACK_ZEILEN + 2, eintrag.split("\n").length);
      assertTrue(eintrag.endsWith("\t… 29 weitere Zeilen"), eintrag);
   }

   @Test
   void berichtNenntAlleAbschnitte() {
      Map<String, String> umgebung = new LinkedHashMap<>();
      umgebung.put("Hibiscus.Mashup", "1.0.12");
      umgebung.put("Java", "21");

      String bericht = DiagnoseBericht.text("16.12.2026 14:00", umgebung, List.of("BLZ 10000000, Girokonto, letzter Saldo nie"), List.of("Institut: Beispielbank"),
         List.of("Abruf vom X\nSchritt 1", "Abruf vom Y\nSchritt 2"), List.of());

      assertTrue(bericht.startsWith("Diagnose-Bericht Hibiscus.Mashup (erstellt 16.12.2026 14:00)\n"), bericht);
      assertTrue(bericht.contains("\n== Umgebung\nHibiscus.Mashup: 1.0.12\nJava: 21\n"), bericht);
      assertTrue(bericht.contains("\n== Mashup-Konten (1)\nBLZ 10000000, Girokonto, letzter Saldo nie\n"), bericht);
      assertTrue(bericht.contains("\n== Letzte Abrufe ohne Fehlermeldung (2)\nAbruf vom X\nSchritt 1\n\nAbruf vom Y\nSchritt 2\n"), bericht);
      assertTrue(bericht.endsWith("\n== Warnungen und Fehler des Plugins aus jameica.log (0)\nkeine\n"), bericht);
   }
}
