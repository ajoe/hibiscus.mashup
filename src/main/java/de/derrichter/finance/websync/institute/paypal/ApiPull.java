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
package de.derrichter.finance.websync.institute.paypal;

import de.derrichter.finance.websync.utils.StatementWorker;
import de.derrichter.hibiscus.mashup.crossover.callback.WebProgressMonitor;
import de.willuhn.logging.Logger;
import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.finance.websync.utils.SysUtils;
import java.net.URLDecoder;
import java.nio.charset.Charset;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.TimeZone;
import javax.xml.bind.DatatypeConverter;
import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.exception.ExceptionUtils;
import org.htmlunit.Page;
import org.htmlunit.WebClient;

public class ApiPull {
   // Fork 1.0.10: bekannter Fehler des Originals (AGENTS.md, Abschnitt 6): das Ergebnis von
   // shrinkString(...).replace(...) für die Rechnungsnummer wird verworfen. Nicht korrigiert, weil sich sonst der
   // Verwendungszweck und damit die Hibiscus-Prüfsumme vorhandener Umsätze ändern könnte (doppelte Umsätze).
   @SuppressWarnings("ReturnValueIgnored")
   public static ArrayList getTransData(
      WebClient syncWebClient,
      String kundennummer,
      String responseUser,
      String ResponseSign,
      String responsePassword,
      String responseIntervall,
      String fromDateSimple,
      String toDateSimple
   ) throws Exception {
      if (StringCharUtils.isNullOrEmptyOrNothing(kundennummer) || kundennummer.length() < 4) {
         throw new Exception("Die Login-Mailadresse (Kundennummer) wurde nicht gesetzt");
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(responseUser) || responseUser.length() < 4) {
         throw new Exception("Der API-Benutzername wurde nicht gesetzt");
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(ResponseSign) || ResponseSign.length() < 4) {
         throw new Exception("Die API-Unterschrift wurde nicht gesetzt");
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(responsePassword) || responsePassword.length() < 4) {
         throw new Exception("Das API-Passwort wurde nicht gesetzt");
      }

      if (StringCharUtils.isNullOrEmptyOrNothing(responseIntervall)) {
         throw new Exception("Das API-Abrufintervall wurde nicht gesetzt");
      }

      String getLogMethod = "[getTransData] ";
      boolean isSelfException = false;
      String adr = "";
      String send_adr = "";
      SimpleDateFormat simpleDateFormat = new SimpleDateFormat("dd.MM.yyyy");
      Date DateNow = new Date();

      try {
         String transData = "Datum;Zeit;Zeitzone;Name;Art;Status;Währung;Brutto;Gebühr;Netto;Von E-Mail-Adresse;An E-Mail-Adresse;Transaktionscode;Status der Gegenpartei;Adressstatus;Verwendungszweck;Artikelnummer;Betrag für Versandkosten;Versicherungsbetrag;Umsatzsteuer;Käufer-ID;Angebotsende;Rechnungsnummer;Guthaben;Adresse;Zusätzliche Angaben;Ort;Staat/Provinz/Region/Landkreis/Territorium/Präfektur/Republik;PLZ;Land;Notiz\n";
         adr = "USER=" + responseUser + "&PWD=" + responsePassword + "&SIGNATURE=" + ResponseSign + "&VERSION=" + "204" + "&METHOD=GetBalance";
         send_adr = "https://api-3t.paypal.com/nvp?" + adr;
         Logger.info(
            "[WebSync:PayPal] "
               + getLogMethod
               + "API-Saldoabruf ... (GET Encoded: "
               + "https://api-3t.paypal.com/nvp?"
               + adr.replace(responseUser, "*******").replace(responsePassword, "*******").replace(ResponseSign, "*******")
               + ")"
         );

         Page apiresponse;

         try {
            apiresponse = syncWebClient.getPage(send_adr);
            Logger.debug("[WebSync:PayPal] " + getLogMethod + "apiresponse (Guthaben): " + apiresponse);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("WebDriver-Fehler: " + error.getMessage());
         }

         if (apiresponse == null) {
            throw new Exception("Transaktionen (API) konnten nicht aufgerufen werden!");
         }

         String amountData = URLDecoder.decode(apiresponse.getWebResponse().getContentAsString(Charset.forName("UTF-8")), "UTF-8") + "&";

         try {
            ApiUtils.checkApiResponse(amountData, "GetBalance");
         } catch (Exception error) {
            isSelfException = true;
            Logger.debug(
               "[WebSync:PayPal] Original API-Response zur Fehleranalyse beim Entwickler (kann sensible Daten enthalten):\n---------------BEGIN API-RESPONSE---------------\n"
                  + amountData
                  + "\n----------------END API-RESPONSE----------------"
            );
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         double amount = Double.NaN;
         if (amountData.indexOf("L_AMT") < 0) {
            throw new Exception("Aktuelles Guthaben konnte mit der API nicht ermittelt werden!");
         }

         int amountStart = amountData.indexOf("L_AMT") + 7;
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Index of amountStart: " + amountStart);
         int amountEnd = amountData.indexOf("&", amountStart);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Index of amountEnd: " + amountEnd);
         String amountText = amountData.substring(amountStart, amountEnd);
         amount = Double.parseDouble(amountText);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Amount-Text: " + amountText);
         long intervalMillis = Long.parseLong(responseIntervall) * 3600000L;
         long fromDateLong = simpleDateFormat.parse(fromDateSimple).getTime();
         long toDateLong = simpleDateFormat.parse(toDateSimple).getTime();
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "übergebener Wert für das API-Abrufintervall: " + responseIntervall);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "API-Abrufintervall wurde auf den Wert gesetzt (Stunden): " + intervalMillis / 3600000L);
         int countIntervalls = (int)Math.ceil((toDateLong - fromDateLong - intervalMillis) / intervalMillis);
         if (countIntervalls < 1) {
            countIntervalls = 1;
         }

         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Im Abrufzeitraum befinden sich so viele Abruf-Intervalle: " + countIntervalls);
         int CounterI = 0;
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDateSimple]: " + fromDateSimple);
         Date fromDate = simpleDateFormat.parse(fromDateSimple);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDate]: " + fromDate);
         fromDate = SysUtils.setHour(fromDate, 0);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDate Hour 0]: " + fromDate);
         fromDate = SysUtils.setMinutes(fromDate, 0);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDate Minutes 0]: " + fromDate);
         fromDate = SysUtils.setSeconds(fromDate, 0);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDate Seconds 0]: " + fromDate);
         TimeZone callTimeZone = TimeZone.getTimeZone("Europe/Berlin");
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [callTimeZone]: " + callTimeZone);
         int callOffset = callTimeZone.getRawOffset();
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [callOffset]: " + callOffset);
         Calendar callcalendar = Calendar.getInstance(callTimeZone);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [callcalendar with timezone]: " + callcalendar);
         callcalendar.set(
            SysUtils.getYear(fromDate),
            SysUtils.getMonth(fromDate),
            SysUtils.getDay(fromDate),
            SysUtils.getHour(fromDate),
            SysUtils.getMinutes(fromDate),
            SysUtils.getSeconds(fromDate)
         );
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [callcalendar set fromdate]: " + callcalendar);
         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Abruf-Zeit im Kalender als Offset-Check (mSec): " + callcalendar.getTime());
         int callTimeDiff;
         if (callTimeZone.inDaylightTime(callcalendar.getTime())) {
            callTimeDiff = callOffset * 2;
         } else {
            callTimeDiff = callOffset;
         }

         Logger.debug("[WebSync:PayPal] " + getLogMethod + "Differenz (Zeitverschiebung) der Zeitzone des Abrufers zur UTC-Zeit: " + callTimeDiff);
         fromDate.setTime(fromDate.getTime() - callTimeDiff);
         Logger.trace("[WebSync:PayPal] " + getLogMethod + "Entwickler's Datum-Check [fromDate - callTimeDiff]: " + fromDate);
         Date toDate = simpleDateFormat.parse(toDateSimple);
         toDate.setTime(fromDate.getTime() + intervalMillis);
         boolean stopAPIcall = false;
         boolean lastIntervall = false;
         if (toDate.getTime() > DateNow.getTime()) {
            lastIntervall = true;
            toDate = DateNow;
         }

         WebProgressMonitor.log("API-Transaktionssuche mit eingestelltem Intervall von '" + intervalMillis / 3600000L + " Std.' gestartet ...");

         // PayPal verlangt fuer STARTDATE/ENDDATE UTC/GMT nach ISO 8601, z.B. 2013-08-24T05:38:48Z
         String[] datePatternList = new String[]{"yyyy-MM-dd'T'HH:mm:ss'Z'", "yyyy-MM-dd HH:mm:ss", "yyyyMMdd'T'HHmmss'Z'"};
         int datePattern = 0;
         SimpleDateFormat nvpDate = new SimpleDateFormat(datePatternList[datePattern]);
         nvpDate.setTimeZone(TimeZone.getTimeZone("GMT"));
         do {
            CounterI++;
            double MonitorPercent = Math.ceil(15.0 + 34.0 / countIntervalls * CounterI);
            WebProgressMonitor.setPercentComplete((int)MonitorPercent);
            adr = "USER="
               + responseUser
               + "&PWD="
               + responsePassword
               + "&SIGNATURE="
               + ResponseSign
               + "&VERSION="
               + "204"
               + "&METHOD=TransactionSearch&STARTDATE="
               + nvpDate.format(fromDate)
               + "&ENDDATE="
               + nvpDate.format(toDate);
            send_adr = "https://api-3t.paypal.com/nvp?" + adr;
            Logger.info(
               "[WebSync:PayPal] "
                  + getLogMethod
                  + "API-Transaktionsabruf ... (GET Encoded: "
                  + "https://api-3t.paypal.com/nvp?"
                  + adr.replace(responseUser, "*******").replace(responsePassword, "*******").replace(ResponseSign, "*******")
                  + ")"
            );
            String fromDateSimpleText = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss z").format(fromDate);
            String toDateSimpleText = new SimpleDateFormat("dd.MM.yyyy HH:mm:ss z").format(toDate);
            String callIntervall = fromDateSimpleText + "  bis  " + toDateSimpleText;
            Logger.info("[WebSync:PayPal] " + getLogMethod + "Abrufzeitraum: von " + callIntervall);

            try {
               apiresponse = syncWebClient.getPage(send_adr);
               Logger.debug("[WebSync:PayPal] " + getLogMethod + "apiresponse (Umsatzsuche): " + apiresponse);
            } catch (Exception error) {
               isSelfException = true;
               throw new Exception("WebDriver-Fehler: " + error.getMessage());
            }

            if (apiresponse == null) {
               throw new Exception("Tranaktionen (API) konnten nicht aufgerufen werden!");
            }

            String dataMessage = URLDecoder.decode(apiresponse.getWebResponse().getContentAsString(Charset.forName("UTF-8")), "UTF-8") + "&";
            Logger.trace("[WebSync:PayPal] " + getLogMethod + "DataMessage: \n" + dataMessage);

            try {
               ApiUtils.checkApiResponse(dataMessage, "TransactionSearch\n" + callIntervall);
            } catch (Exception error) {
                String searchError = String.valueOf(error.getMessage());
                if (searchError.contains("date is invalid") && datePattern + 1 < datePatternList.length) {
                   datePattern++;
                   nvpDate = new SimpleDateFormat(datePatternList[datePattern]);
                   nvpDate.setTimeZone(TimeZone.getTimeZone("GMT"));
                   Logger.warn(
                      "[WebSync:PayPal] "
                         + getLogMethod
                         + "PayPal lehnte das Datumsformat der Abfrage ab ("
                         + searchError
                         + "), Wiederholungsversuch mit Muster '"
                         + datePatternList[datePattern]
                         + "'"
                   );
                   WebProgressMonitor.log("Datumsformat der API-Abfrage umgestellt auf '" + datePatternList[datePattern] + "'");
                   CounterI--;
                   continue;
                }
                isSelfException = true;
               Logger.debug(
                  "[WebSync:PayPal] Original API-Response zur Fehleranalyse beim Entwickler (kann sensible Daten enthalten):\n---------------BEGIN API-RESPONSE---------------\n"
                     + dataMessage
                     + "\n----------------END API-RESPONSE----------------"
               );
               throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
            }

            String[] transactionData = dataMessage.split("&");
            ArrayList transactionID = new ArrayList();

            for (int i = 0; i < transactionData.length; i++) {
               if (transactionData[i].contains("L_TRANSACTIONID")) {
                  String[] IDsplit = transactionData[i].split("=");
                  transactionID.add(IDsplit[1].replace("\"", "").replace(";", ","));
               }
            }

            Logger.trace("[WebSync:PayPal] " + getLogMethod + "Dieses abgerufene Datenpaket enthält '" + transactionID.size() + "' Transaktionen");
            Logger.trace(
               "[WebSync:PayPal] " + getLogMethod + "API-Datenpaket analysieren, Daten aus dem Suchergebnis holen und Detailabruf starten wenn passend"
            );

            for (int l = transactionID.size() - 1; l >= 0; l--) {
               String datum = "";
               String zeit = "";
               String zeitzone = "";
               String name = "";
               String art = "";
               String status = "";
               String waehrung = "";
               String brutto = "";
               String gebuehr = "";
               String netto = "";
               String von_E_Mail_Adresse = "";
               String an_E_Mail_Adresse = "";
               String transaktionscode = "";
               String status_der_Gegenpartei = "";
               String adressstatus = "";
               String verwendungszweck = "";
               String artikelnummer = "";
               String betrag_fuer_Versandkosten = "";
               String versicherungsbetrag = "";
               String umsatzsteuer = "";
               String kaeufer_ID = "";
               String angebotsende = "";
               String rechnungsnummer = "";
               String guthaben = "";
               String adresse = "";
               String zusaetzliche_Angaben = "";
               String ort = "";
               String staat_Provinz_Region = "";
               String plz = "";
               String land = "";
               String notiz = "";
               int timestampStart = dataMessage.indexOf("L_TIMESTAMP" + l + "=");
               if (timestampStart == -1) {
                  isSelfException = true;
                  throw new Exception(
                     "Datenzeile 'L_TIMESTAMP"
                        + l
                        + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                        + transactionID.get(l)
                        + "); Bitte dem Entwickler im Forum melden"
                  );
               }

               timestampStart = dataMessage.indexOf("=", timestampStart) + 1;
               int timestampEnd = dataMessage.indexOf("&L", timestampStart);
               String timestampText = dataMessage.substring(timestampStart, timestampEnd);
               String[] datumZeit = timestampText.split("T");
               String[] datumTeile = datumZeit[0].split("-");
               String[] zeitTeile = datumZeit[1].substring(0, 8).split(":");
               int jahr = Integer.parseInt(datumTeile[0], 10);
               int monat = Integer.parseInt(datumTeile[1], 10) - 1;
               int tag = Integer.parseInt(datumTeile[2], 10);
               int stunde = Integer.parseInt(zeitTeile[0], 10);
               int minuten = Integer.parseInt(zeitTeile[1], 10);
               int sekunden = Integer.parseInt(zeitTeile[2], 10);
               TimeZone fromTimeZone = TimeZone.getTimeZone("GMT0");
               TimeZone toTimeZone = TimeZone.getTimeZone("Europe/Berlin");
               Calendar calendar = Calendar.getInstance(fromTimeZone);
               calendar.set(jahr, monat, tag, stunde, minuten, sekunden);
               calendar.add(14, fromTimeZone.getRawOffset() * -1);
               if (fromTimeZone.inDaylightTime(calendar.getTime())) {
                  calendar.add(14, calendar.getTimeZone().getDSTSavings() * -1);
               }

               calendar.add(14, toTimeZone.getRawOffset());
               if (toTimeZone.inDaylightTime(calendar.getTime())) {
                  calendar.add(14, toTimeZone.getDSTSavings());
               }

               Logger.trace(
                  "[WebSync:PayPal] "
                     + getLogMethod
                     + "Kalender-Zeit (nach dem Konvertieren in lokale Zeitzone) ist "
                     + calendar.getTime()
                     + " in "
                     + toTimeZone.getDisplayName()
               );
               datum = new SimpleDateFormat("dd.MM.yyyy").format(calendar.getTime());
               zeit = new SimpleDateFormat("hh:mm:ss").format(calendar.getTime());
               int timezoneStart = dataMessage.indexOf("L_TIMEZONE" + l + "=");
               if (timezoneStart == -1) {
                  isSelfException = true;
                  throw new Exception(
                     "Datenzeile 'L_TIMEZONE"
                        + l
                        + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                        + transactionID.get(l)
                        + "); Bitte dem Entwickler im Forum melden"
                  );
               }

               timezoneStart = dataMessage.indexOf("=", timezoneStart) + 1;
               int timezoneEnd = dataMessage.indexOf("&L", timezoneStart);
               zeitzone = dataMessage.substring(timezoneStart, timezoneEnd).replace("\"", "").replace(";", ",");
               boolean checkDST = toTimeZone.inDaylightTime(calendar.getTime());
               if (!checkDST) {
                  zeitzone = "MEZ";
               } else if (checkDST) {
                  zeitzone = "MESZ";
               }

               int nameStart = dataMessage.indexOf("L_NAME" + l + "=");
               String checkName = "";
               if (nameStart == -1) {
                  name = "";
               } else {
                  nameStart = dataMessage.indexOf("=", nameStart) + 1;
                  int nameEnd = dataMessage.indexOf("&L", nameStart);
                  checkName = dataMessage.substring(nameStart, nameEnd).replace("\"", "").replace("'", "").replace(";", ",");
                  name = ApiUtils.translateTransactions(checkName, "Name", "");
               }

               int artStart = dataMessage.indexOf("L_TYPE" + l + "=");
               String checkArt = "";
               if (artStart == -1) {
                  if (checkName.contains("PayPal")) {
                     continue;
                  }

                  if (!StringCharUtils.isNullOrEmptyOrNothing(name)) {
                     isSelfException = true;
                     throw new Exception(
                        "Datenzeile 'L_TYPE"
                           + l
                           + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                           + transactionID.get(l)
                           + "); Bitte dem Entwickler im Forum melden"
                     );
                  }

                  art = "";
               } else {
                  artStart = dataMessage.indexOf("=", artStart) + 1;
                  int ArtEnd = dataMessage.indexOf("&L", artStart);
                  checkArt = dataMessage.substring(artStart, ArtEnd).replace("\"", "").replace(";", ",");
                  art = ApiUtils.translateTransactions(checkArt, "Typ", checkName);
               }

               if (!checkArt.equals("Subscription Completion") && !checkArt.equals("Subscription Creation")) {
                  int statusStart = dataMessage.indexOf("L_STATUS" + l + "=");
                  if (statusStart == -1) {
                     isSelfException = true;
                     throw new Exception(
                        "Datenzeile 'L_STATUS"
                           + l
                           + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                           + transactionID.get(l)
                           + "); Bitte dem Entwickler im Forum melden"
                     );
                  }

                  statusStart = dataMessage.indexOf("=", statusStart) + 1;
                  int statusEnd = dataMessage.indexOf("&L", statusStart);
                  String checkStatus = dataMessage.substring(statusStart, statusEnd).replace("\"", "").replace(";", ",");
                  status = ApiUtils.translateTransactions(checkStatus, "Status", "");
                  if (!checkStatus.equals("Created")
                     && !checkStatus.equals("Canceled")
                     && !checkStatus.equals("Pending")
                     && !checkStatus.equals("Suspended")
                     && !checkStatus.equals("Updated")) {
                     int waehrungStart = dataMessage.indexOf("L_CURRENCYCODE" + l + "=");
                     if (waehrungStart == -1) {
                        isSelfException = true;
                        throw new Exception(
                           "Datenzeile 'L_CURRENCYCODE"
                              + l
                              + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                              + transactionID.get(l)
                              + "); Bitte dem Entwickler im Forum melden"
                        );
                     }

                     waehrungStart = dataMessage.indexOf("=", waehrungStart) + 1;
                     int waehrungEnd = dataMessage.indexOf("&L", waehrungStart);
                     waehrung = dataMessage.substring(waehrungStart, waehrungEnd).replace("\"", "").replace(";", ",");
                     int bruttoStart = dataMessage.indexOf("L_AMT" + l + "=");
                     if (bruttoStart == -1) {
                        isSelfException = true;
                        throw new Exception(
                           "Datenzeile 'L_AMT"
                              + l
                              + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                              + transactionID.get(l)
                              + "); Bitte dem Entwickler im Forum melden"
                        );
                     }

                     bruttoStart = dataMessage.indexOf("=", bruttoStart) + 1;
                     int bruttoEnd = dataMessage.indexOf("&L", bruttoStart);
                     brutto = dataMessage.substring(bruttoStart, bruttoEnd).replace("\"", "").replace(";", ",");
                     int gebuehrStart = dataMessage.indexOf("L_FEEAMT" + l + "=");
                     if (gebuehrStart == -1) {
                        isSelfException = true;
                        throw new Exception(
                           "Datenzeile 'L_FEEAMT"
                              + l
                              + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                              + transactionID.get(l)
                              + "); Bitte dem Entwickler im Forum melden"
                        );
                     }

                     gebuehrStart = dataMessage.indexOf("=", gebuehrStart) + 1;
                     int gebuehrEnd = dataMessage.indexOf("&L", gebuehrStart);
                     gebuehr = dataMessage.substring(gebuehrStart, gebuehrEnd).replace("\"", "").replace(";", ",");
                     int nettoStart = dataMessage.indexOf("L_NETAMT" + l + "=");
                     if (nettoStart == -1) {
                        isSelfException = true;
                        throw new Exception(
                           "Datenzeile 'L_NETAMT"
                              + l
                              + "=' in der Ergebnisliste nicht gefunden (idx -1 @ "
                              + transactionID.get(l)
                              + "); Bitte dem Entwickler im Forum melden"
                        );
                     }

                     nettoStart = dataMessage.indexOf("=", nettoStart) + 1;
                     int nettoEnd = dataMessage.indexOf("&", nettoStart);
                     netto = dataMessage.substring(nettoStart, nettoEnd).replace("\"", "").replace(";", ",");
                     boolean setAnEmail = false;
                     if (dataMessage.indexOf("L_EMAIL" + l + "=") >= 0) {
                        int an_E_Mail_AdresseStart = dataMessage.indexOf("L_EMAIL" + l + "=");
                        an_E_Mail_AdresseStart = dataMessage.indexOf("=", an_E_Mail_AdresseStart) + 1;
                        int an_E_Mail_AdresseEnd = dataMessage.indexOf("&L", an_E_Mail_AdresseStart);
                        an_E_Mail_Adresse = dataMessage.substring(an_E_Mail_AdresseStart, an_E_Mail_AdresseEnd)
                           .replace("\"", "")
                           .replace("'", "")
                           .replace(";", ",");
                        setAnEmail = true;
                     }

                     transaktionscode = (String)transactionID.get(l);
                     if ((checkArt.equals("Payment") || checkArt.equals("Authorization") || checkArt.equals("Donation"))
                        && !checkArt.equals("Fee Reversal")
                        && !checkArt.equals("Temporary Hold")
                        && !checkArt.equals("Authorization")
                        && !checkArt.equals("Bill")
                        && !checkStatus.equals("Created")
                        && !checkStatus.equals("Canceled")
                        && !checkStatus.equals("Reversed")
                        && !checkStatus.equals("Suspended")
                        && !checkStatus.equals("Unclaimed")
                        && !StringCharUtils.isNullOrEmptyOrNothing(checkName)
                        && !StringCharUtils.isNullOrEmptyOrNothing(checkArt)
                        && !checkStatus.equals("Returned")) {
                        Logger.debug(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "API-Detailabruf der Transaktion mit der Abrufnummer: '"
                              + l
                              + "' von der Art '"
                              + checkArt
                              + "' und der ID '"
                              + transaktionscode
                              + "' ..."
                        );
                        adr = "USER="
                           + responseUser
                           + "&PWD="
                           + responsePassword
                           + "&SIGNATURE="
                           + ResponseSign
                           + "&VERSION="
                           + "204"
                           + "&METHOD=GetTransactionDetails&TRANSACTIONID="
                           + transaktionscode;
                        send_adr = "https://api-3t.paypal.com/nvp?" + adr;

                        try {
                           apiresponse = syncWebClient.getPage(send_adr);
                           Logger.debug("[WebSync:PayPal] " + getLogMethod + "apiresponse (Detailabruf): " + apiresponse);
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception("WebDriver-Fehler: " + error.getMessage());
                        }

                        if (apiresponse == null) {
                           throw new Exception("Transaktionsdetails (API) konnten nicht aufgerufen werden!");
                        }

                        String detailDataMessage = URLDecoder.decode(apiresponse.getWebResponse().getContentAsString(Charset.forName("UTF-8")), "UTF-8") + "&";
                        Logger.trace("[WebSync:PayPal] " + getLogMethod + "DetailDataMessage: \n" + detailDataMessage);

                        try {
                           ApiUtils.checkApiResponse(
                              detailDataMessage,
                              "\nvom: " + datum + " mit Betrag: " + brutto + "\n" + art + " [" + checkArt + "]\n" + status + " [" + checkStatus + "]"
                           );
                        } catch (Exception error) {
                           String transErrorDetail = "L_TIMESTAMP"
                              + l
                              + "="
                              + timestampText
                              + "&L_TIMEZONE"
                              + l
                              + "="
                              + zeitzone
                              + "&L_NAME"
                              + l
                              + "="
                              + checkName
                              + "&L_TYPE"
                              + l
                              + "="
                              + checkArt;
                           if (setAnEmail) {
                              transErrorDetail = transErrorDetail + "&L_EMAIL" + l + "=" + an_E_Mail_Adresse;
                           }

                           transErrorDetail = transErrorDetail
                              + "&L_STATUS"
                              + l
                              + "="
                              + checkStatus
                              + "&L_CURRENCYCODE"
                              + l
                              + "="
                              + waehrung
                              + "&L_AMT"
                              + l
                              + "="
                              + brutto
                              + "&L_FEEAMT"
                              + l
                              + "="
                              + gebuehr
                              + "&L_NETAMT"
                              + l
                              + "="
                              + netto;
                           Logger.debug(
                              "[WebSync:PayPal] Original API-Response zur Fehleranalyse beim Entwickler (kann sensible Daten enthalten):\nDetailabruf zu Transaktion: "
                                 + transErrorDetail
                                 + "\n---------------BEGIN API-RESPONSE---------------\n"
                                 + detailDataMessage
                                 + "\n----------------END API-RESPONSE----------------"
                           );
                           if (!detailDataMessage.contains("ERRORCODE0=10004-DIESER-ERROR-IST-WIRD-IM-MOMENT-ANGEZEIGT-ABER-NICHT-IGNORIERT")
                              || !detailDataMessage.contains("LONGMESSAGE0=The transaction could not be loaded")) {
                              isSelfException = true;
                              throw new Exception(
                                 "Fehlermeldung des Servers: "
                                    + error.getMessage()
                                    + "\nBeim Detailabruf einer Transaktion: "
                                    + datum
                                    + "; "
                                    + brutto
                                    + "; "
                                    + art
                                    + "["
                                    + checkArt
                                    + "]; "
                                    + status
                                    + "["
                                    + checkStatus
                                    + "]"
                              );
                           }

                           Logger.warn("[WebSync:PayPal] API-Abruf wird nach Fehlerausgabe fortgesetzt...");
                        }

                        try {
                           if (detailDataMessage.indexOf("&EMAIL=") >= 0) {
                              int Von_E_Mail_AdresseStart = detailDataMessage.indexOf("&EMAIL=") + 7;
                              int Von_E_Mail_AdresseEnd = detailDataMessage.indexOf("&", Von_E_Mail_AdresseStart);
                              von_E_Mail_Adresse = StringCharUtils.shrinkString(detailDataMessage.substring(Von_E_Mail_AdresseStart, Von_E_Mail_AdresseEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (!setAnEmail) {
                              if (detailDataMessage.indexOf("RECEIVEREMAIL=") >= 0) {
                                 int an_E_Mail_AdresseStart = detailDataMessage.indexOf("RECEIVEREMAIL=") + 14;
                                 int an_E_Mail_AdresseEnd = detailDataMessage.indexOf("&", an_E_Mail_AdresseStart);
                                 an_E_Mail_Adresse = StringCharUtils.shrinkString(detailDataMessage.substring(an_E_Mail_AdresseStart, an_E_Mail_AdresseEnd))
                                    .replace("\"", "")
                                    .replace("'", "")
                                    .replace(";", ",");
                              } else if (detailDataMessage.indexOf("RECEIVERBUSINESS=") >= 0) {
                                 int an_E_Mail_AdresseStart = detailDataMessage.indexOf("RECEIVERBUSINESS=") + 17;
                                 int an_E_Mail_AdresseEnd = detailDataMessage.indexOf("&", an_E_Mail_AdresseStart);
                                 an_E_Mail_Adresse = StringCharUtils.shrinkString(detailDataMessage.substring(an_E_Mail_AdresseStart, an_E_Mail_AdresseEnd))
                                    .replace("\"", "")
                                    .replace("'", "")
                                    .replace(";", ",");
                              }
                           }

                           if (detailDataMessage.indexOf("&PAYERSTATUS=") >= 0) {
                              int status_der_GegenparteiStart = detailDataMessage.indexOf("&PAYERSTATUS=") + 13;
                              int status_der_GegenparteiEnd = detailDataMessage.indexOf("&", status_der_GegenparteiStart);
                              status_der_Gegenpartei = StringCharUtils.shrinkString(
                                    detailDataMessage.substring(status_der_GegenparteiStart, status_der_GegenparteiEnd)
                                 )
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&ADDRESSSTATUS=") >= 0) {
                              int adressstatusStart = detailDataMessage.indexOf("&ADDRESSSTATUS=") + 15;
                              int adressstatusEnd = detailDataMessage.indexOf("&", adressstatusStart);
                              adressstatus = StringCharUtils.shrinkString(detailDataMessage.substring(adressstatusStart, adressstatusEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&L_NAME0=") < 0) {
                              if (detailDataMessage.indexOf("&SUBJECT=") >= 0) {
                                 int verwendungszweckStart = detailDataMessage.indexOf("&SUBJECT=") + 9;
                                 int verwendungszweckEnd = detailDataMessage.indexOf("&", verwendungszweckStart);
                                 verwendungszweck = StringCharUtils.shrinkString(detailDataMessage.substring(verwendungszweckStart, verwendungszweckEnd));
                              }
                           } else {
                              int feldnr = 0;

                              do {
                                 int verwendungszweckStart = detailDataMessage.indexOf("&L_NAME" + feldnr);
                                 verwendungszweckStart = detailDataMessage.indexOf("=", verwendungszweckStart) + 1;
                                 int verwendungszweckEnd = detailDataMessage.indexOf("&L", verwendungszweckStart);
                                 String verwendungszweckText = StringCharUtils.shrinkString(
                                    detailDataMessage.substring(verwendungszweckStart, verwendungszweckEnd)
                                 );
                                 if (verwendungszweckText.indexOf("BASE64_") >= 0) {
                                    int endOfBase64 = verwendungszweckText.indexOf("xxxBASE64_ENDxxx");
                                    if (endOfBase64 == -1) {
                                       throw new Exception("Das Ende dieser Base64-Zeile konnte nicht ermittelt werden: " + verwendungszweckText);
                                    }

                                    byte[] Base64byte = DatatypeConverter.parseBase64Binary(new String(verwendungszweckText.substring(18, endOfBase64)));
                                    verwendungszweckText = StringCharUtils.shrinkString(new String(Base64byte, "UTF-8"));
                                 }

                                 if (feldnr == 0) {
                                    verwendungszweck = verwendungszweckText;
                                 } else {
                                    verwendungszweck = verwendungszweck + ", " + verwendungszweckText;
                                 }

                                 feldnr += 1;
                              } while (detailDataMessage.indexOf("&L_NAME" + feldnr + "=") >= 0);

                              if (verwendungszweck.indexOf("BASE64_") >= 0 && detailDataMessage.indexOf("&SUBJECT=") >= 0) {
                                 int index = detailDataMessage.indexOf("&SUBJECT=") + 9;
                                 int index2 = detailDataMessage.indexOf("&", index);
                                 verwendungszweck = StringCharUtils.shrinkString(detailDataMessage.substring(index, index2));
                              }
                           }

                           verwendungszweck = verwendungszweck.replace("Shopping Cart", "");
                           if (verwendungszweck.startsWith("\"")) {
                              verwendungszweck = verwendungszweck.replaceAll("\"", "'");
                           } else {
                              verwendungszweck = verwendungszweck.replaceAll("\"", "\\\"");
                           }

                           verwendungszweck = verwendungszweck.replace(";", ",");
                           if (detailDataMessage.indexOf("&L_NUMBER0=") >= 0) {
                              int feldnr = 0;

                              do {
                                 int artikelnummerStart = detailDataMessage.indexOf("&L_NUMBER" + feldnr);
                                 artikelnummerStart = detailDataMessage.indexOf("=", artikelnummerStart) + 1;
                                 int artikelnummerEnd = detailDataMessage.indexOf("&", artikelnummerStart);
                                 if (feldnr == 0) {
                                    artikelnummer = detailDataMessage.substring(artikelnummerStart, artikelnummerEnd)
                                       .replace("\"", "")
                                       .replace("'", "")
                                       .replace(";", ",");
                                 } else {
                                    artikelnummer = artikelnummer
                                       + " "
                                       + detailDataMessage.substring(artikelnummerStart, artikelnummerEnd).replace("\"", "").replace("'", "").replace(";", ",");
                                 }

                                 feldnr += 1;
                              } while (detailDataMessage.indexOf("&L_NUMBER" + feldnr + "=") >= 0);
                           }

                           if (detailDataMessage.indexOf("&SHIPPINGAMT=") >= 0) {
                              int betrag_fuer_VersandkostenStart = detailDataMessage.indexOf("&SHIPPINGAMT=") + 13;
                              int betrag_fuer_VersandkostenEnd = detailDataMessage.indexOf("&", betrag_fuer_VersandkostenStart);
                              betrag_fuer_Versandkosten = detailDataMessage.substring(betrag_fuer_VersandkostenStart, betrag_fuer_VersandkostenEnd)
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&INSURANCEAMOUNT=") >= 0) {
                              int versicherungsbetragStart = detailDataMessage.indexOf("&INSURANCEAMOUNT=") + 17;
                              int versicherungsbetragEnd = detailDataMessage.indexOf("&", versicherungsbetragStart);
                              versicherungsbetrag = detailDataMessage.substring(versicherungsbetragStart, versicherungsbetragEnd)
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&TAXAMT=") >= 0) {
                              int umsatzsteuerStart = detailDataMessage.indexOf("&TAXAMT=") + 8;
                              int umsatzsteuerEnd = detailDataMessage.indexOf("&", umsatzsteuerStart);
                              umsatzsteuer = detailDataMessage.substring(umsatzsteuerStart, umsatzsteuerEnd)
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&CLOSINGDATE=") >= 0) {
                              timestampStart = detailDataMessage.indexOf("CLOSINGDATE=") + 12;
                              timestampEnd = detailDataMessage.indexOf("&", timestampStart);
                              timestampText = detailDataMessage.substring(timestampStart, timestampEnd).replace("\"", "").replace("'", "").replace(";", ",");
                              datumZeit = timestampText.split("T");
                              datumTeile = datumZeit[0].split("-");
                              angebotsende = datumTeile[2] + "." + datumTeile[1] + "." + datumTeile[0];
                           }

                           if (detailDataMessage.indexOf("&INVNUM=") >= 0) {
                              int rechnungsnummerStart = detailDataMessage.indexOf("&INVNUM=") + 8;
                              int rechnungsnummerEnd = detailDataMessage.indexOf("&", rechnungsnummerStart);
                              StringCharUtils.shrinkString(rechnungsnummer = detailDataMessage.substring(rechnungsnummerStart, rechnungsnummerEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOSTREET=") >= 0) {
                              int adresseStart = detailDataMessage.indexOf("&SHIPTOSTREET=") + 14;
                              int adresseEnd = detailDataMessage.indexOf("&", adresseStart);
                              adresse = StringCharUtils.shrinkString(detailDataMessage.substring(adresseStart, adresseEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOSTREET2=") >= 0) {
                              int zusaetzliche_AngabenStart = detailDataMessage.indexOf("&SHIPTOSTREET2=") + 15;
                              int zusaetzliche_AngabenEnd = detailDataMessage.indexOf("&", zusaetzliche_AngabenStart);
                              zusaetzliche_Angaben = StringCharUtils.shrinkString(
                                    detailDataMessage.substring(zusaetzliche_AngabenStart, zusaetzliche_AngabenEnd)
                                 )
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOCITY=") >= 0) {
                              int ortStart = detailDataMessage.indexOf("&SHIPTOCITY=") + 12;
                              int ortEnd = detailDataMessage.indexOf("&", ortStart);
                              ort = StringCharUtils.shrinkString(detailDataMessage.substring(ortStart, ortEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOSTATE=") >= 0) {
                              int staat_Provinz_RegionStart = detailDataMessage.indexOf("&SHIPTOSTATE=") + 13;
                              int staat_Provinz_RegionEnd = detailDataMessage.indexOf("&", staat_Provinz_RegionStart);
                              staat_Provinz_Region = StringCharUtils.shrinkString(
                                    detailDataMessage.substring(staat_Provinz_RegionStart, staat_Provinz_RegionEnd)
                                 )
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOZIP=") >= 0) {
                              int PLZStart = detailDataMessage.indexOf("&SHIPTOZIP=") + 11;
                              int PLZEnd = detailDataMessage.indexOf("&", PLZStart);
                              plz = StringCharUtils.shrinkString(detailDataMessage.substring(PLZStart, PLZEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&SHIPTOCOUNTRYNAME=") >= 0) {
                              int landStart = detailDataMessage.indexOf("&SHIPTOCOUNTRYNAME=") + 19;
                              int landEnd = detailDataMessage.indexOf("&", landStart);
                              land = StringCharUtils.shrinkString(detailDataMessage.substring(landStart, landEnd))
                                 .replace("\"", "")
                                 .replace("'", "")
                                 .replace(";", ",");
                           }

                           if (detailDataMessage.indexOf("&NOTE=") >= 0) {
                              int notizStart = detailDataMessage.indexOf("&NOTE=") + 6;
                              int notizEnd = detailDataMessage.indexOf("&", notizStart);
                              notiz = StringCharUtils.shrinkString(detailDataMessage.substring(notizStart, notizEnd));
                           }

                           if (notiz.startsWith("\"")) {
                              notiz = notiz.replaceAll("\"", "'");
                           } else {
                              notiz = notiz.replaceAll("\"", "\\\"");
                           }

                           notiz = notiz.replace(";", ",");
                        } catch (Exception error) {
                           isSelfException = true;
                           throw new Exception(
                              "Die Transaktionsdaten konnten nicht ohne Fehler ausgelesen werden (siehe Log)\nLog-Eintrag: "
                                 + ExceptionUtils.getStackTrace(error)
                           );
                        }
                     } else {
                        Logger.debug(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "Detailabruf der Transaktion mit der Abrufnummer: '"
                              + l
                              + "' von der Art '"
                              + checkArt
                              + "' und der ID '"
                              + transaktionscode
                              + "' wurde ausgelassen!"
                        );
                     }

                     if (transData == null) {
                        throw new Exception("Der Kontoauszug konnte nicht erstellt werden! (TransData=NULL)");
                     }

                     if (!checkArt.equals("Fee Reversal") && !checkArt.equals("Authorization") && !checkStatus.equals("Canceled") && !checkArt.equals("Bill")) {
                        transData = transData
                           + datum
                           + ";"
                           + zeit
                           + ";"
                           + zeitzone
                           + ";"
                           + name
                           + ";"
                           + art
                           + ";"
                           + status
                           + ";"
                           + waehrung
                           + ";"
                           + brutto
                           + ";"
                           + gebuehr
                           + ";"
                           + netto
                           + ";"
                           + von_E_Mail_Adresse
                           + ";"
                           + an_E_Mail_Adresse
                           + ";"
                           + transaktionscode
                           + ";"
                           + status_der_Gegenpartei
                           + ";"
                           + adressstatus
                           + ";"
                           + verwendungszweck
                           + ";"
                           + artikelnummer
                           + ";"
                           + betrag_fuer_Versandkosten
                           + ";"
                           + versicherungsbetrag
                           + ";"
                           + umsatzsteuer
                           + ";"
                           + kaeufer_ID
                           + ";"
                           + angebotsende
                           + ";"
                           + rechnungsnummer
                           + ";"
                           + guthaben
                           + ";"
                           + adresse
                           + ";"
                           + zusaetzliche_Angaben
                           + ";"
                           + ort
                           + ";"
                           + staat_Provinz_Region
                           + ";"
                           + plz
                           + ";"
                           + land
                           + ";"
                           + notiz
                           + "\n";
                     }
                  }
               }
            }

            if (lastIntervall) {
               stopAPIcall = true;
            } else {
               fromDate.setTime(fromDate.getTime() + intervalMillis);
               toDate.setTime(toDate.getTime() + intervalMillis);
               if (toDate.getTime() >= DateNow.getTime()) {
                  lastIntervall = true;
                  toDate = DateNow;
               }
            }
         } while (!stopAPIcall);

         try {
            WebUtils.checkResponse(transData, apiresponse);
         } catch (Exception error) {
            isSelfException = true;
            throw new Exception("Fehlermeldung des Servers: " + error.getMessage());
         }

         Logger.trace(
            "[WebSync:PayPal] "
               + getLogMethod
               + "formated apiResponse: \n\n====================== BEGIN DATA ======================\n"
               + transData
               + "\n======================= END DATA =======================\n"
         );
         if (!transData.contains("<html") && !transData.contains("<head")) {
            String[] DataResponse = new String[]{transData, String.valueOf(amount)};
            transData = transData.replace("⚪", "");
            transData = transData.replace("⚫", "");
            transData = transData.replace("⚬", "");
            transData = transData.replace("⚭", "");
            transData = transData.replace("⚮", "");
            transData = transData.replace("⚯", "");
            transData = transData.replace("\\/", "/");
            transData = transData.replace("\\", "");
            String[][] matrixArrayData = null;
            matrixArrayData = StringCharUtils.data2matrixArray(transData.replace("\"", "\\\""), '"', ';');
            ArrayList transactionDataList = new ArrayList();
            int arrayRowCount = 0;
            double Saldo = StringCharUtils.mathRound(amount, 2);

            for (int i = matrixArrayData.length - 1; i >= 0; i--) {
               if (matrixArrayData[i] != null && !StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][0])) {
                  Logger.trace(
                     "[WebSync:PayPal] "
                        + getLogMethod
                        + "matrixArrayData: Zeile Nr. "
                        + i
                        + " wurde beachtet da diese nicht leer ist ... und wird nun auf eine Umsatzzeile geprüft ..."
                  );

                  try {
                     String[] CheckColumn = matrixArrayData[i][0].split("\\.");
                     float testnumber = Float.parseFloat(CheckColumn[0]);
                     testnumber = Float.parseFloat(CheckColumn[1]);
                     testnumber = Float.parseFloat(CheckColumn[2]);
                     Logger.trace("[WebSync:PayPal] matrixArrayData: OK - diese hat die Kriterien für eine Umsatzzeile und wird nun ausgelesen ...");
                  } catch (NumberFormatException e) {
                     continue;
                  } catch (ArrayIndexOutOfBoundsException e) {
                     Logger.trace("[WebSync:PayPal] " + getLogMethod + e.toString());
                     continue;
                  }

                  Logger.trace(
                     "[WebSync:PayPal] "
                        + getLogMethod
                        + "MatrixArrayData to Read: Zeile Nr.: "
                        + i
                        + " wird ausgelesen: "
                        + ArrayUtils.toString(matrixArrayData[i])
                  );

                  try {
                     double gebuehr = Double.parseDouble(
                        StringCharUtils.shrinkString(matrixArrayData[i][8])
                           .replaceAll(",", ".")
                           .replaceAll("&nbsp;", "")
                           .replaceAll(" ", "")
                           .replaceAll("€", "")
                           .replaceAll("&euro;", "")
                           .replaceAll("\\+", "")
                           .replaceAll("\\s+", "")
                           .trim()
                     );
                     if (gebuehr != 0.0) {
                        String GebuehrArt = "PayPal-Gebühren";
                        if (String.valueOf(gebuehr).indexOf("-") == -1) {
                           GebuehrArt = "Widerrufene Gebühr";
                        }

                        transactionDataList.add(new ArrayList());
                        String[] arraydatum = matrixArrayData[i][0].substring(0, 10).split("\\.");
                        ((ArrayList)transactionDataList.get(arrayRowCount))
                           .add(
                              SysUtils.getDate(
                                 Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10)
                              )
                           );
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.mathRound(gebuehr, 2));
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.mathRound(Saldo, 2));
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][6]);
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(GebuehrArt);
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(GebuehrArt);
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                        );
                        String Kommentar = "";
                        if (!matrixArrayData[i][6].equals("EUR")) {
                           Kommentar = "Tatsächliche Währung: " + matrixArrayData[i][6];
                        }

                        if (!StringCharUtils.isNullOrEmptyOrNothing(Kommentar)) {
                           ((ArrayList)transactionDataList.get(arrayRowCount))
                              .add(GebuehrArt + " zur Transaktion: " + matrixArrayData[i][12] + "\n\n" + Kommentar);
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(GebuehrArt + " zur Transaktion: " + matrixArrayData[i][12]);
                        }

                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                        );
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][12])) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][12]);
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        }

                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                        );
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][5])) {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][5]);
                        } else {
                           ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        }

                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                        );
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                        Logger.trace(
                           "[WebSync:PayPal] "
                              + getLogMethod
                              + "transactionDataList["
                              + arrayRowCount
                              + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                              + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                        );
                        arrayRowCount++;
                        Saldo = StringCharUtils.mathRound(Saldo - gebuehr, 2);
                     }

                     transactionDataList.add(new ArrayList());
                     String[] arraydatum = matrixArrayData[i][0].substring(0, 10).split("\\.");
                     ((ArrayList)transactionDataList.get(arrayRowCount))
                        .add(
                           SysUtils.getDate(Integer.parseInt(arraydatum[2], 10), Integer.parseInt(arraydatum[1], 10) - 1, Integer.parseInt(arraydatum[0], 10))
                        );
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][0]  hat nun folgenden Inhalt: (Datum)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(0)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(((ArrayList)transactionDataList.get(arrayRowCount)).get(0));
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][1]  hat nun folgenden Inhalt: (Valuta)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(1)
                     );
                     double Betrag = Double.parseDouble(
                        StringCharUtils.shrinkString(matrixArrayData[i][7])
                           .replaceAll(",", ".")
                           .replaceAll("&nbsp;", "")
                           .replaceAll(" ", "")
                           .replaceAll("€", "")
                           .replaceAll("&euro;", "")
                           .replaceAll("\\+", "")
                           .replaceAll("\\s+", "")
                           .trim()
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.mathRound(Betrag, 2));
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][2]  hat nun folgenden Inhalt: (Betrag)              : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(2)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.mathRound(Saldo, 2));
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][3]  hat nun folgenden Inhalt: (Saldo)               : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(3)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][6]);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][4]  hat nun folgenden Inhalt: (Währung)             : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(4)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][4]);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][5]  hat nun folgenden Inhalt: (Umsatzart)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(5)
                     );
                     String purpbuild = new String();
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][15])) {
                        purpbuild = matrixArrayData[i][15];
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][16])) {
                        purpbuild = purpbuild + " Artikelnummer " + matrixArrayData[i][16];
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(StringCharUtils.shrinkString(purpbuild.replaceAll("\\<.*?\\>", "")));
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][6]  hat nun folgenden Inhalt: (Verwendungszweck)    : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(6)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][7]  hat nun folgenden Inhalt: (IBAN)                : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(7)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][8]  hat nun folgenden Inhalt: (BIC)                 : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(8)
                     );
                     String ggktonr = "";
                     String email_von = StringCharUtils.shrinkString(matrixArrayData[i][10].toLowerCase()).replaceAll("\\s", "");
                     String email_an = StringCharUtils.shrinkString(matrixArrayData[i][11].toLowerCase()).replaceAll("\\s", "");
                     String checkmail = StringCharUtils.shrinkString(kundennummer.toLowerCase()).replaceAll("\\s", "");
                     if (ggktonr.length() > 34) {
                        ggktonr = ggktonr.substring(0, 34);
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing(email_von) && !email_von.equals(checkmail)) {
                        ggktonr = email_von;
                     }

                     if (StringCharUtils.isNullOrEmptyOrNothing(ggktonr)
                        && !StringCharUtils.isNullOrEmptyOrNothing(email_an)
                        && !email_an.equals(checkmail)
                        && !StringCharUtils.isNullOrEmptyOrNothing(email_an)) {
                        ggktonr = email_an;
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][3])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][3]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][9]  hat nun folgenden Inhalt: (Gegenkonto-Name)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(9)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(ggktonr);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][10] hat nun folgenden Inhalt: (Gegenkonto-Nummer)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(10)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][11] hat nun folgenden Inhalt: (Gegenkonto-BLZ)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(11)
                     );
                     String Kommentar = "";
                     if (!matrixArrayData[i][6].equals("EUR")) {
                        Kommentar = "Tatsächliche Währung: " + matrixArrayData[i][6];
                        if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][30])) {
                           Kommentar = Kommentar + "\nHinweis: ";
                        }
                     }

                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][30])) {
                        Kommentar = Kommentar + matrixArrayData[i][30];
                     }

                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Kommentar);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][12] hat nun folgenden Inhalt: (Kommentar)           : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(12)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][12])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][12]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][13] hat nun folgenden Inhalt: (Primanotakennzeichen): "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(13)
                     );
                     if (!StringCharUtils.isNullOrEmptyOrNothing(matrixArrayData[i][5])) {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(matrixArrayData[i][5]);
                     } else {
                        ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     }

                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][14] hat nun folgenden Inhalt: (Kundenreferenz)      : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(14)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][15] hat nun folgenden Inhalt: (EndToEnd-Referenz)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(15)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][16] hat nun folgenden Inhalt: (Mandatsreferenz)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(16)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(new String());
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][17] hat nun folgenden Inhalt: (Transaktions-ID)     : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(17)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(i + 1);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][18] hat nun folgenden Inhalt: (Zeilennummer-Auszug) : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(18)
                     );
                     ((ArrayList)transactionDataList.get(arrayRowCount)).add(Boolean.FALSE);
                     Logger.trace(
                        "[WebSync:PayPal] "
                           + getLogMethod
                           + "transactionDataList["
                           + arrayRowCount
                           + "][19] hat nun folgenden Inhalt: (vorhanden? Marker)   : "
                           + ((ArrayList)transactionDataList.get(arrayRowCount)).get(19)
                     );
                     arrayRowCount++;
                     Saldo = StringCharUtils.mathRound(Saldo - Betrag, 2);
                  } catch (Exception err) {
                     isSelfException = true;
                     throw new Exception("Exception beim Verarbeiten/Auslesen des RAW-Kontoauszugs-Array - Log-Eintrag: " + ExceptionUtils.getStackTrace(err));
                  }
               }
            }

            ArrayList sortetTransactionDataList = StatementWorker.sortBankArrayList(
               transactionDataList, false, "inclInterBalace"
            );
            ArrayList sortetBankArrayListAndData = StatementWorker.createBankArrayListHeader(
               "PayPal", responseUser, amount, amount, 0.0, fromDateSimple, toDateSimple, ""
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
            throw new Exception(error.getMessage().replace(responseUser, "*******").replace(responsePassword, "*******"));
         } else {
            throw new Exception(
               "Exception beim Abrufen der Kontoumsätze: "
                  + ExceptionUtils.getStackTrace(error).replace(responseUser, "*******").replace(responsePassword, "*******")
            );
         }
      }
   }
}
