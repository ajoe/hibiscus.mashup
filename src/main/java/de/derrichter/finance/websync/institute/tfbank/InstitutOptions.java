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
package de.derrichter.finance.websync.institute.tfbank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "TFBank";
   public static final String LONG_NAME = "TF Bank AB";
   public static final String LOGIDENT = "[WebSync:TFBank] ";
   public static final String BLZ = "19729060";
   // Fork 1.0.24: keine gemeinsame Kontonummer und IBAN mehr, jedes Konto hat heute eine eigene (Issue #52)
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "NDEASESS";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String LOGIN_URL = "https://meine.tfbank.de/login";
   public static String ACCOUNT_URL = "";
   public static String ACCOUNTS_DETAIL_URL = "";
   public static final String LOGO_PATH = "institutlogo-tfbank.png";
   public static final String AD_URL = "https://tfbank.de/tagesgeldkonto";
   public static final String USERNAME_NOTE = "Ihre Kundennummer zu finden in einer Abrechnung. Als Passwort wird später Ihr Geburtsdatum abgefragt (TT.MM.JJJJ)";
   public static final String ACCOUNTNR_NOTE = "Die Kontonummer des abzurufenden Kontos. Im Online-Banking unter der Kontenübersicht (Die letzten 10 Stellen der IBAN). Das Feld IBAN lassen Sie bitte frei";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "Geben Sie das zu bedienende Unterkonto an";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Tagesgeldkonto";
   public static final String ACCOUNTTYPE2 = "Kreditkartenkonto"; // Fork 1.0.24: Issue #52
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
