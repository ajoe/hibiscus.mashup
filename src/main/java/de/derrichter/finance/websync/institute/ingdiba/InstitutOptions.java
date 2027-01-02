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
package de.derrichter.finance.websync.institute.ingdiba;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "ING";
   public static final String LONG_NAME = "ING (früher ING-DiBa AG)"; // Fork 1.0.22: neuer Name
   public static final String LOGIDENT = "[WebSync:ING] ";
   public static final String BLZ = "50010517";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "INGDDEFFXXX";
   public static final int MIN_PASS_LENGTH = 7;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String LOGIN_URL = "https://banking.ing.de/app/obligo";
   public static final String LOGOUT_URL = "https://app.n26.com/logout";
   public static final String TRANSDOWNLOAD_URL = "https://app.n26.com/downloads";
   public static final String TRANSFER_URL = "https://app.n26.com/transfer";
   public static final String LOGO_PATH = "institutlogo-ingdibasepa.png";
   public static final String AD_URL = "https://www.ing.de/";
   public static final String USERNAME_NOTE = "Ihr Benutzername für den Login auf der Webseite des Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 10-stellig, z. B. mit 0)";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Saldokonto für SEPA";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
