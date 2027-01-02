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
import de.willuhn.logging.Logger;
import java.util.List;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.WebWindow;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlButton;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;

public class WebAuth_Tg {
   public static HtmlPage loginWithHTMLUnit(
      String responseLogin,
      String responsePassword,
      WebClient syncWebClient,
      String optionalOptions
   ) throws Exception {
      String getLogMethod = "[WebLogin] ";
      boolean isSelfException = false;
      HtmlPage pageLogin = null;
      HtmlButton submitLogin = null;
      HtmlPage postLoginPage = null;
      String pageLoginXML = null;
      String postLoginXML = null;

      try {
         // Fork 1.0.19: neue Adresse, die alte leitet nur noch weiter (Issue #35)
         Logger.info("[WebSync:Barclays] " + getLogMethod + "BarclaysBank-Login aufrufen ... (GET " + "https://tagesgeld.easybank.de/" + ")");

         try {
            pageLogin = (HtmlPage)syncWebClient.getPage("https://tagesgeld.easybank.de/");
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "pageLogin: " + pageLogin);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (pageLogin == null) {
            throw new Exception("Die Login-Seite konnte nicht aufgerufen werden!");
         }

         pageLoginXML = pageLogin.asXml();

         try {
            WebUtils_Tg.checkResponse(pageLoginXML, pageLogin);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         try {
            // Fork 1.0.5: aus Nightly 0.9.83 übernommen – Felder direkt über den Namen statt über das Formular setzen
            pageLogin.<DomElement>getElementByName("login[b_usr]").setAttribute("value", responseLogin);
            pageLogin.<DomElement>getElementByName("login[b_pwd]").setAttribute("value", responsePassword);
            submitLogin = (HtmlButton)pageLogin.getFirstByXPath("//button[@type='Submit']");
         } catch (Exception error) {
            throw new Exception(
               "Fehler beim Setzen des Login-Formulars oder der Felder (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.info("[WebSync:Barclays] " + getLogMethod + "Login-Form wird abgesendet ...");

         try {
            postLoginPage = (HtmlPage)submitLogin.click();
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "postLoginPage: " + postLoginPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (postLoginPage == null) {
            throw new Exception("Die Login-Folgeseite konnte nicht aufgerufen werden!");
         }

         postLoginXML = postLoginPage.asXml();

         try {
            WebUtils_Tg.checkResponse(postLoginXML, postLoginPage);
         } catch (Exception error) {
            if (error.getMessage().equals("BarclaysBankAccountUnlocked")) {
               return null;
            }

            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (postLoginXML.contains("name=\"login[b_usr]\"") && postLoginXML.contains("name=\"login[b_pwd]\"")) {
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
      boolean isHtmlPage = false;

      try {
         List<WebWindow> webWindowArray = syncWebClient.getWebWindows();

         for (int a = 0; a < webWindowArray.size(); a++) {
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "offenes Web-Fenster #" + a + ": " + webWindowArray.get(a));
         }

         Page currentPage = syncWebClient.getWebWindows().get(0).getTopWindow().getEnclosedPage();
         if (currentPage.isHtmlPage()) {
            isHtmlPage = true;
         } else {
            int Versuche = 0;

            do {
               if (Versuche == 0) {
                  Logger.warn(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "Aktuell geladene Seite ist keine HtmlPage sondern '"
                        + currentPage.toString()
                        + "'; Versuche Back-Sprung ..."
                  );
               }

               syncWebClient.getWebWindows().get(0).getHistory().back();
               syncWebClient.waitForBackgroundJavaScript(5000L);
               currentPage = syncWebClient.getCurrentWindow().getTopWindow().getEnclosedPage();
               if (currentPage.isHtmlPage()) {
                  isHtmlPage = true;
               } else {
                  Logger.warn("[WebSync:Barclays] " + getLogMethod + "... hat wohl nicht funktioniert/gereicht; probiere es nochmals ...");
               }
            } while (++Versuche < 2 && !isHtmlPage);
         }

         if (!isHtmlPage) {
            throw new Exception("Seite ist keine HtmlPage sondern (immer noch?) eine '" + currentPage.toString() + "; kann daher nicht verarbeitet werden");
         }

         HtmlPage logoutPage = (HtmlPage)currentPage;
         HtmlElement logoutButton = null;
         HtmlPage postLogoutPage = null;
         String postLogoutPageXML = null;
         logoutButton = NeueTagesgeldSeite.abmeldeKnopf(logoutPage); // Fork 1.0.19: auch der neue Knopf (Issue #35)
         if (logoutButton == null) {
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "logoutPageXML: \n" + logoutPage.asXml());
            throw new Exception(
               "Button 'Abmelden' nicht gefunden! " + EntwicklerHinweis.TEXT
            );
         }

         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Click Button: " + logoutButton);

         try {
            postLogoutPage = (HtmlPage)logoutButton.click();
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "PostLogoutPage: " + postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         postLogoutPageXML = postLogoutPage.asXml();

         try {
            WebUtils_Tg.checkResponse(postLogoutPageXML, postLogoutPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         if (postLogoutPageXML.contains("Sie haben sich aus dem Online-Banking-Bereich ausgeloggt")
            || NeueTagesgeldSeite.istAbgemeldet(postLogoutPage)) { // Fork 1.0.19
            Logger.info("[WebSync:Barclays] " + getLogMethod + "Logout bei der '" + "Barclays Bank Ireland PLC Hamburg" + "' war erfolgreich");
         } else {
            Logger.trace("[WebSync:Barclays] " + getLogMethod + "Seite nach Logout-Aufruf unbekannt; Code zur Analyse:\n" + postLogoutPageXML);
            isSelfException = true;
            throw new Exception("Seite nach Logout-Aufruf unbekannt; " + EntwicklerHinweis.TEXT);
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         }

         Logger.error("[WebSync:Barclays] " + getLogMethod + "WebLogout fehlerhaft! Stacktrace:\n" + ExceptionUtils.getStackTrace(error));
         throw new Exception("WebLogout fehlerhaft! Fehlermeldung:" + error.getMessage());
      }
   }
}
