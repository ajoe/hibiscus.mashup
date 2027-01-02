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
package de.derrichter.finance.websync.institute.hanseaticbank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(20L));

      try {
         Logger.info(
            "[WebSync:HanseaticBank] "
               + getLogMethod
               + "HanseaticBank"
               + "-Login aufrufen ... (GET "
               + "https://meine.hanseaticbank.de/de/register/sign-in"
               + ")"
         );

         try {
            seleniumWebDriver.get("https://meine.hanseaticbank.de/de/register/sign-in");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:HanseaticBank] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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
            throw new Exception("Fehler auf der Login-Seite: " + ExceptionUtils.getStackTrace(error));
         }

         Thread.sleep(2000L);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:HanseaticBank] ",
            "Hanseatic Bank",
            "institutlogo-hanseaticbank.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            String userNameXpath = "//input[@data-test-id='input-username']";
            String passXpath = "//input[@data-test-id='input-password']";
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userNameXpath)));
            WebElement inputUsername = seleniumWebDriver.findElement(By.xpath(userNameXpath));
            Logger.debug("[WebSync:HanseaticBank] " + getLogMethod + "inputUsername: " + inputUsername);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath(passXpath));
            Logger.debug("[WebSync:HanseaticBank] " + getLogMethod + "inputPassword: " + inputPasswd);
            inputUsername.click();
            inputUsername.sendKeys(new CharSequence[]{responseLogin});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            inputPasswd.click();
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitContinue",
               "//button[@data-test-id='submit']",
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

         WebProgressMonitor.log("Erste Login-Phase abgeschlossen, prüfe auf Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            if (WebUtils.checkForBankingApp(seleniumWebDriver)) {
               Logger.info("[WebSync:HanseaticBank] " + getLogMethod + "HanseaticBank" + "-2FA-Login mit Banking durchlaufen");
            } else if (WebUtils.checkForMTAN(seleniumWebDriver)) {
               Logger.info("[WebSync:HanseaticBank] " + getLogMethod + "HanseaticBank" + "-2FA-Login mit mTAN durchlaufen");
            } else {
               Logger.info(
                  "[WebSync:HanseaticBank] "
                     + getLogMethod
                     + "2FA-Verfahren nicht erkannt, daher wohl nicht notwendig, mache weiter..."
                     + seleniumWebDriver.getPageSource()
               );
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
            "[WebSync:HanseaticBank] ",
            "Hanseatic Bank",
            "institutlogo-hanseaticbank.png",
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
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:HanseaticBank] " + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(3L));

      try {
         Logger.info("[WebSync:HanseaticBank] " + getLogMethod + "Abmelden aufrufen...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutLink",
               "//*[@data-test-id='logout-button']",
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

         Logger.debug("[WebSync:HanseaticBank] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Benutzerkennung vergessen')]";

         try {
            Logger.debug(
               "[WebSync:HanseaticBank] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:HanseaticBank] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:HanseaticBank] " + getLogMethod + "Logout bei der '" + "Hanseatic Bank" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:HanseaticBank] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
