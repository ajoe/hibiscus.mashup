# Trusted Checksums

Die `*.sha512`-Dateien in diesem Ordner enthalten die SHA-512-Prüfsummen aller Artefakte,
die Maven aus Maven Central auflöst (Abhängigkeiten und Build-Plugins). Sie werden von
Maven Resolver (Trusted Checksums, seit Maven 3.9) gegen jedes aufgelöste Artefakt geprüft –
auch gegen Dateien aus dem lokalen Repository-Cache. Ändert sich ein Artefakt nach der
Aufzeichnung, bricht der Build ab. Die GitHub-Action `build.yml` prüft so bei jedem Lauf.

Die Dateien sind der Vertrauensanker: Beim ersten Aufzeichnen wird dem Inhalt von Maven
Central vertraut. Danach erkennt jede Änderung an einem Artefakt oder an der Hashdatei
selbst – die Hashdatei gehört ins Git und jede Änderung an ihr ist eine bewusste Entscheidung.

## Aufzeichnen / neu aufzeichnen

Nur nach einer bewussten Änderung an Abhängigkeiten oder Plugins, in einer sauberen
Umgebung, mit den üblichen `-D`-Argumenten für `jameica.home`/`hibiscus.home`/`swt.platform`:

```bash
./mvnw -B verify \
  -Daether.trustedChecksumsSource.summaryFile=true \
  -Daether.trustedChecksumsSource.summaryFile.basedir=${PWD}/.mvn/checksums/ \
  -Daether.artifactResolver.postProcessor.trustedChecksums=true \
  -Daether.artifactResolver.postProcessor.trustedChecksums.checksumAlgorithms=SHA-512 \
  -Daether.artifactResolver.postProcessor.trustedChecksums.record=true
```

Danach die geänderte `*.sha512`-Datei committen und den Diff prüfen.

## Nicht enthalten: die Basis-JARs

Die sieben Basis-JARs (Jameica, Hibiscus, SWT u. a., Version `local`) werden aus der lokalen
Installation registriert und haben keine vertrauenswürdige Quelle. Eine von einem Build
erzeugte `checksums-local.sha512` enthält deshalb maschinenabhängige Hashes und wird
**nicht** committet. `failIfMissing=false` lässt die Prüfung für sie aus; in der CI werden
die Basis-ZIPs von willuhn.de stattdessen per SHA-256 geprüft (siehe `build.yml`).

## Prüfen ohne Aufzeichnen

```bash
./mvnw -B verify --strict-checksums \
  -Daether.trustedChecksumsSource.summaryFile=true \
  -Daether.trustedChecksumsSource.summaryFile.basedir=${PWD}/.mvn/checksums/ \
  -Daether.artifactResolver.postProcessor.trustedChecksums=true \
  -Daether.artifactResolver.postProcessor.trustedChecksums.checksumAlgorithms=SHA-512 \
  -Daether.artifactResolver.postProcessor.trustedChecksums.failIfMissing=false
```
