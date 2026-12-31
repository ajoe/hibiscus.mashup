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
package de.derrichter.hibiscus.mashup.manager;

import de.willuhn.logging.Logger;
import java.util.Hashtable;
import java.util.Properties;

public final class WebPassportUtils {
   public static final int LOG_NONE = 0;
   public static final int LOG_ERR = 1;
   public static final int LOG_WARN = 2;
   public static final int LOG_INFO = 3;
   public static final int LOG_DEBUG = 4;
   public static final int LOG_DEBUG2 = 5;
   public static final int LOG_INTERN = 6;
   private static Hashtable<ThreadGroup, Properties> configs;

   private static void initDataStructures() {
      configs = new Hashtable<>();
   }

   private WebPassportUtils() {
   }

   public static synchronized void init(Properties props) throws Exception {
      try {
         initThread(props);
         Logger.info("This is " + version());
      } catch (Exception e) {
         throw new Exception("*** error while initializing WebMashup for Hibiscus", e);
      }
   }

   public static synchronized void initThread(Properties props) throws Exception {
      ThreadGroup threadgroup = Thread.currentThread().getThreadGroup();

      try {
         Properties config = new Properties();
         if (props != null) {
            config.putAll(props);
         }

         synchronized (configs) {
            configs.put(threadgroup, config);
         }

         Logger.debug("initialized WebMashup for thread group " + threadgroup.getName());
      } catch (Exception ex) {
         throw new Exception("*** could not init WebMashup for thread group " + threadgroup.getName(), ex);
      }
   }

   public static String getParam(String st, String def) throws Exception {
      Properties config = getParams();
      if (config == null) {
         throw new Exception("EXCMSG_THREAD_NOTINIT");
      } else {
         return config.getProperty(st, def);
      }
   }

   public static Properties getParams() {
      new Properties();
      ThreadGroup threadgroup = Thread.currentThread().getThreadGroup();
      synchronized (configs) {
         return configs.get(threadgroup);
      }
   }

   public static String getParam(String st) throws Exception {
      return getParam(st, null);
   }

   public static void setParam(String key, String value) throws Exception {
      Properties config = getParams();
      if (config == null) {
         throw new Exception("EXCMSG_THREAD_NOTINIT");
      }

      synchronized (config) {
         if (value != null) {
            config.setProperty(key, value);
         } else {
            config.remove(key);
         }
      }
   }

   public static String version() {
      return "WebSync4Java-1.0.0";
   }

   static {
      initDataStructures();
   }
}
