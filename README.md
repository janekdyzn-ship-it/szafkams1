# szafkams – garderoba kostiumów (Paper 1.21.1, Java 21)

## Budowanie JAR
Wymagane: JDK 21 + Maven.  
`mvn clean package` (albo `build.bat` / `./build.sh`) → `target/szafkams.jar` → wrzuć do `plugins/`.

Bez instalowania czegokolwiek: wrzuć projekt na GitHuba – workflow `.github/workflows/build.yml`
zbuduje JAR (zakładka *Actions* → artefakt `szafkams`).

## Komendy
| Komenda | Opis |
|---|---|
| `/szafa` (`/garderoba`) | Otwiera garderobę |
| `/aszafa dajkostium <nazwa> <czas> [gracz]` | Daje kostium na czas (`30m`, `12h`, `7d`, `1d12h`). Gdy gracz już go ma – czas jest dodawany. Bez gracza: dla siebie. Działa też na graczy offline (z cache serwera). |
| `/aszafa dajodlamek [gracz] [ilość]` | Daje odłamek |
| `/aszafa ustawodlamek` | Ustawia przedmiot z ręki jako wygląd odłamka |
| `/aszafa reload` | Przeładowuje config.yml, messages.yml, shard.yml |

Permisja: `szafkams.admin` (domyślnie OP) dla wszystkich `/aszafa`.

## Menu
- **LPM** na kostium – załóż / zdejmij.
- **PPM** na kostium – przedłuż odłamkiem (odłamek jest szukany w ekwipunku, zużywa się 1 szt.).
- Przycisk „Zdejmij kostium” na dole, strzałki stron gdy kostiumów jest dużo.
- Wszystkie kliknięcia/przeciągania w menu są blokowane.

## Zasady działania
- Czas to bezwzględny timestamp → płynie także offline. Wygasły kostium jest zdejmowany co sekundę (online) i przy wejściu na serwer.
- Wygasłego kostiumu nie da się założyć ani przedłużyć.
- Odłamek ma w PersistentDataContainer tajny token (`plugins/szafkams/shard.yml`) – zwykły przedmiot o tej samej nazwie/lore nie zadziała.
- Dane: `plugins/szafkams/data/<uuid>.yml`, zapis atomowy (plik tymczasowy + move); uszkodzony plik jest odkładany jako `.corrupt-…`.

## Konfiguracja
`config.yml` – kostiumy (nazwa, materiał, opis), czas z odłamka, wygląd odłamka, GUI.  
`messages.yml` – wszystkie komunikaty po polsku.

Kostiumy są stanem „aktywny/nieaktywny” – efekty z opisów (perki, SHIFT x3 itd.) to tylko tekst; plugin ich nie implementuje.
