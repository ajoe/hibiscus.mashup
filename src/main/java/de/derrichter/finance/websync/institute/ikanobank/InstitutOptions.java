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
package de.derrichter.finance.websync.institute.ikanobank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "IkanoBank";
   public static final String LONG_NAME = "Ikano Bank AB (publ)";
   public static final String LOGIDENT = "[WebSync:IkanoBank] ";
   public static final String BLZ = "51210600";
   public static final String BLZ2 = "51430300";
   public static final String KONTONUMMER = "4110049113";
   public static final String IBAN = "DE71512106004110049113";
   public static final String BIC = "BNPADEFFXXX";
   public static final String BIC2 = "NDEADEFFXXX";
   public static final int MIN_PASS_LENGTH = 8;
   public static final int MAX_PASS_LENGTH = 30;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 315360000000L;
   public static final String LOGIN_URL = "https://www.ikano-storeportal.de/plus-iss/iss/login.xhtml?prodCode=IB1DP&_ga=2.62082665.476520232.1520414199-2052144078.1481700067&&&&&&&&&&&&&&&&&&&&&&source=DE_Br_Brand&searchString=CjwKCAjwtuOlBhBREiwA7agf1iHrS4SgK9a_Rsb9PG2Osxx0CDX-PPKoLbm2Z9vTZKfJXgByU6rxLBoCRZIQAvD_BwE";
   public static final String TRANS_URL = "https://www.ikano-storeportal.de/plus-iss/iss/auth/showTransactions/transactions.xhtml?dswid=531";
   public static final String LOGO_PATH = "institutlogo-ikanobank.png";
   public static final String AD_URL = "http://www.ikanobank.de";
   public static final String USERNAME_NOTE = "Vorzugsweise Ihre Vertragsnummer. Alternativ Ihr Benutzername oder die Kartennummer (Beginnt mit 627598024)";
   public static final String ACCOUNTNR_NOTE = "";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("4110049113 - Ikano Bank allgemein");
         this.add("4110049113 - Ikano Rote MasterCard® Karte");
         this.add("4110049113 - Ikano Fleks Horten Tagesgeld");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {
      {
         this.add("51210600 - BNP Paribas S.A.");
      }
   };
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Tagesgeld o. Rote MasterCard";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
