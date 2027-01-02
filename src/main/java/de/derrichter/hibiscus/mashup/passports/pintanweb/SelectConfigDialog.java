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

import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.TablePart;
import de.willuhn.jameica.gui.parts.table.FeatureSummary;
import de.willuhn.jameica.gui.util.ButtonArea;
import de.willuhn.jameica.gui.util.LabelGroup;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import org.eclipse.swt.widgets.Composite;

public class SelectConfigDialog extends AbstractDialog<Object> {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
   private PinTanWebConfig selected = null;
   private String text = null;

   public SelectConfigDialog(int position) {
      super(position);
      this.setTitle(i18n.tr("Auswahl der PIN/TAN Web-Konfiguration"));
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      LabelGroup group = new LabelGroup(parent, i18n.tr("Konfiguration"));
      group.addText(this.text == null ? i18n.tr("Bitte wählen Sie die zu verwendende PIN/TAN Web-Konfiguration aus") : this.text, true);
      final TablePart table = new TablePart(PinTanWebConfigFactory.getConfigs(), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            if (context != null && context instanceof PinTanWebConfig) {
               SelectConfigDialog.this.selected = (PinTanWebConfig)context;
               SelectConfigDialog.this.close();
            }
         }
      });
      table.addColumn(i18n.tr("Bank"), "bank");
      table.addColumn(i18n.tr("Alias-Name"), "bezeichnung");
      table.addColumn(i18n.tr("URL"), "url");
      table.addColumn(i18n.tr("Kundenkennung"), "customerid");
      table.setMulti(false);
      table.addFeature(new FeatureSummary());
      table.paint(parent);
      ButtonArea buttons = new ButtonArea(parent, 2);
      buttons.addButton(i18n.tr("Übernehmen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            SelectConfigDialog.this.selected = (PinTanWebConfig)table.getSelection();
            if (SelectConfigDialog.this.selected != null) {
               SelectConfigDialog.this.close();
            }
         }
      }, null, true);
      buttons.addButton(i18n.tr("Abbrechen"), context -> {
         throw new OperationCanceledException();
      });
   }

   public void setText(String text) {
      this.text = text;
   }

   @Override
   protected Object getData() throws Exception {
      return this.selected;
   }
}
