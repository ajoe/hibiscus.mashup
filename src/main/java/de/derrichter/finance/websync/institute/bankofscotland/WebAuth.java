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
      WebDriverWait wait = new WebDriverWait(seleniumWebDriver, Duration.ofSeconds(30L));

      try {
         Logger.info(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "BankOfScotland"
               + "-Login aufrufen ... (GET "
               + "https://banking.bankofscotland.de/eBankingClient/pages/login/login.jsf#login"
               + ")"
         );

         try {
            seleniumWebDriver.get("https://banking.bankofscotland.de/eBankingClient/pages/login/login.jsf#login");
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug(
               "[WebSync:BankOfScotland] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode()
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
            wait.until(ExpectedConditions.presenceOfElementLocated(By.id("contentForm:Benutzerkennung")));
            WebElement inputUser = seleniumWebDriver.findElement(By.id("contentForm:Benutzerkennung"));
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "inputUser: " + inputUser);
            inputUser.sendKeys(new CharSequence[]{responseLogin});
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Fehler beim Setzen des Login-Feld inputUser (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            SeleniumUtils.clickElementHandleErrors(
               seleniumWebDriver,
               "submitContinue",
               "//a[contains(@class,'btn-submit')]",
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
         String pageLogin2Response = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageLogin2Response, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         try {
            WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//div[contains(.,'dass nur Sie Ihren neuen Benutzernamen erhalten')]"));
            isSelfException = true;
            throw new Exception(
               "Bitte identifizieren Sie sich manuell im Online-Banking per mTAN und erstellen zuerst Ihren neuen Benutzernamen. So stellen wir sicher, dass nur Sie Ihren neuen Benutzernamen erhalten."
            );
         } catch (TimeoutException | NoSuchElementException ignored) {
            try {
               WebElement checkLoginField = seleniumWebDriver.findElement(
                  By.xpath("//div[contains(.,'Der von Ihnen eingegebene Benutzername ist leider nicht mehr g')]")
               );
               String formErrorText = "Der von Ihnen eingegebene Benutzername ist leider nicht mehr gültig. Sie haben Ihren neuen Benutzernamen beim 1. Login per SMS erhalten.";
               WebDialogs.warn("Meldung der Bank of Scotland:\n\n\n" + formErrorText, "institutlogo-bankofscotland.png");
               isSelfException = true;
               throw new Exception(formErrorText);
            } catch (TimeoutException | NoSuchElementException ignored2) {
               try {
                  wait.until(ExpectedConditions.presenceOfElementLocated(By.id("contentForm:password")));
                  WebElement inputPasswort = seleniumWebDriver.findElement(By.id("contentForm:password"));
                  Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "inputPasswort: " + inputPasswort);
                  inputPasswort.sendKeys(new CharSequence[]{responsePassword});
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(
                     "Fehler beim Setzen des Login-Feld inputPasswort (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                        + ExceptionUtils.getStackTrace(error)
                  );
               }

               try {
                  SeleniumUtils.clickElementHandleErrors(
                     seleniumWebDriver,
                     "submitContinue",
                     "//a[contains(@class,'btn-submit')]",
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
               pageLogin2Response = seleniumWebDriver.getPageSource();

               try {
                  WebUtils.checkSeleniumResponseHasError(
                     pageLogin2Response, seleniumWebDriver
                  );
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception(error.getMessage());
               }

               try {
                  WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//div[contains(.,'Ihr Zugang ist gesperrt')]"));
                  isSelfException = true;
                  throw new Exception(
                     "Wir haben Ihren Zugang aufgrund von drei Passwort bzw. mTAN Eingaben gesperrt. Entsperren Sie Ihren Zugang jetzt online."
                  );
               } catch (TimeoutException | NoSuchElementException ignored3) {
                  seleniumWebDriver = WebUtils.checkForMTAN(seleniumWebDriver);

                  try {
                     WebElement checkLoginField = seleniumWebDriver.findElement(By.xpath("//form[@action='/eBankingClient/pages/login/login.jsf']"));
                     isSelfException = true;
                     throw new Exception(
                        "Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum"
                     );
                  } catch (TimeoutException | NoSuchElementException ignored4) {
                     return seleniumWebDriver;
                  }
               }
            }
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         }

         Logger.error(
            "[WebSync:BankOfScotland] "
               + getLogMethod
               + "Fehlermeldung/Exception des Systems:\n"
               + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
         );
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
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
               "Fehler beim Setzen des Inputs der Sicherheitsfrage (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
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
                  "Fehler beim Lesen der Sicherheitsfrage (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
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
               "Fehler beim setzen der Sicherheitsfrage im Feld (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         WebElement submitSecAnswer;

         try {
            submitSecAnswer = seleniumWebDriver.findElement(By.name("fldGO"));
            Logger.debug("[WebSync:BankOfScotland] " + getLogMethod + "submitSecAnswer: " + submitSecAnswer);
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Formulars für Sicherheitsabfrage oder des Button (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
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
         throw new Exception("Die Security-Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum");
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
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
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
