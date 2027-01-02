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
package de.derrichter.finance.websync.institute.barclays;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.Formularfelder; // Fork 1.0.24
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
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

public class WebAuth_Kk {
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

      try {
         Logger.info("[WebSync:Barclays] " + getLogMethod + "Barclays" + "-Login aufrufen ... (GET " + "https://banking.barclaycard.de" + ")");

         try {
            seleniumWebDriver.get("https://banking.barclaycard.de");
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils_Kk.LOADER_PATH, WebUtils_Kk.LOADER_TEXT, true);
            Logger.debug(
               "[WebSync:Barclays] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         int waiter = 0;

         do {
            try {
               wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(WebUtils_Kk.LOADER_PATH)));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "Warte das Laden der Loginseite ab ...");
               waiter = 0;
            } catch (TimeoutException | NoSuchElementException notLoading) {
               waiter++;
               Thread.sleep(1000L);
            }
         } while (waiter >= 2);

         String pageLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils_Kk.checkSeleniumResponseHasError(pageLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehler auf der Login-Seite: " + error.getMessage());
         }

         // Fork 1.0.12: Die Seite der Bank (easybank) zeichnet das Anmeldeformular neu; das Feld muss
         // tatsächlich bedienbar sein, nicht bloß vorhanden (Issue #19, ElementNotInteractableException).
         // Die Referenz wird für die Veraltungsprüfung nach dem Neuladen gebraucht.
         WebElement userNameField = wait.until(ExpectedConditions.elementToBeClickable(By.id("UserName-field")));
         SeleniumUtils.closeCookieLaw(
            seleniumWebDriver,
            "[WebSync:Barclays] ",
            "Barclays Bank Ireland PLC Hamburg",
            "institutlogo-barclaysvisa.png",
            WebUtils_Kk.COOKIE_DETECT_PATH,
            WebUtils_Kk.COOKIE_ACCEPT_PATH,
            WebUtils_Kk.LOADER_CATCHSTRING,
            WebUtils_Kk.LOADER_EXCLUSIONS,
            WebUtils_Kk.LOADER_PATH,
            WebUtils_Kk.LOADER_TEXT
         );
         JavascriptExecutor jse = (JavascriptExecutor)seleniumWebDriver;
         // Fork 1.0.12: Nach dem Neuladen ist das vorher gefundene Feld losgelöst; warten, bis es durch
         // ein neues ersetzt ist und dieses bedienbar ist, bevor das Formular ausgefüllt wird (Issue #19).
         jse.executeScript("location.reload(true);", new Object[0]);
         wait.until(ExpectedConditions.stalenessOf(userNameField));
         wait.until(ExpectedConditions.elementToBeClickable(By.id("UserName-field")));

         try {
            WebElement inputUsername = seleniumWebDriver.findElement(By.id("UserName-field"));
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "inputUsername: " + inputUsername);
            WebElement inputPasswd = seleniumWebDriver.findElement(By.id("Password-field"));
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "inputPassword: " + inputPasswd);
            inputUsername.sendKeys(new CharSequence[]{responseLogin});
            inputPasswd.sendKeys(new CharSequence[]{responsePassword});
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.id("btn-NextButton"))); // Fork 1.0.24: Issue #42
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(2000L);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils_Kk.checkSeleniumResponseHasError(
               pageAfterLoginResponse, seleniumWebDriver
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String tanArt = "mobileTAN";
         String detectTANformPath = "//vc-main-container[@id='OTPContentContainer']";
         String secTextPath = "//vc-label[@vb-id='CheckOTPInstruction' or @vb-id='SmsSentLabel'or @vb-id='MobileNumberLabel' or @id='CheckOTPInstruction' or @id='SmsSentLabel'or @id='MobileNumberLabel']";
         // Fork 1.0.12: Die Bank erzeugt die ID des TAN-Felds zur Laufzeit (die alte
         // OTPPassword-Full-field gibt es nicht mehr); das erste Texteingabefeld der TAN-Maske
         // wird gesucht, dabei bevorzugt autocomplete="one-time-code" (Issue #19).
         String tanInputPath = "(//vc-main-container[@id='OTPContentContainer']//input[@autocomplete='one-time-code' or @type='text' or not(@type)])[1]";
         String submitTanPath = "//button[@id='btn-NextButton']";
         boolean retryInput = false;
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");

         try {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Gefundene Abfrage mit xPathExpression des "
                  + tanArt
                  + "-Verfahren: "
                  + wait2.until(ExpectedConditions.presenceOfElementLocated(By.xpath(detectTANformPath)))
            );
            Logger.debug("[WebSync:Barclays] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");

            do {
               String secText = seleniumWebDriver.findElement(By.xpath("(" + secTextPath + ")[1]")).getText().trim();
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-barclaysvisa.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:Barclays] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               WebElement tanInput = seleniumWebDriver.findElement(By.xpath(tanInputPath));
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.sendKeys(new CharSequence[]{userTanInput});
               WebElement submitTan = seleniumWebDriver.findElement(By.xpath(submitTanPath));
               jse.executeScript("arguments[0].scrollIntoView(true);", new Object[]{submitTan});

               try {
                  // Fork 1.0.24: Im unsichtbaren Fenster verdeckt die Fußzeile den Knopf „Weiter“ (Issue #42)
                  Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, submitTan);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               Thread.sleep(1000L);
               String pageAfter2FLoginResponse = seleniumWebDriver.getPageSource();

               try {
                  WebUtils_Kk.checkSeleniumResponseHasError(
                     pageAfter2FLoginResponse, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               // Fork 1.0.25: Die TAN-Maske bleibt stehen, bis die Bank die TAN geprüft hat. Bisher fragte der Abruf
               // nach wenigen Sekunden erneut, obwohl die TAN angenommen war (Issue #42).
               retryInput = !Formularfelder.verschwindet(seleniumWebDriver, By.xpath(detectTANformPath), Formularfelder.TAN_PRUEFUNG);
               if (retryInput) {
                  try {
                     WebUtils_Kk.checkSeleniumResponseHasError(seleniumWebDriver.getPageSource(), seleniumWebDriver);
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception(error.getMessage());
                  }
               }
            } while (retryInput);
         } catch (TimeoutException noSecondSec) {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Sicherheitsverfahren '"
                  + tanArt
                  + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
                  + noSecondSec.getMessage()
            );
         }

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//input[@id='UserName-field' or @id='Password-field']"));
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
            "[WebSync:Barclays] "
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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(7L));

      try {
         try {
            Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.xpath("(//button[@id='btn-LogoutButtonText'])[1]"))); // Fork 1.0.24: Issue #42
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:Barclays] " + getLogMethod + "Abmelden bestätigen durch JA klicken ... ");

         try {
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(2000L);

            try {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("button[id=btn-NextButton][aria-label=Ja]")));
               Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.cssSelector("button[id=btn-NextButton][aria-label=Ja]"))); // Fork 1.0.24: Issue #42
            } catch (NoSuchElementException isEng) {
               wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector("button[id=btn-NextButton][aria-label=Yes]")));
               Formularfelder.klickeAuchVerdeckt(seleniumWebDriver, seleniumWebDriver.findElement(By.cssSelector("button[id=btn-NextButton][aria-label=Yes]"))); // Fork 1.0.24: Issue #42
            }
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.debug("[WebSync:Barclays] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
         String postLogoutPage = seleniumWebDriver.getPageSource();

         try {
            WebUtils_Kk.checkSeleniumResponseHasError(postLogoutPage, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         String successLogoutXpath = "//*[contains(.,'Sie haben sich ausgeloggt') or contains(.,'Sie haben sich erfolgreich ausgeloggt') or contains(.,'You have successfully logged out')]";

         try {
            Logger.debug(
               "[WebSync:Barclays] "
                  + getLogMethod
                  + "Gefundene Logout-Bestätigung: "
                  + wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath(successLogoutXpath)))
            );
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPage);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         } catch (Exception error) {
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         Logger.info("[WebSync:Barclays] " + getLogMethod + "Logout bei der '" + "Barclays Bank Ireland PLC Hamburg" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:Barclays] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
