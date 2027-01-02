/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Gemeinsames aller Seiten des neuen Portals der Ikano Bank (Issue #40). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikanobank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import java.time.Duration;
import java.util.List;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Das Portal (PrimeFaces) tauscht nach fast jeder Eingabe Teile der Seite aus. Gelesen und geklickt wird deshalb erst, wenn keine Anfrage
 * mehr offen ist.
 */
class Portalseite {
   private static final String FORMULAR = "contentForm:";
   private static final String ANGEMELDET = "/iss/auth/";
   /** Kein Fehler: Die Bank zeigt nur einen Teil der Umsätze. */
   private static final String ZU_VIELE = "zu viele Treffer";

   private static final String JS_RUHT = "return document.readyState === 'complete' && !!window.PrimeFaces && PrimeFaces.ajax.Queue.isEmpty();";
   private static final String JS_FEHLER = "return [...document.querySelectorAll('.ui-messages-error, .ui-message-error, .ui-growl-error')]"
      + ".map(e => e.textContent.replace(/\\s+/g, ' ').trim()).filter((t, i, alle) => t && !t.includes('" + ZU_VIELE + "') && alle.indexOf(t) === i).join(' ');";
   private static final String JS_ZU_VIELE = "return [...document.querySelectorAll('.ui-messages, .ui-growl')].some(e => e.textContent.includes('" + ZU_VIELE + "'));";

   private final WebDriver browser;

   Portalseite(WebDriver browser) {
      this.browser = browser;
   }

   static By feld(String name) {
      return By.id(FORMULAR + name);
   }

   WebDriver browser() {
      return browser;
   }

   boolean ruht() {
      return Boolean.TRUE.equals(js(JS_RUHT));
   }

   boolean istAngemeldet() {
      return String.valueOf(browser.getCurrentUrl()).contains(ANGEMELDET);
   }

   /** Fehlermeldung der Bank auf der Seite, sonst leer. */
   String meldung() {
      return String.valueOf(js(JS_FEHLER));
   }

   boolean istEingeschraenkt() {
      return Boolean.TRUE.equals(js(JS_ZU_VIELE));
   }

   /** Erklärt, warum es nicht weitergeht: möglichst mit der Meldung der Bank, sonst mit {@code sonst}. */
   String hindernis(String sonst) {
      String meldung;
      try {
         meldung = meldung();
      } catch (JavascriptException nichtLesbar) {
         meldung = "";
      }
      return meldung.isEmpty() ? sonst + " " + EntwicklerHinweis.TEXT : "Meldung der Ikano Bank: " + meldung;
   }

   /** Füllt ein Feld aus und verlässt es; die Seite prüft den Inhalt dann und tauscht das Feld aus. */
   void fuelle(By feld, String name, String eingabe) throws Exception {
      Formularfelder.fuelle(() -> browser.findElement(feld), name, eingabe, () -> { });
      browser.findElement(feld).sendKeys(Keys.TAB);
      warten(30L).until(b -> ruht());
      if (!eingabe.equals(browser.findElement(feld).getDomProperty("value"))) {
         throw new Exception(hindernis("Die Ikano Bank hat die Eingabe im Feld „" + name + "“ geändert."));
      }
   }

   /** Klickt einen Menüpunkt an, auch wenn sein Untermenü zugeklappt ist. */
   void waehle(String menuepunkt) throws Exception {
      List<WebElement> punkte = browser.findElements(By.cssSelector("[id='" + FORMULAR + "menu'] a[aria-label='" + menuepunkt + "']"));
      if (punkte.isEmpty()) {
         throw new Exception(hindernis("Der Menüpunkt „" + menuepunkt + "“ fehlt auf der Seite der Ikano Bank."));
      }
      Formularfelder.klicke(browser, punkte.get(0));
   }

   Object js(String skript) {
      return ((JavascriptExecutor) browser).executeScript(skript);
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(300L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
