/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.27): Angaben zum Altersvorsorgedepot der DWS. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.dwsaltersvorsorge;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "DWSAltersvorsorge";
   public static final String LONG_NAME = "DWS Altersvorsorge (Depot)";
   public static final String LOGIDENT = "[WebSync:DWSAltersvorsorge] ";
   /** Keine echte Bankleitzahl, die DWS hat keine: Unter dieser Nummer führen auch StarMoney und MoneyMoney das Depot. */
   public static final String BLZ = "99971300";
   public static final String ACCOUNTTYPE1 = "Depot";
   public static final String ACCOUNTTYPE2 = "";
   public static final boolean ASK_IBAN = false;
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "";
   public static final int MIN_PASS_LENGTH = 4;
   public static final int MAX_PASS_LENGTH = 100;
   public static final String INSTITUT_CHARACTERISTICS = "";
   /** 25 Jahre: So alt können die ersten Riester-Verträge sein, und alle Käufe gehören ins Depot. */
   public static final long MAX_DATASYNC_TIME = 788400000000L;
   public static final String LOGIN_URL = "https://online.dws.de/";
   public static final String LOGO_PATH = "institutlogo-dws.png";
   public static final String AD_URL = "https://www.dws.de";
   public static final String USERNAME_NOTE =
      "Ihre Vertragsnummer (ein Buchstabe und 7 Ziffern) mit der PIN als Passwort oder Ihre E-Mail-Adresse mit dem zugehörigen Passwort.";
   public static final String ACCOUNTNR_LABEL = "Vertragsnummer";
   public static final String ACCOUNTNR_NOTE = "Die Ziffern der Vertragsnummer, ohne den Buchstaben am Anfang";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
