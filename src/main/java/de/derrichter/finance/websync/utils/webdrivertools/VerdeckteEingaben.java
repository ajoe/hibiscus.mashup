/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Bildschirmfoto der Bankseite, auf dem der Inhalt aller Eingabefelder (z. B. der
 * Anmeldename) als Punkte erscheint (Issue #28). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import de.willuhn.logging.Logger;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;

/**
 * Fehler-Bildschirmfotos landen auf dem Desktop und im Support-Paket und werden oft in Issues gezeigt.
 * Vor dem Foto setzt diese Klasse ein Stylesheet in die Seite, das den Inhalt aller sichtbaren
 * Eingabefelder wie ein Passwort als Punkte zeigt; danach wird es wieder entfernt. Die Werte der Felder
 * bleiben unverändert, man sieht weiter, ob ein Feld ausgefüllt ist.
 */
public final class VerdeckteEingaben {

   /** id des eingesetzten Stylesheets. */
   static final String STIL_ID = "hibiscus-mashup-eingaben-verdeckt";

   /** CSS: Inhalt von Eingabefeldern als Punkte (Chrome und Edge). */
   static final String STIL = "input:not([type='hidden']), textarea { -webkit-text-security: disc !important; }";

   /** Setzt das Stylesheet ein (arguments[0] = id, arguments[1] = CSS); liefert true, wenn es in der Seite steht. */
   static final String JS_VERDECKEN = "try {"
      + " if (!document.getElementById(arguments[0])) {"
      + "  var s = document.createElement('style'); s.id = arguments[0]; s.textContent = arguments[1];"
      + "  (document.head || document.documentElement).appendChild(s);"
      + " }"
      + " return true;"
      + "} catch (e) { return false; }";

   /** Entfernt das Stylesheet wieder (arguments[0] = id). */
   static final String JS_AUFDECKEN = "try { var s = document.getElementById(arguments[0]); if (s) { s.remove(); } return true; } catch (e) { return false; }";

   private VerdeckteEingaben() {
   }

   /**
    * Macht ein Bildschirmfoto mit verdeckten Eingabefeldern. Lässt sich das Stylesheet nicht einsetzen
    * (Seite lädt gerade, Skriptfehler), entsteht das Foto trotzdem; das steht dann im Log.
    */
   public static <X> X bildschirmfoto(WebDriver seleniumWebDriver, OutputType<X> typ) {
      boolean verdeckt = fuehreAus(seleniumWebDriver, JS_VERDECKEN, STIL_ID, STIL);
      if (!verdeckt) {
         Logger.warn("[SeleniumUtils] Eingabefelder konnten im Bildschirmfoto nicht verdeckt werden");
      }

      try {
         return ((TakesScreenshot) seleniumWebDriver).getScreenshotAs(typ);
      } finally {
         if (verdeckt) {
            fuehreAus(seleniumWebDriver, JS_AUFDECKEN, STIL_ID);
         }
      }
   }

   private static boolean fuehreAus(WebDriver seleniumWebDriver, String skript, Object... argumente) {
      if (!(seleniumWebDriver instanceof JavascriptExecutor)) {
         return false;
      }

      try {
         Object ergebnis = ((JavascriptExecutor) seleniumWebDriver).executeScript(skript, argumente);
         return Boolean.TRUE.equals(ergebnis);
      } catch (WebDriverException nichtAusfuehrbar) {
         Logger.debug("[SeleniumUtils] Skript für verdeckte Eingaben fehlgeschlagen: " + nichtAusfuehrbar.getMessage());
         return false;
      }
   }
}
