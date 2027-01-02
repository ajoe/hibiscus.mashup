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
package de.derrichter.hibiscus.mashup.gui.dialogs.security;

import de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend;
import de.derrichter.hibiscus.mashup.gui.dialogs.ShowWebsite;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.dialogs.SimpleDialog;
import de.willuhn.jameica.gui.input.LabelInput;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.Color;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import org.eclipse.swt.events.ShellEvent;
import org.eclipse.swt.events.ShellListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

public class BankingAppTransactionDialog extends SimpleDialog {
   private static final int WINDOW_WIDTH = SWTUtil.scaledPxWidthDPI(600);
   private String checkSource = "";
   private String text = null;
   private String errorText = null;
   private LabelInput error = null;
   private Image logoImage = null;
   private Label logoLabel = null;

   public BankingAppTransactionDialog(int position) {
      super(position);
      this.setSize(WINDOW_WIDTH, -1);
      this.setSideImage(SWTUtil.getImage("locked.png")); // Fork 1.0.28: App-Freigabe ist Sicherheit, kein Passwort (kein Smartphone-Icon im Standard-Set)
      this.setPanelText("");
      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      SynchronizeSession session = service.get(WebSynchronizeBackend.class).getCurrentSession();
      Konto konto = session != null ? session.getKonto() : null;
      if (konto != null) {
         try {
            this.setTitle(this.i18n.tr(konto.getBezeichnung() + " [" + konto.getBLZ() + "]"));
         } catch (Exception e) {
            Logger.error("unable to determine account data", e);
         }
      }
   }

   protected void onEscape() {
   }

   @Override
   public void setText(String text) {
      if (text != null) {
         this.text = text;
      }
   }

   public final void setLogoImage(Image image) {
      this.logoImage = image;
      Logger.trace("logoImage: " + this.logoImage);
      Logger.trace("logoImage (isDisposed?): " + this.logoImage.isDisposed());
      if (this.logoLabel != null && !this.logoLabel.isDisposed()) {
         this.logoLabel.setImage(image);
      }
   }

   protected void paint(Composite parent) throws Exception {
      Container container = new SimpleContainer(parent);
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

      container.addText(
         "Für diesen Auftrag wird keinerlei Haftung übernommen.\nSie haben hier unten die Möglichkeit der Sichtkontrolle und sind in der Sorgfaltspflicht!"
            + System.getProperty("line.separator"),
         true,
         Color.ERROR
      );
      if (this.text != null && this.text.length() > 0) {
         container.addText(this.text, true);
      }

      this.error = new LabelInput(this.errorText);
      this.error.setName("");
      this.error.setColor(Color.ERROR);
      this.error.setValue(this.errorText);
      container.addInput(this.error);
      this.extend(container);
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(this.i18n.tr("Ausführen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            BankingAppTransactionDialog.this.close();
         }
      }, null, false, "ok.png");
      buttons.addButton(this.i18n.tr("Sichtkontrolle"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            try {
               ShowWebsite a = new ShowWebsite(GUI.getShell(), 16908288);
               ShowWebsite.setWebsiteURL(BankingAppTransactionDialog.this.checkSource);
               a.open();
            } catch (OperationCanceledException oce) {
               Logger.info(oce.getMessage());
               return;
            } catch (Exception e) {
               Logger.error("error while opening checkview-website dialog", e);
            }
         }
      }, null, true, "inspect.png");
      buttons.addButton(this.i18n.tr("Abbrechen"), context -> {
         throw new OperationCanceledException("Dialog abgebrochen");
      }, null, false, "process-stop.png");
      container.addButtonArea(buttons);
      this.addShellListener(new ShellListener() {
         @Override
         public void shellClosed(ShellEvent e) {
            throw new OperationCanceledException("dialog cancelled via close button");
         }

         @Override
         public void shellActivated(ShellEvent e) {
         }

         @Override
         public void shellDeactivated(ShellEvent e) {
         }

         @Override
         public void shellDeiconified(ShellEvent e) {
         }

         @Override
         public void shellIconified(ShellEvent e) {
         }
      });
      this.getShell().setMinimumSize(this.getShell().computeSize(WINDOW_WIDTH, -1));
   }

   protected void extend(Container container) throws Exception {
   }

   public void setCheckViewSource(String checkViewSource) {
      this.checkSource = checkViewSource;
   }
}
