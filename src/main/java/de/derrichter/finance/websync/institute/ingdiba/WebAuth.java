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
package de.derrichter.finance.websync.institute.ingdiba;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.willuhn.logging.Logger;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.SearchContext;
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         Logger.info("[WebSync:ING] " + getLogMethod + "ING" + "-Login aufrufen ... (GET " + "https://banking.ing.de/app/obligo" + ")");

         try {
            seleniumWebDriver.get("https://banking.ing.de/app/obligo");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug("[WebSync:ING] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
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

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:ING] ",
            "ING-DiBa AG",
            "institutlogo-ingdibasepa.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);

         try {
            String userPath = "//input[contains(@name,'alias')]";
            String passPath = "//input[contains(@name,'secret')]";
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userPath)));
            WebElement inputUser = seleniumWebDriver.findElement(By.xpath(userPath));
            Logger.debug("[WebSync:ING] " + getLogMethod + "inputUser: " + inputUser);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath(passPath));
            Logger.debug("[WebSync:ING] " + getLogMethod + "inputPasswd: " + inputPasswd);
            inputUser.click();
            inputUser.sendKeys(new CharSequence[]{responseLogin});
            inputPasswd.click();
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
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
               "//button[contains(@name,'next')]",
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

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            if (WebUtils.checkForBankingApp(seleniumWebDriver)) {
               Logger.info("[WebSync:ING] " + getLogMethod + "ING" + "-2FA-Login mit Banking durchlaufen");
            } else if (WebUtils.checkForMTAN(seleniumWebDriver)) {
               Logger.info("[WebSync:ING] " + getLogMethod + "ING" + "-2FA-Login mit mTAN durchlaufen");
            } else {
               Logger.info(
                  "[WebSync:ING] "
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

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[contains(@name,'zugangskennung')]"));
            isSelfException = true;
            throw new Exception(
               "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Bitte prüfen Sie dies zuerst manuell Online, ansonsten informieren Sie bitte den Entwickler im Forum"
            );
         } catch (TimeoutException | NoSuchElementException ignored) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:ING] "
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
      WebDriverWait wait10 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         Logger.info("[WebSync:ING] " + getLogMethod + "Abmelden aufrufen...");

         try {
            WebElement shadowHost = seleniumWebDriver.findElement(By.cssSelector("ing-header"));
            Logger.trace("[WebSync:ING] " + getLogMethod + "Navigation shadowHost:\n" + shadowHost.getAttribute("outerHTML"));
            SearchContext shadowRoot = shadowHost.getShadowRoot();
            WebElement shadowHost2 = shadowRoot.findElement(By.cssSelector("ing-session-button"));
            Logger.trace("[WebSync:ING] " + getLogMethod + "Session shadowHost:\n" + shadowHost.getAttribute("outerHTML"));
            SearchContext shadowRoot2 = shadowHost2.getShadowRoot();
            WebElement shadowContent = shadowRoot2.findElement(By.cssSelector("button[class='session-button__logout-button']"));
            shadowContent.click();
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'erfolgreich abgemeldet')]")));
            Logger.info("[WebSync:ING] " + getLogMethod + "Logout bei der '" + "ING-DiBa AG" + "' war erfolgreich");
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            Logger.trace("[WebSync:ING] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:ING] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
