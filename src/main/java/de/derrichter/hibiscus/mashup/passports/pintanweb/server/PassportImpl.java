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
package de.derrichter.hibiscus.mashup.passports.pintanweb.server;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.passports.pintanweb.PinTanWebConfigFactory;
import de.derrichter.hibiscus.mashup.passports.pintanweb.View;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.MashupPassport;
import de.willuhn.datasource.GenericIterator;
import de.willuhn.jameica.hbci.passport.Configuration;
import de.willuhn.jameica.hbci.passport.PassportHandle;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;
import java.util.ArrayList;
import java.util.List;

public class PassportImpl extends UnicastRemoteObject implements MashupPassport {
   private static final long serialVersionUID = -2821379247014830579L;
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
   private Konto konto = null;

   public PassportImpl() throws RemoteException {
   }

   public String getName() throws RemoteException {
      return i18n.tr("PIN/TAN Web (non-HBCI)");
   }

   public String getInfo() throws RemoteException {
      GenericIterator i = PinTanWebConfigFactory.getConfigs();
      return i18n.tr("vorhandene PIN/TAN Web-Konfigurationen: {0}", Integer.toString(i.size()));
   }

   public List<? extends Configuration> getConfigurations() throws RemoteException {
      GenericIterator i = PinTanWebConfigFactory.getConfigs();
      List<Configuration> configs = new ArrayList<>();

      while (i.hasNext()) {
         configs.add((Configuration)i.next());
      }

      return configs;
   }

   public Class<View> getConfigDialog() throws RemoteException {
      return View.class;
   }

   public void init(Konto konto) throws RemoteException {
      this.konto = konto;
   }

   public PassportHandle getHandle() throws RemoteException {
      return (PassportHandle)(new PassportHandleImpl(this));
   }

   protected Konto getKonto() {
      return this.konto;
   }
}
