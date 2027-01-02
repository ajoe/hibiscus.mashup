/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.26): Angaben zur Ikea Family Visa der Ikano Bank. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.ikeafamilyvisa;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "IkeaFamilyVisa";
   public static final String LONG_NAME = "Ikea Family Visa (Ikano Bank)";
   public static final String LOGIDENT = "[WebSync:IkeaFamilyVisa] ";
   /** Frei gewählt: Die Karte hat keine eigene Bankleitzahl, und die der Ikano Bank gehört schon zu deren Tagesgeld (anderes Portal). */
   public static final String BLZ = "00000752";
   public static final String ACCOUNTTYPE1 = "Kreditkartenkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final boolean ASK_IBAN = false;
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "";
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 62812800000L;
   public static final String LOGIN_URL = "https://ikanobank.de/login/onlinebanking";
   public static final String LOGO_PATH = "institutlogo-ikanobank.png";
   public static final String AD_URL = "https://ikanobank.de";
   public static final String USERNAME_NOTE =
      "Ihre E-Mail-Adresse im Onlinebanking der Ikano Bank. Ein Passwort gibt es nicht, jede Anmeldung geben Sie in der App zur Karte frei.";
   public static final String ACCOUNTNR_LABEL = "Letzte 4 Ziffern";
   public static final String ACCOUNTNR_NOTE = "Die letzten 4 Ziffern der Kartennummer";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
