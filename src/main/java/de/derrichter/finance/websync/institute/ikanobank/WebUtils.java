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

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.htmlunit.Page;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.HtmlPage;

public class WebUtils {
   public static String checkResponse(
      String responseContentAsString, Page responsePage
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String errorMessage = null;
         if (!responseContentAsString.contains("class=\"error\"") && !responseContentAsString.contains("class=\"ui-messages-error-summary\"")) {
            if (responseContentAsString.contains("wurden automatisch vom System abgemeldet")) {
               isSelfException = true;
               throw new Exception("Die Online Banking Sitzung ist abgelaufen. Bitte melden Sie sich erneut an.");
            } else {
               return null;
            }
         } else {
            if (responseContentAsString.contains("Die Suche ergab zu viele Treffer und wurde automatisch eingeschr")) {
               return null;
            }

            errorMessage = formErrorMessage(responsePage);
            WebDialogs.error("Fehlermeldung der Ikano Bank AB (publ):\n\n\n" + errorMessage, "institutlogo-ikanobank.png");
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String formErrorMessage(Page responsePage) throws Exception {
      String getLogMethod = "[formErrorMessage] ";

      try {
         String formErrorText = ((DomElement)((HtmlPage)responsePage).getFirstByXPath("//span[contains(@class,'messages-error-summary')]")).asNormalizedText();
         formErrorText = StringEscapeUtils.unescapeHtml4(formErrorText);
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = StringCharUtils.shrinkWhitespaces(formErrorText);
         formErrorText = formErrorText.trim();
         Logger.debug("[WebSync:IkanoBank] " + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
