# ShadowTale AutoZmianka 1.0 (Fabric, Minecraft 1.21.4)

## Zmiany w tej aktualizacji roboczej
- Po osiągnięciu celu mod wysyła raport na czat i zamyka serwerowe GUI.
- Dodano eksport ostatniego raportu do JSON; pliki trafiają do `autozmianka-reports` w katalogu gry.
- Raport JSON zawiera datę, godzinę, przedmiot, cel, wynik, zużyte zmiany, liczbę prób, wyniki prób i status.

Uwaga: konfiguracja wielu bonusów dla hełmu, napierśnika, nogawic i butów oraz pełna przebudowa GUI nie są jeszcze zaimplementowane.

## Budowanie
Wymagane: JDK 21 i Gradle 8.11+ (albo skopiuj `gradlew`/`gradle/wrapper` z oficjalnego fabric-example-mod).

    gradle build

Gotowy plik: `build/libs/AutoZmianka-1.0.jar` -> do folderu `mods` (razem z Fabric API).
Jeśli Gradle nie znajdzie wersji Fabric API, zmień `fabric_version` w gradle.properties
na aktualną dla 1.21.4 (https://modrinth.com/mod/fabric-api/versions).

## Obsługa
1. Klawisz **K** (do zmiany w Sterowanie) – własne GUI: próg, limit, raport, historia.
2. Otwórz serwerowe GUI zaczarowania (4 rzędy), włóż miecz do slotu 13.
3. Panel po lewej: ustaw próg (-10..60%) i limit zmianek, kliknij START (albo K).
4. Mod klika slot 11, czeka na odpowiedź serwera, czyta % z lore, porównuje z progiem.
5. Stop: osiągnięty próg, limit, zamknięcie GUI, brak miecza, brak odpowiedzi serwera,
   brak % w lore albo komunikat serwera o braku zmianek.

## Do dopasowania do serwera
- `LoreParser.read` – bierze pierwszy `%` z lore slotu 11.
- `AutoRoller.onChat` – słowa kluczowe komunikatu o braku zmianek.
- Czasy: SETTLE_TICKS / TIMEOUT_TICKS / COOLDOWN_TICKS w `AutoRoller`.
