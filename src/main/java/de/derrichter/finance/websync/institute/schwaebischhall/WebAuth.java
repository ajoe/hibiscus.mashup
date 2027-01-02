/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Anmeldung (durch den Nutzer) und Abmeldung bei MEIN KONTO der Bausparkasse Schwäbisch Hall. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.schwaebischhall;

import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.net.URI;
import java.time.Duration;
import java.util.List;
import java.util.function.Function;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.NoSuchWindowException;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait;
import org.openqa.selenium.support.ui.WebDriverWait;

/**
 * Im Hintergrund meldet das Plugin mit dem Passwort aus Hibiscus an, höchstens einmal je Abruf: Nach drei falschen Eingaben sperrt die
 * Bausparkasse den Zugang. Zeigt sie etwas Unbekanntes, meldet sich der Nutzer im sichtbaren Browser selbst an.
 */
public class WebAuth {
   private static final Duration WARTEZEIT = Duration.ofMinutes(5L);
   static final String VERTRAEGE = "/bin/bshweb/accountcontracts";
   public static final String ABGELEHNT = "Die Bausparkasse Schwäbisch Hall hat die Anmeldung abgelehnt. Bitte prüfen Sie Anmeldekennung und Passwort.";
   private static final Pattern CODENAME = Pattern.compile("(?i)code|otp|totp|verif");
   private static final String CODE_WEITER = "#next, #continue, button[id*='verify' i]:not([id*='send' i])";
   /** Nur Art und Namen der Felder, keine Inhalte. */
   private static final String FELDER = """
      return [...document.querySelectorAll('input, select, button, a[id]')].filter(e => e.offsetParent && e.type !== 'hidden').slice(0, 40)
        .map(e => e.tagName.toLowerCase() + '#' + e.id + '[' + (e.type || '') + ',' + (e.autocomplete || '') + ']').join(' ');
      """;
   private static final String LADE = """
      const fertig = arguments[arguments.length - 1];
      fetch(arguments[0], {credentials: 'same-origin', cache: 'no-store', headers: {'X-Requested-With': 'XMLHttpRequest'}})
        .then(antwort => antwort.text()).then(fertig).catch(() => fertig(''));
      """;

   public static void anmelden(WebDriver browser) throws Exception {
      anmelden(browser, InstitutOptions.LOGIN_URL, WARTEZEIT);
   }

   static void anmelden(WebDriver browser, String adresse, Duration wartezeit) throws Exception {
      Logger.info(InstitutOptions.LOGIDENT + "Anmeldeseite aufrufen ... (GET " + adresse + ")");
      browser.get(adresse);
      WebProgressMonitor.log(
         "Bitte melden Sie sich im Browserfenster bei MEIN KONTO an, bei Bedarf mit dem Code (höchstens " + wartezeit.toMinutes()
            + " Minuten). Danach bitte nichts mehr anklicken ..."
      );
      String rechner = URI.create(adresse).getHost();
      try {
         new FluentWait<>(browser).withTimeout(wartezeit).pollingEvery(Duration.ofSeconds(1L)).until(b -> wechsleZurSitzung(b, rechner));
      } catch (TimeoutException keineAnmeldung) {
         throw new Exception(
            "Die Anmeldung bei der Bausparkasse Schwäbisch Hall wurde nicht rechtzeitig abgeschlossen. Bitte starten Sie den Abruf erneut.", keineAnmeldung
         );
      } catch (NoSuchWindowException | NoSuchSessionException geschlossen) {
         throw new Exception("Das Browserfenster wurde vor dem Ende der Anmeldung bei der Bausparkasse Schwäbisch Hall geschlossen.", geschlossen);
      }
   }

   /** Die Anmeldung kann in einem eigenen Fenster laufen, das sich danach selbst schließt; deshalb zählt jedes offene Fenster. */
   private static boolean wechsleZurSitzung(WebDriver browser, String rechner) {
      List<String> fenster = List.copyOf(browser.getWindowHandles());
      if (fenster.isEmpty()) {
         throw new NoSuchWindowException("Kein Fenster mehr offen");
      }
      for (String einzelnes : fenster) {
         try {
            browser.switchTo().window(einzelnes);
            if (istAngemeldet(browser, rechner)) {
               return true;
            }
         } catch (NoSuchWindowException | JavascriptException wechselt) {
            Logger.debug(InstitutOptions.LOGIDENT + "Fenster geschlossen oder Seite wechselt");
         }
      }
      return false;
   }

   public static boolean istAngemeldet(WebDriver browser) {
      return istAngemeldet(browser, URI.create(InstitutOptions.LOGIN_URL).getHost());
   }

   private static boolean istAngemeldet(WebDriver browser, String rechner) {
      return istRechner(browser.getCurrentUrl(), rechner) && Vertragsdaten.istErfolg(lade(browser, VERTRAEGE));
   }

   /** Die Anmeldeseite liegt auf einem anderen Rechner; von dort aus wird nichts abgefragt. */
   static boolean istRechner(String adresse, String rechner) {
      return adresse != null && adresse.matches("https?://" + Pattern.quote(rechner) + "(:\\d+)?([/?#].*)?");
   }

   /** Für die Anmeldung im Hintergrund taugt weder die Vertragsnummer noch ein Platzhalter; ein Versuch damit zählte für die Sperre. */
   public static boolean istBrauchbar(String kennung, String kontonummer) {
      String knapp = kennung == null ? "" : kennung.replaceAll("\\s", "");
      String ziffern = knapp.replaceFirst("^0+", "");
      return knapp.length() >= 4 && !knapp.matches("\\p{L}+") && !ziffern.equals(kontonummer == null ? "" : kontonummer.replaceFirst("^0+", ""));
   }

   /**
    * Anmeldung im Hintergrund, aufgerufen von {@code Auth.seleniumLogin}. Kommt der Browser ohne Ausnahme zurück, wurde das Passwort nicht
    * abgelehnt; ob die Anmeldung vollständig ist, sagt {@link #istAngemeldet(WebDriver)}.
    */
   public static WebDriver loginWithSelenium(String kennung, String passwort, WebDriver browser, String optionen) throws Exception {
      return imHintergrund(
         browser, InstitutOptions.LOGIN_URL, kennung, passwort, hinweis -> WebDialogs.askSecCode("Code", hinweis, 4, 8, InstitutOptions.LOGO_PATH)
      );
   }

   interface Codefrage {
      String frage(String hinweis) throws Exception;
   }

   static WebDriver imHintergrund(WebDriver browser, String adresse, String kennung, String passwort, Codefrage codefrage) throws Exception {
      String rechner = URI.create(adresse).getHost();
      browser.get(adresse);
      if (warteAuf(browser, 20L, b -> sichtbar(b, "#signInName") != null && sichtbar(b, "#password") != null && sichtbar(b, "#next") != null) == null) {
         return unbekannt(browser);
      }
      sichtbar(browser, "#signInName").sendKeys(kennung);
      sichtbar(browser, "#password").sendKeys(passwort);
      // Fork 1.0.24: Azure gibt „Anmelden“ teils verzögert frei, erst dann klicken
      new WebDriverWait(browser, Duration.ofSeconds(20L)).until(ExpectedConditions.elementToBeClickable(By.id("next"))).click();

      for (int eingabe = 0; eingabe <= 2; eingabe++) {
         Zustand zustand = warteAuf(browser, 25L, b -> zustand(b, rechner));
         if (zustand == Zustand.ANGEMELDET) {
            return browser;
         }
         if (zustand == Zustand.ABGELEHNT) {
            throw new Exception(ABGELEHNT + " Meldung der Seite: " + fehlertext(browser).replace(kennung, "*****"));
         }
         if (zustand != Zustand.CODE) {
            return unbekannt(browser);
         }
         if (eingabe == 2) {
            break;
         }
         String fehler = fehlertext(browser);
         String code = codefrage.frage((fehler.isEmpty() ? "" : fehler + "\n") + "Bitte geben Sie den Code für MEIN KONTO ein (Authenticator-App, SMS oder E-Mail).");
         if (code == null || code.isBlank()) {
            throw new Exception("Die Eingabe des Codes wurde abgebrochen.");
         }
         WebElement feld = codefeld(browser);
         feld.clear();
         feld.sendKeys(code.trim());
         ((JavascriptExecutor)browser).executeScript("document.querySelectorAll('.error').forEach(e => e.textContent = '');");
         sichtbar(browser, CODE_WEITER).click();
         warteAuf(browser, 25L, b -> zustand(b, rechner) != Zustand.CODE || !fehlertext(b).isEmpty() ? Boolean.TRUE : null);
      }
      throw new Exception("Der Code wurde zweimal nicht angenommen. Der Abruf hört hier auf, damit der Zugang nicht gesperrt wird.");
   }

   private enum Zustand { ANGEMELDET, ABGELEHNT, CODE }

   private static Zustand zustand(WebDriver browser, String rechner) {
      if (istAngemeldet(browser, rechner)) {
         return Zustand.ANGEMELDET;
      }
      if (sichtbar(browser, "#password") != null) {
         return fehlertext(browser).isEmpty() ? null : Zustand.ABGELEHNT;
      }
      return codefeld(browser) != null && sichtbar(browser, CODE_WEITER) != null ? Zustand.CODE : null;
   }

   /** Nur ein einzelnes Eingabefeld, das nach einem Code benannt ist; eine Telefonnummer oder Auswahl gehört nicht dazu. */
   private static WebElement codefeld(WebDriver browser) {
      List<WebElement> felder = browser.findElements(By.cssSelector("input")).stream().filter(WebElement::isDisplayed)
         .filter(feld -> String.valueOf(feld.getDomAttribute("type")).matches("null|text|tel|number")).toList();
      if (felder.size() != 1) {
         return null;
      }
      WebElement feld = felder.get(0);
      String namen = String.join(
         " ", List.of("id", "name", "autocomplete", "placeholder", "aria-label").stream().map(feld::getDomAttribute).map(String::valueOf).toList()
      );
      return CODENAME.matcher(namen).find() ? feld : null;
   }

   private static WebElement sichtbar(WebDriver browser, String auswahl) {
      List<WebElement> treffer = browser.findElements(By.cssSelector(auswahl)).stream().filter(WebElement::isDisplayed).toList();
      return treffer.size() == 1 ? treffer.get(0) : null;
   }

   private static String fehlertext(WebDriver browser) {
      return browser.findElements(By.cssSelector(".error")).stream().filter(WebElement::isDisplayed).map(WebElement::getText).map(String::trim)
         .filter(text -> !text.isEmpty()).findFirst().orElse("");
   }

   private static <T> T warteAuf(WebDriver browser, long sekunden, Function<WebDriver, T> bedingung) {
      try {
         return new FluentWait<>(browser).withTimeout(Duration.ofSeconds(sekunden)).pollingEvery(Duration.ofMillis(500L))
            .ignoring(StaleElementReferenceException.class, JavascriptException.class).until(bedingung);
      } catch (TimeoutException nichtEingetreten) {
         return null;
      }
   }

   private static WebDriver unbekannt(WebDriver browser) {
      Logger.warn(InstitutOptions.LOGIDENT + "Unbekannte Seite bei der Anmeldung, sichtbare Felder: " + ((JavascriptExecutor)browser).executeScript(FELDER));
      return browser;
   }

   /** Fragt aus der angemeldeten Seite heraus; bei einem Fehler kommt ein leerer Text zurück. */
   static String lade(WebDriver browser, String adresse) {
      return String.valueOf(((JavascriptExecutor)browser).executeAsyncScript(LADE, adresse));
   }

   public static void abmelden(WebDriver browser) throws Exception {
      abmelden(browser, InstitutOptions.LOGOUT_URL);
   }

   static void abmelden(WebDriver browser, String adresse) throws Exception {
      Logger.info(InstitutOptions.LOGIDENT + "Abmelden ...");
      List<WebElement> knopf = browser.findElements(By.cssSelector("a.js-logout"));
      if (knopf.isEmpty()) {
         browser.get(adresse);
      } else {
         ((JavascriptExecutor)browser).executeScript("arguments[0].click();", knopf.get(0));
      }
      String ziel = URI.create(adresse).getPath();
      try {
         new FluentWait<>(browser).withTimeout(Duration.ofSeconds(20L)).pollingEvery(Duration.ofSeconds(1L)).ignoring(JavascriptException.class)
            .until(b -> String.valueOf(b.getCurrentUrl()).contains(ziel) && !Vertragsdaten.istErfolg(lade(b, VERTRAEGE)));
      } catch (TimeoutException nochAngemeldet) {
         throw new Exception("Die Bausparkasse Schwäbisch Hall hat die Abmeldung nicht bestätigt.", nochAngemeldet);
      }
   }
}
