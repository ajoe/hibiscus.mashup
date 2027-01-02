/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.12): Tests für die Maskierung im Diagnose-Bericht. Alle Daten sind erfunden.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.diagnose;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class DiagnoseMaskierungTest {

   @ParameterizedTest(name = "{0}")
   @CsvSource(delimiter = '|', value = {
      // IBAN (Prüfziffer egal), mit und ohne Leerzeichen
      "IBAN DE89 3704 0044 0532 0130 00 gefunden | IBAN [IBAN] gefunden",
      "Konto DE89370400440532013000.             | Konto [IBAN].",
      // gekürzte IBAN aus der Kontobezeichnung
      "Konto Giro, IBAN DE8937..013000 [Musterbank] wird | Konto Giro, IBAN [IBAN] [Musterbank] wird",
      "Konto DE89 3704 … 3000 und DE89****3000    | Konto [IBAN] und [IBAN]",
      // API-Schlüssel
      "Bearer sk_rev_prod_Erfunden-123_abc        | Bearer [entfernt]",
      // E-Mail
      "Login als max.muster@example.org fehlgeschlagen | Login als [E-Mail] fehlgeschlagen",
      // Beträge in deutscher und englischer Schreibweise, auch als Double aus Java
      "Saldo 1.234,56 EUR                         | Saldo [Betrag] EUR",
      "Umsatz -12,5 gebucht                       | Umsatz [Betrag] gebucht",
      "givenSaldo=1234.5                          | givenSaldo=[Betrag]",
      // Konto- und Kartennummern ab 6 Ziffern, auch gruppiert
      "Karte 4111 1111 1111 1111 abgelehnt         | Karte [Nummer] abgelehnt",
      "Kontonummer 1234567890                     | Kontonummer [Nummer]",
      "Kunde 12-34-56                             | Kunde [Nummer]",
      // Kennung einer Anlage bei Raisin, auch in der Adresse der Seite
      "details/?depositId=ABC_111_222_333_444 lädt | details/?depositId=[Nummer] lädt",
      "Unterkonto ABC111222333444                 | Unterkonto [Nummer]",
   })
   void maskiert(String eingabe, String erwartet) {
      assertEquals(erwartet, DiagnoseMaskierung.maskieren(eingabe, null));
   }

   /** Versionen, Datum, Uhrzeit und kurze Zahlen bleiben lesbar – sie werden für die Fehlersuche gebraucht. */
   @ParameterizedTest(name = "{0}")
   @ValueSource(strings = {
      "Jameica 2.14.0, Hibiscus 2.14.0, Java 21.0.5",
      "[Wed Dec 16 12:51:36 CET 2026][ERROR][bg-task:Worker][de.derrichter.finance.websync.A.b] Text",
      "am 16.12.2026 um 12:51 Uhr",
      "Seite 3 von 12, Versuch 12345",
      "at de.derrichter.finance.websync.institute.n26.WebPull.run(WebPull.java:1234)",
   })
   void laesstStehen(String eingabe) {
      assertEquals(eingabe, DiagnoseMaskierung.maskieren(eingabe, null));
   }

   @Test
   void ersetztMitgegebeneWoerterNurAlsGanzesWort() {
      List<String> woerter = Arrays.asList("C:\\Users\\Erika Muster", "erika", "der", null, "", "ab");
      assertEquals(
         "Log in [entfernt]\\.jameica, [entfernt] meldet sich an, Erikastraße bleibt, de.derrichter bleibt, ab bleibt",
         DiagnoseMaskierung.maskieren(
            "Log in C:\\Users\\Erika Muster\\.jameica, ERIKA meldet sich an, Erikastraße bleibt, de.derrichter bleibt, ab bleibt",
            woerter
         )
      );
   }

   /** Der Ordner kann anders heißen als der angemeldete Benutzer (Issue #74). */
   @ParameterizedTest(name = "{0}")
   @CsvSource(delimiter = '|', value = {
      "userDataDir: C:\\Users\\erimu\\AppData\\Loca...}, x      | userDataDir: C:\\Users\\[entfernt]\\AppData\\Loca...}, x",
      "C:\\Users\\Erika Muster\\AppData                      | C:\\Users\\[entfernt]\\AppData",
      "C:\\\\Users\\\\erimu\\\\AppData                           | C:\\\\Users\\\\[entfernt]\\\\AppData",
      "Datei file:///home/erimu/Downloads/a.csv fehlt     | Datei file:///home/[entfernt]/Downloads/a.csv fehlt",
      "Ordner /Users/erimu fehlt                          | Ordner /Users/[entfernt] fehlt",
      "https://bank.example/home/start/umsatz             | https://bank.example/home/start/umsatz",
      "C:\\Users\\[entfernt]\\AppData                          | C:\\Users\\[entfernt]\\AppData",
   })
   void entferntNamenAusBenutzerordnern(String eingabe, String erwartet) {
      assertEquals(erwartet, DiagnoseMaskierung.maskieren(eingabe, null));
   }

   @Test
   void nullErgibtLeerenText() {
      assertEquals("", DiagnoseMaskierung.maskieren(null, List.of("x")));
   }
}
