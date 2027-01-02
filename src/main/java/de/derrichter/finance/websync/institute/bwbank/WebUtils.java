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
package de.derrichter.finance.websync.institute.bwbank;

import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import org.openqa.selenium.WebDriver;

public class WebUtils {
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[1];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//div[@class='msgerror']//li";
      xpathSearchString[1] = "//label[contains(@class,'error-message') and text()!='' and not(contains(@style,'display: none;'))]";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "Dummy";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String blz
   ) throws Exception {
      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            getLogIdent(blz),
            getLongName(blz),
            getLogoPath(blz),
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static String getLoginURL(String thisKontonummer) throws Exception {
      String loginURL = null;

      try {
         if (thisKontonummer.equals("0002785419")) {
            loginURL = "https://kso.bw-bank.de/";
         } else {
            if (!thisKontonummer.equals("0002785550")) {
               throw new Exception("Unbekannte Kontonummer angegeben");
            }

            loginURL = "https://kso.bw-bank.de/payback";
         }

         return loginURL;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'loginURL' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getShortName(String thisKontonummer) throws Exception {
      String shortName = null;

      try {
         if (thisKontonummer.equals("0002785419")) {
            shortName = "MercedesCard";
         } else {
            if (!thisKontonummer.equals("0002785550")) {
               throw new Exception("Unbekannte Kontonummer angegeben");
            }

            shortName = "PAYBACKVisa";
         }

         return shortName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'shortName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLongName(String thisKontonummer) throws Exception {
      String longName = null;

      try {
         if (thisKontonummer.equals("0002785419")) {
            longName = "MercedesCard Visa Kartenservice";
         } else {
            if (!thisKontonummer.equals("0002785550")) {
               throw new Exception("Unbekannte Kontonummer angegeben");
            }

            longName = "PAYBACK Visa Kartenservice";
         }

         return longName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'longName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogIdent(String thisKontonummer) throws Exception {
      String logIdent = null;

      try {
         if (thisKontonummer.equals("0002785419")) {
            logIdent = "[WebSync:MercedesCard] ";
         } else {
            if (!thisKontonummer.equals("0002785550")) {
               throw new Exception("Unbekannte Kontonummer angegeben");
            }

            logIdent = "[WebSync:PAYBACKVisa] ";
         }

         return logIdent;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logIdent' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogoPath(String thisKontonummer) throws Exception {
      String logoPath = null;

      try {
         if (thisKontonummer.equals("0002785419")) {
            logoPath = "institutlogo-mercedescard.png";
         } else {
            if (!thisKontonummer.equals("0002785550")) {
               throw new Exception("Unbekannte Kontonummer angegeben");
            }

            logoPath = "institutlogo-paybackvisa.png";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logoPath' fehlerhaft: " + logerror.getMessage());
      }
   }
}
