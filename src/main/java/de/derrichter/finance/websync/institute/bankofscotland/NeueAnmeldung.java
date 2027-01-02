/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.20): Anmeldung im neuen Banking der Bank of Scotland mit Benutzername, Passwort und mTAN (Issue #38).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder;
import java.time.Duration;
import java.util.Map;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;

/**
 * Die Anmeldung läuft über Keycloak, für jeden Schritt lädt eine eigene Seite. Welche das ist und was die Bank meldet, steht
 * auf der Seite in {@code window.kcContext}; nach der Anmeldung gibt es das nicht mehr.
 */
class NeueAnmeldung {
   static final String BASIS = "https://banking.bankofscotland.de/";

   static final By BENUTZERNAME = By.cssSelector("#kc-form-login input[name='username']:not([readonly])");
   static final By PASSWORT = By.cssSelector("#kc-form-login input[name='password']");
   static final By WEITER = By.cssSelector("#kc-form-login button[type='submit']");
   static final By MTAN = By.cssSelector("#kc-sms-code-login-form input[name='code']");
   static final By MTAN_SENDEN = By.cssSelector("#kc-sms-code-login-form button[type='submit']");

   /** Nach zu vielen falschen mTAN sperrt die Bank den Zugang, deshalb gibt es nur einen zweiten Versuch. */
   static final int MTAN_VERSUCHE = 2;

   /** Name der Anmeldeseite, zum Beispiel „login-username.ftl“; leer, wenn keine Anmeldeseite mehr offen ist. */
   static final String JS_SEITE = "return window.kcContext ? String(window.kcContext.pageId) : '';";

   /** Wofür die Bank den Code schickt: „authenticate“ bei der Anmeldung, „registration“ bei der ersten Aktivierung. */
   static final String JS_ABLAUF = "return window.kcContext && window.kcContext.currentFlow || 'authenticate';";

   static final String JS_GELADEN = "return document.readyState === 'complete' && (window.kcContext"
      + " ? !!document.querySelector('#kc-content *') : !!document.body && document.body.innerText.trim() !== '');";

   /** Was die Bank auf der Anmeldeseite meldet, ohne Formatierung. */
   static final String JS_MELDUNG = "var k = window.kcContext || {}, f = k.messagesPerField, t = '';"
      + "['username', 'password', 'mtan', 'otp', 'global'].forEach(function(n) { t = t || f && f.get && f.get(n) || ''; });"
      + "t = t || k.message && k.message.summary || '';"
      + "t = t ? new DOMParser().parseFromString(t, 'text/html').body.textContent"
      + " : Array.from(document.querySelectorAll('.error-info, .error-info__link, .input-field__error, [slot=errorMessage]')).map(function(e) { return e.innerText; }).join(' ');"
      + "return t.replace(/\\s+/g, ' ').trim();";

   /** Fehler, den die Seite schon beim Absenden selbst feststellt, zum Beispiel ein zu kurzes Passwort. */
   static final String JS_EINGABEFEHLER = "return !!document.querySelector('[slot=errorMessage]');";

   static final String JS_MTAN_TEXT = "var e = document.querySelector('.form-container__messages'); return e ? e.innerText.trim() : '';";

   private static final String IM_BROWSER = " Bitte melden Sie sich einmal im Browser unter " + BASIS + " an und folgen Sie den Hinweisen der Bank.";

   /** Seiten, die der Abruf nicht beantworten kann. Die Texte der Bank dazu können den neuen Benutzernamen enthalten. */
   private static final Map<String, String> SONDERSEITEN = Map.of(
      "login-update-password.ftl", "Die Bank of Scotland verlangt ein neues Passwort." + IM_BROWSER,
      "retrieve-core.ftl", "Die Bank of Scotland hat Ihnen einen neuen Benutzernamen gegeben, der bisherige gilt nicht mehr." + IM_BROWSER
         + " Tragen Sie den neuen Benutzernamen danach als Kundenkennung des Kontos in Hibiscus ein."
   );
   static final String NICHT_AKTIVIERT = "Ihr Zugang zum neuen Banking der Bank of Scotland ist noch nicht aktiviert." + IM_BROWSER;

   private final WebDriver browser;
   private final String basis;
   private final MtanFrage mtanFrage;

   /** Fragt den Nutzer nach der mTAN. */
   @FunctionalInterface
   interface MtanFrage {
      String frage(String text) throws Exception;
   }

   NeueAnmeldung(WebDriver browser, String basis, MtanFrage mtanFrage) {
      this.browser = browser;
      this.basis = basis;
      this.mtanFrage = mtanFrage;
   }

   void anmelden(String benutzername, String passwort) throws Exception {
      pruefeBenutzername(benutzername);
      browser.get(basis);
      if (!erscheint(BENUTZERNAME, 45L)) {
         throw new Exception(hindernis("Die Anmeldeseite der Bank of Scotland zeigt kein Feld für den Benutzernamen."));
      }
      sende(BENUTZERNAME, "Benutzername", benutzername, WEITER);
      if (!erscheint(PASSWORT, 10L)) {
         throw new Exception(hindernis("Die Bank of Scotland fragt nach dem Benutzernamen nicht nach dem Passwort."));
      }
      sende(PASSWORT, "Passwort", passwort, WEITER);
      bestaetige();
      if (!seite().isEmpty()) {
         throw new Exception(hindernis("Die Anmeldung bei der Bank of Scotland ist nicht abgeschlossen."));
      }
   }

   private void bestaetige() throws Exception {
      String hinweis = "";
      for (int versuch = 0; "sms-passcode.ftl".equals(seite()); versuch++) {
         if (!"authenticate".equals(js(JS_ABLAUF))) {
            throw new Exception(NICHT_AKTIVIERT);
         }
         if (versuch == MTAN_VERSUCHE) {
            throw new Exception(
               "Die mTAN wurde " + MTAN_VERSUCHE + "-mal nicht angenommen. Der Abruf bricht hier ab, damit die Bank Ihren Zugang nicht sperrt."
            );
         }
         erscheint(MTAN, 10L);
         String mtan = mtanFrage.frage(hinweis + mtanText(js(JS_MTAN_TEXT)));
         if (!erscheint(MTAN, 0L)) {
            throw new Exception("Die mTAN ist abgelaufen, die Bank of Scotland nimmt sie nur 5 Minuten lang an. Bitte starten Sie den Abruf neu.");
         }
         sende(MTAN, "mTAN", mtan.trim(), MTAN_SENDEN);
         String meldung = js(JS_MELDUNG);
         hinweis = (meldung.isEmpty() ? "Die eingegebene mTAN wurde nicht angenommen." : meldung) + "\n\n";
      }
   }

   /** Füllt das Feld aus, sendet das Formular ab und wartet auf die nächste Seite. */
   private void sende(By feld, String name, String eingabe, By knopf) throws Exception {
      Formularfelder.fuelle(() -> browser.findElement(feld), name, eingabe, () -> { });
      WebElement bisher = browser.findElement(feld);
      try {
         Formularfelder.klicke(browser, warten(10L).until(ExpectedConditions.elementToBeClickable(knopf)));
         warten(60L).until(b -> istErsetzt(bisher) || wahr(JS_EINGABEFEHLER));
         if (!istErsetzt(bisher)) {
            throw new Exception(hindernis("Die Bank of Scotland nimmt die Eingabe im Feld „" + name + "“ nicht an."));
         }
         warten(60L).until(b -> wahr(JS_GELADEN));
      } catch (TimeoutException keineAntwort) {
         throw new Exception(hindernis("Die Bank of Scotland hat auf die Eingabe im Feld „" + name + "“ nicht reagiert."), keineAntwort);
      }
   }

   /** Erklärt, warum es nicht weitergeht: möglichst mit der Meldung der Bank, sonst mit {@code sonst}. */
   private String hindernis(String sonst) {
      return hindernis(seite(), js(JS_MELDUNG), sonst);
   }

   static String hindernis(String seite, String meldung, String sonst) {
      if (SONDERSEITEN.containsKey(seite)) {
         return SONDERSEITEN.get(seite);
      }
      if (meldung.contains("credential setup required")) {
         return NICHT_AKTIVIERT;
      }
      if (!meldung.isEmpty()) {
         return "Meldung der Bank of Scotland: " + meldung;
      }
      return sonst + (seite.isEmpty() ? " " : " (Seite „" + seite + "“) ") + EntwicklerHinweis.TEXT;
   }

   static void pruefeBenutzername(String benutzername) throws Exception {
      if (benutzername.matches("\\d{1,9}")) {
         throw new Exception(
            "Der Benutzername der Bank of Scotland besteht aus 10 Ziffern, auch führende Nullen gehören dazu. "
               + "Bitte prüfen Sie die Kundenkennung des Kontos in Hibiscus."
         );
      }
   }

   static String mtanText(String seite) {
      return seite.isEmpty() ? "Die Bank of Scotland hat Ihnen eine mTAN per SMS geschickt. Bitte geben Sie sie hier ein." : seite;
   }

   /** Wartet, bis das Feld bedienbar ist; meldet die Bank stattdessen etwas, endet das Warten sofort. */
   private boolean erscheint(By feld, long sekunden) {
      try {
         warten(sekunden).until(b -> bedienbar(feld) || !js(JS_MELDUNG).isEmpty());
      } catch (TimeoutException fehlt) {
         return false;
      }
      return bedienbar(feld);
   }

   private boolean bedienbar(By feld) {
      return browser.findElements(feld).stream().anyMatch(e -> e.isDisplayed() && e.isEnabled());
   }

   private static boolean istErsetzt(WebElement element) {
      try {
         element.isEnabled();
         return false;
      } catch (StaleElementReferenceException ersetzt) {
         return true;
      }
   }

   private String seite() {
      return js(JS_SEITE);
   }

   private boolean wahr(String skript) {
      return Boolean.TRUE.equals(((JavascriptExecutor) browser).executeScript(skript));
   }

   private String js(String skript) {
      return String.valueOf(((JavascriptExecutor) browser).executeScript(skript));
   }

   private FluentWait<WebDriver> warten(long sekunden) {
      return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(250L))
         .ignoring(StaleElementReferenceException.class).ignoring(JavascriptException.class);
   }
}
