# ShadowTale AutoZmianka 1.2.1 (Fabric, Minecraft 1.21.4)

## Budowanie JAR

Projekt wymaga JDK 21 i Gradle 8.11.1. Najprościej: wypchnij projekt na GitHub i uruchom
workflow **Build AutoZmianka** w zakładce Actions. Po zakończeniu pobierz artefakt
`AutoZmianka-1.2.1` i umieść plik `.jar` z artefaktu w folderze `mods`.

Samo zmienienie rozszerzenia `.zip` na `.jar` NIE kompiluje moda.

## Bind

Domyślny bind: **K**. Powinien być widoczny w Ustawienia → Sterowanie → Przypisanie klawiszy
pod kategorią AutoZmianka. Można go zmienić w ustawieniach sterowania.

- Poza ekranami GUI: K otwiera konfigurator.
- W serwerowym GUI skrzyniowym 4-rzędowym: K uruchamia/zatrzymuje AutoRoller.

Wymagane: Fabric Loader 0.16.10+ oraz Fabric API dla Minecraft 1.21.4.
