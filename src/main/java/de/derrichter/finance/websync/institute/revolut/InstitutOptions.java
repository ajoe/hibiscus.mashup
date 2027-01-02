/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Bankdaten und Vorgaben für Geschäftskonten bei Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import java.util.ArrayList;

public class InstitutOptions {
   public static final String SHORT_NAME = "Revolut";
   public static final String LONG_NAME = "Revolut Business";
   public static final String LOGIDENT = "[WebSync:Revolut] ";
   /** Litauische Bankleitzahl 32500 mit Nullen aufgefüllt: Hibiscus braucht acht Stellen zur Zuordnung des Kontos. */
   public static final String BLZ = "00032500";
   public static final String KONTONUMMER = "";
   public static final String IBAN = "";
   public static final String BIC = "REVOLT21XXX";
   public static final int MIN_PASS_LENGTH = 20;
   public static final int MAX_PASS_LENGTH = 500;
   public static final String INSTITUT_CHARACTERISTICS = "";
   public static final long MAX_DATASYNC_TIME = 473040000000L;
   public static final String API_URL = "https://b2b.revolut.com";
   public static final String API_URL_SANDBOX = "https://sandbox-b2b.revolut.com";
   public static final String SCHLUESSEL_ANLEITUNG = "https://developer.revolut.com/docs/guides/api-console/create-key";
   public static final String LOGO_PATH = "institutlogo-revolut.png";
   public static final String AD_URL = "https://www.revolut.com/de-DE/business/";
   public static final String USERNAME_NOTE =
      "Nur Geschäftskonten (Revolut Business), keine Privatkonten. Eine Anmeldekennung gibt es nicht: Tragen Sie einen Namen für Ihren API-Schlüssel ein, zum Beispiel Revolut. Konten mit demselben Namen nutzen denselben Schlüssel. Der erste Abruf führt Sie durch die Einrichtung.";
   public static final String ACCOUNTNR_NOTE = "Die letzten 10 Ziffern der IBAN aus der Revolut-App";
   public static final ArrayList<String> FIXACCOUNTNR_LIST = new ArrayList<>() {};
   public static final ArrayList<String> BANKNR_LIST = new ArrayList<>() {};
   public static final boolean NEED_SUBACCOUNTNR = false;
   /** Die IBAN kommt beim ersten Abruf von Revolut. */
   public static final boolean ASK_IBAN = false;
   public static final String SUBACCOUNTNR_NOTE = "";
   public static ArrayList<String> FIXSUBACCOUNT_LIST = new ArrayList<>() {};
   public static final boolean NEED_CREDITCARDNR = false;
   public static final String ACCOUNTTYPE1 = "Girokonto";
   public static final String ACCOUNTTYPE2 = "";
   public static final ArrayList<String> EXTRAATTRIBUTES_LIST = new ArrayList<>() {};
   public static final String EXTRAATTRIBUTES_NOTE = "";
}
