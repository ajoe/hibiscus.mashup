/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: wartet, bis die automatische Anti-Roboter-Prüfung „Friendly Captcha“ einer Anmeldeseite
 * im Browser abgeschlossen ist, bevor das Formular abgeschickt wird.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe
 * LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils.webdrivertools;

import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

/**
 * Friendly Captcha (v2) legt im Formular das versteckte Feld {@code frc-captcha-response} an. Solange die Prüfung
 * nicht fertig ist, steht darin ein Status mit führendem Punkt (z. B. {@code .UNACTIVATED}, {@code .SOLVING}),
 * danach die Lösung. Die Prüfung startet die Seite selbst, sobald das Formular benutzt wird; hier wird nur gewartet.
 */
public final class FriendlyCaptcha {

   static final By ANTWORT_FELD = By.name("frc-captcha-response");

   private FriendlyCaptcha() {
   }

   /**
    * Liefert true, wenn ein Wert des Antwortfelds eine fertige Lösung ist.
    */
   static boolean istGeloest(String wert) {
      return wert != null && !wert.isBlank() && !wert.startsWith(".");
   }

   /**
    * Wartet bis zu {@code maxWarten}, bis die Prüfung gelöst ist. Ohne Friendly Captcha auf der Seite kehrt die Methode sofort zurück.
    *
    * @throws Exception wenn die Prüfung in der Zeit nicht fertig wird
    */
   public static void warteAufLoesung(WebDriver seleniumWebDriver, String logIdent, Duration maxWarten) throws Exception {
      String getLogMethod = "[FriendlyCaptcha] ";
      List<WebElement> felder = seleniumWebDriver.findElements(ANTWORT_FELD);
      if (felder.isEmpty()) {
         Logger.debug(logIdent + getLogMethod + "kein Friendly Captcha auf der Seite");
         return;
      }

      WebProgressMonitor.log("Warte auf die automatische Anti-Roboter-Prüfung der Bank (Friendly Captcha) ...");
      long ende = System.currentTimeMillis() + maxWarten.toMillis();
      String letzterStatus = null;
      String wert = null;

      while (true) {
         felder = seleniumWebDriver.findElements(ANTWORT_FELD);
         if (felder.isEmpty()) {
            Logger.debug(logIdent + getLogMethod + "Antwortfeld nicht mehr vorhanden, mache weiter ...");
            return;
         }

         wert = felder.get(0).getDomProperty("value");
         if (istGeloest(wert)) {
            Logger.info(logIdent + getLogMethod + "Anti-Roboter-Prüfung abgeschlossen");
            return;
         }

         if (wert != null && !wert.equals(letzterStatus)) {
            Logger.debug(logIdent + getLogMethod + "Status: " + wert);
            letzterStatus = wert;
         }

         if (System.currentTimeMillis() > ende) {
            break;
         }

         Thread.sleep(500L);
      }

      throw new Exception(
         "Die automatische Anti-Roboter-Prüfung der Bank (Friendly Captcha) wurde nicht innerhalb von "
            + maxWarten.toSeconds()
            + " Sekunden abgeschlossen (Status "
            + wert
            + "). Bitte später erneut versuchen."
      );
   }
}
