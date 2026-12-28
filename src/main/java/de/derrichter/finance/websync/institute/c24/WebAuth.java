/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork (1.0.22): Anmeldung (QR-Code) und Abmeldung bei der C24 Bank.
 * Nach dem C24-Plugin von cinatic (https://github.com/cinatic/SyncusGnampfusCehTwentyFortus), mit Erlaubnis vom 27.12.2026.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

public class WebAuth {
   /** Holen des Telefons, Scannen und PIN; ein abgelaufener QR-Code lässt sich im Fenster erneuern. */
   private static final Duration WARTEZEIT = Duration.ofMinutes(4L);
   // Nur der eigene Text der Elemente: Die Umgebung (body, html) enthält jedes Wort der Seite
   private static final By UEBERWEISUNG = By.xpath("//body//*[not(self::script) and not(self::style)][text()[contains(.,'Überweisung')]]");

   /** Öffnet die Anmeldeseite im sichtbaren Browser und wartet, bis der Nutzer den QR-Code gescannt und die PIN eingegeben hat. */
   public static void anmelden(WebDriver browser) throws Exception {
      anmelden(browser, InstitutOptions.LOGIN_URL, WARTEZEIT);
   }

   static void anmelden(WebDriver browser, String adresse, Duration wartezeit) throws Exception {
      Logger.info("[WebSync:C24] [WebLogin] C24-Login aufrufen ... (GET " + adresse + ")");
      browser.get(adresse);
      WebProgressMonitor.log(
         "Bitte scannen Sie den QR-Code im Browserfenster mit der C24-App und geben Sie dort Ihre 6-stellige PIN ein (höchstens "
            + wartezeit.toMinutes() + " Minuten) ..."
      );
      try {
         new FluentWait<>(browser).withTimeout(wartezeit).pollingEvery(Duration.ofMillis(500L)).until(WebAuth::istAngemeldet);
      } catch (TimeoutException keineAnmeldung) {
         throw new Exception(
            "Die Anmeldung bei der C24 Bank wurde nicht rechtzeitig abgeschlossen. Bitte starten Sie den Abruf erneut, scannen Sie den QR-Code mit "
               + "der C24-App und geben Sie die PIN im Browserfenster ein. Waren Sie bereits angemeldet: " + EntwicklerHinweis.TEXT, keineAnmeldung
         );
      } catch (NoSuchWindowException geschlossen) {
         throw new Exception("Das Browserfenster wurde vor dem Ende der Anmeldung bei der C24 Bank geschlossen.", geschlossen);
      }
   }

   /** Angemeldet ist, wer eine Kontokachel oder den Knopf „Überweisung“ sieht (Merkmal aus der Vorlage). */
   static boolean istAngemeldet(WebDriver browser) {
      if (!browser.findElements(Kontoseite.KONTOLINKS).isEmpty()) {
         return true;
      }
      for (WebElement element : browser.findElements(UEBERWEISUNG)) {
         try {
            if (element.isDisplayed()) {
               return true;
            }
         } catch (StaleElementReferenceException ersetzt) {
            return false;
         }
      }
      return false;
   }

   public static void abmelden(WebDriver browser) throws Exception {
      abmelden(browser, InstitutOptions.LOGOUT_URL);
   }

   static void abmelden(WebDriver browser, String adresse) throws Exception {
      Logger.info("[WebSync:C24] [WebLogout] Abmelden aufrufen ... (" + adresse + ")");
      browser.get(adresse);
      try {
         // Die Seite lädt nach: erst nach drei Prüfungen ohne Konto gilt die Abmeldung
         int[] ohneKonto = {0};
         new FluentWait<>(browser).withTimeout(Duration.ofSeconds(20L)).pollingEvery(Duration.ofSeconds(1L)).until(b -> {
            ohneKonto[0] = istAngemeldet(b) ? 0 : ohneKonto[0] + 1;
            return ohneKonto[0] >= 3;
         });
      } catch (TimeoutException nochAngemeldet) {
         throw new Exception("Die C24 Bank hat die Abmeldung nicht bestätigt, sie meldet nach etwa 5 Minuten selbst ab.", nochAngemeldet);
      }
   }
}
