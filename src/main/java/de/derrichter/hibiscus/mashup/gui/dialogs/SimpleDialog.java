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
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.util.ApplicationException;
import org.eclipse.swt.widgets.Composite;

public class SimpleDialog extends AbstractDialog {
   private String text = null;

   public SimpleDialog(int position) {
      super(position);
      this.setSize(400, -1);
      this.setSideImage(SWTUtil.getImage("dialog-information-large.png"));
   }

   public void setText(String text) {
      this.text = text;
   }

   public String getText() {
      return this.text;
   }

   @Override
   protected void onEscape() {
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      if (this.text == null) {
         throw new OperationCanceledException("no text specified to be displayed");
      }

      Container c = new SimpleContainer(parent, true);
      c.addText(this.text, true);
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(Application.getI18n().tr("OK"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            SimpleDialog.this.close();
         }
      }, null, true, "ok.png");
      c.addButtonArea(buttons);
      this.getShell().setMinimumSize(this.getShell().computeSize(400, -1));
   }

   @Override
   protected Object getData() throws Exception {
      return null;
   }
}
