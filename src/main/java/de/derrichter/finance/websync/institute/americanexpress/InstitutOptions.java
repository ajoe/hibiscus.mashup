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
package de.derrichter.finance.websync.institute.americanexpress;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "AMEX";
   public static final String LONG_NAME = "American Express";
   public static final String LOGIDENT = "[WebSync:AMEX] ";
   public static final String BLZ = "50070010";
   public static final String KONTONUMMER = "0095599700";
   public static final String IBAN = "DE05500700100095599700";
   public static final String BIC = "DEUTDEFFXXX";
   public static final int MIN_PASS_LENGTH = 8;
   public static final int MAX_PASS_LENGTH = 20;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 63072000000L;
   public static final String START_URL = "https://www.americanexpress.com/de-de";
   public static final String LOGIN_URL = "https://www.americanexpress.com/de-de/account/login/";
   public static final String ACCOUNTS_URL = "https://global.americanexpress.com/accounts";
   public static final String SELECT_URL = "https://global.americanexpress.com/activity?inav=de_myca_pc_statement_transactions";
   public static final String LOGOUT_URL = "https://global.americanexpress.com/myca/logon/emea/action?request_type=LogLogoffConfirmHandler&Face=de_DE&BUnit=null&inav=de_utility_logout";
   public static final String LOGO_PATH = "institutlogo-americanexpress.png";
   public static final String AD_URL = "https://www.americanexpress.com/de/"; // Fork 1.0.28: alter Referral-Link tot (426), offizielle Seite geprueft (200)
   public static final String USERNAME_NOTE = "Ihr Login-Benutzername der Online-Services";
   public static final String ACCOUNTNR_NOTE = "";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("0095599700 - American Express");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = true;
   public static final String SUBACCOUNTNR_NOTE = "15-stellige Kreditkartennummer (der abzurufenden Karte). Bei Karten mit selber (End-)Nummer, hier zur Nummerierung -1 oder -2 oder -3 anhängen.\n\nHINWEIS: Für einen erfolgreichen Abruf muss in den Sync-Optionen des Kontos der Camouflage-Modus aktiviert werden! Dieser ist daher gleich dauerhaft aktiv.";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = true;
   public static final String ACCOUNTTYPE1 = "";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
