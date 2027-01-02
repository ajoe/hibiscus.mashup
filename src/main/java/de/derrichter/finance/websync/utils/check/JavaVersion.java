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
package de.derrichter.finance.websync.utils.check;

import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class JavaVersion {
   static String osArtString = System.getProperty("os.name");
   static String javaHomeString = System.getProperty("java.home");
   static String javaVenString = System.getProperty("java.vendor");
   static String javaSysCodePage = System.getProperty("file.encoding");
   static String javaVer = null;
   static String javaVerDate = null;
   static String javaVendorVersion = null;
   static String javaVmSpecificationVer = null;
   static String javaVmVersion = null;
   static String javaSpecificationVersion = null;
   static String javaClassVersion = null;
   static String toHaveCodepage = null;

   public static void check(String minJavaVer) throws Exception {
      boolean isSelfException = false;
      WebProgressMonitor.log("Überprüfe Java-Version und den verwendeten Zeichensatz ...");
      Logger.info("[WebSync:JavaCheck] Überprüfe Java-Version und den verwendeten Zeichensatz ...");

      try {
         if (osArtString.toLowerCase().contains("mac")) {
            toHaveCodepage = "UTF-8";
         } else if (osArtString.contains("Win")) {
            toHaveCodepage = "Cp1252, ISO-8859-15";
         } else {
            toHaveCodepage = "UTF-8, ISO-8859-15";
         }

         try {
            Class<?> javaClass = Class.forName("java.lang.Class");
            javaVer = System.getProperty("java.version");
            javaVerDate = System.getProperty("java.version.date");
            javaVendorVersion = System.getProperty("java.vendor.version");
            javaVmSpecificationVer = System.getProperty("java.vm.specification.version");
            javaVmVersion = System.getProperty("java.vm.version");
            javaSpecificationVersion = System.getProperty("java.specification.version");
            javaClassVersion = System.getProperty("java.class.version");
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception(
               "Java-Version konnte nicht ermittelt werden. Stellen Sie sicher dass Java mindestens in der Version "
                  + minJavaVer
                  + " installiert ist\n"
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         Logger.debug("[WebSync:JavaCheck] minJavaVer: " + minJavaVer);
         Logger.debug("[WebSync:JavaCheck] original Java-Version: " + javaVer);
         Logger.debug("[WebSync:JavaCheck] original Java-Versionsdate: " + javaVerDate);
         Logger.debug("[WebSync:JavaCheck] original Java Vendor-Version: " + javaVendorVersion);
         Logger.debug("[WebSync:JavaCheck] original Java VM-Specification-Version: " + javaVmSpecificationVer);
         Logger.debug("[WebSync:JavaCheck] original Java VM-Version: " + javaVmVersion);
         Logger.debug("[WebSync:JavaCheck] original Java Specification-Version: " + javaSpecificationVersion);
         Logger.debug("[WebSync:JavaCheck] original Java Class-Version: " + javaClassVersion);
         Logger.debug("[WebSync:JavaCheck] toHaveCodepage: " + toHaveCodepage);
         Logger.debug("[WebSync:JavaCheck] javaSysCodePage: " + javaSysCodePage);
         String[] minJavaArray = minJavaVer.split("\\.");
         Logger.trace("[WebSync:JavaCheck] minJavaArray size: " + minJavaArray.length);
         Logger.debug(
            "[WebSync:JavaCheck] minJavaArray[0]: "
               + minJavaArray[0]
               + " / in parseFloat: "
               + Float.parseFloat(minJavaArray[0])
               + "    und    minJavaArray[1]: "
               + minJavaArray[1]
               + " / in parseFloat: "
               + Float.parseFloat(minJavaArray[1])
               + "    und    minJavaArray[2]: "
               + minJavaArray[2]
               + " / in parseFloat: "
               + Float.parseFloat(minJavaArray[2])
         );
         if (javaVer.endsWith("-ea")) {
            javaVer = javaVer.replace("-ea", "");
         }

         String[] javaVerArray = javaVer.split("\\.");
         Logger.trace("[WebSync:JavaCheck] isJavaVerArray size: " + javaVerArray.length);
         String javaVerArrayContent2 = null;
         if (javaVerArray.length > 2) {
            javaVerArrayContent2 = javaVerArray[2];
         }

         if (javaVerArray.length > 2 && javaVerArray[2].contains("_")) {
            javaVerArray[2] = javaVerArray[2].split("_")[1];
            Logger.trace("[WebSync:JavaCheck] javaVerArray[2] after split _: " + javaVerArray[2]);
         } else if (javaVerArray.length > 2 && javaVerArray[2].contains("-")) {
            javaVerArrayContent2 = javaVerArray[2].split("-")[0];
            Logger.trace("[WebSync:JavaCheck] javaVerArray[2] after split - [0]: " + javaVerArray[2].split("-")[0]);
            Logger.trace("[WebSync:JavaCheck] javaVerArray[2] after split - [1]: " + javaVerArray[2].split("-")[1]);
            if (javaVerArrayContent2.equals("0")) {
               javaVerArrayContent2 = javaVerArray[2].split("-")[1];
            }

            javaVerArray[2] = javaVerArrayContent2;
         } else if (javaVerArray.length == 1 && StringUtils.isNumeric(javaVerArray[0])) {
            javaVerArray = new String(javaVerArray[0] + ".0.0").split("\\.");
         } else if (javaVerArray.length == 1 && javaVerArray[0].contains("_")) {
            javaVerArray = new String(javaVerArray[0].split("_")[0] + ".0.0").split("\\.");
         } else if (javaVerArray.length == 2 && StringUtils.isNumeric(javaVerArray[0]) && StringUtils.isNumeric(javaVerArray[1])) {
            javaVerArray = new String(javaVerArray[0] + javaVerArray[1] + ".0").split("\\.");
         }

         Logger.debug(
            "[WebSync:JavaCheck] javaVerArray[0]: "
               + javaVerArray[0]
               + " / in parseFloat: "
               + Float.parseFloat(javaVerArray[0])
               + "    und    javaVerArray[1]: "
               + javaVerArray[1]
               + " / in parseFloat: "
               + Float.parseFloat(javaVerArray[1])
               + "    und    javaVerArray[2]: "
               + javaVerArray[2]
               + " / in parseFloat: "
               + Float.parseFloat(javaVerArray[2])
         );
         if (Float.parseFloat(javaVerArray[0]) >= Float.parseFloat(minJavaArray[0])
            && (
               Float.parseFloat(javaVerArray[0]) != Float.parseFloat(minJavaArray[0])
                  || Float.parseFloat(javaVerArray[1]) >= Float.parseFloat(minJavaArray[1])
            )
            && (
               Float.parseFloat(javaVerArray[0]) != Float.parseFloat(minJavaArray[0])
                  || Float.parseFloat(javaVerArray[1]) != Float.parseFloat(minJavaArray[1])
                  || Float.parseFloat(javaVerArray[2]) >= Float.parseFloat(minJavaArray[2])
            )) {
            // Fork: Seit Java 18 (JEP 400) ist UTF-8 auf allen Systemen der Standardzeichensatz von Java,
            // unabhängig von der Codepage des Betriebssystems. Das ist dann kein Fehler.
            boolean utf8IsJavaDefault = Float.parseFloat(javaVerArray[0]) >= 18 && "UTF-8".equalsIgnoreCase(javaSysCodePage);
            if (!utf8IsJavaDefault && javaSysCodePage.indexOf(toHaveCodepage) == -1 && toHaveCodepage.indexOf(javaSysCodePage) == -1) {
               WebProgressMonitor.log(
                  "ACHTUNG: Java-Version "
                     + javaVer
                     + " ist zwar OK aber verwendet falschen Zeichensatz '"
                     + javaSysCodePage
                     + "' (Richtig wäre '"
                     + toHaveCodepage
                     + "')"
               );
               Logger.warn(
                  "[WebSync:JavaCheck] ACHTUNG: Java-Version "
                     + javaVer
                     + " ist zwar OK aber verwendet falschen Zeichensatz '"
                     + javaSysCodePage
                     + "' (Richtig wäre '"
                     + toHaveCodepage
                     + "')"
               );
            } else {
               WebProgressMonitor.log(
                  "OK: Java-Version "
                     + javaVer
                     + " von '"
                     + javaVenString
                     + "' installiert, aktiv und verwendet Zeichensatz '"
                     + javaSysCodePage
                     + "' (Home: "
                     + javaHomeString
                     + ")"
               );
               Logger.info(
                  "[WebSync:JavaCheck] Java-Version "
                     + javaVer
                     + " von '"
                     + javaVenString
                     + "' installiert, aktiv und verwendet Zeichensatz '"
                     + javaSysCodePage
                     + "' (Home: "
                     + javaHomeString
                     + ")"
               );
            }
         } else {
            isSelfException = true;
            throw new Exception(
               "Achtung: Java-Version zu niedrig. Mindestens Version "
                  + minJavaVer
                  + " wird benötigt. (aktuell verwendete Umgebung durch Jameica ist die Version "
                  + javaVer
                  + ")"
            );
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("(JavaVersion): " + ExceptionUtils.getStackTrace(error));
         }
      }
   }
}
