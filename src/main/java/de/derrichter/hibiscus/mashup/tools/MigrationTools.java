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
package de.derrichter.hibiscus.mashup.tools;

import de.willuhn.jameica.hbci.rmi.Konto;
import de.willuhn.util.ApplicationException;
import java.rmi.RemoteException;
import java.util.List;

public class MigrationTools {
   public static void setEmptyStringOnAccFields(Konto konto) throws Exception {
      if (konto.getKundennummer() == null) {
         konto.setKundennummer(new String(""));
      }

      if (konto.getKontonummer() == null) {
         konto.setKontonummer(new String(""));
      }

      if (konto.getUnterkonto() == null) {
         konto.setUnterkonto(new String(""));
      }

      if (konto.getBLZ() == null) {
         konto.setBLZ(new String(""));
      }

      if (konto.getBic() == null) {
         konto.setBic(new String(""));
      }

      if (konto.getIban() == null) {
         konto.setIban(new String(""));
      }

      konto.store();
   }

   public static boolean isKnownKontoDetail(String Detail, List<String> list) throws RemoteException, ApplicationException {
      if (Detail == null) {
         return false;
      }

      for (int x = 0; x < list.size(); x++) {
         if (Detail.contains(list.get(x))) {
            return true;
         }
      }

      return false;
   }}
