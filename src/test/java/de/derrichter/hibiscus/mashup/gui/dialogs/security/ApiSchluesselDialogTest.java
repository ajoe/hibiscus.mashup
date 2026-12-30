/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Test der Eingabeprüfung für API-Schlüssel. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ApiSchluesselDialogTest {
   @Test
   void nimmtNurVollstaendigeSchluesselOhneLeerzeichen() {
      assertTrue(ApiSchluesselDialog.istBrauchbar("sk_erfundener_schluessel-1", 20, 500));
      assertFalse(ApiSchluesselDialog.istBrauchbar("sk_kurz", 20, 500));
      assertFalse(ApiSchluesselDialog.istBrauchbar("sk_erfundener schluessel-1", 20, 500));
      assertFalse(ApiSchluesselDialog.istBrauchbar("sk_erfundener_schlüssel-1", 20, 500));
   }
}
