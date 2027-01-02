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
package de.derrichter.finance.websync.institute.postbanktask;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Postbank";
   public static final String LONG_NAME = "Postbank AG";
   public static final String LOGIDENT = "[WebSync:Postbank] ";
   public static final ArrayList<String> BLZ = new ArrayList<>() {
      {
         this.add("10010010");
         this.add("44010046");
         this.add("36010043");
         this.add("50010060");
         this.add("25010030");
         this.add("20010020");
         this.add("20110022");
         this.add("66010075");
         this.add("37010050");
         this.add("37011000");
         this.add("86010090");
         this.add("54510067");
         this.add("70010080");
         this.add("70110088");
         this.add("76010085");
         this.add("59010066");
         this.add("60010070");
         this.add("50070010");
      }
   };
   public static final String KONTONUMMER = "0666050000";
   public static final String IBAN = "DE97500700100666050000";
   public static final String BIC = "DEUTDEFFXXX";
   public static final int MIN_PASS_LENGTH = 5;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME_TAGESGELD = 31536000000L;
   public static final long MAX_DATASYNC_TIME_SPAR = 31536000000L;
   public static final long MAX_DATASYNC_TIME_ANLAGE = 8553600000L;
   public static final long MAX_DATASYNC_TIME_KREDITKARTE = 47347200000L; // Fork 1.0.28: die Bank zeigt höchstens 18 Monate (vorher 15 Jahre)
   public static final String LOGIN_URL = "https://banking.postbank.de/#/login";
   public static final String LOGO_PATH = "institutlogo-postbankcreditcard.png";
   public static final String AD_URL = "http://www.postbank.de";
   public static final String USERNAME_NOTE = "Ihre Postbank-ID des verwendeten Kontos der Postbank (es handelt sich hier um die Kennung bzw. ID welche bei der Anmeldung benutzt wird)";
   public static final String ACCOUNTNR_NOTE = "Kontonummer des Tagesgeld- oder Anlagekontos (einsehbar im Online-Banking unter Umsätze, in jedem Fall so anzugeben wie dort).";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {
      {
         this.add("10010010 - Postbank Berlin");
         this.add("44010046 - Postbank Dortmund");
         this.add("36010043 - Postbank Essen");
         this.add("50010060 - Postbank Fankfurt am Main");
         this.add("25010030 - Postbank Hannover");
         this.add("20010020 - Postbank Hamburg");
         this.add("20110022 - Postbank Hamburg");
         this.add("66010075 - Postbank Karlsruhe");
         this.add("37010050 - Postbank Köln");
         this.add("37011000 - Postbank Köln - (EasyTrade-Konten)");
         this.add("86010090 - Postbank Leipzig - (Tagesgeld-Konten)");
         this.add("54510067 - Postbank Ludwigshafen");
         this.add("70010080 - Postbank München");
         this.add("70110088 - Postbank München (Spar-Konten)");
         this.add("76010085 - Postbank Nürnberg");
         this.add("59010066 - Postbank Saarbrücken (Tagesgeld-Konten)");
         this.add("60010070 - Postbank Stuttgart");
         this.add("50070010 - Deutsche Bank Frankefurt - Einzahlungen");
      }
   };
   public static final boolean NEED_SUBACCOUNTNR = true;
   public static final String SUBACCOUNTNR_NOTE = "Ihre vollständige 16-stellige Kreditkartennummer oder im Format wie im Online-Banking (maskiert) angegeben. (ohne Leerzeichen)";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = true;
   public static final String ACCOUNTTYPE1 = "";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
