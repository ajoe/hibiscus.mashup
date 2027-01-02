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
package de.derrichter.finance.websync.institute.paypal;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import org.apache.commons.lang3.exception.ExceptionUtils;
import de.derrichter.finance.websync.utils.TextUmwandlung; // Fork 1.0.25: statt commons-text

public class ApiUtils {
   /**
    * Fork 1.0.25: Beginn des Abrufs, vorher in ApiPull.getTransData. Das ist 0 Uhr deutscher Zeit am Tag des Datums, wie im Original
    * noch einmal um die Zeitverschiebung zu UTC früher (im Sommer 22 Uhr, im Winter 23 Uhr am Vortag): Der Abruf holt also etwas mehr als nötig.
    */
   static Instant abrufBeginn(Instant vonDatum) {
      ZoneId berlin = ZoneId.of("Europe/Berlin");
      ZonedDateTime mitternacht = vonDatum.atZone(berlin).toLocalDate().atStartOfDay(berlin);
      return mitternacht.toInstant().minusSeconds(mitternacht.getOffset().getTotalSeconds());
   }

   public static String checkApiResponse(
      String dataMessage, String details
   ) throws Exception {
      String getLogMethod = "[CheckApiResponse] ";
      boolean isSelfException = false;

      try {
         if (dataMessage.contains("ACK=")) {
            int ackStart = dataMessage.indexOf("ACK=") + 4;
            int ackEnd = dataMessage.indexOf("&", ackStart);
            String ackText = dataMessage.substring(ackStart, ackEnd);
            if (!ackText.equals("Success")) {
               ackStart = dataMessage.indexOf("L_ERRORCODE0=") + 13;
               ackEnd = dataMessage.indexOf("&", ackStart);
               String codeText = dataMessage.substring(ackStart, ackEnd);
               int smStart = dataMessage.indexOf("L_SHORTMESSAGE0=") + 16;
               int smEnd = dataMessage.indexOf("&", smStart);
               String smtext = dataMessage.substring(smStart, smEnd);
               int lmStart = dataMessage.indexOf("L_LONGMESSAGE0=") + 15;
               int lmEnd = dataMessage.indexOf("&", lmStart);
               String lmtext = dataMessage.substring(lmStart, lmEnd);
               int scStart = dataMessage.indexOf("L_SEVERITYCODE0=") + 16;
               int scEnd = dataMessage.indexOf("&", scStart);
               String sctext = scEnd >= 0 ? dataMessage.substring(scStart, scEnd) : dataMessage.substring(scStart);
               String gerText = translateAPIerrors(codeText, lmtext);
               if (codeText.equals("10004") && lmtext.equals("The transaction could not be loaded")) {
                  Logger.warn(
                     "[WebSync:PayPal] " + getLogMethod + "Warnung wegen Error 10004: The transaction could not be loaded; Folgefehler nicht ausgeschlossen"
                  );
                  WebProgressMonitor.log("Warnung wegen Error 10004: The transaction could not be loaded; Folgefehler nicht ausgeschlossen");
                  WebDialogs.warn(
                     "[WebSync:PayPal] "
                        + getLogMethod
                        + "\n-------------------------------\nACK: "
                        + ackText
                        + "\nErrorCode: "
                        + codeText
                        + "\nShort Message: "
                        + smtext
                        + "\n\nLong Message:\n"
                        + lmtext
                        + "\n\nSeverityCode: "
                        + sctext
                        + "\n-------------------------------\n\nDatensatzdetails: "
                        + details
                        + "\n\n\nDies könnte Übersetzt soviel bedeuten wie:\n\n"
                        + gerText,
                     "institutlogo-paypal.png"
                  );
                  return null;
               } else {
                  WebDialogs.error(
                     "[WebSync:PayPal] "
                        + getLogMethod
                        + "\n-------------------------------\nACK: "
                        + ackText
                        + "\nErrorCode: "
                        + codeText
                        + "\nShort Message: "
                        + smtext
                        + "\n\nLong Message:\n"
                        + lmtext
                        + "\n\nSeverityCode: "
                        + sctext
                        + "\n-------------------------------\n\nDatensatzdetails: "
                        + details
                        + "\n\n\nDies könnte Übersetzt soviel bedeuten wie:\n\n"
                        + gerText,
                     "institutlogo-paypal.png"
                  );
                  isSelfException = true;
                  throw new Exception("(" + sctext + ") " + lmtext + " [" + smtext + "]");
               }
            } else {
               return null;
            }
         } else {
            isSelfException = true;
            throw new Exception("Der empfangene Datensatz enthält keinen Abrufstatus. Fehlerprüfung nicht möglich da falsche Daten");
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("checkApiResponse fehlerhaft (Datensatzdetails: " + details + "): " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   public static String getErrorString(String contentStringToParse) throws Exception {
      String getLogMethod = "[GetErrorString] ";

      try {
         int shortErrorIDXstart = contentStringToParse.indexOf("s.prop14=");
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "shortErrorIDXstart: " + shortErrorIDXstart);
         if (shortErrorIDXstart == -1) {
            return "NULL";
         }

         shortErrorIDXstart += 10;
         int shortErrorIDXend = contentStringToParse.indexOf("\";", shortErrorIDXstart);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "shortErrorIDXend: " + shortErrorIDXend);
         String shortErrorText = contentStringToParse.substring(shortErrorIDXstart, shortErrorIDXend);
         String shortErrorTextString = StringCharUtils.HEXtoChar(shortErrorText);
         shortErrorTextString = shortErrorTextString.replace("\\", ""); // Fork 1.0.10: replaceAll("\\", "") war ein ungültiger regulärer Ausdruck (PatternSyntaxException)
         shortErrorTextString = TextUmwandlung.unescapeHtml4(shortErrorTextString);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "shortErrorTextString (formatiert): " + shortErrorTextString);
         return shortErrorTextString;
      } catch (Exception error) {
         throw new Exception("getErrorString fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String formErrorMessage(String contentStringToParse) throws Exception {
      String getLogMethod = "[formErrorMessage] ";

      try {
         int longErrorIDXstart = contentStringToParse.indexOf("Fehlermeldung");
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "longErrorIDXstart: " + longErrorIDXstart);
         if (longErrorIDXstart == -1) {
            return "NULL";
         }

         longErrorIDXstart += 13;
         int longErrorIDXend = contentStringToParse.indexOf("</p>", longErrorIDXstart);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "longErrorIDXend: " + longErrorIDXend);
         String longErrorText = contentStringToParse.substring(longErrorIDXstart, longErrorIDXend);
         longErrorText = longErrorText.replaceAll("<b>", "").replaceAll("</b>", "").replaceAll("</h2>", "").replaceAll("<p>", "");
         longErrorText = longErrorText.replace(
            "die folgenden Tipps zur Fehlerbehebung", "die Tipps zur Fehlerbehebung unter der PayPal-Homepage\noder warten Sie zwei Stunden"
         );
         longErrorText = TextUmwandlung.unescapeHtml4(longErrorText);
         return TextUmwandlung.umbrechen(longErrorText, 100, System.lineSeparator(), false);
      } catch (Exception error) {
         throw new Exception("formErrorMessage fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String translateTransactions(String engText, String Art, String linkText) throws Exception {

      try {
         String translated = engText;
         if (engText.equals("Transfer")) {
            engText = linkText;
            translated = engText.replace("Bank Account (direct debit)", "Einzahlung vom Bankkonto (Lastschrift)")
               .replace("Bank Account (giropay)", "Einzahlung von einem Bankkonto")
               .replace("Bank Account", "Einzahlung von einem Bankkonto")
               .replace("Credit Card", "Belastung von Kreditkarte");
         } else if (Art.equals("Typ")) {
            translated = engText.replace("Currency Conversion (credit)", "Währungsumrechnung")
               .replace("Currency Conversion (debit)", "Währungsumrechnung")
               .replace("Donation", "Spenden")
               .replace("Refund", "Rückzahlung")
               .replace("Temporary Hold", "Verzögerte Verfügbarkeit")
               .replace("Authorization", "Autorisierung")
               .replace("Bill", "Zahlungsbeleg")
               .replace("Payment", "Zahlung (diverse)")
               .replace("Purchase", "Zahlung (diverse)");
         } else if (Art.equals("Name")) {
            translated = engText.replace("Bank Account (direct debit)", "Bankkonto (Lastschrift)")
               .replace("Bank Account (giropay)", "Bankkonto (giropay)")
               .replace("Bank Account", "Bankkonto")
               .replace("Credit Card", "Kreditkarte")
               .replace("From Euro", "von Euro")
               .replace("From U.S. Dollar", "von US-Dollar")
               .replace("To U.S. Dollar", "in US-Dollar");
         } else if (Art.equals("Status")) {
            translated = engText.replace("Completed", "Abgeschlossen")
               .replace("Refunded", "Zurückgezahlt")
               .replace("Removed", "Aufgehoben")
               .replace("Placed", "Ausgeführt")
               .replace("Canceled", "Abgebrochen");
         }

         return translated;
      } catch (Exception error) {
         throw new Exception("translateTransactions fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static String translateAPIerrors(String code, String engText) throws Exception {

      try {
         String translated;
         if (code.equals("10001")) {
            translated = "Interner Fehler\n(Tipp: Dieser ist meist nur temporär, versuchen Sie es daher später einfach nochmals. Ansonsten ist dieser ausschließlich durch PayPal selbst bearbeitbar. Melden Sie alle hier angegeben Daten im Online Kontaktformular unter https://de.paypal-techsupport.com, im Fussbereich unter 'Fragen Sie uns')";
         } else if (code.equals("10002")) {
            String header = "Authorisierung fehlgeschlagen\n";
            if (engText.equals("Username/Password is incorrect")) {
               translated = header + "API-Benutzername oder API-Passwort nicht korrekt\n(Tipp: API-Passwort ist nicht gleich WebLogin-Passwort auf Webseite)";
            } else if (engText.equals("You do not have permission to make this API call")) {
               translated = header + "Sie haben keine Berechtigung um diesen Abruf auszuführen";
            } else if (engText.equals("Account is locked or inactive")) {
               translated = header + "Zugang ist gesperrt oder inaktiv";
            } else if (engText.equals("Internal Error")) {
               translated = header
                  + "Interner Fehler\n(Tipp: Dieser ist meist nur temporär, versuchen Sie es daher später einfach nochmals. Ansonsten ist dieser ausschließlich durch PayPal selbst bearbeitbar. Melden Sie alle hier angegeben Daten im Online Kontaktformular unter https://de.paypal-techsupport.com, im Fussbereich unter 'Contact us' oder 'Fragen Sie uns')";
            } else if (engText.equals("Account is not verified")) {
               translated = header + "Zugang ist nicht bestätigt";
            } else if (engText.equals("Account is restricted")) {
               translated = header + "Ihr PayPal-Konto wurde eingeschränkt. Bitte wenden Sie sich an PayPal";
            } else if (engText.equals("API access is disabled for this account")) {
               translated = header + "Der API-Zugang wurde für diesen Account gesperrt";
            } else if (engText.equals("Security header is not valid")) {
               translated = header
                  + "API-Benutzername, API-Passwort oder Unterschrift ist nicht korrekt\n(Tipp: API-Passwort ist nicht gleich WebLogin-Passwort auf Webseite)";
            } else {
               translated = header;
            }
         } else if (code.equals("10004") && engText.equals("The transaction could not be loaded")) {
            translated = "Die Transaktionsdetails konnten (im Moment) nicht abgerufen werden oder es liegt ein Problem bei PayPal vor. Bitte probieren Sie es daher entweder die nächsten Tage noch einmal oder melden Sie diesen Fehler im Online Kontaktformular unter https://de.paypal-techsupport.com im Fussbereich unter 'Contact us' oder 'Fragen Sie uns'.\n(Die Entwicklung von Finance.Websync kann dieses Problem nicht lösen!)";
         } else if (code.equals("10008")) {
            translated = "API-Benutzername, API-Passwort oder Unterschrift ist nicht korrekt\n(Tipp: API-Passwort ist nicht gleich WebLogin-Passwort auf Webseite)";
         } else if (code.equals("10101")) {
            translated = "Der API-Zugang ist im Moment nicht verfügbar. Bitte versuchen Sie es später erneut";
         } else if (code.equals("10007")) {
            translated = "Sie haben keine Berechtigung um diesen Abruf auszuführen";
         } else if (code.equals("11002")) {
            translated = "Die Zahl der Ergebnisse überschreitet das Limit von 100 Transaktionen\nBitte verringern Sie Ihr angegebenes Abrufintervall (z. B. in den Synchronisierungsoptionen)";
         } else if (code.equals("10014")) {
            translated = "Der API-Aufruf wurde abgelehnt, da dieser die zulässige Grenze der Anrufrate überschritten hat";
         } else if (code.equals("81002")) {
            translated = "Die aufgerufene Methode ist nicht bekannt.\n\n(Diese Fehlermeldung erscheint auch wenn das WebLogin-Passwort statt richtigerweise das API-Passwort verwendet wurde!)";
         } else {
            translated = " - keine Übersetzung vorhanden -\n" + EntwicklerHinweis.TEXT;
         }

         return translated;
      } catch (Exception error) {
         throw new Exception("translateAPIerrors fehlerhaft: " + ExceptionUtils.getStackTrace(error));
      }
   }
}
