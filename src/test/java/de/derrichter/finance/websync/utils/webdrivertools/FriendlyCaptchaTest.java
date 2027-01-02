/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.14): Tests für die reinen Hilfsfunktionen der Anti-Roboter-Prüfung
 * (Friendly Captcha) - Lösung am Feldwert erkennen und Widget-Zustände lesen.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import org.junit.jupiter.api.Test;

class FriendlyCaptchaTest {

   @Test
   void loesungErkennen() {
      assertFalse(FriendlyCaptcha.istGeloest(null), "kein Wert ist keine Lösung");
      assertFalse(FriendlyCaptcha.istGeloest(""), "leerer Wert ist keine Lösung");
      assertFalse(FriendlyCaptcha.istGeloest("   "), "nur Leerzeichen ist keine Lösung");
      assertFalse(FriendlyCaptcha.istGeloest(".UNACTIVATED"), "Platzhalter für wartende Prüfung");
      assertFalse(FriendlyCaptcha.istGeloest(".SOLVING"), "Platzhalter für laufende Prüfung");
      assertTrue(FriendlyCaptcha.istGeloest("AQQA.dies-ist-eine-erfundene-loesung"), "ein Wert ohne Punkt ist die Lösung");
   }

   @Test
   void zustandOhneFehlergrund() {
      assertEquals("", FriendlyCaptcha.kernZustand(null));
      assertEquals("", FriendlyCaptcha.kernZustand(""));
      assertEquals("solving", FriendlyCaptcha.kernZustand("solving"));
      assertEquals("error", FriendlyCaptcha.kernZustand("error|Netzwerkzeitüberschreitung"));
   }

   @Test
   void zustandstexte() {
      assertEquals("die Prüfung wartet auf den Start", FriendlyCaptcha.zustandsText("unactivated"));
      assertEquals("die Prüfung läuft", FriendlyCaptcha.zustandsText("solving"));
      assertEquals("die Antwort wird geprüft", FriendlyCaptcha.zustandsText("verifying"));
      assertEquals("die Prüfung ist gelöst", FriendlyCaptcha.zustandsText("verified"));
      assertTrue(FriendlyCaptcha.zustandsText("optOut").contains("übersprungen"));
      assertTrue(FriendlyCaptcha.zustandsText("skipped").contains("übersprungen"));
      assertTrue(FriendlyCaptcha.zustandsText("error|Zeitüberschreitung").contains("Fehler"));
      assertTrue(FriendlyCaptcha.zustandsText("keinWidget").contains("unbekannt"), "auch ein neuer Zustand ergibt einen Text");
   }

   @Test
   void wartezeit() {
      // Das Lösen kann je nach Rechner deutlich über einer Minute dauern
      assertEquals(Duration.ofSeconds(180L), FriendlyCaptcha.STANDARD_WARTEZEIT);
   }

   @Test
   void erkenntObDiePruefungRechnet() {
      assertTrue(FriendlyCaptcha.rechnet("solving", ".SOLVING"));
      assertTrue(FriendlyCaptcha.rechnet("verifying", null));
      assertTrue(FriendlyCaptcha.rechnet("", ".SOLVING"), "ohne SDK-Objekt zählt das Antwortfeld");
      assertFalse(FriendlyCaptcha.rechnet("unactivated", ".UNACTIVATED"));
      assertFalse(FriendlyCaptcha.rechnet(null, null));
   }

   @Test
   void wartetWeiterSolangeDiePruefungRechnet() {
      long limit = FriendlyCaptcha.STANDARD_WARTEZEIT.toMillis();
      long minute = 60_000L;
      assertFalse(FriendlyCaptcha.istAbgelaufen(limit, limit, limit), "rechnet noch nach 180 Sekunden");
      assertFalse(FriendlyCaptcha.istAbgelaufen(150 * minute, 150 * minute, limit), "Issue #26: fertig erst nach knapp 2,5 Stunden");
      assertFalse(FriendlyCaptcha.istAbgelaufen(15 * minute, 15 * minute - 5_000L, limit), "kurz ein anderer Zustand, z. B. nicht lesbar");
      assertTrue(FriendlyCaptcha.istAbgelaufen(180 * minute, 180 * minute, limit), "auch rechnend nicht endlos");
   }

   @Test
   void wartetNichtLaengerWennDiePruefungNichtRechnet() {
      long limit = FriendlyCaptcha.STANDARD_WARTEZEIT.toMillis();
      assertFalse(FriendlyCaptcha.istAbgelaufen(limit - 1L, -1L, limit));
      assertTrue(FriendlyCaptcha.istAbgelaufen(limit, -1L, limit), "nie gestartet");
      assertTrue(FriendlyCaptcha.istAbgelaufen(limit, 20_000L, limit), "hat früh aufgehört zu rechnen");
   }

   @Test
   void hinweisNachAblaufDerWartezeit() {
      assertTrue(FriendlyCaptcha.abbruchHinweis("solving").contains("schwere Rechenaufgabe"));
      assertTrue(FriendlyCaptcha.abbruchHinweis("unactivated").contains("Verbindung"));
      assertTrue(FriendlyCaptcha.abbruchHinweis(null).contains("Verbindung"), "Zustand nie gelesen");
   }
}
