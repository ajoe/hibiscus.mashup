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

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.HTMLUnitUtils;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import java.io.InputStream;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.apache.commons.text.StringEscapeUtils;
import org.htmlunit.Page;
import org.htmlunit.WebClient;
import org.htmlunit.html.DomElement;
import org.htmlunit.html.DomText;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlDivision;
import org.htmlunit.html.HtmlInput;
import org.htmlunit.html.HtmlPage;
import org.openqa.selenium.WebDriver;

public class WebUtils {
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[2];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[@class='fehlermeldung' and text()!='']";
      xpathSearchString[1] = "//p[@class='error' and text()!='']";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Bitte aktivieren Sie Cookies in Ihren Browser-Einstellungen";
      xpathSearchStringExclusion[1] = "ist eine TAN-Freigabe erforderlich";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString, WebDriver seleniumWebDriver
   ) throws Exception {
      String logIdent = "[WebSync:ConsorsFinanz] ";
      String longName = "Consors Finanz BNP Paribas S.A.";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            logIdent,
            longName,
            "institutlogo-consorsfinanz.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static void checkHTMLUnitResponseHasError(String pageResponse, Page currentPage) throws Exception {
      String logIdent = "[WebSync:ConsorsFinanz] ";
      String longName = "Consors Finanz BNP Paribas S.A.";

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         HTMLUnitUtils.checkHTMLUnitWebClientResponse(
            pageResponse,
            currentPage,
            logIdent,
            longName,
            "institutlogo-consorsfinanz.png",
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static HtmlPage checkTANRequest(WebClient syncWebClient, HtmlPage dataPage) throws Exception {
      String getLogMethod = "[checkTANRequest] ";
      String tanArt = "TAN-Request";
      String detectTANrequestPath = "//a[contains(.,'Zur TAN Freigabe')]";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");
         HtmlAnchor detectTANrequestButton = (HtmlAnchor)dataPage.getFirstByXPath(detectTANrequestPath);
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "detectTANrequestButton: " + detectTANrequestButton);
         if (detectTANrequestButton != null) {
            HtmlAnchor callTanOffer = null;

            try {
               callTanOffer = (HtmlAnchor)dataPage.getFirstByXPath("//a[contains(.,'Zur TAN Freigabe')]");
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "callTanOffer: " + callTanOffer);
            } catch (Exception callTanOfferError) {
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "xPath callTanOffer ergab Fehler: " + callTanOfferError.getMessage());
            }

            if (callTanOffer != null) {
               try {
                  dataPage = (HtmlPage)callTanOffer.click();
                  syncWebClient.waitForBackgroundJavaScript(5000L);
                  Thread.sleep(1000L);
                  Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "DataPage (callTanOffer): " + dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               if (dataPage == null) {
                  throw new Exception("Die TanAnforderungsAufruf-Folgeseite konnte nicht aufgerufen werden!");
               }

               String dataPageXML = dataPage.asXml();

               try {
                  checkHTMLUnitResponseHasError(dataPageXML, dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
               }
            }

            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + tanArt + "TAN-Request gestartet ... untersuche Tan-Abfrage ...");
         } else {
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + tanArt + "' wird NICHT (direkt) abgefragt ... mache weiter ...");
         }

         return dataPage;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static HtmlPage checkForMTAN(WebClient syncWebClient, HtmlPage dataPage) throws Exception {
      String getLogMethod = "[checkForMTAN] ";
      String tanArt = "mobileTAN";
      String detectTANformPath = "//a[contains(.,'mobileTAN anfordern') or id='strongLogin_confirm_gen_mtan']";
      String secTextPath = "//div[contains(@class,'h2') or @id='authDialog']//text()";
      String tanInputPath = "//input[@id='strongLogin_confirm_da_mtan']";
      String submitTanPath = "//a[@id='confirmStrongLogin_submitButton']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");
         HtmlAnchor detectTANButton = (HtmlAnchor)dataPage.getFirstByXPath(detectTANformPath);
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "detectTANButton: " + detectTANButton);
         if (detectTANButton != null) {
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            HtmlAnchor callTanButton = (HtmlAnchor)dataPage.getFirstByXPath(detectTANformPath);
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "callTanButton: " + callTanButton);

            try {
               dataPage = (HtmlPage)callTanButton.click();
               syncWebClient.waitForBackgroundJavaScript(5000L);
               Thread.sleep(1000L);
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "DataPage (callTan): " + dataPage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
            }

            if (dataPage == null) {
               throw new Exception("Die TanAnforderungs-Folgeseite konnte nicht aufgerufen werden!");
            }

            String dataPageXML = dataPage.asXml();

            try {
               checkHTMLUnitResponseHasError(dataPageXML, dataPage);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            String secText = ((DomText)dataPage.getFirstByXPath("(" + secTextPath + ")[1]")).getTextContent().trim()
               + "\n"
               + ((DomText)dataPage.getFirstByXPath("(" + secTextPath + ")[31]")).getTextContent().trim();
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askTAN(tanArt, secText, "institutlogo-consorsfinanz.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error("[WebSync:ConsorsFinanz] " + getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               HtmlInput tanInput = (HtmlInput)dataPage.getFirstByXPath(tanInputPath);
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.type(userTanInput);
               HtmlAnchor submitTanButton = (HtmlAnchor)dataPage.getFirstByXPath(submitTanPath);
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "submitTanButton: " + submitTanButton);

               try {
                  dataPage = (HtmlPage)submitTanButton.click();
                  syncWebClient.waitForBackgroundJavaScript(5000L);
                  Thread.sleep(1000L);
                  Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "DataPage (callTanOffer): " + dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               if (dataPage == null) {
                  throw new Exception("Die Suche-Folgeseite konnte nicht aufgerufen werden!");
               }

               dataPageXML = dataPage.asXml();

               try {
                  DomElement checkWrongTAN = (DomElement)dataPage.getFirstByXPath("//div[contains(@class,'input-hint--error')]");
                  if (checkWrongTAN != null) {
                     WebDialogs.warn(
                        "Fehlermeldung der Consors Finanz BNP Paribas S.A.:\n\n\nDie eingegebene " + tanArt + " ist falsch.",
                        "institutlogo-consorsfinanz.png"
                     );
                     retryInput = true;
                  } else {
                     retryInput = false;
                  }
               } catch (Exception noSecondSec) {
                  retryInput = false;
               }

               try {
                  checkHTMLUnitResponseHasError(dataPageXML, dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
               }
            } while (retryInput);
         } else {
            Logger.debug(
               "[WebSync:ConsorsFinanz] " + getLogMethod + "Sicherheitsverfahren '" + tanArt + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
            );
         }

         return dataPage;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static HtmlPage checkForQRTAN(WebClient syncWebClient, HtmlPage dataPage) throws Exception {
      String getLogMethod = "[checkForQRTAN] ";
      String tanArt = "SecurePlus";
      String detectTANformPath = "//div[@id='strongLogin_confirm_def_auth_securePlusCode']";
      String secTextPath = "//div[contains(@class,'h2') or @id='authDialog']//text()";
      String tanInputPath = "//input[@id='strongLogin_confirm_da_secureplus']";
      String submitTanPath = "//a[@id='confirmStrongLogin_submitButton']";
      String imageToScanPath = "//img[@id='strongLogin_confirm_def_auth_securePlusCodeImage']";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "Prüfen auf " + tanArt + "-Verfahren der Zwei-Faktor-Authentifizierung ...");
         HtmlDivision detectTANButton = (HtmlDivision)dataPage.getFirstByXPath(detectTANformPath);
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "detectTANButton: " + detectTANButton);
         if (detectTANButton != null) {
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + tanArt + " ist als Verfahren gesetzt ... Beginne Abfrage ...");
            String secText = ((DomText)dataPage.getFirstByXPath("(" + secTextPath + ")[1]")).getTextContent().trim()
               + "\n"
               + ((DomText)dataPage.getFirstByXPath("(" + secTextPath + ")[16]")).getTextContent().trim();
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "secText: " + secText);
            boolean retryInput = false;

            do {
               String base64ImageData = ((DomElement)dataPage.getFirstByXPath(imageToScanPath)).getAttribute("src").trim();
               Logger.trace(getLogMethod + "base64ImageData: " + base64ImageData);
               InputStream streamImage = StringCharUtils.base64ImagetoInputStream(base64ImageData);
               Logger.trace(getLogMethod + "streamImage (InputStream): " + streamImage);
               String userTanInput = null;

               try {
                  userTanInput = WebDialogs.askImageTAN(tanArt, streamImage, secText, "institutlogo-consorsfinanz.png");
               } catch (Exception error) {
                  isSelfException = true;
                  if (!StringCharUtils.isNullOrEmptyOrNothing(error.toString())
                     && error.toString().contains("OperationCanceledException")) {
                     throw new Exception("Abbruch der " + tanArt + "-Eingabe durch Benutzer (OperationCanceledException)");
                  }

                  Logger.error(getLogMethod + "TANAuthDialog fehlerhaft:\n" + ExceptionUtils.getStackTrace(error));
                  throw new Exception("TANAuthDialog fehlerhaft: " + error.getMessage());
               }

               HtmlInput tanInput = (HtmlInput)dataPage.getFirstByXPath(tanInputPath);
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "tanInput: " + tanInput);
               tanInput.click();
               tanInput.type(userTanInput);
               HtmlAnchor submitTanButton = (HtmlAnchor)dataPage.getFirstByXPath(submitTanPath);
               Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "submitTanButton: " + submitTanButton);

               try {
                  dataPage = (HtmlPage)submitTanButton.click();
                  syncWebClient.waitForBackgroundJavaScript(5000L);
                  Thread.sleep(1000L);
                  Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "DataPage (callTanOffer): " + dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
               }

               if (dataPage == null) {
                  throw new Exception("Die Suche-Folgeseite konnte nicht aufgerufen werden!");
               }

               String dataPageXML = dataPage.asXml();

               try {
                  DomElement checkWrongTAN = (DomElement)dataPage.getFirstByXPath("//div[contains(@class,'input-hint--error')]");
                  if (checkWrongTAN != null) {
                     WebDialogs.warn(
                        "Fehlermeldung der Consors Finanz BNP Paribas S.A.:\n\n\nDie eingegebene " + tanArt + " ist falsch.",
                        "institutlogo-consorsfinanz.png"
                     );
                     retryInput = true;
                  } else {
                     retryInput = false;
                  }
               } catch (Exception noSecondSec) {
                  retryInput = false;
               }

               try {
                  checkHTMLUnitResponseHasError(dataPageXML, dataPage);
               } catch (Exception error) {
                  isSelfException = true;
                  throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
               }
            } while (retryInput);
         } else {
            Logger.debug(
               "[WebSync:ConsorsFinanz] " + getLogMethod + "Sicherheitsverfahren '" + tanArt + "' wird NICHT (direkt) abgefragt ... mache weiter ..."
            );
         }

         return dataPage;
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception(tanArt + "-Verarbeitung fehlerhaft: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String checkResponse(
      String responseContentAsString, Page responsePage
   ) throws Exception {
      boolean isSelfException = false;

      try {
         String errorResponse = null;
         String errorMessage = null;
         if ((
               !responseContentAsString.contains("class=\"fehlermeldung\"")
                  || (
                        responseContentAsString.split("class=\"fehlermeldung\"").length - 1 != 1
                           || responseContentAsString.contains("Bitte aktivieren Sie Cookies in Ihren Browser-Einstellungen!")
                     )
                     && responseContentAsString.split("class=\"fehlermeldung\"").length - 1 <= 1
            )
            && !responseContentAsString.contains("class=\"error\"")) {
            if (responseContentAsString.contains("wurden automatisch vom System abgemeldet")) {
               isSelfException = true;
               throw new Exception("Die Online Banking Sitzung ist abgelaufen. Bitte melden Sie sich erneut an.");
            } else if (responseContentAsString.contains("Sie unsere IT-Systeme erweitern und optimieren")) {
               isSelfException = true;
               throw new Exception("Wegen Wartungsarbeiten ist unser Online-Banking gerade leider nicht erreichbar");
            } else {
               return null;
            }
         } else {
            errorResponse = ((HtmlPage)responsePage).asXml();
            errorMessage = formErrorMessage(errorResponse);
            WebDialogs.error("Fehlermeldung der Consors Finanz BNP Paribas S.A.:\n\n\n" + errorMessage, "institutlogo-consorsfinanz.png");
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

   public static String formErrorMessage(String contentStringToParse) throws Exception {
      String getLogMethod = "[formErrorMessage] ";

      try {
         int errorTextIDXStart = 0;
         int errorTextIDXend = 0;
         if (contentStringToParse.contains("class=\"error\"")) {
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
            errorTextIDXStart = contentStringToParse.indexOf("</span>", errorTextIDXStart) + 7;
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
         } else if (contentStringToParse.contains("class=\"fehlermeldung\"")) {
            int index = contentStringToParse.indexOf("class=\"fehlermeldung\"");
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorTextIDXStart: " + index);
            errorTextIDXStart = contentStringToParse.indexOf("<p>", index) + 3;
            Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorTextIDXStart: " + errorTextIDXStart);
         }

         errorTextIDXend = contentStringToParse.indexOf("</p>", errorTextIDXStart);
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorTextIDXend: " + errorTextIDXend);
         String ErrorText = contentStringToParse.substring(errorTextIDXStart, errorTextIDXend);
         Logger.trace("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorText (unformatiert): " + ErrorText);
         String formErrorText = ErrorText.replaceAll("<br/> ", "\n");
         formErrorText = ErrorText.replaceAll("<br/ > ", "\n");
         formErrorText = ErrorText.replaceAll("<br> ", "\n");
         formErrorText = ErrorText.replaceAll("\t", "");
         formErrorText = ErrorText.replaceAll("<BR>", "\n");
         formErrorText = StringEscapeUtils.unescapeHtml4(formErrorText);
         formErrorText = formErrorText.replaceAll("\\<.*?\\>", "");
         formErrorText = StringCharUtils.shrinkWhitespaces(formErrorText);
         formErrorText = formErrorText.trim();
         Logger.debug("[WebSync:ConsorsFinanz] " + getLogMethod + "ErrorText (formatiert): " + formErrorText);
         return formErrorText;
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
