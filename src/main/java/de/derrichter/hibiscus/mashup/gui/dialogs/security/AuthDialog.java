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
import de.derrichter.hibiscus.mashup.crossover.websync.WebSynchronizeBackend;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;
import org.eclipse.swt.graphics.Image;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

public class AuthDialog extends PasswordDialog {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
   private static int minLength = 3;
   private static int maxLength = 99;
   private Image logoImage = null;
   private Label logoLabel = null;
   private String text;
   private String labelText;
   public static String aliasText = "PIN/Passwort";
   private String titleText;

   public void setMinMaxLenght(int minL, int maxL) {
      minLength = minL;
      maxLength = maxL;
   }

   public final void setLogoImage(Image image) {
      this.logoImage = image;
      Logger.trace("logoImage: " + this.logoImage);
      Logger.trace("logoImage (isDisposed?): " + this.logoImage.isDisposed());
      if (this.logoLabel != null && !this.logoLabel.isDisposed()) {
         this.logoLabel.setImage(image);
      }
   }

   public static final void setAliasText(String text) {
      if (text != null && text.length() != 0) {
         aliasText = text;
      }
   }

   public AuthDialog() {
      super(1);
      this.setLabelText(i18n.tr(aliasText + ": "));
      BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
      SynchronizeSession session = service.get(WebSynchronizeBackend.class).getCurrentSession();
      Konto konto = session != null ? session.getKonto() : null;
      if (konto != null) {
         try {
            String subAccountText = "";
            if (!StringCharUtils.isNullOrEmptyOrNothing(konto.getUnterkonto())) {
               subAccountText = "<br>Unterkonto: <b>" + konto.getUnterkonto() + "</b>";
            }

            this.titleText = konto.getBezeichnung() + " [" + konto.getBLZ() + "]";
            this.text = "<b>"
               + konto.getBezeichnung()
               + "</b><br>Kontonummer: <b>"
               + konto.getKontonummer()
               + "</b>"
               + subAccountText
               + "</b><br>zur Anmeldekennung: <b>"
               + konto.getKundennummer()
               + "</b>";
         } catch (Exception e) {
            Logger.error("unable to determine account data", e);
         }
      }

      if (this.labelText != null) {
         this.setLabelText(i18n.tr(aliasText + ": "));
      }

      if (this.text != null) {
         this.titleText = i18n.tr(aliasText + "-Eingabe zu Konto: {0}", this.titleText);
         this.text = i18n.tr("Bitte geben Sie Ihr(e) " + aliasText + " zum Konto ein:<br><br>{0}", this.text);
      } else {
         this.titleText = i18n.tr(aliasText + "-Eingabe non-HBCI");
         this.text = i18n.tr("Bitte geben Sie Ihr(e) " + aliasText + " zum Konto ein.<br><br>");
      }
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      this.setTitle(i18n.tr(this.getTitle()));
      super.paint(parent);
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

      this.getShell().pack();
   }

   private String getTitle() {
      return this.titleText;
   }

   @Override
   protected boolean checkPassword(String password) {
      if (password != null && password.length() >= minLength && password.length() <= maxLength) {
         return true;
      }

      this.setErrorText(
         i18n.tr("Länge der Eingabe ungültig ({0}-{1} Zeichen)", new String[]{String.valueOf(minLength), String.valueOf(maxLength)})
            + " "
            + this.getRetryString()
      );
      return false;
   }

   private String getRetryString() {
      String retries = this.getRemainingRetries() > 1 ? i18n.tr("Versuche") : i18n.tr("Versuch");
      return i18n.tr("Noch") + " " + this.getRemainingRetries() + " " + retries + ".";
   }

   public String getAliasText() {
      return aliasText;
   }
}
