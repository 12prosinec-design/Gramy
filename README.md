# Gramy – kalkulačka cukru pre diabetikov

Android aplikácia, ktorá z hodnôt na obale (na 100 g) vypočíta, koľko cukru a sacharidov má vaša porcia – na gramy aj na kusy.

## Funkcie

- **Kalkulačka** – zadáte sacharidy a cukry na 100 g a porciu:
  - **na gramy** (napr. 80 g),
  - **na kusy** – z hmotnosti balenia a počtu kusov (alebo hmotnosti 1 kusu) vypočíta cukor na 1 kus aj na zjedené kusy.
- **Sacharidové jednotky (SJ)** – 1 SJ = 10 g (nastaviteľné na 12 g a pod.).
- **Glykemická záťaž** – ak zadáte glykemický index.
- **Koľko môžem zjesť?** – zadáte limit (g sacharidov, SJ alebo g cukru) a appka povie max. gramy / kusy. Vie použiť zvyšok denného limitu.
- **Skener čiarového kódu** – načíta hodnoty z databázy Open Food Facts (treba internet, hodnoty skontrolujte s obalom).
- **Uložené výrobky** – s vyhľadávaním a obľúbenými.
- **Denník** – jedlá za deň, súčet sacharidov/cukrov/SJ, denné limity, 7-dňový priemer.
- **Glykémia** – zápis meraní, farebné označenie mimo cieľového rozsahu, priemer, % v rozsahu, pripomienka pravidla 15 pri hypoglykémii.
- **Dexcom G6** – glykémia sa načíta automaticky z notifikácie Dexcom aplikácie (alebo z xDrip+): aktuálna hodnota s trendom, graf dňa, čas v rozsahu a vplyv každého jedla na glykémiu (pred jedlom → maximum do 2 h).
- **Do pumpy** – zaokrúhlené gramy sacharidov na zadanie do bolusového kalkulátora pumpy (napr. t:slim X2).
- **Orientačný výpočet inzulínu** (voliteľné) – podľa pomeru od lekára.
- **Export denníka** (CSV) – napr. pre diabetológa.

## Stiahnutie APK

Po každej zmene v `main` sa APK zostaví automaticky (GitHub Actions).
Hotový súbor **Gramy.apk** nájdete v sekcii **Releases** repozitára → najnovší build.

Inštalácia: stiahnite `Gramy.apk` do telefónu, otvorte ho a povoľte inštaláciu z neznámych zdrojov.
Novšie verzie sa inštalujú priamo cez staršiu – údaje zostanú zachované.

> Aplikácia nenahrádza rady lekára. Údaje sa ukladajú iba v telefóne.
