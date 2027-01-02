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

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "PayPal";
   public static final String LONG_NAME = "PayPal Pte. Ltd.";
   public static final String LOGIDENT = "[WebSync:PayPal] ";
   public static final String BLZ = "50110800";
   public static final String KONTONUMMER = "6161604670";
   public static final String IBAN = "DE86501108006161604670";
   public static final String BIC = "CHASDEFXXXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "inclInterBalace";
   public static final long MAX_DATASYNC_TIME = 63072000000L;
   public static final long MAX_DATASYNC_TIME_API = 94348800000L;
   public static final String LOGIN_URL = "https://www.paypal.com/signin?country.x=DE&locale.x=de_DE&langTgl=de";
   public static final String MONEY_URL = "https://www.paypal.com/myaccount/money/";
   public static final String CODEC_URL = "https://www.paypal.com/cgi-bin/customerprofileweb?cmd=%5fprofile%2dlanguage%2dencoding";
   public static final String TRANSACTIONS_URL = "https://www.paypal.com/reports/dlog";
   public static final String NEW_APIAUTH_URL = "https://www.paypal.com/de/cgi-bin/webscr?cmd=_profile-api-add-direct-access-show";
   public static final String SHOW_APIAUTH_URL = "https://www.paypal.com/de/cgi-bin/webscr?cmd=_profile-api-signature";
   public static final String LOGOUT_URL = "https://www.paypal.com/signout";
   public static final String API_URL = "https://api-3t.paypal.com/nvp?";
   public static final String API_VERSION = "204";
   public static final String LOGO_PATH = "institutlogo-paypal.png";
   public static final String AD_URL = "https://www.paypal.com/de/"; // Fork 1.0.28: HTTPS statt HTTP
   public static final String USERNAME_NOTE = "Ihre E-Mail-Adresse für den Login auf der PayPal-Webseite";
   public static final String ACCOUNTNR_NOTE = "";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("6161604670 - PayPal Pte. Ltd.");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "PayPal-Konto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {
      {
         this.add("API-Synchronisation aktivieren (kein ScreenScrapping) (true/false)");
         this.add("API-Benutzername");
         this.add("API-Unterschrift");
         this.add("API-Abrufintervall (Std)");
      }
   };
   public static final String EXTRAATTRIBUTES_NOTE = "Achtung: Im Moment muss die API-Synchronisierung verwendet werden! Daher die API-Anmeldedaten am besten gleich hier eintragen! Beantragung möglich Online unter https://www.paypal.com/businessprofile/mytools/apiaccess/firstparty/signature und Hilfe dazu gibt es in den FAQ auf der Projektseite";
}
