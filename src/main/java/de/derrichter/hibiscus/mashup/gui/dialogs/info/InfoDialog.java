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
package de.derrichter.hibiscus.mashup.gui.dialogs.info;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.MashupSettings;
import de.derrichter.hibiscus.mashup.gui.dialogs.AbstractDialog;
import de.derrichter.hibiscus.mashup.rmi.Version;
import de.derrichter.hibiscus.mashup.gui.action.GitHubProjektUrlOpen;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.gui.Action;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.parts.FormTextPart;
import de.willuhn.jameica.gui.util.Container;
import de.willuhn.jameica.gui.util.LabelGroup;
import de.willuhn.jameica.gui.util.SWTUtil;
import de.willuhn.jameica.messaging.StatusBarMessage;
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.system.OperationCanceledException;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.io.File;
import java.nio.file.NoSuchFileException;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;

public class InfoDialog extends AbstractDialog<Object> {
   public InfoDialog(int position) {
      super(position, false);
      AbstractPlugin plugin = (AbstractPlugin)Application.getPluginLoader().getPlugin(HibiscusMashup.class);
      I18N i18n = plugin.getResources().getI18N();
      this.setTitle(i18n.tr("Informationen zu Hibiscus Mashup"));
   }

   @Override
   protected void paint(Composite parent) throws Exception {
      AbstractPlugin plugin = (AbstractPlugin)Application.getPluginLoader().getPlugin(HibiscusMashup.class);
      final I18N i18n = plugin.getResources().getI18N();

      String financeWebsyncVersion;
      String financeWebsyncBuild;
      String financeWebsyncBuildDate;

      try {
         // Fork: Finance.Websync steckt jetzt in hibiscus.mashup.jar
         Manifest financeWebsyncManifest = new JarFile(plugin.getManifest().getPluginDir() + File.separator + "hibiscus.mashup.jar").getManifest();

         financeWebsyncVersion = financeWebsyncManifest.getMainAttributes().getValue("Implementation-Version");
         financeWebsyncBuild = financeWebsyncManifest.getMainAttributes().getValue("Implementation-Buildnumber");
         financeWebsyncBuildDate = financeWebsyncManifest.getMainAttributes().getValue("Built-Date");
      } catch (NoSuchFileException notFoundUserSystem) {
         financeWebsyncVersion = "0.9.99";
         financeWebsyncBuild = "9999";
         financeWebsyncBuildDate = "09.09.1999";
      }

      DBIterator list = MashupSettings.getDBService().createList(Version.class);
      list.addFilter("name = ?", new Object[]{"mashup_db"});
      Version version = (Version)list.next();
      Label l = GUI.getStyleFactory().createLabel(parent, 2048);
      l.setImage(SWTUtil.getImage("mashup-about.png"));
      Container container = new LabelGroup(parent, i18n.tr("Versionsinformationen"), true);
      FormTextPart text = new FormTextPart();
      // Fork 1.0.12: Absatz zur Weiterentwicklung auf GitHub (Urhebervermerk unverändert)
      // Fork 1.0.13: Hinweis, bis zu welcher Version Sebastian Richter die Original-Plugins entwickelt hat
      // Fork 1.0.21: E-Mail-Adresse des Originalautors entfernt (seit der Freigabe vom 04.12.2026 kein Support mehr),
      //              Lizenzhinweis um diese Freigabe ergänzt (wie in plugin.xml)
      // Fork 1.0.21: Weiterentwicklung (Fork) als ersten Absatz im Über-Dialog gesetzt
      text.setText(
         "<form><p>Weiterentwicklung (Fork): <a href=\""
            + GitHubProjektUrlOpen.URL
            + "\">github.com/ajoe/hibiscus.mashup</a><br/>Fehler bitte dort als Issue melden (Menü Mashup -> Diagnose-Bericht kopieren).</p><p><b>Hibiscus Mashup - nonHBCI Institute und Produkte</b></p><p>Lizenz: CC BY-NC-ND 4.0, ergänzt durch die Freigabe von Sebastian Richter vom 04.12.2026<br/>[<a href=\"http://creativecommons.org/licenses/by-nc-nd/4.0/deed.de\">creativecommons.org/licenses/by-nc-nd/4.0</a>]<br/><br/>Copyright by Sebastian Richter<br/><a href=\"http://hibiscus-mashup.derrichter.de/\">hibiscus-mashup.derrichter.de</a> – Sebastian Richter entwickelte die Original-Plugins bis Hibiscus Mashup 0.9.48 bzw. Finance.Websync 0.9.83<br/><br/></p><p>Software-Version: "
            + plugin.getManifest().getVersion()
            + "<br/>Datenbank-Version: "
            + version.getVersion()
            + "<br/>Build: "
            + plugin.getManifest().getBuildnumber()
            + " [Datum "
            + plugin.getManifest().getBuildDate()
            + "]</p><p>Finance.Websync Bibliothek-Version: "
            + financeWebsyncVersion
            + "<br/>Build: "
            + financeWebsyncBuild
            + " [Datum "
            + financeWebsyncBuildDate
            + "]</p></form>"
      );
      container.addPart(text);
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(i18n.tr("Datenbank-Informationen"), context -> {
         try {
            new DebugDialog(1).open();
         } catch (OperationCanceledException oce) {
            Logger.info(oce.getMessage());
            return;
         } catch (Exception e) {
            Logger.error("unable to display debug dialog", e);
            Application.getMessagingFactory().sendMessage(new StatusBarMessage(i18n.tr("Fehler beim Anzeigen der Datenbank-Informationen für Mashup"), 1));
         }
      }, null, false, "dialog-information.png");
      buttons.addButton(i18n.tr("Schließen"), new Action() {
         @Override
         public void handleAction(Object context) throws ApplicationException {
            InfoDialog.this.close();
         }
      }, null, true, "window-close.png");
      container.addButtonArea(buttons);
      this.setSize(-1, 550);
   }

   @Override
   protected Object getData() throws Exception {
      return null;
   }
}
