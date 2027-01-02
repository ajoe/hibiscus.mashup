# Probleme durch die Dekompilierung des Quelltexts

> Der Quelltext unter `src/main/java` ist **aus dem Bytecode rekonstruiert**
> (Vineflower 1.12.0, siehe `docs/ENTWICKLUNG.md` „Herkunft des Quelltexts“).
> Es wird davon ausgegangen, dass der Originalautor den echten Quelltext nicht mehr
> freigibt (siehe `AGENTS.md`, Abschnitt 1). Diese Datei sammelt die Probleme, die
> dadurch entstehen oder durch die Dekompilierung sichtbar geworden sind.
> Sie ist eine Bestandsaufnahme, keine Aufforderung zum sofortigen Umbau:
> Bis auf Weiteres gilt in `AGENTS.md` weiterhin, Änderungen klein zu halten und
> mit `// Fork x.y.z` zu markieren.

## 1. Der einzige ausdrücklich dokumentierte, noch offene Fehler

| Stelle | Fehler | Warum nicht behoben |
|---|---|---|
| `passports/pintanweb/server/PassportImpl.getHandle` | Cast von `PassportHandleImpl` auf Hibiscus' `PassportHandle` ist unmöglich → `ClassCastException`, falls Hibiscus die Methode aufruft | Richtige Umsetzung unklar; offenbar nie aufgerufen |

Alle anderen früher in `AGENTS.md`, Abschnitt 6, dokumentierten Fehler wurden
inzwischen behoben (u. a. Endlosschleife in `postbanktask/WebPull`,
`hasAlreadySynced` bei DKB Visa und Santander Consumer Bank, Fehler in PayPal,
`SysUtils`, `FileSysUtils` und `DataWorker`).

## 2. Eingefrorene Qualitätsfunde (Baselines)

Seit Fork 1.0.10 stehen alle Funde, die schon am 16.12.2026 im rekonstruierten
Code waren, in Baselines unter `qualitaet/`. Sie brechen den Build nicht ab,
**neue Funde brechen `mvn verify` ab**. Baselines nie von Hand ergänzen.

| Werkzeug | Umfang | Datei |
|---|---|---|
| SpotBugs + FindSecBugs | **380 Einträge** | `qualitaet/spotbugs-baseline.xml` |
| PMD | **157 Einträge** | `qualitaet/pmd-baseline.properties` |
| Kopierter Code (CPD, ab 100 Tokens) | **rund 220 Gruppen** | `qualitaet/cpd-baseline.txt` |

Viele SpotBugs-Einträge sind vermutlich harmlos oder Fehlalarme, z. B.:

- `PATH_TRAVERSAL_IN`: 70
- `ST_WRITE_TO_STATIC_FROM_INSTANCE_METHOD`: 34
- `MS_FINAL_PKGPROTECT` / `MS_PKGPROTECT`: 37
- `DM_STRING_VOID_CTOR` / `DM_STRING_CTOR`: 48
- `UC_USELESS_OBJECT`: 18
- `DLS_DEAD_LOCAL_STORE`: 15

Daneben gibt es potenziell echte Probleme, die noch eingefroren sind, z. B.:

- `NP_NULL_ON_SOME_PATH_FROM_RETURN_VALUE`: 24
- `RCN_REDUNDANT_NULLCHECK_WOULD_HAVE_BEEN_A_NPE`: 7
- `REC_CATCH_EXCEPTION`: 5
- `USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION`: 10
- `LI_LAZY_INIT_UPDATE_STATIC`: 12

## 3. Echter Informationsverlust durch den Bytecode

### 3.1 Generics-Verlust (größtes Risiko)

- **1.170 Casts** wie `((ArrayList) transactionDataList.get(i))` in 22 Dateien
- **90 raw-Typ-Deklarationen** (`ArrayList`, `List`, `Map` ohne `<>`) in 45 Dateien
- Umsatzdaten werden als **positionale Listen** übergeben:
  `.get(0)` = Datum, `.get(1)` = Valuta, `.get(2)` = Betrag, …, `.get(19)` = „gespeichert“-Markierung

Der Bytecode speichert Generics nur als Metadaten (`Signature`-Attribut); ob das
Original z. B. `ArrayList<ArrayList<Object>>` hatte, ist im Dekompilat nicht mehr
eindeutig erkennbar. Vineflower hat deshalb auf rohe `ArrayList` plus Casts
zurückgegriffen.

**Folge:** Jeder Typfehler in dieser Kette zeigt sich erst zur Laufzeit als
`ClassCastException`, nicht beim Kompilieren. Der Dekompilierer kann die
Sicherheit nicht wiederherstellen, die das Original (falls generisch) gehabt hätte.

### 3.2 Fehlende Kommentare und Absichten

- Die **Original-Kommentare** fehlen vollständig. Nur die `// Fork`-Markierungen
  des Forks dokumentieren, was warum geändert wurde.
- Lokale Variablennamen wurden weitgehend nachträglich verbessert
  (keine `var123`-Namen mehr), aber die Absicht hinter dem Code ist oft nur
  aus dem Verhalten zu erschließen.

### 3.3 Unklare Synchronisation und Kontrollfluss

- **12× `synchronized static`**, dazu in der SpotBugs-Baseline
  10× `USO_UNSAFE_STATIC_METHOD_SYNCHRONIZATION` und
  12× `LI_LAZY_INIT_UPDATE_STATIC`.
- 15× `DLS_DEAD_LOCAL_STORE` (tote lokale Zuweisungen) und
  7× `RCN_REDUNDANT_NULLCHECK_WOULD_HAVE_BEEN_A_NPE` – Stellen, an denen der
  rekonstruierte Fluss unklar oder überflüssig wirkt.
- Ob das Original hier eine Race Condition hatte oder bewusst synchronisierte,
  lässt sich aus dem Bytecode nicht mehr sicher ableiten.

## 4. Doppelte `static final`-Felder

- **1.715** `static final`-Deklarationen in **215 Dateien**
- **105** Felder mit gleichem Namen **und** gleichem Wert kommen mehrfach vor –
  zusammen **712 Deklarationen**

Das ist **kein Dekompilier-Artefakt**: Bei Compile-time-Konstanten (z. B. `String`,
`int`, `long`) stellt Vineflower die Feld-Deklaration aus dem `ConstantValue`
wieder her; hätte es im Original eine gemeinsame Konstante gegeben, stünde an den
Verwendungsstellen nur der Literalein Wert, und der Dekompilierer würde kein Feld
in jeder Klasse zeigen. Dass ein Feld in jeder Klasse auftaucht, heißt also:
**Jede Klasse hatte das Feld selbst** – typischerweise kopiert aus einer Vorlage.

Drei Gruppen:

1. **`InstitutOptions` pro Institut – gewollt, Werte meist verschieden.**
   Jedes Institut hat seine eigene `InstitutOptions`-Klasse mit gleichem Schema
   (`SHORT_NAME`, `BLZ`, `MIN_PASS_LENGTH`, `MAX_DATASYNC_TIME` usw.).
   Die Werte unterscheiden sich (z. B. `MIN_PASS_LENGTH` = 1, 4, 5, 6 oder 8).
   Das ist ein bewusstes Muster, kein Fehler.
2. **Leere Standardwerte – Vorlage, nicht Konstante.** In fast jeder
   `InstitutOptions` stehen z. B. `KONTONUMMER = ""`, `IBAN = ""`,
   `BANKNR_LIST = new ArrayList<>() {}`, `NEED_SUBACCOUNTNR = false`.
   Das sind Platzhalter je Institut, die bei Bedarf überschrieben werden.
3. **Echte Kandidaten für eine gemeinsame Konstante** (institut-unabhängig,
   gleicher Wert):
   - `DATUM` = `DateTimeFormatter.ofPattern("dd.MM.yyyy")` – 12×
   - `BETRAG` = `Pattern.compile("[+-]?(\\d{1,3}(\\.\\d{3})+|\\d+),\\d{2}")` – 8×
   - `PROP_CREATE_DEBUGPACK_ON_ERROR` = `"Erstelle ein Support-Paket …"` – 26× (in `Collector`-Klassen)
   - `PROP_CREATE_SCREENSHOT_ON_ERROR` = `"Erstelle einen Screenshot …"` – 20×
   - `OK` = `200` – 4×

   Bei `DateTimeFormatter`/`Pattern` ist das kein Compile-time-Konstanten-Fall:
   Jede Klasse hat ihr eigenes Feld, initialisiert im `<clinit>`. Ob das im
   Original so war oder ob Vineflower eine gemeinsame Hilfsklasse übersehen hat,
   lässt sich aus dem Dekompilat allein nicht sicher entscheiden.

**Vorsicht beim Zusammenführen:** `ArrayList`-Felder sind `final`, aber
veränderbar; eine gemeinsame Liste wäre ein Verhaltensunterschied.

## 5. Original-Design, das die Dekompilierung nur sichtbar macht

Diese Punkte sind kein Decompiler-Problem, sondern waren so im Original:

- **1.335× `catch (Exception …)`** in 160 Dateien
- **152× `Thread.sleep`** in 41 Dateien (sollen nach `AGENTS.md` nur institutweise
  durch `WebDriverWait` ersetzt werden, wenn das Institut ohnehin wegen eines
  Fehlers angefasst wird)
- **315× `new String()`** als Platzhalter – kein Artefakt: Die Bytecodes
  `new String()` und `ldc ""` sind verschieden
- **Magische Zahlen statt Enums** (z. B. HTTP-Status `200`, Positionsindizes);
  der Bytecode hätte Enums erhalten – das Original nutzte sie schlicht nicht
  (nur 7 Dateien verwenden `enum`)
- **Reflection-Login** in `crossover/interact/Auth` – bewusst, damit Institute
  zur Laufzeit gewählt werden können
- **Viel kopierter Institut-Code** (`WebAuth`, `WebPull`, `WebUtils` ähneln sich
  stark) – Folge der ursprünglichen Architektur, daher die große CPD-Baseline

## 6. Was der Dekompilierer gut rekonstruiert hat – keine Probleme

- **Keine** synthetischen Methoden (`access$…`), keine `var123`-Namen,
  keine Bridge-Methoden – Lambdas, anonyme Klassen und lokale Variablen
  wurden sauber wiederhergestellt
- **String-`switch`** (51 Stellen) und Enums sind korrekt rekonstruiert

## 7. Fehlende oder abgeschaltete Prüfungen

- **Error-Prone-Warnungen** (mehrere Hundert, z. B. leere `catch`-Blöcke,
  `java.util.Date`) sind abgeschaltet; ansehen mit
  `mvn compile -Derrorprone.warnungen`.
- **Kein Stilwerkzeug** (Checkstyle, Spotless) und kein Umformatieren:
  `.editorconfig` beschreibt nur den vorhandenen Stil (Java: 3 Leerzeichen,
  wie Vineflower).
- **Geringe automatisierte Abdeckung:** JaCoCo-Mindestabdeckung liegt bei nur
  **2,4 %**. Getestet wird vor allem Logik ohne Bank und Browser.
- **Keine Testzugänge** zu den Banken: Bankabrufe können mangels Zugang nur
  durch Nutzer bestätigt werden; nach einer Änderung gilt ein Institut bis dahin
  als ungetestet (siehe `AGENTS.md`, Abschnitt 3 „Grenzen beim Testen“).

## Fazit

Die echten, decompilerbedingten Probleme sind vor allem:

1. **Generics-Verlust** → unsichere `ArrayList`-Casts und positionsbasierte Daten (größtes Risiko),
2. **fehlende Kommentare/Absichten**,
3. **unklare Synchronisations- und Kontrollfluss-Stellen** in den Baselines.

Alles andere – `catch (Exception)`, `Thread.sleep`, doppelte Konstanten,
magische Zahlen – ist Original-Code, den Vineflower nur sichtbar gemacht hat.
