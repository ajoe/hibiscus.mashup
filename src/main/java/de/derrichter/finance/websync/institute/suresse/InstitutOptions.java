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
package de.derrichter.finance.websync.institute.suresse;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Suresse";
   public static final String LONG_NAME = "Suresse Direkt Bank";
   public static final String LOGIDENT = "[WebSync:Suresse] ";
   public static final String BLZ = "99931401";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "BSCHBEBBRET";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 63072000000L;
   public static final long MAX_DATASYNC_TIME_API = 94348800000L;
   public static final String MAIN_URL = "https://secure.suressedirektbank.de";
   public static final String SESSION_URL = "/xclde/webapi/login/1/usersession";
   public static final String AUTH_URL = "/xclde/webapi/login/1/usersession/authenticate";
   public static final String ACCOUNTS_URL = "/xclde/webapi/b2crestapi/1/principaltocashaccountlinks?principalIdentification=<principalID>&retrieveAvailableAccountBalance=true";
   public static final String TRANSACTIONS_URL = "/xclde/webapi/b2crestapi/1/accountingmovements?accountNumber=<givenAccountNumber>&start=0&maxResults=500&creditOperation=Y&debitOperation=Y";
   public static final String LOGOUT_URL = "/xclde/webapi/login/1/usersession/close";
   public static final String LOGO_PATH = "institutlogo-suressedirektbank.png";
   public static final String AD_URL = "https://www.suressedirektbank.de";
   public static final String USERNAME_NOTE = "Ihr Benutzername des Onlinebanking";
   public static final String ACCOUNTNR_NOTE = "";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Sparkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
