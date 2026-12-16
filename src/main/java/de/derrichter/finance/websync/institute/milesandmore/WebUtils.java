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
package de.derrichter.finance.websync.institute.milesandmore;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.htmlunit.Page;
import org.htmlunit.html.DomNode;
import org.openqa.selenium.WebDriver;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "iframe:privacy-iframe";
   static String COOKIE_ACCEPT_PATH = "//div[contains(@id,'privacy')]//button[contains(@class,'accept')]";
   static String LOADER_CATCHSTRING = "DummyCatchString";
   static String LOADER_EXCLUSIONS = "DummyExclutionCatchString";
   static String LOADER_PATH = "//div[@class='ajax_loading' and @stlye='']";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[7];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//*[contains(@class,'error') and not(contains(@style,'display: none')) and not(contains(@style,'display:none'))]";
      xpathSearchString[1] = "//*[@id='wrong-credentials-notification']";
      xpathSearchString[2] = "//div[@id='wartungsSeite']";
      xpathSearchString[3] = "//h3[contains(.,'Fehler beim Laden Ihrer Daten')]";
      xpathSearchString[4] = "//div[@id='generic-credentials-notification' and not(contains(@style,'display: none'))]";
      xpathSearchString[5] = "//h3[contains(.,'Passwort vergessen')]";
      xpathSearchString[6] = "//h1[contains(.,'Geplante Wartungsarbeiten')]//parent::div";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:Miles&&More] ".replace("&&", "&");
      String longName = "Miles && More Kreditkarte";
      String errorMessage = null;
      if (responsePageAsString.contains("PIN ändern")) {
         errorMessage = "Es ist notwendig dass Sie Ihre Zugangs-PIN ändern. \n\nBitte melden Sie sich im Online-Baning an und folgen dort den Anweisungen.";
         WebDialogs.error(
            "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
         );
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (seleniumWebDriver.getCurrentUrl().contains("RequestPin.xhtml")) {
         errorMessage = "Sie haben Ihr/e PIN/Passwort vergessen und können sich nicht mehr im Banking anmelden? Geben Sie hier Ihren Anmeldenamen an und beantworten die Verifizierungsfragen.\n\nUnter der Website\nhttps://www.dkb.de/Welcome/content/RequestPin.xhtml\nkönnen Sie ein neues Passwort anfordern.\n\nDurch das Absenden des Auftrags wird Ihr Zugang zum Banking sofort gesperrt und ein Start-Passwort zur einmaligen Anmeldung generiert.";
         WebDialogs.error(
            "Hinweis-Frage der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\nPasswort vergessen\n\n" + errorMessage,
            "institutlogo-milesandmore.png"
         );
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("Online-Sperre aufheben") || responsePageAsString.contains("PIN-Sperre aufheben")) {
         errorMessage = "Ihr Zugang zum Online-Banking ist gesperrt. \n\nFür die Freischaltung melden Sie sich im Online-Banking an und folgen dort den Anweisungen.";
         WebDialogs.error(
            "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
         );
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      if (responsePageAsString.contains("id=\"wartungsSeite\"") && responsePageAsString.contains("Geplante Wartungsarbeiten")) {
         errorMessage = "Geplante Wartungsarbeiten\n\nManchmal muss man auch in der digitalen Welt manuell Hand anlegen.\n\nDie Webseite steht aufgrund von Wartungsarbeiten aktuell nicht zur Verfügung. Wir bitten um Ihr Verständnis.";
         WebDialogs.error(
            "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
         );
         errorMessage = StringCharUtils.shrinkString(errorMessage);
         throw new Exception(errorMessage);
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-milesandmore.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static String checkResponse(
      String responseContentAsString,
      Page responsePage,
      String siteArt
   ) throws Exception {
      String getLogMethod = "[checkResponse] ";
      boolean isSelfException = false;

      try {
         String errorResponse = null;
         String errorMessage = null;
         if (responseContentAsString.contains("PIN ändern")) {
            errorMessage = "Es ist notwendig dass Sie Ihre Zugangs-PIN ändern. \n\nBitte melden Sie sich im Online-Baning an und folgen dort den Anweisungen.";
            WebDialogs.error(
               "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
            );
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         }

         if (responsePage.getUrl().toString().equals("https://www.dkb.de/Welcome/content/RequestPin.xhtml")) {
            errorMessage = "Sie haben Ihr/e PIN/Passwort vergessen und können sich nicht mehr im Banking anmelden? Geben Sie hier Ihren Anmeldenamen an und beantworten die Verifizierungsfragen.\n\nUnter der Website\nhttps://www.dkb.de/Welcome/content/RequestPin.xhtml\nkönnen Sie ein neues Passwort anfordern.\n\nDurch das Absenden des Auftrags wird Ihr Zugang zum Banking sofort gesperrt und ein Start-Passwort zur einmaligen Anmeldung generiert.";
            WebDialogs.error(
               "Hinweis-Frage der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\nPasswort vergessen\n\n" + errorMessage,
               "institutlogo-milesandmore.png"
            );
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         }

         if (responseContentAsString.contains("Online-Sperre aufheben") || responseContentAsString.contains("PIN-Sperre aufheben")) {
            errorMessage = "Ihr Zugang zum Online-Banking ist gesperrt. \n\nFür die Freischaltung melden Sie sich im Online-Banking an und folgen dort den Anweisungen.";
            WebDialogs.error(
               "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
            );
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         }

         if (responseContentAsString.contains("id=\"wartungsSeite\"") && responseContentAsString.contains("Geplante Wartungsarbeiten")) {
            errorMessage = "Geplante Wartungsarbeiten\n\nManchmal muss man auch in der digitalen Welt manuell Hand anlegen.\n\nDie Webseite steht aufgrund von Wartungsarbeiten aktuell nicht zur Verfügung. Wir bitten um Ihr Verständnis.";
            WebDialogs.error(
               "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + errorMessage, "institutlogo-milesandmore.png"
            );
            errorMessage = StringCharUtils.shrinkString(errorMessage);
            isSelfException = true;
            throw new Exception(errorMessage);
         }

         if (responseContentAsString.contains("errorMessage")
            || responseContentAsString.contains("remarkBox\">")
            || responseContentAsString.contains("class=\"msg")) {
            errorResponse = ((DomNode)responsePage).asXml();
            String windowErrorMessage = formErrorMessage(errorResponse);
            errorMessage = windowErrorMessage.replaceAll("\\n\\n\\n", " -- ");
            errorMessage = errorMessage.replaceAll("\\n\\n", ": ");
            errorMessage = errorMessage.replaceAll("\\n", " ");
            String[] messageArray = errorMessage.split(" -- ");
            errorMessage = messageArray[0];
            if (responseContentAsString.contains("class=\"msginst") && !responseContentAsString.contains("errorMessage")) {
               WebDialogs.error(
                  "Wichtige Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + windowErrorMessage,
                  "institutlogo-milesandmore.png"
               );
               if (messageArray.length > 1) {
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "Wichtige Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + messageArray[1]
                  );
                  WebProgressMonitor.log("Wichtige Meldung der Bank: " + messageArray[1]);
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "weitere Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + errorMessage
                  );
                  WebProgressMonitor.log("weitere Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + errorMessage);
               } else {
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "Wichtige Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + errorMessage
                  );
                  WebProgressMonitor.log("Wichtige Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + errorMessage);
               }

               return null;
            } else if (responseContentAsString.contains("class=\"msgwarning") && !responseContentAsString.contains("errorMessage")) {
               Logger.info(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
                     + getLogMethod
                     + "Warnungs-Nachricht der "
                     + "Miles && More Kreditkarte".replace("&&", "&")
                     + ": "
                     + errorMessage
               );
               WebProgressMonitor.log("Warnungs-Nachricht der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + errorMessage);
               if (messageArray.length > 1) {
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "weitere Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + messageArray[1]
                  );
                  WebProgressMonitor.log("weitere Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + messageArray[1]);
               }

               return null;
            } else if (responseContentAsString.contains("remarkBox\">") && !responseContentAsString.contains("errorMessage")) {
               if (siteArt.equals("DataPage") && errorMessage.equals("Für den angegebenen Zeitraum sind keine Umsätze vorhanden.")) {
                  return null;
               }

               if (siteArt.equals("DataPageAfterSearch")) {
                  return null;
               }

               Logger.info(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
                     + getLogMethod
                     + "Info-, oder Warnungs-Nachricht der "
                     + "Miles && More Kreditkarte".replace("&&", "&")
                     + ": "
                     + errorMessage
               );
               WebProgressMonitor.log("Info-, oder Warnungs-Nachricht der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + errorMessage);
               if (messageArray.length > 1) {
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "weitere Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + messageArray[1]
                  );
                  WebProgressMonitor.log("weitere Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + messageArray[1]);
               }

               return null;
            } else if (responseContentAsString.contains("class=\"msginfo")
               || responseContentAsString.contains("class=\"msgcont") && !responseContentAsString.contains("errorMessage")) {
               Logger.info(
                  "[WebSync:Miles&&More] ".replace("&&", "&")
                     + getLogMethod
                     + "Informations-Nachricht der "
                     + "Miles && More Kreditkarte".replace("&&", "&")
                     + ": "
                     + errorMessage
               );
               WebProgressMonitor.log("Informations-Nachricht der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + errorMessage);
               if (messageArray.length > 1) {
                  Logger.info(
                     "[WebSync:Miles&&More] ".replace("&&", "&")
                        + getLogMethod
                        + "weitere Meldung der "
                        + "Miles && More Kreditkarte".replace("&&", "&")
                        + ": "
                        + messageArray[1]
                  );
                  WebProgressMonitor.log("weitere Meldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ": " + messageArray[1]);
               }

               return null;
            } else {
               WebDialogs.error(
                  "Fehlermeldung der " + "Miles && More Kreditkarte".replace("&&", "&") + ":\n\n\n" + windowErrorMessage,
                  "institutlogo-milesandmore.png"
               );
               isSelfException = true;
               throw new Exception(errorMessage);
            }
         } else {
            if (responseContentAsString.contains("wurden automatisch vom System abgemeldet")) {
               isSelfException = true;
               throw new Exception("Die Sitzung wurde von der Bank beendet. Bitte melden Sie sich erneut an");
            }

            if ((!responseContentAsString.contains("Aus technischen Gründen") || !responseContentAsString.contains("leider nicht zur Verfügung"))
               && (!responseContentAsString.contains("us technischen Gr&uuml;nden") || !responseContentAsString.contains("leider nicht zur Verf&uuml;gung"))
               && (!responseContentAsString.contains("Achtung! Wichtiger Hinweis") || !responseContentAsString.contains("mit Hochdruck daran"))
               && (!responseContentAsString.contains("Wichtiger Hinweis") || !responseContentAsString.contains("Banking zurzeit leider nicht zur"))) {
               if (responseContentAsString.contains("Bitte melden Sie sich erneut mit Ihrer Kontonummer und Ihrer PIN an")) {
                  throw new Exception("Die Sitzung wurde von der Bank beendet. Bitte melden Sie sich erneut an");
               }

               if (responseContentAsString.contains("Beim Online-Banking ist ein Fehler aufgetreten")
                  && responseContentAsString.contains("Ihre Session")
                  && responseContentAsString.contains("beendet")) {
                  isSelfException = true;
                  throw new Exception("Beim Online-Banking ist ein Fehler aufgetreten. Ihre Session wurde möglicherweise aus Sicherheitsgründen beendet");
               }

               if (siteArt.equals("Login")) {
                  return null;
               }

               if (!responseContentAsString.contains("class=\"anmeldung\"") && !responseContentAsString.contains("id=\"login\"")) {
                  return errorMessage;
               }

               isSelfException = true;
               throw new Exception("Die Loginseite wird wieder angezeigt. " + EntwicklerHinweis.TEXT);
            } else {
               WebDialogs.error(
                  "Fehlermeldung der "
                     + "Miles && More Kreditkarte".replace("&&", "&")
                     + ":\n\n\n+++ Wichtiger Hinweis +++\n\nAus technischen Gründen steht das Internet-Banking\nzurzeit leider nicht zur Verfügung.\nWir arbeiten mit Hochdruck daran, dass Sie sich in Kürze wieder einloggen können.\n\nWir bitten diese temporären Einschränkungen zu entschuldigen\nund danken für Ihr Verständnis.Ihre DKB",
                  "institutlogo-milesandmore.png"
               );
               isSelfException = true;
               throw new Exception(
                  "Aus technischen Gründen steht das Internet-Banking zurzeit leider nicht zur Verfügung. Wir arbeiten mit Hochdruck daran, dass Sie sich in Kürze wieder einloggen können"
               );
            }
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
         String ErrorText;
         if (!contentStringToParse.contains("errorMessage") && !contentStringToParse.contains("remarkBox\">")) {
            if (!contentStringToParse.contains("class=\"msg")) {
               throw new Exception("Fehlernachrichten konnten nun doch nicht gefunden werden?! Somit kein auslesen möglich");
            }

            int ErrorIDXstart = contentStringToParse.indexOf("class=\"msg");
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorIDXstart: " + ErrorIDXstart);
            int ErrorTextIDXStart = contentStringToParse.indexOf(">", ErrorIDXstart) + 1;
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXStart: " + ErrorTextIDXStart);
            int ErrorTextIDXend = contentStringToParse.indexOf("</div>", ErrorTextIDXStart);
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXend: " + ErrorTextIDXend);
            ErrorText = contentStringToParse.substring(ErrorTextIDXStart, ErrorTextIDXend);
            Logger.trace("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorText (unformatiert): " + ErrorText);
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "Suche eine weitere (versteckte) Nachricht ...");
            int ErrorIDXstart2 = contentStringToParse.lastIndexOf("class=\"msg");
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorIDXstart2: " + ErrorIDXstart2);
            if (ErrorIDXstart2 > ErrorIDXstart) {
               ErrorTextIDXStart = contentStringToParse.indexOf(">", ErrorIDXstart2) + 1;
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXStart: " + ErrorTextIDXStart);
               ErrorTextIDXend = contentStringToParse.indexOf("</div>", ErrorTextIDXStart);
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXend: " + ErrorTextIDXend);
               String ErrorText2 = contentStringToParse.substring(ErrorTextIDXStart, ErrorTextIDXend);
               Logger.trace("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorText2 (unformatiert): " + ErrorText2);
               ErrorText = ErrorText + "\n\n\n" + ErrorText2;
            } else {
               Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "... anscheinend keine weitere vorhanden");
            }
         } else {
            int ErrorIDXstart = contentStringToParse.indexOf("errorMessage");
            if (ErrorIDXstart == -1) {
               ErrorIDXstart = contentStringToParse.indexOf("remarkBox\">");
            }

            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorIDXstart: " + ErrorIDXstart);
            int ErrorTextIDXStart = contentStringToParse.indexOf("</span>", ErrorIDXstart) + 7;
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXStart: " + ErrorTextIDXStart);
            int ErrorTextIDXend = contentStringToParse.indexOf("</li>", ErrorTextIDXStart);
            Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorTextIDXend: " + ErrorTextIDXend);
            ErrorText = contentStringToParse.substring(ErrorTextIDXStart, ErrorTextIDXend);
            Logger.trace("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorText (unformatiert): " + ErrorText);
         }

         String formErrorText = ErrorText.replaceAll("</strong><br/>", "\n\n");
         formErrorText = formErrorText.replaceAll("</strong><br />", "\n\n");
         formErrorText = formErrorText.replaceAll("</span></h3>", "\n\n");
         formErrorText = formErrorText.replaceAll("<br/>", "\n");
         formErrorText = formErrorText.replaceAll("<br />", "\n");
         formErrorText = formErrorText.replaceAll("</li><li>", "\n");
         formErrorText = StringEscapeUtils.unescapeHtml4(formErrorText);
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = StringCharUtils.shrinkWhitespaces(formErrorText);
         formErrorText = formErrorText.trim();
         Logger.debug("[WebSync:Miles&&More] ".replace("&&", "&") + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
