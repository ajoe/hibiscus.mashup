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
import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.gui.dialogs.ShowWebsite;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.input.LabelInput;
import de.willuhn.jameica.gui.input.PasswordInput;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.Color;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.ShellEvent;
import org.eclipse.swt.events.ShellListener;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

public class PinTanTransactionDialog extends AbstractDialog<Object> {
   private static final int WINDOW_WIDTH = SWTUtil.scaledPxWidthDPI(600);
   public static final int MAX_RETRIES = 3;
   private static int minLength = 6;
   private static int maxLength = 6;
   private String checkSource = "";
   private int retries = 0;
   private boolean showPinTan = true;
   private String text = null;
   private String labelText = this.i18n.tr("PIN/mTAN");
   private String errorText = null;
   private String enteredPassword = null;
   private LabelInput error = null;
   private Image logoImage = null;
   private Label logoLabel = null;

   public void setMinMaxLenght(int minL, int maxL) {
      minLength = minL;
      maxLength = maxL;
   }

   public PinTanTransactionDialog(int position) {
      super(position, false);
      this.setSize(WINDOW_WIDTH, -1);
      this.setLabelText("PIN: ");
      this.setSideImage(SWTUtil.getImage("dialog-password.png"));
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

   @Override
   protected void onEscape() {
   }

   public void setText(String text) {
      if (text != null) {
         this.text = text;
      }
   }

   public void setLabelText(String text) {
      if (text != null && text.length() != 0) {
         this.labelText = text;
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

   protected final void setErrorText(String text) {
      if (text != null && text.length() != 0) {
         this.errorText = text;
         if (this.error != null) {
            this.error.setValue(this.errorText);
         }
      }
   }

   public void setShowPassword(boolean show) {
      this.showPinTan = show;
   }

   @Override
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

      final PasswordInput pintanInput = new PasswordInput(this.enteredPassword);
      pintanInput.setName(this.labelText);
      pintanInput.setShowPassword(this.showPinTan);
      container.addInput(pintanInput);
      this.error = new LabelInput(this.errorText);
      this.error.setName("");
      this.error.setColor(Color.ERROR);
      this.error.setValue(this.errorText);
      container.addInput(this.error);
      this.extend(container);
      ((Text)pintanInput.getControl()).addModifyListener(new ModifyListener() {
         @Override
         public void modifyText(ModifyEvent e) {
            PinTanTransactionDialog.this.passwordModified((String)pintanInput.getValue());
         }
      });
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(this.i18n.tr("Ausführen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            PinTanTransactionDialog.this.retries++;
            String p = (String)pintanInput.getValue();
            if (!PinTanTransactionDialog.this.checkPassword(p)) {
               pintanInput.setValue("");
               pintanInput.focus();
               if (PinTanTransactionDialog.this.retries >= 3) {
                  throw new OperationCanceledException(PinTanTransactionDialog.this.i18n.tr("{0} falsche Passwort-Eingaben", Integer.toString(3)));
               }
            } else {
               PinTanTransactionDialog.this.enteredPassword = p;
               PinTanTransactionDialog.this.close();
            }
         }
      }, null, false, "ok.png");
      buttons.addButton(this.i18n.tr("Sichtkontrolle"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            try {
               ShowWebsite a = new ShowWebsite(GUI.getShell(), 16908288);
               ShowWebsite.setWebsiteURL(PinTanTransactionDialog.this.checkSource);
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

   protected boolean checkPassword(String password) {
      if (password != null && password.length() >= minLength && password.length() <= maxLength) {
         return true;
      }

      this.setErrorText(
         this.i18n.tr("Länge der Eingabe ungültig ({0}-{1} Zeichen)", new String[]{String.valueOf(minLength), String.valueOf(maxLength)})
            + " "
            + this.getRetryString()
      );
      return false;
   }

   protected void extend(Container container) throws Exception {
   }

   private String getRetryString() {
      String retries = this.getRemainingRetries() > 1 ? this.i18n.tr("Versuche") : this.i18n.tr("Versuch");
      return this.i18n.tr("Noch") + " " + this.getRemainingRetries() + " " + retries + ".";
   }

   protected void passwordModified(String password) {
   }

   protected int getRemainingRetries() {
      return 3 - this.retries;
   }

   @Override
   protected Object getData() throws Exception {
      return this.enteredPassword;
   }

   public void setCheckViewSource(String checkViewSource) {
      this.checkSource = checkViewSource;
   }
}
