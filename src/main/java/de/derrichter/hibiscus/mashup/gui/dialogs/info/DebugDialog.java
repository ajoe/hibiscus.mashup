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
package de.derrichter.hibiscus.mashup.gui.dialogs.info;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.rmi.DBSupport;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.input.TextAreaInput;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import org.eclipse.swt.widgets.Composite;

public class DebugDialog extends AbstractDialog<Object> {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();

   public DebugDialog(int position) {
      super(position);
      this.setTitle(i18n.tr("Datenbank-Informationen für Hibiscus Mashup"));
      this.setSize(650, -1);
   }

   @Override
   protected Object getData() throws Exception {
      return null;
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      MashupDBService service = (MashupDBService)Application.getServiceFactory().lookup(HibiscusMashup.class, "mashup_db");
      DBSupport driver = service.getDriver();
      StringBuffer sb = new StringBuffer();
      sb.append(i18n.tr("JDBC-Treiber: {0}\n", driver.getJdbcDriver()));
      sb.append(i18n.tr("JDBC-URL: {0}\n", driver.getJdbcUrl()));
      sb.append(i18n.tr("JDBC-Username: {0}\n", driver.getJdbcUsername()));
      sb.append(i18n.tr("JDBC-Passwort: {0}\n", driver.getJdbcPassword()));
      Container container = new SimpleContainer(parent);
      container.addHeadline(i18n.tr("Datenbank-Einstellungen"));
      TextAreaInput text = new TextAreaInput(sb.toString());
      text.setHeight(100);
      container.addPart(text);
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(i18n.tr("Schließen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            DebugDialog.this.close();
         }
      }, null, true, "window-close.png");
      container.addButtonArea(buttons);
      this.getShell().setMinimumSize(this.getShell().computeSize(650, -1));
   }
}
