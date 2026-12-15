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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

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
      String blz
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));

      try {
         String loginURL = "https://banking.vwfs.de/PBODE-FE-UI/#/login";
         Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + WebUtils.getShortName(blz) + "-Login aufrufen ... (GET " + loginURL + ")");

         try {
            seleniumWebDriver.get(loginURL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, "", true);
            Logger.debug(
               WebUtils.getLogIdent(blz) + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver, blz);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
            WebElement inputUser = seleniumWebDriver.findElement(By.id("username"));
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "inputUser: " + inputUser);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
            Logger.debug(WebUtils.getLogIdent(blz) + getLogMethod + "inputPasswd: " + inputPasswd);
            inputUser.sendKeys(new CharSequence[]{responseLogin});
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
            Thread.sleep(1000L);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         int rounds = 0;

         do {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitContinue",
                  "//button[@id='login-button']",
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

            String pageLogin2Response = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageLogin2Response, seleniumWebDriver, blz
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            Thread.sleep(1000L);

            try {
               WebElement loginErrorContent = seleniumWebDriver.findElement(
                  By.xpath(
                     "//div[@class='c-notification-container' and contains(.,'Es ist ein Fehler aufgetreten') and contains(.,'ber den Button') and not(contains(@style,'display: none;'))]"
                  )
               );
               Logger.error(WebUtils.getLogIdent(blz) + getLogMethod + " Fehler beim Login, Button muss nochal gedrückt werden...");
            } catch (NoSuchElementException notFind) {
               break;
            }
         } while (++rounds < 3);

         if (WebUtils.PushTan(seleniumWebDriver, blz)) {
            Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + WebUtils.getShortName(blz) + "-2FA-Login mit PushTAN durchlaufen");
         } else {
            if (!WebUtils.PhotoTan(seleniumWebDriver, blz)) {
               Logger.trace(
                  WebUtils.getLogIdent(blz)
                     + getLogMethod
                     + "Login-Dialog noch vorhanden ... bei der Seite mit dem vermeintlich angebotenen Sicherheitsverfahren handelt es sich um diese im XML-Format: \n"
                     + seleniumWebDriver.getPageSource()
               );
               isSelfException = true;
               throw new Exception("Angebotenes Sicherheitsverfahren nicht erkannt oder bekannt. Bitte informieren Sie im Forum den Entwickler");
            }

            Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + WebUtils.getShortName(blz) + "-2FA-Login mit PhotoTAN durchlaufen");
         }

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver, blz
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//*[contains(@id,'tan')]"));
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
            WebUtils.getLogIdent(blz)
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String blz
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;

      try {
         Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + "Abmelden von der Onlinebanking-Website ...");

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutButton",
               "(//span[contains(text(),'LOGOUT')]//parent::button)",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
         } catch (Exception error) {
            String logoutPageXML = seleniumWebDriver.getPageSource();
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String postLogoutPageXML = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPageXML, seleniumWebDriver, blz);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         if (!postLogoutPageXML.contains("Ihre Abmeldung war erfolgreich")
            && (!postLogoutPageXML.contains("erfolgreich") || !postLogoutPageXML.contains("abgemeldet"))) {
            Logger.trace(WebUtils.getLogIdent(blz) + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         }

         Logger.info(WebUtils.getLogIdent(blz) + getLogMethod + "Logout bei der '" + WebUtils.getLongName(blz) + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            Logger.error(WebUtils.getLogIdent(blz) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception(error.getMessage());
         } else {
            Logger.error(WebUtils.getLogIdent(blz) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
         }
      }
   }
}
