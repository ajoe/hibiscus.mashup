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
package de.derrichter.finance.websync.institute.consorsfinanzbnpparibas;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "ConsorsFinanz";
   public static final String LONG_NAME = "Consors Finanz BNP Paribas S.A.";
   public static final String LOGIDENT = "[WebSync:ConsorsFinanz] ";
   public static final String BLZ = "70020300";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "WKVBDEM1XXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 32; // Fork 1.0.24: wie auf der Anmeldeseite, bisher 30
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String LOGIN_URL = "https://olb.consorsfinanz.de/"; // Fork 1.0.24: neues Portal (Issue #48)
   public static final String TRANSACTIONS_URL = "https://olb.consorsfinanz.de/homepage#/umsatze"; // Fork 1.0.24
   public static final String LOGOUT_URL = "https://olb.consorsfinanz.de/c/portal/logout";
   public static final String LOGO_PATH = "institutlogo-consorsfinanz.png";
   public static final String AD_URL = "https://www.consorsfinanz.de/";
   public static final String USERNAME_NOTE = "Ihre Kontonummer, wie bei der Anmeldung im Online-Banking (5 bis 10 Ziffern)"; // Fork 1.0.24
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 10-stellig, nicht mehr; wie im Online-Banking im Original angegeben)";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Kreditkartenkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
