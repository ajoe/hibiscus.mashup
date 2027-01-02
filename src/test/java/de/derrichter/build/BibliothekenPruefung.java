/*
 * Originalprojekt: The Hibiscus-Mashup Project
 * Gründer und ursprünglicher Hauptentwickler: Sebastian Richter
 * Ursprüngliche Projektseite: https://hibiscus-mashup.derrichter.de/
 * Weiterentwicklung/Fork: Hibiscus.Mashup  (Hibiscus Mashup und Finance.Websync in einem Jameica-Plugin)
 * Projekt: https://github.com/ajoe/hibiscus.mashup/
 *
 * Neu im Fork: Build-Prüfung der Bibliotheken (läuft in der Maven-Phase "verify", nicht im Plugin).
 * Nutzung, Veränderung und Weitergabe nur unentgeltlich und nicht kommerziell (siehe LICENSE.md und
 * URHEBER.md).
 */
package de.derrichter.build;

import java.io.BufferedReader;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Prüft, ob alle Klassen, die das Plugin und seine Bibliotheken verwenden, zur Laufzeit in Jameica
 * auch vorhanden sind.
 *
 * <p>Jameica lädt Jameica, Hibiscus und dieses Plugin in einen gemeinsamen Klassenlader. Einige
 * Bibliotheken (Guava, commons-logging, PDFBox …) liefert das Plugin deshalb nicht selbst mit,
 * sondern nimmt sie aus Jameica bzw. Hibiscus. Die Prüfung stellt sicher:
 * <ol>
 * <li><b>Basis:</b> Jede Klasse aus diesen Paketen gibt es in Jameica/Hibiscus, und jede verwendete
 * Methode und jedes Feld gibt es dort in genau dieser Form (Name und Signatur).</li>
 * <li><b>Vollständigkeit:</b> Jede Klasse, auf die der Plugin-Code oder eine mitgelieferte
 * Bibliothek verweist, gibt es im Plugin, in Jameica/Hibiscus oder im JDK. Ausgenommen sind nur
 * optionale Teile der Bibliotheken, die in {@code bibliotheken-pruefung.txt} mit Begründung stehen.
 * So fällt z. B. auf, wenn eine Bibliothek ausgeschlossen wird, die doch gebraucht wird. Nicht
 * benötigte Ausnahmen werden nur als Hinweis ausgegeben, weil das von der Basisversion abhängt.</li>
 * <li><b>Mitgeliefert:</b> Für Pakete, die das Plugin nur mitliefert, weil Jameica/Hibiscus sie (noch) nicht
 * enthalten, gibt es einen Hinweis, sobald die Basis sie ebenfalls enthält.</li>
 * </ol>
 *
 * <p>Aufruf: {@code BibliothekenPruefung <plugin-lib> <plugin-classes> <jameica.home> <hibiscus.home>}
 */
public final class BibliothekenPruefung {

   /** Verweis auf ein Feld oder eine Methode einer anderen Klasse. */
   private record Member(String owner, String name, String descriptor, boolean method) {
      @Override
      public String toString() {
         return owner.replace('/', '.') + (method ? "#" : ".") + name + descriptor;
      }
   }

   /** Das Nötige aus einer class-Datei. */
   private static final class ClassFile {
      String superName;
      final List<String> interfaces = new ArrayList<>();
      final Set<String> fields = new HashSet<>();
      final Set<String> methods = new HashSet<>();
      final Set<String> classRefs = new HashSet<>();
      final Set<Member> memberRefs = new HashSet<>();
   }

   private final List<String> basisPrefixes = new ArrayList<>();
   private final Map<String, String> optionalPrefixes = new LinkedHashMap<>();
   private final Map<String, String> mitgeliefertPrefixes = new LinkedHashMap<>();

   /** Klassenname → Jar (bzw. Ordner), in dem sie liegt. */
   private final Map<String, File> pluginClasses = new HashMap<>();
   private final Map<String, File> basisClasses = new HashMap<>();
   private final Map<String, ClassFile> basisCache = new HashMap<>();

   private final Map<String, Set<String>> fehlend = new TreeMap<>();
   private final Map<String, Set<String>> basisProbleme = new TreeMap<>();
   private final Set<String> genutzteAusnahmen = new TreeSet<>();

   public static void main(String[] args) throws Exception {
      if (args.length != 4) {
         throw new IllegalArgumentException("Aufruf: BibliothekenPruefung <plugin-lib> <plugin-classes> <jameica.home> <hibiscus.home>");
      }

      BibliothekenPruefung pruefung = new BibliothekenPruefung();
      pruefung.leseRegeln();
      List<String> fehler = pruefung.pruefe(new File(args[0]), new File(args[1]), new File(args[2]), new File(args[3]));
      if (!fehler.isEmpty()) {
         System.out.println("[Bibliotheken] FEHLER:");
         fehler.forEach(f -> System.out.println("  " + f));
         throw new IllegalStateException("Bibliotheksprüfung fehlgeschlagen: " + fehler.size() + " Problem(e), siehe oben");
      }
   }

   private void leseRegeln() throws IOException {
      try (InputStream in = BibliothekenPruefung.class.getResourceAsStream("/bibliotheken-pruefung.txt")) {
         if (in == null) {
            throw new IOException("bibliotheken-pruefung.txt fehlt im Test-Klassenpfad");
         }

         BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
         String line;
         while ((line = reader.readLine()) != null) {
            line = line.strip();
            if (line.isEmpty() || line.startsWith("#")) {
               continue;
            }

            String[] teile = line.split("\\s+", 3);
            String begruendung = teile.length > 2 ? teile[2] : "";
            switch (teile[0]) {
               case "basis":
                  basisPrefixes.add(teile[1]);
                  break;
               case "mitgeliefert":
                  if (begruendung.isEmpty()) {
                     throw new IOException("mitgeliefert ohne Begründung: " + line);
                  }
                  mitgeliefertPrefixes.put(teile[1], begruendung);
                  break;
               case "optional":
                  if (begruendung.isEmpty()) {
                     throw new IOException("optional ohne Begründung: " + line);
                  }
                  optionalPrefixes.put(teile[1], begruendung);
                  break;
               default:
                  throw new IOException("unbekannte Regel: " + line);
            }
         }
      }
   }

   private List<String> pruefe(File pluginLib, File pluginClassesDir, File jameicaHome, File hibiscusHome) throws IOException {
      List<File> pluginJars = jars(pluginLib, false);
      List<File> basisJars = new ArrayList<>();
      basisJars.add(new File(jameicaHome, "jameica.jar"));
      basisJars.addAll(jars(new File(jameicaHome, "lib"), true));
      basisJars.add(new File(hibiscusHome, "hibiscus.jar"));
      basisJars.addAll(jars(new File(hibiscusHome, "lib"), true));
      for (File jar : basisJars) {
         if (!jar.isFile()) {
            throw new IOException("Basis-Jar fehlt: " + jar + " (jameica.home/hibiscus.home richtig gesetzt?)");
         }
      }

      // Verzeichnis aller vorhandenen Klassen
      indexiereOrdner(pluginClassesDir, pluginClasses);
      for (File jar : pluginJars) {
         indexiereJar(jar, pluginClasses);
      }
      for (File jar : basisJars) {
         indexiereJar(jar, basisClasses);
      }

      // Verweise aller Klassen des Plugins und seiner Bibliotheken auswerten
      int anzahl = 0;
      try (Stream<Path> files = Files.walk(pluginClassesDir.toPath())) {
         for (Path p : (Iterable<Path>)files.filter(f -> f.toString().endsWith(".class"))::iterator) {
            werteAus(lese(Files.readAllBytes(p)), "Plugin-Code", true);
            anzahl++;
         }
      }
      for (File jar : pluginJars) {
         try (ZipFile zip = new ZipFile(jar)) {
            for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
               ZipEntry entry = e.nextElement();
               if (entry.getName().endsWith(".class") && !entry.getName().startsWith("META-INF/")) {
                  try (InputStream in = zip.getInputStream(entry)) {
                     werteAus(lese(in.readAllBytes()), jar.getName(), false);
                  }
                  anzahl++;
               }
            }
         }
      }

      List<String> fehler = new ArrayList<>();
      for (Map.Entry<String, Set<String>> e : fehlend.entrySet()) {
         fehler.add("Klasse fehlt zur Laufzeit: " + e.getKey().replace('/', '.') + " (verwendet von " + e.getValue() + ")");
      }
      for (Map.Entry<String, Set<String>> e : basisProbleme.entrySet()) {
         fehler.add(e.getKey() + " (verwendet von " + e.getValue() + ")");
      }
      // Nur ein Hinweis: ob eine Ausnahme gebraucht wird, kann von der Jameica-/Hibiscus-Version abhängen
      // (z. B. bringt Jameica 2.14 ASM mit). Erscheint der Hinweis mit allen unterstützten Versionen, kann sie weg.
      for (String prefix : optionalPrefixes.keySet()) {
         if (!genutzteAusnahmen.contains(prefix)) {
            System.out.println("[Bibliotheken] Hinweis: Ausnahme hier nicht gebraucht (Klassen vorhanden): optional " + prefix);
         }
      }

      // Mitgelieferte Bibliotheken, die Jameica/Hibiscus inzwischen selbst enthalten: nur ein Hinweis, weil ältere
      // unterstützte Versionen sie noch nicht haben. In GitHub Actions als Warnung am Lauf sichtbar.
      for (Map.Entry<String, String> m : mitgeliefertPrefixes.entrySet()) {
         if (basisClasses.keySet().stream().anyMatch(k -> k.startsWith(m.getKey()))) {
            String text = "Jameica/Hibiscus liefern " + m.getKey() + " jetzt selbst mit (" + m.getValue()
               + "). Prüfen, ob das Plugin es weglassen kann (Mindestversion beachten).";
            System.out.println("[Bibliotheken] Hinweis: " + text);
            if (System.getenv("GITHUB_ACTIONS") != null) {
               System.out.println("::warning title=Bibliotheksprüfung::" + text);
            }
         }
      }

      System.out.println(
         "[Bibliotheken] " + anzahl + " Klassen geprüft, " + pluginJars.size() + " Jars im Plugin, " + basisJars.size()
            + " Jars aus Jameica/Hibiscus, " + genutzteAusnahmen.size() + " optionale Pakete ausgenommen"
      );
      return fehler;
   }

   private void werteAus(ClassFile cf, String quelle, boolean eigenerCode) throws IOException {
      for (String ref : cf.classRefs) {
         boolean basis = istBasis(ref) && !imJdk(ref);
         if (basis) {
            if (!basisClasses.containsKey(ref)) {
               basisProbleme.computeIfAbsent("Klasse fehlt in Jameica/Hibiscus: " + ref.replace('/', '.'), k -> new TreeSet<>()).add(quelle);
            } else if (pluginClasses.containsKey(ref)) {
               basisProbleme.computeIfAbsent(
                  "Wird mitgeliefert, obwohl sie aus Jameica/Hibiscus kommen soll: " + ref.replace('/', '.') + " in " + pluginClasses.get(ref).getName(),
                  k -> new TreeSet<>()
               ).add(quelle);
            }
            continue;
         }

         if (pluginClasses.containsKey(ref) || basisClasses.containsKey(ref) || imJdk(ref)) {
            continue;
         }

         String optional = eigenerCode ? null : optionalPrefix(ref);
         if (optional != null) {
            genutzteAusnahmen.add(optional);
         } else {
            fehlend.computeIfAbsent(ref, k -> new TreeSet<>()).add(quelle);
         }
      }

      for (Member m : cf.memberRefs) {
         if (istBasis(m.owner()) && !imJdk(m.owner()) && basisClasses.containsKey(m.owner()) && !findeMember(m.owner(), m, new HashSet<>())) {
            basisProbleme.computeIfAbsent("In Jameica/Hibiscus nicht vorhanden: " + m, k -> new TreeSet<>()).add(quelle);
         }
      }
   }

   /** Sucht ein Feld bzw. eine Methode in der Klasse und ihren Oberklassen/Interfaces. */
   private boolean findeMember(String owner, Member m, Set<String> gesehen) throws IOException {
      if (!gesehen.add(owner)) {
         return false;
      }

      ClassFile cf = basisKlasse(owner);
      if (cf == null) {
         // Klasse aus dem JDK (z. B. java/lang/Object): dort nicht weiter prüfbar, gilt als vorhanden
         return true;
      }

      String key = m.name() + m.descriptor();
      if (m.method() ? cf.methods.contains(key) : cf.fields.contains(key)) {
         return true;
      }

      if (cf.superName != null && findeMember(cf.superName, m, gesehen)) {
         return true;
      }

      for (String itf : cf.interfaces) {
         if (findeMember(itf, m, gesehen)) {
            return true;
         }
      }

      return false;
   }

   private ClassFile basisKlasse(String name) throws IOException {
      if (basisCache.containsKey(name)) {
         return basisCache.get(name);
      }

      File jar = basisClasses.get(name);
      ClassFile cf = null;
      if (jar != null) {
         try (ZipFile zip = new ZipFile(jar)) {
            ZipEntry entry = zip.getEntry(name + ".class");
            try (InputStream in = zip.getInputStream(entry)) {
               cf = lese(in.readAllBytes());
            }
         }
      }

      basisCache.put(name, cf);
      return cf;
   }

   private boolean istBasis(String name) {
      for (String prefix : basisPrefixes) {
         if (name.startsWith(prefix)) {
            return true;
         }
      }
      return false;
   }

   private String optionalPrefix(String name) {
      for (String prefix : optionalPrefixes.keySet()) {
         if (name.startsWith(prefix)) {
            return prefix;
         }
      }
      return null;
   }

   private static boolean imJdk(String name) {
      return ClassLoader.getPlatformClassLoader().getResource(name + ".class") != null;
   }

   private static List<File> jars(File dir, boolean rekursiv) throws IOException {
      List<File> result = new ArrayList<>();
      if (!dir.isDirectory()) {
         throw new IOException("Ordner fehlt: " + dir);
      }

      try (Stream<Path> files = rekursiv ? Files.walk(dir.toPath()) : Files.list(dir.toPath())) {
         files.filter(p -> p.toString().endsWith(".jar")).sorted().forEach(p -> result.add(p.toFile()));
      }
      return result;
   }

   private static void indexiereOrdner(File dir, Map<String, File> ziel) throws IOException {
      Path root = dir.toPath();
      try (Stream<Path> files = Files.walk(root)) {
         files.filter(p -> p.toString().endsWith(".class")).forEach(p -> {
            String rel = root.relativize(p).toString().replace(File.separatorChar, '/');
            ziel.put(rel.substring(0, rel.length() - 6), dir);
         });
      }
   }

   private static void indexiereJar(File jar, Map<String, File> ziel) throws IOException {
      try (ZipFile zip = new ZipFile(jar)) {
         for (Enumeration<? extends ZipEntry> e = zip.entries(); e.hasMoreElements(); ) {
            String name = e.nextElement().getName();
            if (!name.endsWith(".class")) {
               continue;
            }

            if (name.startsWith("META-INF/versions/")) {
               // Multi-Release-Jar: META-INF/versions/<n>/pfad/Klasse.class
               String[] teile = name.split("/", 4);
               if (teile.length < 4) {
                  continue;
               }
               name = teile[3];
            }

            ziel.putIfAbsent(name.substring(0, name.length() - 6), jar);
         }
      }
   }

   /** Liest Konstantenpool, Oberklasse, Interfaces, Felder und Methoden einer class-Datei. */
   private static ClassFile lese(byte[] data) throws IOException {
      ClassFile cf = new ClassFile();
      DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(data));
      if (in.readInt() != 0xCAFEBABE) {
         return cf;
      }

      in.readUnsignedShort();
      in.readUnsignedShort();
      int count = in.readUnsignedShort();
      String[] utf8 = new String[count];
      int[] classIdx = new int[count];
      int[][] ref = new int[count][];
      int[][] nameAndType = new int[count][];
      int[] tags = new int[count];
      for (int i = 1; i < count; i++) {
         int tag = in.readUnsignedByte();
         tags[i] = tag;
         switch (tag) {
            case 1 -> utf8[i] = in.readUTF();
            case 7 -> classIdx[i] = in.readUnsignedShort();
            case 8, 16, 19, 20 -> in.readUnsignedShort();
            case 15 -> {
               in.readUnsignedByte();
               in.readUnsignedShort();
            }
            case 3, 4, 17, 18 -> in.readInt();
            case 9, 10, 11 -> ref[i] = new int[] {in.readUnsignedShort(), in.readUnsignedShort()};
            case 12 -> nameAndType[i] = new int[] {in.readUnsignedShort(), in.readUnsignedShort()};
            case 5, 6 -> {
               in.readLong();
               i++;
            }
            default -> throw new IOException("unbekannter Konstantenpool-Eintrag " + tag);
         }
      }

      for (int i = 1; i < count; i++) {
         if (tags[i] == 7) {
            String name = klassenname(utf8[classIdx[i]]);
            if (name != null) {
               cf.classRefs.add(name);
            }
         } else if (ref[i] != null) {
            String owner = klassenname(utf8[classIdx[ref[i][0]]]);
            int[] nt = nameAndType[ref[i][1]];
            if (owner != null) {
               cf.memberRefs.add(new Member(owner, utf8[nt[0]], utf8[nt[1]], tags[i] != 9));
            }
         }
      }

      in.readUnsignedShort();
      in.readUnsignedShort();
      int superIdx = in.readUnsignedShort();
      cf.superName = superIdx == 0 ? null : utf8[classIdx[superIdx]];
      int itfCount = in.readUnsignedShort();
      for (int i = 0; i < itfCount; i++) {
         cf.interfaces.add(utf8[classIdx[in.readUnsignedShort()]]);
      }

      for (int pass = 0; pass < 2; pass++) {
         int n = in.readUnsignedShort();
         for (int i = 0; i < n; i++) {
            in.readUnsignedShort();
            String key = utf8[in.readUnsignedShort()] + utf8[in.readUnsignedShort()];
            (pass == 0 ? cf.fields : cf.methods).add(key);
            int attrs = in.readUnsignedShort();
            for (int a = 0; a < attrs; a++) {
               in.readUnsignedShort();
               in.skipNBytes(in.readInt() & 0xFFFFFFFFL);
            }
         }
      }

      return cf;
   }

   /** Wandelt Einträge wie {@code [Ljava/lang/String;} in {@code java/lang/String}; primitive Arrays ergeben null. */
   private static String klassenname(String raw) {
      String name = raw;
      while (name.startsWith("[")) {
         name = name.substring(1);
      }

      if (name.startsWith("L") && name.endsWith(";")) {
         return name.substring(1, name.length() - 1);
      }

      return name.length() == 1 ? null : name;
   }
}
