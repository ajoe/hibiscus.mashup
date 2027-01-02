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
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.util.function.Consumer;
import org.openqa.selenium.By;
import org.openqa.selenium.Keys;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

// Fork 1.0.28: ganz neu für die umgebaute Anmeldung der Postbank; der alte Ablauf erkannte die Freigabe mit BestSign nicht mehr
public final class WebAuth {
   private static final By KENNUNG = By.cssSelector("form[data-test='oneIdForm'] input");
   private static final By WEITER = By.cssSelector("form[data-test='oneIdForm'] button[type='submit']");
   private static final By PASSWORT = By.cssSelector("form[data-test='passwordForm'] input[type='password']");
   private static final By EINLOGGEN = By.cssSelector("form[data-test='passwordForm'] button[type='submit']");
   private static final By ABMELDEN = By.cssSelector("[data-test='metaNavBarMenuLogout']");
   private static final long APP_FREIGABE = 300L;
   private static final String ANGEMELDET = "ANGEMELDET";
   private static final String FREIGABE = "FREIGABE";

   /** „ANGEMELDET“, „FREIGABE“, eine Meldung der Bank oder leer. Allgemeine Hinweise der Bank ({@code alertNotification}) sind kein Fehler. */
   private static final String STAND = """
      if (/^#\\/(?!login|logout)./.test(location.hash)) return 'ANGEMELDET';
      const da = e => e.getClientRects().length > 0;
      if ([...document.querySelectorAll('db-banking-2fa-panel, [data-test="availableMfaMethods"]')].some(da)) return 'FREIGABE';
      const stellen = '[data-test="oneIdError"], [data-test="passwordError"], [data-test="loginContent"] .db-alert__title, '
        + '[data-test="loginContent"] .db-alert__content, .db-toast__content-container';
      const texte = [...document.querySelectorAll(stellen)].filter(e => da(e) && !e.closest('[data-test="alertNotification"]'))
        .map(e => e.innerText.replace(/\\s+/g, ' ').trim());
      return texte.filter((t, i) => t && texte.indexOf(t) === i).join(' – ');
      """;
   /** Das Cookie-Fenster liegt in einem eigenen Teilbaum, den die Suche des Treibers nicht erreicht. */
   private static final String COOKIES = """
      const fenster = document.querySelector('#usercentrics-root');
      const knopf = fenster && fenster.shadowRoot && fenster.shadowRoot.querySelector('button[data-testid="uc-deny-all-button"]');
      if (knopf) knopf.click();
      """;
   private static final String ABGEMELDET = "return /^#\\/(banking|logout)/.test(location.hash) ? '' : 'ja';";

   private WebAuth() {
   }

   public static WebDriver loginWithSelenium(String kennung, String passwort, WebDriver browser, String optionen) throws Exception {
      try {
         Logger.info(InstitutOptions.LOGIDENT + "[WebLogin] Anmeldung aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");
         browser.get(InstitutOptions.LOGIN_URL);
         melde(new Bankseite(browser, 60L), kennung.trim(), passwort, APP_FREIGABE, WebProgressMonitor::log);
         return browser;
      } catch (Exception fehler) { // NOPMD - Zugangsdaten dürfen in keiner Meldung stehen
         String text = String.valueOf(fehler.getMessage()).replace(kennung.trim(), "*******").replace(passwort, "*******");
         Logger.error(InstitutOptions.LOGIDENT + "[WebLogin] Fehler (" + fehler.getClass().getSimpleName() + "): " + text);
         throw new Exception(text); // NOPMD - ohne Ursache, deren Text könnte die Zugangsdaten enthalten
      }
   }

   static void melde(Bankseite seite, String kennung, String passwort, long freigabe, Consumer<String> fortschritt) throws Exception {
      WebDriver browser = seite.browser();
      warteAuf(seite, KENNUNG, "Postbank ID");
      Formularfelder.fuelle(() -> browser.findElement(KENNUNG), "Postbank ID", kennung, () -> seite.js(COOKIES));
      // Die Seite übernimmt die Postbank ID erst, wenn das Feld den Fokus verliert; der Klick über die Seite nimmt ihn nicht weg (#78)
      browser.findElement(KENNUNG).sendKeys(Keys.TAB);
      Formularfelder.klicke(browser, browser.findElement(WEITER));
      warteAuf(seite, PASSWORT, "Passwort");
      Formularfelder.fuelle(() -> browser.findElement(PASSWORT), "Passwort", passwort, () -> seite.js(COOKIES));
      Formularfelder.klicke(browser, browser.findElement(EINLOGGEN));

      String stand = stand(seite, 60L, "nach dem Passwort");
      if (FREIGABE.equals(stand)) {
         fortschritt.accept("Bitte geben Sie die Anmeldung jetzt mit BestSign frei ...");
         stand = warteAufFreigabe(seite, freigabe);
      }
      if (!ANGEMELDET.equals(stand)) {
         throw new Exception("Meldung der Postbank: " + stand);
      }
   }

   private static void warteAuf(Bankseite seite, By feld, String name) throws Exception {
      try {
         seite.warten(60L).until(b -> !b.findElements(feld).isEmpty() || !seite.js(STAND).isEmpty());
      } catch (TimeoutException fehlt) {
         throw new Exception("Die Anmeldeseite der Postbank zeigt das Feld „" + name + "“ nicht. " + EntwicklerHinweis.TEXT, fehlt);
      }
      if (seite.browser().findElements(feld).isEmpty()) {
         throw new Exception("Meldung der Postbank: " + seite.js(STAND));
      }
   }

   private static String stand(Bankseite seite, long sekunden, String wann) throws Exception {
      try {
         return seite.warten(sekunden).until(b -> {
            String stand = seite.js(STAND);
            return stand.isEmpty() ? null : stand;
         });
      } catch (TimeoutException bleibt) {
         throw new Exception("Die Postbank zeigt " + wann + " nicht die erwartete Seite. " + EntwicklerHinweis.TEXT, bleibt);
      }
   }

   private static String warteAufFreigabe(Bankseite seite, long sekunden) throws Exception {
      try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(
         "Postbank: Freigabe mit BestSign",
         "Bitte geben Sie die Anmeldung mit BestSign frei. Die Anfrage geht an Ihr bevorzugtes Gerät.\n\nDieses Fenster schließt sich danach von selbst.",
         InstitutOptions.LOGO_PATH
      )) {
         String stand = seite.warten(sekunden).until(b -> {
            String neu = hinweis.istAbgebrochen() ? FREIGABE : seite.js(STAND);
            return hinweis.istAbgebrochen() || !neu.isEmpty() && !FREIGABE.equals(neu) ? neu : null;
         });
         if (FREIGABE.equals(stand)) {
            throw new Exception("Warten auf die Freigabe mit BestSign durch Benutzer abgebrochen (OperationCanceledException)");
         }
         return stand;
      } catch (TimeoutException keineFreigabe) {
         throw new Exception("Die Anmeldung bei der Postbank wurde nicht rechtzeitig mit BestSign freigegeben.", keineFreigabe);
      }
   }

   public static void logoutWithSelenium(WebDriver browser, String optionen) throws Exception {
      Bankseite seite = new Bankseite(browser, 30L);
      try {
         seite.warten(15L).until(b -> !b.findElements(ABMELDEN).isEmpty());
         Formularfelder.klicke(browser, browser.findElement(ABMELDEN));
         seite.warten(30L).until(b -> !seite.js(ABGEMELDET).isEmpty());
      } catch (TimeoutException bleibt) {
         throw new Exception("Die Postbank hat die Abmeldung nicht bestätigt", bleibt);
      }
   }
}
