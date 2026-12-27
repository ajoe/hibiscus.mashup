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
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.util.Set;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.json.JSONArray;
import org.json.JSONObject;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.NoSuchElementException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

// Fork 1.0.23: C24 Bank mit QR-Code Login und Session-Persistenz
public class WebAuth {
   private static final String SESSION_STATE_FILE_PREFIX = "c24-session-";
   private static final String SESSION_STATE_FILE_SUFFIX = ".json";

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
      try {
         Path statePath = getSessionStatePath(kontoId);
         if (!Files.exists(statePath)) {
            Logger.debug("[WebSync:C24] Keine gespeicherte Session gefunden: " + statePath);
            return;
         }

         String jsonContent = Files.readString(statePath);
         JSONObject sessionState = new JSONObject(jsonContent);
         JSONArray cookies = sessionState.optJSONArray("cookies");

         if (cookies == null || cookies.length() == 0) {
            Logger.debug("[WebSync:C24] Session-State enthält keine Cookies");
            return;
         }

         // Navigiere zur Banking-URL um Cookies setzen zu können
         seleniumWebDriver.get(InstitutOptions.LOGIN_URL);

         for (int i = 0; i < cookies.length(); i++) {
            JSONObject cookieObj = cookies.getJSONObject(i);
            java.util.Date expiryDate = cookieObj.has("expiry")
               ? new java.util.Date(cookieObj.getLong("expiry") * 1000)
               : null;
            Cookie cookie = new Cookie(
               cookieObj.getString("name"),
               cookieObj.getString("value"),
               cookieObj.has("domain") ? cookieObj.getString("domain") : null,
               cookieObj.has("path") ? cookieObj.getString("path") : "/",
               expiryDate,
               cookieObj.has("secure") && cookieObj.getBoolean("secure"),
               cookieObj.has("httpOnly") && cookieObj.getBoolean("httpOnly")
            );
            seleniumWebDriver.manage().addCookie(cookie);
         }

         // Reload um die Session zu testen
         seleniumWebDriver.get(InstitutOptions.LOGIN_URL);
         Logger.info("[WebSync:C24] Session-State geladen von: " + statePath);
      } catch (Exception e) {
         Logger.warn("[WebSync:C24] Fehler beim Laden des Session-States: " + e.getMessage());
      }
   }

   /**
    * Speichert den aktuellen Session-State (Cookies) des Browsers.
    * @param seleniumWebDriver Der WebDriver
    * @param kontoId Die Kontonummer oder IBAN als eindeutiger Identifier
    */
   public static void saveSessionState(WebDriver seleniumWebDriver, String kontoId) {
      try {
         Set<Cookie> cookies = seleniumWebDriver.manage().getCookies();
         JSONObject sessionState = new JSONObject();
         JSONArray cookieArray = new JSONArray();

         for (Cookie cookie : cookies) {
            JSONObject cookieObj = new JSONObject();
            cookieObj.put("name", cookie.getName());
            cookieObj.put("value", cookie.getValue());
            String domain = cookie.getDomain();
            if (domain != null) {
               cookieObj.put("domain", domain);
            }
            String path = cookie.getPath();
            if (path != null) {
               cookieObj.put("path", path);
            }
            java.util.Date expiry = cookie.getExpiry();
            if (expiry != null) {
               cookieObj.put("expiry", expiry.getTime() / 1000);
            }
            cookieObj.put("secure", cookie.isSecure());
            cookieObj.put("httpOnly", cookie.isHttpOnly());
            cookieArray.put(cookieObj);
         }

         sessionState.put("cookies", cookieArray);

         Path statePath = getSessionStatePath(kontoId);
         Path parentDir = statePath.getParent();
         if (parentDir != null) {
            Files.createDirectories(parentDir);
         }
         Files.writeString(statePath, sessionState.toString());
         Logger.info("[WebSync:C24] Session-State gespeichert unter: " + statePath);
      } catch (Exception e) {
         Logger.warn("[WebSync:C24] Fehler beim Speichern des Session-States: " + e.getMessage());
      }
   }

   /**
    * Löscht den gespeicherten Session-State.
    * @param kontoId Die Kontonummer oder IBAN als eindeutiger Identifier
    */
   public static void deleteSessionState(String kontoId) {
      try {
         Path statePath = getSessionStatePath(kontoId);
         if (Files.exists(statePath)) {
            Files.delete(statePath);
            Logger.info("[WebSync:C24] Session-State gelöscht: " + statePath);
         }
      } catch (Exception e) {
         Logger.warn("[WebSync:C24] Fehler beim Löschen des Session-States: " + e.getMessage());
      }
   }

   private static Path getSessionStatePath(String kontoId) {
      // Fork 1.0.22: Statt SysUtils.getWorkingDir (aus hibiscus.mashup) direkt Jameica-WorkDir verwenden
      String workPath = Application.getConfig().getWorkDir();
      // Kontonummer/IBAN bereinigen: nur alphanumerische Zeichen, sonst "default"
      String safeKontoId = kontoId != null && !kontoId.isBlank() ? kontoId.replaceAll("[^a-zA-Z0-9]", "") : "default";
      if (safeKontoId.isEmpty()) {
         safeKontoId = "default";
      }
      return Paths.get(workPath, SESSION_STATE_FILE_PREFIX + safeKontoId + SESSION_STATE_FILE_SUFFIX);
   }
}
