/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Tests für mehrere CSV-Dateien von American Express (erfundene Daten). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.americanexpress;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle.Buchung;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class KartendateienTest {
   private static final String EINS = "11111";
   private static final String ZWEI = "22222";
   private static final String OHNE_KONTO = "33333";

   @TempDir
   private Path ordner;

   private static String umsatz(int tag, String karte, String nummer) {
      return "0" + tag + "/09/2026,LADEN,-" + karte + ",\"5,00\",'" + nummer + "'\n";
   }

   private Path datei(String name, String... umsaetze) throws IOException {
      return Files.writeString(this.ordner.resolve(name), "Datum,Beschreibung,Konto #,Betrag,Betreff\n" + String.join("", umsaetze));
   }

   private static List<String> nummern(List<Path> dateien, String karte, Set<String> andere) throws IOException {
      return Kartendateien.umsaetze(dateien, karte, andere).stream().map(Buchung::nummer).toList();
   }

   @Test
   void jedeKarteBekommtNurIhreUmsaetze() throws IOException {
      List<Path> dateien = List.of(datei("a.csv", umsatz(3, EINS, "R1")), datei("b.csv", umsatz(4, ZWEI, "R2")), datei("c.csv", umsatz(5, OHNE_KONTO, "R3")));

      assertEquals(List.of("R1"), nummern(dateien, EINS, Set.of(ZWEI)), "Die dritte Karte hat kein Konto und darf nicht hier landen");
      assertEquals(List.of("R2"), nummern(dateien, ZWEI, Set.of(EINS)));
      assertEquals(List.of(dateien.get(1)), Kartendateien.mitKarte(dateien, ZWEI));
   }

   @Test
   void partnerkarteOhneKontoBleibtBeiDerHauptkarte() throws IOException {
      List<Path> dateien = List.of(datei("a.csv", umsatz(3, EINS, "R1"), umsatz(2, OHNE_KONTO, "R3")), datei("b.csv", umsatz(4, ZWEI, "R2")));
      assertEquals(List.of("R1", "R3"), nummern(dateien, EINS, Set.of(ZWEI)));
   }

   @Test
   void ueberschneidungenKommenNichtDoppeltGleicheKaeufeSchon() throws IOException {
      List<Path> dateien = List.of(
         datei("alt.csv", umsatz(3, EINS, "R2"), umsatz(3, EINS, "R2"), umsatz(1, EINS, "R1")), datei("neu.csv", umsatz(5, EINS, "R3"), umsatz(3, EINS, "R2"))
      );
      assertEquals(List.of("R3", "R2", "R2", "R1"), nummern(dateien, EINS, Set.of()));
   }

   @Test
   void mehrereDateienBrauchenAlleDetails() throws IOException {
      Path kurz = Files.writeString(this.ordner.resolve("kurz.csv"), "Datum,Beschreibung,Betrag\n03/09/2026,LADEN,\"5,00\"\n");
      Path lang = datei("lang.csv", umsatz(3, EINS, "R1"));

      assertEquals(1, Kartendateien.umsaetze(List.of(kurz), EINS, Set.of()).size());
      assertTrue(assertThrows(IllegalArgumentException.class, () -> Kartendateien.umsaetze(List.of(kurz, lang), EINS, Set.of())).getMessage().contains("allen Details"));
      assertTrue(Kartendateien.mitKarte(List.of(kurz), EINS).isEmpty());
      List<Path> beide = List.of(lang, datei("leer.csv"));
      assertEquals(List.of("R1"), nummern(beide, EINS, Set.of()));
      assertTrue(assertThrows(IllegalArgumentException.class, () -> Kartendateien.umsaetze(beide, ZWEI, Set.of())).getMessage().contains("keinen Umsatz"));
   }

   @Test
   void findetNurNeueVollstaendigeAmexDateien() throws IOException {
      Instant beginn = Instant.now().minusSeconds(60);
      Path neu = datei("activity (1).csv", umsatz(3, EINS, "R1"));
      Files.setLastModifiedTime(datei("activity.csv", umsatz(3, EINS, "R1")), FileTime.from(beginn.minusSeconds(60)));
      datei("bild.txt", umsatz(3, EINS, "R1"));
      Files.writeString(this.ordner.resolve("fremd.csv"), "Name;Ort\nA;B\n");
      Files.writeString(this.ordner.resolve("halb.csv"), "Datum,Beschreibung,Konto #,Betrag,Betreff\n03/09/2026,\"LAD");

      assertEquals(List.of(neu), Kartendateien.neue(this.ordner, beginn));
      assertTrue(Kartendateien.neue(this.ordner.resolve("fehlt"), beginn).isEmpty());
   }
}
