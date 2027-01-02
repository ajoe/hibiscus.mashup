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
package de.derrichter.hibiscus.mashup.passports.pintanweb;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.passport.MashupPassport;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;

public class View extends AbstractView {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();

   @Override
   public void bind() throws Exception {
      GUI.getView().setTitle(i18n.tr("PIN/TAN Web-Konfigurationen"));
      final Controller control = new Controller(this);
      Container c = new SimpleContainer(this.getParent());
      c.addText(i18n.tr("Klicken Sie auf \"PIN/TAN Web-Zugang anlegen\", um einen neuen Bank-Zugang über das PIN/TAN Web-Verfahren einzurichten."), true);
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(i18n.tr("PIN/TAN Web-Zugang anlegen"), context -> {
         try {
            control.handleCreate();
         } catch (Exception e) {
            e.printStackTrace();
         }
      }, null, false, "document-new.png");
      buttons.paint(this.getParent());
      control.getConfigList().paint(this.getParent());
      Object ctx = this.getCurrentObject();
      if (ctx instanceof MashupPassport) {
         GUI.getDisplay().asyncExec(new Runnable() {
            @Override
            public void run() {
               View.this.setCurrentObject(null);
               Logger.info("starting wizzard for creation of new passport");

               try {
                  control.handleCreate();
               } catch (Exception e) {
                  e.printStackTrace();
               }
            }
         });
      }
   }
}
