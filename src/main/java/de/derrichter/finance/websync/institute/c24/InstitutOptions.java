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
package de.derrichter.finance.websync.institute.c24;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "C24";
   public static final String LONG_NAME = "C24 Bank";
   public static final String LOGIDENT = "[WebSync:C24] ";
   public static final String BLZ = "50024024"; // Fork 1.0.23: Korrekte C24 Bank BLZ (10010123 gehört zu Olinda/Qonto)
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 6;
   public static final String INSTITUT_CHARACTERISTICS = "QR-Code Login über Banking-App";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String LOGIN_URL = "https://banking.c24.de";
   public static final String LOGOUT_URL = "https://banking.c24.de/logout";
   public static final String TRANSDOWNLOAD_URL = "https://banking.c24.de";
   public static final String TRANSFER_URL = "https://banking.c24.de/transfer";
   public static final String LOGO_PATH = "institutlogo-c24.png";
   public static final String AD_URL = "https://www.c24.bank";
   public static final String USERNAME_NOTE = "C24 verwendet QR-Code Login. Bitte scannen Sie den QR-Code mit Ihrer C24 Banking-App und geben Sie die 6-stellige PIN ein.";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 10-stellig)";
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
