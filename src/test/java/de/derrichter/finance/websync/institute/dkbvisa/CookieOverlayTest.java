/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Ablehnen des Cookie-Overlays auf der DKB-Anmeldeseite und die Prüfung der
 * ausgefüllten Felder (Issue #26) ohne Browser. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dkbvisa;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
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

   /** Nachgebautes Anmeldefeld: Bei den ersten {@code stoerungen} Eingaben kommen nur zwei Zeichen an. */
   private static WebDriver formular(StringBuilder inhalt, int stoerungen, boolean klickVerdeckt) {
      AtomicInteger eingaben = new AtomicInteger();
      AtomicInteger klicks = new AtomicInteger();
      WebElement feld = (WebElement) Proxy.newProxyInstance(
         WebElement.class.getClassLoader(), new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
            switch (methode.getName()) {
               case "getDomProperty":
                  return inhalt.toString();
               case "click":
                  if (klickVerdeckt && klicks.getAndIncrement() == 0) {
                     throw new ElementClickInterceptedException("verdeckt");
                  }
                  return null;
               case "sendKeys":
                  String text = String.join("", (CharSequence[]) args[0]);
                  if (text.startsWith(Keys.END.toString())) {
                     inhalt.setLength(Math.max(0, inhalt.length() - (text.length() - 1)));
                  } else {
                     inhalt.append(eingaben.getAndIncrement() < stoerungen ? text.substring(0, 2) : text);
                  }
                  return null;
               default:
                  throw new UnsupportedOperationException(methode.getName());
            }
         });
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class}, (proxy, methode, args) -> {
            if (methode.getName().equals("findElement")) {
               return feld;
            }
            throw new UnsupportedOperationException(methode.getName());
         });
   }

   @Test
   void fuelltUnterbrocheneEingabeNeuAus() throws Exception {
      StringBuilder inhalt = new StringBuilder();
      AtomicInteger overlay = new AtomicInteger();
      WebUtils.fuelleFeldAus(formular(inhalt, 1, false), "password", "erfunden", overlay::incrementAndGet);
      assertEquals("erfunden", inhalt.toString(), "der Rest des ersten Versuchs darf nicht stehen bleiben");
      assertEquals(2, overlay.get(), "Overlay vor jedem Versuch ablehnen");
   }

   @Test
   void verdecktesFeldWirdErneutVersucht() throws Exception {
      StringBuilder inhalt = new StringBuilder();
      WebUtils.fuelleFeldAus(formular(inhalt, 0, true), "username", "erfunden", () -> { });
      assertEquals("erfunden", inhalt.toString());
   }

   @Test
   void gibtNachDreiVersuchenAufOhneDieEingabeZuNennen() {
      Exception fehler = assertThrows(Exception.class,
         () -> WebUtils.fuelleFeldAus(formular(new StringBuilder(), 99, false), "password", "erfunden", () -> { }));
      assertFalse(fehler.getMessage().contains("erfunden"));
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
