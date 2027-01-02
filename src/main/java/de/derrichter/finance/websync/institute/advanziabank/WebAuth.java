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
package de.derrichter.finance.websync.institute.advanziabank;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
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
      String bankArt
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(60L));

      try {
         Logger.info(
            WebUtils.getLogIdent(bankArt) + getLogMethod + WebUtils.getShortName(bankArt) + "-Login aufrufen ... (GET " + WebUtils.getLoginURL(bankArt) + ")"
         );

         try {
            seleniumWebDriver.get(WebUtils.getLoginURL(bankArt));
            SeleniumUtils.waitForPageLoading(
               seleniumWebDriver, "//div[@id='loader' and not(contains(@style,'display: none;'))]", "Anfrage wird bearbeitet", true
            );
            Logger.debug(
               WebUtils.getLogIdent(bankArt) + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         // Fork 1.0.8: Die Anmeldung liegt jetzt auf id.advanzia.com und hat keinen Usercentrics-Banner mehr (Issue #2).
         // Statt fest auf den Banner zu warten, genügt der Banner, das Anmeldeformular oder der alte Login-Knopf.
         wait.until(
            ExpectedConditions.or(
               ExpectedConditions.presenceOfElementLocated(By.cssSelector("#usercentrics-root")),
               ExpectedConditions.presenceOfElementLocated(By.id("username")),
               ExpectedConditions.presenceOfElementLocated(By.xpath("//button[contains(@class,'login')]"))
            )
         );
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            WebUtils.getLogoPath(bankArt),
            "#usercentrics-root,#focus-lock-id",
            "button[data-testid='uc-accept-all-button']",
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );
         // Fork 1.0.8: Die neue Anmeldeseite zeigt das Formular sofort, ein Login-Knopf muss nicht mehr geklickt werden
         if (!bankArt.equals("Tagesgeld") && seleniumWebDriver.findElements(By.id("username")).isEmpty()) {
            try {
               SeleniumUtils.clickElementHandleErrors(
                  seleniumWebDriver,
                  "callLogin",
                  "//button[contains(@class,'login')]",
                  "DummyCatchString",
                  "DummyExclutionCatchString",
                  "//div[@id='loader' and not(contains(@style,'display: none;'))]",
                  "Anfrage wird bearbeitet",
                  true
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
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            WebUtils.getLogoPath(bankArt),
            "#usercentrics-root,#focus-lock-id",
            "button[data-testid='uc-accept-all-button']",
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.id("username")));
            WebElement inputUser = seleniumWebDriver.findElement(By.id("username"));
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "inputUser: " + inputUser);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.id("password"));
            Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "inputPasswd: " + inputPasswd);
            // Fork 1.0.15: das Einwilligungs-Overlay des Piwik PRO Consent Managers (ppms_cm_*)
            // blockiert Klicks auf die Felder (Issue #2); vor dem ersten Klick schließen
            WebUtils.schliesseEinwilligungsOverlay(seleniumWebDriver, bankArt, WebUtils.PPMS_WART_SECONDS); // Fork 1.0.16: Wartezeit als Parameter
            inputUser.click();
            inputUser.sendKeys(new CharSequence[]{responseLogin});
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

         String pageAfterLoginResponse = null;

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitLogin",
               // Fork 1.0.8: Anmelden-Knopf der neuen Anmeldeseite (data-testid="loginButton", ohne id)
               "//button[contains(@id,'login')] | //button[@data-testid='loginButton']",
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         // Fork 1.0.8: Die neue Anmeldeseite lädt den nächsten Schritt per JavaScript nach, darauf warten und Fehler auswerten
         try {
            WebUtils.warteNachNeuerAnmeldung(seleniumWebDriver, bankArt);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver, bankArt
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver, bankArt
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            WebUtils.getLogIdent(bankArt),
            WebUtils.getLongName(bankArt),
            WebUtils.getLogoPath(bankArt),
            "#usercentrics-root,#focus-lock-id",
            "button[data-testid='uc-accept-all-button']",
            "DummyCatchString",
            "DummyExclutionCatchString",
            "//div[@id='loader' and not(contains(@style,'display: none;'))]",
            "Anfrage wird bearbeitet"
         );
         WebProgressMonitor.log("Erste Login-Phase abgeschlossen, prüfe auf Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            // Fork 1.0.16: Konnte das Einwilligungs-Overlay vor der Anmeldung nur per JavaScript ausgeblendet
            // werden, ist keine Entscheidung gespeichert und es kann auf der Seite nach „Anmelden“ wiederkommen
            // (Auswahl der Login-Methode, Code-Feld). Kurzer zweiter Blick vor den Klicks dort (Issue #2).
            WebUtils.schliesseEinwilligungsOverlay(seleniumWebDriver, bankArt, WebUtils.PPMS_WART_SECONDS_NACH_ANMELDUNG);
            WebUtils.checkTANRequest(seleniumWebDriver, bankArt);
            WebUtils.waehleNeueLoginMethode(seleniumWebDriver, bankArt); // Fork 1.0.8
            WebUtils.checkForMTAN(seleniumWebDriver, bankArt);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver, bankArt
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         Thread.sleep(1000L);
         SeleniumUtils.waitForPageLoading(
            seleniumWebDriver, "//div[@id='loader' and not(contains(@style,'display: none;'))]", "Anfrage wird bearbeitet", true
         );
         Logger.debug(
            WebUtils.getLogIdent(bankArt) + getLogMethod + "after login: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
         );

         try {
            seleniumWebDriver.findElement(By.xpath("//form[contains(@id,'form-login')]"));
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT);
         } catch (Exception waiterror) {
            try {
               // Fork 1.0.17: auch die Startseite des neuen Kundenportals (Issue #25)
               wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(@class,'account')] | " + NeuesPortal.UEBERSICHT_PATH)));
            } catch (Exception afterloginerror) {
               throw new Exception("Kein Kontodaten-Block gefunden (scheinbar keine Konten vorhanden): " + afterloginerror.getMessage());
            }

            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            WebUtils.getLogIdent(bankArt)
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String bankArt
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(15L));

      try {
         JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
         jse.executeScript("window.scrollTo(document.body.scrollHeight,0)", new Object[0]);
         Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Abmelden aufrufen durch klicken ... ");

         // Fork 1.0.17: Im neuen Kundenportal ist „Ausloggen“ ein Link auf /logout im Benutzermenü (Issue #25)
         if (!seleniumWebDriver.findElements(By.xpath(WebUtils.NEU_PORTAL_MENUE_PATH)).isEmpty()) {
            jse.executeScript("location.href = '/logout';");
            wait.until(ExpectedConditions.invisibilityOfElementLocated(By.xpath(WebUtils.NEU_PORTAL_MENUE_PATH)));
            Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Logout im neuen Kundenportal war erfolgreich");
            return;
         }
         // Fork 1.0.19: im neuen Tagesgeld-Kundenportal ebenso über /logout
         if (TagesgeldPortal.istAktiv(seleniumWebDriver)) {
            jse.executeScript("location.href = '/logout';");
            wait.until(ExpectedConditions.invisibilityOfElementLocated(By.xpath(TagesgeldPortal.UEBERSICHT_PATH)));
            Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Logout im neuen Tagesgeld-Kundenportal war erfolgreich");
            return;
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "userMenu",
               "//div[contains(@class,'user-context-menu')]",
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutXpath",
               "//button[contains(.,'Ausloggen')]",
               "DummyCatchString",
               "DummyExclutionCatchString",
               "//div[@id='loader' and not(contains(@style,'display: none;'))]",
               "Anfrage wird bearbeitet",
               true
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug(WebUtils.getLogIdent(bankArt) + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver, bankArt);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//form[contains(@id,'form-login')]";

         try {
            Logger.debug(
               WebUtils.getLogIdent(bankArt)
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info(WebUtils.getLogIdent(bankArt) + getLogMethod + "Logout bei der '" + WebUtils.getLongName(bankArt) + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error(WebUtils.getLogIdent(bankArt) + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
