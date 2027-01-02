/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork (1.0.10): prüft, dass jede Java-Datei ihren Urhebervermerk trägt (AGENTS.md, Abschnitt 2).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und URHEBER.md).
 */
package de.derrichter.build;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class UrhebervermerkTest {

   /** So viele Zeilen am Dateianfang werden nach dem Vermerk durchsucht. */
   private static final int KOPFZEILEN = 15;

   @Test
   void jedeJavaDateiHatIhrenVermerk() throws IOException {
      List<String> ohne = new ArrayList<>();
      for (String ordner : List.of("src/main/java", "src/main/updates", "src/test/java", "qualitaet")) {
         Path wurzel = Path.of(ordner);
         if (!Files.isDirectory(wurzel)) {
            continue;
         }
         try (Stream<Path> dateien = Files.walk(wurzel)) {
            for (Path datei : dateien.filter(p -> p.toString().endsWith(".java")).toList()) {
               String kopf = String.join("\n", Files.readAllLines(datei, StandardCharsets.UTF_8).stream().limit(KOPFZEILEN).toList());
               boolean fremd = !datei.toString().replace('\\', '/').contains("/de/derrichter/") && ordner.startsWith("src/main/java");
               // Fremdbestandteile (z. B. org.eclipse.wb.swt) behalten den Vermerk ihres Urhebers
               boolean ok = fremd ? kopf.contains("Fremdbestandteil") : kopf.contains("Sebastian Richter");
               if (!ok) {
                  ohne.add(datei.toString());
               }
            }
         }
      }
      assertTrue(ohne.isEmpty(), "Ohne Urhebervermerk (Kopf siehe AGENTS.md, Abschnitt 2): " + ohne);
   }
}
