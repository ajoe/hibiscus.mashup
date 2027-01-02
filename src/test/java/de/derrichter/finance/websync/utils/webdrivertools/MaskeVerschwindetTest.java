/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für das Warten, bis eine TAN-Maske verschwindet (Issue #42), ohne Browser.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

class MaskeVerschwindetTest {
   private static final By MASKE = By.id("OTPContentContainer");
   private static final Duration KURZ = Duration.ofMillis(700);

   private final AtomicInteger abfragen = new AtomicInteger();

   /** Nachgebaute Seite: Die Maske ist bei den ersten {@code sichtbar} Abfragen zu sehen, danach entfernt oder nur versteckt. */
   private WebDriver seite(int sichtbar, boolean danachEntfernt) {
      return (WebDriver) Proxy.newProxyInstance(
         WebDriver.class.getClassLoader(), new Class<?>[]{WebDriver.class}, (proxy, methode, args) -> {
            if (!methode.getName().equals("findElement")) {
               throw new UnsupportedOperationException(methode.getName());
            }
            boolean zuSehen = abfragen.getAndIncrement() < sichtbar;
            if (!zuSehen && danachEntfernt) {
               throw new NoSuchElementException("entfernt");
            }
            return maske(zuSehen);
         });
   }

   private static WebElement maske(boolean zuSehen) {
      return (WebElement) Proxy.newProxyInstance(
         WebElement.class.getClassLoader(), new Class<?>[]{WebElement.class}, (proxy, methode, args) -> {
            if (methode.getName().equals("isDisplayed")) {
               return zuSehen;
            }
            throw new UnsupportedOperationException(methode.getName());
         });
   }

   @Test
   void wartetBisDieBankDieTanGeprueftHat() {
      assertTrue(Formularfelder.verschwindet(seite(2, true), MASKE, Duration.ofSeconds(10)));
      assertEquals(3, abfragen.get());
   }

   @Test
   void versteckteMaskeGiltAlsVerschwunden() {
      assertTrue(Formularfelder.verschwindet(seite(1, false), MASKE, Duration.ofSeconds(10)));
   }

   @Test
   void ohneMaskeGehtEsSofortWeiter() {
      assertTrue(Formularfelder.verschwindet(seite(0, true), MASKE, KURZ));
      assertEquals(1, abfragen.get());
   }

   @Test
   void stehenGebliebeneMaskeFragtErneut() {
      assertFalse(Formularfelder.verschwindet(seite(Integer.MAX_VALUE, true), MASKE, KURZ));
   }
}
