# Sistemi i Regjistrimit të Provimeve

Aplikacion klient-server në Java ku studentët regjistrohen në provime përmes rrjetit, ndërsa administrata i menaxhon afatet, provimet dhe listat. Serveri u shërben shumë klientëve njëkohësisht përmes TCP dhe garanton që asnjë provim të mos ketë më shumë studentë se vende.

Projekti 06, lënda **Programimi i Distribuar**, FSHMN, Universiteti i Prishtinës.

**Punuan:** Aldrinë Feka, Florentë Gashi, Rinora Visoka  
**Profesor:** Artan Berisha

## Funksionet

**Studenti**
- shikon afatet dhe provimet me vendet e lira
- regjistrohet dhe çregjistrohet sa kohë afati është i hapur
- ndryshon fjalëkalimin

**Administrata**
- krijon, ndryshon, hap dhe mbyll afate
- krijon, ndryshon dhe fshin provime
- shton studentë
- shikon listën e çdo provimi, raportin e afatit dhe auditimin, me ruajtje në CSV
- shikon gjendjen e serverit

Ndryshimet shfaqen vetvetiu te të gjithë klientët e lidhur.

## Teknologjitë

| Pjesa | Teknologjia |
|---|---|
| Gjuha | Java 17+ |
| Rrjeti | TCP Sockets, porti 5050, protokoll i vetin me gjatësi para mesazhit |
| Konkurrenca | ExecutorService, Semaphore, ReentrantLock, ReentrantReadWriteLock |
| Databaza | H2 përmes JDBC, me transaksione |
| Ndërfaqja | JavaFX 21 |

## Struktura

| Dosja | Përmbajtja | Roli në demonstrim |
|---|---|---|
| `Studenti1-Serveri-Networking` | serveri TCP, protokolli, lidhja e klientit | serveri, databaza dhe një klient |
| `Studenti2-Multithreading-Logjika` | rregullat e regjistrimit, sinkronizimi, testi i ngarkesës | një klient dhe testi me 30 studentë |
| `Studenti3-GUI-Databaza` | ndërfaqja JavaFX, databaza, trajtimi i kërkesave | një klient dhe testi funksional |

Çdo dosje ka kodin e vet në `src`, libraritë në `lib` dhe skriptat për nisje.

## Nisja

Duhet **JDK 17 ose më i ri**, 64-bit ([adoptium.net](https://adoptium.net)). Libraritë për Windows janë në projekt.

### Në një laptop (Windows)

1. Hap `Studenti1-Serveri-Networking/nis-serverin.bat` dhe lëre të hapur.
2. Hap `Studenti1-Serveri-Networking/nis-klientin.bat`. Te "IP e serverit" shkruaj `localhost`.

### Në tre laptopë

1. Lidhi të tre në të njëjtin rrjet, p.sh. në hotspot-in e një telefoni.
2. Në laptopin e serverit nis një herë `lejo-firewall.bat` me **Run as administrator**.
3. Në të njëjtin laptop hap `nis-serverin.bat`. Dritarja tregon IP-në.
4. Në secilin laptop hap `nis-klientin.bat` nga dosja përkatëse dhe shkruaj atë IP. Në laptopin e serverit shkruaj `localhost`.

### Mac/Linux

Përdor skedarët `.sh`, p.sh. `bash nis-serverin.sh`. Herën e parë `nis-klientin.sh` e shkarkon JavaFX, prandaj duhet internet.

### Eclipse dhe VS Code

Hap dosjen kryesore, jo vetëm dosjen e një studenti.

- **Eclipse:** File > Import > Existing Projects into Workspace. Pastaj nis `Serveri` dhe më pas `Klienti`.
- **VS Code:** instalo *Extension Pack for Java* dhe hap dosjen. Nëse mungon `.vscode/launch.json`, nis `ServerMain.java` dhe `ClientMain.java` me **Run**.

## Llogaritë e testimit

Krijohen vetë në nisjen e parë, bashkë me disa provime shembull.

| Përdoruesi | Fjalëkalimi | Roli |
|---|---|---|
| `admin` | `admin123` | Administrata |
| `student01` deri `student40` | `student123` | Student |

Këto llogari janë vetëm për demonstrim.

## Testet

| Skripti | Dosja | Çka kontrollon | Duhet serveri? |
|---|---|---|---|
| `testi-rrjetit` | Studenti 1 | komanda të pavlefshme, veprime të paautorizuara, shkëputje | Po |
| `testi-30-studente` | Studenti 2 | 30 studentë njëkohësisht për 20 vende: pranohen 20, refuzohen 10 | Po |
| `demo-gara-kritike` | Studenti 2 | krahason regjistrimin pa sinkronizim dhe me sinkronizim | Jo |
| `testi-funksional` | Studenti 3 | procesin e plotë, me 29 kontrolle | Po |

## Si shmanget mbingarkimi i provimit

1. Çdo provim ka një `Semaphore` me aq leje sa vende të lira. `tryAcquire()` e merr vendin në një hap atomik.
2. Regjistrimi ruhet në një transaksion. Nëse ruajtja dështon, bëhet rollback dhe leja kthehet.
3. Databaza ka kufizimet e veta: `CHECK (registered BETWEEN 0 AND capacity)` dhe `UNIQUE (exam_id, student_id)`.

## Siguria

- Fjalëkalimet e përdoruesve ruhen si hash PBKDF2 me salt.
- Rolet kontrollohen në server për çdo kërkesë.
- Pas 5 fjalëkalimeve të gabuara kyçja bllokohet përkohësisht.
- Kufizim: komunikimi TCP nuk është i enkriptuar. Për përdorim real do të duhej TLS.

## Ndryshimi i kodit

Mbyll serverin dhe klientët, pastaj nis `nderto.bat` (Mac/Linux: `bash nderto.sh`). Skripti kompilon kodin dhe e kopjon `provimet.jar` në `lib` të të tri dosjeve.

Porti dhe numri maksimal i klientëve ndryshohen në `Studenti1-Serveri-Networking/server.properties`. Për ta filluar databazën nga zeroja, ndale serverin dhe fshi dosjen `data`.
