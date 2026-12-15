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
package de.derrichter.finance.websync.institute.milesandmore;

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
   private static String logIdent = "[[WebSync:Miles&&More] ] ";

   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait2 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(2L));
      WebDriverWait wait15 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));
      boolean loginElementsPresent = false;
      int round = 1;

      try {
         do {
            Logger.info(
               "[WebSync:Miles&&More] ".replace("&&", "&")
                  + getLogMethod
                  + "Miles&&More".replace("&&", "&")
                  + "-Login aufrufen ... (GET "
                  + "https://miles-and-more.kartenabrechnung.de/login"
                  + ")"
            );

            try {
               seleniumWebDriver.get("https://miles-and-more.kartenabrechnung.de/login");
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               Logger.debug(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
                     + getLogMethod
                     + "loginpage: current webdriver hash: "
                     + seleniumWebDriver.getWindowHandle().hashCode()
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

            try {
               wait15.until(ExpectedConditions.presenceOfElementLocated(By.id("privacy-iframe")));
            } catch (Exception ignored) {
            }

            SeleniumUtils.closeCookieLaw(
               seleniumWebDriver,
               "[WebSync:Miles&&More] ",
               "Miles && More Kreditkarte",
               "institutlogo-milesandmore.png",
               WebUtils.COOKIE_DETECT_PATH,
               WebUtils.COOKIE_ACCEPT_PATH,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );
            String accountVerifire = "//a[contains(.,'Umsätze')]";

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
               WebElement inputUsername = seleniumWebDriver.findElement(By.id("username"));
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "inputUsername: " + inputUsername);
               wait.until(ExpectedConditions.presenceOfElementLocated(By.id("password")));
               WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "inputPassword: " + inputPasswd);
               inputUsername.click();
               inputUsername.sendKeys(new CharSequence[]{responseLogin});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
               inputPasswd.click();
               inputPasswd.sendKeys(new CharSequence[]{responsePassword});
               SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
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
               } catch (Exception ignored2) {
                  Logger.warn(
                     "[WebSync:Miles&&More] "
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

            if (loginElementsPresent) {
               try {
                  String submitContinuePath = "//button[@id='loginButton']";
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(submitContinuePath)));
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     submitContinuePath,
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
                  loginElementsPresent = true;
               } catch (Exception error) {
                  if (round > 3) {
                     isSelfException = true;
                     throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
                  }

                  try {
                     wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(accountVerifire)));
                     break;
                  } catch (Exception ignored3) {
                     Logger.warn(
                        "[WebSync:Miles&&More] "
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
         } while (!loginElementsPresent);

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
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[@id='Username' or @name='username']"));
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum");
         } catch (TimeoutException | NoSuchElementException ignored4) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:Miles&&More] ".replace("&&", "&")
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
         String logoutXpath = "(//a[@id='logout-button'])[1]";
         Logger.info("[WebSync:Miles&&More] " + getLogMethod + "Abmelden aufrufen durch klicken ... ");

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

         Logger.debug("[WebSync:Miles&&More] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Willkommen in Ihrem Online-Kartenkonto')]";

         try {
            Logger.debug(
               "[WebSync:Miles&&More] ".replace("&&", "&")
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace(
               "[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage
            );
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info(
            "[WebSync:Miles&&More] ".replace("&&", "&")
               + getLogMethod
               + "Logout bei der '"
               + "Miles && More Kreditkarte".replace("&&", "&")
               + "' war erfolgreich"
         );
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(
            "[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error)
         );
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
