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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import java.util.ArrayList;

public class InstitutOptions_VolkswagenBank {
   public static final String SHORT_NAME = "VWBank";
   public static final String LONG_NAME = "Volkswagen Bank";
   public static final String LOGIDENT = "[WebSync:VWBank] ";
   public static final String BLZ = "27020000";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "VOWADE2BXXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 38880000000L;
   // Fork 1.0.2: Seit August 2026 leitet banking.vwfs.de/PBODE-FE-UI auf www.vwfs.de um; das Online-Banking liegt jetzt unter banking.volkswagenbank.de.
   public static final String LOGIN_URL = "https://banking.volkswagenbank.de/#/login";
   public static final String LOGIN_URL_DEMO = "https://banking.vwfs.de/demokonto";
   public static final String ACCOUNTS_URL = "https://banking.volkswagenbank.de/#/accountoverview";
   public static final String ACCOUNTS_URL_DEMO = "https://banking.vwfs.de/Demo/#/accountoverview";
   public static final String LOGO_PATH = "institutlogo-volkswagenbank.png";
   public static final String AD_URL = "http://www.volkswagenbank.de";
   public static final String USERNAME_NOTE = "Ihre Kundennummer der Bank (haben Sie per Post erhalten)";
   public static final String ACCOUNTNR_NOTE = "Die Kontonummer des abzurufenden Kontos (so wie Teil der IBAN fett-gedruckt im Online-Banking angegeben) oder die 10 letzten Stellen der Kreditkartennummer";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
