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
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. Die Web-Passports kommen
// direkt aus dem BeanService; die Klasse ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup;

import de.derrichter.hibiscus.mashup.passport.MashupPassport;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ClassFinder;
import java.util.Enumeration;
import java.util.Hashtable;

public class PassportRegistry {
   private static Hashtable<String, Class<?>> passportsByName = null;
   private static Hashtable<String, Class<?>> passportsByClass = null;

   public static synchronized void init() {
      if (passportsByClass == null && passportsByName == null) {
         passportsByClass = new Hashtable<>();
         passportsByName = new Hashtable<>();

         try {
            Logger.info("searching for available passports");
            BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
            ClassFinder finder = Application.getPluginLoader().getManifest(HibiscusMashup.class).getClassLoader().getClassFinder();
            Class[] found = finder.findImplementors(MashupPassport.class);

            for (Class<?> c : found) {
               try {
                  MashupPassport p = (MashupPassport)service.get(c);
                  Application.getCallback().getStartupMonitor().setStatusText("init passport " + p.getName());
                  passportsByName.put(p.getName(), c);
                  passportsByClass.put(c.getName(), c);
                  Logger.info("  " + p.getName() + " [" + p.getClass().getName() + "]");
               } catch (Exception e) {
                  Logger.error("failed, skipping passport", e);
               }
            }
         } catch (ClassNotFoundException cn) {
            Logger.warn("no passports found");
         } catch (Throwable t) {
            Logger.error("error while searching for passports", t);
         }
      }
   }

   private static MashupPassport load(Class<?> c) throws Exception {
      if (c == null) {
         return null;
      }

      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      MashupPassport p = (MashupPassport)service.get(c);
      Logger.debug("[" + c.getName() + "][" + p.getName() + "] instantiated successfully");
      return p;
   }

   public static MashupPassport findByName(String name) throws Exception {
      if (name == null) {
         return null;
      }

      init();
      return load(passportsByName.get(name));
   }

   public static MashupPassport findByClass(String classname) throws Exception {
      if (classname == null) {
         return null;
      }

      init();
      return load(passportsByClass.get(classname));
   }

   public static MashupPassport[] getPassports() throws Exception {
      init();
      Enumeration<Class<?>> e = passportsByName.elements();
      MashupPassport[] passports = new MashupPassport[passportsByName.size()];
      int i = 0;

      while (e.hasMoreElements()) {
         passports[i++] = load(e.nextElement());
      }

      return passports;
   }
}
