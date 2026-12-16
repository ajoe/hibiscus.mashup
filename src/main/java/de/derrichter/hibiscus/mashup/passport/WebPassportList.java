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
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. Die Web-Passports werden
// direkt verwaltet; die Liste ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup.passport;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class WebPassportList {
   private List<WebPassportList.Entry> passports = new ArrayList<>();

   private boolean contains(WebPassportInternal passport) {
      boolean ret = false;
      Iterator<WebPassportList.Entry> i = this.passports.iterator();

      while (i.hasNext()) {
         if (i.next().getPassport() == passport) {
            ret = true;
            break;
         }
      }

      return ret;
   }

   private void addPassport(WebPassportList.Entry entry) {
      this.addPassport(entry.getPassport(), entry.getRole());
   }

   public void addPassport(WebPassportInternal passport, String role) {
      if (!this.contains(passport)) {
         WebPassportList.Entry entry = new WebPassportList.Entry(passport, role);
         this.passports.add(entry);
      }
   }

   public void addAll(WebPassportList passportList) {
      Iterator<WebPassportList.Entry> i = passportList.iterator();

      while (i.hasNext()) {
         this.addPassport(i.next());
      }
   }

   public WebPassportInternal getMainPassport() {
      return this.getPassport(0);
   }

   public WebPassportInternal getPassport(int idx) {
      return this.passports.get(idx).getPassport();
   }

   public String getRole(int idx) {
      return this.passports.get(idx).getRole();
   }

   private Iterator<WebPassportList.Entry> iterator() {
      return this.passports.iterator();
   }

   public int size() {
      return this.passports.size();
   }

   public void clear() {
      this.passports.clear();
   }

   private static class Entry {
      private WebPassportInternal passport;
      private String role;

      public Entry(WebPassportInternal passport, String role) {
         this.passport = passport;
         this.role = role;
      }

      public WebPassportInternal getPassport() {
         return this.passport;
      }

      public String getRole() {
         return this.role;
      }
   }
}
