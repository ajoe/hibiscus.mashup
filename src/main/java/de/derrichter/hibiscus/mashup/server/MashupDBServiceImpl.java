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
import de.derrichter.hibiscus.mashup.rmi.DBSupport;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.derrichter.hibiscus.mashup.rmi.Version;
import de.willuhn.datasource.db.DBServiceImpl;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.messaging.QueryMessage;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Level;
import de.willuhn.logging.Logger;
import de.willuhn.sql.version.UpdateProvider;
import de.willuhn.sql.version.Updater;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import de.willuhn.util.MultipleClassLoader;
import de.willuhn.util.ProgressMonitor;
import java.io.File;
import java.rmi.RemoteException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class MashupDBServiceImpl extends DBServiceImpl implements MashupDBService {
   private static final long serialVersionUID = 5173741078773835920L;
   private DBSupport driver = null;

   public MashupDBServiceImpl() throws RemoteException {
      this(SETTINGS.getString("database.driver", DBSupportH2Impl.class.getName()));
   }

   public MashupDBServiceImpl(String driverClass) throws RemoteException {
      System.setProperty(MashupDBServiceImpl.class.getName() + ".schema", "PUBLIC");
      MultipleClassLoader cl = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getManifest().getClassLoader();
      this.setClassloader(cl);
      this.setClassFinder(cl.getClassFinder());
      if (driverClass == null) {
         throw new RemoteException("no mashup-db driver given");
      }

      Logger.info("loading mashup database driver: " + driverClass);

      try {
         Class<?> c = cl.load(driverClass);
         this.driver = (DBSupport)c.getDeclaredConstructor().newInstance();
      } catch (Throwable t) {
         throw new RemoteException("unable to load mashup database driver " + driverClass, t);
      }
   }

   @Override
   public String getName() throws RemoteException {
      I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
      return i18n.tr("Mashup database service");
   }

   protected boolean getAutoCommit() throws RemoteException {
      return SETTINGS.getBoolean("autocommit", super.getAutoCommit());
   }

   protected String getJdbcDriver() throws RemoteException {
      return this.driver.getJdbcDriver();
   }

   protected String getJdbcPassword() throws RemoteException {
      return this.driver.getJdbcPassword();
   }

   protected String getJdbcUrl() throws RemoteException {
      return this.driver.getJdbcUrl();
   }

   protected String getJdbcUsername() throws RemoteException {
      return this.driver.getJdbcUsername();
   }

   @Override
   public void checkConsistency() throws RemoteException, ApplicationException {
      Logger.info("determine current mashup database version");
      Version version = null;

      try {
         version = VersionUtil.getVersion(this, "mashup_db");
         Logger.info("current mashup database version: " + version.getVersion());
      } catch (RemoteException re) {
         Throwable cause = re.getCause();
         if (!(cause instanceof SQLException)) {
            throw re;
         }

         Logger.warn("unable to determine mashup database version - mashup database probably empty, recreating");
         Logger.write(Level.DEBUG, "stacktrace for debugging purpose", re);

         try {
            this.install();
            version = VersionUtil.getVersion(this, "mashup_db");
            Logger.info("current mashup database version: " + version.getVersion());
         } catch (RemoteException re2) {
            Logger.error("unable to recreate mashup database", re2);
            throw re;
         }
      }

      try {
         if (version.getVersion() == 58 || version.getVersion() == 68) {
            version.setVersion(1);
            Logger.debug("Version der Mashup-DB wurde/wird auf 1 gesetzt um 58 oder 68 zu korrigieren...");
         }

         Logger.info("init mashup-db update provider");
         UpdateProvider provider = new MashupDBUpdateProvider(this.getConnection(), version);
         Logger.info("mashup-update-provider connection: " + provider.getConnection());
         Logger.info("mashup-update-provider currentVersion: " + provider.getCurrentVersion());
         Logger.info("mashup-update-provider update-path: " + provider.getUpdatePath());
         Updater updater = new Updater(provider);
         updater.execute();
         Logger.info("mashup-db updates finished");
      } catch (Exception e) {
         Throwable t = e;

         for (int i = 0; i < 10 && t != null; i++) {
            if (t instanceof SQLException) {
               SQLException se = (SQLException)t;
               int code = se.getErrorCode();
               if (code == 90131) {
                  Logger.error("found buggy h2 driver, update jameica first", e);
                  I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
                  throw new ApplicationException(i18n.tr("Bitte aktualisiere erst Jameica auf Version 2.8.2 oder höher"));
               }
            }

            t = t.getCause();
         }

         throw new ApplicationException(e);
      }
   }

   protected Connection getConnection() throws RemoteException {
      try {
         return super.getConnection();
      } catch (RemoteException re) {
         Application.getMessagingFactory().getMessagingQueue("jameica.error").sendMessage(new QueryMessage(re));
         throw re;
      }
   }

   @Override
   public void install() throws RemoteException {
      I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
      ProgressMonitor monitor = Application.getCallback().getStartupMonitor();
      monitor.setStatusText(i18n.tr("Installing Mashup"));
      this.driver.install();
      Manifest mf = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getManifest();
      File file = new File(mf.getPluginDir() + File.separator + "sql", "create.sql");
      this.driver.execute(this.getConnection(), file);
   }

   @Override
   public String getSQLTimestamp(String content) throws RemoteException {
      return this.driver.getSQLTimestamp(content);
   }

   protected boolean getInsertWithID() throws RemoteException {
      return this.driver.getInsertWithID();
   }

   protected void checkConnection(Connection conn) throws SQLException {
      try {
         this.driver.checkConnection(conn);
      } catch (RemoteException re) {
         throw new SQLException(re.getMessage());
      }

      super.checkConnection(conn);
   }

   protected int getTransactionIsolationLevel() throws RemoteException {
      return this.driver.getTransactionIsolationLevel();
   }

   @Override
   public DBSupport getDriver() throws RemoteException {
      return this.driver;
   }

   @Override
   public int executeUpdate(String query, String... params) throws RemoteException {
      if (!this.isStarted()) {
         throw new RemoteException("mashup-db service not started");
      }

      Connection conn = this.getConnection();
      PreparedStatement ps = null;

      try {
         ps = conn.prepareStatement(query);
         if (params != null) {
            for (int i = 0; i < params.length; i++) {
               Object o = params[i];
               if (o == null) {
                  ps.setNull(i + 1, 0);
               } else {
                  ps.setObject(i + 1, params[i]);
               }
            }
         }

         int count = ps.executeUpdate();
         conn.commit();
         return count;
      } catch (SQLException e) {
         Logger.error("error while executing mashup-db sql update", e);
         Application.getMessagingFactory().getMessagingQueue("jameica.error").sendMessage(new QueryMessage(e));
         throw new RemoteException("error while executing mashup-db sql update: " + e.getMessage(), e);
      } finally {
         if (ps != null) {
            try {
               ps.close();
            } catch (Throwable t2) {
               Logger.error("error while closing statement", t2);
            }
         }
      }
   }
}
