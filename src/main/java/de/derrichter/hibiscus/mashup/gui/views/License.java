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
package de.derrichter.hibiscus.mashup.gui.views;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.gui.controller.LicenseControl;
import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.Part;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.I18N;

public class License extends AbstractView {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();

   @Override
   public void bind() throws Exception {
      GUI.getView().setTitle(i18n.tr("Lizenzinformationen von Hibiscus.Mashup"));
      LicenseControl control = new LicenseControl(this);
      Part libs = control.getLibList();
      libs.paint(this.getParent());
   }
}
