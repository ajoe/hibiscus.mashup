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
package de.derrichter.finance.websync.institute.ikanobank;

import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

public class WebAuth {
   // Fork 1.0.24: Anmeldung auf der neuen Seite im Browser statt mit HtmlUnit (Issue #40)
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      try {
         Logger.info("[WebSync:IkanoBank] [WebLogin] IkanoBank-Login aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(new Portalseite(seleniumWebDriver), InstitutOptions.LOGIN_URL, responseLogin, responsePassword);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:IkanoBank] [WebLogin] Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   /** Eine reine Zahl ist wie bisher die Vertragsnummer, alles andere ein Benutzername. */
   static void melde(Portalseite seite, String adresse, String kennung, String passwort) throws Exception {
      boolean vertragsnummer = kennung.matches("\\d+");
      By feld = Portalseite.feld(vertragsnummer ? "identificationNo" : "userName");
      By knopf = Portalseite.feld(vertragsnummer ? "submitLoginIdNo" : "submitLoginUser");
      By kennwort = Portalseite.feld("agPassword");
      WebDriver browser = seite.browser();

      browser.get(adresse);
      try {
         seite.warten(45L).until(b -> seite.ruht() && !b.findElements(kennwort).isEmpty());
         if (!vertragsnummer) {
            Formularfelder.klicke(browser, browser.findElement(Portalseite.feld("loginTypeRadio:1_clone")));
         }
         seite.warten(30L).until(b -> seite.ruht() && !b.findElements(feld).isEmpty() && !b.findElements(knopf).isEmpty());
      } catch (TimeoutException fehlt) {
         throw new Exception(seite.hindernis("Die Anmeldeseite der Ikano Bank zeigt nicht die erwarteten Felder."), fehlt);
      }

      seite.fuelle(feld, vertragsnummer ? "Vertragsnummer" : "Benutzername", kennung);
      // Das Passwortfeld behält den Fokus: Verlässt man es, tauscht die Seite es aus
      Formularfelder.fuelle(() -> browser.findElement(kennwort), "Passwort", passwort, () -> { });
      Formularfelder.klicke(browser, browser.findElement(knopf));
      try {
         seite.warten(60L).until(b -> seite.ruht() && (seite.istAngemeldet() || !seite.meldung().isEmpty()));
      } catch (TimeoutException keineAntwort) {
         throw new Exception(seite.hindernis("Die Ikano Bank hat auf die Anmeldung nicht reagiert."), keineAntwort);
      }
      if (!seite.istAngemeldet()) {
         throw new Exception(seite.hindernis("Die Anmeldung bei der Ikano Bank ist fehlgeschlagen."));
      }
   }

   // Fork 1.0.24: Abmeldung auf der neuen Seite (Issue #40)
   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      Portalseite seite = new Portalseite(seleniumWebDriver);
      seite.waehle("Abmelden");
      try {
         seite.warten(30L).until(b -> !seite.istAngemeldet());
      } catch (TimeoutException unbekannt) {
         throw new Exception(seite.hindernis("Die Ikano Bank hat die Abmeldung nicht bestätigt."), unbekannt);
      }
      Logger.info("[WebSync:IkanoBank] [WebLogout] Logout bei der Ikano Bank war erfolgreich");
   }
}
