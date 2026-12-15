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
package de.derrichter.hibiscus.mashup.server;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.derrichter.hibiscus.mashup.rmi.Version;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.datasource.rmi.DBService;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;

public class VersionUtil {
   public static Version getVersion(DBService service, String name) throws RemoteException, ApplicationException {
      if (name != null && name.length() != 0) {
         DBIterator list = service.createList(Version.class);
         list.addFilter("name = ?", new Object[]{new String[]{name}});
         if (list.hasNext()) {
            return (Version)list.next();
         }

         Version v = (Version)service.createObject(Version.class, null);
         v.setName(name);
         v.store();
         return null;
      } else {
         I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
         throw new ApplicationException(i18n.tr("No name for version"));
      }
   }

   public static int deleteAll(MashupDBService service, String prefix) throws RemoteException {
      if (prefix != null && prefix.length() != 0) {
         if (prefix.indexOf("%") == -1 && prefix.indexOf("_") == -1) {
            return service.executeUpdate("delete from version where name like ?", prefix + ".%");
         } else {
            throw new RemoteException("no wildcards allowed in prefix");
         }
      } else {
         throw new RemoteException("no prefix given");
      }
   }

   public static int delete(MashupDBService service, String name) throws RemoteException {
      if (name != null && name.length() != 0) {
         return service.executeUpdate("delete from version where name = ?", name);
      } else {
         throw new RemoteException("no name given");
      }
   }
}
