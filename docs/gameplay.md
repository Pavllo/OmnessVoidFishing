# Pravila igre i trajne odluke

Brojke žive u `src/main/resources/balance.yml`. Ovdje su samo pravila koja se iz njih ne vide.

## Pecanje

- Udica se zaustavlja `fishing.depth` blokova ispod mola tako što se zakači za nevidljivi TextDisplay. Klijent zato vidi stvarni položaj udice i uzicu.
- Klijent prekida uzicu na 32 bloka, pa je domet najviše 30.
- Faze: let → čekanje → znak ❗ → povlačenje. Prerano ili prekasno povlačenje gubi ulov i niz.
- Zelena zona u action baru označava precizno povlačenje. Daje dodatnu šansu za Krhotine i bez enchanta.
- Igrač ima jedan zabačaj i jedan izazov. Smrt, teleport, promjena štapa, udaljavanje i izlazak prekidaju zabačaj bez nagrade.
- Poseban ulov dolazi samo za otključani enchant. Bez njih njegova težina prelazi na novac i materijale.
- Štap izvan voida radi kao običan. Obični štapovi i pecanje u vodi se ne mijenjaju.

## Štap

Napredak je na računu igrača, a predmet nosi samo oznaku. Zamjena kroz `/vf` izdaje novu oznaku i stari štap prestaje raditi. Štap se ne može preraditi ni spaliti kao gorivo.

## Valute

- Krune: novčani ulov, prodaja, izazovi i vitlo. Krhotine: samo aktivno pecanje i izazovi.
- Predmeti idu u virtualno skladište, ne u inventar. Dijelovi za vitlo ne prodaju se.

## Izazovi

- Vrijeme teče od trenutka kad je prozor prikazan. Kod kapsule teče tek nakon prikaza slijeda.
- Istek, zatvaranje i prekid veze završavaju izazov s onim što je već zarađeno: sef daje otvorene trećine, ćelija trenutačnu vrijednost, ostali ništa.
- Prikazani rizik Preopterećenja je stvarna šansa pucanja na idućem pulsu.
- Nasilni pad servera usred izazova gubi taj izazov.
- Riješena karta postavlja ✖ kraj mola, vidljiv samo tom igraču i bez čestica. Broj pokušaja i vrijeme su ograničeni.

## Vitlo

- Okvir, kalem i motor pokreću razinu I. Tri osobna zadatka jamče dijelove motora, a Strujna udica ih daje brže.
- Razina II traži industrijski motor. Ispada samo iz Strujne udice II ili više i ne prodaje se.
- Zarada ide u otočnu blagajnu. Bilo koji član je preuzima u svoj novčanik.
- Radi dok je barem jedan član na otoku. Broj članova ne mijenja zaradu, a ugašen server ne donosi ništa.

## Podaci

- JSON je zadan: jedna datoteka po igraču i otoku. Promjene igrača i otoka zajedno idu kroz dnevnik koji se ponavlja nakon prekida.
- Običan ulov sprema se u idućem automatskom spremanju, a kupnje, prodaje i izazovi odmah.
- Oštećeni podaci nikad ne postaju prazan novčanik: datoteka se čuva, a igrač ne može igrati dok je administrator ne popravi.
