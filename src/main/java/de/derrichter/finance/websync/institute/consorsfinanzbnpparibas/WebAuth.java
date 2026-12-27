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
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlForm;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;

public class WebAuth {
   public static HtmlPage loginWithHTMLUnit(
      String responseLogin,
      String responsePassword,
      WebClient syncWebClient,
      String Unterkonto
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      HtmlPage pageLogin = null;
      DomElement submitLogin = null;
      HtmlPage postLoginPage = null;
      String pageLoginXML = null;
      String postLoginXML = null;

      try {
         Logger.info(
            "[WebSync:ConsorsFinanz] "
               + getLogMethod
               + "[WebLogin] DAB-Bank-Login aufrufen ... (GET "
               + "https://olb.consorsfinanz.de/web/homebanking/home"
               + ")"
         );

         try {
            pageLogin = (HtmlPage)syncWebClient.getPage("https://olb.consorsfinanz.de/web/homebanking/home");
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "[WebLogin] pageLogin: " + pageLogin);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (pageLogin == null) {
            throw new Exception("Die Login-Seite konnte nicht aufgerufen werden!");
         }

         pageLoginXML = pageLogin.asXml();

         try {
            WebUtils.checkHTMLUnitResponseHasError(pageLoginXML, pageLogin);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         try {
            HtmlInput usernameField = (HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginForm:handle')]");
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "[WebLogin] usernameField: " + usernameField);
            usernameField.setValue(responseLogin);
            // Fork 1.0.20: Passwortfeld statt noch einmal Kontonummer, sonst stand das Passwort im Feld der Kontonummer
            HtmlInput passwordField = (HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginForm:password')]");
            passwordField.setValue(responsePassword);
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "[WebLogin] passwordField: " + passwordField);
            submitLogin = (DomElement)pageLogin.getFirstByXPath("//button[contains(.,'Anmelden')]");
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.info("[WebSync:ConsorsFinanz] " + getLogMethod + "[WebLogin] Login-Form wird abgesendet ...");

         try {
            DomElement fakeSubmitCC = pageLogin.createElement("button");
            fakeSubmitCC.setAttribute("type", "submit");
            HtmlForm formLogin = (HtmlForm)pageLogin.getFirstByXPath("//form[contains(@id,'loginForm')]");
            formLogin.appendChild(fakeSubmitCC);
            postLoginPage = (HtmlPage)fakeSubmitCC.click();
            syncWebClient.waitForBackgroundJavaScript(50000L);
            Thread.sleep(3000L);
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "[WebLogin] postLoginPage: " + postLoginPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (postLoginPage == null) {
            throw new Exception("Die Login-Folgeseite konnte nicht aufgerufen werden!");
         }

         postLoginXML = postLoginPage.asXml();

         try {
            WebUtils.checkHTMLUnitResponseHasError(postLoginXML, postLoginPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (postLoginXML.contains("loginForm:handle") && postLoginXML.contains("loginForm:password")) {
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. " + EntwicklerHinweis.TEXT);
         } else {
            return postLoginPage;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage().replace(responseLogin, "*******").replace(responsePassword, "*******"));
         } else {
            throw new Exception(
               "Fehlermeldung des Systems: " + ExceptionUtils.getStackTrace(error).replace(responseLogin, "*******").replace(responsePassword, "*******")
            );
         }
      }
   }

   public static void logout(
      WebClient syncWebClient, String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogout] ";
      boolean isSelfException = false;

      try {
         String logoutURL = null;
         logoutURL = "https://olb.consorsfinanz.de/c/portal/logout";
         HtmlPage postLogoutPage = null;
         String postLogoutPageXML = null;
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "GET: " + logoutURL);

         try {
            postLogoutPage = (HtmlPage)syncWebClient.getPage(logoutURL);
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "PostLogoutPage: " + postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         postLogoutPageXML = postLogoutPage.asXml();

         try {
            WebUtils.checkHTMLUnitResponseHasError(postLogoutPageXML, postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (!postLogoutPageXML.contains("Sie haben sich erfolgreich abgemeldet")
            && !postLogoutPageXML.contains("Abmeldung erfolgreich")
            && !postLogoutPageXML.contains("Herzlich willkommen!")) {
            Logger.trace("[WebSync:ConsorsFinanz] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         }

         Logger.info("[WebSync:ConsorsFinanz] " + getLogMethod + "Logout bei der '" + "Consors Finanz BNP Paribas S.A." + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:ConsorsFinanz] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
