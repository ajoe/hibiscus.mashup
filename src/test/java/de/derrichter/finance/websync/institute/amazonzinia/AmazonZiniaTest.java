/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die Amazon VISA (Zinia) mit erfundenen Daten. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.amazonzinia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.derrichter.finance.websync.utils.Umsatztabelle;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;
import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.jupiter.api.Test;

class AmazonZiniaTest {
   private static final LocalDate VOR_LANGEM = LocalDate.of(2024, 1, 1);
   private static final String CODE_VERLANGT = "{'otpId':'otp-1','progressId':'vorgang-1','nextChallengeType':'OTP'}";

   private record Anfrage(String pfad, Map<String, String> kopfzeilen, JSONObject inhalt) {
   }

   private final List<Anfrage> anfragen = new ArrayList<>();
   private final Deque<Verbindung.Antwort> antworten = new ArrayDeque<>();
   private final Verbindung bank = (pfad, kopfzeilen, inhalt) -> {
      anfragen.add(new Anfrage(pfad, Map.copyOf(kopfzeilen), inhalt));
      return antworten.remove();
   };

   private void antworte(int status, String inhalt) {
      antworten.add(new Verbindung.Antwort(status, new JSONObject(inhalt)));
   }

   private static String umsatz(String id, String tag, String betrag, String status) {
      return "{'id':'" + id + "','cardId':'karte-1','transactionStatusCode':'" + status + "','dateTime':'" + tag + "T10:15:00Z','transactionTypeCode':'D',"
         + "'description':'Beispielshop','merchantDetails':{'name':'Beispielshop GmbH','id':'h1'},'amounts':[{'totalAmount':" + betrag + ",'currency':'EUR'}]}";
   }

   private static String seite(String angaben, String... umsaetze) {
      return "{'elements':[" + String.join(",", umsaetze) + "],'metadata':{" + angaben + "}}";
   }

   private String meldeAn() throws Exception {
      return JsonAuth.meldeAn(bank, "erika@example.org", "1357", text -> "ab12");
   }

   @Test
   void schicktNurDieVerlangtenStellenDerPin() throws Exception {
      antworte(200, "{'positions':['1','3','4'],'nonce':'x'}");
      antworte(200, "{'accessToken':'schluessel'}");

      assertEquals("schluessel", meldeAn());

      JSONObject anmeldung = anfragen.get(1).inhalt();
      assertEquals("157", anmeldung.getString("password"));
      assertEquals("[\"1\",\"3\",\"4\"]", anmeldung.getJSONArray("passwordPosition").toString());
      assertEquals("erika@example.org", anmeldung.getString("username"));
   }

   @Test
   void bestaetigtDieAnmeldungMitDemCode() throws Exception {
      antworte(200, "{'positions':['1','2','3','4']}");
      antworte(403, CODE_VERLANGT);
      antworte(201, "{'nextChallengeType':'None'}");
      antworte(200, "{'accessToken':'schluessel'}");

      assertEquals("schluessel", meldeAn());

      assertEquals(Map.of("id", "otp-1", "value", "ab12"), anfragen.get(2).inhalt().toMap());
      assertEquals("vorgang-1", anfragen.get(3).kopfzeilen().get("progressId"));
   }

   @Test
   void erkenntEineAbgelehnteAnmeldung() {
      antworte(200, "{'positions':['1','2','3','4']}");
      antworte(400, "{}");
      String falsch = assertThrows(Exception.class, this::meldeAn).getMessage();
      assertTrue(falsch.contains(JsonAuth.ABGELEHNT), falsch);
      assertFalse(falsch.contains("erika"));

      antworte(200, "{'positions':['1','2','3','4']}");
      antworte(429, "{}");
      String gesperrt = assertThrows(Exception.class, this::meldeAn).getMessage();
      assertFalse(gesperrt.contains(JsonAuth.ABGELEHNT), gesperrt); // die PIN stimmt vielleicht
   }

   @Test
   void liestSeitenBisZumStartdatum() throws Exception {
      antworte(200, seite("'hasPendingRecords':false,'nextCursor':'s 2'", umsatz("3", "2026-12-20", "-3", "SETTLED")));
      antworte(200, seite("'hasPendingRecords':false,'nextCursor':'s3'", umsatz("2", "2026-11-20", "-2", "SETTLED")));

      assertEquals(2, new JsonPull(bank, "t", text -> "").umsaetze(LocalDate.of(2026, 12, 1)).size());
      assertTrue(anfragen.get(1).pfad().endsWith("cursor=s+2"));
      assertEquals("t", anfragen.get(1).kopfzeilen().get("accessToken"));
   }

   @Test
   void holtAeltereUmsaetzeNachDemCodeVonVorn() throws Exception {
      String neu = umsatz("2", "2026-12-20", "-2", "SETTLED");
      antworte(200, seite("'hasPendingRecords':true", neu));
      antworte(403, CODE_VERLANGT);
      antworte(201, "{'nextChallengeType':'None'}");
      antworte(200, seite("'hasPendingRecords':false"));
      antworte(200, seite("'hasPendingRecords':false,'nextCursor':'s2'", neu));
      antworte(200, seite("'hasPendingRecords':false,'nextCursor':null", umsatz("1", "2025-12-20", "-1", "SETTLED")));

      List<JSONObject> alle = new JsonPull(bank, "t", text -> "ab12").umsaetze(VOR_LANGEM);

      assertEquals(List.of("2", "1"), alle.stream().map(umsatz -> umsatz.getString("id")).toList());
      assertEquals("vorgang-1", anfragen.get(3).kopfzeilen().get("progressId"));
      assertFalse(anfragen.get(4).kopfzeilen().containsKey("progressId"));
      assertTrue(anfragen.get(4).pfad().endsWith("cursor=&includeAllRecords=true"));
   }

   @Test
   void brichtBeiAbgebrochenerCodeEingabeAb() {
      antworte(200, seite("'hasPendingRecords':true"));
      antworte(403, CODE_VERLANGT);

      String meldung = assertThrows(Exception.class, () -> new JsonPull(bank, "t", text -> null).umsaetze(VOR_LANGEM)).getMessage();
      assertTrue(meldung.contains("OperationCanceled"), meldung);
   }

   @Test
   void liefertKontostandGebuchteUndVorgemerkte() throws Exception {
      antworte(200, "{'elements':[{'id':'karte-1','last4DigitsPan':'1234','creditDetails':{'currentBalance':150.25,'cashCreditAvail':900}}]}");
      antworte(200, seite("'hasPendingRecords':false", umsatz("2", "2026-12-21", "-2", "AUTHORIZED"), umsatz("1", "2026-12-20", "-1.5", "SETTLED")));

      JsonPull.Auszug auszug = new JsonPull(bank, "t", text -> "").auszug("1234", "01.12.2026", "30.12.2026", true);

      assertEquals(-150.25, ((List<?>)auszug.zeilen().get(4)).get(1));
      List<?> letzte = (List<?>)auszug.zeilen().get(auszug.zeilen().size() - 1);
      assertEquals(-1.5, letzte.get(2));
      assertEquals("1", letzte.get(17));
      assertEquals(List.of("2"), auszug.vorgemerkte().stream().map(Umsatztabelle.Buchung::nummer).toList());
   }

   @Test
   void liestNurUmsaetzeDerKarte() throws Exception {
      JSONObject mitValuta = new JSONObject(umsatz("1", "2026-12-20", "-12.5", "SETTLED")).put("settlementDate", "2026-12-22T00:00:00Z");
      JSONObject punkte = new JSONObject(umsatz("2", "2026-12-20", "0", "SETTLED"));
      punkte.remove("transactionTypeCode");
      JSONObject andereKarte = new JSONObject(umsatz("3", "2026-12-20", "-1", "SETTLED")).put("cardId", "karte-2");

      assertEquals(
         List.of(
            new Umsatztabelle.Buchung(
               LocalDate.of(2026, 12, 20), LocalDate.of(2026, 12, 22), new BigDecimal("-12.5"), "", "Beispielshop", "", "Beispielshop GmbH", "1"
            )
         ),
         Umsatzdaten.buchungen(List.of(mitValuta, punkte, andereKarte), "karte-1", false)
      );
      List<JSONObject> unlesbar = List.of(new JSONObject(umsatz("1", "gestern", "-1", "SETTLED")));
      assertTrue(assertThrows(Exception.class, () -> Umsatzdaten.buchungen(unlesbar, "karte-1", false)).getMessage().contains("Nummer 1"));
   }

   @Test
   void findetDieKarteUeberKontonummerOderUnterkonto() throws Exception {
      assertEquals("1234", Umsatzdaten.endziffern("0000001234", ""));
      assertEquals("5678", Umsatzdaten.endziffern("0000001234", "5678"));
      assertThrows(Exception.class, () -> Umsatzdaten.endziffern(null, "1"));

      String meldung = assertThrows(Exception.class, () -> Umsatzdaten.karte(new JSONArray("[{'last4DigitsPan':'1234'}]"), "9999")).getMessage();
      assertFalse(meldung.contains("9999") || meldung.contains("1234"), meldung);
   }
}
