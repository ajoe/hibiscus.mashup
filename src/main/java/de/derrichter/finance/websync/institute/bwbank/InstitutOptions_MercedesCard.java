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
package de.derrichter.finance.websync.institute.bwbank;

import java.util.ArrayList;
import java.util.Date;
import java.util.GregorianCalendar;

public class InstitutOptions_MercedesCard {
   public static final String SHORT_NAME = "MercedesCard";
   public static final String LONG_NAME = "MercedesCard Visa Kartenservice";
   public static final String LOGIDENT = "[WebSync:MercedesCard] ";
   public static final String BLZ = "60050101";
   public static final String KONTONUMMER = "0002785419";
   public static final String IBAN = "DE75600501010002785419";
   public static final String BIC = "SOLADEST600";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 5;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = new Date().getTime() - new GregorianCalendar(2000, 0, 1).getTimeInMillis();
   public static final String LOGIN_URL = "https://kso.bw-bank.de/";
   public static final String LOGO_PATH = "institutlogo-mercedescard.png";
   public static final String AD_URL = "https://www.mercedes-creditcard.de";
   public static final String USERNAME_NOTE = "Ihre 16-stellige Kreditkartennummer";
   public static final String ACCOUNTNR_NOTE = "";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("0002785419 - MercedesCard Visa Kartenservice");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = true;
   public static final String ACCOUNTTYPE1 = "";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
