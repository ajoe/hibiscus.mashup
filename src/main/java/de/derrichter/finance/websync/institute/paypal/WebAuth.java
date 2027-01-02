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
package de.derrichter.finance.websync.institute.paypal;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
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
      new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(20L));

      try {
         boolean isCaptcha = false;

         do {
            WebUtils.callLoginURLpeformUsername(
               seleniumWebDriver, responseLogin, responsePassword
            );
            isCaptcha = WebUtils.checkOtherCaptchaRequest(
               seleniumWebDriver, responseLogin, responsePassword
            );
            if (!isCaptcha) {
               WebUtils.peformUsernameAndLogin(
                  seleniumWebDriver, responseLogin, responsePassword
               );
            }

            isCaptcha = WebUtils.checkOtherCaptchaRequest(
               seleniumWebDriver, responseLogin, responsePassword
            );
         } while (isCaptcha);

         try {
            WebUtils.checkIdentRequest(seleniumWebDriver, responseLogin, responsePassword);
            WebUtils.checkForMTAN(seleniumWebDriver);
            WebUtils.checkForBankingApp(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:PayPal] ",
            "PayPal Pte. Ltd.",
            "institutlogo-paypal.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//form[@id='new_session' or @name='login']"));
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT);
         } catch (TimeoutException | NoSuchElementException ignored) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:PayPal] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));

      try {
         Logger.info("[WebSync:PayPal] " + getLogMethod + "Abmelden aufrufen (" + "https://www.paypal.com/signout" + ")");

         try {
            seleniumWebDriver.get("https://www.paypal.com/signout");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:PayPal] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//a[@id='ul-btn']";

         try {
            Logger.debug(
               "[WebSync:PayPal] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:PayPal] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:PayPal] " + getLogMethod + "Logout bei der '" + "PayPal Pte. Ltd." + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:PayPal] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
