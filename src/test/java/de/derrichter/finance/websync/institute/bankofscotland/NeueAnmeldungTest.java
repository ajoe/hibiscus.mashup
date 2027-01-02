/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Tests für die Meldungen bei der Anmeldung der Bank of Scotland (erfundene Daten). Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bankofscotland;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class NeueAnmeldungTest {
   @Test
   void meldungDerBankHatVorrangVorDemAllgemeinenText() {
      assertEquals(
         "Meldung der Bank of Scotland: Falscher Benutzername und/oder Passwort.",
         NeueAnmeldung.hindernis("login.ftl", "Falscher Benutzername und/oder Passwort.", "Kein Feld.")
      );
      assertTrue(NeueAnmeldung.hindernis("unbekannt.ftl", "", "Kein Feld.").startsWith("Kein Feld. (Seite „unbekannt.ftl“) "));
      assertTrue(NeueAnmeldung.hindernis("", "", "Kein Feld.").startsWith("Kein Feld. Bitte"));
   }

   @Test
   void neuerBenutzernameStehtNichtInDerMeldung() {
      String text = NeueAnmeldung.hindernis("retrieve-core.ftl", "Bitte verwenden Sie Ihren neuen Benutzernamen: 0000000042", "Kein Feld.");
      assertTrue(text.contains("Kundenkennung"), text);
      assertFalse(text.contains("0000000042"), text);
   }

   @Test
   void hinweiseAufPasswortUndAktivierung() {
      assertTrue(NeueAnmeldung.hindernis("login-update-password.ftl", "", "Kein Feld.").contains("neues Passwort"));
      assertEquals(
         NeueAnmeldung.NICHT_AKTIVIERT,
         NeueAnmeldung.hindernis("login-username.ftl", "Cannot login, credential setup required.", "Kein Feld.")
      );
   }

   @Test
   void benutzernameOhneFuehrendeNullenWirdAbgelehnt() {
      assertThrows(Exception.class, () -> NeueAnmeldung.pruefeBenutzername("12345678"));
      assertDoesNotThrow(() -> NeueAnmeldung.pruefeBenutzername("0012345678"));
      assertDoesNotThrow(() -> NeueAnmeldung.pruefeBenutzername("beispiel"));
   }

   @Test
   void mtanTextDerBankOderErsatz() {
      assertEquals("mTAN an 49xxxxx00 gesendet", NeueAnmeldung.mtanText("mTAN an 49xxxxx00 gesendet"));
      assertTrue(NeueAnmeldung.mtanText("").contains("mTAN per SMS"));
   }
}
