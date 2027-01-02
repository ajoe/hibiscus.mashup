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
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class WebAuth {
   // Fork 1.0.20: Anmeldung im neuen Banking (Issue #38), die bisherige Anmeldeseite gibt es nicht mehr
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";

      try {
         Logger.info("[WebSync:BankOfScotland] " + getLogMethod + "BankOfScotland-Login aufrufen ... (GET " + NeueAnmeldung.BASIS + ")");
         new NeueAnmeldung(seleniumWebDriver, NeueAnmeldung.BASIS, WebAuth::frageMtan).anmelden(responseLogin, responsePassword);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   private static String frageMtan(String text) throws Exception {
      try {
         return WebDialogs.askTAN("mobileTAN", text, "institutlogo-bankofscotland.png");
      } catch (OperationCanceledException abbruch) {
         throw new Exception("Abbruch der mobileTAN-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
      }
   }

   // Fork 1.0.20: Abmeldung im neuen Banking (Issue #38)
   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      new Umsatzseite(seleniumWebDriver, NeueAnmeldung.BASIS).abmelden();
      Logger.info("[WebSync:BankOfScotland] [WebLogout] Logout bei der '" + "Bank of Scotland" + "' war erfolgreich");
   }
}
