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
package de.derrichter.finance.websync.institute.leaseplanbank;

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
   private static String logIdent = "[[WebSync:LeasePlanBank] ] ";

   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));

      try {
         Logger.info(
            "[WebSync:LeasePlanBank] " + getLogMethod + "LeasePlanBank-Login aufrufen ... (GET " + "https://sparen.leaseplanbank.de/login/login" + ")"
         );

         try {
            seleniumWebDriver.get("https://sparen.leaseplanbank.de/login/login");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(1000L);
            Logger.debug(
               "[WebSync:LeasePlanBank] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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

         wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(WebUtils.COOKIE_DETECT_PATH)));
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:LeasePlanBank] ",
            "LeasePlan Bank",
            "institutlogo-leaseplanbank.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.id("account-name")));
            WebElement inputUser = seleniumWebDriver.findElement(By.id("account-name"));
            Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "inputUser: " + inputUser);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
            Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "inputPasswd: " + inputPasswd);
            WebElement submitContinue = seleniumWebDriver.findElement(By.xpath("//button[@type='submit' and contains(.,'Weiter')]"));
            Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "submitContinue: " + submitContinue);
            inputUser.click();
            inputUser.sendKeys(new CharSequence[]{responseLogin});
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
               "//button[@type='submit' and contains(.,'Weiter')]",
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

         seleniumWebDriver = WebUtils.checkForMTAN(seleniumWebDriver);
         Logger.debug(
            "[WebSync:LeasePlanBank] " + getLogMethod + "after login: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
         );
         pageAfterLoginResponse = seleniumWebDriver.getPageSource();
         if (pageAfterLoginResponse.contains("data-module=\"loginForm\"")) {
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum");
         } else {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:LeasePlanBank] "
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));

      try {
         String logoutXpath = "(//a[@data-module='LogOut'])[1]";
         Logger.info("[WebSync:LeasePlanBank] " + getLogMethod + "Abmelden aufrufen durch klicken ... ");

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundener Logout-Button: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(logoutXpath)))
            );
            WebElement logoutButton = seleniumWebDriver.findElement(By.xpath(logoutXpath));
            logoutButton.click();
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(1000L);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception("Logout-Button nicht gefunden! xPathExpression \"" + logoutXpath + "\" ergab kein Ergebnis");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:LeasePlanBank] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//h1[contains(.,'Anmelden')]";

         try {
            Logger.debug(
               logIdent
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:LeasePlanBank] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:LeasePlanBank] " + getLogMethod + "Logout bei der '" + "LeasePlan Bank" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:LeasePlanBank] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
