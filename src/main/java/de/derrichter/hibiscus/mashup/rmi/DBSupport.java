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
package de.derrichter.hibiscus.mashup.rmi;

import java.io.File;
import java.io.Serializable;
import java.rmi.RemoteException;
import java.sql.Connection;

public interface DBSupport extends Serializable {
   String getJdbcUrl();

   String getJdbcDriver();

   String getJdbcUsername();

   String getJdbcPassword();

   void checkConnection(Connection conn) throws RemoteException;

   void install() throws RemoteException;

   void execute(Connection conn, File sqlFile) throws RemoteException;

   String getScriptPrefix() throws RemoteException;

   String getSQLTimestamp(String conn) throws RemoteException;

   boolean getInsertWithID() throws RemoteException;

   int getTransactionIsolationLevel() throws RemoteException;
}
