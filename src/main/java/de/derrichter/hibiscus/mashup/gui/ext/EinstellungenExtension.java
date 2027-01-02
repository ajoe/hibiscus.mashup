/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Reiter "Mashup" in Jameicas Einstellungen (Datei -> Einstellungen) mit dem Schalter,
 * den Browser beim Abruf sichtbar zu starten (Issue #6), und mit dem Schalter für den eigenen
 * .xlsx-Leser (XlsxTextLeser). Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.hibiscus.mashup.gui.ext;

import de.derrichter.finance.websync.connector.BrowserFactory;
import de.derrichter.finance.websync.institute.advanziabank.WebUtils;
import de.derrichter.hibiscus.mashup.gui.dialogs.FehlerFenster;
import de.willuhn.jameica.gui.extension.Extendable;
import de.willuhn.jameica.gui.extension.Extension;
import de.willuhn.jameica.gui.input.CheckboxInput;
import de.willuhn.jameica.gui.input.SelectInput;
import de.willuhn.jameica.gui.internal.views.Settings;
import de.willuhn.jameica.gui.util.TabGroup;
import de.willuhn.jameica.messaging.Message;
import de.willuhn.jameica.messaging.MessageConsumer;
import de.willuhn.jameica.messaging.SettingsChangedMessage;
import de.willuhn.jameica.messaging.SettingsRestoredMessage;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;

/**
 * Ergänzt Jameicas Einstellungen um den Reiter "Mashup".
 *
 * <p>Gespeichert wird mit dem Knopf "Speichern" der Einstellungen: Jameica verschickt dann synchron eine
 * {@link SettingsChangedMessage}, "Zurücksetzen" eine {@link SettingsRestoredMessage}. Registriert in
 * {@code plugin.xml} unter {@code <extensions>}.
 */
public class EinstellungenExtension implements Extension {
   private static final String LOG_PREFIX = "[Mashup:Einstellungen] ";

   @Override
   public void extend(Extendable extendable) {
      if (!(extendable instanceof Settings)) {
         return;
      }

      try {
         TabGroup tab = new TabGroup(((Settings)extendable).getTabFolder(), "Mashup");
         tab.addHeadline("Browser beim Abruf");

         CheckboxInput visible = new CheckboxInput(BrowserFactory.isVisible());
         tab.addCheckbox(visible, "Browser sichtbar starten (zur Fehlersuche)");
         tab.addText(
            "Gilt für alle Konten. Statt unsichtbar im Hintergrund öffnet sich beim Abruf ein Browserfenster. "
               + "So lässt sich sehen, woran ein Abruf scheitert, und bei Bedarf eingreifen, etwa bei einer "
               + "Anti-Roboter-Prüfung oder einer unbekannten Zwischenseite der Bank. Das Fenster schließt sich "
               + "nach dem Abruf wieder.",
            true
         );

         // Fork 1.0.19: Fenster nach einem Fehler
         CheckboxInput fehlerFenster = new CheckboxInput(FehlerFenster.istAktiv());
         tab.addCheckbox(fehlerFenster, "Nach einem fehlgeschlagenen Abruf ein Fenster mit „Problem melden…“ zeigen");

         // Fork 1.0.20: Zwei-Faktor-Authentifizierung der neuen Advanzia-Anmeldeseite
         tab.addHeadline("Advanzia-Anmeldung");
         SelectInput loginMethode = new SelectInput(WebUtils.LoginMethode.values(), WebUtils.getLoginMethode());
         loginMethode.setName("Zwei-Faktor-Authentifizierung");
         tab.addInput(loginMethode);
         tab.addText(
            "Gilt für alle Advanzia-Konten (Kreditkarte, Tagesgeld, free, gebührenfrei). „Authentifizierung über App“ "
               + "wird nur verwendet, wenn die Bank diese Option auf der Anmeldeseite anbietet, also die Smartphone-App "
               + "aktiviert ist; sonst bleibt es beim SMS-Versand. Beim Abruf wird der dreistellige Abgleichcode der "
               + "App angezeigt und die Freigabe in der App abgewartet.",
            true
         );

         MessageConsumer consumer = new SpeichernConsumer(visible, fehlerFenster, loginMethode);
         Application.getMessagingFactory().registerMessageConsumer(consumer);
         tab.getComposite().addDisposeListener(e -> Application.getMessagingFactory().unRegisterMessageConsumer(consumer));
      } catch (Exception e) {
         Logger.error(LOG_PREFIX + "Reiter Mashup konnte nicht angezeigt werden", e);
      }
   }

   /** Übernimmt die Werte des Reiters, wenn die Einstellungen gespeichert oder zurückgesetzt werden. */
   private static final class SpeichernConsumer implements MessageConsumer {
      private final CheckboxInput visible;
      private final CheckboxInput fehlerFenster;
      private final SelectInput loginMethode;

      private SpeichernConsumer(CheckboxInput visible, CheckboxInput fehlerFenster, SelectInput loginMethode) {
         this.fehlerFenster = fehlerFenster;
         this.visible = visible;
         this.loginMethode = loginMethode;
      }

      @Override
      public Class[] getExpectedMessageTypes() {
         return new Class[]{SettingsChangedMessage.class, SettingsRestoredMessage.class};
      }

      @Override
      public void handleMessage(Message message) throws Exception {
         if (message instanceof SettingsRestoredMessage) {
            this.visible.setValue(Boolean.FALSE);
            this.fehlerFenster.setValue(Boolean.TRUE);
            this.loginMethode.setValue(WebUtils.LoginMethode.SMS);
         }

         FehlerFenster.setAktiv(Boolean.TRUE.equals(this.fehlerFenster.getValue()));

         Object gewaehlteMethode = this.loginMethode.getValue();
         WebUtils.LoginMethode loginMethode = gewaehlteMethode instanceof WebUtils.LoginMethode
            ? (WebUtils.LoginMethode) gewaehlteMethode
            : WebUtils.LoginMethode.SMS;
         WebUtils.setLoginMethode(loginMethode);
         Logger.info(LOG_PREFIX + "Advanzia-Anmeldung: " + loginMethode);

         boolean browserSichtbar = Boolean.TRUE.equals(this.visible.getValue());
         BrowserFactory.setVisible(browserSichtbar);
         Logger.info(LOG_PREFIX + "Browser sichtbar starten: " + browserSichtbar);
      }

      @Override
      public boolean autoRegister() {
         return false;
      }
   }
}
