/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Finance.Websync. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
package de.derrichter.finance.websync.utils;

import java.io.BufferedInputStream;
import de.willuhn.logging.Logger;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.nio.file.attribute.PosixFilePermission;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.apache.commons.compress.archivers.ArchiveException;
import org.apache.commons.compress.archivers.ArchiveOutputStream;
import org.apache.commons.compress.archivers.ArchiveStreamFactory;
import org.apache.commons.compress.archivers.zip.X5455_ExtendedTimestamp;
import org.apache.commons.compress.archivers.zip.X7875_NewUnix;
import org.apache.commons.compress.archivers.zip.ZipArchiveEntry;
import org.apache.commons.compress.archivers.zip.ZipExtraField;
import org.apache.commons.compress.archivers.zip.ZipFile;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.filefilter.TrueFileFilter;
import org.apache.commons.lang3.exception.ExceptionUtils;

public final class ZipFileUtils {
   private static final List<String> DEFAULT_EXCLUDES = Collections.singletonList(".DS_Store");

   public static void extractAll(File sourceZip, File outputDir) throws Exception {
      Logger.trace("[ZipFileUtils] sourceZip to unpack: " + sourceZip.getAbsolutePath());
      Logger.trace("[ZipFileUtils] outputDirPath to unpack: " + outputDir.getAbsolutePath());
      if (!outputDir.exists()) {
         FileUtils.forceMkdir(outputDir);
      }

      try {
         ZipFile zipFile = ZipFile.builder().setFile(sourceZip).get(); // Fork 1.0.8: Konstruktor veraltet (commons-compress)

         try {
            for (ZipArchiveEntry zipArchiveEntry : Collections.list(zipFile.getEntries())) {
               if (!System.getProperty("os.name").contains("Win") || !zipArchiveEntry.isUnixSymlink()) {
                  extract(zipArchiveEntry, zipFile, outputDir);
               }
            }
         } catch (Throwable e2) {
            try {
               zipFile.close();
            } catch (Throwable e3) {
               e2.addSuppressed(e3);
            }

            throw e2;
         }

         zipFile.close();
      } catch (Exception error) {
         throw new Exception("unzip error: " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static void extract(String zipArchiveEntryName, File sourceZip, File outputDir) throws IOException, NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
      ZipFile zipFile = ZipFile.builder().setFile(sourceZip).get(); // Fork 1.0.8: Konstruktor veraltet (commons-compress)

      try {
         ZipArchiveEntry zipArchiveEntry = zipFile.getEntry(zipArchiveEntryName);
         extract(zipArchiveEntry, zipFile, outputDir);
      } catch (Throwable e3) {
         try {
            zipFile.close();
         } catch (Throwable e4) {
            e3.addSuppressed(e4);
         }

         throw e3;
      }

      zipFile.close();
   }

   private static void extract(ZipArchiveEntry zipArchiveEntry, ZipFile zipFile, File outputDir) throws IOException, NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
      File extractedFile = new File(outputDir, zipArchiveEntry.getName());
      FileUtils.forceMkdir(extractedFile.getParentFile());
      if (zipArchiveEntry.isUnixSymlink()) {
         if (isPosixFileStore(outputDir)) {
            Logger.trace("[ZipFileUtils] Extracting [l] " + zipArchiveEntry.getName());
            String symlinkTarget = zipFile.getUnixSymlink(zipArchiveEntry);
            File symPath = new File(symlinkTarget);
            if (symPath.exists()) {
               Files.delete(extractedFile.toPath());
            }

            Files.deleteIfExists(extractedFile.toPath());
            Files.createSymbolicLink(extractedFile.toPath(), symPath.toPath());
         } else {
            Logger.trace("[ZipFileUtils] Skipping ! [l] " + zipArchiveEntry.getName());
         }
      } else if (zipArchiveEntry.isDirectory()) {
         Logger.trace("[ZipFileUtils] Extracting [d] " + zipArchiveEntry.getName());
         FileUtils.forceMkdir(extractedFile);
      } else {
         if (extractedFile.exists()) {
            FileUtils.forceDelete(extractedFile);
         }

         Logger.trace("[ZipFileUtils] Extracting [f] " + zipArchiveEntry.getName());
         InputStream in = zipFile.getInputStream(zipArchiveEntry);

         try {
            OutputStream out = new FileOutputStream(extractedFile);

            try {
               in.transferTo(out); // Fork 1.0.8: statt veraltetem commons-compress IOUtils.copy
            } catch (Throwable ignored) {
               try {
                  out.close();
               } catch (Throwable ignored2) {
                  ignored.addSuppressed(ignored2);
               }

               throw ignored;
            }

            out.close();
         } catch (Throwable e5) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable e6) {
                  e5.addSuppressed(e6);
               }
            }

            throw e5;
         }

         if (in != null) {
            in.close();
         }
      }

      updatePermissions(extractedFile, zipArchiveEntry.getUnixMode());
   }

   private static void updatePermissions(File file, int unixMode) throws IOException {
      if (!Files.isSymbolicLink(file.toPath()) && isPosixFileStore(file)) {
         Set<PosixFilePermission> permissions = getPosixPermissionsAsSet(unixMode);
         if (!permissions.isEmpty()) {
            Files.setPosixFilePermissions(file.toPath(), permissions);
         }
      }
   }

   public static void compressDirectory(File rootDir, boolean includeAsRoot, File output) throws IOException, NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
      if (!rootDir.isDirectory()) {
         throw new IOException("Provided file is not a directory");
      }

      try {
         OutputStream archiveStream = new FileOutputStream(output);

         try {
            ArchiveOutputStream archive = new ArchiveStreamFactory().createArchiveOutputStream("zip", archiveStream);

            try {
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

               archive.finish();
            } catch (Throwable ignored3) {
               if (archive != null) {
                  try {
                     archive.close();
                  } catch (Throwable e5) {
                     ignored3.addSuppressed(e5);
                  }
               }

               throw ignored3;
            }

            if (archive != null) {
               archive.close();
            }
         } catch (Throwable ignored4) {
            try {
               archiveStream.close();
            } catch (Throwable ignored) {
               ignored4.addSuppressed(ignored);
            }

            throw ignored4;
         }

         archiveStream.close();
      } catch (IOException e) { // Fork 1.0.7: ArchiveException ist ab commons-compress 1.28 eine IOException
         throw new IOException(e);
      }
   }

   private static void insertObject(File file, String entryName, ArchiveOutputStream archive) throws IOException, NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
      if (Files.isSymbolicLink(file.toPath())) {
         insertSymlink(file, entryName, Files.readSymbolicLink(file.toPath()).toString(), archive);
      } else if (file.isDirectory()) {
         insertDirectory(file, entryName, archive);
      } else if (file.isFile()) {
         insertFile(file, entryName, archive);
      }
   }

   private static void insertSymlink(File file, String entryName, String linkTarget, ArchiveOutputStream archive) throws IOException {
      if (Files.isSymbolicLink(file.toPath())) {
         ZipArchiveEntry newEntry = new ZipArchiveEntry(entryName);
         setExtraFields(file.toPath(), 40960, newEntry);
         archive.putArchiveEntry(newEntry);
         archive.write(linkTarget.getBytes());
         archive.closeArchiveEntry();
      } else {
         throw new IOException("Provided file is not a symlink");
      }
   }

   private static void insertDirectory(File dir, String entryName, ArchiveOutputStream archive) throws IOException {
      if (dir.isDirectory()) {
         ZipArchiveEntry newEntry = new ZipArchiveEntry(entryName + "/");
         setExtraFields(dir.toPath(), 16384, newEntry);
         archive.putArchiveEntry(newEntry);
         archive.closeArchiveEntry();
      } else {
         throw new IOException("Provided file is not a directory");
      }
   }

   private static void insertFile(File file, String entryName, ArchiveOutputStream archive) throws IOException, NoSuchMethodException, SecurityException, IllegalAccessException, IllegalArgumentException, InvocationTargetException {
      if (DEFAULT_EXCLUDES.contains(file.getName())) {
         Logger.trace("[ZipFileUtils] Skipping ! [l] {} " + entryName);
      } else if (file.isFile()) {
         ZipArchiveEntry newEntry = new ZipArchiveEntry(entryName);
         setExtraFields(file.toPath(), 32768, newEntry);
         archive.putArchiveEntry(newEntry);
         BufferedInputStream input = new BufferedInputStream(new FileInputStream(file));
         input.transferTo(archive); // Fork 1.0.8: statt veraltetem commons-compress IOUtils.copy
         input.close();
         archive.closeArchiveEntry();
      } else {
         throw new IOException("Provided file is not a file");
      }
   }

   private static void setExtraFields(Path filePath, int fileType, ZipArchiveEntry entry) throws IOException {
      if (isPosixFileStore(filePath)) {
         Set<PosixFilePermission> perms = Files.getPosixFilePermissions(filePath);
         entry.setUnixMode(fileType | getPosixPermissionsAsInt(perms));
         X5455_ExtendedTimestamp x5455 = getX5455(filePath);
         X7875_NewUnix x7875 = getX7875(filePath);
         if (x5455 != null && x7875 != null) {
            entry.setExtraFields(new ZipExtraField[]{x5455, x7875});
         }
      }
   }

   private static X5455_ExtendedTimestamp getX5455(Path filePath) throws IOException {
      X5455_ExtendedTimestamp x5455 = null;
      if (isPosixFileStore(filePath)) {
         Map<String, Object> fileAttr = getFileAttributes(filePath);
         if (fileAttr.get("lastModifiedTime") != null && fileAttr.get("lastAccessTime") != null) {
            x5455 = new X5455_ExtendedTimestamp();
            x5455.setModifyJavaTime(new Date(((FileTime)fileAttr.get("lastModifiedTime")).toMillis()));
            x5455.setAccessJavaTime(new Date(((FileTime)fileAttr.get("lastAccessTime")).toMillis()));
         }
      }

      return x5455;
   }

   private static X7875_NewUnix getX7875(Path filePath) throws IOException {
      X7875_NewUnix x7875 = null;
      if (isPosixFileStore(filePath)) {
         Map<String, Object> fileAttr = getFileAttributes(filePath);
         if (fileAttr.get("gid") != null && fileAttr.get("uid") != null) {
            x7875 = new X7875_NewUnix();
            x7875.setGID(Long.valueOf(fileAttr.get("gid").toString()));
            x7875.setUID(Long.valueOf(fileAttr.get("uid").toString()));
         }
      }

      return x7875;
   }

   private static Map<String, Object> getFileAttributes(Path path) throws IOException {
      return Files.readAttributes(path, "unix:*", LinkOption.NOFOLLOW_LINKS);
   }

   private static String getRelativePath(File base, File path) {
      return base.toPath().relativize(path.toPath()).toString().replace("\\", "/");
   }

   public static boolean isPosixFileStore(File file) throws IOException {
      return isPosixFileStore(file.toPath());
   }

   public static boolean isPosixFileStore(Path path) throws IOException {
      return Files.isSymbolicLink(path) || Files.getFileStore(path).supportsFileAttributeView("posix");
   }

   public static int getPosixPermissionsAsInt(Set<PosixFilePermission> permissionSet) {
      int result = 0;
      if (permissionSet.contains(PosixFilePermission.OWNER_READ)) {
         result |= 256;
      }

      if (permissionSet.contains(PosixFilePermission.OWNER_WRITE)) {
         result |= 128;
      }

      if (permissionSet.contains(PosixFilePermission.OWNER_EXECUTE)) {
         result |= 64;
      }

      if (permissionSet.contains(PosixFilePermission.GROUP_READ)) {
         result |= 32;
      }

      if (permissionSet.contains(PosixFilePermission.GROUP_WRITE)) {
         result |= 16;
      }

      if (permissionSet.contains(PosixFilePermission.GROUP_EXECUTE)) {
         result |= 8;
      }

      if (permissionSet.contains(PosixFilePermission.OTHERS_READ)) {
         result |= 4;
      }

      if (permissionSet.contains(PosixFilePermission.OTHERS_WRITE)) {
         result |= 2;
      }

      if (permissionSet.contains(PosixFilePermission.OTHERS_EXECUTE)) {
         result |= 1;
      }

      return result;
   }

   public static Set<PosixFilePermission> getPosixPermissionsAsSet(int mode) {
      Set<PosixFilePermission> permissionSet = new HashSet<>();
      if ((mode & 256) == 256) {
         permissionSet.add(PosixFilePermission.OWNER_READ);
      }

      if ((mode & 128) == 128) {
         permissionSet.add(PosixFilePermission.OWNER_WRITE);
      }

      if ((mode & 64) == 64) {
         permissionSet.add(PosixFilePermission.OWNER_EXECUTE);
      }

      if ((mode & 32) == 32) {
         permissionSet.add(PosixFilePermission.GROUP_READ);
      }

      if ((mode & 16) == 16) {
         permissionSet.add(PosixFilePermission.GROUP_WRITE);
      }

      if ((mode & 8) == 8) {
         permissionSet.add(PosixFilePermission.GROUP_EXECUTE);
      }

      if ((mode & 4) == 4) {
         permissionSet.add(PosixFilePermission.OTHERS_READ);
      }

      if ((mode & 2) == 2) {
         permissionSet.add(PosixFilePermission.OTHERS_WRITE);
      }

      if ((mode & 1) == 1) {
         permissionSet.add(PosixFilePermission.OTHERS_EXECUTE);
      }

      return permissionSet;
   }
}
