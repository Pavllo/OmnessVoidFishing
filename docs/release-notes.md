<!-- Tekst izdanja na GitHubu. Verziju i SHA-1 u vitičastim zagradama popunjava .github/workflows/release.yml. -->
Prvo izdanje. Void pecanje za Skyblock: 12 enchanta, 8 izazova, ekonomija, otočno vitlo i hologram iznad mola, na hrvatskom i engleskom.

## Datoteke

| Datoteka | Čemu služi |
|---|---|
| `OmnessVoidFishing-{version}.jar` | plugin |
| `OmnessVoidFishing-ResourcePack-{version}.zip` | neobavezne ikone i animirani štap |

## Što treba

- Paper 26.4.1 (build 94, beta kanal)
- Java 25
- Drugi pluginovi nisu potrebni.

## Instalacija

1. Stavi JAR u `plugins/` i pokreni server.
2. Stani na otok: `/vf admin island create test`
3. Stani na rub mola i okreni se prema voidu: `/vf admin dock set test`
4. Uzmi štap kroz `/vf`, zabaci u void i povuci na znak ❗.

Ispod mola mora biti barem 10 praznih blokova. Sve naredbe i postavke su u [uputama za administratora](https://github.com/Pavllo/OmnessVoidFishing/blob/v{version}/docs/admin-guide.md).

## Ako već imaš raniji JAR

Ugasi server, zamijeni JAR i preimenuj `lang/` i `theme.yml` u mapi `plugins/OmnessVoidFishing/`, inače ostaju stari tekstovi i boje. Podaci igrača ostaju.

## Resource pack

Ne moraš ga nigdje postavljati. U `config.yml` upiši:

```yaml
resource-pack:
  url: 'https://github.com/Pavllo/OmnessVoidFishing/releases/download/v{version}/OmnessVoidFishing-ResourcePack-{version}.zip'
  sha1: '{sha1}'
```

Zatim pokreni `/vf admin reload` i `/vf admin visuals full`.

## Provjereno

Prolazi 57 automatiziranih testova i 123 provjere s botovima na pravom Paper serveru, a izgled je pregledan u Minecraftu 26.4.1. Zvuk i osjećaj igre s pravim igračima još nisu isprobani.
