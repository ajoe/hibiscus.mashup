/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Warten auf die Ladeanimation einer Bankseite (Issue #31) ohne Browser.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.Point;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class LadeanimationTest {

   private static final String PFAD = "//div[@class='loading']";

   /**
    * Nachgebauter Browser: Die Ladeanimation wird bei jedem Hinscrollen ausgetauscht und ist nach {@code austausche} Malen weg.
    */
   private static WebDriver browser(AtomicInteger gescrollt, int austausche) {
      ClassLoader lader = WebDriver.class.getClassLoader();
      WebElement animation = (WebElement) Proxy.newProxyInstance(lader, new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
         switch (methode.getName()) {
            case "getText":
               return "";
            case "getLocation":
               return new Point(0, 0);
            default:
               throw new UnsupportedOperationException(methode.getName());
         }
      });
      return (WebDriver) Proxy.newProxyInstance(
         lader, new Class<?>[]{WebDriver.class, JavascriptExecutor.class},
         (proxy, methode, args) -> {
            boolean da = gescrollt.get() < austausche;
            switch (methode.getName()) {
               case "findElement":
                  if (!da) {
                     throw new NoSuchElementException("weg");
                  }
                  return animation;
               case "findElements":
                  return da ? List.of(animation) : List.of();
               case "executeScript":
                  String skript = (String) args[0];
                  if (skript.contains("scrollIntoView")) {
                     gescrollt.incrementAndGet();
                     throw new StaleElementReferenceException("stale element not found in the current frame");
                  }
                  if (skript.contains("jQuery")) {
                     return 0L;
                  }
                  return skript.contains("readyState") ? "complete" : "0";
               default:
                  throw new UnsupportedOperationException(methode.getName());
            }
         });
   }

   @Test
   void wartetWeiterWennDieSeiteDieLadeanimationAustauscht() {
      AtomicInteger gescrollt = new AtomicInteger();
      assertDoesNotThrow(() -> SeleniumUtils.waitForPageLoading(browser(gescrollt, 2), PFAD, "Text", true));
      assertEquals(2, gescrollt.get());
   }

   @Test
   void hoertAufWennDieLadeanimationImmerWiederAusgetauschtWird() {
      AtomicInteger gescrollt = new AtomicInteger();
      assertDoesNotThrow(() -> SeleniumUtils.waitForPageLoading(browser(gescrollt, Integer.MAX_VALUE), PFAD, "Text", true));
      assertEquals(60, gescrollt.get());
   }
}
