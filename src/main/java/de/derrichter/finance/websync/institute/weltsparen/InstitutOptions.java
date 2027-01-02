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
package de.derrichter.finance.websync.institute.weltsparen;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Raisin"; // Fork 1.0.22: neuer Name
   public static final String LONG_NAME = "Raisin (früher WeltSparen)";
   public static final String LOGIDENT = "[WebSync:WeltSparen] ";
   public static final String BLZ = "50330200";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "MHBFDEFFXXX";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   // Fork 1.0.19: neue Adressen, WeltSparen heißt jetzt Raisin (Issue #34)
   public static final String LOGIN_URL = "https://www.raisin.com/de-de/login/";
   public static final String LOGOUT_URL = "https://www.raisin.com/de-de/login/";
   public static final String TRANSDOWNLOAD_URL = "https://www.raisin.com/de-de/account-transactions/";
   public static final String LOGO_PATH = "institutlogo-weltsparen.png";
   public static final String AD_URL = "https://www.raisin.com/de-de/";
   public static final String USERNAME_NOTE = "Ihre E-Mail-Adresse für den Login auf der Webseite des Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 8-stellig, z. B. mit 0). Ein einzelnes Tages- oder Festgeld braucht danach "
      + "in den Kontodaten noch das Unterkonto, siehe FAQ."; // Fork 1.0.24: Hinweis auf das Unterkonto
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Anlagekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
