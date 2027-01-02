/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Eingabefelder vollständig ausfüllen, Knöpfe auch unter einem Cookie-Fenster auslösen
 * (Issues #33 und #34) und warten, bis eine Maske verschwindet (Issue #42). Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import de.willuhn.logging.Logger;
import java.time.Duration;
import java.util.function.Supplier;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

/** Hilfen für Seiten, die während der Eingabe nachladen oder ein Cookie-Fenster über das Formular legen. */
public final class Formularfelder {
   /** So lange darf die Bank eine TAN prüfen, bevor erneut gefragt wird. */
   public static final Duration TAN_PRUEFUNG = Duration.ofSeconds(30);
   static final int VERSUCHE = 3;

   private Formularfelder() {
   }

   /**
    * Füllt ein Feld aus und prüft, ob alle Zeichen angekommen sind. Zieht ein Cookie-Fenster beim Tippen den Fokus auf
    * sich, wird das Feld geleert und neu ausgefüllt.
    *
    * @param feld liefert das Feld; wird vor jedem Versuch neu gefragt, weil die Seite es austauschen kann
    * @param vorher läuft vor jedem Versuch, zum Beispiel zum Ablehnen der Cookies
    */
   public static void fuelle(Supplier<WebElement> feld, String name, String eingabe, Runnable vorher) throws Exception {
      for (int versuch = 0; versuch < VERSUCHE; versuch++) {
         vorher.run();
         try {
            WebElement element = feld.get();
            String alt = element.getDomProperty("value");
            if (alt != null && !alt.isEmpty()) {
               element.sendKeys(Keys.END + Keys.BACK_SPACE.toString().repeat(alt.length()));
            }
            element.sendKeys(eingabe);
            if (eingabe.equals(element.getDomProperty("value"))) {
               return;
            }
         } catch (StaleElementReferenceException ausgetauscht) {
            continue;
         }
      }
      throw new Exception("Das Feld „" + name + "“ ließ sich nicht vollständig ausfüllen");
   }

   /** Löst einen Knopf über die Seite selbst aus; ein darüberliegendes Fenster fängt den Klick dann nicht ab. */
   public static void klicke(WebDriver browser, WebElement knopf) {
      ((JavascriptExecutor) browser).executeScript("arguments[0].click();", knopf);
   }

   /** Klickt wie ein Nutzer und nur dann über die Seite selbst, wenn etwas den Knopf verdeckt, z. B. eine Fußzeile im kleineren unsichtbaren Fenster. */
   public static void klickeAuchVerdeckt(WebDriver browser, WebElement knopf) {
      try {
         knopf.click();
      } catch (ElementClickInterceptedException verdeckt) {
         Logger.info("[WebSync:Formularfelder] Knopf ist verdeckt, Klick über die Seite: " + verdeckt.getMessage().lines().findFirst().orElse(""));
         klicke(browser, knopf);
      }
   }

   /** Wartet, bis eine Maske entfernt oder unsichtbar ist; {@code false}, wenn sie nach der Frist noch zu sehen ist. */
   public static boolean verschwindet(WebDriver browser, By maske, Duration frist) {
      try {
         return new WebDriverWait(browser, frist).until(ExpectedConditions.invisibilityOfElementLocated(maske));
      } catch (TimeoutException nochDa) {
         return false;
      }
   }
}
