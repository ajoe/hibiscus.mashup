/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.crossover.interact;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.derrichter.hibiscus.mashup.diagnose.Fehlerstelle;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.security.Wallet;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ProgressMonitor;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.net.http.HttpClient;
import java.rmi.RemoteException; // Fork 1.0.26
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;
import org.json.JSONObject;
import org.openqa.selenium.WebDriver;

public class Auth {
   protected static String currentUsername = null;
   protected static String currentPassword = null;
   protected static Map<String, String> PassCache = new HashMap<>();

   public static Entry<HttpClient, JSONObject> jsonLogin(
      Konto konto,
      ProgressMonitor monitor,
      Entry<HttpClient, JSONObject> mashupHttpJson,
      String institutAlias,
      String logo,
      String loginURL,
      Class<?> jsonAuth,
      String optionalOptions,
      int minPassLength,
      int maxPassLength
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String login_Benutzer = konto.getKundennummer();
         monitor.log("Authentifizierung mit nativer Java HTTP-Engine mit Anmeldekennung " + login_Benutzer.substring(0, 4) + "******* auf " + loginURL + " ...");
         String login_Passwort = getPasswort(konto, monitor, institutAlias, logo, minPassLength, maxPassLength);

         do {
            Class[] methodParameters = new Class[]{String.class, String.class, HttpClient.class, String.class};
            Method JsonLogin = jsonAuth.getMethod("getSession", methodParameters);

            try {
               mashupHttpJson = (Entry<HttpClient, JSONObject>)JsonLogin.invoke(
                  JsonLogin,
                  login_Benutzer,
                  login_Passwort,
                  mashupHttpJson.getKey(),
                  optionalOptions
               );
            } catch (InvocationTargetException terror) {
               isSelfException = true;
               throw new Exception("Authentifizierung mit nativer Java HTTP-Engine fehlgeschlagen! " + terror.getTargetException().getLocalizedMessage());
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Authentifizierung [Invoke] mit nativer Java HTTP-Engine fehlgeschlagen! " + ExceptionUtils.getStackTrace(error));
            }
         } while (mashupHttpJson == null);

         setPasswort(konto, monitor, institutAlias, login_Passwort);
         return mashupHttpJson;
      } catch (OperationCanceledException error) {
         throw new OperationCanceledException(error.getMessage());
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Exception bei Auth.Login! Stacktrace:", error);
         throw new Exception("Exception bei Auth.Login! Fehlernachricht: " + error.getMessage());
      }
   }

   private static String getPasswort(Konto konto, ProgressMonitor monitor, String institutAlias, String logo, int minPassLength, int maxPassLength) throws Exception {
      boolean isSelfException = false;

      try {
         String login_Benutzer = konto.getKundennummer();
         Wallet hibiscus_Wallet = Settings.getWallet();
         boolean hibiscus_cachePins = Settings.getCachePin();
         boolean hibiscus_storePins = Settings.getStorePin();
         String wallet_Alias = "mashup."
            + PasswortSchluessel.name(institutAlias) // Fork 1.0.22: gespeicherte Passwörter trotz neuer Banknamen finden
            + "."
            + StringCharUtils.createMD5Hash(konto.getBLZ() + "." + login_Benutzer);
         String login_Passwort = null;
         monitor.setPercentComplete(8);
         login_Passwort = "";
         if (hibiscus_cachePins) {
            login_Passwort = PassCache.get(wallet_Alias);
         } else {
            PassCache.put(wallet_Alias, "");
         }

         if (hibiscus_storePins) {
            if (hibiscus_Wallet.get(wallet_Alias) != null) {
               PassCache.put(wallet_Alias, hibiscus_Wallet.get(wallet_Alias).toString());
            }

            login_Passwort = PassCache.get(wallet_Alias);
         } else if (hibiscus_Wallet.get(wallet_Alias) != null) {
            hibiscus_Wallet.set(wallet_Alias, null);
         }

         try {
            if (StringCharUtils.isNullOrEmptyOrNothing(login_Passwort)) {
               String logUserString = login_Benutzer.substring(0, 3) + "*******";
               Logger.info("Passwort für Anmeldekennung " + logUserString + " wird abgefragt ...");
               login_Passwort = WebDialogs.askPIN(minPassLength, maxPassLength, logo);
            }
         } catch (OperationCanceledException err) {
            isSelfException = true;
            throw new OperationCanceledException(
               institutAlias + "-Login fehlgeschlagen! Passwort-Eingabe vom Benutzer abgebrochen (" + err.getClass().getSimpleName() + ")"
            );
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(institutAlias + "-Login fehlgeschlagen! " + ExceptionUtils.getStackTrace(error));
         }

         currentUsername = login_Benutzer;
         currentPassword = login_Passwort;
         return login_Passwort;
      } catch (OperationCanceledException error) {
         throw new OperationCanceledException(error.getMessage());
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Exception bei Auth.getPasswort! Stacktrace:", error);
         throw new Exception("Exception bei Auth.getPasswort! Fehlernachricht: " + error.getMessage());
      }
   }

   private static String setPasswort(Konto konto, ProgressMonitor monitor, String institutAlias, String login_Passwort) throws Exception {
      boolean isSelfException = false;

      try {
         String login_Benutzer = konto.getKundennummer();
         Wallet hibiscus_Wallet = Settings.getWallet();
         boolean hibiscus_cachePins = Settings.getCachePin();
         boolean hibiscus_storePins = Settings.getStorePin();
         Logger.debug("Einstellung von Hibiscus zum Passwort Zwischenspeichern ist: " + hibiscus_cachePins);
         Logger.debug("Einstellung von Hibiscus zu Passwort in Wallet speichern ist: " + hibiscus_storePins);
         String wallet_Alias = "mashup."
            + PasswortSchluessel.name(institutAlias) // Fork 1.0.22: gespeicherte Passwörter trotz neuer Banknamen finden
            + "."
            + StringCharUtils.createMD5Hash(konto.getBLZ() + "." + login_Benutzer);
         if (hibiscus_cachePins) {
            PassCache.put(wallet_Alias, login_Passwort);
         }

         if (hibiscus_storePins) {
            hibiscus_Wallet.set(wallet_Alias, login_Passwort);
         }

         return login_Passwort;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Exception bei Auth.setPasswort! Stacktrace:", error);
         throw new Exception("Exception bei Auth.setPasswort! Fehlernachricht: " + error.getMessage());
      }
   }

   public static HtmlPage htmlunitLogin(
      Konto konto,
      ProgressMonitor monitor,
      WebClient mashupWebClient,
      String institutAlias,
      String logo,
      String loginURL,
      Class<?> WebAuth,
      String optionalOptions,
      int minPassLength,
      int maxPassLength
   ) throws Exception {
      boolean isSelfException = false;
      String login_Benutzer = konto.getKundennummer();
      HtmlPage postLoginPage = null;
      monitor.log("Web-Login mit HTMLUnit-Engine mit Anmeldekennung " + login_Benutzer.substring(0, 4) + "******* auf " + loginURL + " ...");

      try {
         String login_Passwort = null;

         do {
            login_Passwort = getPasswort(konto, monitor, institutAlias, logo, minPassLength, maxPassLength);
            Class[] methodParameters = new Class[]{String.class, String.class, WebClient.class, String.class};
            Method WebLogin = WebAuth.getMethod("loginWithHTMLUnit", methodParameters);

            try {
               postLoginPage = (HtmlPage)WebLogin.invoke(
                  WebLogin, login_Benutzer, login_Passwort, mashupWebClient, optionalOptions
               );
            } catch (InvocationTargetException terror) {
               isSelfException = true;
               throw new Exception("Web-Login mit HTMLUnit fehlgeschlagen! " + terror.getTargetException().getLocalizedMessage());
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Web-Login [Invoke] mit HTMLUnit fehlgeschlagen! " + ExceptionUtils.getStackTrace(error));
            }
         } while (postLoginPage == null);

         setPasswort(konto, monitor, institutAlias, login_Passwort);
         return postLoginPage;
      } catch (OperationCanceledException error) {
         throw new OperationCanceledException(error.getMessage());
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Exception bei Auth.Login! Stacktrace:", error);
         throw new Exception("Exception bei Auth.Login! Fehlernachricht: " + error.getMessage());
      }
   }

   public static WebDriver seleniumLogin(
      Konto konto,
      ProgressMonitor monitor,
      WebDriver seleniumWebDriver,
      String institutAlias,
      String logo,
      String loginURL,
      Class<?> webAuth,
      String optionalOptions,
      int minPassLength,
      int maxPassLength
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String login_Benutzer = konto.getKundennummer();
         monitor.log("Web-Login mit Selenium-WebDriver-Engine mit Anmeldekennung " + login_Benutzer.substring(0, 4) + "******* auf " + loginURL + " ...");
         String login_Passwort = getPasswort(konto, monitor, institutAlias, logo, minPassLength, maxPassLength);

         do {
            Class[] methodParameters = new Class[]{String.class, String.class, WebDriver.class, String.class};
            Method WebLogin = webAuth.getMethod("loginWithSelenium", methodParameters);

            try {
               seleniumWebDriver = (WebDriver)WebLogin.invoke(
                  WebLogin, login_Benutzer, login_Passwort, seleniumWebDriver, optionalOptions
               );
            } catch (InvocationTargetException terror) {
               isSelfException = true;
               throw new Exception("Web-Login mit Selenium-WebDriver fehlgeschlagen! " + terror.getTargetException().getLocalizedMessage());
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Web-Login [Invoke] mit Selenium-WebDriver fehlgeschlagen! " + ExceptionUtils.getStackTrace(error));
            }
         } while (seleniumWebDriver == null);

         setPasswort(konto, monitor, institutAlias, login_Passwort);
         return seleniumWebDriver;
      } catch (OperationCanceledException error) {
         throw new OperationCanceledException(error.getMessage());
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Exception bei Auth.Login! Stacktrace:", error);
         throw new Exception("Exception bei Auth.Login! Fehlernachricht: " + error.getMessage());
      }
   }

   /** Fork 1.0.26: Für Banken, die nur die Kundenkennung und eine Freigabe in der App verlangen; merkt sich, was das Support-Paket schwärzt (Issue #75). */
   public static void ohnePasswort(Konto konto) throws RemoteException {
      currentUsername = konto.getKundennummer();
      currentPassword = currentUsername; // nicht leer, sonst scheitert das Schwärzen
   }

   public static void resetPassword(Konto konto, ProgressMonitor monitor, String institutAlias, String login_Benutzer) throws Exception {
      // Fork 1.0.19: Alle Institute rufen das nach einem Fehler auf, bevor sie sich abmelden. Nur hier ist die Seite noch zu sehen, an der es scheiterte
      Fehlerstelle.halteFest(konto, institutAlias);
      boolean isSelfException = false;

      try {
         Logger.info(
            "Passwort-Reset zur Anmeldekennung " + login_Benutzer.substring(0, 4) + "******* und Institut: " + institutAlias + " [" + konto.getBLZ() + "]"
         );
         Wallet hibiscus_Wallet = Settings.getWallet();
         boolean hibiscus_cachePins = Settings.getCachePin();
         boolean hibiscus_storePins = Settings.getStorePin();
         String wallet_Alias = "mashup."
            + PasswortSchluessel.name(institutAlias) // Fork 1.0.22: gespeicherte Passwörter trotz neuer Banknamen finden
            + "."
            + StringCharUtils.createMD5Hash(konto.getBLZ() + "." + login_Benutzer);
         if (hibiscus_cachePins) {
            PassCache.put(wallet_Alias, null);
         }

         if (hibiscus_storePins) {
            hibiscus_Wallet.set(wallet_Alias, null);

            for (int i = 0; i < 5; i++) {
               hibiscus_Wallet.set(wallet_Alias + ".SecQuestion." + i, null);
               hibiscus_Wallet.set(wallet_Alias + ".SecAnswer." + i, null);
            }
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("Fehlermeldung/Exception des Systems:", error);
         throw new Exception("Fehlermeldung des Systems: " + error.getMessage());
      }
   }
}
