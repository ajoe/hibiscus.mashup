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

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.exception.ExceptionUtils;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text
import org.htmlunit.Page;
import org.htmlunit.html.HtmlPage;

public class WebUtils_Tg {
   public static String checkResponse(
      String responseContentAsString, Page responsePage
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String errorResponse = null;
         String errorMessage = null;
         if (responseContentAsString.contains("all_errors_explained")) {
            errorResponse = ((HtmlPage)responsePage).asXml();
            errorMessage = formErrorMessage(errorResponse);
            WebDialogs.error("Fehlermeldung der Barclays Bank Ireland PLC Hamburg:\n\n\n" + errorMessage, "institutlogo-barclays.png");
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         } else if (responseContentAsString.contains("Zu Ihrer Sicherheit wurden Sie automatisch abgemeldet")) {
            isSelfException = true;
            throw new Exception("Die Sitzung wurde von der Bank beendet. Bitte melden Sie sich erneut an");
         } else {
            return null;
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkResponse fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String formErrorMessage(String contentStringToParse) throws Exception {
      String getLogMethod = "[formErrorMessage] ";

      try {
         int errorTextIDXStart = 0;
         int errorTextIDXend = 0;
         errorTextIDXStart = contentStringToParse.indexOf("all_errors_explained");
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
         errorTextIDXStart = contentStringToParse.indexOf("<li>", errorTextIDXStart) + 4;
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
         errorTextIDXend = contentStringToParse.indexOf("</li>", errorTextIDXStart);
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "ErrorTextIDXend: " + errorTextIDXend);
         String ErrorText = contentStringToParse.substring(errorTextIDXStart, errorTextIDXend);
         Logger.trace("[WebSync:Barclays] " + getLogMethod + "ErrorText (unformatiert): " + ErrorText);
         String formErrorText = ErrorText.replaceAll("<br/> ", "\n");
         formErrorText = ErrorText.replaceAll("<br/ > ", "\n");
         formErrorText = ErrorText.replaceAll("<br> ", "\n");
         formErrorText = ErrorText.replaceAll("\t", "");
         formErrorText = ErrorText.replaceAll("<BR>", "\n");
         formErrorText = ErrorText.replaceAll("  ", "\n");
         formErrorText = TextUmwandlung.unescapeHtml4(formErrorText);
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = StringCharUtils.shrinkWhitespaces(formErrorText);
         formErrorText = formErrorText.trim();
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
