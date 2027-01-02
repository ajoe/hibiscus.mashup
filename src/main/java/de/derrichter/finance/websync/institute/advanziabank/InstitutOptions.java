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
package de.derrichter.finance.websync.institute.advanziabank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Advanzia";
   public static final String LONG_NAME = "Advanzia Bank S.A.";
   public static final String LOGIDENT = "[WebSync:Advanzia] ";
   public static final String BLZ = "00000344";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "ADVZLULLXXX";
   public static final int MIN_PASS_LENGTH = 6;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "needTransPurpFusion";
   public static final long MAX_DATASYNC_TIME = 273040000000L;
   public static final String LOGIN_URL = "https://mein.advanzia.com/b2b/de/";
   public static final String LOGIN_URL_TG = "https://mein.advanziakonto.com";
   public static final String LOGO_PATH = "institutlogo-advanziabank.png";
   public static final String AD_URL = "https://www.advanzia.com/de-de/privatkunden";
   public static final String USERNAME_NOTE = "Ihr(e) Zugangsnummer/Benutzername für den Login auf der Webseite des Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Die letzten 13 Stellen der IBAN des abzurufenden Kontos; finden Sie in einer PDF-Rechnung";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {
      {
         this.add("Kreditkarte");
         this.add("Tagesgeldkonto");
      }
   };
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
