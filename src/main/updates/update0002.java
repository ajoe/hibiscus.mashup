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
import de.derrichter.hibiscus.mashup.rmi.MashupDBService;
import de.derrichter.hibiscus.mashup.server.DBSupportH2Impl;
import de.derrichter.hibiscus.mashup.server.MashupDBUpdateProvider;
import de.willuhn.logging.Logger;
import de.willuhn.sql.ScriptExecutor;
import de.willuhn.sql.version.Update;
import de.willuhn.sql.version.UpdateProvider;
import de.willuhn.util.ApplicationException;
import de.willuhn.util.I18N;
import java.io.StringReader;
import java.util.HashMap;
import java.util.Map;

public class update0002 implements Update {
   private Map statements = new HashMap();

   public update0002() {
      this.statements
         .put(
            DBSupportH2Impl.class.getName(),
            "drop table IF EXISTS settings;drop table IF EXISTS version;drop table IF EXISTS sessions;drop table IF EXISTS depotviewer_cfg;CREATE TABLE version (  id IDENTITY,  name varchar(255) NOT NULL,  version int(5) NOT NULL,  UNIQUE (id),  PRIMARY KEY (id));COMMIT;INSERT INTO version (name,version) values ('mashup_db',2);COMMIT;"
         );
   }

   public void execute(UpdateProvider provider) throws ApplicationException {
      MashupDBUpdateProvider myProvider = (MashupDBUpdateProvider)provider;
      I18N i18n = myProvider.getResources().getI18N();
      Logger.info("get mashup-db sql language...");
      String driver = MashupDBService.SETTINGS.getString("database.driver", DBSupportH2Impl.class.getName());
      String sql = (String)this.statements.get(driver);
      Logger.info("mashup-db sql language: " + sql);
      if (sql == null) {
         throw new ApplicationException(i18n.tr("UpdateProvider: Mashup-Datenbank {0} wird nicht unterstützt", driver));
      }

      try {
         Logger.info("init mashup-db sql tables for update0002");
         ScriptExecutor.execute(new StringReader(sql), myProvider.getConnection(), myProvider.getProgressMonitor());
         myProvider.getProgressMonitor().log(i18n.tr("Tabellen der Mashup-DB neu erstellt"));
      } catch (ApplicationException ae) {
         throw ae;
      } catch (Exception e) {
         Logger.error("unable to execute update", e);
         throw new ApplicationException(i18n.tr("Fehler beim Ausführen des Updates"), e);
      }
   }

   public String getName() {
      return "Erneute Datenbank-Initialisierung für Mashup-DB";
   }
}
