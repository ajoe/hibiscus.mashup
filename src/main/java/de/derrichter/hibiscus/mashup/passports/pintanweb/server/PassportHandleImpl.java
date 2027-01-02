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
import de.derrichter.hibiscus.mashup.manager.WebHandler;
import de.derrichter.hibiscus.mashup.passport.AbstractWebPassport;
import de.derrichter.hibiscus.mashup.passport.MashupPassportHandle;
import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.derrichter.hibiscus.mashup.passports.pintanweb.PinTanWebConfigFactory;
import de.derrichter.hibiscus.mashup.passports.pintanweb.SelectConfigDialog;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.willuhn.datasource.GenericIterator;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class PassportHandleImpl extends UnicastRemoteObject implements MashupPassportHandle {
   private static final long serialVersionUID = -4982908975972268584L;
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
   private WebPassport webPassport = null;
   private WebHandler handler = null;
   private PassportImpl passport = null;
   private PinTanWebConfig config = null;

   public PassportHandleImpl(PassportImpl passport) throws RemoteException {
      this.passport = passport;
   }

   public PassportHandleImpl(PinTanWebConfig config) throws RemoteException {
      this.config = config;
   }

   public WebHandler open(WebHandler handler) throws RemoteException, ApplicationException {
      if (this.isOpen()) {
         return handler;
      }

      Logger.info("open pin/tan web passport");

      try {
         if (this.config == null && this.passport == null) {
            throw new ApplicationException(i18n.tr("Keine Konfiguration oder Konto ausgewählt"));
         }

         if (this.config == null && this.passport != null && this.passport.getKonto() != null) {
            this.config = PinTanWebConfigFactory.findByKonto(this.passport.getKonto());
         }

         if (this.config == null) {
            GenericIterator list = PinTanWebConfigFactory.getConfigs();
            if (list == null || list.size() == 0) {
               throw new ApplicationException(i18n.tr("Bitte legen Sie zuerst eine PIN/TAN Web-Konfiguration an"));
            }

            if (list.size() == 1) {
               this.config = (PinTanWebConfig)list.next();
            } else {
               SelectConfigDialog d = new SelectConfigDialog(1);

               try {
                  this.config = (PinTanWebConfig)d.open();
               } catch (OperationCanceledException oce) {
                  throw oce;
               } catch (Exception e) {
                  Logger.error("error while choosing config", e);
                  throw new ApplicationException(i18n.tr("Fehler bei der Auswahl der PIN/TAN Web-Konfiguration"));
               }
            }
         }

         if (this.config == null) {
            throw new ApplicationException(i18n.tr("Keine PIN/TAN Web-Konfiguration für dieses Konto definiert"));
         }

         Logger.debug("using passport file " + this.config.getFilename());
         this.webPassport = this.config.getPassport();
         AbstractWebPassport ap = (AbstractWebPassport)this.webPassport;
         ap.setPersistentData("hibiscus.context.config", this.config);
         String cannationalacc = this.config.getCustomProperty("cannationalacc");
         if (cannationalacc != null) {
            ap.setPersistentData("cannationalacc", cannationalacc);
         }

         Logger.info("[PIN/TAN Web] url         : " + this.config.getURL());
         Logger.info("[PIN/TAN Web] blz         : " + this.config.getBLZ());
         return handler;
      } catch (RemoteException re) {
         this.close();
         throw re;
      } catch (ApplicationException ae) {
         this.close();
         throw ae;
      } catch (Exception e) {
         this.close();
         Logger.error("error while opening pin/tan web passport", e);
         throw new RemoteException("error while opening pin/tan web passport", e);
      }
   }

   public boolean isOpen(Object handler) throws RemoteException {
      return handler != null && this.webPassport != null;
   }

   public void close(Object handler) throws RemoteException {
      if (this.webPassport != null || handler != null) {
         try {
            Logger.info("closing pin/tan passport");
            Logger.close();
         } catch (Exception ignored) {
         }

         this.webPassport = null;
         handler = null;
         Logger.info("pin/tan web passport closed");
      }
   }

   @Override
   public WebHandler open() throws RemoteException, ApplicationException {
      if (this.isOpen()) {
         return this.handler;
      }

      Logger.info("open pin/tan web passport");

      try {
         if (this.config == null && this.passport == null) {
            throw new ApplicationException(i18n.tr("Keine Konfiguration oder Konto ausgewählt"));
         }

         if (this.config == null && this.passport != null && this.passport.getKonto() != null) {
            this.config = PinTanWebConfigFactory.findByKonto(this.passport.getKonto());
         }

         if (this.config == null) {
            GenericIterator list = PinTanWebConfigFactory.getConfigs();
            if (list == null || list.size() == 0) {
               throw new ApplicationException(i18n.tr("Bitte legen Sie zuerst eine PIN/TAN-Konfiguration an"));
            }

            if (list.size() == 1) {
               this.config = (PinTanWebConfig)list.next();
            } else {
               SelectConfigDialog d = new SelectConfigDialog(1);

               try {
                  this.config = (PinTanWebConfig)d.open();
               } catch (OperationCanceledException oce) {
                  throw oce;
               } catch (Exception e) {
                  Logger.error("error while choosing config", e);
                  throw new ApplicationException(i18n.tr("Fehler bei der Auswahl der PIN/TAN-Konfiguration"));
               }
            }
         }

         if (this.config == null) {
            throw new ApplicationException(i18n.tr("Keine PIN/TAN-Konfiguration für dieses Konto definiert"));
         }

         Logger.debug("using passport file " + this.config.getFilename());
         this.webPassport = this.config.getPassport();
         AbstractWebPassport ap = (AbstractWebPassport)this.webPassport;
         ap.setPersistentData("hibiscus.context.config", this.config);
         String cannationalacc = this.config.getCustomProperty("cannationalacc");
         if (cannationalacc != null) {
            ap.setPersistentData("cannationalacc", cannationalacc);
         }

         Logger.info("[PIN/TAN Web] url         : " + this.config.getURL());
         Logger.info("[PIN/TAN Web] blz         : " + this.config.getBLZ());
         Logger.info("[PIN/TAN Web] bic         : " + this.config.getBIC());
         this.handler = new WebHandler(this.webPassport);
         return this.handler;
      } catch (RemoteException re) {
         this.close();
         throw re;
      } catch (ApplicationException ae) {
         this.close();
         throw ae;
      } catch (Exception e) {
         this.close();
         Logger.error("error while opening pin/tan passport", e);
         throw new RemoteException("error while opening pin/tan passport", e);
      }
   }

   @Override
   public boolean isOpen() throws RemoteException {
      return this.handler != null && this.webPassport != null;
   }

   @Override
   public void close() throws RemoteException {
      if (this.webPassport != null || this.handler != null) {
         try {
            Logger.info("closing pin/tan web passport");
            this.handler.close();
         } catch (Exception ignored2) {
         }

         this.webPassport = null;
         this.handler = null;
         Logger.info("pin/tan web passport closed");
      }
   }
}
