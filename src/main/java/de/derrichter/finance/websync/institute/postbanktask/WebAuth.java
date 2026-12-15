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
package de.derrichter.finance.websync.institute.postbanktask;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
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
   private static String logIdent = "[[WebSync:Postbank] ] ";

   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));
      WebDriverWait wait30 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));

      try {
         Logger.info("[WebSync:Postbank] " + getLogMethod + "Postbank" + "-Login aufrufen ... (GET " + "https://banking.postbank.de/#/login" + ")");

         try {
            seleniumWebDriver.get("https://banking.postbank.de/#/login");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug(
               "[WebSync:Postbank] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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
            "[WebSync:Postbank] ",
            "Postbank AG",
            "institutlogo-postbankcreditcard.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            String userIDpath = "//input[contains(@id,'db-input')]";
            wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(userIDpath)));
            WebElement postbankId = seleniumWebDriver.findElement(By.xpath(userIDpath));
            Logger.debug("[WebSync:Postbank] " + getLogMethod + "postbankId: " + postbankId);
            WebElement submitID = seleniumWebDriver.findElement(By.xpath("//button[contains(@class,'db-button')]"));
            Logger.debug("[WebSync:Postbank] " + getLogMethod + "submitID: " + submitID);
            postbankId.click();
            postbankId.sendKeys(new CharSequence[]{responseLogin});
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            String oldBanking = "//button[contains(@data-test-anchor,'migrationwizard')]";
            WebElement oldBankingButton = null;

            try {
               Logger.debug(
                  logIdent
                     + getLogMethod
                     + "Gefundener Verweis zum bisherigen Online-Banking: "
                     + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(oldBanking)))
               );
               oldBankingButton = seleniumWebDriver.findElement(By.xpath(oldBanking));
            } catch (TimeoutException | NoSuchElementException notFounderr) {
               Logger.debug("OK. Button zum bisherigen Online-Banking nicht gefunden. xPathExpression " + oldBanking + " ergab kein Ergebnis");
            }

            if (!submitID.isEnabled() || oldBankingButton != null) {
               isSelfException = true;
               throw new Exception(
                  "Um das Postbank Banking nutzen zu können, legen Sie sich bitte hier eine Postbank ID an: https://meine.postbank.de/#/migrationsassistent"
               );
            }
         } catch (Exception error) {
            if (isSelfException) {
               throw new Exception(error.getMessage());
            }

            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des PostbankID-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Thread.sleep(1000L);
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Postbank] ",
            "Postbank AG",
            "institutlogo-postbankcreditcard.png",
            WebUtils.COOKIE_DETECT_PATH,
            WebUtils.COOKIE_ACCEPT_PATH,
            WebUtils.LOADER_CATCHSTRING,
            WebUtils.LOADER_EXCLUSIONS,
            WebUtils.LOADER_PATH,
            WebUtils.LOADER_TEXT
         );

         try {
            String loginButtonPath = "//button[contains(@class,'primary')]";
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitUsername",
               loginButtonPath,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT,
               true
            );
            WebUtils.waitButtonLoader(seleniumWebDriver, loginButtonPath);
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

         try {
            try {
               Logger.debug(
                  logIdent
                     + getLogMethod
                     + "Das Standart-Sicherheitsverfahren wird angefragt, Authentifizierungsaufforderung wird angezeigt ..."
                     + wait1.until(
                        ExpectedConditions.presenceOfElementLocated(
                           By.xpath("//span[contains(.,'Um sich mit Ihrer Postbank ID') and contains(.,'legitimieren Sie sich bitte')]")
                        )
                     )
               );

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//span[contains(.,'BestSign')] | //div[contains(.,'Ihrer BestSign App')]")));
                  WebUtils.authBestSign(seleniumWebDriver, false);
               } catch (TimeoutException | NoSuchElementException noBestSign) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren BestSign wird NICHT angeboten ...");
               }

               Thread.sleep(1000L);
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Postbank] ",
                  "Postbank AG",
                  "institutlogo-postbankcreditcard.png",
                  WebUtils.COOKIE_DETECT_PATH,
                  WebUtils.COOKIE_ACCEPT_PATH,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("button_chipTan")));
                  WebUtils.authChipTAN(seleniumWebDriver, false);
               } catch (TimeoutException | NoSuchElementException noChipTan) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren chipTan wird NICHT angeboten ...");
               }

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("button_mobileTan")));
                  WebUtils.authMTAN(seleniumWebDriver, false);
               } catch (TimeoutException | NoSuchElementException noMTan) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren mobileTan wird NICHT angeboten ...");
               }
            } catch (TimeoutException | NoSuchElementException defaultMethod) {
               Logger.debug(
                  logIdent + getLogMethod + "Scheinbar kein Standard-Sicherheitsverfahren eingestellt, mache mit Authentifizierung mit Passwort weiter ..."
               );
               Thread.sleep(2000L);
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Postbank] ",
                  "Postbank AG",
                  "institutlogo-postbankcreditcard.png",
                  WebUtils.COOKIE_DETECT_PATH,
                  WebUtils.COOKIE_ACCEPT_PATH,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  String passPath = "//input[contains(@id,'db-input')]";
                  wait30.until(ExpectedConditions.presenceOfElementLocated(By.xpath(passPath)));
                  WebElement inputPasswd = seleniumWebDriver.findElement(By.xpath(passPath));
                  Logger.debug("[WebSync:Postbank] " + getLogMethod + "inputPasswd: " + inputPasswd);
                  inputPasswd.click();
                  inputPasswd.sendKeys(new CharSequence[]{responsePassword});
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Fehler beim Setzen des Passwort-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitPassword",
                     "//button[contains(@class,'db-button--primary')]",
                     WebUtils.LOADER_CATCHSTRING,
                     WebUtils.LOADER_EXCLUSIONS,
                     WebUtils.LOADER_PATH,
                     WebUtils.LOADER_TEXT,
                     true
                  );
                  WebUtils.waitButtonLoader(
                     seleniumWebDriver, "//button[contains(@class,'db-button--primary')]"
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

               Thread.sleep(2000L);
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Postbank] ",
                  "Postbank AG",
                  "institutlogo-postbankcreditcard.png",
                  WebUtils.COOKIE_DETECT_PATH,
                  WebUtils.COOKIE_ACCEPT_PATH,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );
            }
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
            try {
               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//span[contains(.,'BestSign')] | //div[contains(.,'Ihrer BestSign App')]")));
                  WebUtils.authBestSign(seleniumWebDriver, false);
               } catch (TimeoutException | NoSuchElementException noBestSign) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren BestSign wird NICHT angeboten ...");
               }

               Thread.sleep(2000L);
               SeleniumUtils.closeCookieLaw(
                  seleniumWebDriver,
                  "[WebSync:Postbank] ",
                  "Postbank AG",
                  "institutlogo-postbankcreditcard.png",
                  WebUtils.COOKIE_DETECT_PATH,
                  WebUtils.COOKIE_ACCEPT_PATH,
                  WebUtils.LOADER_CATCHSTRING,
                  WebUtils.LOADER_EXCLUSIONS,
                  WebUtils.LOADER_PATH,
                  WebUtils.LOADER_TEXT
               );

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("button_chipTan")));
                  if (seleniumWebDriver.findElement(By.id("button_chipTan")).getAttribute("outerHTML").contains("aria-selected=\"true\"")) {
                     WebUtils.authChipTAN(seleniumWebDriver, true);
                  } else {
                     Logger.debug(
                        logIdent + getLogMethod + "Sicherheitsverfahren chipTan wird angeboten, der Tab ist aber nicht aktiv?! Versuche weiter ..."
                     );
                  }
               } catch (TimeoutException | NoSuchElementException noChipTan) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren chipTan wird NICHT angeboten ...");
               }

               try {
                  wait1.until(ExpectedConditions.presenceOfElementLocated(By.id("button_mobileTan")));
                  if (seleniumWebDriver.findElement(By.id("button_mobileTan")).getAttribute("outerHTML").contains("aria-selected=\"true\"")) {
                     WebUtils.authMTAN(seleniumWebDriver, true);
                  } else {
                     Logger.debug(
                        logIdent + getLogMethod + "Sicherheitsverfahren mobileTan wird angeboten, der Tab ist aber nicht aktiv?! Versuche weiter ..."
                     );
                  }
               } catch (TimeoutException | NoSuchElementException noMTan) {
                  Logger.debug(logIdent + getLogMethod + "Sicherheitsverfahren mobileTan wird NICHT angeboten ...");
               }
            } catch (TimeoutException | NoSuchElementException defaultMethod) {
               Logger.debug(logIdent + getLogMethod + "Scheinbar war ein Standard-Sicherheitsverfahren eingestellt, mache mit Abruf weiter ...");
            }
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
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[contains(@id,'db-input')]"));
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
            "[WebSync:Postbank] "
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
         JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
         jse.executeScript("window.scrollTo(document.body.scrollHeight,0)", new Object[0]);
         String logoutXpath = "//button[contains(@id,'logout')]";
         Logger.info("[WebSync:Postbank] " + getLogMethod + "Abmelden aufrufen durch klicken ... ");

         try {
            Logger.debug(
               logIdent + getLogMethod + "Gefundener Logout-Button: " + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(logoutXpath)))
            );
            WebElement logoutButton = seleniumWebDriver.findElement(By.xpath(logoutXpath));
            logoutButton.click();
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception("Logout-Button nicht gefunden! xPathExpression \"" + logoutXpath + "\" ergab kein Ergebnis");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:Postbank] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Sie haben sich erfolgreich abgemeldet')]";

         try {
            Logger.debug(
               logIdent
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info(logIdent + getLogMethod + "Logout bei der '" + "Postbank AG" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:Postbank] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
