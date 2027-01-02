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
package de.derrichter.finance.websync.utils;

import de.willuhn.logging.Logger;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.Collections;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.filefilter.TrueFileFilter;

// Fork 1.0.25: java.util.zip statt commons-compress. Das Entpacken (extractAll, extract) und die Unix-Rechte sind entfallen,
// das Plugin packt nur (Support-Paket in SysUtils, Screenshot-Archiv in HTMLUnitUtils)
public final class ZipFileUtils {
   private static final List<String> DEFAULT_EXCLUDES = Collections.singletonList(".DS_Store");

   public static void compressDirectory(File rootDir, boolean includeAsRoot, File output) throws IOException {
      if (!rootDir.isDirectory()) {
         throw new IOException("Provided file is not a directory");
      }

      // Fork 1.0.25: ZipOutputStream statt ArchiveOutputStream (Namen in UTF-8, wie bisher)
      try (ZipOutputStream archive = new ZipOutputStream(new FileOutputStream(output))) {
         String rootName = "";
         if (includeAsRoot) {
            insertDirectory(rootDir, rootDir.getName(), archive);
            rootName = rootDir.getName() + "/";
         }

         for (File file : FileUtils.listFilesAndDirs(rootDir, TrueFileFilter.TRUE, TrueFileFilter.TRUE)) {
            String relativePath = getRelativePath(rootDir, file);
            String entryName = rootName + relativePath;
            if (!relativePath.isEmpty() && !"/".equals(relativePath)) {
               insertObject(file, entryName, archive);
            }
         }
      }
   }

   private static void insertObject(File file, String entryName, ZipOutputStream archive) throws IOException {
      if (Files.isSymbolicLink(file.toPath())) {
         // Fork 1.0.25: java.util.zip kann keine symbolischen Links ablegen; in den gepackten Ordnern kommen keine vor
         Logger.trace("[ZipFileUtils] Skipping ! [l] " + entryName);
      } else if (file.isDirectory()) {
         insertDirectory(file, entryName, archive);
      } else if (file.isFile()) {
         insertFile(file, entryName, archive);
      }
   }

   private static void insertDirectory(File dir, String entryName, ZipOutputStream archive) throws IOException {
      archive.putNextEntry(newEntry(dir, entryName + "/"));
      archive.closeEntry();
   }

   private static void insertFile(File file, String entryName, ZipOutputStream archive) throws IOException {
      if (DEFAULT_EXCLUDES.contains(file.getName())) {
         Logger.trace("[ZipFileUtils] Skipping ! [f] " + entryName);
      } else {
         archive.putNextEntry(newEntry(file, entryName));
         Files.copy(file.toPath(), archive);
         archive.closeEntry();
      }
   }

   private static ZipEntry newEntry(File file, String entryName) throws IOException {
      ZipEntry entry = new ZipEntry(entryName);
      entry.setLastModifiedTime(Files.getLastModifiedTime(file.toPath()));
      return entry;
   }

   private static String getRelativePath(File base, File path) {
      return base.toPath().relativize(path.toPath()).toString().replace("\\", "/");
   }
}
