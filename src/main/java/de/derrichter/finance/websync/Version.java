/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync;

import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlPage;

public final class Version {
   private Version() {
   }

   public static void main(String[] args) throws Exception {
      if (args.length == 1 && "-SanityCheck".equals(args[0])) {
         runSanityCheck();
      } else {
         System.out.println(getProductName());
         System.out.println(getCopyright());
         System.out.println("Version: " + getProductVersion());
      }
   }

   private static void runSanityCheck() throws Exception {
      WebClient webClient = new WebClient();

      try {
         HtmlPage page = (HtmlPage)webClient.getPage("https://scripting-updates.derrichter.de/index.html");
         System.out.println("Sanity check complete.");
      } catch (Throwable e) {
         try {
            webClient.close();
         } catch (Throwable e2) {
            e.addSuppressed(e2);
         }

         throw e;
      }

      webClient.close();
   }

   public static String getProductName() {
      return "Finance.Websync";
   }

   public static String getProductVersion() {
      return Version.class.getPackage().getImplementationVersion();
   }

   public static String getCopyright() {
      return "Copyright (c) 2010-2023 Finance.Websync Project. All rights reserved.";
   }
}
