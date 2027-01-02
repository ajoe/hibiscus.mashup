/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: einheitlicher Hinweis für Nutzer, die auf eine unbekannte Bankseite oder ein
 * unbekanntes Sicherheitsverfahren treffen. Er ersetzt in den übernommenen Fehlermeldungen die
 * fünf verschiedenen Formulierungen, „den Entwickler im Forum zu informieren“ – das Support-Forum
 * des Originals ist eingestellt, gemeldet wird in den Issues des GitHub-Projekts (AGENTS.md,
 * Abschnitt 1: Alle Stellen finden sich über „grep -rn EntwicklerHinweis src/main/java“).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell
 * (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.finance.websync.utils;

/**
 * Einheitlicher Hinweis in Fehlermeldungen von Finance.Websync und Hibiscus.Mashup (Fork 1.0.14).
 *
 * <p>Die übernommenen Institute-Meldungen baten an über 200 Stellen in fünf Wortvarianten darum,
 * „den Entwickler im Forum zu informieren“. Seit 1.0.14 verweisen alle diese Meldungen auf das
 * GitHub-Projekt; der Text steht deshalb einmal hier und wird an den betroffenen Stellen als
 * {@code EntwicklerHinweis.TEXT} eingefügt. Bei einer Umstellung auf den Originalquelltext sind das
 * Ersetzen der Textstellen und diese Klasse übertragbar.</p>
 */
public final class EntwicklerHinweis {
   /**
    * Satz für alle Meldungen, in denen der Nutzer ein Problem melden soll. Er steht meist am Ende
    * einer Meldung, deshalb schließen die aufrufenden Texte ihn mit {@code " " + TEXT} an.
    */
   public static final String TEXT =
      "Bitte informieren Sie die Entwickler im Github-Projekt 'hibiscus.mashup'. Danke für Ihre Mithilfe.";

   private EntwicklerHinweis() {
   }
}
