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
package de.derrichter.finance.websync.institute.openbank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Openbank";
   public static final String LONG_NAME = "Open Bank, S.A.";
   public static final String LOGIDENT = "[WebSync:Openbank] ";
   public static final String BLZ = "73010055";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "OPENESMMXXX";
   public static final int MIN_PASS_LENGTH = 4;
   public static final int MAX_PASS_LENGTH = 4;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String LOGIN_URL = "https://www.openbank.de/?toggleLogin";
   public static String ACCOUNTS_URL = "https://kunden.openbank.de/myprofile/accounts";
   public static String TRANSFERS_URL = "https://kunden.openbank.de/myprofile/transfers/transfer";
   public static final String LOGO_PATH = "institutlogo-openbank.png";
   public static final String AD_URL = "https://www.openbank.de/";
   public static final String USERNAME_NOTE = "ACHTUNG, Wichtiger Hinweis: Geben Sie zuerst P- für Personalausweis oder R- für Reisepass und gleich dahinter Ihre Reisepass- oder Personalausweis- Dokumentennummer die Sie auf der Hompage des Online-Banking angeben. Also im Format P-XXXXXXXXX oder R-XXXXXXXXX";
   public static final String ACCOUNTNR_NOTE = "Die Kontonummer des abzurufenden Kontos. Im Online-Banking unter der Kontenübersicht (Die letzten 10 Stellen der IBAN)";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "Geben Sie das zu bedienende Unterkonto an";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
