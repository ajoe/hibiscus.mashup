/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Anmeldung zur Ikea Family Visa mit Freigabe in der App. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.util.function.Consumer;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

/** Die Bank fragt nur nach der E-Mail-Adresse, alles Weitere geschieht in der App. */
public final class WebAuth {
   private static final By EMAIL = By.id("log-in-email");
   private static final By ANMELDEN = By.cssSelector("#haapi form button[type='submit']");
   private static final By NUR_NOTWENDIGE_COOKIES = By.id("onetrust-reject-all-handler");
   private static final long APP_FREIGABE = 240L;
   /** Sichtbare Meldung im Anmeldeformular, sonst leer. Wie die Bank Fehler auszeichnet, ist nicht bekannt. */
   private static final String MELDUNG = """
      return [...document.querySelectorAll('#haapi [class*="error" i]')].filter(e => e.offsetParent !== null)
        .map(e => e.textContent.replace(/\\s+/g, ' ').trim()).filter((t, i, alle) => t && alle.indexOf(t) === i).join(' – ');
      """;

   private WebAuth() {
   }

   public static void anmelden(WebDriver browser, String email) throws Exception {
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         melde(Kartenportal.der(browser), email.trim(), APP_FREIGABE, WebProgressMonitor::log);
      } catch (Exception error) { // NOPMD - die E-Mail-Adresse darf in keiner Meldung stehen
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler:\n" + ExceptionUtils.getStackTrace(error).replace(email.trim(), "*******"));
         throw new Exception(String.valueOf(error.getMessage()).replace(email.trim(), "*******")); // NOPMD - ohne Ursache, sie steht bereinigt im Protokoll
      }
   }

   static void melde(Kartenportal portal, String email, long freigabe, Consumer<String> fortschritt) throws Exception {
      if (!email.matches("\\S+@\\S+")) {
         throw new Exception("Die Ikea Family Visa braucht als Kundenkennung Ihre E-Mail-Adresse im Onlinebanking der Ikano Bank.");
      }

      WebDriver browser = portal.browser();
      portal.oeffneAnmeldung();
      try {
         portal.warten(45L).until(b -> !b.findElements(EMAIL).isEmpty() && !b.findElements(ANMELDEN).isEmpty());
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Anmeldeseite der Ikano Bank zeigt nicht die erwarteten Felder. " + EntwicklerHinweis.TEXT, fehlt);
      }
      Formularfelder.fuelle(() -> browser.findElement(EMAIL), "E-Mail-Adresse", email, () -> lehneCookiesAb(browser));
      Formularfelder.klicke(browser, browser.findElement(ANMELDEN));

      fortschritt.accept("Bitte geben Sie die Anmeldung jetzt in der App zur Ikea Family Visa frei ...");
      warteAufFreigabe(portal, freigabe);
   }

   private static void lehneCookiesAb(WebDriver browser) {
      browser.findElements(NUR_NOTWENDIGE_COOKIES).forEach(knopf -> Formularfelder.klicke(browser, knopf));
   }

   private static void warteAufFreigabe(Kartenportal portal, long sekunden) throws Exception {
      try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(
         "Ikea Family Visa: Freigabe in der App",
         "Bitte bestätigen Sie die Anmeldung in der App zu Ihrer Ikea Family Visa.\n\nDieses Fenster schließt sich danach von selbst.",
         InstitutOptions.LOGO_PATH
      )) {
         portal.warten(sekunden).until(b -> hinweis.istAbgebrochen() || portal.istAngemeldet() || !meldung(portal).isEmpty());
         if (hinweis.istAbgebrochen()) {
            throw new Exception("Warten auf die Freigabe in der App zur Ikea Family Visa durch Benutzer abgebrochen (OperationCanceledException)");
         }
         if (!portal.istAngemeldet()) {
            throw new Exception("Meldung der Ikano Bank: " + meldung(portal));
         }
      } catch (TimeoutException keineFreigabe) {
         throw new Exception(
            "Die Anmeldung wurde nicht rechtzeitig in der App zur Ikea Family Visa freigegeben. Kam dort keine Anfrage an, prüfen Sie bitte die E-Mail-Adresse.",
            keineFreigabe
         );
      }
   }

   private static String meldung(Kartenportal portal) {
      return String.valueOf(portal.js(MELDUNG));
   }

   public static void abmelden(WebDriver browser) throws Exception {
      Kartenportal.der(browser).meldeAb();
   }
}
