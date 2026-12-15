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
import de.derrichter.hibiscus.mashup.rmi.Version;
import de.willuhn.datasource.db.AbstractDBObject;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;

public class VersionImpl extends AbstractDBObject implements Version {
   private static final long serialVersionUID = -5693390324363840763L;

   public VersionImpl() throws RemoteException {
   }

   @Override
   public String getPrimaryAttribute() throws RemoteException {
      return "name";
   }

   protected String getTableName() {
      return "version";
   }

   @Override
   public String getName() throws RemoteException {
      return (String)this.getAttribute("name");
   }

   @Override
   public int getVersion() throws RemoteException {
      Integer i = (Integer)this.getAttribute("version");
      return i == null ? 0 : i;
   }

   @Override
   public void setVersion(int newVersion) throws RemoteException {
      if (newVersion < 0) {
         throw new RemoteException("version cannot be smaller than zero");
      }

      this.setAttribute("version", newVersion);
   }

   @Override
   public void setName(String name) throws RemoteException {
      this.setAttribute("name", name);
   }

   protected void insertCheck() throws ApplicationException {
      I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();

      try {
         if (this.getName() == null || this.getName().length() == 0) {
            throw new ApplicationException(i18n.tr("No name for version"));
         }
      } catch (RemoteException re) {
         Logger.error("error while checking version", re);
         throw new ApplicationException(i18n.tr("Error while checking version"));
      }

      super.insertCheck();
   }

   protected void updateCheck() throws ApplicationException {
      this.insertCheck();
   }

   @Override
   public void insert() throws RemoteException, ApplicationException {
      this.setVersion(this.getVersion());
      super.insert();
   }
}
