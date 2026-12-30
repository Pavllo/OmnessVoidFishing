# Upute za administratora

Prava: `omnessvoidfishing.use` (svi) i `omnessvoidfishing.admin` (operatori).

## Naredbe

| Naredba | Što radi |
|---|---|
| `/vf` | izbornik |
| `/vf lang hr\|en` | jezik igrača |
| `/vf admin island create <id> [polumjer]` | otok oko tebe, zadano 50 blokova u svaku stranu |
| `/vf admin island list`, `info <id>` | popis i spremljene koordinate |
| `/vf admin island owner\|addmember\|removemember <id> <igrač>` | vlasništvo i članovi; novi član mora biti na serveru |
| `/vf admin island delete <id> confirm` | trajno briše otok, vitlo i blagajnu |
| `/vf admin dock set <id> [polumjer]` | mol i područje pecanja gdje stojiš; gledaj prema voidu |
| `/vf admin dock public <id> true\|false` | smiju li pecati i oni koji nisu članovi |
| `/vf admin area pos1`, `pos2`, `set <id>` | ručno područje; mora sezati do dubine udice |
| `/vf admin visuals vanilla\|full` | izgled |
| `/vf admin give <igrač> crowns\|shards\|<predmet> <količina>` | za testiranje |
| `/vf admin enchant <igrač> <enchant> <level>` | za testiranje |
| `/vf admin catch <igrač> <enchant>` | sljedeći ulov pokreće taj izazov |
| `/vf admin backup` | backup u `plugins/OmnessVoidFishing/backups/` |
| `/vf admin migrate sqlite` | prijenos podataka u SQLite |
| `/vf admin reload` | ponovno učitava YAML; uz grešku ostaje stara konfiguracija |

Smjer u kojem gledaš pri `dock set` određuje gdje se pojavljuje ✖ s karte.

## Datoteke

- `config.yml`: jezik, pohrana, dubina i domet, izgled, hologram, resource pack
- `balance.yml`: cijene, težine, šanse, trajanja i vitlo
- `theme.yml`: prefiks i četiri boje cijelog plugina; `accent` mijenja glavnu boju svugdje, pa i u prefiksu
- `lang/hr.yml`, `lang/en.yml`: tekstovi; u chatu je jedan red obična poruka, a više redova blok s naslovom

Postojeće datoteke imaju prednost pred onima iz novog JAR-a. Za nove tekstove i boje nakon nadogradnje preimenuj `lang/` i `theme.yml`, pa pokreni `/vf admin reload`.

Težina `special` i svi iznosi mijenjaju ekonomiju. Provjeri ih s `./gradlew simulateEconomy` nakon izmjene u `src/main/resources/balance.yml`.

## Hologram

Iznad svakog mola stoji hologram s Krunama, Krhotinama i brojem ulova. Svaki igrač vidi samo svoj, na svom jeziku.

- Pomiče se zajedno s molom: `/vf admin dock set <id>`.
- `config.yml`: `hologram.enabled` ga gasi, a `hologram.height` je visina iznad mola u blokovima.
- Tekst je `hologram` u `lang/`. Dostupno: `<player>`, `<crowns>`, `<shards>`, `<catches>`.

## Backup i povratak

Backup sadrži podatke, ali ne i YAML konfiguraciju. Povratak:

1. Ugasi server.
2. Preimenuj mapu `data/` u `data-old/` i napravi praznu `data/`.
3. Kopiraj **sadržaj** odabranog backupa u `data/`.
4. U `config.yml` postavi `storage.type` na vrstu iz naziva backupa: `json` ili `sqlite`.
5. Pokreni server i provjeri novčanike. Tek tada obriši `data-old/`.

Povratak nakon prelaska na SQLite isti je postupak s JSON backupom koji je migracija napravila. Sve odigrano nakon tog backupa se gubi.

## SQLite

`/vf admin migrate sqlite` napravi backup, prenese podatke, usporedi broj zapisa, stanja valuta, vlasništvo i sadržaj, pa tek onda prebaci pohranu. Ako išta ne odgovara, JSON ostaje aktivan. Stare JSON datoteke ostaju na disku i više se ne koriste.

Sama promjena `storage.type` ne prebacuje postojeći server. Plugin ostaje na pohrani u kojoj su podaci i to zapiše u log.

## Oštećena datoteka

Ako se podaci igrača ne mogu pročitati, kopija ide u `data/corrupt/`, izvornik ostaje netaknut, a igrač dobiva poruku. Popravi ili vrati datoteku iz backupa pa neka se igrač ponovno spoji.
