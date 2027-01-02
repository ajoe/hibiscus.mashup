/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: entfernt das frühere, separate Plugin "finance.websync", das jetzt in
 * hibiscus.mashup.jar enthalten ist. Nutzung, Veränderung und Weitergabe nur unentgeltlich und
 * nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.tools;

import de.willuhn.jameica.plugin.Manifest;
import de.willuhn.jameica.plugin.Version;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.util.ApplicationException;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Finance.Websync war bis hibiscus.mashup 0.9.48 ein eigenes Plugin. Ab 1.0.0 steckt es in
 * hibiscus.mashup.jar. Ist das alte Plugin noch installiert, würden dieselben Klassen doppelt in
 * den gemeinsamen Classloader geladen.
 *
 * Diese Klasse setzt deshalb im Ordner des alten Plugins den Jameica-Löschmarker ".deletemarker".
 * Jameica (DeployService) löscht so markierte Plugin-Ordner beim nächsten Start, bevor Plugins
 * geladen werden. Benutzerdaten liegen nicht im Plugin-Ordner und bleiben unberührt.
 */
public final class LegacyWebsyncRemover {
   public static final String LEGACY_PLUGIN_NAME = "finance.websync";
   private static final String DELETE_MARKER = ".deletemarker";

   private LegacyWebsyncRemover() {
   }

   /**
    * Prüft auf das alte Plugin und merkt es zum Löschen vor.
    *
    * @throws ApplicationException wenn das alte Plugin gefunden wurde. Mashup startet dann in dieser
    *    Sitzung nicht, damit keine gemischten Klassenstände laufen. Nach einem Neustart ist es weg.
    */
   public static void removeIfInstalled() throws ApplicationException {
      Map<String, File> found = findLegacyDirs();
      if (found.isEmpty()) {
         return;
      }

      UpdateNotice.logWebsync(findLegacyVersion(found.values()));

      List<File> marked = new ArrayList<>();
      List<File> manual = new ArrayList<>();

      for (File dir : found.values()) {
         File marker = new File(dir, DELETE_MARKER);

         try {
            if (marker.isFile() || marker.createNewFile()) {
               Logger.warn("altes Plugin '" + LEGACY_PLUGIN_NAME + "' zum Löschen beim nächsten Start vorgemerkt: " + dir);
               marked.add(dir);
               continue;
            }
         } catch (Exception e) {
            Logger.error("Löschmarker konnte nicht angelegt werden: " + marker, e);
         }

         manual.add(dir);
      }

      StringBuilder msg = new StringBuilder();
      msg.append("Finance.Websync ist jetzt Bestandteil von Hibiscus.Mashup.\n\n");
      if (!marked.isEmpty()) {
         msg.append("Das alte, separate Plugin 'finance.websync' wurde automatisch zum Entfernen vorgemerkt:\n");
         appendDirs(msg, marked);
         msg.append("\n");
      }

      if (!manual.isEmpty()) {
         msg.append("Folgende Ordner konnten mangels Schreibrechten nicht vorgemerkt werden. Bitte löschen Sie sie selbst ")
            .append("(ggf. mit Administrator-Rechten):\n");
         appendDirs(msg, manual);
         msg.append("\n");
      }

      msg.append("Bitte starten Sie Jameica neu. Ihre Konten und Einstellungen bleiben erhalten.");
      Logger.warn(msg.toString().replace('\n', ' '));
      throw new ApplicationException(msg.toString());
   }

   /**
    * Version des alten Plugins: aus dem von Jameica geladenen Manifest, sonst aus der plugin.xml im
    * gefundenen Ordner. Der Ordner wird nach dem Neustart gelöscht, daher wird die Version hier vor
    * dem Vormerken ermittelt.
    *
    * @return Version oder {@code null}, wenn sie nicht ermittelbar ist.
    */
   static Version findLegacyVersion(Collection<File> dirs) {
      try {
         Manifest mf = Application.getPluginLoader().getManifestByName(LEGACY_PLUGIN_NAME);
         if (mf != null && mf.getVersion() != null) {
            return mf.getVersion();
         }
      } catch (Exception e) {
         Logger.debug("Version von " + LEGACY_PLUGIN_NAME + " nicht aus dem Manifest ermittelbar: " + e.getMessage());
      }

      for (File dir : dirs) {
         Version version = readVersion(new File(dir, "plugin.xml"));
         if (version != null) {
            return version;
         }
      }

      return null;
   }

   /**
    * Liest die Version aus einer plugin.xml.
    *
    * @return Version oder {@code null}, wenn die Datei fehlt oder nicht lesbar ist.
    */
   static Version readVersion(File pluginXml) {
      if (!pluginXml.isFile()) {
         return null;
      }

      try (InputStream in = new FileInputStream(pluginXml)) {
         return new Manifest(in).getVersion();
      } catch (Exception e) {
         Logger.debug("Version aus " + pluginXml + " nicht lesbar: " + e.getMessage());
         return null;
      }
   }

   private static Map<String, File> findLegacyDirs() {
      Map<String, File> result = new LinkedHashMap<>();

      // 1. von Jameica erkanntes Plugin
      try {
         Manifest mf = Application.getPluginLoader().getManifestByName(LEGACY_PLUGIN_NAME);
         if (mf != null && mf.getPluginDir() != null) {
            add(result, new File(mf.getPluginDir()));
         }
      } catch (Exception e) {
         Logger.debug("Manifest von " + LEGACY_PLUGIN_NAME + " nicht ermittelbar: " + e.getMessage());
      }

      // 2. Ordner in System- und Benutzer-Plugin-Verzeichnis (auch wenn Jameica es nicht geladen hat)
      File[] roots = new File[]{Application.getConfig().getSystemPluginDir(), Application.getConfig().getUserPluginDir()};
      for (File root : roots) {
         if (root != null) {
            File dir = new File(root, LEGACY_PLUGIN_NAME);
            if (new File(dir, "plugin.xml").isFile() || new File(dir, LEGACY_PLUGIN_NAME + ".jar").isFile()) {
               add(result, dir);
            }
         }
      }

      return result;
   }

   private static void add(Map<String, File> result, File dir) {
      if (!dir.isDirectory()) {
         return;
      }

      String key;

      try {
         key = dir.getCanonicalPath();
      } catch (Exception e) {
         key = dir.getAbsolutePath();
      }

      result.putIfAbsent(key, dir);
   }

   private static void appendDirs(StringBuilder msg, List<File> dirs) {
      for (File dir : dirs) {
         msg.append("  ").append(dir.getAbsolutePath()).append("\n");
      }
   }
}
