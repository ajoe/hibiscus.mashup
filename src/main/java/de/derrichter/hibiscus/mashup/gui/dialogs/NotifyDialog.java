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

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.action.BrowseURL;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.net.URI;
// Fork 1.0.22: Dark-Mode-Support – Systemfarben statt hart codierter Farben
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyleRange;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.events.MouseAdapter;
import org.eclipse.swt.events.MouseEvent;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.wb.swt.SWTResourceManager;

public class NotifyDialog extends SimpleDialog {
   private Image logoImage;
   private Label logoLabel;

   public final void setLogoImage(Image image) {
      this.logoImage = image;
      Logger.trace("logoImage: " + this.logoImage);
      Logger.trace("logoImage (isDisposed?): " + this.logoImage.isDisposed());
      if (this.logoLabel != null && !this.logoLabel.isDisposed()) {
         this.logoLabel.setImage(image);
      }
   }

   public NotifyDialog(int position) {
      super(position);
      this.setSize(500, -1);
      this.setSideImage(SWTUtil.getImage("dialog-information-large.png")); // Fork 1.0.28: neutrales Standardbild fuer Benachrichtigungen (alle Aufrufer setzen es ohnehin selbst)
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      if (this.getText() == null) {
         throw new OperationCanceledException("no text specified to be displayed");
      }

      if (this.logoImage != null) {
         Composite cplogo = new Composite(parent.getParent().getParent(), 0);
         cplogo.moveAbove(parent.getParent());
         cplogo.setLayoutData(new GridData(128));
         GridLayout logogrid = new GridLayout();
         logogrid.marginHeight = 10;
         logogrid.marginWidth = 10;
         cplogo.setLayout(logogrid);
         this.logoLabel = new Label(cplogo, 0);
         this.logoLabel.setLayoutData(new GridData(1808));
         this.setLogoImage(this.logoImage);
      }

      Container con = new SimpleContainer(parent, true);
      String endSeparator = "";
      if (System.getProperty("os.name").contains("Win")) {
         endSeparator = System.lineSeparator();
      }

      final String labelLink = StringCharUtils.extractUrl(this.getText());
      if (!StringCharUtils.isNullOrEmptyOrNothing(labelLink)) {
         Logger.debug("Found URL in thisText (set Label to Link): " + labelLink);
         con.addText(this.getText().substring(0, this.getText().indexOf(labelLink) - 1), true);
         StyledText styledText = new StyledText(con.getComposite(), 64);
         GridData gd_styledText = new GridData(16777216, 16777216, false, false, 1, 1);
         gd_styledText.widthHint = 350;
         gd_styledText.minimumWidth = 350;
         styledText.setLayoutData(gd_styledText);
         styledText.setText(labelLink);
         styledText.setEditable(false);
         styledText.setEnabled(true);
         styledText.setBackground(con.getComposite().getBackground());
         StyleRange styleRange = new StyleRange();
         styleRange.start = styledText.getText().indexOf(labelLink);
         styleRange.length = labelLink.length();
         styleRange.fontStyle = 1;
         // Fork 1.0.22: Dark-Mode-Support – Systemfarbe statt hart codierter Grün
         styleRange.foreground = this.getDisplay().getSystemColor(SWT.COLOR_LINK_FOREGROUND);
         styledText.setStyleRange(styleRange);
         styledText.setCursor(SWTResourceManager.getCursor(21));
         styledText.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseDown(MouseEvent e) {
               try {
                  BrowseURL.browse(new URI(labelLink));
               } catch (Exception ex) {
                  Logger.error("Open URI for Link-Event of lblInfoExtraAtt failed: ", ex);
               }
            }
         });
          styledText.addTraverseListener(event -> { // Fork 1.0.28: Link auch per Enter erreichbar
             if (event.detail == 4) {
                event.doit = false;
                try {
                   BrowseURL.browse(new URI(labelLink));
                } catch (Exception ex) {
                   Logger.error("Open URI for Link-Event of lblInfoExtraAtt failed: ", ex);
                }
             }
          });
         con.addText(this.getText().substring(this.getText().indexOf(labelLink) + labelLink.length() + 1), true);
      } else {
         con.addText(this.getText() + System.lineSeparator() + endSeparator, true);
      }

      ButtonArea buttons = new ButtonArea();
      buttons.addButton(Application.getI18n().tr("OK"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            NotifyDialog.this.close();
         }
      }, null, true, "ok.png");
      con.addButtonArea(buttons);
      this.getShell().setMinimumSize(this.getShell().computeSize(500, -1));
   }
}
