# Resource pack

Opcionalan je. Sadrži 12 ikona enchanta, Void Rod i animacije, u formatu 104.0 za Minecraft 26.4.1.
Igrač koji ga odbije ili ne uspije preuzeti igra dalje s vanilla izgledom.

## Samostalni paket

1. Iz opisa [zadnjeg izdanja](https://github.com/Pavllo/OmnessVoidFishing/releases/latest) kopiraj poveznicu na ZIP i SHA-1 u `config.yml`, pod `resource-pack.url` i `resource-pack.sha1`.
2. Pokreni `/vf admin reload`, zatim `/vf admin visuals full`.

Ako nešto nedostaje, naredba kaže točno što.

Ako mijenjaš paket, izgradi ga s `./gradlew resourcePack`, postavi ZIP iz `build/libs/` na hosting s izravnom HTTPS poveznicom i upiši novi SHA-1: `shasum OmnessVoidFishing-ResourcePack-1.0.0.zip`.

## Server već ima svoj paket

1. Kopiraj mapu `assets/omnessvoidfishing/` iz našeg ZIP-a u svoj paket.
2. Kopiraj `assets/minecraft/items/fishing_rod.json`. Ako tu datoteku već imaš, u nju prenesi dva `select` slučaja: `omness_void_rod` i `omness_void_rod_vanilla`, a svoj model ostavi kao `fallback`.
3. Zadrži svoj `pack.mcmeta`. Mora podržavati format 104.
4. U `config.yml` postavi `included-in-server-pack: true`, pa `/vf admin reload` i `/vf admin visuals full`.

Plugin tada ne šalje ništa, nego čeka da igrač učita serverov paket.

## Dobro je znati

- `custom-textures` i `custom-animations` rade i zasebno. Animacije bez tekstura pomiču vanilla štap.
- Uz učitan paket ni običan štap nema kratki trzaj ruke pri zamjeni predmeta. To je potrebno za glatke animacije.
- Ikone se u ZIP kopiraju iz `gui_64/`. Ostalo generira `python3 tools/make_pack_assets.py`.
