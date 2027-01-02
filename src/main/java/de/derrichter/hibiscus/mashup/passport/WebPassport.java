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
package de.derrichter.hibiscus.mashup.passport;

public interface WebPassport {
   String getBLZ();

   String getBIC();

   String getHost();

   String getUserId();

   String getCustomerId(int index);

   String getCustomerId();

   String getInstName();

   void setBLZ(String blz);

   void setBIC(String bic);

   void setHost(String host);

   void setUserId(String userId);

   void setCustomerId(String customerId);

   void saveChanges() throws Exception;

   void close();

   void changePassphrase() throws Exception;

   void setClientData(String key, Object value);

   Object getClientData(String key);
}
