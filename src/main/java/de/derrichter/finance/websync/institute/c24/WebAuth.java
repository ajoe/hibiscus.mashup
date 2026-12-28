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
package de.derrichter.finance.websync.institute.c24;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import java.time.Duration;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

// Fork 1.0.23: C24 Bank mit QR-Code Login (Session-Persistenz deaktiviert aus Sicherheitsgründen)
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

      try {
         Logger.info("[WebSync:C24] " + getLogMethod + "C24-Login aufrufen ... (GET " + InstitutOptions.LOGIN_URL + ")");

         try {
            seleniumWebDriver.get(InstitutOptions.LOGIN_URL);
            SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
            Logger.debug("[WebSync:C24] " + getLogMethod + "loginpage: current webdriver hash: " + seleniumWebDriver.getWindowHandle().hashCode());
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

         // Prüfe ob bereits eingeloggt (z.B. durch Session)
         try {
            wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'Überweisung')]")));
            Logger.info("[WebSync:C24] " + getLogMethod + "Bereits eingeloggt (Session aktiv)");
            saveSessionState(seleniumWebDriver, optionalOptions);
            return seleniumWebDriver;
         } catch (TimeoutException | NoSuchElementException notLoggedIn) {
            // Nicht eingeloggt, warte auf QR-Code
         }

         // C24 verwendet QR-Code Login über Banking-App
         WebProgressMonitor.log("Bitte scannen Sie den QR-Code mit Ihrer C24 Banking-App und geben Sie die 6-stellige PIN ein...");
         Logger.info("[WebSync:C24] " + getLogMethod + "Warte auf QR-Code Login...");

         // Warte auf das Dashboard nach erfolgreichem Login
         WebProgressMonitor.log("Warte auf Bestätigung in der C24 Banking-App...");
         Logger.info("[WebSync:C24] " + getLogMethod + "Warte auf Login-Bestätigung in der App...");

         try {
            WebDriverWait wait2Min = new WebDriverWait(seleniumWebDriver, Duration.ofMinutes(2));
            wait2Min.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//*[contains(.,'Überweisung')]")));
            Logger.info("[WebSync:C24] " + getLogMethod + "Login erfolgreich - Dashboard geladen");
            WebProgressMonitor.log("Login erfolgreich!");
            saveSessionState(seleniumWebDriver, optionalOptions);
         } catch (TimeoutException timeout) {
            isSelfException = true;
            throw new Exception("QR-Code Login Zeitüberschreitung. Bitte scannen Sie den QR-Code mit Ihrer C24 Banking-App und geben Sie die PIN ein. " + EntwicklerHinweis.TEXT);
         }

         SeleniumUtils.waitForPageLoading(seleniumWebDriver, WebUtils.LOADER_PATH, WebUtils.LOADER_TEXT, true);
         String pageAfterLoginResponse = seleniumWebDriver.getPageSource();

         try {
            WebUtils.checkSeleniumResponseHasError(pageAfterLoginResponse, seleniumWebDriver);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(error.getMessage());
         }

         // Prüfe ob Login-Seite noch angezeigt wird
         try {
            seleniumWebDriver.findElement(By.xpath("//*[contains(.,'QR-Code') or contains(.,'Login') or contains(.,'Anmelden')]"));
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz erfolgreichem Login noch immer angezeigt. Bitte prüfen Sie dies zuerst manuell Online. " + EntwicklerHinweis.TEXT);
         } catch (TimeoutException | NoSuchElementException ignored) {
            return seleniumWebDriver;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:C24] " + getLogMethod + "Fehlermeldung/Exception des Systems:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }

   public static void logoutWithSelenium(
      WebDriver seleniumWebDriver, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;

      try {
         Logger.info("[WebSync:C24] " + getLogMethod + "Abmelden aufrufen ... (" + InstitutOptions.LOGOUT_URL + ")");

         try {
            seleniumWebDriver.get(InstitutOptions.LOGOUT_URL);
            SeleniumUtils.waitForJSandJQueryToLoad(seleniumWebDriver);
            Logger.debug("[WebSync:C24] " + getLogMethod + "postLogoutPage: " + seleniumWebDriver);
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

         // Session-State nach Logout löschen
         deleteSessionState(optionalOptions);

         Logger.info("[WebSync:C24] " + getLogMethod + "Logout bei der 'C24 Bank' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:C24] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }

   /**
    * Lädt einen gespeicherten Session-State (Cookies) in den Browser.
    * @param seleniumWebDriver Der WebDriver
    * @param kontoId Die Kontonummer oder IBAN als eindeutiger Identifier
    */
   public static void loadSessionState(WebDriver seleniumWebDriver, String kontoId) {
      // Fork 1.0.23: Session-Persistenz deaktiviert - Cookies im Klartext sind ein Sicherheitsrisiko
      Logger.debug("[WebSync:C24] Session-Persistenz deaktiviert (Sicherheitsrisiko)");
   }

   /**
    * Speichert den aktuellen Session-State (Cookies) des Browsers.
    * @param seleniumWebDriver Der WebDriver
    * @param kontoId Die Kontonummer oder IBAN als eindeutiger Identifier
    */
   public static void saveSessionState(WebDriver seleniumWebDriver, String kontoId) {
      // Fork 1.0.23: Session-Persistenz deaktiviert - Cookies im Klartext sind ein Sicherheitsrisiko
      Logger.debug("[WebSync:C24] Session-Persistenz deaktiviert (Sicherheitsrisiko)");
   }

   /**
    * Löscht den gespeicherten Session-State.
    * @param kontoId Die Kontonummer oder IBAN als eindeutiger Identifier
    */
   public static void deleteSessionState(String kontoId) {
      // Fork 1.0.23: Session-Persistenz deaktiviert - nichts zu löschen
      Logger.debug("[WebSync:C24] Session-Persistenz deaktiviert");
   }
}
