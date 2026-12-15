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
package de.derrichter.hibiscus.mashup.passport;

import java.util.ArrayList;
import java.util.Hashtable;

public abstract class AbstractPinTanWebPassport extends AbstractWebPassport {
   private static final long serialVersionUID = 5462056028925892925L;
   private String pin;

   public AbstractPinTanWebPassport(Object initObject) {
      super(initObject);
      new Hashtable();
      new ArrayList();
   }

   @Override
   public String getPassportTypeName() {
      return "PinTanWeb";
   }

   public void setPIN(String pin) {
      this.pin = pin;
   }

   public String getPIN() {
      return this.pin;
   }

   public void clearPIN() {
      this.setPIN(null);
   }
}
