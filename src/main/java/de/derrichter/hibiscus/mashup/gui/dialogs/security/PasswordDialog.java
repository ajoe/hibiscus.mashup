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
package de.derrichter.hibiscus.mashup.gui.dialogs.security;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SWTUtil;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.input.LabelInput;
import de.willuhn.jameica.gui.input.PasswordInput;
import de.willuhn.jameica.gui.input.TextInput;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.ScrolledContainer;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.Customizing;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.awt.SystemColor;
// Fork 1.0.9: word-wrap (19 kB) durch commons-text ersetzt
import org.apache.commons.text.WordUtils;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.events.ModifyEvent;
import org.eclipse.swt.events.ModifyListener;
import org.eclipse.swt.events.ShellEvent;
import org.eclipse.swt.events.ShellListener;
import org.eclipse.swt.graphics.Color;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Monitor;
import org.eclipse.swt.widgets.Text;

public class PasswordDialog extends AbstractDialog {
   private static final int WINDOW_WIDTH = SWTUtil.scaledPxWidthDPI(600);
   public static final int MAX_RETRIES = 3;
   private int retries = 0;
   private boolean showPassword = false;
   private TextInput userInput = null;
   private PasswordInput passwordInput = null;
   private String text = null;
   private String userText = null;
   private String labelText = this.i18n.tr("Passwort");
   private String errorText = null;
   private String enteredUsername = null;
   private String enteredPassword = null;
   private LabelInput error = null;
   private boolean smallDisplay = false;

   public PasswordDialog(int position) {
      super(position);
      this.setSize(WINDOW_WIDTH, -1);
      this.setTitle(this.i18n.tr("Passwort"));
      this.setSideImage(SWTUtil.getImage("dialog-password.png"));
      this.smallDisplay = Customizing.SETTINGS.getBoolean("application.scrollview", false);
   }

   @Override
   protected void onEscape() {
   }

   public void setText(String text) {
      if (text != null) {
         this.text = text;
      }
   }

   public void setUsernameText(String text) {
      this.userText = text;
   }

   public void setLabelText(String text) {
      if (text != null && text.length() != 0) {
         this.labelText = text;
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
      this.showPassword = show;
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      Logger.debug("call password-dialg with text: " + this.text);
      if (this.text != null && this.text.length() > 0) {
         if (this.text.contains("<") && this.text.contains(">")) {
            Display display = Display.getCurrent();
            Monitor primary = display.getPrimaryMonitor();
            Rectangle bounds = display.getPrimaryMonitor().getBounds();
            Logger.debug(
               "create dialog on system with: "
                  + bounds.width
                  + "x"
                  + bounds.height
                  + "px and zoom-factor of "
                  + primary.getZoom()
                  + " %, width "
                  + SWTUtil.getDPI()
                  + " DPI on Screen  |  Default SWT Font: ("
                  + display.getSystemFont().getFontData()[0].getName()
                  + " "
                  + display.getSystemFont().getFontData()[0].height
                  + ")"
            );
            Color bgcolor = de.willuhn.jameica.gui.util.Color.BACKGROUND.getSWTColor();
            String[] bgRGBA = new String[]{
               String.valueOf(bgcolor.getRGB().red),
               String.valueOf(bgcolor.getRGB().green),
               String.valueOf(bgcolor.getRGB().blue),
               String.valueOf(bgcolor.getRGBA().alpha)
            };
            Logger.debug("bgcolor.getRGBA(): " + bgRGBA[0] + "," + bgRGBA[1] + "," + bgRGBA[2] + "," + bgRGBA[3]);
            Color fgcolor = de.willuhn.jameica.gui.util.Color.FOREGROUND.getSWTColor();
            String[] fgRGBA = new String[]{
               String.valueOf(fgcolor.getRGB().red),
               String.valueOf(fgcolor.getRGB().green),
               String.valueOf(fgcolor.getRGB().blue),
               String.valueOf(fgcolor.getRGBA().alpha)
            };
            Logger.debug("fgcolor.getRGBA(): " + fgRGBA[0] + "," + fgRGBA[1] + "," + fgRGBA[2] + "," + fgRGBA[3]);
            byte fontSize;
            if (System.getProperty("os.name").contains("Mac")) {
               SystemColor windowTextColor = SystemColor.windowText;
               fgRGBA[0] = String.valueOf(windowTextColor.getRed());
               fgRGBA[1] = String.valueOf(windowTextColor.getGreen());
               fgRGBA[2] = String.valueOf(windowTextColor.getBlue());
               fgRGBA[3] = String.valueOf(windowTextColor.getAlpha());
               Logger.debug("java.awt.SystemColor.windowText: " + fgRGBA[0] + "," + fgRGBA[1] + "," + fgRGBA[2] + "," + fgRGBA[3]);
               fontSize = 13;
            } else if (System.getProperty("os.name").contains("Win")) {
               fontSize = 12;
            } else {
               fontSize = 14;
            }

            Double htmlbgopacity = StringCharUtils.mathRound(Double.valueOf(1.0) / Double.valueOf(255.0) * Double.valueOf(bgRGBA[3]), 2);
            Double htmlfontopacity = StringCharUtils.mathRound(Double.valueOf(1.0) / Double.valueOf(255.0) * Double.valueOf(fgRGBA[3]), 2);
            Logger.debug("htmlbgopacity: " + htmlbgopacity + "   text-opacity: " + htmlfontopacity);
            Composite browserComp = new Composite(parent, 0);
            Logger.debug("dialogWindowWidth: " + WINDOW_WIDTH);
            int browserWidth = WINDOW_WIDTH - SWTUtil.scaledPxWidthDPI(100);
            Logger.debug("contentBrowserWidth: " + browserWidth);
            String simulatedText = this.text
               .replace(" ", " ")
               .replace(" ", " ")
               .replace("&ensp;", " ")
               .replace("&emsp;", " ")
               .replace("<br>", "\n")
               .replaceAll("\\<.*?\\>", "");
            int maxCharWidth = browserWidth / SWTUtil.scaledPxWidthDPI(7);
            Logger.trace("maxCharWidth: " + maxCharWidth);
            // Fork 1.0.9: word-wrap (19 kB, mit guava-mini 15 kB) durch commons-text ersetzt, das das
            // Plugin sowieso mitliefert. Der Text kann dadurch eine Zeile mehr oder weniger ergeben –
            // commons-text zerteilt keine Worte mit Bindestrich, sondern nur zu lange Worte
            String simulatedTextForCount = WordUtils.wrap(simulatedText, maxCharWidth, "\n", true);
            Logger.trace("simulatedTextForCount:\n" + simulatedTextForCount);
            int textLineCount = simulatedTextForCount.split("\r\n|\r|\n").length;
            Logger.debug("textLineCount: " + textLineCount);
            browserComp.setSize(SWTUtil.scaledPxWidthDPI(browserWidth), SWTUtil.scaledPxWidthDPI(16) * ++textLineCount);
            Rectangle clientArea = browserComp.getClientArea();
            Browser browser = new Browser(browserComp, 0);
            browser.setBounds(0, 0, clientArea.width, clientArea.height);
            String browserCode = "<html><body style='background-color: rgba("
               + bgRGBA[0]
               + ", "
               + bgRGBA[1]
               + ", "
               + bgRGBA[2]
               + ", "
               + htmlbgopacity
               + "); color: rgba("
               + fgRGBA[0]
               + ", "
               + fgRGBA[1]
               + ", "
               + fgRGBA[2]
               + ", "
               + htmlfontopacity
               + "); font-family: -apple-system,system-ui,BlinkMacSystemFont,\"Segoe UI\",Roboto,\"Helvetica Neue\",Arial,sans-serif; font-size: "
               + fontSize
               + "px;'>"
               + this.text.replace(" ", " ").replace(" ", " ").replace("&ensp;", " ").replace("&emsp;", " ").replaceAll("\r\n|\r|\n", "<br>")
               + "</body></html>";
            Logger.trace("browserCode: " + browserCode);
            browser.setText(browserCode, true);
            browser.setEnabled(false);
            browserComp.pack();
         } else {
            Container tc = null;
            if (this.smallDisplay && this.text.length() > 500) {
               ScrolledContainer sc = new ScrolledContainer(parent);
               tc = new SimpleContainer(sc.getComposite());
               this.text = this.text + "\n";
            } else {
               tc = new SimpleContainer(parent);
            }

            tc.addText(this.text, true);
         }
      }

      Container spezialcontainer = new SimpleContainer(parent);
      this.extend(spezialcontainer);
      Container container = new SimpleContainer(parent);
      this.userInput = this.userText != null && this.userText.length() > 0 ? new TextInput(null) : null;
      if (this.userInput != null) {
         this.userInput.setValue(this.enteredUsername != null ? this.enteredUsername : Application.getStartupParams().getUsername());
         this.userInput.setName(this.userText);
         this.userInput.setMandatory(true);
         this.userInput.focus();
         container.addInput(this.userInput);
      }

      this.passwordInput = new PasswordInput(this.enteredPassword);
      this.passwordInput.setName(this.labelText);
      this.passwordInput.setShowPassword(this.showPassword);
      if (this.userInput == null) {
         this.passwordInput.focus();
      }

      if (!this.showPassword) {
         container.addPasswordInput(this.passwordInput);
      } else {
         container.addInput(this.passwordInput);
      }

      this.error = new LabelInput(this.errorText);
      this.error.setName("");
      this.error.setColor(de.willuhn.jameica.gui.util.Color.ERROR);
      this.error.setValue(this.errorText);
      container.addInput(this.error);
      ((Text)this.passwordInput.getControl()).addModifyListener(new ModifyListener() {
         @Override
         public void modifyText(ModifyEvent e) {
            PasswordDialog.this.passwordModified((String)PasswordDialog.this.passwordInput.getValue());
         }
      });
      ButtonArea buttons = new ButtonArea();
      buttons.addButton("    " + this.i18n.tr("OK") + "    ", new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            PasswordDialog.this.retries++;
            if (PasswordDialog.this.userInput != null) {
               String u = (String)PasswordDialog.this.userInput.getValue();
               if (!PasswordDialog.this.checkUsername(u)) {
                  return;
               }

               PasswordDialog.this.enteredUsername = u;
            }

            String p = (String)PasswordDialog.this.passwordInput.getValue();
            if (!PasswordDialog.this.checkPassword(p)) {
               PasswordDialog.this.passwordInput.setValue("");
               PasswordDialog.this.passwordInput.focus();
               if (PasswordDialog.this.retries >= 3) {
                  throw new OperationCanceledException(PasswordDialog.this.i18n.tr("{0} falsche Passwort-Eingaben", Integer.toString(3)));
               }
            } else {
               PasswordDialog.this.enteredPassword = p;
               PasswordDialog.this.close();
            }
         }
      }, null, true, "ok.png");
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

   protected boolean checkUsername(String username) {
      boolean set = username != null && username.length() > 0;
      if (!set) {
         this.setErrorText(this.i18n.tr("Bitte geben Sie einen Namen ein."));
         return false;
      } else {
         return true;
      }
   }

   protected boolean checkPassword(String password) {
      return true;
   }

   protected void extend(Container container) throws Exception {
   }

   protected void passwordModified(String password) {
   }

   protected void passwordFlip(Composite dialogCompsite) {
      Logger.debug(" - " + dialogCompsite.toString());
      Control[] dialogControls = dialogCompsite.getChildren();

      for (Control dialogControl : dialogControls) {
         Logger.debug(" - " + dialogControl.toString());
         if (dialogControl instanceof Text) {
            Logger.debug(" -= " + ((Text)dialogControl).getText());
         }

         if (dialogControl instanceof Composite) {
            Control[] compControls = ((Composite)dialogControl).getChildren();

            for (Control compControl : compControls) {
               Logger.debug(" --- " + compControl.toString());
               if (compControl instanceof Text) {
                  Logger.debug(" ---= " + ((Text)compControl).getText());
               }

               if (compControl instanceof Composite) {
                  Control[] compControls2 = ((Composite)compControl).getChildren();

                  for (Control compControl2 : compControls2) {
                     Logger.debug(" ----- " + compControl2.toString());
                     if (compControl2 instanceof Text) {
                        Logger.debug(" -----= " + ((Text)compControl2).getText());
                     }

                     if (compControl2.toString().contains("Zeige Passwort")) {
                        ((Button)compControl2).setText("Maskiere Passwort");
                        ((Button)compControl2).setImage(SWTUtil.getImage("hide.png"));
                        Text currentText = (Text)this.passwordInput.getControl();
                        Composite parent = currentText.getParent();
                        Control[] tabList = parent.getTabList();

                        for (Control tab : tabList) {
                           if (tab == currentText) {
                              char ch = 0;
                              ((Text)tab).setEchoChar(ch);
                              ((Text)tab).setText(currentText.getText());
                           }
                        }

                        parent.setTabList(tabList);
                        parent.requestLayout();
                        break;
                     }

                     if (compControl2.toString().contains("Maskiere Passwort")) {
                        ((Button)compControl2).setText("Zeige Passwort");
                        ((Button)compControl2).setImage(SWTUtil.getImage("eye.png"));
                        Text currentText = (Text)this.passwordInput.getControl();
                        Composite parent = currentText.getParent();
                        Control[] tabList = parent.getTabList();

                        for (Control tab : tabList) {
                           if (tab == currentText) {
                              char ch = '*';
                              ((Text)tab).setEchoChar(ch);
                              ((Text)tab).setText(currentText.getText());
                           }
                        }

                        parent.setTabList(tabList);
                        parent.requestLayout();
                        break;
                     }
                  }
               }
            }
         }
      }
   }

   protected int getRemainingRetries() {
      return 3 - this.retries;
   }

   @Override
   protected Object getData() throws Exception {
      return this.enteredPassword;
   }

   public String getUsername() {
      return this.userInput != null ? (String)this.userInput.getValue() : this.enteredUsername;
   }

   public void setUsername(String username) {
      this.enteredUsername = username;
      if (this.userInput != null) {
         this.userInput.setValue(this.enteredUsername);
      }
   }

   public void setPassword(String password) {
      this.enteredPassword = password;
      if (this.passwordInput != null) {
         this.passwordInput.setValue(this.enteredPassword);
      }
   }
}
