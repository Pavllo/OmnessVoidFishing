# Simulacija ekonomije

Generira `./gradlew simulateEconomy` iz `balance.yml`, istim klasama kojima se koristi plugin.

| 400 solo igrača | 10% | medijan | 90% | raspon |
|---|---|---|---|---|
| Prvi enchant (min) | 9 | 12 | 17 | 6–25 |
| Prvo vitlo (h) | 5.7 | 5.7 | 6.1 | 2.9–6.2 |
| Krune na sat, s vrijednošću materijala | 5208 | 5643 | 6395 | 5005–7144 |
| Krune na sat, samo novac | 3155 | 3620 | 4439 | 2963–5222 |
| Ulova na sat | 411 | 434 | 438 | 403–442 |

Početno vitlo: 560 Kruna/h = **9.9%** aktivne satnice. Aktivna satnica uključuje prodaju svih materijala.

## Pretpostavke

- Zabačaj 1700 ms, čekanje 2200–5200 ms, ponovni zabačaj 900 ms, 12% vremena izvan pecanja.
- Preciznih povlačenja 30–65%, propuštenih ulova 4%, riješenih izazova 55–90%, trajanje izazova 13 s.
- Igrač prvo uzme 2–6 enchanta, zatim štedi za vitlo. Materijale potrebne za vitlo ne prodaje.
- Procjenitelj se ne kocka, a Preopterećenje se isplaćuje na zadnjem sigurnom pulsu.
- Industrijski motor se ne računa. Sjeme generatora: 20261230.

Ovo je model, a ne mjerenje stvarnih igrača.
