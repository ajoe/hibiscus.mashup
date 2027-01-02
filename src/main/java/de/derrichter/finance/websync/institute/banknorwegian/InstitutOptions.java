/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Angaben zur Bank Norwegian. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.banknorwegian;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "BankNorwegian";
   public static final String LONG_NAME = "Bank Norwegian";
   public static final String LOGIDENT = "[WebSync:BankNorwegian] ";
   /** Frei gewählt: In Norwegen gibt es keine Bankleitzahl, Hibiscus braucht aber eine zur Zuordnung des Kontos. */
   public static final String BLZ = "00000578";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "NORWNOK1XXX";
   public static final int MIN_PASS_LENGTH = 8;
   public static final int MAX_PASS_LENGTH = 10;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String LOGIN_URL = "https://www.banknorwegian.de/mypage/";
   public static final String LOGO_PATH = "institutlogo-banknorwegian.png";
   public static final String AD_URL = "https://www.banknorwegian.de";
   public static final String USERNAME_NOTE =
      "Ihre Mobilnummer. Als Passwort wird später Ihr Geburtsdatum abgefragt (TT.MM.JJJJ). Jede Anmeldung geben Sie in der Bank Norwegian App frei.";
   public static final String ACCOUNTNR_NOTE = "Die letzten 10 Ziffern der IBAN (NO…) aus dem Online-Banking";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Sparkonto";
   public static final String ACCOUNTTYPE2 = "Kreditkartenkonto";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
