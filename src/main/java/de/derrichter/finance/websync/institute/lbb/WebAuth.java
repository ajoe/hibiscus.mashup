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
package de.derrichter.finance.websync.institute.lbb;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

public class WebAuth {
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String bankArt
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      boolean localTest = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));
      WebDriverWait wait1 = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(1L));

      try {
         if (!localTest) {
            Logger.info(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + WebUtils.getShortName(bankArt)
                  + "-Login aufrufen ... (GET "
                  + WebUtils.getMainURL(bankArt)
                  + "/security/login)"
            );

            try {
               seleniumWebDriver.get(WebUtils.getMainURL(bankArt) + "/security/login");
               SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
               Logger.debug(
                  WebUtils.getLogIdent(bankArt) + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            String pageLoginResponse = seleniumWebDriver.getPageSource();

            try {
               WebUtils.checkSeleniumResponseHasError(
                  pageLoginResponse, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
            }

            SeleniumUtils.closeCookieLaw(
               seleniumWebDriver,
               WebUtils.getLogIdent(bankArt),
               WebUtils.getLongName(bankArt),
               WebUtils.getLogoPath(bankArt),
               WebUtils.COOKIE_DETECT_PATH,
               WebUtils.COOKIE_ACCEPT_PATH,
               WebUtils.LOADER_CATCHSTRING,
               WebUtils.LOADER_EXCLUSIONS,
               WebUtils.LOADER_PATH,
               WebUtils.LOADER_TEXT
            );

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.name("username")));
               WebElement inputUser = seleniumWebDriver.findElement(By.name("username"));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "inputUser: " + inputUser);
               WebElement inputPasswd = seleniumWebDriver.findElement(By.name("password"));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "inputPasswd: " + inputPasswd);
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

            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "submitContinue",
                  "//button[contains(.,'Login')]",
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
                  pageLogin2Response, seleniumWebDriver, bankArt
               );
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(error.getMessage());
            }

            String tanArt = "mobileTAN";
            String detectTANformPath = "//div[@class='kkb-device-auth']";
            String secTextPath = "//div[@class='kkb-registration-tan']//p[1]";
            String tanInputPath = "//input[contains(@id,'input') and @maxlength='6']";
            String submitTanPath = "//button[contains(.,'freischalten')]";
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

            try {
               Logger.debug(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "Gefundene Abfrage mit xPathExpression des "
                     + tanArt
                     + "-Verfahren: "
                     + wait1.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
               );
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "rememberDevice",
                     "//input[@name='rememberDevice']//parent::label",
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

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "startUnlockButton",
                     "//button[@id='start-unlock-btn']//parent::label",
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

               String secText = seleniumWebDriver.findElement(By.xpath(secTextPath)).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, WebUtils.getLogoPath(bankArt));
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error(WebUtils.getLogIdent(bankArt) + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitTAN",
                     submitTanPath,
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
                  WebUtils.checkSeleniumResponseHasError(
                     pageAfterLoginResponse, seleniumWebDriver, bankArt
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }
            } catch (TimeoutException | NoSuchElementException noSecondSec) {
               Logger.debug(
                  WebUtils.getLogIdent(bankArt)
                     + getLogMethod
                     + "Sicherheitsverfahren '"
                     + tanArt
                     + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                     + noSecondSec.getMessage()
               );
            }

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(.,'Verfügbar') and contains(@class,'wheel')]")));
            } catch (TimeoutException | NoSuchElementException noSecondSec) {
               try {
                  WebElement checkLoginField = seleniumWebDriver.findElement(By.name("username"));
                  isSelfException = true;
                  throw new Exception(
                     "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Bitte prüfen Sie dies zuerst manuell Online, ansonsten informieren Sie bitte den Entwickler im Forum"
                  );
               } catch (TimeoutException | NoSuchElementException ignored) {
               }
            }
         }

         return seleniumWebDriver;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(
            WebUtils.getLogIdent(bankArt)
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Abmelden von der Onlinebanking-Website ...");

         try {
            Actions action = new Actions(seleniumWebDriver);
            WebElement we = seleniumWebDriver.findElement(By.xpath("(//div[@class='user-menu']//div)"));
            action.moveToElement(we)
               .moveToElement(seleniumWebDriver.findElement(By.xpath("(//span[contains(text(),'Abmelden')]//parent::a)")))
               .click()
               .build()
               .perform();
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String postLogoutPageXML = seleniumWebDriver.getPageSource();
         String successLogoutXpath = "//input[@name='username']";

         try {
            Logger.debug(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Logout bei der '" + WebUtils.getLongName(bankArt) + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            Logger.error(WebUtils.getLogIdent(bankArt) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception(error.getMessage());
         } else {
            Logger.error(WebUtils.getLogIdent(bankArt) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
            throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
         }
      }
   }
}
