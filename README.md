# OmnessVoidFishing

Void pecanje za Skyblock server OmnessEmpire: 12 enchanta, 8 GUI izazova, ekonomija, otočno vitlo, hologram iznad mola, hrvatski i engleski te opcionalni resource pack.

| | |
|---|---|
| Minecraft | Java Edition 26.4.1 |
| Server | Paper 26.4.1, build 94 (**beta** kanal) |
| Java | 25 |
| Ovisnosti | nijedna; ne trebaju Vault, baza ni Skyblock plugin |

Trenutačno stanje i što je provjereno: [STATUS.md](STATUS.md).

## Instalacija

1. Preuzmi JAR iz [zadnjeg izdanja](https://github.com/Pavllo/OmnessVoidFishing/releases/latest) ili sam izgradi projekt.
2. Stavi JAR u `plugins/` i pokreni server.
3. Postavi mol prema uputama ispod.

Resource pack nije potreban. U zadanom načinu igra se vanilla teksturama, uz uključene čestice.

## Prvi mol

Upisuje operator u igri:

1. Stani na otok: `/vf admin island create test`
2. Stani na rub mola i okreni se prema voidu: `/vf admin dock set test`
3. Uzmi štap: `/vf` → **Preuzmi Void Rod**
4. Zabaci u void, pričekaj ❗ i povuci desnim klikom.

Ispod mola mora biti barem 10 praznih blokova. Još jednog člana dodaješ s `/vf admin island addmember test <igrač>`.
Sve naredbe i postavke: [docs/admin-guide.md](docs/admin-guide.md).

## Izgled i prefiks

- Naše ikone, štap i animacije: `/vf admin visuals full`. Prvo podesi isporuku paketa: [docs/resource-pack.md](docs/resource-pack.md).
- Povratak na zadano: `/vf admin visuals vanilla`.
- Prefiks i četiri boje svih izbornika, poruka i holograma: `plugins/OmnessVoidFishing/theme.yml`, zatim `/vf admin reload`. Vrijedi za oba jezika.

## Build i testovi

Uz instaliran JDK 25:

```bash
./gradlew clean build simulateEconomy
```

JAR i resource pack ZIP nastaju u `build/libs/`. `./gradlew dist` ih nakon testova kopira u `dist/`. Simulacija ekonomije zapisuje se u [docs/economy-simulation.md](docs/economy-simulation.md).

Novo izdanje: povećaj `version` u `build.gradle.kts`, prepravi [docs/release-notes.md](docs/release-notes.md) i pokreni `./gradlew dist`. Kad to stigne na glavnu granu, GitHub sam objavi JAR i resource pack pod [Releases](https://github.com/Pavllo/OmnessVoidFishing/releases).

## Dokumentacija

- [docs/gameplay.md](docs/gameplay.md): pravila igre i trajne odluke
- [docs/admin-guide.md](docs/admin-guide.md): naredbe, konfiguracija, backup, SQLite
- [docs/resource-pack.md](docs/resource-pack.md): postavljanje ili spajanje paketa
- [CLAUDE.md](CLAUDE.md): upute za nastavak rada
