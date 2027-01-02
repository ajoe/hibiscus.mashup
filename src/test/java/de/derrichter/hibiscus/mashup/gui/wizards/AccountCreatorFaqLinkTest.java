/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Tests für die FAQ-Anker der Bank-Links im Anlegedialog. Nutzung, Veränderung und
 * Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.wizards;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.derrichter.finance.websync.institute.advanziabank.InstitutOptions_gebuehrenfrei;
import de.derrichter.finance.websync.institute.barclays.InstitutOptions_Tg;
import de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_VolkswagenBank;
import org.junit.jupiter.api.Test;

class AccountCreatorFaqLinkTest {
   @Test
   void ankerProBank() {
      assertEquals("paypal", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.paypal.InstitutOptions.class));
      assertEquals("postbank-kreditkarte", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.postbanktask.InstitutOptions.class));
      assertEquals("openbank-santander-consumer-bank", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions.class));
      assertEquals("dkb-visa-anti-roboter-prüfung-wird-nicht-fertig", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.dkbvisa.InstitutOptions.class));
      assertEquals("advanzia-anmeldung-per-app-statt-sms", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.advanziabank.InstitutOptions.class));
      assertEquals("gebührenfreide-nur-die-letzten-monate", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.advanziabank.InstitutOptions_gebuehrenfrei.class));
      assertEquals("easybank--barclays", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.barclays.InstitutOptions_Tg.class));
      assertEquals("volkswagen-bank-es-fehlen-umsätze", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_VolkswagenBank.class));
      assertEquals("raisin-einzelne-tages--und-festgelder", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.weltsparen.InstitutOptions.class));
      assertEquals("amazon-visa-zinia", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.amazonzinia.InstitutOptions.class));
      assertEquals("dws-altersvorsorge", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.dwsaltersvorsorge.InstitutOptions.class));
      assertEquals("ikea-family-visa", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.ikeafamilyvisa.InstitutOptions.class));
      assertEquals("revolut-business", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.revolut.InstitutOptions.class));
      assertEquals("trade-republic-konto-und-depot", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.traderepublic.InstitutOptions.class));
   }

   @Test
   void ohneEigenenAbschnittUngetesteteInstitute() {
      assertEquals("ungetestete-institute", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.ingdiba.InstitutOptions.class));
      assertEquals("konten-anlegen-und-abrufen", AccountCreator.faqAnker(null));
   }
}
