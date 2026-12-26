/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
 *
 * Neu im Fork: Tests für den Abruf der Advanzia-Kreditkarten aus Umsatz-Schnittstelle und PDF-Rechnungen (erfundene
 * Daten). Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.advanziabank;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.institute.advanziabank.NeuesPortal.Umsatz;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class KartenUmsaetzeTest {
   private static final String PROFIL = "{\"customerProfile\":{\"accounts\":[{\"accountId\":\"k1\"}]}}";
   private static final String KONTO = "/api/accounts/k1";
   private static final LocalDate HEUTE = LocalDate.of(2027, 1, 10);

   private final Map<String, String> antworten = new HashMap<>();
   private final List<String> abgerufen = new ArrayList<>();
   private final List<String> meldungen = new ArrayList<>();

   private final KartenUmsaetze.Quelle quelle = new KartenUmsaetze.Quelle() {
      @Override
      public String json(String pfad) throws Exception {
         return antwort(pfad);
      }

      @Override
      public String pdfText(String pfad) throws Exception {
         return antwort(pfad);
      }

      private String antwort(String pfad) throws Exception {
         abgerufen.add(pfad);
         String antwort = antworten.get(pfad);
         if (antwort == null) {
            throw new KartenUmsaetze.Abruffehler("HTTP 404 für " + pfad);
         }
         return antwort;
      }
   };

   private static String umsatz(String datum, double betrag, String haendler, String status, String fremd) {
      return "{\"amount\":" + betrag + ",\"currency\":\"EUR\",\"transactionDate\":\"" + datum + "T00:00:00\",\"status\":\"" + status
         + "\",\"merchantName\":\"" + haendler + "\",\"foreignAmount\":" + fremd + ",\"uniqueReference\":\"" + datum + "_" + betrag + "\"}";
   }

   private static String monate(String umsaetze, int... jahrUndMonatAbNull) {
      StringBuilder liste = new StringBuilder();
      for (int i = 0; i < jahrUndMonatAbNull.length; i += 2) {
         liste.append(i == 0 ? "" : ",").append("{\"year\":").append(jahrUndMonatAbNull[i]).append(",\"monthStartingAtZero\":").append(jahrUndMonatAbNull[i + 1]).append('}');
      }
      return "{\"transactions\":[" + umsaetze + "],\"months\":[" + liste + "]}";
   }

   private static String rechnungen(String... idJahrMonat) {
      StringBuilder liste = new StringBuilder();
      for (int i = 0; i < idJahrMonat.length; i += 3) {
         liste.append(i == 0 ? "" : ",").append("{\"statementId\":\"").append(idJahrMonat[i]).append("\",\"forYear\":").append(idJahrMonat[i + 1])
            .append(",\"forMonth\":").append(idJahrMonat[i + 2]).append(",\"type\":\"normal\"}");
      }
      return "[" + liste + "]";
   }

   private static String pdf(String rechnungVom, String... zeilen) {
      return "Rechnung vom " + rechnungVom + "\nDatum;Beschreibung;Ort;Betrag EUR\n" + String.join("\n", zeilen) + "\nKreditlimit;Verfügbar\n";
   }

   private List<Umsatz> lies(LocalDate von) throws Exception {
      return KartenUmsaetze.lies(quelle, von, HEUTE, meldungen::add);
   }

   private void profilUnd(String rechnungsliste) {
      antworten.put("/api/customers/profile/v2/", PROFIL);
      antworten.put(KONTO + "/statements", rechnungsliste);
   }

   @Test
   void schnittstelleHatVorrangVorDerRechnung() throws Exception {
      profilUnd(rechnungen("r12", "2026", "12"));
      antworten.put(KONTO + "/statements/r12/download", pdf("03.01.2027", "14.12.2026;ZAHLUNG PER LASTSCHRIFT;-50,00"));
      antworten.put(KONTO + "/transactions/2027/0", monate(String.join(",",
         umsatz("2027-01-05", -3.0, "Baeckerei", "APPROVED", "null"),
         umsatz("2026-12-14", 50.0, "Zahlung per Lastschrift", "APPROVED", "null"),
         umsatz("2026-12-05", -1.98, "CLOUD", "APPROVED", "{\"amount\":-2.17,\"currency\":\"USD\",\"conversionRate\":1.095959596}")
      ), 2027, 0, 2026, 11));

      List<Umsatz> umsaetze = lies(LocalDate.of(2026, 12, 1));

      assertEquals(
         List.of(
            new Umsatz(LocalDate.of(2027, 1, 5), -3.0, "Baeckerei", ""),
            new Umsatz(LocalDate.of(2026, 12, 14), 50.0, "Zahlung per Lastschrift", ""),
            new Umsatz(LocalDate.of(2026, 12, 5), -1.98, "CLOUD", "Betrag Fremdwährung: -2,17 USD\nWechselkurs: 1,0960")
         ),
         umsaetze
      );
      assertEquals(List.of("/api/customers/profile/v2/", KONTO + "/statements", KONTO + "/transactions/2027/0"), abgerufen,
         "der Dezember kam schon mit dem Januar, keine PDF");
      assertEquals(List.of(), meldungen);
   }

   @Test
   void leererOderFehlenderFruehererMonatKommtAusDenRechnungen() throws Exception {
      profilUnd(rechnungen("r12", "2026", "12", "r11", "2026", "11", "r10", "2026", "10", "r09", "2026", "9"));
      // Abrechnung 04.11. bis 03.12.: enthält auch Umsätze vom 1. bis 3. Dezember
      antworten.put(KONTO + "/statements/r11/download", pdf("03.12.2026",
         "20.11.2026;MARKT;MUSTERSTADT;5,00", "02.12.2026;CLOUD - USD 1,02 (KURS 1,0851);LUXEMBOURG;0,94"));
      // Abrechnung 04.12. bis 03.01.: ein im November gekaufter, erst im Dezember gebuchter Umsatz
      antworten.put(KONTO + "/statements/r12/download", pdf("03.01.2027",
         "29.11.2026;SPAET GEBUCHT;MUSTERSTADT;2,00", "20.12.2026;NUR IN DER RECHNUNG;MUSTERSTADT;9,00"));
      antworten.put(KONTO + "/statements/r10/download", pdf("03.11.2026", "15.10.2026;OKTOBER;MUSTERSTADT;1,00"));
      antworten.put(KONTO + "/transactions/2027/0", monate(umsatz("2027-01-05", -3.0, "Baeckerei", "APPROVED", "null"), 2027, 0, 2026, 11));
      antworten.put(KONTO + "/transactions/2026/10", monate("", 2026, 10));

      List<Umsatz> umsaetze = lies(LocalDate.of(2026, 10, 1));

      assertEquals(
         List.of(
            new Umsatz(LocalDate.of(2027, 1, 5), -3.0, "Baeckerei", ""),
            new Umsatz(LocalDate.of(2026, 10, 15), -1.0, "OKTOBER", "Ort: MUSTERSTADT"),
            new Umsatz(LocalDate.of(2026, 11, 20), -5.0, "MARKT", "Ort: MUSTERSTADT"),
            new Umsatz(LocalDate.of(2026, 12, 2), -0.94, "CLOUD", "Betrag Fremdwährung: -1,02 USD\nWechselkurs: 1,0851\nOrt: LUXEMBOURG"),
            new Umsatz(LocalDate.of(2026, 11, 29), -2.0, "SPAET GEBUCHT", "Ort: MUSTERSTADT"),
            new Umsatz(LocalDate.of(2026, 12, 20), -9.0, "NUR IN DER RECHNUNG", "Ort: MUSTERSTADT")
         ),
         umsaetze,
         "Dezember leer (mit dem Januar geliefert), November leer, Oktober mit Fehler: alles aus den Rechnungen"
      );
      assertTrue(abgerufen.contains(KONTO + "/transactions/2026/9"), "nach einem Fehler geht es weiter zurück");
      assertTrue(abgerufen.stream().noneMatch(pfad -> pfad.contains("/statements/r09/")), "die Rechnung vom September wird nicht gebraucht");
   }

   @Test
   void laufenderMonatLeerIstKeinFehlerUndNimmtKeineRechnung() throws Exception {
      profilUnd(rechnungen("r01", "2027", "1"));
      antworten.put(KONTO + "/statements/r01/download", pdf("03.02.2027", "05.01.2027;MARKT;MUSTERSTADT;5,00"));
      antworten.put(KONTO + "/transactions/2027/0", monate("", 2027, 0));

      assertEquals(List.of(), lies(LocalDate.of(2027, 1, 1)));
      assertTrue(abgerufen.stream().noneMatch(pfad -> pfad.contains("/statements/")), abgerufen.toString());
      assertEquals(List.of(), meldungen);
   }

   @Test
   void nurAbgelehnteUmsaetzeSindKeinLeererMonat() throws Exception {
      profilUnd(rechnungen("r12", "2026", "12"));
      antworten.put(KONTO + "/statements/r12/download", pdf("03.01.2027", "20.12.2026;MARKT;MUSTERSTADT;5,00"));
      antworten.put(KONTO + "/transactions/2027/0", monate("", 2027, 0));
      antworten.put(KONTO + "/transactions/2026/11", monate(umsatz("2026-12-20", -5.0, "Markt", "DECLINED", "null"), 2026, 11));

      assertEquals(List.of(), lies(LocalDate.of(2026, 12, 1)));
      assertEquals(List.of("1 Umsätze mit Status 'DECLINED' werden nicht übernommen"), meldungen);
      assertTrue(abgerufen.stream().noneMatch(pfad -> pfad.contains("/statements/r12/")), abgerufen.toString());
   }

   @Test
   void portalMitFremdwaehrungUndStatus() throws Exception {
      profilUnd("[]");
      antworten.put(KONTO + "/transactions/2027/0", monate(String.join(",",
         umsatz("2027-01-05", -37.3, "BEISPIEL *SHOP", "APPROVED", "{\"amount\":-40.11,\"currency\":\"USD\",\"conversionRate\":1.075335121}"),
         umsatz("2027-01-06", -7.69, "REISE", "APPROVED", "{\"amount\":-1235,\"currency\":\"JPY\",\"conversionRate\":160.5}"),
         umsatz("2027-01-07", -9.0, "Abgelehnt", "DECLINED", "null"),
         umsatz("2027-01-08", -1.0, "Offen", "PENDING", "null"),
         umsatz("2027-01-09", -2.0, "Offen2", "PENDING", "null")
      ), 2027, 0));
      antworten.put(KONTO + "/transactions/2026/11", monate(umsatz("2026-12-20", -1.0, "Testshop", "APPROVED", "null"), 2026, 11));

      List<Umsatz> umsaetze = lies(LocalDate.of(2026, 12, 15));

      assertEquals(
         List.of(
            new Umsatz(LocalDate.of(2027, 1, 5), -37.3, "BEISPIEL *SHOP", "Betrag Fremdwährung: -40,11 USD\nWechselkurs: 1,0753"),
            new Umsatz(LocalDate.of(2027, 1, 6), -7.69, "REISE", "Betrag Fremdwährung: -1.235 JPY\nWechselkurs: 160,5000"),
            new Umsatz(LocalDate.of(2026, 12, 20), -1.0, "Testshop", "")
         ),
         umsaetze
      );
      assertEquals(List.of("1 Umsätze mit Status 'DECLINED' werden nicht übernommen", "2 Umsätze mit Status 'PENDING' werden nicht übernommen"), meldungen);
   }

   @Test
   void meldetWennWederSchnittstelleNochRechnungenWeitGenugZurueckreichen() throws Exception {
      profilUnd(rechnungen("r12", "2026", "12"));
      antworten.put(KONTO + "/statements/r12/download", pdf("03.01.2027", "20.12.2026;MARKT;MUSTERSTADT;5,00"));
      antworten.put(KONTO + "/transactions/2027/0", monate(umsatz("2027-01-05", -3.0, "Baeckerei", "APPROVED", "null"), 2027, 0));

      assertEquals(2, lies(LocalDate.of(2026, 10, 1)).size());
      assertEquals(List.of("Die Bank zeigt Umsätze und Rechnungen erst ab Dezember 2026 an. Ältere werden nicht abgerufen"), meldungen);
   }

   @Test
   void fehlerImLaufendenMonatOderMehrereKontenBrechenAb() {
      profilUnd("[]");
      assertThrows(Exception.class, () -> lies(LocalDate.of(2026, 12, 1)));

      antworten.put("/api/customers/profile/v2/", "{\"customerProfile\":{\"accounts\":[{\"accountId\":\"k1\"},{\"accountId\":\"k2\"}]}}");
      Exception fehler = assertThrows(Exception.class, () -> lies(LocalDate.of(2026, 12, 1)));
      assertTrue(fehler.getMessage().contains("mehrere"), fehler.getMessage());
   }
}
