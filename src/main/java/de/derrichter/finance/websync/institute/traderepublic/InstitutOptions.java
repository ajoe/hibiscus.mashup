/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Angaben zu Trade Republic. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "TradeRepublic";
   public static final String LONG_NAME = "Trade Republic";
   public static final String LOGIDENT = "[WebSync:TradeRepublic] ";
   public static final String BLZ = "10012345";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "TRBKDEBBXXX";
   public static final int MIN_PASS_LENGTH = 4;
   public static final int MAX_PASS_LENGTH = 100;
   public static final String INSTITUT_CHARACTERISTICS = "";
   /** Zehn Jahre: Der Export der Bank kennt keine Grenze, und Käufe von früher gehören ins Depot. */
   public static final long MAX_DATASYNC_TIME = 315360000000L;
   public static final String LOGIN_URL = "https://app.traderepublic.com/login";
   public static final String LOGO_PATH = "institutlogo-traderepublic.png";
   public static final String AD_URL = "https://traderepublic.com/de-de";
   public static final String USERNAME_NOTE =
      "Ihre Mobilnummer. Als Passwort wird später Ihre PIN abgefragt. Jede Anmeldung bestätigen Sie in der Trade Republic App oder mit einem Code.";
   public static final String ACCOUNTNR_NOTE = "Konto: die letzten 10 Ziffern der IBAN. Depot: die Depotnummer";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Girokonto";
   public static final String ACCOUNTTYPE2 = "Depot";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
