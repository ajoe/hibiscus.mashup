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
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.input.TextInput;
import de.willuhn.jameica.gui.parts.Button;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.services.TransportService;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.ConsoleMonitor;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.jameica.transport.Transport;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URL;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.swt.events.KeyAdapter;
import org.eclipse.swt.events.KeyEvent;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.graphics.Point;
import org.eclipse.swt.graphics.Rectangle;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Canvas;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

public class CaptchaDialog extends PasswordDialog {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
   private InputStream image = null;
   private String data = null;
   private String text = null;
   private TextInput solution = null;
   private Button applyButton = null;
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

   public CaptchaDialog(String url, int position) throws ApplicationException {
      this(new ByteArrayInputStream(fetch(url)), position);
   }

   public CaptchaDialog(InputStream imageStream, int position) throws ApplicationException {
      super(1);
      this.setSideImage(SWTUtil.getImage("dialog-question-large.png")); // Fork 1.0.28: Captcha ist eine Frage/Aufgabe, kein Passwort
      String titleText = null;
      String dialogText = null;
      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      SynchronizeSession session = service.get(WebSynchronizeBackend.class).getCurrentSession();
      Konto konto = session != null ? session.getKonto() : null;
      if (konto != null) {
         try {
            titleText = konto.getBezeichnung() + " [" + konto.getBLZ() + "]";
            dialogText = "\n"
               + konto.getBezeichnung()
               + "\nmit Kontonummer: "
               + konto.getKontonummer()
               + "\nund Anmeldekennung: "
               + konto.getKundennummer()
               + "\n\n";
         } catch (Exception e) {
            Logger.error("unable to determine account data", e);
         }
      }

      if (dialogText != null) {
         this.setTitle(i18n.tr("Captcha lösen: {0}", titleText));
         this.setText(i18n.tr("Bitte geben Sie den in der Grafik angezeigten Text ein\num die Anmeldung abzuschließen für:\n{0}", dialogText));
      } else {
         this.setTitle(i18n.tr("Captcha lösen"));
         this.setText(i18n.tr("Bitte geben Sie den in der Grafik angezeigten Text ein um die Anmeldung abzuschließen")); // Fork 1.0.28: dialogText ist hier null, sonst "null" im Text
      }

      this.image = imageStream;
   }

   @Override
   public void setText(String text) {
      if (text != null) {
         this.text = text;
      }
   }

   private static byte[] fetch(String url) throws ApplicationException {
      try {
         TransportService ts = (TransportService)Application.getBootLoader().getBootable(TransportService.class);
         Transport t = ts.getTransport(new URL(url));
         ByteArrayOutputStream bos = new ByteArrayOutputStream();
         t.get(bos, new ConsoleMonitor());
         return bos.toByteArray();
      } catch (ApplicationException ae) {
         throw ae;
      } catch (Exception e) {
         Logger.error("unable to fetch image", e);
         throw new ApplicationException(i18n.tr("Download des Captcha-Bildes fehlgeschlagen: {0}", e.getMessage()));
      }
   }

   @Override
   protected void paint(Composite parent) throws Exception {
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

      Container container = new SimpleContainer(parent);
      if (this.text != null && this.text.length() > 0) {
         container.addText(this.text, true);
      }

      this.createCaptcha(container);
      container.addInput(this.getSolution());
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(this.getApplyButton());
      buttons.addButton(i18n.tr("Abbrechen"), context -> {
         throw new OperationCanceledException("Dialog abgebrochen");
      }, null, false, "process-stop.png");
      container.addButtonArea(buttons);
      this.getSolution().getControl().addKeyListener(new KeyAdapter() {
         @Override
         public void keyReleased(KeyEvent e) {
            String s = (String)CaptchaDialog.this.getSolution().getValue();
            CaptchaDialog.this.getApplyButton().setEnabled(StringUtils.trimToNull(s) != null);
         }
      });
      this.getShell().setMinimumSize(this.getShell().computeSize(-1, -1));
   }

   @Override
   protected Object getData() throws Exception {
      return this.data;
   }

   private void createCaptcha(Container container) {
      GridData labelGrid = new GridData(128);
      labelGrid.verticalAlignment = 1;
      Label label = GUI.getStyleFactory().createLabel(container.getComposite(), 0);
      label.setText(i18n.tr("Captcha: "));
      label.setLayoutData(labelGrid);
      final Image image = new Image(GUI.getDisplay(), this.image);
      final Rectangle size = image.getBounds();
      Composite comp = new Composite(container.getComposite(), 2048);
      comp.setBackground(GUI.getDisplay().getSystemColor(1));
      GridData gd = new GridData(1808);
      gd.widthHint = size.width + 5;
      gd.heightHint = size.height + 5;
      comp.setLayoutData(gd);
      GridLayout gl = new GridLayout();
      gl.marginHeight = 2;
      gl.marginWidth = 2;
      comp.setLayout(gl);
      final Canvas captcha = new Canvas(comp, 0);
      captcha.setBackground(GUI.getDisplay().getSystemColor(1));
      captcha.setLayoutData(new GridData(1808));
      captcha.addPaintListener(e -> {
         Point area = captcha.getSize();
         e.gc.drawImage(image, (area.x - size.width) / 2, (area.y - size.height) / 2);
      });
   }

   private TextInput getSolution() {
      if (this.solution != null) {
         return this.solution;
      }

      this.solution = new TextInput(null);
      this.solution.setName(i18n.tr("Lösung: "));
      this.solution.setMandatory(true);
      return this.solution;
   }

   private Button getApplyButton() {
      if (this.applyButton != null) {
         return this.applyButton;
      }

      this.applyButton = new Button(i18n.tr("Übernehmen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            CaptchaDialog.this.data = (String)CaptchaDialog.this.getSolution().getValue();
            if (StringUtils.trimToNull(CaptchaDialog.this.data) != null) {
               CaptchaDialog.this.close();
            }
         }
      }, null, true, "ok.png");
      this.applyButton.setEnabled(false);
      return this.applyButton;
   }
}
