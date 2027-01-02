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

import de.derrichter.hibiscus.mashup.passports.pintanweb.rmi.PinTanWebConfig;
import de.derrichter.hibiscus.mashup.passports.pintanweb.server.PassportImpl;
import de.willuhn.datasource.GenericIterator;
import de.willuhn.datasource.GenericObject;
import de.willuhn.datasource.pseudo.PseudoIterator;
import de.willuhn.datasource.rmi.DBIterator;
import de.willuhn.jameica.gui.parts.table.FeatureSummary;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.gui.action.KontoNew;
import de.willuhn.jameica.hbci.rmi.Konto;
import java.rmi.RemoteException;
import java.util.ArrayList;
import org.eclipse.swt.widgets.Composite;

public class KontoList extends de.willuhn.jameica.hbci.gui.parts.KontoList {
   private PinTanWebConfig myConfig = null;

   public KontoList(PinTanWebConfig config) throws RemoteException {
      super(null, new KontoNew());
      this.setCheckable(true);
      this.addFeature(new FeatureSummary());
      this.myConfig = config;
   }

   @Override
   public synchronized void paint(Composite parent) throws RemoteException {
      super.paint(parent);
      ArrayList<Konto> linked = new ArrayList<>();
      GenericIterator configs = PinTanWebConfigFactory.getConfigs();

      while (configs.hasNext()) {
         PinTanWebConfig config = (PinTanWebConfig)configs.next();
         if (this.myConfig == null || !this.myConfig.equals(config)) {
            Konto[] konten = config.getKonten();
            if (konten != null && konten.length != 0) {
               for (int i = 0; i < konten.length; i++) {
                  linked.add(konten[i]);
               }
            }
         }
      }

      GenericIterator exclude = PseudoIterator.fromArray(linked.toArray(new GenericObject[linked.size()]));
      ArrayList<Konto> konten = new ArrayList<>();
      DBIterator list = Settings.getDBService().createList(Konto.class);
      list.addFilter("passport_class = ?", new Object[]{PassportImpl.class.getName()});
      list.setOrder("ORDER BY blz, bezeichnung");

      while (list.hasNext()) {
         Konto k = (Konto)list.next();
         if (exclude.contains(k) == null) {
            konten.add(k);
         }
      }

      GenericIterator all = PseudoIterator.fromArray(konten.toArray(new Konto[konten.size()]));
      GenericIterator checked = null;
      if (this.myConfig != null) {
         Konto[] k = this.myConfig.getKonten();
         if (k != null && k.length > 0) {
            checked = PseudoIterator.fromArray(k);
         }
      }

      while (all.hasNext()) {
         Konto k = (Konto)all.next();
         this.addItem(k, checked != null && checked.contains(k) != null);
      }
   }
}
