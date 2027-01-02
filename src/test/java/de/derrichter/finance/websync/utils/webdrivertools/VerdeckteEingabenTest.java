/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für Bildschirmfotos mit verdeckten Eingabefeldern (Issue #28) ohne Browser.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

class VerdeckteEingabenTest {

   /** Nachgebauter Browser: schreibt die Schritte in {@code ablauf}; {@code verdeckenErgebnis} ist das Ergebnis des Verdeckens. */
   private static WebDriver browser(List<String> ablauf, Object verdeckenErgebnis, RuntimeException fotoFehler) {
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class, JavascriptExecutor.class, TakesScreenshot.class},
         (proxy, methode, args) -> {
            switch (methode.getName()) {
               case "executeScript":
                  if (args[0].equals(VerdeckteEingaben.JS_VERDECKEN)) {
                     Object[] argumente = (Object[]) args[1];
                     assertEquals(VerdeckteEingaben.STIL_ID, argumente[0]);
                     assertEquals(VerdeckteEingaben.STIL, argumente[1]);
                     ablauf.add("verdecken");
                     if (verdeckenErgebnis instanceof RuntimeException) {
                        throw (RuntimeException) verdeckenErgebnis;
                     }
                     return verdeckenErgebnis;
                  }
                  assertEquals(VerdeckteEingaben.JS_AUFDECKEN, args[0]);
                  ablauf.add("aufdecken");
                  return Boolean.TRUE;
               case "getScreenshotAs":
                  ablauf.add("foto");
                  if (fotoFehler != null) {
                     throw fotoFehler;
                  }
                  return "BILD";
               default:
                  throw new UnsupportedOperationException(methode.getName());
            }
         });
   }

   @Test
   void verdecktVorDemFotoUndDecktDanachWiederAuf() {
      List<String> ablauf = new ArrayList<>();
      assertEquals("BILD", VerdeckteEingaben.bildschirmfoto(browser(ablauf, Boolean.TRUE, null), OutputType.BASE64));
      assertEquals(List.of("verdecken", "foto", "aufdecken"), ablauf);
   }

   @Test
   void decktAuchAufWennDasFotoScheitert() {
      List<String> ablauf = new ArrayList<>();
      WebDriver browser = browser(ablauf, Boolean.TRUE, new WebDriverException("Fenster geschlossen"));
      assertThrows(WebDriverException.class, () -> VerdeckteEingaben.bildschirmfoto(browser, OutputType.BASE64));
      assertEquals(List.of("verdecken", "foto", "aufdecken"), ablauf);
   }

   @Test
   void fotoEntstehtAuchWennDasSkriptScheitert() {
      List<String> ablauf = new ArrayList<>();
      assertEquals("BILD", VerdeckteEingaben.bildschirmfoto(browser(ablauf, new JavascriptException("Seite lädt"), null), OutputType.BASE64));
      assertEquals(List.of("verdecken", "foto"), ablauf);

      ablauf.clear();
      assertEquals("BILD", VerdeckteEingaben.bildschirmfoto(browser(ablauf, Boolean.FALSE, null), OutputType.BASE64));
      assertEquals(List.of("verdecken", "foto"), ablauf);
   }

   @Test
   void stilVerdecktSichtbareEingabefelderUndTextfelder() {
      assertTrue(VerdeckteEingaben.STIL.contains("input:not([type='hidden'])"));
      assertTrue(VerdeckteEingaben.STIL.contains("textarea"));
      assertTrue(VerdeckteEingaben.STIL.contains("-webkit-text-security: disc"));
   }
}
