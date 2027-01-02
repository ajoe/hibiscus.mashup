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
package de.derrichter.finance.websync.institute.leaseplanbank;

import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class WebAuth {
   // Fork 1.0.19: Anmeldung und Abmeldung auf sparen.ayvensbank.de, die Seiten der LeasePlan Bank sind abgeschaltet (Issue #33)
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";

      try {
         Logger.info("[WebSync:LeasePlanBank] " + getLogMethod + "Anmeldung bei der Ayvens Bank (früher LeasePlan Bank) ...");
         new NeuesPortal(seleniumWebDriver, NeuesPortal.BASIS, WebProgressMonitor::log).anmelden(responseLogin, responsePassword, WebAuth::frageCode);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:LeasePlanBank] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   private static String frageCode(String text) throws Exception {
      try {
         // Fork 1.0.24: Die Bank verschickt jetzt 8 statt 6 Stellen, askTAN lässt nur 6 zu
         return WebDialogs.askSecCode("mobileTAN", text, 6, 10, "institutlogo-leaseplanbank.png");
      } catch (OperationCanceledException abbruch) {
         throw new Exception("Abbruch der mobileTAN-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      new NeuesPortal(seleniumWebDriver, NeuesPortal.BASIS, WebProgressMonitor::log).abmelden();
      Logger.info("[WebSync:LeasePlanBank] [WebLogout] Logout bei der Ayvens Bank war erfolgreich");
   }
}
