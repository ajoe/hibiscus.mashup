/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Angaben zur BBVA in Deutschland. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "BBVA";
   public static final String LONG_NAME = "BBVA (Banco Bilbao Vizcaya Argentaria)";
   public static final String LOGIDENT = "[WebSync:BBVA] ";
   public static final String BLZ = "50031900";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "BBVADEFFXXX";
   public static final int MIN_PASS_LENGTH = 4;
   public static final int MAX_PASS_LENGTH = 16;
   public static final String INSTITUT_CHARACTERISTICS = "";
   /** 89 Tage: Für Umsätze, die älter als 90 Tage sind, verlangt die Bank bei jedem Abruf einen SMS-Code. */
   public static final long MAX_DATASYNC_TIME = 7689600000L;
   public static final String LOGIN_URL = "https://mobile.bbva.de/";
   public static final String LOGO_PATH = "institutlogo-bbva.png";
   public static final String AD_URL = "https://www.bbva.de";
   public static final String USERNAME_NOTE =
      "Ihr Benutzername für das Online-Banking der BBVA. Der Abruf öffnet ein Browserfenster; verlangt die Bank einen SMS-Code, geben Sie ihn dort ein.";
   public static final String ACCOUNTNR_NOTE = "Die letzten 10 Ziffern der IBAN";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Girokonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
