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
package de.derrichter.finance.websync.institute.bwbank;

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
      String kontonummer
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      String loaderCatchString = "DummyLoaderCatchString";
      String loaderExclusion = "DummyLoaderExclusion";
      String loaderPath = "DummyLoaderPath";
      String loaderText = "DummyLoaderText";

      try {
         Logger.info(
            WebUtils.getLogIdent(kontonummer)
               + getLogMethod
               + WebUtils.getShortName(kontonummer)
               + "-Login aufrufen ... (GET "
               + WebUtils.getLoginURL(kontonummer)
               + ")"
         );

         try {
            seleniumWebDriver.get(WebUtils.getLoginURL(kontonummer));
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "waitForJava beendet, warte noch weiter...");
            Thread.sleep(3000L);
            Logger.debug(
               WebUtils.getLogIdent(kontonummer) + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageLoginResponse, seleniumWebDriver, kontonummer
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.id("kartennummer")));
            WebElement inputCard = seleniumWebDriver.findElement(By.id("kartennummer"));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "inputCard: " + inputCard);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath("//input[@type='password']"));
            Logger.debug(WebUtils.getLogIdent(kontonummer) + getLogMethod + "inputPasswd: " + inputPasswd);
            inputCard.sendKeys(new CharSequence[]{responseLogin});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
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
               "//input[@type='submit' and @title='Anmelden']",
               loaderCatchString,
               loaderExclusion,
               loaderPath,
               loaderText,
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Thread.sleep(3000L);
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver, kontonummer
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//label[@for='kartennummer']"));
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
            WebUtils.getLogIdent(kontonummer)
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String kontonummer
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      String loaderCatchString = "DummyLoaderCatchString";
      String loaderExclusion = "DummyLoaderExclusion";
      String loaderPath = "DummyLoaderPath";
      String loaderText = "DummyLoaderText";

      try {
         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutButton",
               "(//input[@name='abmelden'])[1]",
               loaderCatchString,
               loaderExclusion,
               loaderPath,
               loaderText,
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               postLogoutPage, seleniumWebDriver, kontonummer
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//h2[contains(.,'Sie haben sich erfolgreich ausgeloggt') or contains(.,'Vielen Dank für Ihren Besuch')]";

         try {
            Logger.debug(
               WebUtils.getLogIdent(kontonummer)
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace(
               WebUtils.getLogIdent(kontonummer) + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage
            );
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info(WebUtils.getLogIdent(kontonummer) + getLogMethod + "Logout bei der '" + WebUtils.getLongName(kontonummer) + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(WebUtils.getLogIdent(kontonummer) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
