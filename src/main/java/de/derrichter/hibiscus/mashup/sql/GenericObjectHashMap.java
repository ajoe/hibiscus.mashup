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
import java.util.HashMap;
import java.util.Map;

public class GenericObjectHashMap implements GenericObject {
   protected Map<?, ?> map;

   public Map<?, ?> getMap() {
      return this.map;
   }

   public GenericObjectHashMap() {
      this.map = new HashMap();
   }

   public GenericObjectHashMap(Map<?, ?> map) {
      this.map = map;
   }

   @Override
   public Object getAttribute(String name) throws RemoteException {
      return this.map.get(name);
   }

   public void setAttribute(String key, Object value) {
      ((Map<Object, Object>)this.getMap()).put(key, value);
   }

   @Override
   public String[] getAttributeNames() throws RemoteException {
      return this.map.keySet().toArray(new String[0]); // Fork 1.0.10: (String[])toArray() warf immer eine ClassCastException
   }

   @Override
   public String getID() throws RemoteException {
      return null;
   }

   @Override
   public String getPrimaryAttribute() throws RemoteException {
      return null;
   }

   @Override
   public boolean equals(GenericObject other) throws RemoteException {
      return other instanceof GenericObjectHashMap ? this.getMap().equals(((GenericObjectHashMap)other).getMap()) : false;
   }

   @Override
   public String toString() {
      return this.getMap().entrySet().toString();
   }
}
