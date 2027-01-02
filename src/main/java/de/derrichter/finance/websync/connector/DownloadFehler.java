/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: erklärt, warum ein Programm für den Browserstart nicht geladen werden konnte, mit der
 * Adresse, von der es kommen sollte. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.connector;

import java.io.File;
import java.net.ConnectException;
import java.net.UnknownHostException;
import java.net.http.HttpConnectTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.channels.UnresolvedAddressException;
import java.nio.file.FileSystemException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.net.ssl.SSLException;
import org.apache.commons.lang3.StringUtils;

/**
 * Meldungen zu den beiden Downloads vor dem ersten Browserstart: Das Plugin lädt den Selenium Manager
 * ({@link SeleniumManagerResolver}), und dieser lädt den Treiber für Chrome oder Edge.
 */
final class DownloadFehler {
   static final String ANLEITUNG = "https://github.com/ajoe/hibiscus.mashup/blob/main/docs/FAQ.md#browser-treiber-und-selenium-manager";

   /** So meldet Selenium, dass sein Programm fehlt. */
   private static final String MANAGER_FEHLT = "Unable to obtain Selenium Manager Binary";

   /** Kennzeichnet in {@link #lesbar} Fehler des Selenium Managers. Nur bei ihnen ist eine Adresse die eines Downloads. */
   private static final String TREIBER_FEHLT = "Treiber nicht verfügbar: ";

   private static final Pattern ADRESSE = Pattern.compile("https?://[^\\s()\"']+");

   private DownloadFehler() {
   }

   /** Erklärung, wenn der Selenium Manager nicht geladen oder nicht abgelegt werden konnte. */
   static String manager(String adresse, File ziel, Throwable fehler) {
      return "Das Hilfsprogramm „Selenium Manager“ konnte nicht geladen oder gespeichert werden. Es sucht den passenden Treiber für"
         + " Chrome oder Edge, das Plugin lädt es vor dem ersten Browser-Abruf einmal herunter."
         + "\nAdresse: " + ohneZugangsdaten(adresse)
         + "\nGrund: " + grund(fehler)
         + "\nZielordner: " + ziel.getParent();
   }

   /** Der Grund in Worten; unbekannte Fehler bleiben, wie Java sie meldet. */
   static String grund(Throwable fehler) {
      for (Throwable ursache = fehler; ursache != null; ursache = ursache.getCause()) {
         if (ursache instanceof HttpConnectTimeoutException) {
            return "Zeitüberschreitung beim Verbinden";
         }

         if (ursache instanceof HttpTimeoutException) {
            return "Zeitüberschreitung beim Laden";
         }

         if (ursache instanceof UnknownHostException || ursache instanceof UnresolvedAddressException) {
            return "Server nicht gefunden, vermutlich keine Internetverbindung";
         }

         if (ursache instanceof SSLException) {
            return "Sichere Verbindung (TLS) nicht möglich: " + ursache.getMessage();
         }

         if (ursache instanceof FileSystemException) {
            return "Datei oder Ordner nicht beschreibbar: " + ursache.getMessage();
         }
      }

      if (fehler instanceof ConnectException) {
         return "Verbindung nicht möglich, der Server oder Proxy nimmt sie nicht an";
      }

      return StringUtils.isBlank(fehler.getMessage()) ? fehler.getClass().getSimpleName() : ohneZugangsdaten(fehler.getMessage());
   }

   /**
    * Der lesbare Teil einer Meldung von Selenium. Scheitert der Selenium Manager, enthält die erste Zeile nur seinen
    * Aufruf, der Grund samt Adresse steht in der zweiten.
    */
   static String lesbar(String meldung) {
      String text = StringUtils.trimToEmpty(meldung);
      if (text.contains(MANAGER_FEHLT)) {
         return "Selenium Manager fehlt";
      }

      String[] zeilen = text.split("\\R");
      boolean aufruf = zeilen.length > 1 && zeilen[0].contains("Command failed with code") && !zeilen[1].startsWith("Build info");
      return ohneZugangsdaten(aufruf ? TREIBER_FEHLT + zeilen[1].trim() : zeilen[0].trim());
   }

   /**
    * Die ganze Meldung für den Nutzer, wenn ein Download den Browserstart verhindert hat.
    *
    * @param managerFehler Ergebnis von {@link #manager} oder leer
    * @param fehler je Browser die Meldung aus {@link #lesbar}
    * @return leer, wenn es nicht an einem Download lag
    */
   static String erklaerung(String managerFehler, List<String> fehler) {
      if (!managerFehler.isEmpty() && fehler.stream().anyMatch(zeile -> zeile.contains(lesbar(MANAGER_FEHLT)))) {
         return managerFehler + hilfe();
      }

      List<String> adressen = fehler.stream()
         .filter(zeile -> zeile.contains(TREIBER_FEHLT))
         .map(DownloadFehler::adresse)
         .filter(StringUtils::isNotEmpty)
         .distinct()
         .toList();
      if (adressen.isEmpty()) {
         return "";
      }

      return "Der passende Treiber für den Browser konnte nicht heruntergeladen werden. Er wird beim ersten Abruf und nach einem"
         + " Update des Browsers geladen."
         + "\nAdresse: " + String.join("\nAdresse: ", adressen)
         + hilfe();
   }

   private static String adresse(String meldung) {
      Matcher treffer = ADRESSE.matcher(meldung);
      return treffer.find() ? StringUtils.stripEnd(treffer.group(), ".,:;") : "";
   }

   private static String hilfe() {
      return "\nWas hilft:"
         + "\n- Den Abruf noch einmal starten, oft war nur die Verbindung kurz gestört."
         + "\n- Die Adresse im Browser öffnen. Geht das auch dort nicht, sperrt vermutlich eine Firewall, ein Virenscanner oder ein Proxy"
         + " den Zugriff. Den Proxy für Jameica stellen Sie unter Datei -> Einstellungen ein."
         + "\n- Ohne Zugang zu dieser Adresse: " + ANLEITUNG;
   }

   private static String ohneZugangsdaten(String text) {
      return text.replaceAll("(https?://)[^/\\s@]+@", "$1");
   }
}
