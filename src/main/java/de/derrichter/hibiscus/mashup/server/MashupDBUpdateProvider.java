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
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.plugin.PluginResources;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.sql.version.UpdateProvider;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.rmi.RemoteException;
import java.sql.Connection;

public class MashupDBUpdateProvider implements UpdateProvider {
   private Version version = null;
   private Connection conn = null;
   private Manifest manifest = null;
   private PluginResources res = null;

   protected MashupDBUpdateProvider(Connection conn, Version version) {
      this.conn = conn;
      this.version = version;
      AbstractPlugin p = (AbstractPlugin)Application.getPluginLoader().getPlugin(HibiscusMashup.class);
      this.manifest = p.getManifest();
      this.res = p.getResources();
   }

   @Override
   public synchronized Connection getConnection() throws ApplicationException {
      return this.conn;
   }

   @Override
   public int getCurrentVersion() throws ApplicationException {
      try {
         return this.version.getVersion();
      } catch (RemoteException re) {
         Logger.error("unable to read current version number");
         throw new ApplicationException(this.res.getI18N().tr("Unable to read current version number"));
      }
   }

   @Override
   public ProgressMonitor getProgressMonitor() {
      return Application.getController().getApplicationCallback().getStartupMonitor();
   }

   @Override
   public File getUpdatePath() throws ApplicationException {
      return new File(this.manifest.getPluginDir(), "updates");
   }

   @Override
   public void setNewVersion(int newVersion) throws ApplicationException {
      int current = this.getCurrentVersion();

      try {
         Logger.info("applying new version [" + this.version.getName() + "]: " + newVersion);
         this.version.setVersion(newVersion);
         this.version.store();
      } catch (Exception e) {
         try {
            this.version.setVersion(current);
         } catch (Exception e2) {
            Logger.error("unable to rollback version", e2);
         }

         if (e instanceof ApplicationException) {
            throw (ApplicationException)e;
         }

         Logger.error("unable to read current version number", e);
         throw new ApplicationException(this.res.getI18N().tr("Unable to read current version number"));
      }
   }

   public PluginResources getResources() {
      return this.res;
   }
}
