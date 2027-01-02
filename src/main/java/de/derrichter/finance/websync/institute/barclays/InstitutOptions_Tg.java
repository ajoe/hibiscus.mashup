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

import java.util.ArrayList;

public class InstitutOptions_Tg {
   public static final String SHORT_NAME = "easybank"; // Fork 1.0.22: neuer Name
   public static final String LONG_NAME = "easybank (früher Barclays Bank Ireland PLC Hamburg)";
   public static final String LOGIDENT = "[WebSync:Barclays] ";
   public static final String BLZ = "20130600";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "BARCDEHAXXX";
   public static final int MIN_PASS_LENGTH = 8;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 157680000000L;
   public static final String LOGIN_URL_TG = "https://tagesgeld.easybank.de/"; // Fork 1.0.19 (Issue #35)
   public static final String ACCESS_URL_TG = "https://tagesgeld.easybank.de/<kontoart>/index?_toktok_="; // Fork 1.0.19
   public static final String LOGO_PATH = "institutlogo-barclays.png";
   public static final String AD_URL = "https://www.easybank.de/"; // Fork 1.0.28: barclays.de leitet auf easybank.de um
   public static final String USERNAME_NOTE = "Ihr Benutzername für den Login auf der Webseite des Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Diese finden Sie im Online-Banking auf der Startseite nach dem Login als IBAN (Die letzen 10 Stellen)";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {
      {
         this.add("Kreditkarte");
         this.add("Tagesgeldkonto");
         this.add("Festgeldkonto");
      }
   };
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
