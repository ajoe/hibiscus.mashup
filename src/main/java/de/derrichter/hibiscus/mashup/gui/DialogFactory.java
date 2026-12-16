/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. Die Dialoge werden direkt
// erzeugt; die Factory ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup.gui;

import de.derrichter.hibiscus.mashup.MashupSettings;
import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.derrichter.hibiscus.mashup.passport.WebPassportPinTanWeb;
import de.willuhn.jameica.hbci.AccountContainer;
import de.willuhn.jameica.hbci.gui.dialogs.PINDialog;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.Base64;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.HashMap;
import java.util.Map;

public class DialogFactory {
   private static Map<String, byte[]> pinCache = new HashMap<>();
   private static long lastTry = 0L;

   public static synchronized String getPIN(WebPassport passport) throws Exception {
      boolean secondTry = System.currentTimeMillis() - lastTry < 600L;
      if (secondTry) {
         Logger.warn("cached pin seems to be wrong, asking user, passport: " + passport.getClass().getName());
         clearPINCache(passport);
      }

      String pin = getCachedPIN(passport);
      if (pin != null && !secondTry) {
         Logger.info("using cached pin, passport: " + passport.getClass().getName());
         lastTry = System.currentTimeMillis();
         return pin;
      } else {
         lastTry = 0L;
         PINDialog dialog = new PINDialog(pin);
         pin = (String)dialog.open();
         setCachedPIN(passport, pin);
         return pin;
      }
   }

   private static String getCachedPIN(WebPassport passport) throws Exception {
      String key = getCacheKey(passport);
      if (key == null) {
         return null;
      }

      byte[] data = null;
      if (MashupSettings.getCachePin()) {
         data = pinCache.get(key);
      }

      if (data == null && MashupSettings.getStorePin()) {
         String s = (String)MashupSettings.getWallet().get(key);
         if (s != null) {
            data = Base64.decode(s);
            Logger.info("pin loaded from wallet");
            pinCache.put(key, data);
         }
      }

      if (data != null) {
         ByteArrayInputStream bis = new ByteArrayInputStream(data);
         ByteArrayOutputStream bos = new ByteArrayOutputStream();
         Application.getSSLFactory().decrypt(bis, bos);
         String s = bos.toString();
         if (s != null && s.length() > 0) {
            return s;
         }
      }

      return null;
   }

   private static void setCachedPIN(WebPassport passport, String pin) throws Exception {
      String key = getCacheKey(passport);
      if (key != null) {
         ByteArrayInputStream bis = new ByteArrayInputStream(pin.getBytes());
         ByteArrayOutputStream bos = new ByteArrayOutputStream();
         Application.getSSLFactory().encrypt(bis, bos);
         byte[] crypted = bos.toByteArray();
         if (MashupSettings.getCachePin()) {
            pinCache.put(key, crypted);
         }

         if (MashupSettings.getStorePin() && passport instanceof WebPassportPinTanWeb) {
            MashupSettings.getWallet().set(key, Base64.encode(crypted));
         }
      }
   }

   public static void clearPINCache(WebPassport passport) {
      if (passport != null) {
         String key = getCacheKey(passport);
         if (key != null) {
            pinCache.remove(key);
         }
      } else {
         pinCache.clear();
      }

      clearPINStore(passport);
   }

   public static void clearPINStore(WebPassport passport) {
      try {
         if (passport != null) {
            String key = getCacheKey(passport);
            if (key != null && MashupSettings.getWallet().get(key) != null) {
               MashupSettings.getWallet().delete(key);
            }
         } else {
            MashupSettings.getWallet().deleteAll("hibiscus.pin.");
         }
      } catch (Exception e) {
         Logger.error("unable to clear pin cache", e);
      }
   }

   private static String getCacheKey(WebPassport passport) {
      if (MashupSettings.getCachePin() && passport != null) {
         String key = null;
         if (passport instanceof WebPassportPinTanWeb) {
            key = ((WebPassportPinTanWeb)passport).getFileName();
         }

         if (key != null) {
            key = "hibiscus.pin." + key;
            Logger.debug("using cache key: " + key);
            return key;
         } else {
            Logger.warn("unknown passport type [" + passport.getClass().getName() + "], don't know, how to cache pin");
            return null;
         }
      } else {
         Logger.debug("pin caching disabled or no passport set");
         return null;
      }
   }

   public static AccountContainer getAccountData(WebPassport passport) {
      return null;
   }
}
