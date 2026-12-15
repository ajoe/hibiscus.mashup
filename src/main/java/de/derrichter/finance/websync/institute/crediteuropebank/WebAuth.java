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
package de.derrichter.finance.websync.institute.crediteuropebank;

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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(20L));

      try {
         Logger.info(
            "[WebSync:CreditEuropeBank] " + getLogMethod + "CreditEuropeBank" + "-Login aufrufen ... (GET " + "https://banking.crediteurope.de/web/#" + ")"
         );

         try {
            seleniumWebDriver.get("https://banking.crediteurope.de/web/#");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:CreditEuropeBank] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         Thread.sleep(2000L);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:CreditEuropeBank] ",
            "Credit Europe Bank N.V.",
            "institutlogo-crediteuropebank.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            String userNameXpath = "//input[@id='customerNo' or @name='customerNo']";
            String passXpath = "//input[@id='password' or @name='password']";
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userNameXpath)));
            WebElement inputUsername = seleniumWebDriver.findElement(By.xpath(userNameXpath));
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "inputUsername: " + inputUsername);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath(passXpath));
            Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "inputPassword: " + inputPasswd);
            inputUsername.click();
            inputUsername.sendKeys(new CharSequence[]{responseLogin});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            inputPasswd.click();
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitContinue",
               "//button[@id='panel-action-button' or contains(.,'anmelden')]",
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

         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            if (WebUtils.checkForCapcha(seleniumWebDriver)) {
               Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "CreditEuropeBank" + "-2FA-Login mit Capcha durchlaufen");
            }

            if (WebUtils.checkForBankingApp(seleniumWebDriver)) {
               Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "CreditEuropeBank" + "-2FA-Login mit BankingApp durchlaufen");
            } else {
               if (!WebUtils.checkForSecCode(seleniumWebDriver)) {
                  Logger.trace(
                     "[WebSync:CreditEuropeBank] "
                        + getLogMethod
                        + "Login-Dialog noch vorhanden ... bei der Seite mit dem vermeintlich angebotenen Sicherheitsverfahren handelt es sich um diese im XML-Format: \n"
                        + seleniumWebDriver.getPageSource()
                  );
                  isSelfException = true;
                  throw new Exception("Angebotenes Sicherheitsverfahren nicht erkannt oder bekannt. Bitte informieren Sie im Forum den Entwickler");
               }

               Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "CreditEuropeBank" + "-2FA-Login mit mTAN durchlaufen");
            }
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:CreditEuropeBank] ",
            "Credit Europe Bank N.V.",
            "institutlogo-crediteuropebank.png",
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
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum");
         } catch (TimeoutException | NoSuchElementException ignored) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:CreditEuropeBank] "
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
         Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Abmelden aufrufen...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutButton",
               "//button[contains(.,'abmelden')]",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logouConfirmtButton",
               "//button[@id='modal-forward-button']",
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

         Logger.debug("[WebSync:CreditEuropeBank] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Ihre Anmeldung ins Online Banking') or contains(.,'Sie haben sich sicher abgemeldet')]";

         try {
            Logger.debug(
               "[WebSync:CreditEuropeBank] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:CreditEuropeBank] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:CreditEuropeBank] " + getLogMethod + "Logout bei der '" + "Credit Europe Bank N.V." + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:CreditEuropeBank] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
