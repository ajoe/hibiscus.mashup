/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): An- und Abmeldung beim Altersvorsorgedepot der DWS. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dwsaltersvorsorge;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import java.util.Locale;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

public final class WebAuth {
   private static final By BENUTZER = By.cssSelector("input[data-test-id='username']");
   private static final By PASSWORT = By.cssSelector("input[data-test-id='password']");
   private static final By ANMELDEN = By.cssSelector("button[data-test-id='login-button']");
   private static final String ANGEMELDET = "ANGEMELDET";

   /** „ANGEMELDET“, eine Meldung der Bank oder leer. Einen Zugriffsschlüssel hat schon die Anmeldeseite, deshalb zählt der Name der Ansicht. */
   private static final String STAND = """
      const ansicht = location.hash.replace(/^#\\/?/, '');
      if (ansicht && !ansicht.startsWith('login') && sessionStorage.getItem('accessToken')) return 'ANGEMELDET';
      const titel = document.querySelector('[data-test-id="alert-title"]');
      const texte = titel ? [titel.parentElement] : [...document.querySelectorAll('[data-test-id="login-form"] small[data-test-id]')];
      return texte.map(e => e.innerText.replace(/\\s+/g, ' ').trim()).filter(t => t).join(' – ');
      """;
   private static final String ABMELDEN = """
      const knopf = [...document.querySelectorAll('span')].filter(e => e.textContent.trim() === 'Abmelden').pop();
      if (knopf) knopf.click();
      return knopf ? 'ja' : '';
      """;
   private static final String ABGEMELDET = "return location.hash.replace(/^#\\/?/, '').startsWith('login') ? 'ja' : '';";

   private WebAuth() {
   }

   public static WebDriver loginWithSelenium(String benutzer, String passwort, WebDriver browser, String optionen) throws Exception {
      String kennung = kennung(benutzer);
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         browser.get(InstitutOptions.LOGIN_URL);
         melde(new Seite(browser), kennung, passwort, 60L);
         return browser;
      } catch (Exception fehler) { // NOPMD - Zugangsdaten dürfen in keiner Meldung stehen
         String text = String.valueOf(fehler.getMessage()).replace(benutzer, "*******").replace(kennung, "*******").replace(passwort, "*******");
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler (" + fehler.getClass().getSimpleName() + "): " + text);
         throw new Exception(text); // NOPMD - ohne Ursache, deren Text könnte die Zugangsdaten enthalten
      }
   }

   static void melde(Seite seite, String kennung, String passwort, long sekunden) throws Exception {
      WebDriver browser = seite.browser();
      try {
         seite.warten(sekunden).until(b -> !b.findElements(BENUTZER).isEmpty() && !b.findElements(PASSWORT).isEmpty() && b.findElement(ANMELDEN).isEnabled());
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Anmeldeseite der DWS zeigt nicht die erwarteten Felder. " + EntwicklerHinweis.TEXT, fehlt);
      }
      Formularfelder.fuelle(() -> browser.findElement(BENUTZER), "Vertragsnummer oder E-Mail-Adresse", kennung, () -> { });
      Formularfelder.fuelle(() -> browser.findElement(PASSWORT), "PIN oder Passwort", passwort, () -> { });
      Formularfelder.klicke(browser, browser.findElement(ANMELDEN));

      String stand;
      try {
         stand = seite.warten(sekunden).until(b -> {
            String text = seite.js(STAND);
            return text.isEmpty() ? null : text;
         });
      } catch (TimeoutException bleibt) {
         throw new Exception("Die DWS zeigt nach der Anmeldung nicht die erwartete Seite. " + EntwicklerHinweis.TEXT, bleibt);
      }
      if (!ANGEMELDET.equals(stand)) {
         throw new Exception("Die DWS hat die Anmeldung abgelehnt: " + stand);
      }
   }

   public static void abmelden(WebDriver browser) throws Exception {
      Seite seite = new Seite(browser);
      if (seite.js(ABMELDEN).isEmpty()) {
         throw new Exception("DWS: Die Seite zeigt keinen Knopf „Abmelden“");
      }
      try {
         seite.warten(20L).until(b -> !seite.js(ABGEMELDET).isEmpty());
      } catch (TimeoutException bleibt) {
         throw new Exception("DWS: Abmeldung nicht bestätigt", bleibt);
      }
   }

   /** Die Seite schreibt die Vertragsnummer selbst groß; vorher angepasst, stimmt das Feld beim Prüfen der Eingabe überein. */
   static String kennung(String benutzer) {
      String ohneRand = benutzer.trim();
      return ohneRand.contains("@") ? ohneRand : ohneRand.replaceAll("\\s", "").toUpperCase(Locale.ROOT);
   }
}
