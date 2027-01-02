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
package de.derrichter.finance.websync.institute.dkbvisa;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "DKB-Visa";
   public static final String LONG_NAME = "Deutsche Kreditbank AG (DKB) (VISA)"; // Fork 1.0.28: Kurzname (DKB) fuer die Bank-Suche
   public static final String LOGIDENT = "[WebSync:DKB-Visa] ";
   public static final String BLZ = "12030000";
   public static final String KONTONUMMER = "0001999333";
   public static final String IBAN = "DE63120300000001999333";
   public static final String BIC = "BYLADEM1001";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 38;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 94521600000L;
   public static final String LOGIN_URL = "https://banking.dkb.de/login";
   public static final String SELECT_URL = "https://www.ib.dkb.de/banking/finanzstatus/kontoumsaetze?$event=init";
   public static final String CSV_URL = "https://www.ib.dkb.de/banking/finanzstatus/kreditkartenumsaetze?$event=csvExport";
   public static final String LOGOUT_URL = "https://banking.dkb.de/logout";
   public static final String LOGO_PATH = "institutlogo-dkbvisa.png";
   public static final String AD_URL = "https://www.dkb.de";
   public static final String USERNAME_NOTE = "Ihre Anmeldekennung des Online-Banking Kontonummer oder falls vergeben der Anmeldename (oder z. B. auch seine Zugangsdaten für ein Konto mit Vollmacht, Anmelde-Kontonummer eines Bevollmächtigten: z. B. 1234567890-01 angeben)";
   public static final String ACCOUNTNR_NOTE = "Ihre Kontonummer (meist 10-stellig)";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {
      {
         this.add("0001999333 - Deutsche Kreditbank AG (VISA)");
      }
   };
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = true;
   public static final String SUBACCOUNTNR_NOTE = "Von der Kreditkartennummer die ersten vier Ziffern, gefolgt von acht Sternchen und den letzten vier Ziffern also im Format 1234********5678 (dazwischen also 8x *)";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = true;
   public static final String ACCOUNTTYPE1 = "";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
