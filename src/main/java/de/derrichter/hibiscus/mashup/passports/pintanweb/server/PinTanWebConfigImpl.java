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

import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.derrichter.hibiscus.mashup.passports.pintanweb.Detail;
import de.derrichter.hibiscus.mashup.passports.pintanweb.PinTanWebConfigFactory;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.willuhn.datasource.GenericObject;
import de.willuhn.datasource.rmi.ObjectNotFoundException;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.system.Settings;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.io.File;
import java.rmi.RemoteException;
import java.util.ArrayList;
import java.util.List;

public class PinTanWebConfigImpl implements PinTanWebConfig {
   private static final Settings settings = new Settings(PinTanWebConfig.class);
   private WebPassport passport = null;
   private File file = null;

   public PinTanWebConfigImpl(WebPassport passport, File file) throws RemoteException {
      this.passport = passport;
      this.file = file;
   }

   @Override
   public Object getAttribute(String attribute) throws RemoteException {
      if ("bank".equals(attribute)) {
         return "Name der Bank erhangeleitet von der BLZ";
      } else if ("blz".equals(attribute)) {
         return this.getBLZ();
      } else if ("bic".equals(attribute)) {
         return this.getBIC();
      } else if ("url".equals(attribute)) {
         return "URL der Bank erhangeleitet von der BLZ";
      } else if ("customerid".equals(attribute)) {
         return "Anmeldename beim Online-Portal";
      } else if ("userid".equals(attribute)) {
         return "Anmeldename beim Online-Portal";
      } else {
         return "bezeichnung".equals(attribute) ? "Die Bezeichnung der Verbindung" : attribute;
      }
   }

   @Override
   public String getDescription() {
      try {
         String name = this.getBezeichnung();
         String bank = "Name der Bank aus WebSyncUtils";
         String url = "URL der Bank aus WebSyncUtils";
         boolean haveName = name != null && name.trim().length() > 0;
         boolean haveBank = bank != null && bank.length() > 0;
         if (!haveBank && !haveName) {
            return url;
         } else if (haveBank && haveName) {
            return name + " - " + bank;
         } else {
            return haveName ? name : bank;
         }
      } catch (Exception e) {
         Logger.error("unable to determine name", e);
         return this.passport.getHost();
      }
   }

   // Fork 1.0.8: Hibiscus 2.14 verlangt getIdentifier() in Configuration (Fehlermeldungen im Bankzugangs-Baum).
   // Ohne @Override, damit der Code auch gegen ältere Hibiscus-Versionen kompiliert; Wert wie in
   // Hibiscus' PinTanConfigImpl: Pfad der Konfigurationsdatei.
   public String getIdentifier() {
      return this.file != null ? this.file.getAbsolutePath() : null;
   }

   @Override
   public Class<Detail> getConfigDialog() throws RemoteException {
      return Detail.class;
   }

   @Override
   public void delete() throws ApplicationException {
      PinTanWebConfigFactory.delete(this);
   }

   @Override
   public String[] getAttributeNames() throws RemoteException {
      return new String[]{"bank", "blz", "bic", "url", "customerid", "userid", "bezeichnung"};
   }

   @Override
   public String getID() throws RemoteException {
      return PinTanWebConfigFactory.toRelativePath(this.getFilename());
   }

   @Override
   public String getPrimaryAttribute() throws RemoteException {
      return "url";
   }

   @Override
   public boolean equals(GenericObject other) throws RemoteException {
      if (other == null) {
         return false;
      } else {
         return this.getID() != null && other.getID() != null ? this.getID().equals(other.getID()) : false;
      }
   }

   @Override
   public String getURL() throws RemoteException {
      return this.passport.getHost();
   }

   @Override
   public void setURL(String url) throws RemoteException {
      if (url != null && url.length() != 0) {
         if (url.startsWith("https://")) {
            Logger.warn("URL entered with https:// prefix, its ok ...");
         }

         Logger.info("saving URL " + url);
         this.passport.setHost(url);
      } else {
         Logger.warn("no url entered");
      }
   }

   @Override
   public String getBLZ() throws RemoteException {
      return this.passport.getBLZ();
   }

   @Override
   public String getBIC() throws RemoteException {
      return this.passport.getBIC();
   }

   @Override
   public String getCustomerId() throws RemoteException {
      return this.passport.getCustomerId();
   }

   @Override
   public void setCustomerId(String customer) throws RemoteException {
      this.passport.setCustomerId(customer);
   }

   @Override
   public String getUserId() throws RemoteException {
      return this.passport.getUserId();
   }

   @Override
   public void setUserId(String user) throws RemoteException {
      this.passport.setUserId(user);
   }

   @Override
   public void setBLZ(String blz) throws RemoteException {
      this.passport.setBLZ(blz);
   }

   @Override
   public void setBIC(String bic) throws RemoteException {
      this.passport.setBIC(bic);
   }

   @Override
   public String getFilename() {
      return this.file.getAbsolutePath();
   }

   @Override
   public String getBezeichnung() throws RemoteException {
      return settings.getString(this.getID() + ".bezeichnung", null);
   }

   @Override
   public void setBezeichnung(String bezeichnung) throws RemoteException {
      settings.setAttribute(this.getID() + ".bezeichnung", bezeichnung);
   }

   @Override
   public Konto[] getKonten() throws RemoteException {
      String[] ids = settings.getList(this.getID() + ".konto", null);
      if (ids != null && ids.length != 0) {
         List<String> fixedIds = new ArrayList<>();
         List<Konto> konten = new ArrayList<>();

         for (int i = 0; i < ids.length; i++) {
            try {
               konten.add((Konto)de.willuhn.jameica.hbci.Settings.getDBService().createObject(Konto.class, ids[i]));
               fixedIds.add(ids[i]);
            } catch (ObjectNotFoundException noe) {
               Logger.warn("account " + ids[i] + " does not exist, removing from list");
            } catch (RemoteException re) {
               throw re;
            }
         }

         if (fixedIds.size() != ids.length) {
            Logger.info("fixing list of assigned accounts");
            settings.setAttribute(this.getID() + ".konto", fixedIds.toArray(new String[fixedIds.size()]));
         }

         return konten.toArray(new Konto[konten.size()]);
      } else {
         return null;
      }
   }

   @Override
   public void setKonten(Konto[] k) throws RemoteException {
      if (k != null && k.length != 0) {
         String[] ids = new String[k.length];

         for (int i = 0; i < k.length; i++) {
            ids[i] = k[i].getID();
         }

         settings.setAttribute(this.getID() + ".konto", ids);
      } else {
         settings.setAttribute(this.getID() + ".konto", (String[])null);
      }
   }

   @Override
   public String getCustomProperty(String name) throws RemoteException {
      return name == null ? null : settings.getString(this.getID() + "." + name, null);
   }

   @Override
   public void setCustomProperty(String name, String value) throws RemoteException {
      if (name != null) {
         settings.setAttribute(this.getID() + "." + name, value);
      }
   }

   @Override
   public WebPassport getPassport() throws RemoteException {
      return this.passport;
   }
}
