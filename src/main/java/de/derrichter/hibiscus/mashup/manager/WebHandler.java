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
package de.derrichter.hibiscus.mashup.manager;

import de.derrichter.hibiscus.mashup.passport.WebPassport;
import de.derrichter.hibiscus.mashup.passport.WebPassportInternal;
import de.willuhn.logging.Logger;

public final class WebHandler {
   private WebPassportInternal passport;

   public WebHandler(WebPassport passport) throws Exception {
      try {
         if (passport == null) {
            throw new Exception("EXCMSG_PASSPORT_NULL");
         }

         this.passport = (WebPassportInternal)passport;
      } catch (Exception e) {
         throw new Exception("EXCMSG_CANT_CREATE_HANDLE: " + e.getMessage());
      }
   }

   public WebPassport getPassport() {
      return this.passport;
   }

   public void close() {
      if (this.passport != null) {
         try {
            this.passport.close();
         } catch (Exception e) {
            Logger.error(e.getMessage());
         }
      }

      this.passport = null;
   }
}
