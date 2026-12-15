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
package de.derrichter.hibiscus.mashup.passports.pintanweb;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.derrichter.hibiscus.mashup.passports.pintanweb.server.PassportHandleImpl;
import de.willuhn.jameica.gui.AbstractControl;
import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.input.Input;
import de.willuhn.jameica.gui.input.TextInput;
import de.willuhn.jameica.gui.parts.CheckedContextMenuItem;
import de.willuhn.jameica.gui.parts.ContextMenu;
import de.willuhn.jameica.gui.parts.ContextMenuItem;
import de.willuhn.jameica.gui.parts.TablePart;
import de.willuhn.jameica.gui.parts.table.FeatureSummary;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.gui.action.PassportTest;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.messaging.StatusBarMessage;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;
import java.util.List;

public class Controller extends AbstractControl {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
   private PinTanWebConfig config = null;
   private TablePart configList = null;
   private Input url = null;
   private Input blz = null;
   private Input bic = null;
   private Input customerId = null;
   private Input userId = null;
   private Input bezeichnung = null;
   private TablePart kontoList = null;

   public Controller(AbstractView view) {
      super(view);
   }

   public PinTanWebConfig getConfig() {
      if (this.config == null) {
         this.config = (PinTanWebConfig)this.getCurrentObject();
      }

      return this.config;
   }

   public TablePart getConfigList() throws RemoteException {
      if (this.configList != null) {
         return this.configList;
      }

      this.configList = new TablePart(PinTanWebConfigFactory.getConfigs(), (Action)context ->
         GUI.startView(Detail.class, context));
      this.configList.addColumn(i18n.tr("Name der Bank"), "bank");
      this.configList.addColumn(i18n.tr("Alias-Name"), "bezeichnung");
      this.configList.addColumn(i18n.tr("Bankleitzahl"), "blz");
      this.configList.addColumn(i18n.tr("Main-URL"), "url");
      ContextMenu ctx = new ContextMenu();
      ctx.addItem(new CheckedContextMenuItem(i18n.tr("Öffnen"), context -> {
         if (context != null) {
            try {
               GUI.startView(Detail.class, context);
            } catch (Exception e) {
               Logger.error("error while loading config", e);
               GUI.getStatusBar().setErrorText(Controller.i18n.tr("Fehler beim Anlegen der Konfiguration für einen PIN/TAN Web-Zugang"));
            }
         }
      }, "document-open.png"));
      ctx.addItem(new ContextMenuItem(i18n.tr("PIN/TAN Web-Zugang und Konto anlegen"), context -> {
      }, "document-new.png"));
      ctx.addItem(ContextMenuItem.SEPARATOR);
      ctx.addItem(new CheckedContextMenuItem(i18n.tr("Löschen..."), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            Controller.this.handleDelete((PinTanWebConfig)context);
         }
      }, "user-trash-full.png"));
      this.configList.setContextMenu(ctx);
      this.configList.setMulti(false);
      this.configList.setRememberColWidths(true);
      this.configList.setRememberOrder(true);
      this.configList.addFeature(new FeatureSummary());
      return this.configList;
   }

   public Input getBLZ() throws RemoteException {
      if (this.blz != null) {
         return this.blz;
      }

      this.blz = new TextInput(this.getConfig().getBLZ());
      this.blz.setEnabled(true);
      this.blz.setName(i18n.tr("Bankleitzahl"));
      this.blz.setMandatory(true);
      return this.blz;
   }

   public Input getBIC() throws RemoteException {
      if (this.bic != null) {
         return this.bic;
      }

      this.bic = new TextInput(this.getConfig().getBIC());
      this.bic.setEnabled(true);
      this.bic.setName(i18n.tr("BIC"));
      this.bic.setMandatory(true);
      return this.bic;
   }

   public TablePart getKontoAuswahl() throws RemoteException {
      if (this.kontoList == null) {
         this.kontoList = new KontoList(this.getConfig());
      }

      return this.kontoList;
   }

   public Input getURL() throws RemoteException {
      if (this.url != null) {
         return this.url;
      }

      this.url = new TextInput(this.getConfig().getURL());
      this.url.setEnabled(true);
      this.url.setName(i18n.tr("Main-URL des Servers"));
      this.url.setMandatory(true);
      return this.url;
   }

   public Input getBezeichnung() throws RemoteException {
      if (this.bezeichnung != null) {
         return this.bezeichnung;
      }

      this.bezeichnung = new TextInput(this.getConfig().getBezeichnung());
      this.bezeichnung.setComment(i18n.tr("Angabe optional"));
      this.bezeichnung.setName(i18n.tr("Alias-Name"));
      return this.bezeichnung;
   }

   public Input getCustomerId() throws RemoteException {
      if (this.customerId != null) {
         return this.customerId;
      }

      this.customerId = new TextInput(this.getConfig().getCustomerId(), 20);
      this.customerId.setName(i18n.tr("Kundennummer"));
      this.customerId.setMandatory(true);
      return this.customerId;
   }

   public Input getUserId() throws RemoteException {
      if (this.userId != null) {
         return this.userId;
      }

      this.userId = new TextInput(this.getConfig().getUserId(), 20);
      this.userId.setName(i18n.tr("Anmeldekennung"));
      this.userId.setMandatory(true);
      return this.userId;
   }

   public synchronized void handleDelete(PinTanWebConfig config) {
      if (config != null) {
         try {
            if (!Application.getCallback().askUser(i18n.tr("Wollen Sie diese Konfiguration wirklich löschen?"))) {
               return;
            }

            PinTanWebConfigFactory.delete(config);
            GUI.startView(View.class, null);
            Application.getMessagingFactory().sendMessage(new StatusBarMessage(i18n.tr("Konfiguration gelöscht"), 0));
         } catch (OperationCanceledException oce) {
            Logger.info("operation cancelled");
         } catch (ApplicationException ae) {
            Application.getMessagingFactory().sendMessage(new StatusBarMessage(ae.getMessage(), 1));
         } catch (Exception e) {
            Logger.error("error while deleting config", e);
            Application.getMessagingFactory().sendMessage(new StatusBarMessage(i18n.tr("Löschen fehlgeschlagen: {0}", e.getMessage()), 1));
         }
      }
   }

   public synchronized void handleTest() {
      if (this.handleStore()) {
         try {
            new PassportTest().handleAction(new PassportHandleImpl(this.getConfig()));
         } catch (ApplicationException ae) {
            GUI.getStatusBar().setErrorText(ae.getMessage());
         } catch (RemoteException e) {
            Logger.error("error while testing passport (Controller.java)", e);
            GUI.getStatusBar().setErrorText(i18n.tr("Fehler beim Testen der PIN/TAN Web Konfiguration. Bitte prüfen Sie das Protokoll. ") + e.getMessage());
         }
      }
   }

   public synchronized void handleCreate() throws Exception {
      I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
      PinTanWebConfig conf = null;

      try {
         Logger.info("creating new pin/tan web config");
         conf = PinTanWebConfigFactory.create();
         Logger.debug("creating new pin/tan web config done; starting Detail-View ...");
         GUI.startView(Detail.class, conf);
         GUI.getStatusBar().setSuccessText(i18n.tr("PIN/TAN Web Konfiguration erfolgreich erstellt. Bitte klicken Sie \"Speichern\" zum Übernehmen."));
      } catch (ApplicationException e) {
         Logger.error("error while creating config (Controller.java)", e);
         GUI.getStatusBar().setErrorText(i18n.tr(e.getMessage()));
      }
   }

   public synchronized boolean handleStore() {
      try {
         Logger.info("storing pin/tan-web config has called ...");
         PinTanWebConfig config = this.getConfig();
         Logger.info("PIN/TAN-Web Konfiguration die nun geprüft und angepasst wird ..." + config);
         Konto[] konten = null;
         List<?> checked = this.getKontoAuswahl().getItems();
         if (checked != null && checked.size() > 0) {
            konten = checked.toArray(new Konto[checked.size()]);
         }

         config.setKonten(konten);
         config.setURL((String)this.getURL().getValue());
         config.setUserId((String)this.getUserId().getValue());
         config.setCustomerId((String)this.getCustomerId().getValue());
         config.setBLZ((String)this.getBLZ().getValue());
         config.setBIC((String)this.getBIC().getValue());
         config.setBezeichnung((String)this.getBezeichnung().getValue());
         PinTanWebConfigFactory.store(config);
         GUI.getStatusBar().setSuccessText(i18n.tr("Konfiguration gespeichert"));
         return true;
      } catch (ApplicationException e) {
         Logger.error("error while storing config", e);
         GUI.getStatusBar().setErrorText(i18n.tr(e.getMessage()));
      } catch (Throwable t) {
         Logger.error("error while creating config", t);
         GUI.getStatusBar().setErrorText(i18n.tr("Fehler beim Speichern der Konfiguration"));
      }

      return false;
   }
}
