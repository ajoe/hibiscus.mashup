/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Kontostand und Umsätze aus den Antworten der BBVA. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.bbva;

import de.derrichter.finance.websync.utils.EntwicklerHinweis;
import de.derrichter.finance.websync.utils.NummernPruefung;
import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/**
 * Für die Umsätze gibt es zwei Formate; welches die Seite benutzt, schaltet die Bank um ({@code horizonMovements}): bisher
 * {@code accountTransactions}, neu {@code data}.
 */
final class Umsatzdaten {
   /** Kürzere Nummern passen zu leicht auf ein fremdes Konto. */
   private static final int MIN_ZIFFERN = 7;

   /** @param saldo Kontostand nach dem Umsatz oder {@code null} */
   record Umsatz(Umsatztabelle.Buchung buchung, BigDecimal saldo) {
   }

   private Umsatzdaten() {
   }

   static List<JSONObject> konten(JSONObject uebersicht) {
      JSONObject daten = uebersicht == null ? null : uebersicht.optJSONObject("data");
      return daten == null ? List.of() : objekte(daten.optJSONArray("contracts"));
   }

   /** @return das Konto mit dieser IBAN oder Kontonummer (Teil der IBAN) */
   static JSONObject konto(List<JSONObject> konten, String iban, String kontonummer) throws Exception {
      String gesuchteIban = ohneLeerzeichen(iban);
      String gesuchteNummer = ohneLeerzeichen(kontonummer).replaceFirst("^0+", "");
      for (JSONObject konto : konten) {
         for (JSONObject format : objekte(konto.optJSONArray("formats"))) {
            String nummer = ohneLeerzeichen(format.optString("number"));
            boolean istIban = NummernPruefung.istGueltigeIban(nummer);
            if (istIban && (nummer.equalsIgnoreCase(gesuchteIban) || gesuchteIban.isEmpty() && gesuchteNummer.length() >= MIN_ZIFFERN && nummer.endsWith(gesuchteNummer))) {
               return konto;
            }
         }
      }
      throw new Exception("Ein Konto mit dieser IBAN oder Kontonummer gibt es im Zugang der BBVA nicht. Bitte prüfen Sie beides in den Kontodaten in Hibiscus.");
   }

   /** @param art {@code currentBalance} oder {@code availableBalance} */
   static BigDecimal betrag(JSONObject konto, String art) throws Exception {
      return objekte(konto.optJSONObject("detail", new JSONObject()).optJSONArray("specificAmounts")).stream()
         .filter(betraege -> art.equals(betraege.optString("id")))
         .flatMap(betraege -> objekte(betraege.optJSONArray("amounts")).stream())
         .filter(betrag -> "EUR".equals(betrag.optString("currency", "EUR")))
         .map(betrag -> betrag.optBigDecimal("amount", null))
         .filter(Objects::nonNull).findFirst()
         .orElseThrow(() -> new Exception("Der Kontostand der BBVA ist nicht lesbar (" + art + "). " + EntwicklerHinweis.TEXT));
   }

   static boolean gehtWeiter(JSONObject antwort) {
      JSONObject blaettern = antwort.optJSONObject("pagination", new JSONObject());
      return !text(blaettern, "nextPage").isEmpty() || !text(blaettern.optJSONObject("links", new JSONObject()), "next").isEmpty();
   }

   /** @return alle Umsätze in der Reihenfolge der Bank */
   static List<Umsatz> umsaetze(List<JSONObject> antworten) throws Exception {
      List<Umsatz> umsaetze = new ArrayList<>();
      for (JSONObject antwort : antworten) {
         boolean neu = antwort.has("data");
         if (!neu && !antwort.isEmpty() && !antwort.has("accountTransactions") && !antwort.has("pagination")) {
            throw new Exception("Die Umsätze der BBVA haben ein unbekanntes Format. " + EntwicklerHinweis.TEXT);
         }
         for (JSONObject umsatz : objekte(antwort.optJSONArray(neu ? "data" : "accountTransactions"))) {
            try {
               umsaetze.add(neu ? neuesFormat(umsatz) : bisherigesFormat(umsatz));
            } catch (JSONException | DateTimeException unlesbar) {
               throw new Exception("Ein Umsatz der BBVA ist nicht lesbar (Nummer " + (umsaetze.size() + 1) + "). " + EntwicklerHinweis.TEXT, unlesbar);
            }
         }
      }
      return umsaetze;
   }

   private static Umsatz neuesFormat(JSONObject umsatz) {
      JSONObject betrag = mitKennung(umsatz.getJSONArray("operationAmounts"), "CONTRACT_AMOUNT");
      JSONObject zusatz = unter(umsatz, "additionalInformation");
      JSONObject einzelheiten = unter(umsatz, "detail");
      BigDecimal wert = euro(betrag.getBigDecimal("amount"), betrag.optString("currency", "EUR"));
      JSONObject gegenseite = unter(einzelheiten, wert.signum() < 0 ? "receiver" : "sender");
      JSONObject saldo = zusatz.isNull("balances") ? new JSONObject() : mitKennung(zusatz.getJSONArray("balances"), "ACCOUNTING_BALANCE");
      return new Umsatz(
         buchung(
            umsatz, "operationDate", wert, text(unter(unter(umsatz, "transactionType"), "internalCode"), "name"),
            Umsatztabelle.text(
               text(umsatz, "extendedConcept"), text(umsatz, "conceptDetail"), text(umsatz, "concept"), text(einzelheiten, "transferDescription"),
               text(zusatz, "additionalData")
            ),
            text(unter(gegenseite, "contract"), "number"), erster(text(gegenseite, "fullName"), text(gegenseite, "alias"), text(unter(einzelheiten, "store"), "name"))
         ), saldo.optBigDecimal("amount", null)
      );
   }

   private static Umsatz bisherigesFormat(JSONObject umsatz) {
      JSONObject betrag = umsatz.getJSONObject("amount");
      JSONObject waehrung = unter(betrag, "currency");
      BigDecimal wert = euro(betrag.getBigDecimal("amount"), erster(text(waehrung, "id"), text(waehrung, "code"), "EUR"));
      JSONObject ueberweisung = unter(umsatz, "wireTransactionDetail");
      JSONObject gegenseite = unter(ueberweisung, wert.signum() < 0 ? "receiver" : "sender");
      return new Umsatz(
         buchung(
            umsatz, "transactionDate", wert, text(unter(umsatz, "concept"), "name"),
            Umsatztabelle.text(
               text(umsatz, "humanConceptName"), text(umsatz, "humanExtendedConceptName"), text(ueberweisung, "description"), text(umsatz, "extendedName"),
               text(umsatz, "name")
            ),
            text(unter(unter(gegenseite, "account"), "formats"), "iban"), text(unter(gegenseite, "person"), "name")
         ), unter(unter(umsatz, "balance"), "accountingBalance").optBigDecimal("amount", null)
      );
   }

   private static Umsatztabelle.Buchung buchung(
      JSONObject umsatz, String datumsfeld, BigDecimal betrag, String art, String zweck, String gegenkonto, String name
   ) {
      LocalDate gebucht = Umsatztabelle.tag(umsatz.getString(datumsfeld));
      String iban = ohneLeerzeichen(gegenkonto);
      return new Umsatztabelle.Buchung(
         gebucht, umsatz.isNull("valueDate") ? gebucht : Umsatztabelle.tag(umsatz.getString("valueDate")), betrag, art, zweck.isEmpty() ? art : zweck,
         NummernPruefung.istGueltigeIban(iban) ? iban : "", Umsatztabelle.text(name), text(umsatz, "id")
      );
   }

   /**
    * Die Vorzeichen der Beträge sind nur aus den Skripten der Seite erschlossen. Der Kontostand nach jedem Umsatz zeigt, ob sie stimmen.
    *
    * @return Anzahl der Umsätze, deren Betrag nicht zu den Kontoständen davor und danach passt
    */
   static long unstimmige(List<Umsatz> umsaetze) {
      return IntStream.range(0, umsaetze.size() - 1)
         .filter(i -> umsaetze.get(i).saldo() != null && umsaetze.get(i + 1).saldo() != null)
         .filter(i -> umsaetze.get(i).saldo().subtract(umsaetze.get(i + 1).saldo()).compareTo(umsaetze.get(i).buchung().betrag()) != 0)
         .count();
   }

   private static BigDecimal euro(BigDecimal betrag, String waehrung) {
      if (!"EUR".equals(waehrung)) {
         throw new JSONException("Betrag nicht in Euro");
      }
      return betrag;
   }

   private static JSONObject mitKennung(JSONArray liste, String kennung) {
      return objekte(liste).stream().filter(eintrag -> kennung.equals(eintrag.optString("id"))).findFirst().orElseGet(JSONObject::new);
   }

   private static JSONObject unter(JSONObject eltern, String feld) {
      return eltern.optJSONObject(feld, new JSONObject());
   }

   private static List<JSONObject> objekte(JSONArray liste) {
      return liste == null ? List.of() : IntStream.range(0, liste.length()).mapToObj(liste::getJSONObject).toList();
   }

   private static String erster(String... texte) {
      return Stream.of(texte).filter(text -> !text.isBlank()).findFirst().orElse("");
   }

   private static String text(JSONObject umsatz, String feld) {
      return umsatz.isNull(feld) ? "" : umsatz.optString(feld);
   }

   static String ohneLeerzeichen(String text) {
      return text == null ? "" : text.replaceAll("\\s", "");
   }
}
