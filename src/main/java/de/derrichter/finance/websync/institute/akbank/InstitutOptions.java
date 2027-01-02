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
package de.derrichter.finance.websync.institute.akbank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "AKBank";
   public static final String LONG_NAME = "AKBANK AG";
   public static final String LOGIDENT = "[WebSync:AKBank] ";
   public static final String BLZ = "50010200";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "AKBKDEFFXXX";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 6;
   public static final String INSTITUT_CHARACTERISTICS = "inclInterBalace";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String URL = "https://www.akbank.de/";
   public static final String LOGIN_URL = "https://myonline.akbank.de/";
   public static final String LOGO_PATH = "institutlogo-akbank.png";
   public static final String AD_URL = "https://www.akbank.de";
   public static final String USERNAME_NOTE = "Ihre Benutzer-ID für den Login auf der Webseite des Online-Banking (haben Sie per Post erhalten)";
   public static final String ACCOUNTNR_NOTE = "Die Kontonummer des abzurufenden Kontos";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "Geben Sie das zu bedienende Unterkonto an";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Tagesgeldkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
   public static final String TRANSACTIONS_URL = null;
   public static final String LOGOUT_URL = null;
   public static final String CSV_URL = null;
}
