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
package de.derrichter.hibiscus.mashup.gui.action;

import de.willuhn.logging.Logger;
import java.awt.Desktop;
import java.awt.Desktop.Action;
import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.SystemUtils;

public class BrowseURL {
   public static boolean browse(URI uri) {
      if (browseDESKTOP(uri)) {
         return true;
      }

      if (openSystemSpecific(uri.toString())) {
         return true;
      }

      Logger.warn(String.format("Fehler beim Aufruf des Link %s", uri));
      return false;
   }

   public static boolean open(File file) {
      if (openDESKTOP(file)) {
         return true;
      }

      if (openSystemSpecific(file.getPath())) {
         return true;
      }

      Logger.warn(String.format("Fehler beim öffnen von %s", file.getAbsolutePath()));
      return false;
   }

   public static boolean edit(File file) {
      if (editDESKTOP(file)) {
         return true;
      }

      if (openSystemSpecific(file.getPath())) {
         return true;
      }

      Logger.warn(String.format("Fehler beim bearbeiten von %s", file.getAbsolutePath()));
      return false;
   }

   private static boolean openSystemSpecific(String what) {
      if (SystemUtils.IS_OS_LINUX) {
         if (isXDG() && runCommand("xdg-open", "%s", what)) {
            return true;
         }

         if (isKDE() && runCommand("kde-open", "%s", what)) {
            return true;
         }

         if (isGNOME() && runCommand("gnome-open", "%s", what)) {
            return true;
         }

         if (runCommand("kde-open", "%s", what)) {
            return true;
         }

         if (runCommand("gnome-open", "%s", what)) {
            return true;
         }
      }

      return SystemUtils.IS_OS_MAC && runCommand("open", "%s", what) ? true : SystemUtils.IS_OS_WINDOWS && runCommand("explorer", "%s", what);
   }

   private static boolean browseDESKTOP(URI uri) {
      try {
         if (!Desktop.isDesktopSupported()) {
            Logger.debug("(Betrieb-)System wird nicht unterstützt");
            return false;
         } else if (!Desktop.getDesktop().isSupported(Action.BROWSE)) {
            Logger.debug("Der Befehl 'BROWSE' wird nicht unterstützt");
            return false;
         } else {
            Logger.info("Starte Befehl 'Desktop.getDesktop().open()' mit Link '" + uri.toString() + "'");
            Desktop.getDesktop().browse(uri);
            return true;
         }
      } catch (Throwable t) {
         Logger.error("Fehler beim öffnen der Desktop-Instanz (browse)", t);
         return false;
      }
   }

   private static boolean openDESKTOP(File file) {
      try {
         if (!Desktop.isDesktopSupported()) {
            Logger.debug("(Betrieb-)System wird nicht unterstützt");
            return false;
         } else if (!Desktop.getDesktop().isSupported(Action.OPEN)) {
            Logger.debug("Der Befehl 'OPEN' wird nicht unterstützt");
            return false;
         } else {
            Logger.info("Starte Befehl 'Desktop.getDesktop().open()' mit Link '" + file.toString() + "'");
            Desktop.getDesktop().open(file);
            return true;
         }
      } catch (Throwable t) {
         Logger.error("Fehler beim öffnen der Desktop-Instanz (open)", t);
         return false;
      }
   }

   private static boolean editDESKTOP(File file) {
      try {
         if (!Desktop.isDesktopSupported()) {
            Logger.debug("(Betrieb-)System wird nicht unterstützt");
            return false;
         } else if (!Desktop.getDesktop().isSupported(Action.EDIT)) {
            Logger.debug("Der Befehl 'EDIT' wird nicht unterstützt");
            return false;
         } else {
            Logger.info("Starte Befehl 'Desktop.getDesktop().edit()' mit Datei '" + file + "'");
            Desktop.getDesktop().edit(file);
            return true;
         }
      } catch (Throwable t) {
         Logger.error("Fehler beim öffnen der Desktop-Instanz (edit)", t);
         return false;
      }
   }

   @SuppressWarnings("PMD.CloseResource") // Fork 1.0.20: der gestartete Programm-Prozess (z. B. der Browser) läuft absichtlich weiter; Process.close() gibt es nicht in der Java-17-API
   private static boolean runCommand(String command, String args, String file) {
      Logger.info("Starte Befehl:   cmd = " + command + "\n   args = " + args + "\n   %s = " + file);
      String[] parts = prepareCommand(command, args, file);

      try {
         Process p = Runtime.getRuntime().exec(parts);
         if (p == null) {
            return false;
         }

         try {
            int retval = p.exitValue();
            if (retval == 0) {
               Logger.error("Prozess abrupt beendet");
               return false;
            } else {
               Logger.error("Prozess abgestürzt");
               return false;
            }
         } catch (IllegalThreadStateException itse) {
            Logger.error("Prozess läft");
            return true;
         }
      } catch (IOException e) {
         Logger.error("Fehler beim ausfüren des Befehls ", e);
         return false;
      }
   }

   private static String[] prepareCommand(String command, String args, String file) {
      List<String> parts = new ArrayList<>();
      parts.add(command);
      if (args != null) {
         for (String s : args.split(" ")) {
            s = String.format(s, file);
            parts.add(s.trim());
         }
      }

      return parts.toArray(new String[parts.size()]);
   }

   private static boolean isXDG() {
      String xdgSessionId = System.getenv("XDG_SESSION_ID");
      return xdgSessionId != null && !xdgSessionId.isEmpty();
   }

   private static boolean isGNOME() {
      String gdmSession = System.getenv("GDMSESSION");
      return gdmSession != null && gdmSession.toLowerCase().contains("gnome");
   }

   private static boolean isKDE() {
      String gdmSession = System.getenv("GDMSESSION");
      return gdmSession != null && gdmSession.toLowerCase().contains("kde");
   }
}
