/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync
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
      assertEquals("santander-consumer-bank--openbank", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.santanderconsumerbank.InstitutOptions.class));
      assertEquals("dkb-visa-anti-roboter-prüfung-wird-nicht-fertig", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.dkbvisa.InstitutOptions.class));
      assertEquals("advanzia-anmeldung-per-app-statt-sms", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.advanziabank.InstitutOptions.class));
      assertEquals("gebührenfreide-nur-die-letzten-monate", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.advanziabank.InstitutOptions_gebuehrenfrei.class));
      assertEquals("easybank--barclays", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.barclays.InstitutOptions_Tg.class));
      assertEquals("volkswagen-bank-es-fehlen-umsätze", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.volkswagenfinancialservices.InstitutOptions_VolkswagenBank.class));
      assertEquals("raisin-einzelne-tages--und-festgelder", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.weltsparen.InstitutOptions.class));
   }

   @Test
   void ohneEigenenAbschnittUngetesteteInstitute() {
      assertEquals("ungetestete-institute", AccountCreator.faqAnker(de.derrichter.finance.websync.institute.ingdiba.InstitutOptions.class));
      assertEquals("konten-anlegen-und-abrufen", AccountCreator.faqAnker(null));
   }
}
