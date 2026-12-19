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
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException; // Fork 1.0.14: Zustand des Widgets lesen (Javascript-/Session-Fehler abfangen)
import org.openqa.selenium.WebElement;

/**
 * Friendly Captcha (v2) legt im Formular das versteckte Feld {@code frc-captcha-response} an. Solange die Prüfung
 * nicht fertig ist, steht darin ein Status mit führendem Punkt (z. B. {@code .UNACTIVATED}, {@code .SOLVING}),
 * danach die Lösung. Die Prüfung startet die Seite normalerweise selbst, sobald das Formular benutzt wird.
 *
 * <p>Zusätzlich wird der Zustand des Widgets über das Objekt gelesen, das das SDK von Friendly Captcha am
 * Einbinde-Element des Widget-iframes hinterlässt ({@code frcWidget}). So zeigt sich im Protokoll, ob die Prüfung
 * läuft, ob sie gar nicht gestartet wurde (dann wird sie über dasselbe Objekt angestoßen) oder ob sie mit Fehler
 * endete. Liefert das SDK diesen Zustand nicht (andere Einbindung oder älterer Stand), wird nur auf den Inhalt des
 * Antwortfelds gewartet.
 */
public final class FriendlyCaptcha {

   /**
    * Zeit, die die automatische Prüfung bekommen sollte. Das Lösen dauert je nach Rechner und Anbindung
    * 10 bis 60 Sekunden, in Ausnahmefällen länger (Fork 1.0.14: zuvor wurden 90 Sekunden verwendet).
    */
   public static final Duration STANDARD_WARTEZEIT = Duration.ofSeconds(180L);

   /**
    * Höchstdauer, solange das Widget meldet, dass es noch rechnet. Auf einem stark ausgelasteten Rechner reichten
    * 180 Sekunden nicht (Fork 1.0.17, Issue #26).
    */
   static final Duration WARTEZEIT_LAUFENDE_PRUEFUNG = Duration.ofSeconds(600L);

   static final By ANTWORT_FELD = By.name("frc-captcha-response");

   /** Zustand des Widgets, in dem es auf den Start wartet (Fork 1.0.14). */
   static final String ZUSTAND_WARTET = "unactivated";

   /** Zustand des Widgets nach einer fehlgeschlagenen Prüfung (Fork 1.0.14). */
   static final String ZUSTAND_FEHLER = "error";

   /**
    * Liest den Zustand des Widgets über das SDK-Objekt; ein leerer Text, wenn dieses Objekt nicht erreichbar ist,
    * und „keinWidget“, wenn noch kein Widget-iframe im Dokument steht (Fork 1.0.14). Ein Fehlergrund, den das SDK
    * melden kann, wird mit „|“ angehängt.
    */
   static final String JS_ZUSTAND = "try {"
      + "var feld = document.querySelector('iframe.frc-i-widget');"
      + "if (!feld) { return 'keinWidget'; }"
      + "var widget = feld.parentElement ? feld.parentElement.frcWidget : null;"
      + "if (!widget || typeof widget.getState !== 'function') { return ''; }"
      + "var zustand = widget.getState();"
      + "var fehler = '';"
      + "try { fehler = widget.getError ? (widget.getError() || '') : ''; } catch (fehlerFang) { }"
      + "return fehler ? (zustand + '|' + fehler) : ('' + zustand);"
      + "} catch (f) { return ''; }";

   /**
    * Stößt die Prüfung über das SDK-Objekt an, falls das die Seite nicht selbst tut (Fork 1.0.14).
    * Liefert „angestossen“, wenn der Aufruf durchging, sonst den Grund, warum nicht.
    */
   static final String JS_START = "try {"
      + "var feld = document.querySelector('iframe.frc-i-widget');"
      + "var widget = (feld && feld.parentElement) ? feld.parentElement.frcWidget : null;"
      + "if (!widget || typeof widget.start !== 'function') { return 'kein SDK-Objekt'; }"
      + "widget.start();"
      + "return 'angestossen';"
      + "} catch (f) { return '' + f; }";

   private FriendlyCaptcha() {
   }

   /**
    * Liefert true, wenn ein Wert des Antwortfelds eine fertige Lösung ist.
    */
   static boolean istGeloest(String wert) {
      return wert != null && !wert.isBlank() && !wert.startsWith(".");
   }

   /**
    * Liest den Zustand des Friendly-Captcha-Widgets.
    *
    * @return der Zustand wie „solving“, möglicherweise mit Fehlergrund angehängt, oder ein leerer Text, wenn das
    *         SDK-Objekt nicht erreichbar ist
    */
   static String leseZustand(WebDriver seleniumWebDriver) {
      try {
         Object zustand = ((JavascriptExecutor) seleniumWebDriver).executeScript(JS_ZUSTAND);
         return (zustand == null) ? "" : String.valueOf(zustand).trim();
      } catch (WebDriverException nichtLesbar) { // Fork 1.0.14: JavascriptException/NoSuchSessionException, kein generisches Exception
         Logger.debug("[FriendlyCaptcha] Zustand des Widgets nicht lesbar: " + nichtLesbar.getMessage().split("\n")[0]);
         return "";
      }
   }

   /**
    * Startet die Prüfung über das SDK-Objekt des Widgets.
    */
   static String startePruefung(WebDriver seleniumWebDriver) {
      try {
         Object grund = ((JavascriptExecutor) seleniumWebDriver).executeScript(JS_START);
         return (grund == null) ? "kein Ergebnis" : String.valueOf(grund);
      } catch (WebDriverException fehler) { // Fork 1.0.14: JavascriptException/NoSuchSessionException, kein generisches Exception
         return fehler.getMessage().split("\n")[0];
      }
   }

   /**
    * Liefert zu einem Widget-Zustand einen Text für die Anzeige im Protokoll der Bank.
    */
   static String zustandsText(String zustand) {
      String kern = kernZustand(zustand);
      if (kern.equals(ZUSTAND_WARTET)) {
         return "die Prüfung wartet auf den Start";
      }
      if (kern.equals("solving")) {
         return "die Prüfung läuft";
      }
      if (kern.equals("verifying")) {
         return "die Antwort wird geprüft";
      }
      if (kern.equals("verified")) {
         return "die Prüfung ist gelöst";
      }
      if (kern.equals("optOut") || kern.equals("skipped")) {
         return "die Prüfung wurde übersprungen";
      }
      if (kern.equals(ZUSTAND_FEHLER)) {
         return "die Prüfung hat einen Fehler gemeldet";
      }
      return "der Zustand ist unbekannt";
   }

   /**
    * Der reine Zustand ohne einen eventuell angehängten Fehlergrund.
    */
   static String kernZustand(String zustand) {
      if (zustand == null) {
         return "";
      }
      int trenner = zustand.indexOf('|');
      return (trenner >= 0) ? zustand.substring(0, trenner) : zustand;
   }

   /**
    * Das Zeitlimit in Millisekunden: Läuft die Prüfung nachweislich noch, gilt mindestens
    * {@link #WARTEZEIT_LAUFENDE_PRUEFUNG}, sonst das Limit des Aufrufers (Fork 1.0.17, Issue #26).
    */
   static long zeitlimit(String kernZustand, long warteLimit) {
      boolean laeuft = "solving".equals(kernZustand) || "verifying".equals(kernZustand);
      return laeuft ? Math.max(warteLimit, WARTEZEIT_LAUFENDE_PRUEFUNG.toMillis()) : warteLimit;
   }

   /**
    * Wartet bis zu {@code maxWarten} (bei laufender Prüfung länger, siehe {@link #zeitlimit}), bis die Prüfung gelöst ist. Ohne Friendly Captcha auf der Seite kehrt die Methode sofort zurück.
    *
    * @throws Exception wenn die Prüfung in der Zeit nicht fertig wird oder die Seite sie als Fehler meldet
    */
   public static void warteAufLoesung(WebDriver seleniumWebDriver, String logIdent, Duration maxWarten) throws Exception {
      warteAufLoesung(seleniumWebDriver, logIdent, maxWarten, () -> { });
   }

   /**
    * Wie {@link #warteAufLoesung(WebDriver, String, Duration)}, ruft aber in jeder Warterunde zusätzlich
    * {@code jeRunde} auf, z. B. um ein Cookie-Overlay zu schließen, das erst während der Prüfung erscheint
    * (Fork 1.0.17, Issue #26).
    */
   public static void warteAufLoesung(WebDriver seleniumWebDriver, String logIdent, Duration maxWarten, Runnable jeRunde) throws Exception {
      String getLogMethod = "[FriendlyCaptcha] ";
      List<WebElement> felder = seleniumWebDriver.findElements(ANTWORT_FELD);
      if (felder.isEmpty()) {
         Logger.debug(logIdent + getLogMethod + "kein Friendly Captcha auf der Seite");
         return;
      }

      long warteLimit = (maxWarten == null || maxWarten.toMillis() <= 0L) ? STANDARD_WARTEZEIT.toMillis() : maxWarten.toMillis();
      Logger.info(logIdent + getLogMethod + "Warten auf die automatische Anti-Roboter-Prüfung (max. " + (warteLimit / 1000L) + "s) ...");
      WebProgressMonitor.log("Warte auf die automatische Anti-Roboter-Prüfung der Bank (Friendly Captcha) ...");

      long anfang = System.currentTimeMillis();
      String letzterStatus = null;
      String letzterZustand = null;
      String wert = null;
      int runden = 0;
      boolean selbstAngestossen = false;

      while (true) {
         long rundenAnfang = System.currentTimeMillis(); // Fork 1.0.17
         jeRunde.run(); // Fork 1.0.17
         felder = seleniumWebDriver.findElements(ANTWORT_FELD);
         if (felder.isEmpty()) {
            Logger.debug(logIdent + getLogMethod + "Antwortfeld nicht mehr vorhanden, mache weiter ...");
            return;
         }

         wert = felder.get(0).getDomProperty("value");
         if (istGeloest(wert)) {
            Logger.info(logIdent + getLogMethod + "Anti-Roboter-Prüfung abgeschlossen (" + wert.length() + " Zeichen)");
            return;
         }

         long verstrichen = System.currentTimeMillis() - anfang;
         String zustand = leseZustand(seleniumWebDriver);

         if (wert != null && !wert.equals(letzterStatus)) {
            Logger.debug(logIdent + getLogMethod + "Status: " + wert);
            letzterStatus = wert;
         }

         if (!zustand.isEmpty() && !zustand.equals(letzterZustand)) {
            Logger.info(logIdent + getLogMethod + "Zustand des Widgets: " + zustand + " nach " + (verstrichen / 1000L) + "s");
            letzterZustand = zustand;
         }

         String kernZustand = kernZustand(zustand);

         if (kernZustand.equals(ZUSTAND_FEHLER)) {
            // Die Seite meldet das Problem meist auch im Widget selbst, z. B. bei Werbeblockern
            String grund = zustand.contains("|") ? zustand.substring(zustand.indexOf('|') + 1) : "";
            Logger.error(logIdent + getLogMethod + "Anti-Roboter-Prüfung meldet einen Fehler" + (grund.isEmpty() ? "" : ": " + grund));
            throw new Exception(
               "Die automatische Anti-Roboter-Prüfung der Bank (Friendly Captcha) meldet einen Fehler"
                  + (grund.isEmpty() ? "" : " (" + grund + ")")
                  + ". Bitte Werbeblocker oder Datenschutz-Erweiterungen prüfen und erneut versuchen."
            );
         }

         if (kernZustand.equals("optOut") || kernZustand.equals("skipped")) {
            // Browser sagt „kein Tracking“: Friendly Captcha löst dann nicht. Weitermachen, damit die
            // Seite selbst entscheiden kann, ob sie das annimmt, statt hier bis zum Timeout zu warten.
            Logger.warn(logIdent + getLogMethod + "Anti-Roboter-Prüfung wird vom Browser übersprungen (" + kernZustand + ")");
            WebProgressMonitor.log("Die automatische Anti-Roboter-Prüfung wurde vom Browser übersprungen - versuche trotzdem anzumelden ...");
            return;
         }

         if (!selbstAngestossen && kernZustand.equals(ZUSTAND_WARTET) && verstrichen >= 10_000L) {
            // Die Seite startet die Prüfung üblicherweise selbst, sobald in ihr Formular getippt wird.
            // Passiert das nicht, wird sie über das SDK-Objekt des Widgets nachgeholt.
            String erfolg = startePruefung(seleniumWebDriver);
            selbstAngestossen = true;
            if (erfolg.equals("angestossen")) {
               Logger.info(logIdent + getLogMethod + "Prüfung wurde nicht von der Seite gestartet, jetzt selbst angestossen");
               WebProgressMonitor.log("Die automatische Anti-Roboter-Prüfung läuft - das kann je nach Rechner bis zu einer Minute dauern ...");
            } else {
               Logger.debug(logIdent + getLogMethod + "Prüfung ließ sich nicht selbst starten: " + erfolg);
            }
         }

         // Alle 30 Sekunden eine Zeile im Protokoll der Bank, damit erkennbar bleibt, dass etwas geschieht.
         // info statt debug: Fehlerberichte enthalten in der Regel nur den normalen Protokollumfang.
         if (runden > 0 && runden % 60 == 0) {
            Logger.info(logIdent + getLogMethod + "noch keine Antwort nach " + (verstrichen / 1000L) + "s, " + zustandsText(zustand)
               // Fork 1.0.17: zeigt, ob der Browser überlastet ist (sonst wenige Millisekunden)
               + ", Antwortzeit des Browsers " + (System.currentTimeMillis() - rundenAnfang) + " ms");
            WebProgressMonitor.log("Die automatische Anti-Roboter-Prüfung der Bank läuft weiter - " + (verstrichen / 1000L) + " Sekunden ...");
         }

         if (verstrichen >= zeitlimit(kernZustand, warteLimit)) { // Fork 1.0.17
            warteLimit = verstrichen;
            break;
         }

         Thread.sleep(500L);
         runden++;
      }

      throw new Exception(
         "Die automatische Anti-Roboter-Prüfung der Bank (Friendly Captcha) wurde nicht innerhalb von "
            + (warteLimit / 1000L)
            + " Sekunden abgeschlossen (Status "
            + wert
            + ", "
            + zustandsText(letzterZustand)
            + "). Bitte später erneut versuchen; tritt das wiederholt auf, ist womöglich die Verbindung zur Prüf-Seite gestört."
      );
   }
}
