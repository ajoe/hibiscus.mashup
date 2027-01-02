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

public class InstitutOptions_gebuehrenfrei {
   public static final String SHORT_NAME = "gebührenfrei.de";
   public static final String LONG_NAME = "gebührenfrei.de (Advanzia Bank)";
   public static final String LOGIDENT = "[WebSync:gebührenfrei.de] ";
   public static final String BLZ = "00000344";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "ADVZLULLXXX";
   public static final String LOGIN_URL = "https://mein.gebuhrenfrei.com/b2c/de/";
   public static final String LOGO_PATH = "institutlogo-gebuehrenfrei.png";
   public static final String AD_URL = "https://www.advanzia.com/de-de/privatkunden"; // Fork 1.0.28: gebührenfrei.de nicht mehr erreichbar, Advanzia-Seite geprueft (200)
   public static final String USERNAME_NOTE = "Ihre Anmeldekennung wie beim Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Die letzten 13 Stellen der IBAN des abzurufenden Kontos; finden Sie in einer PDF-Rechnung";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   public static final String SUBACCOUNTNR_NOTE = "Von welchem Anbieter ist die Kreditkarte";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {
      {
         this.add("gebührenfrei.de");
      }
   };
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Kreditkartenkonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
