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
package de.derrichter.finance.websync.institute.lbb;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.crossover.callback.WebDialogs;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.webdrivertools.SeleniumUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;

public class WebUtils {
   static String COOKIE_DETECT_PATH = "//div[contains(@class,'cookie-banner') and not(ancestor::div[contains(@style,'display:none')]) and not(ancestor::div[@hidden]) and not(ancestor::div[contains(@style,'display: none')])]";
   static String COOKIE_ACCEPT_PATH = "//div[contains(@class,'cookie-banner') and not(ancestor::div[contains(@style,'display:none')]) and not(ancestor::div[@hidden]) and not(ancestor::div[contains(@style,'display: none')])]//button[contains(@class,'button primary')]";
   static String LOADER_CATCHSTRING = "spinner";
   static String LOADER_EXCLUSIONS = "DummyLoaderExclution";
   static String LOADER_PATH = "//span[@class='spinner']";
   static String LOADER_TEXT = "DummyLoaderText";
   protected static String[] xpathSearchString = new String[2];
   protected static String[] xpathSearchStringExclusion = new String[4];

   protected static void setSerchStrings() {
      xpathSearchString[0] = "//mat-error";
      xpathSearchString[1] = "//ngb-alert";
   }

   protected static void setSerchExclusionStrings() {
      xpathSearchStringExclusion[0] = "die von Ihnen eingegebenen Suchkriterien konnte keine Transaktion gefunden werden";
      xpathSearchStringExclusion[1] = "Bitte versuchen Sie die Seite neu zu laden.";
      xpathSearchStringExclusion[2] = "keine Aktionen veranlassen";
      xpathSearchStringExclusion[3] = "Um eine Ersatzkarte zu bestellen";
   }

   public static void checkSeleniumResponseHasError(
      String responsePageAsString,
      WebDriver seleniumWebDriver,
      String bankArt
   ) throws Exception {
      String getLogMethod = "[checkSeleniumResponseHasError] ";
      if (responsePageAsString.contains("Wir arbeiten für Sie")
         && responsePageAsString.contains("Zurzeit steht Ihnen das Online-Banking leider nicht zur Verf")) {
         String formWarnText = StringCharUtils.formMessageText(
            getLogIdent(bankArt), seleniumWebDriver.findElement(By.xpath("//div[@id='maintenance-message']")).getText()
         );
         Logger.debug(getLogIdent(bankArt) + getLogMethod + "errorText: " + formWarnText);
         WebDialogs.warn("Meldung der " + getLongName(bankArt) + ":\n\n\n" + formWarnText, getLogoPath(bankArt));
         throw new Exception("Webseite ist im Moment nicht verfügbar, vermutlich aufgrund von Wartungsarbeiten. Meldung der Bank wurde angezeigt");
      }

      try {
         setSerchStrings();
         setSerchExclusionStrings();
         SeleniumUtils.checkWebDriverResponse(
            responsePageAsString,
            seleniumWebDriver,
            getLogIdent(bankArt),
            getLongName(bankArt),
            getLogoPath(bankArt),
            xpathSearchString,
            xpathSearchStringExclusion
         );
      } catch (Exception error) {
         throw new Exception(error.getMessage());
      }
   }

   public static String getShortName(String bankArt) throws Exception {
      String shortName = null;

      try {
         if (bankArt.equals("Amazon")) {
            shortName = "Amazon-VISA";
         } else if (bankArt.equals("LBB")) {
            shortName = "LBB-VISA";
         } else {
            if (!bankArt.equals("ADAC")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            shortName = "ADAC-VISA";
         }

         return shortName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'shortName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLongName(String bankArt) throws Exception {
      String longName = null;

      try {
         if (bankArt.equals("Amazon")) {
            longName = "Landesbank Berlin (Amazon-VISA)";
         } else if (bankArt.equals("LBB")) {
            longName = "Landesbank Berlin (VISA)";
         } else {
            if (!bankArt.equals("ADAC")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            longName = "Landesbank Berlin (ADAC-VISA)";
         }

         return longName;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'longName' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogIdent(String bankArt) throws Exception {
      String logIdent = null;

      try {
         if (bankArt.equals("Amazon")) {
            logIdent = "[WebSync:Amazon-VISA] ";
         } else if (bankArt.equals("LBB")) {
            logIdent = "[WebSync:LBB-VISA] ";
         } else {
            if (!bankArt.equals("ADAC")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logIdent = "[WebSync:ADAC-VISA] ";
         }

         return logIdent;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logIdent' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getLogoPath(String bankArt) throws Exception {
      String logoPath = null;

      try {
         if (bankArt.equals("Amazon")) {
            logoPath = "institutlogo-amazonvisa.png";
         } else if (bankArt.equals("LBB")) {
            logoPath = "institutlogo-lbbvisa.png";
         } else {
            if (!bankArt.equals("ADAC")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logoPath = "institutlogo-adacvisa.png";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'logoPath' fehlerhaft: " + logerror.getMessage());
      }
   }

   public static String getMainURL(String bankArt) throws Exception {
      String logoPath = null;

      try {
         if (bankArt.equals("Amazon")) {
            logoPath = "https://amazon.lbb.de";
         } else if (bankArt.equals("LBB")) {
            logoPath = "https://kkb.lbb.de";
         } else {
            if (!bankArt.equals("ADAC")) {
               throw new Exception("Unbekannten Kontoanbieter angegeben");
            }

            logoPath = "https://adac.lbb.de";
         }

         return logoPath;
      } catch (Exception logerror) {
         throw new Exception("Setzen der Ident-Variable 'loginURL' fehlerhaft: " + logerror.getMessage());
      }
   }
}
