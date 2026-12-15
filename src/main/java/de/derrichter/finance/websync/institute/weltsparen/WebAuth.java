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
package de.derrichter.finance.websync.institute.weltsparen;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      boolean loginElementsPresent = false;
      int round = 1;

      try {
         do {
            Logger.info("[WebSync:WeltSparen] " + getLogMethod + "Weltsparen-Login aufrufen ... (GET " + "https://www.weltsparen.de/login" + ")");

            try {
               seleniumWebDriver.get("https://www.weltsparen.de/login");
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.debug(
                  "[WebSync:WeltSparen] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            SeleniumUtils.closeCookieLaw(
               seleniumWebDriver,
               "[WebSync:WeltSparen] ",
               "WeltSparen - Raisin GmbH",
               "institutlogo-weltsparen.png",
               "#usercentrics-root,#uc-center-container",
               "button[data-testid='uc-accept-all-button']",
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );
            Thread.sleep(1000L);
            String accountVerifire = "//*[@data-testid='available-balance']";

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.id("email")));
               WebElement inputUser = seleniumWebDriver.findElement(By.id("email"));
               Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "inputUser: " + inputUser);
               WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
               Logger.debug("[WebSync:WeltSparen] " + getLogMethod + "inputPasswd: " + inputPasswd);
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:WeltSparen] ",
                  "WeltSparen - Raisin GmbH",
                  "institutlogo-weltsparen.png",
                  "#usercentrics-root,#uc-center-container",
                  "button[data-testid='uc-accept-all-button']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );
               inputUser.click();
               inputUser.sendKeys(new CharSequence[]{responseLogin});
               inputPasswd.click();
               inputPasswd.sendKeys(new CharSequence[]{responsePassword});
               loginElementsPresent = true;
            } catch (Exception error) {
               if (round > 3) {
                  isSelfException = true;
                  throw new Exception(
                     "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               try {
                  wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(accountVerifire)));
                  break;
               } catch (Exception ignored) {
                  Logger.warn(
                     "[WebSync:WeltSparen] "
                        + getLogMethod
                        + "Der Login konnte nicht gestartet werden weil die Felder fehlen? Error: "
                        + error.getMessage()
                        + "; Versuche es daher nochmals..."
                  );
                  WebProgressMonitor.log("Der Login konnte nicht gestartet werden weil die Felder fehlen?:");
                  WebProgressMonitor.log("Fehlermeldung: " + error.getMessage());
                  WebProgressMonitor.log("...versuche es daher nochmals...");
                  round++;
                  loginElementsPresent = false;
               }
            }

            JavascriptExecutor js = (JavascriptExecutor)seleniumWebDriver;
            js.executeScript("window.scrollTo(0, document.body.scrollHeight)", new Object[0]);
            if (loginElementsPresent) {
               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//button[@data-testid='loginButton']",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
               } catch (Exception error) {
                  if (round > 3) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  try {
                     wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(accountVerifire)));
                     break;
                  } catch (Exception ignored2) {
                     Logger.warn(
                        "[WebSync:WeltSparen] "
                           + getLogMethod
                           + "Der Login konnte nicht gestartet werden weil der Button fehlt? Error: "
                           + error.getMessage()
                           + "; Versuche es daher nochmals..."
                     );
                     WebProgressMonitor.log("Der Login konnte nicht gestartet werden weil der Button fehlt?:");
                     WebProgressMonitor.log("Fehlermeldung: " + error.getMessage());
                     WebProgressMonitor.log("...versuche es daher nochmals...");
                     round++;
                     loginElementsPresent = false;
                  }
               }
            }

            try {
               wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[@id='friendly-captcha-widget']")));
               Thread.sleep(3500L);
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "friendlyCaptchaButton",
                  "//button[@class='frc-button']",
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT,
                  true
               );
            } catch (Exception ignored3) {
            }

            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Thread.sleep(2000L);
            loginElementsPresent = false;
         } while (false);

         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:WeltSparen] ",
            "WeltSparen - Raisin GmbH",
            "institutlogo-weltsparen.png",
            "#usercentrics-root,#uc-center-container",
            "button[data-testid='uc-accept-all-button']",
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         seleniumWebDriver = WebUtils.checkForMTAN(seleniumWebDriver);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:WeltSparen] ",
            "WeltSparen - Raisin GmbH",
            "institutlogo-weltsparen.png",
            "#usercentrics-root,#uc-center-container",
            "button[data-testid='uc-accept-all-button']",
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );
         Logger.debug(
            "[WebSync:WeltSparen] " + getLogMethod + "after login: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
         );
         if (pageAfterLoginResponse.contains("LoginFormControl")) {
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
            "[WebSync:WeltSparen] "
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
         Logger.info("[WebSync:WeltSparen] " + getLogMethod + "Abmelden aufrufen ...");

         try {
            String profileButtonPath = "//header//button[last()]";
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(profileButtonPath)));
            WebElement profileButton = seleniumWebDriver.findElement(By.xpath(profileButtonPath));
            profileButton.click();
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutButton",
               "//section//a[contains(.,'Abmelden')]",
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

         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Bei WeltSparen anmelden')]";

         try {
            Logger.debug(
               "[WebSync:WeltSparen] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:WeltSparen] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:WeltSparen] " + getLogMethod + "Logout bei der '" + "WeltSparen - Raisin GmbH" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:WeltSparen] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
