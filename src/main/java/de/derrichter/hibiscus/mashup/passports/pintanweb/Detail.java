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
package de.derrichter.hibiscus.mashup.passports.pintanweb;

import de.derrichter.hibiscus.mashup.HibiscusMashup;
import de.derrichter.hibiscus.mashup.utils.Container;
import de.derrichter.hibiscus.mashup.utils.SimpleContainer;
import de.willuhn.jameica.gui.AbstractView;
import de.willuhn.jameica.gui.GUI;
import de.willuhn.jameica.gui.parts.ButtonArea;
import de.willuhn.jameica.gui.util.ColumnLayout;
import de.willuhn.jameica.gui.util.Headline;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.I18N;

public class Detail extends AbstractView {
   private static final I18N i18n = Application.getPluginLoader().getPlugin(HibiscusMashup.class).getResources().getI18N();

   @Override
   public void bind() throws Exception {
      final Controller control = new Controller(this);
      GUI.getView().setTitle(i18n.tr("Details der PIN/TAN Web-Konfiguration"));
      ColumnLayout layout = new ColumnLayout(this.getParent(), 2);
      Container group = new SimpleContainer(layout.getComposite());
      group.addHeadline(i18n.tr("Verbindungsdaten zur Bank"));
      group.addInput(control.getURL());
      group = new SimpleContainer(layout.getComposite());
      group.addHeadline(i18n.tr("Benutzerdaten"));
      group.addInput(control.getUserId());
      group.addInput(control.getCustomerId());
      group.addInput(control.getBLZ());
      group.addInput(control.getBIC());
      group = new SimpleContainer(this.getParent());
      group.addHeadline(i18n.tr("Erweiterte Einstellungen"));
      group.addInput(control.getBezeichnung());
      new Headline(this.getParent(), i18n.tr("Fest zugeordnete Konten"));
      control.getKontoAuswahl().paint(this.getParent());
      ButtonArea buttons = new ButtonArea();
      buttons.addButton(i18n.tr("Speichern"), context ->
         control.handleStore(), null, false, "document-save.png");
      buttons.paint(this.getParent());
   }

   @Override
   public boolean canBookmark() {
      return false;
   }
}
