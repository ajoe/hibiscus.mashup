/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis; // Fork 1.0.20
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.AppFreigabeHinweis; // Fork 1.0.20
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import java.util.List;
import java.util.function.BooleanSupplier; // Fork 1.0.20
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.StaleElementReferenceException; // Fork 1.0.16
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.FluentWait; // Fork 1.0.20
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebUtils {
   static final boolean LOCAL_TRANSACTIONS_READ_TEST = false;
   static final String LOCAL_TEST_DOWNLOAD_CURRENT_PATH = "/Users/derRichter/Desktop/Kontoauszug_current.pdf";
   static final String LOACAL_TEST_DOWNLOAD_ARCHIV_PATH = "/Users/derRichter/Desktop/Kontoauszug_archiv.pdf";
   static final String COOKIE_DETECT_PATH = "#usercentrics-root,#focus-lock-id";
   static final String COOKIE_ACCEPT_PATH = "button[data-testid='uc-accept-all-button']";
   static final String LOADER_CATCHSTRING = "DummyCatchString";
   static final String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static final String LOADER_PATH = "//div[@id='loader' and not(contains(@style,'display: none;'))]";
   static final String LOADER_TEXT = "Anfrage wird bearbeitet";
   protected static final String[] xpathSearchString = new String[1];
   protected static final String[] xpathSearchStringExclusion = new String[1];

   // Fork 1.0.17: Navigation des neuen Kundenportals, sichtbar nur angemeldet (Issue #25)
   static final String NEU_PORTAL_MENUE_PATH = "//*[@data-testid='nav-account']";
   // Fork 1.0.8: neue Anmeldeseite id.advanzia.com / id.gebuhrenfrei.com / id.free.at / id.advanziakonto.com (Issue #2)
   static final String NEU_FEHLER_PATH = "//*[@data-testid='loginerrormsg']";
   static final String NEU_METHODEN_PATH = "//*[contains(@class,'LoginRoute--menu_item')]";
   static final String NEU_METHODE_SMS_PATH = "(//*[contains(@class,'LoginRoute--menu_item')][contains(.,'SMS')])[1]";
   // Fork 1.0.20: App-Authentifizierung der neuen Anmeldeseite (nur angeboten, wenn die Smartphone-App aktiviert ist)
   static final String NEU_METHODE_APP_PATH = "//*[contains(@class,'LoginRoute--menu_item')][.//p[normalize-space(.)='Authentifizierung über App']]";
   static final String NEU_APP_CODE_PATH = "div[class*='AppConfirmStep--code_container'] h2";
   // Fork 1.0.20: abgelehnt, abgelaufen, kein Code, Anfrage nicht verschickt, Gerät unbekannt, zu viele Anfragen, Auswahl gescheitert
   static final List<String> NEU_APP_FEHLER = List.of(
      "Login abgebrochen",
      "Sitzung wurde beendet",
      "Code kann nicht gefunden werden",
      "Beim Versuch, den Verifizierungscode zu senden, ist etwas schief gelaufen",
      "Bei der Suche nach dem ausgewählten Gerät ist ein Fehler aufgetreten",
      "Sie haben die maximale Anzahl der erlaubten OTP-Rücksendungen erreicht",
      "Bei der Auswahl der Authentifizierungsmethode ist etwas schief gelaufen"
   );
   static final String NEU_OTP_PATH = "//input[@id='otp-1' or @data-input-otp]";
   static final String NEU_OTP_FALSCH_PATH = "//*[contains(text(),'Ungültiger Einmal-Passcode')]";
   static final String NEU_OTP_GESPERRT_PATH = "//*[contains(text(),'maximale Anzahl von Versuchen')]";
   static final String NEU_APP_PATH = "//*[contains(text(),'Gerät überprüfen, um sich sicher anzumelden')]";

   // Fork 1.0.20: Verfahren der Zwei-Faktor-Authentifizierung für die neue Advanzia-Anmeldeseite
   public enum LoginMethode {
      SMS("SMS-Versand"),
      APP("Authentifizierung über App");

      private final String anzeige;

      LoginMethode(String anzeige) {
         this.anzeige = anzeige;
      }

      @Override
      public String toString() {
         return this.anzeige;
      }

      static LoginMethode ausWert(String wert) {
         if (wert != null) {
            for (LoginMethode methode : values()) {
               if (methode.name().equalsIgnoreCase(wert.trim())) {
                  return methode;
               }
            }
         }
         return SMS;
      }
   }

   // Fork 1.0.20: gespeichert in den Einstellungen des Plugins (Reiter Mashup)
   public static LoginMethode getLoginMethode() {
      try {
         return LoginMethode.ausWert(new Settings(WebUtils.class).getString("loginmethode", LoginMethode.SMS.name()));
      } catch (Exception e) { // NOPMD - ohne gestartetes Jameica wirft Settings je nach Lage verschiedene Laufzeitfehler
         Logger.debug("[WebSync:Advanzia] keine Einstellungen lesbar, nutze SMS-Versand");
         return LoginMethode.SMS;
      }
   }

   public static void setLoginMethode(LoginMethode methode) {
      LoginMethode gewaehlt = methode == null ? LoginMethode.SMS : methode;
      new Settings(WebUtils.class).setAttribute("loginmethode", gewaehlt.name());
   }

   // Fork 1.0.15: Einwilligungs-Overlay des Piwik PRO Consent Managers auf der neuen Anmeldeseite (Issue #2).
   // Piwik PRO setzt „popup_overlay“ und „consents_list“ je nach Fassung als ID oder als Klasse. Der
   // Popup-Container trägt eine mandantenspezifische ID (ppms_cm_consent_popup_<Site-ID>). Er wird nur im
   // JavaScript-Fallback einbezogen, damit er das Warten nicht auslöst – sonst würde schon das dauerhaft
   // ausgeblendete <style>-Element dieses Containers als „Overlay ist da“ zählen.
   static final String PPMS_OVERLAY_PATH = "#ppms_cm_popup_overlay, .ppms_cm_popup_overlay, "
      + "#ppms_cm_consents_list, .ppms_cm_consents_list";
   static final String PPMS_DIALOG_PATH = "[id^='ppms_cm_consent_popup_']";
   // Fork 1.0.16: „Alle ablehnen“ statt „Alle zustimmen“ – das Plugin erteilt keine Einwilligung in die
   // Analyse-Nutzung mehr im Namen des Nutzers; zum Schließen des Overlays genügt die Ablehnung ebenso
   static final String PPMS_ABLEHNEN_KNOPF_PATH = "#ppms_cm_reject-all, button.ppms_cm_reject-all";

   // Sekunden für „Overlay ist da“ bzw. „Overlay ist weg“ (der Consent Manager wird asynchron geladen)
   static final long PPMS_WART_SECONDS = 5L;
   // Fork 1.0.16: kürzere Wartezeit für den zweiten Blick nach dem Klick auf „Anmelden“
   static final long PPMS_WART_SECONDS_NACH_ANMELDUNG = 2L;

   // Fork 1.0.8: wartet nach dem Klick auf „Anmelden“, bis die neue Anmeldeseite den nächsten Schritt anzeigt
   static void warteNachNeuerAnmeldung(WebDriver seleniumWebDriver, String bankArt) throws Exception {
      String getLogMethod = "[warteNachNeuerAnmeldung] ";

      try {
         new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L))
            .until(
               ExpectedConditions.or(
                  ExpectedConditions.not(ExpectedConditions.urlContains("://id.")),
                  ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_FEHLER_PATH)),
                  ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_METHODEN_PATH)),
                  ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_OTP_PATH)),
                  ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_APP_PATH)),
                  ExpectedConditions.presenceOfElementLocated(By.xpath("//form[contains(@id,'device-list-form') or contains(@id,'otp-login')]"))
               )
            );
      } catch (TimeoutException keinNaechsterSchritt) {
         Logger.debug(getLogIdent(bankArt) + getLogMethod + "kein bekannter nächster Schritt nach 30 Sekunden, mache weiter ...");
      }

      List<WebElement> fehler = seleniumWebDriver.findElements(By.xpath(NEU_FEHLER_PATH));
      if (!fehler.isEmpty() && !StringCharUtils.isNullOrEmptyOrNothing(fehler.get(0).getText())) {
         throw new Exception("Fehlermeldung der " + getLongName(bankArt) + ": " + fehler.get(0).getText().trim());
      }
   }

   // Fork 1.0.8: Auswahl der Login-Methode auf der neuen Anmeldeseite (SMS bevorzugt) bzw. Freigabe per App abwarten
   // Fork 1.0.20: App-Authentifizierung nur auf Wunsch und wenn die Anmeldeseite sie anbietet; sonst SMS-Versand
   static void waehleNeueLoginMethode(WebDriver seleniumWebDriver, String bankArt) throws Exception {
      String getLogMethod = "[waehleNeueLoginMethode] ";
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      String appCode = null; // Fork 1.0.20
      if (!seleniumWebDriver.findElements(By.xpath(NEU_METHODEN_PATH)).isEmpty()) {
         // Fork 1.0.20: Bei gewählter App-Authentifizierung und vorhandener Option wählt der Klick die App; sonst bleibt SMS
         appCode = getLoginMethode() == LoginMethode.APP ? waehleAppLoginMethode(seleniumWebDriver, bankArt, getLogMethod) : null;
         if (appCode == null) {
            List<WebElement> sms = seleniumWebDriver.findElements(By.xpath(NEU_METHODE_SMS_PATH));
            if (sms.isEmpty()) {
               throw new Exception(
                  "Die Bank bietet als Login-Methode keinen SMS-Versand an. Bitte melden Sie im Issue auf GitHub, welche Methoden angezeigt werden."
               );
            }

            Logger.info(getLogIdent(bankArt) + getLogMethod + "Wähle Login-Methode 'SMS-Versand' ...");
            sms.get(0).click();

            try {
               wait30.until(
                  ExpectedConditions.or(
                     ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_OTP_PATH)),
                     ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_FEHLER_PATH))
                  )
               );
            } catch (TimeoutException keinOtpFeld) {
               throw new Exception("Nach der Auswahl 'SMS-Versand' wurde kein Eingabefeld für den Code angezeigt.");
            }
         }
      }

      // Fork 1.0.20: auch nach einer Ablehnung in der App, dann steht die Überschrift nicht mehr da
      if (appCode != null || !seleniumWebDriver.findElements(By.xpath(NEU_APP_PATH)).isEmpty()) {
         Logger.info(getLogIdent(bankArt) + getLogMethod + "Warte auf Freigabe der Anmeldung in der App ...");
         WebProgressMonitor.log("Bitte bestätigen Sie die Anmeldung in der App der Bank (max. 3 Minuten) ...");
         // Fork 1.0.20: Das Fenster hält den Abruf nicht an und schließt sich, sobald die Bank die Anmeldung annimmt oder ablehnt
         try (AppFreigabeHinweis hinweis = AppFreigabeHinweis.zeige(getLongName(bankArt) + ": Freigabe in der App", appHinweis(appCode), getLogoPath(bankArt))) {
            warteAufAppFreigabe(seleniumWebDriver, 180L, hinweis::istAbgebrochen);
         }
      }
   }

   // Fork 1.0.20: Text im Hinweisfenster; ohne Code, wenn die Bank die App ohne Auswahl der Login-Methode verlangt
   static String appHinweis(String appCode) {
      String vergleich = appCode == null
         ? "Bitte bestätigen Sie die Anmeldung in der App der Bank."
         : "Vergleichen Sie diesen Code mit dem Code in Ihrer Advanzia-App:\n\n"
            + appCode
            + "\n\nBestätigen Sie die Anfrage nur, wenn beide Codes übereinstimmen. Andernfalls lehnen Sie sie ab.";
      return vergleich + "\n\nDieses Fenster schließt sich danach von selbst.";
   }

   // Fork 1.0.20: endet sofort, wenn die Anmeldung in der App abgelehnt wurde, abgelaufen ist oder der Nutzer abbricht
   static void warteAufAppFreigabe(WebDriver seleniumWebDriver, long sekunden, BooleanSupplier abgebrochen) throws Exception {
      try {
         appWarten(seleniumWebDriver, sekunden).until(driver -> !istAnmeldeseite(driver) || appFehler(driver) != null || abgebrochen.getAsBoolean());
      } catch (TimeoutException keineFreigabe) {
         throw new Exception("Die Anmeldung wurde nicht innerhalb von 3 Minuten in der App freigegeben.", keineFreigabe);
      }

      if (istAnmeldeseite(seleniumWebDriver)) {
         String fehler = appFehler(seleniumWebDriver);
         if (fehler == null && abgebrochen.getAsBoolean()) {
            throw new Exception("Warten auf die Freigabe in der App durch Benutzer abgebrochen (OperationCanceledException)");
         }
         throw new Exception("Die Anmeldung per App ist fehlgeschlagen. Meldung der Bank: " + fehler);
      }
   }

   private static boolean istAnmeldeseite(WebDriver seleniumWebDriver) {
      String adresse = seleniumWebDriver.getCurrentUrl();
      return adresse == null || adresse.contains("://id.");
   }

   // Fork 1.0.20: Fehlertext der App-Bestätigung oder null
   private static String appFehler(WebDriver seleniumWebDriver) {
      String text = seleniumWebDriver.findElement(By.tagName("body")).getText();
      return NEU_APP_FEHLER.stream().filter(text::contains).findFirst().orElse(null);
   }

   private static FluentWait<WebDriver> appWarten(WebDriver seleniumWebDriver, long sekunden) {
      return new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(sekunden)).ignoring(StaleElementReferenceException.class);
   }

   // Fork 1.0.20: Option „Authentifizierung über App“ wählen und den Abgleichcode liefern; null, wenn die Bank die
   // Option nicht anbietet (Smartphone-App nicht aktiviert), dann wird SMS verwendet. Bei mehreren Geräten gilt das erste.
   static String waehleAppLoginMethode(WebDriver seleniumWebDriver, String bankArt, String getLogMethod) throws Exception {
      List<WebElement> app = seleniumWebDriver.findElements(By.xpath(NEU_METHODE_APP_PATH));
      if (app.isEmpty()) {
         Logger.info(getLogIdent(bankArt) + getLogMethod + "Option 'Authentifizierung über App' wird nicht angeboten, verwende 'SMS-Versand'");
         WebProgressMonitor.log("Die Bank bietet die Anmeldung per App nicht an, es wird eine SMS angefordert");
         return null;
      }

      Logger.info(getLogIdent(bankArt) + getLogMethod + "Wähle Login-Methode 'Authentifizierung über App' ...");
      app.get(0).click();
      return warteAufAppCode(seleniumWebDriver, 30L);
   }

   // Fork 1.0.20: Der Code erscheint erst, wenn die Bank die Push-Anfrage verschickt hat
   static String warteAufAppCode(WebDriver seleniumWebDriver, long sekunden) throws Exception {
      List<String> ziffern;
      try {
         // gelesen wird schon beim Warten: Zeichnet die Seite den Code gerade neu, folgt einfach der nächste Versuch
         ziffern = appWarten(seleniumWebDriver, sekunden).until(driver -> {
            List<String> texte = driver.findElements(By.cssSelector(NEU_APP_CODE_PATH)).stream().map(ziffer -> ziffer.getText().trim()).toList();
            boolean vollstaendig = texte.size() == 3 && !texte.contains("");
            return vollstaendig || appFehler(driver) != null ? texte : null;
         });
      } catch (TimeoutException keinCode) {
         throw new Exception("Nach der Auswahl 'Authentifizierung über App' wurde kein Code zum Vergleichen angezeigt. " + EntwicklerHinweis.TEXT, keinCode);
      }

      String fehler = appFehler(seleniumWebDriver);
      if (fehler != null) {
         throw new Exception("Die Anmeldung per App ist fehlgeschlagen. Meldung der Bank: " + fehler);
      }
      return leseAppCode(ziffern);
   }

   // Fork 1.0.20: dreistelligen Abgleichcode der App-Bestätigung lesen
   static String leseAppCode(List<String> appCodeDigits) throws Exception {
      StringBuilder appCode = new StringBuilder();
      for (String value : appCodeDigits) {
         if (!value.matches("[0-9]")) {
            throw new Exception("Der Code zum Vergleichen mit der App ist nicht lesbar. " + EntwicklerHinweis.TEXT);
         }
         appCode.append(value);
      }
      return appCode.toString();
   }

   // Fork 1.0.15: Die neue Anmeldeseite (id.advanzia.com) blendet zur Laufzeit ein Einwilligungs-Overlay
   // des Piwik PRO Consent Managers ein (ppms_cm_popup_overlay und ppms_cm_consents_list, als ID oder Klasse)
   // und blockiert damit Klicks auf #username / #password (Issue #2, ElementClickInterceptedException). Der
   // Helfer schließt es: Klick auf „Alle ablehnen“, wenn der Knopf sichtbar ist, sonst Ausblenden aller
   // Overlay-Elemente per JavaScript. Ist nach dem Warten kein sichtbares Overlay da, passiert nichts.
   // Fork 1.0.16: „Alle ablehnen“ statt „Alle zustimmen“; Overlay und Knopf werden über *alle* Treffer des
   // Selektors gesucht (vorher nur der erste im Dokument), die Wartezeit ist ein Parameter.
   static void schliesseEinwilligungsOverlay(WebDriver seleniumWebDriver, String bankArt, long wartSekunden) throws Exception {
      String getLogMethod = "[schliesseEinwilligungsOverlay] ";
      String getLogIdent = getLogIdent(bankArt);

      // Fork 1.0.15: Der Consent Manager wird von der Seite erst nach dem Aufbau per JavaScript
      // nachgeladen, ein sofortiger Blick würde das Overlay übersehen. Gewartet wird auf ein *sichtbares*
      // Overlay – nur ein sichtbares kann Klicks abfangen, und ein dauerhaft ausgeblendetes löst nichts aus.
      // Fork 1.0.16: irgendein sichtbarer Treffer genügt; ExpectedConditions.visibilityOfElementLocated
      // prüfte nur den ersten Treffer und übersah ein sichtbares Overlay hinter einem unsichtbaren Element.
      try {
         new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(wartSekunden))
            .until(driver -> sichtbaresElement(driver, PPMS_OVERLAY_PATH) != null);
      } catch (TimeoutException keinOverlay) {
         return;
      }
      Logger.debug(getLogIdent + getLogMethod + "Einwilligungs-Overlay gefunden");

      boolean abgelehnt = false;
      try {
         WebElement ablehnenKnopf = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L))
            .until(driver -> sichtbaresElement(driver, PPMS_ABLEHNEN_KNOPF_PATH));
         ablehnenKnopf.click();
         abgelehnt = true;
         Logger.debug(getLogIdent + getLogMethod + "'Alle ablehnen' geklickt");
      } catch (TimeoutException keinKnopf) {
         Logger.debug(getLogIdent + getLogMethod + "kein 'Alle ablehnen'-Knopf gefunden, Overlay wird per JavaScript ausgeblendet");
      } catch (Exception keinKlick) {
         Logger.debug(getLogIdent + getLogMethod + "'Alle ablehnen' ist nicht klickbar (" + keinKlick.getMessage() + "), Overlay wird per JavaScript ausgeblendet");
      }

      // Fork 1.0.15: Piwik PRO entfernt das Overlay erst, nachdem es die Entscheidung gespeichert hat.
      // Vor dem Klick auf die Anmeldefelder auf das Verschwinden warten, sonst fängt es den Klick ab.
      // Fork 1.0.16: weg ist es erst, wenn *kein* Treffer mehr sichtbar ist (vorher nur der erste geprüft)
      if (abgelehnt) {
         try {
            new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(PPMS_WART_SECONDS))
               .until(driver -> sichtbaresElement(driver, PPMS_OVERLAY_PATH) == null);
            Logger.debug(getLogIdent + getLogMethod + "Einwilligungs-Overlay ist geschlossen");
            return;
         } catch (TimeoutException stehtNoch) {
            Logger.info(getLogIdent + getLogMethod + "Overlay steht auch nach der Ablehnung noch, es wird per JavaScript ausgeblendet");
         }
      }

      // Overlay kann noch stehen (andere Formularfassung oder Knopf nicht klickbar): per JavaScript ausblenden.
      // Die Seite hat dann keine Entscheidung gespeichert; nach einem Seitenwechsel kann das Overlay wiederkommen.
      try {
         Object anzahl = ((JavascriptExecutor) seleniumWebDriver).executeScript(
            "var elemente = document.querySelectorAll(\"" + PPMS_OVERLAY_PATH + ", " + PPMS_DIALOG_PATH + "\");"
            + "for (var i = 0; i < elemente.length; i++) {"
            + "  elemente[i].style.setProperty('display', 'none', 'important');"
            + "}"
            + "return elemente.length;"
         );
         Logger.debug(getLogIdent + getLogMethod + "Einwilligungs-Overlay per JavaScript ausgeblendet (" + anzahl + " Element(e))");
      } catch (Exception keinAusblenden) {
         Logger.info(getLogIdent + getLogMethod + "Ausblenden des Einwilligungs-Overlays fehlgeschlagen (" + keinAusblenden.getMessage() + "), wird trotzdem fortgefahren");
      }
   }

   // Fork 1.0.16: erster sichtbarer und bedienbarer Treffer eines CSS-Selektors, sonst null. Elemente, die
   // während der Prüfung aus der Seite verschwinden (StaleElementReferenceException), zählen als unsichtbar.
   static WebElement sichtbaresElement(WebDriver seleniumWebDriver, String cssSelektor) {
      for (WebElement element : seleniumWebDriver.findElements(By.cssSelector(cssSelektor))) {
         try {
            if (element.isDisplayed() && element.isEnabled()) {
               return element;
            }
         } catch (StaleElementReferenceException verschwunden) {
            Logger.trace("[WebSync:Advanzia] [sichtbaresElement] Treffer für '" + cssSelektor + "' nicht mehr in der Seite, nächster Treffer");
         }
      }
      return null;
   }

   protected static void setSerchStrings() {
      xpathSearchString[0] = ".//div[contains(@class,'alert-content') and not(ancestor::div[contains(@style,'display:none')]) and not(ancestor::div[@hidden]) and not(ancestor::div[contains(@style,'display: none')])]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Sie sind bereits registriert";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String bankArt
   ) throws Exception {
      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            getLogIdent(bankArt),
            getLongName(bankArt),
            getLogoPath(bankArt),
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   static WebDriver checkTANRequest(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkTANRequest] ";
      String tanArt = "Auswahl";
      String selectFormPath = "//form[contains(@id,'device-list-form')]";
      String selectMenuPath = "//div[contains(@id,'device-dropdown-button')]";
      String optionPath = "//a[contains(.,'SMS')]";
      String confirmPath = "//button[@id='nextButton']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(selectFormPath)));

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "selectMenu",
                  selectMenuPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "selectOption",
                  optionPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "sendConfirm",
                  confirmPath,
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

            try {
               checkSeleniumResponseHasError(
                  pageAfterLoginResponse, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Auswahl gestartet ... untersuche Verfahrens-Abfrage ...");
         } catch (TimeoutException noAuth) {
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt oder hat sich geändert? mache weiter ...");
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   static WebDriver checkForMTAN(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      String getLogMethod = "[checkForMTAN] ";
      String tanArt = "mobileTAN";
      // Fork 1.0.8: zusätzlich das Code-Feld der neuen Anmeldeseite (Issue #2)
      String detectTANformPath = "//form[contains(@id,'otp-login')] | //input[@id='otp-1' or @data-input-otp]";
      String secTextPath = "//label[contains(@class,'otp-info')]";
      String tanInputPath = "//input[contains(@id,'otp-input-1')] | //input[@id='otp-1' or @data-input-otp]";
      String submitTanPath = "//button[contains(@id,'login')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Advanzia] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)));
            WebElement tanForm = seleniumWebDriver.findElement(By.xpath(detectTANformPath));
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "tanForm: " + tanForm);
            Logger.info("[WebSync:Advanzia] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            WebProgressMonitor.log(tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            // Fork 1.0.8: Die neue Anmeldeseite hat kein otp-info-Label
            List<WebElement> secLabel = seleniumWebDriver.findElements(By.xpath(secTextPath));
            boolean neueSeite = secLabel.isEmpty();
            String secText = neueSeite
               ? "Bitte geben Sie das Einmalpasswort ein, das per SMS an Ihre registrierte Mobilfunknummer gesendet wurde."
               : secLabel.get(0).getText().trim();
            Logger.debug("[WebSync:Advanzia] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-advanziabank.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Advanzia] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:Advanzia] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               SeleniumUtils.waitForPageLoading(
                  seleniumWebDriver, "//div[@id='loader' and not(contains(@style,'display: none;'))]", "Anfrage wird bearbeitet", true
               );

               // Fork 1.0.8: Die neue Anmeldeseite sendet den Code nach der 6. Ziffer selbst ab, es gibt keinen Knopf
               if (neueSeite) {
                  try {
                     new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L))
                        .until(
                           ExpectedConditions.or(
                              ExpectedConditions.not(ExpectedConditions.urlContains("://id.")),
                              ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_OTP_FALSCH_PATH)),
                              ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_OTP_GESPERRT_PATH)),
                              ExpectedConditions.presenceOfElementLocated(By.xpath(NEU_FEHLER_PATH))
                           )
                        );
                  } catch (TimeoutException keinWechsel) {
                     Logger.debug("[WebSync:Advanzia] " + getLogMethod + "nach Eingabe des Codes keine Weiterleitung innerhalb von 30 Sekunden");
                  }

                  if (!seleniumWebDriver.findElements(By.xpath(NEU_OTP_GESPERRT_PATH)).isEmpty()) {
                     isSelfException = true;
                     throw new Exception("Die maximale Anzahl an Versuchen für den " + tanArt + "-Code wurde überschritten.");
                  }
               } else try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitTan",
                     submitTanPath,
                     "DummyCatchString",
                     "DummyExclutionCatchString",
                     "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                     "Anfrage wird bearbeitet",
                     true
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               String pageAfterTanResponse = seleniumWebDriver.getPageSource();

               try {
                  // Fork 1.0.8: auch die Meldung der neuen Anmeldeseite
                  WebElement checkWrongTAN = seleniumWebDriver.findElement(
                     By.xpath("//*[contains(.,'Bitte versuchen Sie es erneut')] | " + NEU_OTP_FALSCH_PATH)
                  );
                  Logger.debug("[WebSync:Advanzia] " + getLogMethod + "checkWrongTAN: " + checkWrongTAN);
                  WebDialogs.warn(
                     "Fehlermeldung der Advanzia Bank S.A.:\n\n\nDie eingegebene " + tanArt + " ist falsch.\nBitte versuchen Sie es erneut.",
                     "institutlogo-advanziabank.png"
                  );
                  retryInput = true;
               } catch (TimeoutException | NoSuchElementException wrongTAN) {
                  retryInput = false;

                  try {
                     checkSeleniumResponseHasError(
                        pageAfterTanResponse, seleniumWebDriver, bankArt
                     );
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            } while (retryInput);
         } catch (TimeoutException noTANauth) {
            Logger.debug(
               "[WebSync:Advanzia] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt oder wurde umgebaut? mache weiter ..."
            );
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String getShortName(String bankArt) throws Exception {
      String shortName = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            shortName = "Advanzia";
         } else if (bankArt.equals("Tagesgeld")) {
            shortName = "Advanzia";
         } else if (bankArt.equals("free.at")) {
            shortName = "free.at";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            shortName = "gebührenfrei.de";
         }

         return shortName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'shortName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLongName(String bankArt) throws Exception {
      String longName = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            longName = "Advanzia Bank S.A.";
         } else if (bankArt.equals("Tagesgeld")) {
            longName = "Advanzia Bank S.A.";
         } else if (bankArt.equals("free.at")) {
            longName = "free.at (Advanzia Bank)";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            longName = "gebührenfrei.de (Advanzia Bank)";
         }

         return longName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'longName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogIdent(String bankArt) throws Exception {
      String logIdent = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            logIdent = "[WebSync:Advanzia] ";
         } else if (bankArt.equals("Tagesgeld")) {
            logIdent = "[WebSync:Advanzia] ";
         } else if (bankArt.equals("free.at")) {
            logIdent = "[WebSync:free.at] ";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logIdent = "[WebSync:gebührenfrei.de] ";
         }

         return logIdent;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logIdent' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogoPath(String bankArt) throws Exception {
      String logoPath = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            logoPath = "institutlogo-advanziabank.png";
         } else if (bankArt.equals("Tagesgeld")) {
            logoPath = "institutlogo-advanziabank.png";
         } else if (bankArt.equals("free.at")) {
            logoPath = "institutlogo-free.png";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logoPath = "institutlogo-gebuehrenfrei.png";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logoPath' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLoginURL(String bankArt) throws Exception {
      String loginURL = null;

      try {
         if (bankArt.equals("Kreditkarte")) {
            loginURL = "https://mein.advanzia.com/b2b/de/";
         } else if (bankArt.equals("Tagesgeld")) {
            loginURL = "https://mein.advanziakonto.com";
         } else if (bankArt.equals("free.at")) {
            loginURL = "https://mein.free.at/b2c/de-AT/";
         } else {
            if (!bankArt.equals("gebührenfrei.de")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            loginURL = "https://mein.gebuhrenfrei.com/b2c/de/";
         }

         return loginURL;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'loginURL' fehlerhaft: " + logerror.getMessage());
      }
   }
}
