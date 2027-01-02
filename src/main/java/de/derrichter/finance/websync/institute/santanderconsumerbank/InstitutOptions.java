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
package de.derrichter.finance.websync.institute.santanderconsumerbank;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Openbank"; // Fork 1.0.28: neuer Name
   public static final String LONG_NAME = "Openbank (früher Santander Consumer Bank AG)"; // Fork 1.0.28: neuer Name, alter Name in Klammern
   public static final String LOGIDENT = "[WebSync:Santander] ";
   public static final ArrayList<String> BLZ = new ArrayList<>() {
      {
         this.add("31010833");
         this.add("50033300");
      }
   };
   public static final String KONTONUMMER = "8810011520";
   public static final String IBAN = "DE35310108338810011520";
   public static final String BIC = "SCFBDE33XXX";
   public static final int MIN_PASS_LENGTH = 7;
   public static final int MAX_PASS_LENGTH = 99;
   public static final String INSTITUT_CHARACTERISTICS = "needTransDateAndOrValutaFusion";
   public static final long MAX_DATASYNC_TIME = 31104000000L;
   public static final long MAX_DATASYNC_TIME_KARTE = 63072000000L; // Fork 1.0.24: 730 Tage, so lange stehen Abrechnungen in der Postbox (Issue #21)
   public static final String URL = "https://securebank.santander.de";
   public static final String LOGIN_URL = "https://meine.santander.de/olb";
   public static final String LOGO_PATH = "institutlogo-santanderconsumerbank.png";
   public static final String AD_URL = "https://www.openbank.de/"; // Fork 1.0.28: alte Santander-URL lieferte 404, Openbank-Seite geprueft (200)
   public static final String USERNAME_NOTE = "Ihr(e) Zugangsnummer/Benutzername für den Login auf der Webseite des Online-Banking";
   public static final String ACCOUNTNR_NOTE = "Die IBAN des abzurufenden Kontos welche die Kontonummer enthält, finden Sie unter https://meine.santander.de/olb";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {
      {
         this.add("31010833 - Santander Consumer Bank");
         this.add("50033300 - Santander Consumer Bank - Tagesgeld");
      }
   };
   public static final boolean NEED_SUBACCOUNTNR = true;
   public static final String SUBACCOUNTNR_NOTE = "16-stellige Kreditkartennummer (der abzurufenden Karte)";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {
      {
         this.add("Girokonto");
         this.add("Geld-Management-Konto");
         this.add("Tagesgeldkonto");
      }
   };
   public static final boolean NEED_CREDITCARDNR = true;
   public static final String ACCOUNTTYPE1 = "Onlinekonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";

   // Fork 1.0.24: Karten haben wie in WebPull eine 16-stellige Nummer als Unterkonto (Issue #21)
   public static long maxAbrufzeit(String unterkonto) {
      return unterkonto != null && unterkonto.replaceAll("\\s+", "").matches("\\d{16}") ? MAX_DATASYNC_TIME_KARTE : MAX_DATASYNC_TIME;
   }
}
