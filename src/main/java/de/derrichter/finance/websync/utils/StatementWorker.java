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
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Date;
import org.apache.commons.lang3.exception.ExceptionUtils;

public class StatementWorker {

   // Fork 1.0.10: liste.removeAll(liste) leert die Liste wie clear() – richtig, nur ungewöhnlich
   @SuppressWarnings("ModifyingCollectionWithItself")
   public static ArrayList sortBankArrayList(
      ArrayList transactionDataList, boolean reverse, String institutCharacteristics
   ) throws Exception {

      try {
         if (reverse) {
            Collections.reverse(transactionDataList);
            Logger.trace(
               "[WebSync:StatementWorker] reversed-transactionDataList enthält nun das MatrixArray:\n"
                  + StringCharUtils.formatedArrayListForLog(transactionDataList)
            );
         }

         ArrayList copyUnsortedDataList = StringCharUtils.deepCopyMatrixArrayList(transactionDataList);
         if (!institutCharacteristics.contains("inclInterBalace")) {
            Collections.sort(copyUnsortedDataList, new StringCharUtils.MatrixArrayListDateComparator());
         }

         ArrayList allDataDates = new ArrayList();

         for (int i = 0; i < copyUnsortedDataList.size(); i++) {
            if (i == 0) {
               allDataDates.add(((ArrayList)copyUnsortedDataList.get(i)).get(0));
            } else if (((Date)((ArrayList)copyUnsortedDataList.get(i)).get(0)).getTime()
               != ((Date)((ArrayList)copyUnsortedDataList.get(i - 1)).get(0)).getTime()) {
               allDataDates.add(((ArrayList)copyUnsortedDataList.get(i)).get(0));
            }
         }

         Logger.trace("[WebSync:StatementWorker] Liste eindeutiger Beleg-Datum im Auszug:\n" + StringCharUtils.formatedArrayListForLog(allDataDates));
         ArrayList dayArray = new ArrayList();
         ArrayList newFullArray = new ArrayList();

         for (int i = 0; i < allDataDates.size(); i++) {
            for (int arrayNr = 0; arrayNr < transactionDataList.size(); arrayNr++) {
               if (((Date)((ArrayList)transactionDataList.get(arrayNr)).get(0)).getTime() == ((Date)allDataDates.get(i)).getTime()) {
                  Logger.trace(
                     "[WebSync:StatementWorker] Transaktion "
                        + arrayNr
                        + "; "
                        + ((Date)((ArrayList)transactionDataList.get(arrayNr)).get(0)).getTime()
                        + " = "
                        + ((Date)allDataDates.get(i)).getTime()
                        + "; Adde Umsatz "
                        + ((ArrayList)transactionDataList.get(arrayNr)).get(2)
                        + "\tvom "
                        + ((ArrayList)transactionDataList.get(arrayNr)).get(0)
                        + "\t"
                        + ((ArrayList)transactionDataList.get(arrayNr)).get(6)
                  );
                  dayArray.add(StringCharUtils.deepCopyObject(transactionDataList.get(arrayNr)));
               }
            }

            newFullArray.addAll(dayArray);
            dayArray.removeAll(dayArray);
         }

         transactionDataList.removeAll(transactionDataList);
         transactionDataList.addAll(newFullArray);
         Logger.trace(
            "[WebSync:StatementWorker] Liste aller abgeholten Umsätze: (schon fertig formatiert und sortiert, bereit zur Verarbeitung):\n"
               + StringCharUtils.formatedArrayListForLog(transactionDataList)
         );
         return transactionDataList;
      } catch (Exception error) {
         throw new Exception("Fehler beim Verarbeiten transactionDataList und Umkehr-Copy-Sortier-Funktion; " + ExceptionUtils.getStackTrace(error));
      }
   }

   public static ArrayList createBankArrayListHeader(
      String institutAlias,
      String accountNr,
      double amount,
      double availableAmount,
      double unbookedAmount,
      String fromDateSimple,
      String toDateSimple,
      String accountInfo
   ) {
      ArrayList bankArrayListHeader = new ArrayList();
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(0))
         .add(
            "Automatisch generierter Kontoauszug der Java WebScraping-Bibliothek 'finance.websync' (beinhaltet die sortierterten, fertig formatierten Umsätze)"
         );
      bankArrayListHeader.add(new ArrayList());
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(2)).add("Institut:");
      ((ArrayList)bankArrayListHeader.get(2)).add(institutAlias);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(3)).add("Kontonummer:");
      ((ArrayList)bankArrayListHeader.get(3)).add(accountNr);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(4)).add("Kontostand:");
      ((ArrayList)bankArrayListHeader.get(4)).add(amount);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(5)).add("Verfügbarer Betrag:");
      ((ArrayList)bankArrayListHeader.get(5)).add(availableAmount);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(6)).add("davon nicht abgerechnet:");
      ((ArrayList)bankArrayListHeader.get(6)).add(unbookedAmount);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(7)).add("Abrufzeitraum:");
      ((ArrayList)bankArrayListHeader.get(7)).add(fromDateSimple + " bis " + toDateSimple);
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(8)).add("Auszugsdatum:");
      ((ArrayList)bankArrayListHeader.get(8)).add(new SimpleDateFormat().format(Calendar.getInstance().getTime()));
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(9)).add("Kontoinformation:");
      ((ArrayList)bankArrayListHeader.get(9)).add(accountInfo);
      bankArrayListHeader.add(new ArrayList());
      bankArrayListHeader.add(new ArrayList());
      ((ArrayList)bankArrayListHeader.get(11)).add("Buchungsdatum");
      ((ArrayList)bankArrayListHeader.get(11)).add("Valuta-Datum");
      ((ArrayList)bankArrayListHeader.get(11)).add("Betrag");
      ((ArrayList)bankArrayListHeader.get(11)).add("Saldo");
      ((ArrayList)bankArrayListHeader.get(11)).add("Währung");
      ((ArrayList)bankArrayListHeader.get(11)).add("Umsatzart");
      ((ArrayList)bankArrayListHeader.get(11)).add("Verwendungszweck");
      ((ArrayList)bankArrayListHeader.get(11)).add("IBAN");
      ((ArrayList)bankArrayListHeader.get(11)).add("BIC");
      ((ArrayList)bankArrayListHeader.get(11)).add("Gegenkonto-Name");
      ((ArrayList)bankArrayListHeader.get(11)).add("Gegenkonto-Nummer");
      ((ArrayList)bankArrayListHeader.get(11)).add("Gegenkonto-BLZ");
      ((ArrayList)bankArrayListHeader.get(11)).add("Kommentar");
      ((ArrayList)bankArrayListHeader.get(11)).add("Primanotakennzeichen");
      ((ArrayList)bankArrayListHeader.get(11)).add("Kundenreferenz");
      ((ArrayList)bankArrayListHeader.get(11)).add("End to End-Referenz");
      ((ArrayList)bankArrayListHeader.get(11)).add("Mandatsreferenz");
      ((ArrayList)bankArrayListHeader.get(11)).add("Creditor Identifier");
      ((ArrayList)bankArrayListHeader.get(11)).add("Zeilennummer-Auszug");
      ((ArrayList)bankArrayListHeader.get(11)).add("Boolean-Marker");
      return bankArrayListHeader;
   }
}
