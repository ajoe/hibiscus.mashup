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
package de.derrichter.finance.websync.institute.dabbnpparibas;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlForm;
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
      HtmlAnchor submitLogin = null;
      HtmlPage postLoginPage = null;
      String pageLoginXML = null;
      String postLoginXML = null;

      try {
         Logger.info(
            "[WebSync:DAB] " + getLogMethod + "[WebLogin] DAB-Bank-Login aufrufen ... (GET " + "https://b2b.dab-bank.de/Tradingcenter/" + ")"
         );

         try {
            pageLogin = (HtmlPage)syncWebClient.getPage("https://b2b.dab-bank.de/Tradingcenter/");
            Logger.debug("[WebSync:DAB] " + getLogMethod + "[WebLogin] pageLogin: " + pageLogin);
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

         HtmlForm formLogin;

         try {
            formLogin = pageLogin.getFormByName("b3login");
            Logger.debug("[WebSync:DAB] " + getLogMethod + "[WebLogin] formLogin: " + formLogin);
            formLogin.getInputByName("accessNumber").setValue(responseLogin);
            formLogin.getInputByName("identifier").setValue(responsePassword);
            submitLogin = (HtmlAnchor)formLogin.getFirstByXPath("//a[@id='login_bt']");
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.info("[WebSync:DAB] " + getLogMethod + "[WebLogin] Login-Form wird abgesendet ...");

         try {
            DomElement FakeSubmitCC = pageLogin.createElement("button");
            FakeSubmitCC.setAttribute("type", "submit");
            formLogin.appendChild(FakeSubmitCC);
            postLoginPage = (HtmlPage)FakeSubmitCC.click();
            Logger.debug("[WebSync:DAB] " + getLogMethod + "[WebLogin] postLoginPage: " + postLoginPage);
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

         try {
            postLoginPage = WebUtils.checkTANRequest(syncWebClient, postLoginPage);
            postLoginPage = WebUtils.checkForMTAN(syncWebClient, postLoginPage);
            postLoginPage = WebUtils.checkForQRTAN(syncWebClient, postLoginPage);
         } catch (Exception tanError) {
            isSelfException = true;
            throw new Exception(tanError.getMessage());
         }

         if (postLoginXML.contains("Identifier ändern") && postLoginXML.contains("Der neue Identifier muss")) {
            isSelfException = true;
            throw new Exception("Vergabe eines neuen Identifier notwendig. Loggen Sie sich im Online-Banking ein um dies zu erledigen");
         } else if (postLoginXML.contains("action=\"b3SecurityLoginCheck.xhtml")
            && postLoginXML.contains("name=\"b3login\"")
            && postLoginXML.contains("id=\"b3loginform\"")) {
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
         logoutURL = "https://b2b.dab-bank.de/Tradingcenter/Depot/Depotuebersicht/securityLogoff.xhtml";
         HtmlPage postLogoutPage = null;
         String postLogoutPageXML = null;
         Logger.debug("[WebSync:DAB] " + getLogMethod + "GET: " + logoutURL);

         try {
            postLogoutPage = (HtmlPage)syncWebClient.getPage(logoutURL);
            Logger.debug("[WebSync:DAB] " + getLogMethod + "PostLogoutPage: " + postLogoutPage);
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
            && !postLogoutPageXML.contains("Vielen Dank für Ihren Besuch")) {
            Logger.trace("[WebSync:DAB] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         }

         Logger.info("[WebSync:DAB] " + getLogMethod + "Logout bei der '" + "DAB BNP Paribas S.A." + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:DAB] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
