/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: protokolliert, von welcher Version der Original-Plugins (hibiscus.mashup und
 * finance.websync) auf diesen Fork aktualisiert wird. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.tools;

import de.willuhn.jameica.plugin.Version;
import de.willuhn.logging.Logger;

/**
 * Hinweis im Log beim Update von einer Version der Original-Plugins von Sebastian Richter.
 */
public final class UpdateNotice {

   /** Letzte von Sebastian Richter veröffentlichte Version des Original-Plugins hibiscus.mashup. */
   public static final Version LAST_ORIGINAL_VERSION = new Version("0.9.48");

   /** Letzte von Sebastian Richter veröffentlichte Version des separaten Plugins finance.websync. */
   public static final Version LAST_ORIGINAL_WEBSYNC_VERSION = new Version("0.9.83");

   /** Erste Version dieses Forks; alles darunter stammt aus dem Original-Projekt. */
   public static final Version FIRST_FORK_VERSION = new Version("1.0.0");

   private UpdateNotice() {
   }

   /**
    * Protokolliert die bisher installierte Version.
    * <ul>
    * <li>letzte Original-Version: nur DEBUG, das ist der vorgesehene Umstieg</li>
    * <li>ältere (oder andere) Original-Version: WARN mit Hinweis, dass dieser Umstieg nicht getestet ist</li>
    * <li>Version des Forks: DEBUG</li>
    * </ul>
    *
    * @param oldVersion bisher installierte Version, wie Jameica sie an {@code Plugin.update} übergibt.
    * @param newVersion jetzt installierte Version.
    */
   public static void log(Version oldVersion, Version newVersion) {
      if (oldVersion == null || oldVersion.compareTo(FIRST_FORK_VERSION) >= 0) {
         Logger.debug("Hibiscus.Mashup: Update von Version " + oldVersion + " auf " + newVersion);
      } else if (oldVersion.equals(LAST_ORIGINAL_VERSION)) {
         Logger.debug("Hibiscus.Mashup: Update von der letzten Original-Version " + oldVersion + " (Sebastian Richter) auf " + newVersion);
      } else {
         Logger.warn(
            "Hibiscus.Mashup: Update von der Original-Version "
               + oldVersion
               + " (Sebastian Richter) auf "
               + newVersion
               + ". Ein Update von dieser Version ist nicht getestet; vorgesehen ist das Update von der letzten Original-Version "
               + LAST_ORIGINAL_VERSION
               + ". Bitte Konten und Umsätze nach dem ersten Abruf prüfen."
         );
      }
   }

   /**
    * Protokolliert die Version des noch installierten, separaten Plugins finance.websync.
    * <ul>
    * <li>letzte Original-Version: nur DEBUG, das ist der vorgesehene Umstieg</li>
    * <li>jede andere oder nicht ermittelbare Version: WARN mit Hinweis, dass dieser Umstieg nicht getestet ist</li>
    * </ul>
    *
    * @param oldVersion Version des alten Plugins oder {@code null}, wenn sie nicht ermittelbar war.
    */
   public static void logWebsync(Version oldVersion) {
      if (oldVersion != null && oldVersion.equals(LAST_ORIGINAL_WEBSYNC_VERSION)) {
         Logger.debug("Hibiscus.Mashup: altes Plugin finance.websync in der letzten Original-Version " + oldVersion + " (Sebastian Richter) gefunden");
      } else {
         Logger.warn(
            "Hibiscus.Mashup: altes Plugin finance.websync in der Original-Version "
               + (oldVersion != null ? oldVersion : "(unbekannt)")
               + " (Sebastian Richter) gefunden. Ein Update von dieser Version ist nicht getestet; vorgesehen ist das Update von der letzten Original-Version "
               + LAST_ORIGINAL_WEBSYNC_VERSION
               + ". Bitte Konten und Umsätze nach dem ersten Abruf prüfen."
         );
      }
   }
}
