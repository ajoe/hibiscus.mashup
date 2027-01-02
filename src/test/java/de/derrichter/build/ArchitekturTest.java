/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.10): Architekturregeln mit ArchUnit. Strenge Regeln gelten heute schon ohne
 * Ausnahme; eingefrorene Regeln (FreezingArchRule) lassen die vorhandenen Stellen im rekonstruierten
 * Code zu (Liste in qualitaet/archunit) und melden nur neue. Nutzung, Veränderung und Weitergabe nur
 * unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.build;

import static com.tngtech.archunit.lang.syntax.ArchRuleDefinition.noClasses;
import static com.tngtech.archunit.library.dependencies.SlicesRuleDefinition.slices;

import com.tngtech.archunit.core.domain.JavaClasses;
import com.tngtech.archunit.core.importer.ClassFileImporter;
import com.tngtech.archunit.core.importer.ImportOption;
import com.tngtech.archunit.lang.ArchRule;
import com.tngtech.archunit.library.GeneralCodingRules;
import com.tngtech.archunit.library.freeze.FreezingArchRule;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ArchitekturTest {

   private static JavaClasses klassen;

   @BeforeAll
   static void einlesen() {
      klassen = new ClassFileImporter()
         .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_TESTS)
         .withImportOption(ImportOption.Predefined.DO_NOT_INCLUDE_JARS)
         .importPackages("de.derrichter");
   }

   // ---------------------------------------------------------------- strenge Regeln

   /**
    * Finance.Websync (die Abruf-Bibliothek) kennt von Hibiscus.Mashup nur die Rückruf-Schnittstellen
    * in crossover.callback (Fortschritt, Dialoge) – nicht die Oberfläche, die Datenbank oder Hibiscus selbst.
    */
   @Test
   void websyncNurUeberCallbacksMitMashupVerbunden() {
      noClasses().that().resideInAPackage("de.derrichter.finance.websync..")
         .should().dependOnClassesThat(
            com.tngtech.archunit.base.DescribedPredicate.describe(
               "aus de.derrichter.hibiscus.mashup außerhalb von crossover.callback",
               c -> c.getPackageName().startsWith("de.derrichter.hibiscus.mashup")
                  && !c.getPackageName().startsWith("de.derrichter.hibiscus.mashup.crossover.callback")))
         .because("Finance.Websync soll eine eigenständige Bibliothek bleiben (Abruf ohne Oberfläche)")
         .check(klassen);
   }

   /** Ein Institut darf kein anderes Institut verwenden – sonst bricht eine Bankänderung zwei Abrufe. */
   @Test
   void institutePaketeUnabhaengig() {
      slices().matching("de.derrichter.finance.websync.institute.(*)..")
         .should().notDependOnEachOther()
         .check(klassen);
      slices().matching("de.derrichter.hibiscus.mashup.crossover.websync.institute.(*)..")
         .should().notDependOnEachOther()
         .check(klassen);
   }

   /** Ein Plugin darf Jameica nicht beenden. */
   @Test
   void keinSystemExit() {
      noClasses().should().callMethod(System.class, "exit", int.class)
         .because("System.exit beendet ganz Jameica samt Hibiscus")
         .check(klassen);
   }

   // ---------------------------------------------------------------- eingefrorene Regeln

   /**
    * Neue feste Pausen vermeiden (AGENTS.md: Thread.sleep vor Klick oder Eingabe durch WebDriverWait
    * ersetzen). Die vorhandenen Aufrufe sind eingefroren; wo eine Pause wirklich nötig ist, die Regel
    * bewusst erweitern (siehe qualitaet/README.md).
    */
   @Test
   void keineNeuenFestenPausen() {
      ArchRule regel = noClasses().should().callMethod(Thread.class, "sleep", long.class)
         .because("Bankseiten laden unterschiedlich schnell; WebDriverWait wartet nur so lange wie nötig");
      FreezingArchRule.freeze(regel).check(klassen);
   }

   /** Ausgaben gehören ins Jameica-Log (de.willuhn.logging.Logger), nicht nach System.out/err. */
   @Test
   void keineNeuenKonsolenausgaben() {
      FreezingArchRule.freeze(GeneralCodingRules.NO_CLASSES_SHOULD_ACCESS_STANDARD_STREAMS).check(klassen);
   }
}
