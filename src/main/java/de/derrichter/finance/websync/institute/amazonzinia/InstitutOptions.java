/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Angaben zur Amazon VISA der Zinia (Santander). Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "AmazonZinia";
   public static final String LONG_NAME = "Amazon VISA (Zinia)";
   public static final String LOGIDENT = "[WebSync:AmazonZinia] ";
   public static final String BLZ = "50034200";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "";
   public static final int MIN_PASS_LENGTH = 4;
   public static final int MAX_PASS_LENGTH = 4;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String LOGIN_URL = "https://api.prod.cb.amazon.zinia.de";
   public static final String LOGO_PATH = "institutlogo-amazonzinia.png";
   public static final String AD_URL = "https://www.amazon.de/visa";
   public static final String USERNAME_NOTE =
      "Ihre E-Mail-Adresse bei Zinia. Als Passwort wird später Ihre 4-stellige PIN abgefragt. Für Umsätze, die älter als 90 Tage sind, schickt Zinia einen Code per SMS.";
   public static final String ACCOUNTNR_LABEL = "Letzte 4 Ziffern";
   public static final String ACCOUNTNR_NOTE = "Die letzten 4 Ziffern der Kartennummer";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final boolean ASK_IBAN = false;
   public static final String ACCOUNTTYPE1 = "Kreditkartenkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
