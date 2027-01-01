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
package de.derrichter.hibiscus.mashup.gui.dialogs;

import org.eclipse.swt.SWT;
import org.eclipse.swt.browser.Browser;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.widgets.Dialog;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Shell;

public class ShowWebsite extends Dialog {
   protected Object result;
   protected Shell shell;
   private static String websiteURL = "";

   public static void setWebsiteURL(String str) {
      websiteURL = str;
   }

   public ShowWebsite(Shell parent, int style) {
      super(parent, style);
      this.setText("SWT Dialog");
   }

   public Object open() {
      this.createContents();
      this.shell.open();
      this.shell.layout();
      Display display = Display.getCurrent();

      while (!this.shell.isDisposed()) {
         if (!display.readAndDispatch()) {
            display.sleep();
         }
      }

      return this.result;
   }

   private void createContents() {
      this.shell = new Shell(this.getParent(), 133216 | SWT.RESIZE); // Fork 1.0.28: Fenster verkleiner-/vergrößerbar
      this.shell.setSize(950, 750);
      this.shell.setText("Sichtkontrolle aktuelle WebClient-Seite");
      Rectangle clientArea = this.shell.getClientArea();
      Browser browser = new Browser(this.shell, 0);
      if (!websiteURL.contains("base64") && !websiteURL.endsWith(".png") && !websiteURL.endsWith(".gif") && !websiteURL.endsWith(".jpg")) {
         browser.setEnabled(false);
      }

      if (websiteURL.contains("base64")) {
         browser.setText("<html><body><img src='" + websiteURL + "' width='920'/></body></html>");
      } else if (!websiteURL.endsWith(".png") && !websiteURL.endsWith(".gif") && !websiteURL.endsWith(".jpg")) {
         browser.setUrl(websiteURL);
      } else {
         browser.setText("<html><body><img src='" + websiteURL + "' width='920'/></body></html>");
      }

      this.shell.setLayout(new FillLayout()); // Fork 1.0.28: Browser füllt das Fenster, kein festes Bounds
      if (!websiteURL.contains("base64")) {
         browser.addListener(3, event -> {
            System.out.println(">> MouseDown on Browser: " + event);
            event.doit = false;
         });
      }
   }
}
