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
package de.derrichter.finance.websync.institute.barclays;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.WebClient;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlElement;
import org.htmlunit.html.HtmlPage;
import org.htmlunit.html.HtmlTable;
import org.htmlunit.html.HtmlTableRow;

public class WebPull_Tg {
   public static ArrayList getTransData(
      WebClient syncWebClient,
      String unterkontoArt,
      String fromDateSimple,
      String toDateSimple,
      HtmlPage postLoginPage
   ) throws Exception {
      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;

      try {
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Auslesen des aktuellen Token der Sitzung ...");

         String kontoart;
         String token;

         try {
            if (!postLoginPage.asXml().contains("_toktok_=")) {
               throw new Exception(
                  "Die aktuelle Seite enthält keinen Token der aktuellen Sitzung. Bitte nochmals versuchen. " + EntwicklerHinweis.TEXT
               );
            }

            String postLoginResponse = postLoginPage.asXml();
            int tokenStart = postLoginResponse.indexOf("_toktok_=") + 9;
            int tokenEnde = postLoginResponse.indexOf(34, tokenStart);
            token = postLoginResponse.substring(tokenStart, tokenEnde);
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "aktueller Token der Sitzung ist: " + token);
            unterkontoArt = unterkontoArt.toLowerCase();
            if (!unterkontoArt.equals("tagesgeld") && !unterkontoArt.equals("festgeld")) {
               throw new Exception("Ihre Einstellungen im Feld Unterkonto sind nicht korrekt. Stellen Sie bitte 'Tagesgeld' oder 'Festgeld' ein");
            }

            kontoart = unterkontoArt;
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "Die abzurufende Kontoart ist: " + kontoart);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Abbruch: " + error.getMessage());
         }

         // Fork 1.0.19: neue Adresse, die alte leitet nur noch weiter (Issue #35)
         String getDataPageURL = "https://tagesgeld.easybank.de/<kontoart>/index?_toktok_=".replace("<kontoart>", kontoart) + token;
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "GET " + getDataPageURL);

         HtmlPage dataPage;

         try {
            dataPage = (HtmlPage)syncWebClient.getPage(getDataPageURL);
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "dataPage (Seite): " + dataPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (dataPage == null) {
            throw new Exception("Die Umsatzübersicht konnte nicht aufgerufen werden!");
         }

         String dataPageXML = dataPage.asXml();

         try {
            WebUtils_Tg.checkResponse(dataPageXML, dataPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         // Fork 1.0.19: Saldo auf der Umsatzseite lesen statt auf der Seite nach der Anmeldung, dort steht er nicht mehr (Issue #35)
         String amountText = NeueTagesgeldSeite.saldo(dataPage);
         if (amountText == null) {
            Logger.warn("[WebSync:Barclays] Kein eindeutiger Saldo, Aufbau der Seite: " + NeueTagesgeldSeite.aufbau(dataPage));
            isSelfException = true;
            throw new Exception("Auf der Umsatzseite wurde kein eindeutiger Saldo gefunden. " + EntwicklerHinweis.TEXT);
         }

         Logger.trace("[WebSync:Barclays] " + getLogMethod + "amountText: " + amountText);
         double amount = Double.parseDouble(StringCharUtils.parseAndFormatAmount(amountText));
         Logger.debug("[WebSync:Barclays] " + getLogMethod + "Amount: " + amount);
         String formaction = "/" + kontoart + "/umsatz/";

         HtmlElement searchSubmit;

         try {
            // Fork 1.0.19: Zeitraum auf der Umsatzseite eintragen, nicht auf der Seite nach der Anmeldung (Issue #35)
            searchSubmit = NeueTagesgeldSeite.setzeZeitraum(dataPage, fromDateSimple, toDateSimple);
         } catch (Exception error) {
            Logger.warn("[WebSync:Barclays] Umsatzsuche nicht gefunden, Aufbau der Seite: " + NeueTagesgeldSeite.aufbau(dataPage));
            isSelfException = true;
            throw new Exception(
               "Fehler beim setzen der Abrufzeitraum-Werte oder des Suchen-Button (siehe Log - " + EntwicklerHinweis.TEXT + ")\nLog-Eintrag: "
                  + ExceptionUtils.getStackTrace(error)
            );
         }

         try {
            dataPage = (HtmlPage)searchSubmit.click();
            syncWebClient.waitForBackgroundJavaScript(10000L);
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "DataPage (Suche): " + dataPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + ExceptionUtils.getStackTrace(error));
         }

         if (dataPage == null) {
            throw new Exception("Die Suche-Folgeseite konnte nicht aufgerufen werden!");
         }

         dataPageXML = dataPage.asXml();

         try {
            WebUtils_Tg.checkResponse(dataPageXML, dataPage);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         double notSaldo = 0.0;
         String transData;
         boolean hatTabelle = dataPage.getFirstByXPath("//table[@id='umsaetze']") != null; // Fork 1.0.19
         if (dataPageXML.contains("keine Umsätze im gewählten Zeitraum") || !hatTabelle && NeueTagesgeldSeite.meldetKeineUmsaetze(dataPage)) {
            transData = "Automatisch generierter Kontoauszug für ein Konto der Barclays Bank Ireland PLC Hamburg\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nZeitraum:;"
               + fromDateSimple
               + " bis "
               + toDateSimple
               + "\nAnzahl der Transaktionen:;0\nKontostand:;"
               + amount
               + "\ndavon nicht abgerechnet:;0\n\nGebucht am;Wertstellung am;Verwendungszweck;Betrag (EUR)\nIm gewähltem Abrufzeitraum sind keine Transaktionen vorhanden";
         } else if (!hatTabelle) {
            // Fork 1.0.19: Umsätze als Liste statt als Tabelle (Issue #35)
            List<String> umsaetze = leseUmsatzliste(dataPage);
            transData = "Automatisch generierter Kontoauszug\nKontostand:;"
               + amount
               + "\n\nGebucht am;Wertstellung am;Verwendungszweck;Betrag (EUR)\n"
               + String.join("\n", umsaetze)
               + "\n";
         } else {
            int rowCount = 0;
            int transCount = 0;
            HtmlPage countDataPage = dataPage.cloneNode(true);
            boolean moreRadio = false;
            int loopCheck = 0;
            int pageCount = 1;
            int checkUmsatzZeilenHash = -1;

            do {
               Logger.debug("[WebSync:Barclays] " + getLogMethod + "############### ES WIRD DIE '" + pageCount + "' SEITE GEZÄHLT ###############");
               loopCheck++;
               HtmlAnchor nextPage = null;
               countDataPage.getEnclosingWindow().setEnclosedPage(countDataPage);
               int umsatzZeilenHash = ((HtmlTable)countDataPage.getFirstByXPath("//table[@id='umsaetze']")).getRows().hashCode();
               Logger.debug(
                  "[WebSync:Barclays] " + getLogMethod + "UmsatzZeilen-Liste und dessen Hash-Code von dieser Seite (UmsatzZeilenHash): " + umsatzZeilenHash
               );
               int ZeilenCount = ((HtmlTable)countDataPage.getFirstByXPath("//table[@id='umsaetze']")).getRowCount() - 2;
               rowCount += ZeilenCount;
               if (checkUmsatzZeilenHash != umsatzZeilenHash) {
                  Logger.debug("[WebSync:Barclays] UmsatzZeilen und CheckUmsatzZeilen sind hier KOMMISCHERWEISE GLEICH ...");
               } else {
                  Logger.debug("[WebSync:Barclays] UmsatzZeilen und CheckUmsatzZeilen sind nun RICHTIG UNTERSCHIEDLICH ...");
               }

               if (ZeilenCount >= 10) {
                  moreRadio = false;
                  Logger.trace("[WebSync:Barclays] Es sind zehn Umsatz-Zeilen auf dieser Seite vorhanden; Check ob es danach noch weiter geht ...");
                  nextPage = (HtmlAnchor)countDataPage.getFirstByXPath("//div[contains(.,'Weiter')]/child::a");
                  Logger.debug("[WebSync:Barclays] " + getLogMethod + "getTransData; nextPage: " + nextPage);
                  if (nextPage != null) {
                     Logger.trace("[WebSync:Barclays] Es ist ein 'Seite vor'-Button vorhanden; Check ob dieser einen Verweis als Attribut hat");
                     String nextButtonValue = nextPage.getHrefAttribute();
                     if (!StringCharUtils.isNullOrEmptyOrNothing(nextButtonValue) && checkUmsatzZeilenHash != umsatzZeilenHash) {
                        Logger.debug("[WebSync:Barclays] " + getLogMethod + "getTransData; nextButtonValue: " + nextButtonValue);
                        Logger.debug(
                           "[WebSync:Barclays] aktueller 'Weiter'-Button hat einen Verweis als Attribute und neue UmsatzZeilen sind auf der Seite vorhanden; demnach prüfen ob noch mehr Transaktionen vorhanden ..."
                        );
                        moreRadio = true;
                        checkUmsatzZeilenHash = umsatzZeilenHash;
                        if (checkUmsatzZeilenHash == umsatzZeilenHash) {
                           Logger.debug("[WebSync:Barclays] UmsatzZeilen und CheckUmsatzZeilen sind nach Angleich RICHTIG GLEICH ...");
                        } else {
                           Logger.debug(
                              "[WebSync:Barclays] UmsatzZeilen und CheckUmsatzZeilen sind nach Angleich KOMISCHERWEISE UNTERSCHIEDLICH ..."
                           );
                        }
                     } else {
                        moreRadio = false;
                     }
                  } else {
                     Logger.debug("[WebSync:Barclays] Weiter-Button hat keinen HREF also keine weitere Seite vorhanden");
                  }
               } else {
                  moreRadio = false;
               }

               countDataPage = null;
               if (moreRadio) {
                  countDataPage = (HtmlPage)nextPage.click();
                  Logger.debug("[WebSync:Barclays] " + getLogMethod + "getTransData; Next countDataPage: " + countDataPage);
                  countDataPage.getEnclosingWindow().setEnclosedPage(countDataPage);
                  int PreCheckUmsatzZeilenHash = ((HtmlTable)countDataPage.getFirstByXPath("//table[@id='umsaetze']")).getRows().hashCode();
                  if (checkUmsatzZeilenHash == PreCheckUmsatzZeilenHash) {
                     Logger.debug("[WebSync:Barclays] UmsatzZeilen auf der nächsten Seite sind GLEICH also keine Transaktionen mehr vorhanden...");
                  } else {
                     Logger.debug("[WebSync:Barclays] UmsatzZeilen auf der nächsten Seite sind UNTERSCHIEDLICH also weitere Transaktionen...");
                     pageCount++;
                  }

                  Logger.debug("[WebSync:Barclays] " + getLogMethod + "Es gibt somit nun soviele Seiten: " + pageCount);
               }
            } while (loopCheck != 200 && moreRadio);

            Logger.debug(
               "[WebSync:Barclays] " + getLogMethod + "getTransData; Anzahl aller Umsatz-Zeilen: " + rowCount + "  (Sollte Anzahl Transaktionen entsprechen)"
            );
            transData = "Automatisch generierter Kontoauszug für ein Konto der Barclays Bank Ireland PLC Hamburg\n\n\nDatum des Auszugs:;"
               + new Date()
               + "\nZeitraum:;"
               + fromDateSimple
               + " bis "
               + toDateSimple
               + "\nAnzahl der Transaktionen:;<insertTransCount>\nKontostand:;"
               + amount
               + "\ndavon nicht abgerechnet:;<insertNotSaldo>\n\nGebucht am;Wertstellung am;Verwendungszweck;Betrag (EUR)\n";
            Logger.debug("[WebSync:Barclays] " + getLogMethod + "Transaktionsdaten aus der Homepage exportieren ...");

            try {
               loopCheck = 0;
               int rowCountLoop = 0;
               int runCount = 0;
               HtmlPage getDataPage = dataPage.cloneNode(true);
               getDataPage.getEnclosingWindow().setEnclosedPage(getDataPage);

               do {
                  String dataXML = getDataPage.asXml();
                  loopCheck++;
                  runCount++;
                  HtmlTable umsatzTabelle = (HtmlTable)getDataPage.getFirstByXPath("//table[@id='umsaetze']");
                  List<HtmlTableRow> umsatzZeilen = ((HtmlTable)getDataPage.getFirstByXPath("//table[@id='umsaetze']")).getRows();
                  int valutaStart = dataXML.lastIndexOf("Betrag");
                  int dataCount = umsatzZeilen.size();
                  Logger.trace(
                     "[WebSync:Barclays] " + getLogMethod + "alle '" + (dataCount - 2) + "' UmsatzZeilen dieser Seite:\n" + umsatzTabelle.asNormalizedText()
                  );
                  transCount += dataCount - 2;

                  for (int i = 1; i < dataCount - 1; i++) {
                     double monitorPercent = 30.0 + 29.0 / rowCount * (rowCountLoop + 1);
                     WebProgressMonitor.setPercentComplete((int)monitorPercent);
                     rowCountLoop++;
                     String buchungsDataText = umsatzZeilen.get(i).getCell(0).asNormalizedText();
                     String buchungsData = StringCharUtils.shrinkString(buchungsDataText).replaceAll("&nbsp;", "").replaceAll(" ", "").replaceAll("\\s+", "");
                     Logger.trace("[WebSync:Barclays] " + getLogMethod + "BuchungsData: " + buchungsData);
                     String valutaDataText = umsatzZeilen.get(i).getCell(1).asNormalizedText();
                     String valutaData = StringCharUtils.shrinkString(valutaDataText).replaceAll("&nbsp;", "").replaceAll(" ", "").replaceAll("\\s+", "");
                     String purpDataText = umsatzZeilen.get(i).getCell(2).asNormalizedText().replaceAll("\\u00dcberweisung", "");
                     String purpData = StringCharUtils.shrinkString(purpDataText);
                     String saldoDataText = umsatzZeilen.get(i).getCell(3).asNormalizedText();
                     String saldoData = StringCharUtils.shrinkString(saldoDataText).replaceAll("&nbsp;", "").replaceAll(" ", "").replaceAll("\\s+", "");
                     String stateData;
                     if (StringCharUtils.isNullOrEmptyOrNothing(buchungsData)) {
                        stateData = "ungebucht";
                        notSaldo += Double.parseDouble(
                              StringCharUtils.shrinkString(saldoData)
                                 .replaceAll("\\.", "")
                                 .replaceAll(",", ".")
                                 .replaceAll("&nbsp;", "")
                                 .replaceAll(" ", "")
                                 .replaceAll(" €", "")
                                 .replaceAll(" &euro;", "")
                                 .replaceAll("\\+", "")
                                 .replaceAll("\\s", "")
                                 .trim()
                           )
                           * -1.0;
                     } else {
                        stateData = "abgerechnet";
                     }

                     transData = transData + buchungsData + ";" + valutaData + ";" + purpData + ";" + saldoData + ";" + stateData + "\n";
                  }

                  if (pageCount > runCount) {
                     getDataPage.getEnclosingWindow().setEnclosedPage(getDataPage);
                     HtmlAnchor anchor = getDataPage.getAnchorByText(String.valueOf(runCount + 1));
                     Logger.debug("[WebSync:Barclays] " + getLogMethod + "getTransData; nextPage: " + anchor);
                     getDataPage = (HtmlPage)anchor.click();
                  }
               } while (loopCheck != 200 && runCount < pageCount);

               transData = transData.replace("<insertNotSaldo>", String.valueOf(notSaldo));
               transData = transData.replace("<insertTransCount>", String.valueOf(transCount));
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception(
                  "Die Transaktionsdaten konnten nicht ohne Fehler ausgelesen werden (siehe Log)\nLog-Eintrag: " + ExceptionUtils.getStackTrace(error)
               );
            }
         }

         if (transData == null) {
            throw new Exception("Der Kontoauszug konnte nicht erstellt werden! (TransData=NULL)");
         }

         Logger.trace(
            "[WebSync:Barclays] "
               + getLogMethod
               + "csvResponse: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n======================= END DATA =======================\n"
         );
         if (!transData.contains("<html") && !transData.contains("<head")) {
            String[] dataResponse = new String[]{transData, Double.toString(amount)};
            String[][] matrixArrayData = null;
            matrixArrayData = StringCharUtils.data2matrixArray(transData.replace("\"", "\\\""), '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;

            for (int i = 0; i < matrixArrayData.length; i++) {
               if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
                  Logger.trace(
                     "[WebSync:Barclays] "
                        + getLogMethod
                        + "matrixArrayData: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] checkColumn = matrixArrayData[i][0].split("\\.");
                     float testnumber = Float.parseFloat(checkColumn[0]);
                     testnumber = Float.parseFloat(checkColumn[1]);
                     testnumber = Float.parseFloat(checkColumn[2]);
                     Logger.trace(
                        "[WebSync:Barclays] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ..."
                     );
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace("[WebSync:Barclays] " + getLogMethod + e.toString());
                     continue;
                  }

                  try {
                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][0].split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10))
                        );
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     String[] arrayvaluta = matrixArrayData[i][1].split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(
                              Integer.parseInt(arrayvaluta[2], 10), Integer.parseInt(arrayvaluta[1], 10) - 1, Integer.parseInt(arrayvaluta[0], 10)
                           )
                        );
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double betrag = Double.parseDouble(StringCharUtils.parseAndFormatAmount(matrixArrayData[i][3]));
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(betrag);
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Double.parseDouble("0"));
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String("EUR"));
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     if (String.valueOf(betrag).indexOf("-") == -1) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Einzahlung");
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Überweisung");
                     }

                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][2])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(matrixArrayData[i][2]));
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     if (String.valueOf(betrag).indexOf("-") != -1) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add("Referenzkonto");
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(new String())) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][1].replaceAll("Reference: ", ""));
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:Barclays] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                     );
                     arrayRowCount++;
                  } catch (Exception error) {
                     isSelfException = true;
                     throw new Exception("Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(error));
                  }
               }
            }

            ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(transactionDataList, false, "");
            ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
               "Barclays", unterkontoArt, amount, amount, notSaldo, fromDateSimple, toDateSimple, ""
            );
            sortetBankArrayListAndData.addAll(sortetTransactionDataList);
            return sortetBankArrayListAndData;
         } else {
            throw new Exception(
               "Kontoauszug abholen fehlgeschlagen! Beinhaltet falsche Daten. Bitte neu versuchen oder überprüfen Sie dies mit einem manuellen Download auf der Bank-Homepage"
            );
         }
      } catch (Exception error) {
         if (isSelfException) {
            throw new Exception(error.getMessage());
         } else {
            throw new Exception("Exception beim Abrufen der Kontoumsätze: " + ExceptionUtils.getStackTrace(error));
         }
      }
   }

   // Fork 1.0.19: alle Seiten der neuen Umsatzliste (Issue #35)
   private static List<String> leseUmsatzliste(HtmlPage ersteSeite) throws Exception {
      List<String> alle = new ArrayList<>();
      List<String> vorige = List.of();
      HtmlPage seite = ersteSeite;
      int nummer = 1;

      while (true) {
         List<String> umsaetze;

         try {
            if (!NeueTagesgeldSeite.hatUmsatzliste(seite)) {
               throw new Exception("Auf Seite " + nummer + " wurden weder Umsätze noch ein Hinweis auf fehlende Umsätze gefunden");
            }

            umsaetze = NeueTagesgeldSeite.umsaetze(seite);
         } catch (Exception andersAufgebaut) {
            Logger.warn("[WebSync:Barclays] " + andersAufgebaut.getMessage() + ", Aufbau der Seite: " + NeueTagesgeldSeite.aufbau(seite));
            throw andersAufgebaut;
         }

         if (nummer > 1 && umsaetze.equals(vorige)) {
            return alle; // „Weiter“ zeigt noch einmal dieselbe Seite
         }

         alle.addAll(umsaetze);
         vorige = umsaetze;
         HtmlAnchor weiter = NeueTagesgeldSeite.naechsteSeite(seite, nummer);
         if (weiter == null) {
            return alle;
         }

         if (nummer++ == 200) {
            throw new Exception("Die Umsatzliste hat mehr als 200 Seiten");
         }

         seite = (HtmlPage)weiter.click();
         WebUtils_Tg.checkResponse(seite.asXml(), seite);
      }
   }
}
