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

import de.derrichter.hibiscus.mashup.rmi.DBSupport;
import de.willuhn.logging.Logger;
import de.willuhn.sql.ScriptExecutor;
import java.io.File;
import java.io.FileReader;
import java.rmi.RemoteException;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public abstract class AbstractDBSupportImpl implements DBSupport {
   private static final long serialVersionUID = -2724899073627593741L;
   private long lastCheck = 0L;

   @Override
   public void execute(Connection conn, File sqlScript) throws RemoteException {
      if (sqlScript != null) {
         sqlScript = new File(sqlScript.getParent(), this.getScriptPrefix() + sqlScript.getName());
         if (!sqlScript.exists()) {
            Logger.debug("file " + sqlScript + " does not exist, skipping");
         } else if (sqlScript.canRead() && sqlScript.exists()) {
            Logger.info("executing sql script: " + sqlScript.getAbsolutePath());
            FileReader reader = null;

            try {
               reader = new FileReader(sqlScript);
               ScriptExecutor.execute(reader, conn);
            } catch (RemoteException re) {
               throw re;
            } catch (Exception e) {
               throw new RemoteException("error while executing sql script " + sqlScript, e);
            } finally {
               try {
                  if (reader != null) {
                     reader.close();
                  }
               } catch (Exception e3) {
                  Logger.error("error while closing file " + sqlScript, e3);
               }
            }
         }
      }
   }

   @Override
   public void install() throws RemoteException {
   }

   @Override
   public int getTransactionIsolationLevel() throws RemoteException {
      return -1;
   }

   @Override
   public void checkConnection(Connection conn) throws RemoteException {
      long newCheck = System.currentTimeMillis();
      if (newCheck - this.lastCheck >= 10000L) {
         Statement s = null;
         ResultSet rs = null;

         try {
            s = conn.createStatement();
            rs = s.executeQuery("select 1");
            this.lastCheck = newCheck;
         } catch (SQLException e) {
            String msg = e.getMessage();
            if (msg != null && msg.indexOf("\n") != -1) {
               msg = msg.substring(0, msg.indexOf("\n"));
            }

            throw new RemoteException(msg);
         } finally {
            try {
               if (rs != null) {
                  rs.close();
               }

               if (s != null) {
                  s.close();
               }
            } catch (Exception e) {
               throw new RemoteException("unable to close statement/resultset", e);
            }
         }
      }
   }
}
