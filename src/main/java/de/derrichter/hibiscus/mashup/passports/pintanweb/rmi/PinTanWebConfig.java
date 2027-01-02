/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.hibiscus.mashup.passports.pintanweb.rmi;

import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.willuhn.datasource.GenericObject;
import de.willuhn.jameica.hbci.passport.Configuration;
import de.willuhn.jameica.hbci.rmi.Konto;
import java.rmi.RemoteException;

public interface PinTanWebConfig extends GenericObject, Configuration {
   String getBLZ() throws RemoteException;

   String getBIC() throws RemoteException;

   Konto[] getKonten() throws RemoteException;

   void setKonten(Konto[] konten) throws RemoteException;

   String getURL() throws RemoteException;

   void setURL(String url) throws RemoteException;

   String getCustomerId() throws RemoteException;

   void setCustomerId(String customerId) throws RemoteException;

   String getUserId() throws RemoteException;

   void setUserId(String userId) throws RemoteException;

   void setBLZ(String blz) throws RemoteException;

   void setBIC(String bic) throws RemoteException;

   String getFilename() throws RemoteException;

   WebPassport getPassport() throws RemoteException;

   String getBezeichnung() throws RemoteException;

   void setBezeichnung(String bezeichnung) throws RemoteException;

   String getCustomProperty(String name) throws RemoteException;

   void setCustomProperty(String name, String value) throws RemoteException;
}
