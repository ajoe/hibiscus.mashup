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
package de.derrichter.hibiscus.mashup.utils;

import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.input.AbstractInput;
import de.willuhn.jameica.gui.input.CheckboxInput;
import de.willuhn.jameica.gui.input.Input;
import de.willuhn.jameica.gui.input.RadioInput;
import de.willuhn.jameica.gui.parts.Button;
import de.willuhn.jameica.gui.util.Color;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Customizing;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swt.widgets.Text;

public abstract class Container extends de.willuhn.jameica.gui.util.Container {
   protected I18N i18n = Application.getI18n();
   private Button passwordButton;
   protected ScheduledFuture<?> autoHide;

   public Container(boolean fullSize) {
      super(fullSize);
   }

   @Override
   public void addLabelPair(String name, Input input) {
      int align = Customizing.SETTINGS.getBoolean("application.view.labels.alignleft", false) ? 32 : 128;
      GridData labelGrid = new GridData(align);
      labelGrid.verticalAlignment = 2;
      GridLayout gl = new GridLayout(2, false);
      gl.marginHeight = 0;
      gl.marginLeft = 0;
      gl.marginRight = 30;
      this.getComposite().setLayout(gl);
      if (input instanceof AbstractInput) {
         int style = ((AbstractInput)input).getStyleBits();
         if ((style & 1808) == 1808) {
            labelGrid.verticalAlignment = 1;
         }
      }

      Label label = GUI.getStyleFactory().createLabel(this.getComposite(), 0);
      label.setText(name != null ? name : "");
      if (input.isMandatory() && Application.getConfig().getMandatoryLabel()) {
         label.setForeground(Color.ERROR.getSWTColor());
      }

      label.setLayoutData(labelGrid);
      input.paint(this.getComposite(), 250);
      input.setData("jameica.label", label);
   }

   @Override
   public void addInput(Input input) {
      if (!(input instanceof CheckboxInput) && !(input instanceof RadioInput)) {
         this.addLabelPair(input.getName(), input);
      } else {
         this.addCheckable(input, input.getName());
      }
   }

   public void addPasswordInput(final Input input) {
      final Composite comp = new Composite(this.getComposite(), 0);
      GridLayout gl = new GridLayout(3, false);
      gl.marginHeight = 0;
      gl.marginWidth = 0;
      comp.setLayout(gl);
      String name = input.getName();
      int align = Customizing.SETTINGS.getBoolean("application.view.labels.alignleft", false) ? 32 : 128;
      GridData labelGrid = new GridData(align);
      labelGrid.verticalAlignment = 2;
      if (input instanceof AbstractInput) {
         int style = ((AbstractInput)input).getStyleBits();
         if ((style & 1808) == 1808) {
            labelGrid.verticalAlignment = 1;
         }
      }

      Label label = GUI.getStyleFactory().createLabel(comp, 0);
      label.setText(name != null ? name : "");
      if (input.isMandatory() && Application.getConfig().getMandatoryLabel()) {
         label.setForeground(Color.ERROR.getSWTColor());
      }

      label.setLayoutData(labelGrid);
      input.paint(comp, 340);
      ((Text)input.getControl()).addModifyListener(new ModifyListener() {
         private boolean hasChanged = false;
         private int charCountBefore = 0;
         private int charCountNow = 0;

         @Override
         public void modifyText(ModifyEvent e) {
            this.charCountNow = ((Text)input.getControl()).getCharCount();
            if (this.charCountNow > this.charCountBefore + 1) {
               Logger.trace("user input more then one char at time, must represent an insert operation: disable eye-button");
               Container.this.passwordButton.setEnabled(false);
               this.hasChanged = true;
            } else if (((Text)input.getControl()).getCharCount() > 0 && !this.hasChanged) {
               Logger.trace("user input started from empty field: enable eye-button");
               Container.this.passwordButton.setEnabled(true);
               this.hasChanged = true;
            } else if (((Text)input.getControl()).getCharCount() <= 0 && this.hasChanged) {
               Logger.trace("all character removed from textfield and is empty: disable eye-button");
               Container.this.passwordButton.setEnabled(false);
               this.hasChanged = false;
            }

            this.charCountBefore = ((Text)input.getControl()).getCharCount();
         }
      });
      this.passwordButton = new Button("", new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            ScheduledThreadPoolExecutor exec = new ScheduledThreadPoolExecutor(1);
            Runnable hideInput = new Runnable() {
               @Override
               public void run() {
                  Display.getDefault().syncExec(new Runnable() {
                     @Override
                     public void run() {
                        try {
                           Logger.trace("input is not masked since 15 seconds!, switch to masked and deactivate the eye-button for security");
                           ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEchoChar('*');
                           ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEnabled(true);
                           Container.this.passwordButton.setIcon("eye.png");
                           Container.this.passwordButton.setEnabled(false);
                        } catch (Exception error) {
                           if (!comp.isDisposed()) {
                              Logger.error("re-hide the input failed:\n", error);
                           }
                        }
                     }
                  });
               }
            };
            if (Character.valueOf(((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).getEchoChar()).equals('*')) {
               Logger.trace("input is masked, switch to un-masked");
               ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEnabled(false);
               ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEchoChar('\u0000');
               Container.this.passwordButton.setIcon("hide.png");
               Container.this.autoHide = exec.schedule(hideInput, 15L, TimeUnit.SECONDS);
            } else {
               Container.this.autoHide.cancel(true);
               Logger.trace("input is not masked, switch to masked");
               ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEchoChar('*');
               ((Text)((Composite)comp.getChildren()[1]).getChildren()[0]).setEnabled(true);
               Container.this.passwordButton.setIcon("eye.png");
            }
         }
      }, null, false, "eye.png");
      this.passwordButton.setEnabled(false);

      try {
         this.passwordButton.paint(comp);
      } catch (RemoteException error) {
         Logger.error("failed to paint the switch-button for password-unhide: " + ExceptionUtils.getStackTrace(error));
      }

      input.setData("jameica.label", label);
   }

   private void addCheckable(Input checkable, String text) {
      if (text != null && checkable.getName() == null) {
         checkable.setName(text);
      }

      GridData labelGrid = new GridData(768);
      labelGrid.horizontalSpan = 2;
      Composite comp = new Composite(this.getComposite(), 0);
      GridLayout gl = new GridLayout(2, false);
      gl.marginHeight = 0;
      gl.marginWidth = 0;
      comp.setLayout(gl);
      comp.setLayoutData(labelGrid);
      checkable.paint(comp, 40);
   }
}
