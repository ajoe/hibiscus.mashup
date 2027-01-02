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
package de.derrichter.hibiscus.mashup.gui.controller;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.willuhn.io.FileFinder;
import de.willuhn.jameica.gui.AbstractControl;
import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.Part;
import de.willuhn.jameica.gui.parts.FormTextPart;
import de.willuhn.jameica.plugin.AbstractPlugin;
import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.system.Application;
import de.willuhn.jameica.util.InfoReader;
import de.willuhn.logging.Logger;
import de.willuhn.util.I18N;
import java.io.File;
import java.io.FileInputStream;

public class LicenseControl extends AbstractControl {
   private Part libList = null;
   private I18N i18n = null;

   public LicenseControl(AbstractView view) {
      super(view);
      this.i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();
   }

   public Part getLibList() {
      if (this.libList != null) {
         return this.libList;
      }

      AbstractPlugin plugin = (AbstractPlugin)Application.getPluginLoader().getPlugin(HibiscusMashup.class);
      StringBuffer buffer = new StringBuffer();
      buffer.append("<form>");
      Manifest manifest = null;

      try {
         manifest = Application.getPluginLoader().getManifest(HibiscusMashup.class);
      } catch (Exception e) {
         Logger.error("unable to read info.xml from plugin hibiscus.mashup", e);
      }

      buffer.append("<p><span color=\"header\" font=\"header\">" + this.i18n.tr("Hibiscus.Mashup") + "</span></p>");
      if (manifest != null) {
         buffer.append("<p>");
         buffer.append(manifest.getDescription());
         buffer.append("<br/>" + manifest.getHomepage());
         buffer.append("<br/>" + manifest.getLicense());
         buffer.append("</p>");
      }

      String path = plugin.getManifest().getPluginDir();
      FileFinder finder = new FileFinder(new File(path + "/lib"));
      finder.matches(".*?info\\.xml$");
      File[] infos = finder.findRecursive();

      for (int i = 0; i < infos.length; i++) {
         if (infos[i].isFile() && infos[i].canRead()) {
            try {
               InfoReader ir = new InfoReader(new FileInputStream(infos[i]));
               if ("finance.websync_info.xml".equals(infos[i].getName())
                     || "Finance.Websync".equals(ir.getName())) { // Fork 1.0.28: auch veraltete Installationen ohne separaten Finance.Websync-Eintrag
                  continue;
               }
               buffer.append("<p>");
               buffer.append("<b>" + ir.getName() + "</b>");
               buffer.append("<br/>" + ir.getDescription());
               buffer.append("<br/>" + ir.getUrl());
               buffer.append("<br/>" + ir.getLicense());
               buffer.append("</p>");
            } catch (Exception e) {
               Logger.error("unable to parse " + infos[0], e);
            }
         } else {
            Logger.warn("unable to read " + infos[i] + ", skipping");
         }
      }

      buffer.append("</form>");
      this.libList = new FormTextPart(buffer.toString());
      return this.libList;
   }
}
