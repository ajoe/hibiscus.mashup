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
package de.derrichter.finance.websync.institute.n26;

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
import org.openqa.selenium.support.ui.Select;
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
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));

      try {
         Logger.info("[WebSync:N26] " + getLogMethod + "N26" + "-Login aufrufen ... (GET " + "https://app.n26.com/login" + ")");

         try {
            seleniumWebDriver.get("https://app.n26.com/login");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug("[WebSync:N26] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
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

         Select langSelect = new Select(seleniumWebDriver.findElement(By.id("locale-picker")));
         Logger.debug("[WebSync:N26] " + getLogMethod + "langSelect: " + langSelect.getFirstSelectedOption().getText());
         if (!langSelect.getFirstSelectedOption().getText().equals("Deutsch")) {
            langSelect.selectByValue("de");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(1500L);
            Logger.debug("[WebSync:N26] " + getLogMethod + "langSelect (after set): " + langSelect.getFirstSelectedOption().getText());
         }

         WebElement acceptCookies = null;

         try {
            acceptCookies = seleniumWebDriver.findElement(By.xpath("//div[@id='gdpr-notice']//button[text()='Akzeptieren']"));
         } catch (Exception ignored) {
         }

         if (acceptCookies != null) {
            acceptCookies.click();
         }

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[contains(.,'Einloggen')]")));
            WebElement formLogin = seleniumWebDriver.findElement(By.xpath("//form[@action='/graphql']"));
            Logger.debug("[WebSync:N26] " + getLogMethod + "formLogin: " + formLogin);
            WebElement inputUser = formLogin.findElement(By.name("username"));
            Logger.debug("[WebSync:N26] " + getLogMethod + "inputUser: " + inputUser);
            WebElement inputPasswd = formLogin.findElement(By.name("password"));
            Logger.debug("[WebSync:N26] " + getLogMethod + "inputPasswd: " + inputPasswd);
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
               "//button[contains(.,'Einloggen')]",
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

         boolean isAppConfirm = false;
         boolean isMTANConfirm = false;
         boolean appAuthHasCancel = false;

         do {
            Logger.debug("[WebSync:N26] " + getLogMethod + "Prüfen auf Verfahren der Zwei-Faktor-Authentifizierung ...");
            WebProgressMonitor.log("Erste Login-Phase abgeschlossen, prüfe auf Verfahren der Zwei-Faktor-Authentifizierung ...");
            isAppConfirm = false;
            appAuthHasCancel = false;

            try {
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//p[contains(.,'Logge dich mit nur einem Klick ein')]")));
               Logger.debug("[WebSync:N26] " + getLogMethod + "Überspringen von Vorankündigung der Zwei-Faktor-Authentifizierung");

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//button[text()='Weiter']",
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

               pageAfterLoginResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterLoginResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } catch (TimeoutException | NoSuchElementException noManuellAuth) {
               Logger.debug("[WebSync:N26] " + getLogMethod + "Vorankündigung der Zwei-Faktor-Authentifizierung wird nicht angezeigt");
            }

            String bankingAppWaitFormPath = "//*[contains(.,'Bestätige den Login auf deinem Handy')]";

            try {
               wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(bankingAppWaitFormPath)));
               Logger.debug("[WebSync:N26] " + getLogMethod + "Banking-App ist als Verfahren gesetzt ...");
               isAppConfirm = true;
            } catch (TimeoutException | NoSuchElementException noBankingApp) {
               Logger.debug(
                  "[WebSync:N26] "
                     + getLogMethod
                     + "Sicherheitsverfahren 'Banking-App' ohne TAN-Eingabe wird NICHT (direkt) angeboten oder User war schneller, prüfe auf mobileTAN-Verfahren ..."
               );

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//input[contains(@id,'verificationCode')]")));
                  WebUtils.authMTAN(seleniumWebDriver, false);
                  WebProgressMonitor.log("mobileTAN erkannt, wird abgefragt ...");
                  isMTANConfirm = true;
               } catch (TimeoutException | NoSuchElementException noMTan) {
                  Logger.debug("[WebSync:N26] " + getLogMethod + "Sicherheitsverfahren mobileTan wird NICHT angeboten ...");
               }
            }

            if (isAppConfirm) {
               try {
                  WebElement waiterCheck = null;
                  WebProgressMonitor.log("Warte auf Banking-App Freigabe ...");
                  int rounds = 0;
                  Thread.sleep(3000L);
                  boolean waitBankingApp = true;

                  do {
                     try {
                        waiterCheck = seleniumWebDriver.findElement(By.xpath(bankingAppWaitFormPath));
                     } catch (TimeoutException | NoSuchElementException noBestSign) {
                        waitBankingApp = false;
                     }

                     if (waitBankingApp) {
                        Logger.info("[WebSync:N26] Warte weiter auf Banking-App Freigabe (weitere 3 Sekunden) ...");
                        Thread.sleep(3000L);
                        rounds++;
                     }

                     if (rounds >= 79) {
                        isSelfException = true;
                        throw new Exception(
                           "Banking-App Authentifizierung auch nach 4 Minuten nicht abgeschlossen. Warten auf Banking-App Freigabe abgebrochen"
                        );
                     }
                  } while (waitBankingApp);
               } catch (Exception error) {
                  if (isSelfException) {
                     throw new Exception(error.getMessage());
                  }

                  isSelfException = true;
                  throw new Exception("Warten auf Banking-App Freigabe fehlerhaft: " + ExceptionUtils.getStackTrace(error));
               }
            }
         } while (appAuthHasCancel);

         if (!isAppConfirm && !isMTANConfirm) {
            try {
               seleniumWebDriver.findElement(By.id("verify-login-dialog"));
               Logger.trace(
                  "[WebSync:N26] "
                     + getLogMethod
                     + "Login-Dialog noch vorhanden ... bei der Seite mit dem vermeintlich angebotenen Sicherheitsverfahren handelt es sich um diese im XML-Format: \n"
                     + seleniumWebDriver.getPageSource()
               );
               isSelfException = true;
               throw new Exception("Angebotenes Sicherheitsverfahren nicht erkannt oder bekannt. Bitte informieren Sie im Forum den Entwickler");
            } catch (TimeoutException | NoSuchElementException noBankingApp) {
               isAppConfirm = true;
            }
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
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//button[contains(.,'Einloggen')]"));
            isSelfException = true;
            throw new Exception(
               "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Bitte prüfen Sie dies zuerst manuell Online, ansonsten informieren Sie bitte den Entwickler im Forum"
            );
         } catch (TimeoutException | NoSuchElementException ignored2) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:N26] "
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
         Logger.info("[WebSync:N26] " + getLogMethod + "Abmelden aufrufen ... (" + "https://app.n26.com/logout" + ")");

         try {
            seleniumWebDriver.get("https://app.n26.com/logout");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug("[WebSync:N26] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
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

         try {
            wait10.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//button[text()='Einloggen']")));
            Logger.info("[WebSync:N26] " + getLogMethod + "Logout bei der '" + "N26 Bank GmbH" + "' war erfolgreich");
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            Logger.trace("[WebSync:N26] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:N26] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
