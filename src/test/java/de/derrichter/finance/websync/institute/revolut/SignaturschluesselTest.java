/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Test der Signatur für Revolut Business. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.institute.revolut;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.Signature;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import org.junit.jupiter.api.Test;

class SignaturschluesselTest {
   /** Öffentliches Beispiel aus der Anleitung von Revolut, kein echter Zugang */
   private static final Signaturschluessel BEISPIEL = new Signaturschluessel("MC4CAQAwBQYDK2VwBCIEIJlVQCVDhqI3k4Z4DXDydAu7Mtzgu+EWRClctYhXn/MK", "");

   @Test
   void signiertWieImBeispielVonRevolut() throws Exception {
      assertEquals(
         "XVZerlAdz6IyfC5jidsDqJf4AO8g1dx5BwFMUwO4DmoJqXrj/Q5VPOk3pf4cJl9B9cGgBNAzao9bsv/O2ADuDg==",
         BEISPIEL.signiere("1783616701644", "GET", "/api/1.0/team-members", "")
      );
   }

   @Test
   void neuerSchluesselPasstZumPemText() throws Exception {
      Signaturschluessel neu = Signaturschluessel.ausText(Signaturschluessel.neu().alsText());
      String pem = neu.oeffentlichAlsPem();
      assertTrue(pem.startsWith("-----BEGIN PUBLIC KEY-----\n"));
      assertTrue(pem.endsWith("\n-----END PUBLIC KEY-----\n"));
      byte[] schluessel = Base64.getMimeDecoder().decode(pem.replaceAll("-----[A-Z ]+-----", ""));

      Signature pruefung = Signature.getInstance("Ed25519");
      pruefung.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(schluessel)));
      pruefung.update("1GET/api/1.0/transactionscount=5".getBytes(StandardCharsets.UTF_8));
      assertTrue(pruefung.verify(Base64.getDecoder().decode(neu.signiere("1", "GET", "/api/1.0/transactions", "count=5"))));
   }

   @Test
   void zeigtDenPrivatenTeilNicht() throws Exception {
      Signaturschluessel neu = Signaturschluessel.neu();
      assertFalse(neu.toString().contains(neu.privat()));
   }
}
