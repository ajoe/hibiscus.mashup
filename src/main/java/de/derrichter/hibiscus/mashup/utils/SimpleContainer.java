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
package de.derrichter.hibiscus.mashup.utils;

import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Composite;

public class SimpleContainer extends Container {
   private Composite comp = null;

   public SimpleContainer(Composite parent) {
      this(parent, false);
   }

   public SimpleContainer(Composite parent, boolean fullSize) {
      this(parent, fullSize, 2);
   }

   public SimpleContainer(Composite parent, boolean fullSize, int cols) {
      super(fullSize);
      this.comp = new Composite(parent, 0);
      GridLayout layout = new GridLayout(cols, false);
      this.comp.setLayout(layout);
      GridData grid = new GridData(fullSize ? 1808 : 770);
      this.comp.setLayoutData(grid);
   }

   @Override
   public Composite getComposite() {
      return this.comp;
   }
}
