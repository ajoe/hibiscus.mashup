/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Bankdaten und Vorgaben für Bausparkonten der Bausparkasse Schwäbisch Hall. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.schwaebischhall;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Schwäbisch Hall";
   public static final String LONG_NAME = "Bausparkasse Schwäbisch Hall";
   public static final String LOGIDENT = "[WebSync:SchwaebischHall] ";
   public static final String BLZ = "62220000";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "BSHHDE61XXX";
   public static final int MIN_PASS_LENGTH = 1;
   public static final int MAX_PASS_LENGTH = 100;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String LOGIN_URL = "https://www.schwaebisch-hall.de/bin/bshweb/authentication";
   public static final String LOGOUT_URL = "https://www.schwaebisch-hall.de/hinweise/logout.html";
   public static final String TRANSDOWNLOAD_URL = "https://www.schwaebisch-hall.de/mein-konto/vertraege.html";
   public static final String TRANSFER_URL = "";
   public static final String LOGO_PATH = "institutlogo-schwaebischhall.png";
   public static final String AD_URL = "https://www.schwaebisch-hall.de";
   public static final String USERNAME_NOTE = "Ihre Anmeldung bei MEIN KONTO: E-Mail-Adresse oder Online-Kundennummer (nicht die Vertragsnummer). Das Passwort fragt der erste Abruf ab.";
   public static final String ACCOUNTNR_NOTE = "Ihre Bausparnummer: nur die Ziffern vor dem Buchstaben";
   /** Beschriftung im Kontoassistenten statt „Kontonummer“ */
   public static final String ACCOUNTNR_LABEL = "Vertragsnummer";
   /** Der Vertrag hat keine IBAN mit der BLZ der Bausparkasse; der Kontoassistent fragt nicht danach. */
   public static final boolean ASK_IBAN = false;
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Bausparkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
