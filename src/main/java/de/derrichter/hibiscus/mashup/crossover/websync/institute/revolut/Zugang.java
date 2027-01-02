/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: API-Schlüssel und Signaturschlüssel für Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.crossover.websync.institute.revolut;

import de.derrichter.finance.websync.institute.revolut.ApiAbruf;
import de.derrichter.finance.websync.institute.revolut.ApiFehler;
import de.derrichter.finance.websync.institute.revolut.InstitutOptions;
import de.derrichter.finance.websync.institute.revolut.Kontodaten;
import de.derrichter.finance.websync.institute.revolut.Signaturschluessel;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.gui.dialogs.security.ApiSchluesselDialog;
import de.willuhn.jameica.hbci.Settings;
import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.jameica.security.Wallet;
import de.willuhn.jameica.system.Application;
import de.willuhn.util.ApplicationException;
import java.util.List;

/**
 * Beide Schlüssel liegen verschlüsselt im Wallet von Hibiscus, auch wenn Hibiscus keine PINs speichern soll: Den API-Schlüssel zeigt Revolut nur
 * einmal an, und ohne denselben Signaturschlüssel ist er wertlos.
 */
final class Zugang {
   static final String NEU_EINGEBEN = "API-Schlüssel neu eingeben";
   static final String SANDBOX = "Testumgebung (Sandbox) von Revolut verwenden";

   /** @param konten die Konten, mit denen der Schlüssel geprüft wurde */
   record Verbindung(ApiAbruf api, List<Kontodaten> konten) {
   }

   private Zugang() {
   }

   static Verbindung oeffne(Konto konto) throws Exception {
      boolean sandbox = Boolean.parseBoolean(konto.getMeta(SANDBOX, "false"));
      Wallet wallet = Settings.getWallet();
      String name = "mashup.revolut." + (sandbox ? "sandbox." : "") + StringCharUtils.createMD5Hash(String.valueOf(konto.getKundennummer()));
      Signaturschluessel signatur = signaturschluessel(wallet, name + ".signatur");

      String gespeichert = (String)wallet.get(name + ".api");
      boolean neu = gespeichert == null || Boolean.parseBoolean(konto.getMeta(NEU_EINGEBEN, "false"));
      String schluessel = neu ? frage(konto, signatur, sandbox) : gespeichert;
      ApiAbruf api = new ApiAbruf(sandbox ? InstitutOptions.API_URL_SANDBOX : InstitutOptions.API_URL, schluessel, signatur);
      boolean abgelehnt = false;
      try {
         return new Verbindung(api, api.konten());
      } catch (ApiFehler fehler) {
         abgelehnt = fehler.istSchluesselAbgelehnt();
         throw abgelehnt && !neu
            ? new ApplicationException(fehler.getMessage() + ". Einen neuen Schlüssel geben Sie in den Synchronisierungsoptionen des Kontos über „" + NEU_EINGEBEN + "“ ein", fehler)
            : fehler;
      } finally {
         // auch nach einer Störung oder ohne Leserecht: Revolut zeigt den Schlüssel kein zweites Mal
         if (neu && !abgelehnt) {
            wallet.set(name + ".api", schluessel);
            konto.setMeta(NEU_EINGEBEN, "false");
         }
      }
   }

   /** Der Signaturschlüssel wird gespeichert, bevor der Nutzer ihn bei Revolut einträgt. Nach einem Abbruch gilt derselbe weiter. */
   private static Signaturschluessel signaturschluessel(Wallet wallet, String name) throws Exception {
      String gespeichert = (String)wallet.get(name);
      if (gespeichert != null) {
         return Signaturschluessel.ausText(gespeichert);
      }
      Signaturschluessel neu = Signaturschluessel.neu();
      wallet.set(name, neu.alsText());
      return neu;
   }

   private static String frage(Konto konto, Signaturschluessel signatur, boolean sandbox) throws Exception {
      if (Application.inServerMode()) {
         throw new ApplicationException("Der API-Schlüssel für Revolut Business fehlt. Er lässt sich nur mit der Oberfläche von Hibiscus einrichten");
      }
      String erklaerung = "Für den Abruf braucht Hibiscus einen API-Schlüssel von Revolut Business. Das ist nur einmal nötig.\n\n"
         + "1. Melden Sie sich " + (sandbox ? "in der Sandbox von Revolut" : "bei Revolut Business") + " an und öffnen Sie die API-Konsole.\n"
         + "2. Legen Sie einen API-Schlüssel an. Wählen Sie nur Leserechte: unter „Accounts“ für „Accounts“ und „Transactions“.\n"
         + "3. Fügen Sie dort im Schritt für die Signatur den öffentlichen Schlüssel von unten ein.\n"
         + "4. Kopieren Sie den API-Schlüssel in das Feld unten. Revolut zeigt ihn nur einmal an.\n\n"
         + "Hibiscus speichert den Schlüssel mit dem Master-Passwort verschlüsselt.";
      return new ApiSchluesselDialog(
         InstitutOptions.LONG_NAME + ": API-Schlüssel „" + konto.getKundennummer() + "“ einrichten", erklaerung, signatur.oeffentlichAlsPem(),
         InstitutOptions.SCHLUESSEL_ANLEITUNG, InstitutOptions.MIN_PASS_LENGTH, InstitutOptions.MAX_PASS_LENGTH
      ).open();
   }
}
