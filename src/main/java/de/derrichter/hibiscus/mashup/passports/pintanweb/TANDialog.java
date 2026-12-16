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
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. Der PIN/TAN-Dialog läuft über
// die Jameica-Dialoge; die Klasse ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup.passports.pintanweb;

import de.derrichter.hibiscus.mashup.manager.WebPassportUtils;
import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.willuhn.jameica.gui.dialogs.PasswordDialog;
import de.willuhn.jameica.hbci.HBCI;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.hbci.synchronize.SynchronizeSession;
import de.willuhn.jameica.hbci.synchronize.hbci.HBCISynchronizeBackend;
import de.willuhn.jameica.services.BeanService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;
import java.rmi.RemoteException;
import org.eclipse.swt.widgets.Composite;

public class TANDialog extends PasswordDialog {
   static final I18N i18n = Application.getPluginLoader().getPlugin(HBCI.class).getResources().getI18N();
   private PinTanWebConfig config = null;

   public TANDialog(PinTanWebConfig config) throws RemoteException {
      super(1);
      this.config = config;
      this.setSize(550, -1);
      this.setLabelText(i18n.tr("TAN"));
      this.setText(null);
      String s = null;

      try {
         BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
         SynchronizeSession session = service.get(HBCISynchronizeBackend.class).getCurrentSession();
         Konto konto = session != null ? session.getKonto() : null;
         if (konto != null) {
            s = konto.getBezeichnung();
            String name = WebPassportUtils.getNameForBLZ(konto.getBLZ());
            if (name != null && name.length() > 0) {
               s = s + " [" + name + "]";
            }
         }
      } catch (Exception e) {
         Logger.error("unable to determine current konto", e);
      }

      if (s != null) {
         this.setTitle(i18n.tr("TAN-Eingabe - Konto {0}", s));
      } else {
         this.setTitle(i18n.tr("TAN-Eingabe"));
      }
   }

   protected void paint(Composite parent) throws Exception {
      super.paint(parent);
      this.getShell().setMinimumSize(this.getShell().computeSize(550, -1));
   }

   protected boolean checkPassword(String password) {
      if (password != null && password.length() != 0) {
         return true;
      }

      this.setErrorText(i18n.tr("Bitte geben Sie eine TAN ein.") + " " + this.getRetryString());
      return false;
   }

   @Override
   public void setText(String text) {
      String s = null;

      try {
         BeanService service = (BeanService)Application.getBootLoader().getBootable(BeanService.class);
         SynchronizeSession session = service.get(HBCISynchronizeBackend.class).getCurrentSession();
         Konto konto = session != null ? session.getKonto() : null;
         if (konto != null) {
            s = konto.getBezeichnung();
            String name = "";
            if (name != null && name.length() > 0) {
               s = s + " [" + name + "]";
            }
         }
      } catch (Exception e) {
         Logger.error("unable to determine current konto", e);
      }

      if (text != null && text.length() != 0) {
         text = text.replaceAll("<br>", "\n");
         text = text.replaceAll("<p>", "\n\n");
         text = text.replaceAll("<p>", "\n\n");
         text = text.replaceAll("<ul>", "\n");
         text = text.replaceAll("</ul>", "");
         text = text.replaceAll("<ol>", "\n");
         text = text.replaceAll("</ol>", "");
         text = text.replaceAll("</li>", "\n");
         text = text.replaceAll("<li>", "  - ");
         text = text.replaceAll("<b>", "");
         text = text.replaceAll("</b>", "");
         text = text.replaceAll("<i>", "");
         text = text.replaceAll("</i>", "");
         text = text.replaceAll("<u>", "");
         text = text.replaceAll("</u>", "");
      } else {
         text = i18n.tr("Bitte geben Sie eine TAN-Nummer ein.");
      }

      if (s != null) {
         text = text + "\n" + i18n.tr("Konto: {0}", s);
      }

      super.setText(text);
   }

   private String getRetryString() {
      String retries = this.getRemainingRetries() > 1 ? i18n.tr("Versuche") : i18n.tr("Versuch");
      return i18n.tr("Noch") + " " + this.getRemainingRetries() + " " + retries + ".";
   }
}
