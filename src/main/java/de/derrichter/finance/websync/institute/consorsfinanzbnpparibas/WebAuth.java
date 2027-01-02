/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

public class WebAuth {
   private static final By KONTONUMMER = By.cssSelector("input[id$='loginForm:handle']");
   private static final By PASSWORT = By.cssSelector("input[id$='loginForm:password']");
   private static final By ANMELDEN = By.cssSelector("button.cfg-login-button");

   private static final String COOKIES_ABLEHNEN = """
      const knopf = document.getElementById('onetrust-reject-all-handler');
      if (knopf && knopf.getClientRects().length > 0) { knopf.click(); }
      """;
   /** Statt des Textes der Bank: Er nennt den Namen des Geräts, und der soll nicht im Protokoll stehen. */
   private static final String APP_BESTAETIGUNG = "Die Consors Finanz verlangt von Zeit zu Zeit, dass Sie Ihre Identität bestätigen. Bitte melden Sie sich "
      + "dazu einmal in der Consors Finanz App an, auf dem Gerät, das für AppTAN aktiviert ist, und starten Sie den Abruf danach erneut.";
   /** Meldung der Anmeldeseite, sonst leer. */
   private static final String MELDUNG = """
      const sichtbar = e => e && e.getClientRects().length > 0;
      const text = e => e.textContent.replace(/\\s+/g, ' ').trim();
      if (sichtbar(document.getElementById('alertModalErrorAppTanLogin2FA'))) { return arguments[0]; }
      const texte = [...document.querySelectorAll('.hbk-modal-error')].filter(sichtbar)
        .flatMap(f => [...f.querySelectorAll('.hbk-modal-error-title, .hbk-modal-error-description')].map(text))
        .concat([...document.querySelectorAll('.login-error-message')].map(text)).filter(t => t);
      return texte.length ? 'Meldung der Consors Finanz: ' + texte.join(' – ') : '';
      """;

   // Fork 1.0.24: Anmeldung am neuen Portal im Browser statt mit HtmlUnit (Issue #48)
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      try {
         Logger.info("[WebSync:ConsorsFinanz] [WebLogin] ConsorsFinanz-Login aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(new Portal(seleniumWebDriver), InstitutOptions.LOGIN_URL, responseLogin, responsePassword);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:ConsorsFinanz] [WebLogin] Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   static void melde(Portal portal, String adresse, String kontonummer, String passwort) throws Exception {
      WebDriver browser = portal.browser();
      browser.get(adresse);
      try {
         portal.warten(45L).until(b -> !b.findElements(PASSWORT).isEmpty());
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Anmeldeseite der Consors Finanz zeigt nicht die erwarteten Felder. " + EntwicklerHinweis.TEXT, fehlt);
      }

      Runnable cookiesAblehnen = () -> portal.js(COOKIES_ABLEHNEN);
      Formularfelder.fuelle(() -> browser.findElement(KONTONUMMER), "Kontonummer", kontonummer, cookiesAblehnen);
      Formularfelder.fuelle(() -> browser.findElement(PASSWORT), "Passwort", passwort, cookiesAblehnen);
      try {
         portal.warten(10L).until(b -> b.findElement(ANMELDEN).isEnabled());
      } catch (TimeoutException gesperrt) {
         throw new Exception(
            "Die Consors Finanz nimmt die Zugangsdaten so nicht an: Die Kontonummer hat 5 bis 10 Ziffern, das Passwort 5 bis 32 Zeichen.", gesperrt
         );
      }
      Formularfelder.klicke(browser, browser.findElement(ANMELDEN));

      try {
         portal.warten(60L).until(b -> portal.istAngemeldet() || !meldung(portal).isEmpty());
      } catch (TimeoutException keineAntwort) {
         throw new Exception(
            browser.findElements(PASSWORT).isEmpty()
               ? "Nach der Anmeldung zeigt die Consors Finanz eine unbekannte Seite. Bitte melden Sie sich einmal selbst im Browser an und erledigen Sie, "
                  + "was die Bank dort verlangt, zum Beispiel ein neues Passwort. Hilft das nicht: " + EntwicklerHinweis.TEXT
               : "Die Consors Finanz hat auf die Anmeldung nicht reagiert. " + EntwicklerHinweis.TEXT,
            keineAntwort
         );
      }
      if (!portal.istAngemeldet()) {
         throw new Exception(meldung(portal));
      }
   }

   private static String meldung(Portal portal) {
      return String.valueOf(portal.js(MELDUNG, APP_BESTAETIGUNG));
   }

   // Fork 1.0.24: Abmeldung am neuen Portal (Issue #48)
   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      meldeAb(new Portal(seleniumWebDriver), InstitutOptions.LOGOUT_URL);
      Logger.info("[WebSync:ConsorsFinanz] [WebLogout] Logout bei der Consors Finanz war erfolgreich");
   }

   /** Der Knopf „Ausloggen“ ruft nach einer Rückfrage dieselbe Adresse auf; danach erscheint wieder die Anmeldeseite. */
   static void meldeAb(Portal portal, String adresse) throws Exception {
      portal.browser().get(adresse);
      try {
         portal.warten(30L).until(b -> !b.findElements(PASSWORT).isEmpty());
      } catch (TimeoutException unbekannt) {
         throw new Exception("Die Consors Finanz hat die Abmeldung nicht bestätigt. " + EntwicklerHinweis.TEXT, unbekannt);
      }
   }
}
