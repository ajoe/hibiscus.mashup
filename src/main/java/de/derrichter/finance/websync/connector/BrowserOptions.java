/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Neu im Fork: ersetzt die 16 Positionsparameter von
 * ChromeDriverWebClientInit.connConfig. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.connector;

/**
 * Einstellungen für einen Browser-Start über {@link BrowserFactory}.
 *
 * <p>Der Proxy wird immer aus den Jameica-Einstellungen übernommen; JavaScript ist immer aktiv.
 */
public final class BrowserOptions {
   private boolean acceptInsecureCerts;
   private boolean webSecurity = true;
   private boolean headless = true;
   private boolean camouflage;

   /** Ungültige oder selbst signierte TLS-Zertifikate akzeptieren. */
   public BrowserOptions acceptInsecureCerts(boolean accept) {
      this.acceptInsecureCerts = accept;
      return this;
   }

   /** Same-Origin-Policy des Browsers abschalten ({@code --disable-web-security}). */
   public BrowserOptions disableWebSecurity() {
      this.webSecurity = false;
      return this;
   }

   /** Browser ohne Fenster starten (Standard). */
   public BrowserOptions headless(boolean headless) {
      this.headless = headless;
      return this;
   }

   /**
    * Camouflage-Modus: verbirgt die Automatisierungsmerkmale des Browsers (gepatchter Treiber, ohne
    * "Headless" im User-Agent, Captcha-Erweiterung "Buster").
    */
   public BrowserOptions camouflage(boolean camouflage) {
      this.camouflage = camouflage;
      return this;
   }

   boolean isAcceptInsecureCerts() {
      return this.acceptInsecureCerts;
   }

   boolean isWebSecurity() {
      return this.webSecurity;
   }

   boolean isHeadless() {
      return this.headless;
   }

   boolean isCamouflage() {
      return this.camouflage;
   }

   @Override
   public String toString() {
      return "BrowserOptions[acceptInsecureCerts=" + this.acceptInsecureCerts
         + ", webSecurity=" + this.webSecurity
         + ", headless=" + this.headless
         + ", camouflage=" + this.camouflage + "]";
   }
}
