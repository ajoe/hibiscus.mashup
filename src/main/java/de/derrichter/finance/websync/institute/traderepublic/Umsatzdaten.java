/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Umsätze des Kontos und Aufträge des Depots aus dem Export von Trade Republic. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.traderepublic;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Umsatzdaten {
   private static final Pattern ISIN = Pattern.compile("\\b[A-Z]{2}[A-Z0-9]{9}\\d\\b");
   private static final String KAUF = "KAUF";
   private static final String VERKAUF = "VERKAUF";
   private static final Map<String, String> ARTEN = Map.ofEntries(
      Map.entry("CUSTOMER_INPAYMENT", "Einzahlung"),
      Map.entry("CUSTOMER_INBOUND", "Überweisungseingang"),
      Map.entry("CUSTOMER_OUTBOUND_REQUEST", "Überweisung"),
      Map.entry("TRANSFER_INSTANT_INBOUND", "Echtzeit-Überweisungseingang"),
      Map.entry("TRANSFER_INSTANT_OUTBOUND", "Echtzeit-Überweisung"),
      Map.entry("CARD_TRANSACTION", "Kartenzahlung"),
      Map.entry("CARD_TRANSACTION_INTERNATIONAL", "Kartenzahlung Ausland"),
      Map.entry("CARD_TRANSACTION_REFUND", "Erstattung Kartenzahlung"),
      Map.entry("CARD_ORDERING_FEE", "Kartengebühr"),
      Map.entry("DIRECT_DEBIT", "Lastschrift"),
      Map.entry("INTEREST_PAYMENT", "Zinsen"),
      Map.entry("DIVIDEND", "Dividende"),
      Map.entry("EARNINGS", "Ertrag"),
      Map.entry("BONUS", "Bonus"),
      Map.entry("BENEFITS_SAVEBACK", "Saveback"),
      Map.entry("TAX_OPTIMIZATION", "Steuerausgleich"),
      Map.entry("BUY", "Kauf"),
      Map.entry("SELL", "Verkauf")
   );

   /**
    * Ein Kauf, Verkauf, Ein- oder Ausgang von Wertpapieren.
    *
    * @param aktion so, wie hibiscus.depotviewer sie erwartet
    * @param betrag Kurswert ohne Gebühren und Steuern, beim Kauf negativ
    * @param gebuehren als Abzug positiv, ebenso die Steuern
    */
   public record Auftrag(
      String kennung, Instant zeitpunkt, String aktion, String isin, String name, BigDecimal anzahl, BigDecimal kurs, BigDecimal betrag, BigDecimal gebuehren,
      BigDecimal steuern
   ) {
   }

   private Umsatzdaten() {
   }

   /** Alles, was den Kontostand ändert, auch Käufe und Verkäufe und unbekannte neue Arten. */
   static List<Umsatztabelle.Buchung> konto(List<Exportzeile> zeilen) {
      List<Umsatztabelle.Buchung> buchungen = new ArrayList<>();
      for (Exportzeile zeile : zeilen) {
         BigDecimal betrag = zeile.wirkung().setScale(2, RoundingMode.HALF_UP);
         if (zeile.istHauptkonto() && betrag.signum() != 0) {
            String art = zeile.text("type");
            String partner = zeile.text("counterparty_name");
            buchungen.add(
               new Umsatztabelle.Buchung(
                  zeile.datum(), zeile.valuta(), betrag, ARTEN.getOrDefault(art, art), zweck(zeile), zeile.text("counterparty_iban").replace(" ", ""),
                  partner.isEmpty() ? zeile.text("name") : partner, zeile.text("transaction_id")
               )
            );
         }
      }
      return buchungen;
   }

   private static String zweck(Exportzeile zeile) {
      String beschreibung = zeile.text("payment_reference");
      if (beschreibung.isEmpty() && !zeile.text("description").contains("No SepaDescription")) {
         beschreibung = zeile.text("description");
      }
      String stueck = zeile.betrag("shares").signum() == 0 || !istAuftrag(zeile) ? "" : zahl(zeile.betrag("shares").abs()) + " Stück zu " + zahl(zeile.betrag("price")) + " EUR";
      String waehrung = zeile.text("original_currency");
      return Umsatztabelle.text(
         stueck,
         zeile.text("name"),
         istAuftrag(zeile) ? isin(zeile) : "",
         istAuftrag(zeile) ? "" : beschreibung,
         waehrung.isEmpty() || "EUR".equals(waehrung) ? "" : zahl(zeile.betrag("original_amount").abs()) + " " + waehrung,
         abzug("Gebühr", zeile.betrag("fee")),
         abzug("Steuern", zeile.betrag("tax"))
      );
   }

   private static String abzug(String name, BigDecimal betrag) {
      return betrag.signum() == 0 ? "" : name + " " + zahl(betrag.negate()) + " EUR";
   }

   private static String zahl(BigDecimal wert) {
      return wert.stripTrailingZeros().toPlainString().replace('.', ',');
   }

   private static boolean istAuftrag(Exportzeile zeile) {
      return "BUY".equals(zeile.text("type")) || "SELL".equals(zeile.text("type"));
   }

   /** Käufe und Verkäufe sowie Ein- und Ausgänge ohne Geld (z. B. Geschenke), ab dem Startdatum. Interne Umzüge des Depots (MIGRATION) zählen nicht. */
   static List<Auftrag> depot(List<Exportzeile> zeilen, LocalDate ab) {
      List<Auftrag> auftraege = new ArrayList<>();
      for (Exportzeile zeile : zeilen) {
         String aktion = aktion(zeile);
         String isin = isin(zeile);
         if (!aktion.isEmpty() && !isin.isEmpty() && zeile.istHauptkonto() && !zeile.datum().isBefore(ab)) {
            BigDecimal betrag = zeile.betrag("amount").abs();
            auftraege.add(
               new Auftrag(
                  zeile.text("transaction_id"), zeile.zeitpunkt(), aktion, isin, zeile.text("name").isEmpty() ? isin : zeile.text("name"),
                  zeile.betrag("shares").abs(), zeile.betrag("price"), KAUF.equals(aktion) ? betrag.negate() : betrag, zeile.betrag("fee").negate(),
                  zeile.betrag("tax").negate()
               )
            );
         }
      }
      return auftraege;
   }

   private static String aktion(Exportzeile zeile) {
      if (zeile.betrag("shares").signum() == 0) {
         return "";
      }
      return switch (zeile.text("type")) {
         case "BUY" -> KAUF;
         case "SELL" -> VERKAUF;
         case "FREE_RECEIPT" -> "EINLIEFERUNG";
         case "FREE_DELIVERY" -> "AUSLIEFERUNG";
         default -> "";
      };
   }

   /** Bei Kryptowerten steht in der Spalte nur das Kürzel, die ISIN der Bank steht in der Beschreibung. */
   private static String isin(Exportzeile zeile) {
      for (String feld : new String[]{"symbol", "description"}) {
         Matcher treffer = ISIN.matcher(zeile.text(feld));
         if (treffer.find()) {
            return treffer.group();
         }
      }
      return zeile.text("symbol");
   }
}
