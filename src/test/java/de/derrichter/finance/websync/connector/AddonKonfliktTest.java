/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Tests für die Erkennung alter Add-ons mit HtmlUnit. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class AddonKonfliktTest {

   @Test
   void erkenntHtmlUnitAusDemAddon() {
      String ausAddon = AddonKonflikt.htmlUnitHinweis("file:/C:/Users/x/.jameica/plugins/hibiscus.scripting.htmlunit/lib/htmlunit-4.4.0.jar", "4.4.0");
      assertTrue(ausAddon.startsWith("HtmlUnit 4.4.0 wird aus dem früheren Add-on hibiscus.scripting.htmlunit geladen"), ausAddon);
      assertEquals("", AddonKonflikt.htmlUnitHinweis("file:/C:/Users/x/.jameica/plugins/hibiscus.mashup/lib/htmlunit-5.10.0.jar", "5.10.0"));
      assertEquals("", AddonKonflikt.htmlUnitHinweis(), "im Test kommt HtmlUnit nicht aus einem Add-on");
   }

   @Test
   void erklaertFehlendeMethodenUndLaesstAndereMeldungen() {
      assertEquals("Kein Saldo gefunden", AddonKonflikt.meldung(new IllegalStateException("Kein Saldo gefunden")));
      String fehlend = AddonKonflikt.meldung(new NoSuchMethodError("getBody()"));
      assertTrue(fehlend.startsWith("Eine Programmbibliothek passt nicht zu Hibiscus.Mashup (java.lang.NoSuchMethodError: getBody())."), fehlend);
      assertTrue(AddonKonflikt.meldung("X", "Hinweis").endsWith("(X). Hinweis"));
   }
}
