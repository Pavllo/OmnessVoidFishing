# OmnessVoidFishing

Paper plugin (Minecraft 26.4.1, Java 25) za Skyblock server OmnessEmpire. S vlasnikom razgovaraj na hrvatskom. Kod, naredbe, ključevi i ID-jevi su na engleskom.

## Početak sesije

Pročitaj ovu datoteku i `STATUS.md`, provjeri granu i radno stablo, pa otvori samo ono što zadatak traži. Ne učitavaj cijeli repo, slike, ZIP-ove ni logove.

## Novi zadatak

1. Odmah upiši cilj u `STATUS.md` i zadrži nedovršene stavke.
2. Osvježi ga nakon svake cjeline i prije kraja: što je napravljeno, što nije, što je provjereno, prvi sljedeći korak. Najviše 120 riječi, stari podaci se prepisuju.
3. Commitaj i pushaj na radnu granu kod zajedno sa `STATUS.md`. U `main` spaja vlasnik.

Ne spremaj tokene, ključeve, osobne putanje ni razgovore.

## Naredbe

- Build, testovi i simulacija: `./gradlew clean build simulateEconomy` (treba JDK 25)
- Osvježi isporuku nakon testova: `./gradlew dist`
- Test uživo: `tools/livetest/run.sh` (nakon builda; treba `run/paper.jar` i prihvaćen `run/eula.txt`). Mrežni klijent igra na pravom Paperu.
- Resource pack izvori: `python3 tools/make_pack_assets.py`

## Gdje je što

- Pravila i odluke: `docs/gameplay.md`; vrijednosti: `src/main/resources/balance.yml`
- `core/`: ekonomija, ulov i slagalice bez Bukkit tipova (osim čitanja YAML-a)
- `storage/`: JSON, SQLite, migracija; `game/`: pecanje, štap, otoci, čestice; `gui/`; `command/`
- Tekstovi: `lang/`, stil: `theme.yml`. Svaki novi ključ ide u oba jezika.

## Pravila koda

- Promjene salda idu samo kroz `Economy` i `Loot`, zatim `Players.save` ili `touch`.
- Promjena igrača i otoka zajedno: `Players.save(player, island)`.
- Paket se nikad ne pretpostavlja: custom izgled samo kroz `Visuals.textures/animations(player)`.
