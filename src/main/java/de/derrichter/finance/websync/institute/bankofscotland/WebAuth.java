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
package de.derrichter.finance.websync.institute.bankofscotland;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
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
   // Fork 1.0.20: Anmeldung im neuen Banking (Issue #38), die bisherige Anmeldeseite gibt es nicht mehr
   public static WebDriver loginWithSelenium(
      String responseLogin,
      String responsePassword,
      WebDriver seleniumWebDriver,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";

      try {
         Logger.info("[WebSync:BankOfScotland] " + getLogMethod + "BankOfScotland-Login aufrufen ... (GET " + NeueAnmeldung.BASIS + ")");
         new NeueAnmeldung(seleniumWebDriver, NeueAnmeldung.BASIS, WebAuth::frageMtan).anmelden(responseLogin, responsePassword);
         return seleniumWebDriver;
      } catch (Exception error) {
         Logger.error(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception(String.valueOf(error.getMessage()).replace(responseLogin, "*******").replace(responsePassword, "*******"));
      }
   }

   private static String frageMtan(String text) throws Exception {
      try {
         return WebDialogs.askTAN("mobileTAN", text, "institutlogo-bankofscotland.png");
      } catch (OperationCanceledException abbruch) {
         throw new Exception("Abbruch der mobileTAN-Eingabe durch Benutzer (OperationCanceledException)", abbruch);
      }
   }

   public static String loginQuestionGetWithSelenium(
      WebDriver seleniumWebDriver
   ) throws Exception {
      String getLogMethod = "[WebLoginQuestionGet] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "Login-Pagetitle Phase #2: " + seleniumWebDriver.getTitle());
         wait.until(ExpectedConditions.presenceOfElementLocated(By.name("frmmain")));
         if (!seleniumWebDriver.getTitle().equals("Security Question")
            && !seleniumWebDriver.getPageSource().contains("Bitte beantworten Sie die folgende Sicherheitsfrage")) {
            return null;
         }

         Logger.debug(
            "[WebSync:BankOfScotland] " + getLogMethod + "Seite 'Sicherheitsfrage' (Titel 'Security Question' oder Frage-Text) scheinbar erhalten"
         );

         WebElement htmlTableDataInput;

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.name("fldquestion1")));
            htmlTableDataInput = seleniumWebDriver.findElement(By.name("fldquestion1"));
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "htmlTableDataInput: " + htmlTableDataInput);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Inputs der Sicherheitsfrage (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         if (htmlTableDataInput != null) {
            String formtextQuestion;

            try {
               formtextQuestion = htmlTableDataInput.getDomAttribute("value");
               Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "formtextQuestion: " + formtextQuestion);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Fehler beim Lesen der Sicherheitsfrage (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                     + ExceptionUtils.getStackTrace(error)
               );
            }

            return formtextQuestion;
         } else {
            isSelfException = true;
            throw new Exception("Kein Auslesen der Sicherheitsfrage möglich");
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:BankOfScotland] " + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static WebDriver loginQuestionSetWithSelenium(
      String ResponseAnswer, WebDriver seleniumWebDriver
   ) throws Exception {
      String getLogMethod = "[WebLoginQuestionSet] ";
      boolean isSelfException = false;
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(10L));

      try {
         try {
            WebElement inputSecAnswer = seleniumWebDriver.findElement(By.id("answer"));
            inputSecAnswer.sendKeys(new CharSequence[]{ResponseAnswer});
            Thread.sleep(1000L);
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim setzen der Sicherheitsfrage im Feld (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         WebElement submitSecAnswer;

         try {
            submitSecAnswer = seleniumWebDriver.findElement(By.name("fldGO"));
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "submitSecAnswer: " + submitSecAnswer);
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Formulars für Sicherheitsabfrage oder des Button (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "click the submit-answer button ...");
            submitSecAnswer.click();
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Thread.sleep(3000L);
            Logger.debug(
               "[WebSync:BankOfScotland] " + getLogMethod + "page after secquestion: current webdriver hash: " + seleniumWebDriver.hashCode()
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            seleniumWebDriver.switchTo().defaultContent();
            wait.until(ExpectedConditions.frameToBeAvailableAndSwitchToIt("frame_txn"));
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.trace(
               "[WebSync:BankOfScotland] "
                  + getLogMethod
                  + "frameToBeAvailableAndSwitchToIt(\"frame_txn\") war erfolgreich und somit wurde zum Frame gewechselt"
            );
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "frameToBeAvailableAndSwitchToIt(\"frame_txn\") hatte kein Ergebnis!");
         }

         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.name("frmmain")));
         } catch (TimeoutException | NoSuchElementException notFounderr) {
            Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "findElement(By.name(\"frmmain\") hatte kein Ergebnis!");
         }

         Logger.debug(
            "[WebSync:BankOfScotland] " + getLogMethod + "after login phase#2: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
         );
         String pageContentResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageContentResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         if (!pageContentResponse.contains("name=\"frame_txn\" id=\"frame_txn\" src=\"ENVLogin.jsp\"")
            && !pageContentResponse.contains("Bitte beantworten Sie die folgende Sicherheitsfrage")) {
            return seleniumWebDriver;
         }

         isSelfException = true;
         throw new Exception("Die Security-Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT);
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:BankOfScotland] " + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   public static String loginSessionID(WebDriver seleniumWebDriver) throws Exception {
      String getLogMethod = "[WebLoginSessionID] ";
      Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "getSessionID: SessionMessage: " + seleniumWebDriver);
      String sessionXML = seleniumWebDriver.getPageSource();
      int sessionIndexStart = sessionXML.indexOf("idsession");
      int sessionIndexEnd = sessionXML.indexOf("\n", sessionIndexStart);
      Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "getSessionID: SessionIndex: " + sessionIndexStart);
      if (sessionIndexStart == -1) {
         WebUtils.checkSeleniumResponseHasError(sessionXML, seleniumWebDriver);
         return null;
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(sessionXML)) {
         throw new Exception("Der SessionXML-String ist leer oder null");
      }

      String sessionID = StringCharUtils.shrinkString(sessionXML.substring(sessionIndexStart, sessionIndexEnd));
      sessionID = sessionID.replace("var", "");
      sessionID = sessionID.replace("idsession", "");
      sessionID = sessionID.replace("=", "");
      sessionID = sessionID.replaceAll("'", "");
      sessionID = sessionID.replaceAll(";", "");
      sessionID = sessionID.replaceAll(" ", "");
      Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "Ausgelesene SessionID zum weiterem Funktionsaufruf: " + sessionID);
      return sessionID;
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;

      try {
         String logoutButtonPath = "//a[contains(@data-wt,'logout')]";

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "logoutButton",
               logoutButtonPath,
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

         Thread.sleep(2000L);
         String postLogoutPageXML = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(postLogoutPageXML, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         if (!postLogoutPageXML.contains("Erfolgreich abgemeldet") && !postLogoutPageXML.contains("abgemeldet</h1>")) {
            Logger.trace("[WebSync:BankOfScotland] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         }

         Logger.info("[WebSync:BankOfScotland] " + getLogMethod + "Logout bei der '" + "Bank of Scotland" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:BankOfScotland] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
