/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup;

import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.security.Wallet;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;
import java.text.DateFormat;
import java.text.DecimalFormat;
import java.util.Date;

public class MashupSettings {
   private static Settings settings = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getSettings();
   private static String workPath = null;
   private static Wallet wallet = null;
   private static volatile I18N i18n;
   public static final DateFormat DATEFORMAT = DateFormat.getDateInstance(2, Application.getConfig().getLocale());
   public static final DecimalFormat DECIMALFORMAT = (DecimalFormat)DecimalFormat.getInstance(Application.getConfig().getLocale());

   // Fork 1.0.5: aus Nightly 0.9.48 übernommen (Jameica 2.10.5 vom 11.02.2025)
   public static String getNewJameicaVer() {
      return "2.10.5";
   }

   public static String getNewJameicaReleaseDate() {
      return "20250211";
   }

   public static String getJavaMinVer() {
      return "17.0.0"; // Fork 1.0.7: HtmlUnit 5 und POI 6 brauchen Java 17
   }

   public static String getWorkPath() {
      if (workPath != null) {
         return workPath;
      }

      workPath = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getWorkPath();
      return workPath;
   }

   public static boolean getCachePin() {
      return settings.getBoolean("cachepin", true);
   }

   public static boolean getStorePin() {
      return Application.getStartupParams().getPassword() == null && getCachePin() && settings.getBoolean("storepin", false);
   }

   public static Wallet getWallet() throws Exception {
      if (wallet == null) {
         wallet = new Wallet(HibiscusMashup.class);
         String date = settings.getString("migration.tancache.cleared", null);
         if (date == null) {
            Logger.info("migration: removing cache of used tans");
            wallet.deleteAll("tan.");
            settings.setAttribute("migration.tancache.cleared", HBCI.LONGDATEFORMAT.format(new Date()));
         }
      }

      return wallet;
   }

   public static I18N i18n() {
      if (i18n != null) {
         return i18n;
      }

      i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
      return i18n;
   }

   static {
      DECIMALFORMAT.setMinimumFractionDigits(2);
      DECIMALFORMAT.setMaximumFractionDigits(2);
   }
}
