# SO1234 SHULKER SCANNER (Fabric, Minecraft 1.21.11)

## Budowanie JAR
A) Lokalnie (JDK 21, internet): `./gradlew build` (Windows: `gradlew.bat build`).
B) GitHub: wrzuć zawartość folderu do repozytorium (razem z `.github`), otwórz Actions -> build i pobierz artefakt.

Wynik: `build/libs/so1234-shulker-scanner-1.0.0.jar` (nie plik `-sources`).
Do `mods` włóż ten JAR oraz Fabric API 0.141.3+1.21.11.

## Obsługa
- Klawisz K otwiera panel (można zmienić w sterowaniu). START włącza skan.
- 6 "botów" to moduły w jednym kliencie. Każdy ma co szósty pas o szerokości 4 chunków (64 bloki) wzdłuż X.
- Skan jest pasywny: mod nie porusza postacią i nie otwiera pojemników.
- Ocena: otwórz shulker ręcznie. Do tego czasu ma "?". Ocena to stan z ostatniego otwarcia.
- RESET (dwa kliknięcia) czyści dane bieżącego serwera.
- Dane: `config/so1234scanner/<adres>.json`.
- Sprawdź regulamin serwera, czy takie mody są dozwolone.
