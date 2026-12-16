/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: hibiscus.mashup-finance.websync (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 *
 * Bestandteil Hibiscus Mashup. Quelltext aus dem Bytecode des Original-Plugins rekonstruiert (Vineflower 1.12.0) und für den
 * gemeinsamen Build angepasst. Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht
 * kommerziell, Urheberschaft siehe oben (Freigabe des Autors vom 04.12.2026, ergänzend zu CC BY-NC-ND 4.0).
 * Die Nennung begründet keine Beteiligung, Unterstützung oder Empfehlung durch den Originalautor.
 */
// Fork 1.0.9: Unbenutzte Klasse – wird im Fork nirgends aufgerufen. Der DB-Update läuft über
// UpdateProvider; die Klasse ist vermutlich überflüssig und kann entfernt werden.
package de.derrichter.hibiscus.mashup.server;

import de.derrichter.hibiscus.mashup.rmi.DBSupport;
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.willuhn.jameica.system.Application;
import de.willuhn.logging.Logger;
import de.willuhn.sql.ScriptExecutor;
import de.willuhn.sql.version.Update;
import de.willuhn.sql.version.UpdateProvider;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.io.StringReader;
import java.util.List;

public abstract class AbstractUpdate implements Update {
   @Override
   public void execute(UpdateProvider provider) throws ApplicationException {
      Logger.debug("function: execute(UpdateProvider provider) in class: AbstractUpdate");
      MashupDBUpdateProvider myProvider = (MashupDBUpdateProvider)provider;
      I18N i18n = myProvider.getResources().getI18N();

      try {
         String driver = MashupDBService.SETTINGS.getString("database.driver", DBSupportH2Impl.class.getName());
         Class<? extends DBSupport> driverClass = Application.getClassLoader().load(driver);
         List<String> sql = this.getStatements(driverClass);
         if (sql == null) {
            throw new ApplicationException(i18n.tr("Datenbank {0} nicht wird unterstützt", driver));
         }

         if (sql.size() == 0) {
            myProvider.getProgressMonitor().log(i18n.tr("Update übersprungen, nicht notwendig"));
         } else {
            StringBuilder sb = new StringBuilder();

            for (String s : sql) {
               sb.append(s);
               sb.append("\n");
            }

            ScriptExecutor.execute(new StringReader(sb.toString()), myProvider.getConnection(), myProvider.getProgressMonitor());
            myProvider.getProgressMonitor().log(i18n.tr("Tabelle aktualisiert"));
         }
      } catch (ApplicationException ae) {
         throw ae;
      } catch (Exception e) {
         Logger.error("unable to execute update", e);
         throw new ApplicationException(i18n.tr("Fehler beim Ausführen des Updates"), e);
      }
   }

   protected abstract List<String> getStatements(Class<? extends DBSupport> driver);

   @Override
   public String getName() {
      return "database update " + this.getClass().getSimpleName();
   }
}
