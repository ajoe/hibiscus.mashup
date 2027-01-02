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

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileFilter;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Random;
import java.util.stream.Stream;
import org.apache.commons.io.FileDeleteStrategy;
import org.apache.commons.io.FileUtils;
import org.apache.commons.io.comparator.LastModifiedFileComparator;
import org.apache.commons.io.filefilter.WildcardFileFilter;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class FileSysUtils {
   public static File lastFileModified(String dir) {
      File fl = new File(dir);
      File[] files = fl.listFiles(new FileFilter() {
         @Override
         public boolean accept(File file) {
            return file.isFile();
         }
      });
      long lastMod = Long.MIN_VALUE;
      File choice = null;

      for (File file : files) {
         if (file.lastModified() > lastMod) {
            choice = file;
            lastMod = file.lastModified();
         }
      }

      return choice;
   }

   public static File[] getTheNewestFiles(String filePath, String ext, int filesCount) {
      File dir = new File(filePath);
      FileFilter fileFilter = WildcardFileFilter.builder().setWildcards("*." + ext).get(); // Fork 1.0.8: Konstruktor veraltet (commons-io)
      File[] files = dir.listFiles(fileFilter);
      File[] filesReturn = null;
      if (filesCount == 0) {
         return null;
      }

      if (files.length > 0) {
         Arrays.sort(files, LastModifiedFileComparator.LASTMODIFIED_REVERSE);
         filesReturn = new File[Math.min(filesCount, files.length)]; // Fork 1.0.10: nicht größer als nötig (keine leeren Plätze)
         if (files.length <= filesCount) {
            filesCount = files.length; // Fork 1.0.10: war files.length - 1, der letzte Platz blieb null
         }

         for (int f = 0; f < filesCount; f++) {
            filesReturn[f] = files[f];
         }
      }

      return filesReturn;
   }

   public static String getUsersDesktop() {
      String userDesktopPath = System.getProperty("user.home") + File.separator + "Arbeitsplatz" + File.separator;
      File usersDesktop = new File(userDesktopPath);
      if (!usersDesktop.exists() && !usersDesktop.isDirectory()) {
         userDesktopPath = System.getProperty("user.home") + File.separator + "Schreibtisch" + File.separator;
         usersDesktop = new File(userDesktopPath);
      }

      if (!usersDesktop.exists() && !usersDesktop.isDirectory()) {
         userDesktopPath = System.getProperty("user.home") + File.separator + "Desktop" + File.separator;
         new File(userDesktopPath);
      }

      return userDesktopPath;
   }

   public static void fileEncodingConverter(String[] a) {
      String inFile = a[0];
      String inCharsetName = a[1];
      String outFile = a[2];
      String outCharsetName = a[3];

      try {
         System.out.println("FileEncodingConverter: java.lang.System.getProperty(\"file.encoding\"): " + System.getProperty("file.encoding"));
         if (System.getProperty("file.encoding").equals("MacRoman")) {
            inCharsetName = "Cp1258";
         }

         System.out.println("FileEncodingConverter: inFile: " + inFile);
         System.out.println("FileEncodingConverter: inCharsetName: " + inCharsetName);
         System.out.println("FileEncodingConverter: outFile: " + outFile);
         System.out.println("FileEncodingConverter: outCharsetName: " + outCharsetName);
         File file = new File(inFile);
         String content = FileUtils.readFileToString(file, inCharsetName);
         FileUtils.write(new File(outFile), content, outCharsetName);
         System.out.println("FileEncodingConverter: Number of input bytes: " + new File(inFile).length());
         System.out.println("FileEncodingConverter: Number of output bytes: " + new File(outFile).length());
      } catch (Exception e) {
         System.out.println(e.toString());
      }
   }

   public static void forceDeleteTarget(File target) throws IOException, InterruptedException {
      int round = 0;
      String lastErrorText = null;
      String stacktrace = null;

      do {
         if (target.exists()) {
            if (target.isDirectory()) {
               try {
                  Files.walkFileTree(target.toPath(), new SimpleFileVisitor<Path>() {
                     @Override
                     public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                        Files.delete(file);
                        return FileVisitResult.CONTINUE;
                     }

                     @Override
                     public FileVisitResult postVisitDirectory(Path dir, IOException exc) throws IOException {
                        Files.delete(dir);
                        return FileVisitResult.CONTINUE;
                     }
                  });
               } catch (IOException e2) {
                  IOException error = e2;
                  // Fork 1.0.27: Der Stream wird auch bei einem Fehler geschlossen.
                  try (Stream<Path> dirStream = Files.walk(target.toPath())) {
                     dirStream.map(Path::toFile).sorted(Comparator.reverseOrder()).forEach(File::delete);
                     lastErrorText = error.getMessage();
                     stacktrace = ExceptionUtils.getStackTrace(error);
                  }
               }
            } else {
               int waiter = 0;
               if (target.exists()) {
                  Files.delete(target.toPath());
               }

               Files.deleteIfExists(target.toPath());
               if (target.exists()) {
                  try {
                     FileDeleteStrategy.FORCE.delete(target);
                  } catch (Exception delLater) {
                     lastErrorText = delLater.getMessage();
                     stacktrace = ExceptionUtils.getStackTrace(delLater);
                  }

                  do {
                     Thread.sleep(100L);
                  } while (target.exists() && ++waiter < 10);
               }

               if (target.exists()) {
                  try {
                     FileUtils.forceDelete(target);

                     do {
                        Thread.sleep(100L);
                     } while (target.exists() && ++waiter < 15);
                  } catch (Exception delLater) {
                     lastErrorText = delLater.getMessage();
                     stacktrace = ExceptionUtils.getStackTrace(delLater);
                  }
               }

               if (target.exists() && target.isDirectory()) {
                  try {
                     FileUtils.cleanDirectory(target);
                     FileUtils.deleteDirectory(target);

                     do {
                        Thread.sleep(100L);
                     } while (target.exists() && ++waiter < 20);
                  } catch (Exception delLater) {
                     lastErrorText = delLater.getMessage();
                     stacktrace = ExceptionUtils.getStackTrace(delLater);
                  }
               }
            }
         }
      } while (target.exists() && ++round < 3);

      if (target.exists()) {
         FileUtils.forceDeleteOnExit(target);
         throw new IOException(
            "Not possible to delete target! (planned to delete on exit); Delete this target, plz => '"
               + target
               + "'  [ErrorMsg: "
               + lastErrorText
               + "]\nStacktrace: "
               + stacktrace
         );
      }
   }

   public static void replaceKeyWithRadndomInBinary(String binaryPath, String identStringWithSeparator, int followCharCount) throws Exception {
      String identString = "";
      String separatorString = "";
      if (identStringWithSeparator.contains("_")) {
         identString = identStringWithSeparator.split("_")[0];
         separatorString = "_";
      } else if (identStringWithSeparator.contains("-")) {
         identString = identStringWithSeparator.split("-")[0];
         separatorString = "-";
      } else if (identStringWithSeparator.contains("\\.")) {
         identString = identStringWithSeparator.split("\\.")[0];
         separatorString = ".";
      }

      File file = new File(binaryPath);
      int length = (int)file.length();

      byte[] data;

      // Fork 1.0.27: Eingabestrom und Zwischenspeicher werden automatisch geschlossen.
      try (FileInputStream in = new FileInputStream(file); ByteArrayOutputStream bs = new ByteArrayOutputStream(length)) {
         byte[] buffer = new byte[128000];
         int len;

         while ((len = in.read(buffer)) > 0) {
            bs.write(buffer, 0, len);
         }

         data = bs.toByteArray();
      }
      Random random = new Random();
      String text = "1234567890abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ";
      String text2 = "";

      for (int index = 0; index < identString.length(); index++) {
         // Fork 1.0.20: vorn keine Ziffer. Im Treiber steht die Kennung als Name in JavaScript (window.cdc_…), mit einer Ziffer
         // am Anfang ist das ungültig und der Browserstart scheitert, rund jedes sechste Mal (Issue #34)
         int ziffern = index == 0 ? 10 : 0;
         text2 = text2 + text.charAt(ziffern + random.nextInt(text.length() - ziffern));
      }

      text2 = text2 + separatorString;

      for (int i = 0; i < followCharCount; i++) {
         text2 = text2 + text.charAt(random.nextInt(text.length()));
      }

      System.out.println("Random-Key: " + text2);
      StringCharUtils.searchAndReplaceInBinaryData(
         data, identString + separatorString, identString + separatorString + ".{" + followCharCount + "}", StandardCharsets.US_ASCII, text2
      );
      // Fork 1.0.27: Ausgabestrom und Eingabe-Zwischenspeicher werden automatisch geschlossen.
      try (FileOutputStream out = new FileOutputStream(file); ByteArrayInputStream bs = new ByteArrayInputStream(data)) {
         byte[] buffer = new byte[128000];
         int len;

         while ((len = bs.read(buffer)) > 0) {
            out.write(buffer, 0, len);
         }

         out.flush();
      }
   }
}
