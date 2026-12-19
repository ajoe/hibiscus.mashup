/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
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
   void laufendePruefungBekommtMehrZeit() {
      assertEquals(600_000L, FriendlyCaptcha.zeitlimit("solving", 180_000L));
      assertEquals(600_000L, FriendlyCaptcha.zeitlimit("verifying", 180_000L));
      assertEquals(900_000L, FriendlyCaptcha.zeitlimit("solving", 900_000L), "ein längeres Limit des Aufrufers bleibt");
      assertEquals(180_000L, FriendlyCaptcha.zeitlimit("unactivated", 180_000L));
      assertEquals(180_000L, FriendlyCaptcha.zeitlimit("", 180_000L), "Zustand nicht lesbar: kein längeres Warten");
   }
}
