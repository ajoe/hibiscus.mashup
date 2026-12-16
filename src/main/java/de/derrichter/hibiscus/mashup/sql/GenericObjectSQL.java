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
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. GenericObject-Implementierungen
// kommen aus dem JDBC-Layer; die Klasse ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup.sql;

import de.willuhn.datasource.GenericObject;
import java.rmi.RemoteException;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;

public class GenericObjectSQL implements GenericObject {
   private HashMap<String, Object> data;
   private String idfeld;
   private String table;
   private String pa;

   public String getIdfeld() {
      return this.idfeld;
   }

   public String getTable() {
      return this.table;
   }

   public GenericObjectSQL(String idfeld, String primaryattr, String table, ResultSet ret) throws SQLException {
      this(idfeld, table, ret);
      this.pa = primaryattr;
   }

   public GenericObjectSQL(String idfeld, String table, ResultSet ret) throws SQLException {
      this.idfeld = idfeld;
      this.table = table;
      this.pa = idfeld;
      ResultSetMetaData rsmd = ret.getMetaData();
      this.data = new HashMap<>();

      for (int i = 1; i <= rsmd.getColumnCount(); i++) {
         String name = rsmd.getColumnLabel(i).toLowerCase();
         if (this.data.containsKey(name)) {
            int nr = 0;

            while (this.data.containsKey(name + nr)) {
               nr++;
            }

            name = name + nr;
         }

         this.data.put(name, ret.getObject(i));
      }
   }

   @Override
   public Object getAttribute(String name) throws RemoteException {
      return this.data.get(name);
   }

   @Override
   public String[] getAttributeNames() throws RemoteException {
      return this.data.keySet().toArray(new String[0]);
   }

   @Override
   public String getID() throws RemoteException {
      return this.data.get(this.idfeld).toString();
   }

   @Override
   public String getPrimaryAttribute() throws RemoteException {
      return this.pa;
   }

   @Override
   public boolean equals(GenericObject other) throws RemoteException {
      return false;
   }

   @Override
   public String toString() {
      return this.data.entrySet().toString();
   }

   public boolean isEmpty(String s) throws RemoteException {
      Object o = this.getAttribute(s);
      return o == null || o.toString().isEmpty();
   }

   public void setAttribute(String key, Object value) {
      this.data.put(key, value);
   }
}
