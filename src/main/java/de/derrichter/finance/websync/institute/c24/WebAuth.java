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
import org.openqa.selenium.JavascriptExecutor;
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

   private static final By ANMELDESEITE = By.cssSelector("app-login");
   /** Der Hinweis zu Cookies verdeckt die Anmeldung; wie bei den anderen Banken wird nur das Notwendige erlaubt. */
   private static final String COOKIES_ABLEHNEN = """
      for (const knopf of document.querySelectorAll('app-cookie .small-button')) {
        if (knopf.textContent.trim() === 'Nur notwendige Cookies' && knopf.getClientRects().length > 0) { knopf.click(); return; }
      }
      """;
   /** Beschriftung geraten: Der Knopf ist nur mit Konto zu sehen. Liefert, ob einer da war; ein sichtbarer (auch in einer Rückfrage) geht vor. */
   private static final String ABMELDEN_KLICKEN = """
      const woerter = /^(abmelden|ausloggen|log ?out|online-?banking (jetzt )?(schließen|beenden))$/i;
      const passt = e => [e.textContent, e.getAttribute('aria-label'), e.getAttribute('title')].some(t => woerter.test((t || '').trim()));
      const treffer = [...document.querySelectorAll('a, button, [role=button], [role=menuitem], li, div, span')].filter(passt);
      // Das innerste Element: Sein Klick erreicht auch alle umgebenden
      const innerste = treffer.filter(e => !treffer.some(f => f !== e && e.contains(f)));
      const knopf = innerste.filter(e => e.getClientRects().length > 0).pop() || innerste[0];
      if (knopf) { knopf.click(); }
      return Boolean(knopf);
      """;

   /** Öffnet die Anmeldeseite im sichtbaren Browser und wartet, bis der Nutzer den QR-Code gescannt und die Ziffern aus der App eingegeben hat. */
   public static void anmelden(WebDriver browser) throws Exception {
      anmelden(browser, InstitutOptions.LOGIN_URL, WARTEZEIT);
   }

   static void anmelden(WebDriver browser, String adresse, Duration wartezeit) throws Exception {
      Logger.info("[WebSync:C24] [WebLogin] C24-Login aufrufen ... (GET " + adresse + ")");
      browser.get(adresse);
      WebProgressMonitor.log(
         "Bitte scannen Sie den QR-Code im Browserfenster mit der C24-App und geben Sie die 6 Ziffern aus der App im Browserfenster ein (höchstens "
            + wartezeit.toMinutes() + " Minuten) ..."
      );
      try {
         new FluentWait<>(browser).withTimeout(wartezeit).pollingEvery(Duration.ofMillis(500L)).until(b -> {
            ((JavascriptExecutor)b).executeScript(COOKIES_ABLEHNEN);
            return istAngemeldet(b);
         });
      } catch (TimeoutException keineAnmeldung) {
         throw new Exception(
            "Die Anmeldung bei der C24 Bank wurde nicht rechtzeitig abgeschlossen. Bitte starten Sie den Abruf erneut, scannen Sie den QR-Code mit "
               + "der C24-App und geben Sie die 6 Ziffern aus der App im Browserfenster ein. Waren Sie bereits angemeldet: " + EntwicklerHinweis.TEXT, keineAnmeldung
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

   /** Klickt auf „Abmelden“; hilft das nicht, folgt die Adresse, die bei einem Nutzer aber angemeldet blieb (Issue #43). */
   static void abmelden(WebDriver browser, String adresse) throws Exception {
      // Zweimal: Nach dem ersten Klick kann eine Rückfrage mit demselben Knopf kommen
      for (int versuch = 1; versuch <= 2 && Boolean.TRUE.equals(((JavascriptExecutor)browser).executeScript(ABMELDEN_KLICKEN)); versuch++) {
         Logger.info("[WebSync:C24] [WebLogout] Auf „Abmelden“ geklickt (Versuch " + versuch + ")");
         if (istAbgemeldet(browser, 5L)) {
            return;
         }
      }
      Logger.info("[WebSync:C24] [WebLogout] Abmelden aufrufen ... (" + adresse + ")");
      browser.get(adresse);
      if (!istAbgemeldet(browser, 10L)) {
         throw new Exception("Die C24 Bank hat die Abmeldung nicht bestätigt. Das Browserfenster wird trotzdem geschlossen.");
      }
   }

   /** Abgemeldet ist erst, wer wieder die Anmeldeseite mit dem QR-Code sieht, und zwar zweimal hintereinander: Beim Laden kann sie kurz aufblitzen. */
   private static boolean istAbgemeldet(WebDriver browser, long sekunden) {
      int[] gesehen = {0};
      try {
         return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofSeconds(1L)).until(b -> {
            gesehen[0] = b.findElements(ANMELDESEITE).isEmpty() ? 0 : gesehen[0] + 1;
            return gesehen[0] >= 2;
         });
      } catch (TimeoutException nochAngemeldet) {
         return false;
      }
   }
}
