/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Fragt nach der IBAN-Prüfung im Konto-Assistenten, welche Kontoart angelegt werden soll. Nutzung,
 * Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.dialogs;

import de.derrichter.finance.websync.utils.StringCharUtils;
import de.derrichter.hibiscus.mashup.MashupSettings;
import org.eclipse.swt.widgets.Composite;

/** Führt ein Institut zwei Kontoarten unter einer BLZ, verrät die IBAN nicht, welche gemeint ist. */
public final class KontoartDialog extends AbstractDialog<Integer> {
   /** Nummern der Kontoarten wie bei den Knöpfen der Bankliste ({@code AccountCreator.setAccountArtIdent}). */
   public static final int ERSTE = 1;
   public static final int ZWEITE = 3;
   public static final int ABGEBROCHEN = 0;
   private static final int BREITE = 460;

   private final String bank;
   private final String erste;
   private final String zweite;
   private int auswahl = ABGEBROCHEN;

   private KontoartDialog(String bank, String erste, String zweite) {
      super(POSITION_CENTER);
      this.setTitle(MashupSettings.i18n().tr("kontoart.titel")); // Fork 1.0.28: Plugin-i18n
      this.bank = bank;
      this.erste = erste;
      this.zweite = zweite;
   }

   /** Fragt nur, wenn es zwei Kontoarten gibt, sonst ist es immer die erste. */
   public static int frage(String bank, String erste, String zweite) throws Exception {
      return hatZwei(erste, zweite) ? new KontoartDialog(bank, erste, zweite).open() : ERSTE;
   }

   static boolean hatZwei(String erste, String zweite) {
      return !StringCharUtils.isNullOrEmptyOrNothing(erste) && !StringCharUtils.isNullOrEmptyOrNothing(zweite);
   }

   static String text(String bank, String erste, String zweite) {
      return "Bei „" + bank + "“ gibt es zwei Kontoarten. Welche möchten Sie anlegen?\n\n"
         + "Die IBAN wird nur bei „" + erste + "“ übernommen. Bei „" + zweite + "“ tragen Sie die Kontonummer im nächsten Fenster selbst ein.";
   }

   @Override
   protected void paint(Composite eltern) {
      Fenster.text(eltern, text(this.bank, this.erste, this.zweite), BREITE);
      Composite knoepfe = Fenster.knopfzeile(eltern);
      Fenster.knopf(knoepfe, MashupSettings.i18n().tr("kontoart.abbrechen"), this::close);
      Fenster.knopf(knoepfe, this.zweite, () -> waehle(ZWEITE));
      this.getShell().setDefaultButton(Fenster.knopf(knoepfe, this.erste, () -> waehle(ERSTE))); // Fork 1.0.28: Standard-Button
      this.getShell().getDefaultButton().setFocus();
   }

   private void waehle(int kontoart) {
      this.auswahl = kontoart;
      this.close();
   }

   @Override
   protected Integer getData() {
      return this.auswahl;
   }
}
