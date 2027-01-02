/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für den Rundgang, wenn sich ein Reiter von selbst schließt (nachgebildeter Browser). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.aufbau;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.WebDriver;

class RundgangTest {
   @TempDir
   File downloads;

   private final List<String> reiter = new ArrayList<>(List.of("bank", "download"));
   private final List<String> gewechselt = new ArrayList<>();

   /** Browser, in dem sich „download“ genau dann schließt, wenn der Rundgang dort liest. */
   private Rundgang rundgang() {
      ClassLoader lader = getClass().getClassLoader();
      Object ziel = Proxy.newProxyInstance(lader, new Class<?>[]{WebDriver.TargetLocator.class}, (proxy, methode, werte) -> {
         this.gewechselt.add((String)werte[0]);
         return null;
      });
      Object browser = Proxy.newProxyInstance(lader, new Class<?>[]{WebDriver.class, JavascriptExecutor.class}, (proxy, methode, werte) ->
         switch (methode.getName()) {
            case "getWindowHandles" -> new LinkedHashSet<>(this.reiter);
            case "switchTo" -> ziel;
            case "executeScript" -> {
               this.reiter.remove("download");
               throw new NoSuchWindowException("no such window: target window already closed");
            }
            default -> throw new UnsupportedOperationException(methode.getName());
         });
      return new Rundgang((WebDriver)browser, this.downloads, new Anonym(List.of(), List.of()));
   }

   @Test
   void einGeschlossenerReiterBeendetDenRundgangNicht() {
      Rundgang rundgang = rundgang();
      assertDoesNotThrow(rundgang::schaue);
      assertEquals(List.of("download", "bank"), this.gewechselt);
   }

   @Test
   void ohneReiterIstDerBrowserZu() {
      this.reiter.remove("bank");
      assertThrows(NoSuchWindowException.class, rundgang()::schaue);
   }
}
