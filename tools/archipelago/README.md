# Olujni arhipelag

Generator originalne mape za tip igre The Bridges: četiri timska otoka, sredina, četiri runska otočića i mostovi koji izrastu naredbom. Mapa nije dio plugina za pecanje i ne sadrži plugin za samu igru.

## Izrada

```bash
JAVA_HOME=/putanja/do/jdk-25 tools/archipelago/run.sh
```

Treba Python 3, `zip`, JDK 25, `run/paper.jar` i prihvaćen `run/eula.txt`. Traje oko minute. Skripta složi mapu na privremenom Paper serveru, provjeri je, zapakira i još jednom provjeri ZIP na čistom serveru. Rezultat je u `run/archipelago/out/`: svijet i dvije WorldEdit datoteke (otoci, mostovi).

## Gdje je što

- `red.py`, `yellow.py`, `green.py`, `blue.py`: timski otoci; `center.py`: sredina i otočići; `bridges.py`; `sky.py`: oblaci
- `lib.py`: teren, rude, rudnik i zajednički oblici
- `finish.py`: naredbe i sadržaj škrinja
- `verify.py`, `check_package.py`, `leaks.py`: provjere

## Naredbe u svijetu

| Naredba | Što radi |
| --- | --- |
| `/function archipelago:bridges` | mostovi izrastu, oko 4 sekunde |
| `/function archipelago:bridges_off` | makne mostove za fazu pripreme |
| `/function archipelago:refill_chests` | ponovno napuni škrinje |

Točke stvaranja (smjer): crveni `0.5 101 -78.5` (0), žuti `79.5 101 0.5` (90), zeleni `0.5 101 79.5` (180), plavi `-78.5 101 0.5` (270).
