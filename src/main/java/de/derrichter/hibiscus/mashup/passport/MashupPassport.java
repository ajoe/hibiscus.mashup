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
package de.derrichter.hibiscus.mashup.passport;

import de.willuhn.jameica.hbci.rmi.Konto;
import java.rmi.Remote;
import java.rmi.RemoteException;
import java.util.List;

public interface MashupPassport extends Remote {
   void init(Konto konto) throws RemoteException;

   String getName() throws RemoteException;

   String getInfo() throws RemoteException;

   MashupPassportHandle getMashupHandle() throws RemoteException;

   Class getConfigDialog() throws RemoteException;

   List<? extends Configuration> getConfigurations() throws RemoteException;
}
