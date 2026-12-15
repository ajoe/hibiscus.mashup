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
package de.derrichter.finance.websync.institute.lbb;

import java.util.ArrayList;

public class InstitutOptions_LBBVisa {
   public static final String SHORT_NAME = "LBB-VISA";
   public static final String LONG_NAME = "Landesbank Berlin (VISA)";
   public static final String LOGIDENT = "[WebSync:LBB-VISA] ";
   public static final String BLZ = "10050000";
   public static final String KONTONUMMER = "0190706880";
   public static final String IBAN = "DE66100500000190706880";
   public static final String BIC = "BELADEBEXXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "needTransPurpFusion";
   public static final long MAX_DATASYNC_TIME = 315360000000L;
   public static final String MAIN_URL = "https://kkb.lbb.de";
   public static final String API_URL = "https://kkb.lbb.de/api/program/kkb/";
   public static final String POSTBOX_URL = "https://kkb.lbb.de/postbox/overview";
   public static final String LOGO_PATH = "institutlogo-lbbvisa.png";
   public static final String AD_URL = "https://portal.lbb.de/site/lbb/portal";
   public static final String USERNAME_NOTE = "Benutzername den Sie per 1-Cent-Überweisung auf Ihr Girokonto oder per Brief erhalten haben";
   public static final String ACCOUNTNR_NOTE = "Die Kreditkartennummer der abzurufenden Karte";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("0190706880 - Landesbank Berlin (VISA)");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "Von welchem Anbieter ist die Kreditkarte";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {
      {
         this.add("LBB");
      }
   };
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Kreditkartenkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
