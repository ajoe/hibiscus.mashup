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
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.WebDriver;

public class WebAuth {
   // Fork 1.0.19: Anmeldung, Bestätigung und Abmeldung auf den Seiten von raisin.com (Issue #34)
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";

      try {
         Logger.info("[WebSync:WeltSparen] " + getLogMethod + "Anmeldung bei Raisin (früher WeltSparen) ...");
         neueSeite(seleniumWebDriver).anmelden(responseLogin, responsePassword);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:WeltSparen] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   static NeueSeite neueSeite(WebDriver seleniumWebDriver) {
      return new NeueSeite(seleniumWebDriver, NeueSeite.BASIS, new Dialoge());
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      neueSeite(seleniumWebDriver).abmelden();
      Logger.info("[WebSync:WeltSparen] [WebLogout] Logout bei Raisin war erfolgreich");
   }

   private static final class Dialoge implements NeueSeite.Rueckfragen {
      @Override
      public String frageMtan(String text) throws Exception {
         try {
            return WebDialogs.askTAN("mobileTAN", text, "institutlogo-weltsparen.png");
         } catch (OperationCanceledException abbruch) {
            throw new Exception("Abbruch der mobileTAN-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
         }
      }

      @Override
      public void zeigeAppHinweis(String text, Consumer<BooleanSupplier> warten) {
         WebProgressMonitor.log("Warte auf die Freigabe in der Raisin-App ...");
         try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige("Raisin: Freigabe in der App", text, "institutlogo-weltsparen.png")) {
            warten.accept(hinweis::istAbgebrochen);
         }
      }
   }
}
