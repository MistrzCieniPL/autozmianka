# ShadowTale AutoZmianka 1.1 (Fabric, Minecraft 1.21.4)

## Budowanie
JDK 21 + Gradle 8.11+ (albo GitHub Actions – patrz build.yml). Wynik: `build/libs/AutoZmianka-1.1.jar`
(do folderu `mods` razem z Fabric API dla 1.21.4).

## Obsługa
1. Klawisz **K** (zmiana w Sterowanie → AutoZmianka) poza GUI otwiera menu moda:
   zakładki Miecz / Hełm / Napierśnik / Nogawice / Buty, wybór bonusów i procentów, limit, raport, historia.
   - Miecz: ustawiasz wymagany procent "Dodatkowe obrażenia".
   - Zbroja: zaznaczasz bonusy (kilka naraz) i dla każdego minimalny procent;
     tryb "wszystkie bonusy" / "dowolny bonus" przełączasz przyciskiem w prawym górnym rogu.
2. Otwórz serwerowe GUI zaczarowania (4 rzędy), włóż przedmiot do slotu 13.
   Mod sam rozpozna rodzaj przedmiotu i użyje ustawień dla tej kategorii.
3. Kliknij START w panelu po lewej (lub K). Stop: cel, limit, zamknięcie GUI, zmiana przedmiotu,
   brak odpowiedzi serwera, brak bonusów w lore albo komunikat o braku zmianek.

## Do dopasowania do serwera
- `Bonus.java` – fragmenty nazw bonusów szukane w lore slotu 11.
- `ItemCheck.java` – rozpoznawanie rodzaju przedmiotu (id przedmiotu lub nazwa).
- `AutoRoller.java` – czasy (SETTLE/SAME_VALUE/TIMEOUT/COOLDOWN) i słowa kluczowe braku zmianek.
