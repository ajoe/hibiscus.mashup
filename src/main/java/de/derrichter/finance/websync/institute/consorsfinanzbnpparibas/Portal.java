/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontostand und Umsätze aus dem Portal der Consors Finanz. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import de.derrichter.finance.websync.connector.NetworkCapture;
import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import java.time.Duration;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Das Portal (Angular) lädt Kontostand und Umsätze als JSON, alle Umsätze auf einmal. Der Abruf liest diese Antworten mit: Die Namen der
 * Dienste enthalten Versionsnummern und ändern sich, und auf der Seite tragen auch gebuchte Umsätze die Klasse „pending-transaction“.
 */
class Portal {
   private static final String DIENST = "/api/jsonws/invoke";
   /** Fehlt, bis die Anwendung nach der Anmeldung die Daten der Sitzung geladen hat. */
   private static final By KOPFZEILE = By.cssSelector("app-root app-header");
   private static final By ZU_DEN_UMSAETZEN = By.cssSelector("a.menu-link[href='#/umsatze']");
   /** Die Anwendung merkt sich den Verfügungsrahmen, sobald der Kontostand geladen ist. */
   private static final String KONTO_GELADEN = "return sessionStorage.getItem('overdraftLimit') !== null;";
   private static final String UMSAETZE_GELADEN = "return document.querySelector('.transactions-table-container, .no-transactions') !== null;";
   private static final String FEHLERSEITE = "return location.hash.startsWith('#/error-page');";

   private final WebDriver browser;

   Portal(WebDriver browser) {
      this.browser = browser;
   }

   WebDriver browser() {
      return browser;
   }

   boolean istAngemeldet() {
      return !browser.findElements(KOPFZEILE).isEmpty();
   }

   /** Angaben der Bank zum angemeldeten Kunden, darunter Kontonummer und IBAN. */
   JSONObject sitzung() {
      Object sitzung = js("return sessionStorage.getItem('sessionInfo');");
      return sitzung == null ? new JSONObject() : new JSONObject(sitzung.toString());
   }

   /** Kontostand und verfügbarer Betrag; die Startseite lädt sie nach der Anmeldung. */
   JSONObject konto() throws Exception {
      return antwort(KONTO_GELADEN, "accountBalance", "Der Kontostand der Consors Finanz ließ sich nicht laden.");
   }

   JSONArray umsaetze() throws Exception {
      List<WebElement> menue = browser.findElements(ZU_DEN_UMSAETZEN);
      if (menue.isEmpty()) {
         throw new Exception("Der Menüpunkt „Umsätze“ fehlt auf der Seite der Consors Finanz. " + EntwicklerHinweis.TEXT);
      }
      Formularfelder.klicke(browser, menue.get(0));
      return antwort(UMSAETZE_GELADEN, "transactions", "Die Umsätze der Consors Finanz ließen sich nicht laden.").getJSONArray("transactions");
   }

   /** @return die jüngste Antwort mit diesem Feld; gelesen wird erst, wenn die Seite sie verarbeitet hat, vorher fehlt ihr Inhalt */
   private JSONObject antwort(String geladen, String feld, String fehler) throws Exception {
      Exception grund = null;
      try {
         warten(60L).until(b -> Boolean.TRUE.equals(js(geladen)) || Boolean.TRUE.equals(js(FEHLERSEITE)));
      } catch (TimeoutException nichtErkannt) {
         grund = nichtErkannt; // Vielleicht hat sich nur das Merkmal geändert, deshalb trotzdem in den Antworten nachsehen
      }

      JSONObject gefunden = null;
      for (NetworkCapture.Response antwort : NetworkCapture.responses(browser, adresse -> adresse.contains(DIENST), art -> art.contains("json"))) {
         JSONObject inhalt = antwort.getBody() == null ? null : new JSONObject(antwort.getBody()).optJSONObject("response");
         if (inhalt != null && !inhalt.isNull(feld)) {
            gefunden = inhalt;
         }
      }
      if (gefunden == null) {
         throw new Exception(
            Boolean.TRUE.equals(js(FEHLERSEITE))
               ? "Meldung der Consors Finanz: Es ist ein Problem aufgetreten. Bitte versuchen Sie es später noch einmal."
               : fehler + " " + EntwicklerHinweis.TEXT,
            grund
         );
      }
      return gefunden;
   }

   Object js(String skript, Object... werte) {
      return ((JavascriptExecutor) browser).executeScript(skript, werte);
   }

   FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(300L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
