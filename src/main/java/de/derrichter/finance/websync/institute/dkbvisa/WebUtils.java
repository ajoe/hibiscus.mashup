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
package de.derrichter.finance.websync.institute.dkbvisa;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.willuhn.logging.Logger; // Fork 1.0.17
import org.openqa.selenium.By; // Fork 1.0.17
import org.openqa.selenium.ElementNotInteractableException; // Fork 1.0.17
import org.openqa.selenium.JavascriptExecutor; // Fork 1.0.17
import org.openqa.selenium.Keys; // Fork 1.0.17
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException; // Fork 1.0.17
import org.openqa.selenium.WebElement; // Fork 1.0.17

public class WebUtils {
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   // Fork 1.0.5: aus Nightly 0.9.83 übernommen
   static String LOADER_PATH = "//div[contains(@class,'skeleton-handler') or (contains(@class,'loading') and @stlye='')]";
   static String LOADER_TEXT = "DummyLoaderText";
   // Fork 1.0.17: So oft wird ein Anmeldefeld ausgefüllt, wenn das Cookie-Overlay beim Tippen dazwischenkommt (Issue #26)
   static final int AUSFUELL_VERSUCHE = 3;
   // Fork 1.0.17: Klickt im Usercentrics-Overlay (offenes Shadow-DOM) „Ablehnen“, falls es gerade angezeigt wird (Issue #26)
   static final String JS_COOKIES_ABLEHNEN = "var overlay = document.querySelector('#usercentrics-cmp-ui');"
      + "var knopf = overlay && overlay.shadowRoot ? overlay.shadowRoot.querySelector('#deny') : null;"
      + "if (!knopf) { return false; }"
      + "knopf.click();"
      + "return true;";
   protected static String[] xpathSearchString = new String[6];
   protected static String[] xpathSearchStringExclusion = new String[1];

   /**
    * Fork 1.0.17: Lehnt das Cookie-Overlay ab, falls es gerade angezeigt wird. Wartet nicht und wirft keinen Fehler,
    * kann deshalb beliebig oft aufgerufen werden (Issue #26).
    *
    * @return true, wenn das Overlay da war und „Ablehnen“ geklickt wurde
    */
   static boolean lehneCookieOverlayAb(WebDriver seleniumWebDriver) {
      try {
         if (Boolean.TRUE.equals(((JavascriptExecutor) seleniumWebDriver).executeScript(JS_COOKIES_ABLEHNEN))) {
            Logger.info("[WebSync:DKB-Visa] [WebLogin] Cookie-Overlay erschienen und abgelehnt");
            return true;
         }
      } catch (WebDriverException nichtLesbar) {
         Logger.debug("[WebSync:DKB-Visa] [WebLogin] Cookie-Overlay nicht prüfbar: " + nichtLesbar.getMessage().split("\n")[0]);
      }
      return false;
   }

   /**
    * Fork 1.0.17: Prüft, ob ein Eingabefeld den Text vollständig aufgenommen hat. Das Cookie-Overlay zieht beim Erscheinen
    * den Fokus auf sich, die restlichen Zeichen gingen dann verloren (Issue #26).
    */
   static boolean istVollstaendigAusgefuellt(WebDriver seleniumWebDriver, String feldName, String eingabe) {
      String wert = seleniumWebDriver.findElement(By.xpath("//input[@id='" + feldName + "' or @name='" + feldName + "']")).getDomProperty("value");
      return wert != null && wert.trim().length() >= eingabe.trim().length();
   }

   /**
    * Fork 1.0.17: Füllt ein Anmeldefeld aus und prüft, ob alles angekommen ist. Erscheint das Cookie-Overlay beim Tippen,
    * wird es abgelehnt, das Feld geleert und neu ausgefüllt (Issue #26).
    *
    * @param cookieOverlayAblehnen wird vor jedem Versuch aufgerufen
    * @throws Exception wenn das Feld nach {@link #AUSFUELL_VERSUCHE} Versuchen noch unvollständig ist
    */
   static void fuelleFeldAus(WebDriver seleniumWebDriver, String feldName, String eingabe, Runnable cookieOverlayAblehnen) throws Exception {
      for (int versuch = 1; versuch <= AUSFUELL_VERSUCHE; versuch++) {
         cookieOverlayAblehnen.run();
         try {
            WebElement feld = seleniumWebDriver.findElement(By.xpath("//input[@id='" + feldName + "' or @name='" + feldName + "']"));
            seleniumWebDriver.findElement(By.xpath("//label[@for='" + feldName + "']")).click();
            String rest = feld.getDomProperty("value");
            if (versuch > 1 && rest != null && !rest.isEmpty()) {
               // Einzeln löschen statt clear(): Das Formular der Seite bekommt so dieselben Ereignisse wie beim Tippen
               feld.sendKeys(Keys.END, Keys.BACK_SPACE.toString().repeat(rest.length()));
               rest = feld.getDomProperty("value");
               if (rest != null && !rest.isEmpty()) {
                  continue; // nie an einen Rest anhängen, sonst ginge ein falsches Passwort an die Bank
               }
            }
            feld.sendKeys(eingabe);
            if (istVollstaendigAusgefuellt(seleniumWebDriver, feldName, eingabe)) {
               return;
            }
         } catch (ElementNotInteractableException verdeckt) {
            Logger.debug("[WebSync:DKB-Visa] [WebLogin] Feld " + feldName + " ist verdeckt: " + verdeckt.getMessage().split("\n")[0]);
         }
         Logger.info("[WebSync:DKB-Visa] [WebLogin] Feld " + feldName + " wurde nicht vollständig ausgefüllt (Versuch " + versuch + " von " + AUSFUELL_VERSUCHE + ")");
      }
      throw new Exception("Das Feld " + feldName + " ließ sich nicht vollständig ausfüllen");
   }

   protected static void setSerchStrings() {
      xpathSearchString[0] = "(//span[@class='error']//.)[1]";
      xpathSearchString[1] = "//div[contains(@class,'errorMessage') and not(contains(@style,'display: none;'))]";
      xpathSearchString[2] = "//div[@id='wartungsSeite']";
      xpathSearchString[3] = "//div[contains(@class,'successBox remarkBox')]";
      xpathSearchString[4] = "//p[contains(.,' notwendigen Wartungsarbeiten steht von ')]";
      xpathSearchString[5] = "//div[contains(@class,'icon--error') and not(contains(@style,'dsplay: none')) and not(contains(@style,'dsplay:none'))]//following::div[contains(@class,'error') and not(contains(@style,'display: none')) and not(contains(@style,'dsplay:none'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:DKB-Visa] ";
      String longName = "Deutsche Kreditbank AG (VISA)";
      String errorMessage = null;
      if (responsePageAsString.contains("PIN ändern")) {
         errorMessage = "Es ist notwendig dass Sie Ihre Zugangs-PIN ändern. \n\nBitte melden Sie sich im Online-Baning an und folgen dort den Anweisungen.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (seleniumWebDriver.getCurrentUrl().contains("RequestPin.xhtml")) {
         errorMessage = "Sie haben Ihr/e PIN/Passwort vergessen und können sich nicht mehr im Banking anmelden? Geben Sie hier Ihren Anmeldenamen an und beantworten die Verifizierungsfragen.\n\nUnter der Website\nhttps://www.dkb.de/Welcome/content/RequestPin.xhtml\nkönnen Sie ein neues Passwort anfordern.\n\nDurch das Absenden des Auftrags wird Ihr Zugang zum Banking sofort gesperrt und ein Start-Passwort zur einmaligen Anmeldung generiert.";
         WebDialogs.error("Hinweis-Frage der Deutsche Kreditbank AG (VISA):\n\n\nPasswort vergessen\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("Online-Sperre aufheben") || responsePageAsString.contains("PIN-Sperre aufheben")) {
         errorMessage = "Ihr Zugang zum Online-Banking ist gesperrt. \n\nFür die Freischaltung melden Sie sich im Online-Banking an und folgen dort den Anweisungen.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("id=\"wartungsSeite\"") && responsePageAsString.contains("Geplante Wartungsarbeiten")) {
         errorMessage = "Geplante Wartungsarbeiten\n\nManchmal muss man auch in der digitalen Welt manuell Hand anlegen.\n\nDie Webseite steht aufgrund von Wartungsarbeiten aktuell nicht zur Verfügung. Wir bitten um Ihr Verständnis.";
         WebDialogs.error("Fehlermeldung der Deutsche Kreditbank AG (VISA):\n\n\n" + errorMessage, "institutlogo-dkbvisa.png");
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-dkbvisa.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }
}
