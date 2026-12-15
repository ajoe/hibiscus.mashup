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
package de.derrichter.finance.websync.institute.americanexpress;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebAuth {
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      String pageLoginXML = null;
      String postLoginXML = null;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      boolean login = false;
      int round = 1;

      try {
         do {
            Logger.info(
               "[WebSync:AMEX] " + getLogMethod + "AmericanExpress-Login aufrufen ... (GET " + "https://www.americanexpress.com/de-de/account/login/" + ")"
            );

            try {
               seleniumWebDriver.get("https://www.americanexpress.com/de-de/account/login/");
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               Thread.sleep(5000L);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            Logger.debug("[WebSync:AMEX] " + getLogMethod + "Page title befor Login is: " + seleniumWebDriver.getTitle());
            pageLoginXML = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(pageLoginXML, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            String cookieDetectPath = "//div[contains(@id,'consent-management') and not(contains(@style,'display: none;'))]";
            String cookieAcceptPath = "//button[contains(.,'kzeptieren')]";
            SeleniumUtils.closeCookieLaw(
               seleniumWebDriver,
               "[WebSync:AMEX] ",
               "American Express",
               "institutlogo-americanexpress.png",
               cookieDetectPath,
               cookieAcceptPath,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//input[contains(@id,'Username') or contains(@id,'eliloUserID')]")));
               WebElement username = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'Username') or contains(@id,'eliloUserID')]"));
               username.clear();
               username.sendKeys(new CharSequence[]{responseLogin});
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "username: " + username);
               Thread.sleep(2000L);
               WebElement password = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'Passwrd') or contains(@id,'eliloPassword')]"));
               password.clear();
               password.sendKeys(new CharSequence[]{responsePassword});
               Logger.debug("[WebSync:AMEX] " + getLogMethod + "password: " + password);
               Thread.sleep(2000L);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            Logger.info("[WebSync:AMEX] " + getLogMethod + "Login-Form wird abgesendet ...");

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitContinue",
                  "//*[contains(@id,'LoginButton') or contains(@id,'loginSubmit')]",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            SeleniumUtils.checkSecBorderBuster(
               seleniumWebDriver,
               "[WebSync:AMEX] ",
               "American Express",
               "institutlogo-americanexpress.png",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );

            try {
               postLoginXML = seleniumWebDriver.getPageSource();
               WebUtils.checkSeleniumResponseHasError(postLoginXML, seleniumWebDriver);
            } catch (Exception error) {
               isSelfException = true;
               String errMsg = error.getMessage();
               if (errMsg.contains("Es tut uns leid. Unser System ist") && errMsg.contains("nicht verfügbar")) {
                  errMsg = "Es tut uns leid. Unser System ist vorübergehend nicht verfügbar.\n\nDiese Meldung bedeuted bei American Express aber wahrscheinlich:\nIhr Konto wurde aus Sicherheitsgründen gesperrt.\nRufen Sie die Nummer auf der Rückseite Ihrer Karte an.";
               }

               throw new Exception(errMsg);
            }

            WebProgressMonitor.log("Erste Login-Phase abgeschlossen, prüfe auf Verfahren der Zwei-Faktor-Authentifizierung ...");

            try {
               WebUtils.checkForBankingApp(seleniumWebDriver, optionalOptions);
               seleniumWebDriver = WebUtils.checkForAuthCode(
                  seleniumWebDriver, optionalOptions
               );
            } catch (Exception tanerror) {
               isSelfException = true;
               throw new Exception(tanerror.getMessage());
            }

            try {
               Logger.debug(
                  "[WebSync:AMEX] " + getLogMethod + "Warte auf Kartenauswahl-Button um sicher zu gehen, dass der Login erfolgreich war..."
               );
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[contains(@class,'accountSwitcher')]")));
               login = true;
            } catch (TimeoutException | NoSuchElementException noSecondSec) {
               try {
                  WebElement checkLoginField = seleniumWebDriver.findElement(By.id("loginSubmit"));
                  if (round != 1) {
                     isSelfException = true;
                     throw new Exception(
                        "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Bitte prüfen Sie dies manuell Online oder aktivieren Sie den Camouflage-Modus. Ansonsten bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe."
                     );
                  }

                  Logger.warn(
                     "[WebSync:AMEX] " + getLogMethod + "Der Login wurde zurückgesetzt, vermutlich nach Speichern des Geräts, versuche es daher nochmals..."
                  );
                  WebProgressMonitor.log("Der Login wurde zurückgesetzt, vermutlich nach Speichern des Geräts, versuche es daher nochmals...");
               } catch (TimeoutException | NoSuchElementException notFounderr) {
                  isSelfException = true;
                  throw new Exception(
                     "Der Login hat wohl nicht funktioniert wird aber auch nicht mehr gefunden?!. Bitte prüfen Sie dies manuell Online. Ansonsten bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe."
                  );
               }
            }

            round++;
         } while (!login);

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         } else {
            throw new Exception(
               "Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
            );
         }
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         Logger.info(
            "[WebSync:AMEX] "
               + getLogMethod
               + "Abmelden aufrufen ... ("
               + "https://global.americanexpress.com/myca/logon/emea/action?request_type=LogLogoffConfirmHandler&Face=de_DE&BUnit=null&inav=de_utility_logout"
               + ")"
         );

         try {
            seleniumWebDriver.get(
               "https://global.americanexpress.com/myca/logon/emea/action?request_type=LogLogoffConfirmHandler&Face=de_DE&BUnit=null&inav=de_utility_logout"
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug("[WebSync:AMEX] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//input[@id='eliloUserID']";

         try {
            Logger.debug(
               "[WebSync:AMEX] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:AMEX] " + getLogMethod + "Logout bei der '" + "[WebSync:AMEX] " + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            Logger.error("[WebSync:AMEX] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception(error.getMessage());
         } else {
            Logger.error("[WebSync:AMEX] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
         }
      }
   }
}
