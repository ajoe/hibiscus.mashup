/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.28): Ordnet mehrere CSV-Dateien von American Express den Karten zu. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.americanexpress;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Zu welcher Karte eine Datei gehört, steht nur in Dateien mit allen Details (Spalten „Konto #“ und „Betreff“). */
public final class Kartendateien {
   private Kartendateien() {
   }

   /**
    * Jede Datei zählt für sich: Die Umsätze einer Karte ohne Konto in Hibiscus kommen nur dann zu dieser Karte, wenn beide in derselben Datei
    * stehen, also bei Haupt- und Partnerkarte.
    *
    * @param eigeneKonten Endziffern der anderen Amex-Karten in Hibiscus
    * @return die Umsätze der Karte aus allen Dateien; überschneiden sich die Zeiträume, kommt keiner doppelt
    */
   public static List<Umsatztabelle.Buchung> umsaetze(List<Path> dateien, String karte, Set<String> eigeneKonten) throws IOException {
      if (dateien.size() == 1) {
         return UmsatzCsv.fuerKarte(UmsatzCsv.lies(dateien.get(0)), karte, eigeneKonten);
      }
      Map<Umsatztabelle.Buchung, Integer> anzahl = new LinkedHashMap<>();
      boolean gefunden = false;
      for (Path datei : dateien) {
         List<UmsatzCsv.Zeile> zeilen = UmsatzCsv.lies(datei);
         if (!zeilen.isEmpty() && !mitDetails(zeilen)) {
            throw new IllegalArgumentException("Mehrere Dateien auf einmal gehen nur, wenn sie mit allen Details heruntergeladen sind");
         }
         if (enthaelt(zeilen, karte)) {
            gefunden = true;
            Map<Umsatztabelle.Buchung, Integer> hier = new LinkedHashMap<>();
            UmsatzCsv.fuerKarte(zeilen, karte, eigeneKonten).forEach(buchung -> hier.merge(buchung, 1, Integer::sum));
            hier.forEach((buchung, mal) -> anzahl.merge(buchung, mal, Math::max)); // zwei gleiche Käufe in einer Datei bleiben zwei
         }
      }
      if (!gefunden) {
         throw new IllegalArgumentException("Die Dateien enthalten keinen Umsatz der Karte dieses Kontos. Bitte Karte und Zeitraum prüfen");
      }
      List<Umsatztabelle.Buchung> umsaetze = new ArrayList<>();
      anzahl.forEach((buchung, mal) -> umsaetze.addAll(Collections.nCopies(mal, buchung)));
      umsaetze.sort(Comparator.comparing(Umsatztabelle.Buchung::datum).reversed());
      return umsaetze;
   }

   /** @return die Dateien mit allen Details, in denen die Karte vorkommt; unlesbare fehlen */
   public static List<Path> mitKarte(List<Path> dateien, String karte) {
      return dateien.stream().filter(datei -> enthaelt(liesWennMoeglich(datei), karte)).toList();
   }

   /** @return die seit dem Zeitpunkt gespeicherten Amex-Dateien mit allen Details, nach Namen; halb geladene und fremde Dateien fehlen */
   public static List<Path> neue(Path ordner, Instant seit) {
      List<Path> dateien = new ArrayList<>();
      if (!Files.isDirectory(ordner)) {
         return dateien;
      }
      try (DirectoryStream<Path> inhalt = Files.newDirectoryStream(ordner, "*.{csv,CSV}")) {
         for (Path datei : inhalt) {
            if (!Files.getLastModifiedTime(datei).toInstant().isBefore(seit) && mitDetails(liesWennMoeglich(datei))) {
               dateien.add(datei);
            }
         }
      } catch (IOException nichtLesbar) {
         return List.of(); // z. B. kein Zugriff auf den Ordner; der Nutzer wählt dann selbst
      }
      Collections.sort(dateien);
      return dateien;
   }

   private static List<UmsatzCsv.Zeile> liesWennMoeglich(Path datei) {
      try {
         return UmsatzCsv.lies(datei);
      } catch (IOException | IllegalArgumentException keineUmsatzdatei) {
         return List.of();
      }
   }

   private static boolean enthaelt(List<UmsatzCsv.Zeile> zeilen, String karte) {
      return mitDetails(zeilen) && zeilen.stream().anyMatch(zeile -> zeile.karte().equals(karte));
   }

   private static boolean mitDetails(List<UmsatzCsv.Zeile> zeilen) {
      return zeilen.stream().anyMatch(zeile -> !zeile.karte().isEmpty() && !zeile.buchung().nummer().isEmpty());
   }
}
