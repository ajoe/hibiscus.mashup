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
package de.derrichter.finance.websync.institute.ikanobank;

import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlButton;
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
      HtmlButton submitLogin = null;
      HtmlPage postLoginPage = null;
      String pageLoginXML = null;
      String postLoginXML = null;

      try {
         Logger.info(
            "[WebSync:IkanoBank] "
               + getLogMethod
               + "IkanoBank"
               + "-Login aufrufen ... (GET "
               + "https://www.ikano-storeportal.de/plus-iss/iss/login.xhtml?prodCode=IB1DP&_ga=2.62082665.476520232.1520414199-2052144078.1481700067&&&&&&&&&&&&&&&&&&&&&&source=DE_Br_Brand&searchString=CjwKCAjwtuOlBhBREiwA7agf1iHrS4SgK9a_Rsb9PG2Osxx0CDX-PPKoLbm2Z9vTZKfJXgByU6rxLBoCRZIQAvD_BwE"
               + ")"
         );

         try {
            pageLogin = (HtmlPage)syncWebClient.getPage(
               "https://www.ikano-storeportal.de/plus-iss/iss/login.xhtml?prodCode=IB1DP&_ga=2.62082665.476520232.1520414199-2052144078.1481700067&&&&&&&&&&&&&&&&&&&&&&source=DE_Br_Brand&searchString=CjwKCAjwtuOlBhBREiwA7agf1iHrS4SgK9a_Rsb9PG2Osxx0CDX-PPKoLbm2Z9vTZKfJXgByU6rxLBoCRZIQAvD_BwE"
            );
            syncWebClient.waitForBackgroundJavaScript(10000L);
            Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "pageLogin: " + pageLogin);
            pageLoginXML = pageLogin.asXml();
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            WebUtils.checkResponse(pageLoginXML, pageLogin);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung der Bank: " + ExceptionUtils.getStackTrace(error));
         }

         try {
            boolean isUsername = false;

            try {
               float error = Float.parseFloat(responseLogin);
            } catch (NumberFormatException e) {
               isUsername = true;
            }

            if (!isUsername) {
               Logger.trace("[WebSync:IkanoBank] Benutzername ist eine reine Zahl also wohl Vertrags- oder Kartennummer");
               ((HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginTab:identificationNo')]")).setValue(responseLogin);
               ((HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginTab:agPassword')]")).setValue(responsePassword);
               submitLogin = (HtmlButton)pageLogin.getFirstByXPath("//button[contains(@id,'loginTab:submit_idNo')]");
            } else {
               Logger.info("[WebSync:IkanoBank] " + getLogMethod + "Tab wird gewechselt ...");

               try {
                  pageLogin = (HtmlPage)((HtmlAnchor)pageLogin.getFirstByXPath("//a[contains(@href,'loginTab:right')]")).click();
                  syncWebClient.waitForBackgroundJavaScript(10000L);
                  Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "pageLogin after tab-change: " + pageLogin);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               Logger.trace("[WebSync:IkanoBank] Benutzername enthält auch andere Zeichen also wohl Benutzername");
               pageLogin = (HtmlPage)((HtmlAnchor)pageLogin.getFirstByXPath("//a[contains(@href,'loginTab:right')]")).click();
               syncWebClient.waitForBackgroundJavaScript(3000L);
               ((HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginTab:userName')]")).setValue(responseLogin);
               ((HtmlInput)pageLogin.getFirstByXPath("//input[contains(@id,'loginTab:agPassword2')]")).setValue(responsePassword);
               submitLogin = (HtmlButton)pageLogin.getFirstByXPath("//button[contains(@id,'loginTab:submit_userName')]");
            }
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.)\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.info("[WebSync:IkanoBank] " + getLogMethod + "Login-Form wird abgesendet ...");

         try {
            postLoginPage = (HtmlPage)submitLogin.click();
            syncWebClient.waitForBackgroundJavaScript(10000L);
            Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "postLoginPage: " + postLoginPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (postLoginPage == null) {
            throw new Exception("Die Login-Folgeseite konnte nicht aufgerufen werden!");
         }

         postLoginXML = postLoginPage.asXml();

         try {
            WebUtils.checkResponse(postLoginXML, postLoginPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (postLoginXML.contains("action=\"/plus-iss/iss/login.jsf\"")) {
            isSelfException = true;
            throw new Exception("Die Loginseite wird trotz keinem bekannten Fehler noch immer angezeigt. Informieren Sie bitte den Entwickler im Forum");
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
         HtmlPage postLogoutPage = null;
         String postLogoutPageXML = null;
         HtmlAnchor logoutLinkButton = (HtmlAnchor)((HtmlPage)syncWebClient.getCurrentWindow().getEnclosedPage())
            .getFirstByXPath("((//div[@id='menuPanel:menu']//li)[last()])//a");
         Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "Click " + logoutLinkButton);

         try {
            postLogoutPage = (HtmlPage)logoutLinkButton.click();
            syncWebClient.waitForBackgroundJavaScript(5000L);
            Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "PostLogoutPage: " + postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         postLogoutPageXML = postLogoutPage.asXml();

         try {
            WebUtils.checkResponse(postLogoutPageXML, postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (!postLogoutPageXML.contains("Du wurdest erfolgreich abgemeldet")
            && !postLogoutPageXML.contains("Deine Anmeldung ist abgelaufen")
            && !postLogoutPageXML.contains("Bitte melde Dich erneut an")) {
            Logger.trace("[WebSync:IkanoBank] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; Bitte den Entwickler im Forum informieren. Danke für Ihre Mithilfe.");
         }

         Logger.info("[WebSync:IkanoBank] " + getLogMethod + "Logout bei der '" + "Ikano Bank AB (publ)" + "' war erfolgreich");
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:IkanoBank] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
