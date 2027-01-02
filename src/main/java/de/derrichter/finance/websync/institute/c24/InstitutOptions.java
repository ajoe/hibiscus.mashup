/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.22): Bankdaten und Vorgaben für Konten der C24 Bank.
 * Nach dem C24-Plugin von cinatic (https://github.com/cinatic/SyncusGnampfusCehTwentyFortus), mit Erlaubnis vom 27.12.2026.
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.c24;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "C24";
   public static final String LONG_NAME = "C24 Bank";
   public static final String LOGIDENT = "[WebSync:C24] ";
   public static final String BLZ = "50024024";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "DEFFDEFFXXX";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 6;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String LOGIN_URL = "https://banking.c24.de";
   public static final String LOGOUT_URL = "https://banking.c24.de/logout";
   public static final String TRANSDOWNLOAD_URL = "https://banking.c24.de";
   public static final String TRANSFER_URL = "https://banking.c24.de/transfer";
   public static final String LOGO_PATH = "institutlogo-c24.png";
   public static final String AD_URL = "https://banking.c24.de"; // Fork 1.0.28: c24.bank nicht erreichbar, Banking-Seite geprueft (200)
   public static final String USERNAME_NOTE = "Die C24 Bank hat keine Anmeldekennung. Tragen Sie hier etwas Beliebiges ein, zum Beispiel C24. Beim Abruf öffnet sich ein Browserfenster: Scannen Sie den QR-Code darin mit der C24-App und geben Sie die 6 Ziffern aus der App im Browserfenster ein.";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 10-stellig). Ein Pocket ist ein eigenes Konto: Tragen Sie dessen Kontonummer ein, das sind die letzten 10 Ziffern seiner IBAN.";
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
