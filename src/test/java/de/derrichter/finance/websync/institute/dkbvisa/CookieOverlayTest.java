/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für das Ablehnen des Cookie-Overlays auf der DKB-Anmeldeseite und die Prüfung der
 * ausgefüllten Felder (Issue #26) ohne Browser. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dkbvisa;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class CookieOverlayTest {

   /** Nachgebauter Browser: Skripte liefern {@code skriptErgebnis} (oder werfen es), Felder haben {@code feldWert}. */
   private static WebDriver browser(Object skriptErgebnis, String feldWert) {
      WebElement feld = (WebElement) Proxy.newProxyInstance(
         WebElement.class.getClassLoader(), new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
            if (methode.getName().equals("getDomProperty")) {
               return feldWert;
            }
            throw new UnsupportedOperationException(methode.getName());
         });
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class, JavascriptExecutor.class}, (proxy, methode, args) -> {
            switch (methode.getName()) {
               case "executeScript":
                  if (skriptErgebnis instanceof RuntimeException) {
                     throw (RuntimeException) skriptErgebnis;
                  }
                  return skriptErgebnis;
               case "findElement":
                  return feld;
               default:
                  throw new UnsupportedOperationException(methode.getName());
            }
         });
   }

   @Test
   void meldetObDasOverlayAbgelehntWurde() {
      assertTrue(WebUtils.lehneCookieOverlayAb(browser(true, null)));
      assertFalse(WebUtils.lehneCookieOverlayAb(browser(false, null)));
      assertFalse(WebUtils.lehneCookieOverlayAb(browser(null, null)));
   }

   @Test
   void skriptfehlerBrichtDieAnmeldungNichtAb() {
      assertFalse(WebUtils.lehneCookieOverlayAb(browser(new JavascriptException("Seite wird gerade neu geladen"), null)));
   }

   @Test
   void skriptKlicktAblehnenUndNieZustimmen() {
      assertTrue(WebUtils.JS_COOKIES_ABLEHNEN.contains("#deny"));
      assertFalse(WebUtils.JS_COOKIES_ABLEHNEN.contains("accept"));
   }

   @Test
   void erkenntUnvollstaendigAusgefuellteFelder() {
      assertTrue(WebUtils.istVollstaendigAusgefuellt(browser(null, "erfunden"), "username", "erfunden"));
      assertTrue(WebUtils.istVollstaendigAusgefuellt(browser(null, "erfunden"), "username", "erfunden "), "Leerzeichen am Rand zählen nicht");
      assertFalse(WebUtils.istVollstaendigAusgefuellt(browser(null, "erf"), "password", "erfunden"));
      assertFalse(WebUtils.istVollstaendigAusgefuellt(browser(null, null), "password", "erfunden"));
   }
}
