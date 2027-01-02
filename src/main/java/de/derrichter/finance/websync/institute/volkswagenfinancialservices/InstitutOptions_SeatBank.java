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
package de.derrichter.finance.websync.institute.volkswagenfinancialservices;

import java.util.ArrayList;

public class InstitutOptions_SeatBank {
   public static final String SHORT_NAME = "SeatBank";
   public static final String LONG_NAME = "Seat Bank";
   public static final String LOGIDENT = "[WebSync:SeatBank] ";
   public static final String BLZ = "27020800";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "SEATDE21XXX";
   public static final String LOGO_PATH = "institutlogo-seatbank.png";
   public static final String AD_URL = "https://www.seatbank.de/de/home/kontakt.html";
   public static final String USERNAME_NOTE = "Ihre Kundennummer der Bank (haben Sie per Post erhalten)";
   public static final String ACCOUNTNR_NOTE = "Die Kontonummer des abzurufenden Kontos (so wie Teil der IBAN fett-gedruckt im Online-Banking angegeben) oder die 10 letzten Stellen der Kreditkartennummer";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
