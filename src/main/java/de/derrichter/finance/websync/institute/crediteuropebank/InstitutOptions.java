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
package de.derrichter.finance.websync.institute.crediteuropebank;

import java.util.ArrayList;
import java.util.Date;
import java.util.GregorianCalendar;

public class InstitutOptions {
   public static final String SHORT_NAME = "NexentBank"; // Fork 1.0.22: neuer Name
   public static final String LONG_NAME = "Nexent Bank (früher Credit Europe Bank N.V.)";
   public static final String LOGIDENT = "[WebSync:CreditEuropeBank] ";
   public static final String BLZ = "50020700";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "FBHLDEFFXXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 5;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = new Date().getTime() - new GregorianCalendar(2008, 0, 1).getTimeInMillis();
   public static final String LOGIN_URL = "https://banking.crediteurope.de/web/#";
   public static final String LOGO_PATH = "institutlogo-crediteuropebank.png";
   public static final String AD_URL = "https://www.nexent.de/"; // Fork 1.0.28: crediteuropebank.de nicht mehr erreichbar, Nexent-Seite geprueft (200)
   public static final String USERNAME_NOTE = "Ihre Kundennummer bei der Credit Europe Bank";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer des abzurufenden Kontos";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Tagesgeldkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
