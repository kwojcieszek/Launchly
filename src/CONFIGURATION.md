# Konfiguracja w wersji 2

Panel **Import i eksport** korzysta z systemowego wyboru dokumentu. Plik JSON jest zapisany w UTF-8. Zawiera nazwy pakietów, aliasy, ustawienia wyglądu i ewentualne obrazy. Plik nie jest szyfrowany. Chroń go tak, jak inne materiały organizacji. Importuj z zaufanego źródła, ponieważ zaimportowana lista może uruchomić aplikacje przy następnym starcie.

## Przykład

```json
{
  "version": 2,
  "template": "classic",
  "apps": [
    {"id": "com.google.android.deskclock", "alias": "Zegar", "visible": true, "dock": true},
    {"id": "com.google.android.calendar", "alias": "", "visible": true, "dock": false}
  ],
  "starts": [
    {"id": "com.google.android.deskclock", "delay": 1500, "enabled": true},
    {"id": "com.google.android.calendar", "delay": 3000, "enabled": false}
  ],
  "onBoot": true,
  "onFirst": false,
  "theme": "system",
  "icon": 64,
  "columns": 4,
  "spacing": 12,
  "radius": 20,
  "textSize": 14,
  "names": true,
  "foreground": "",
  "background": "",
  "wallpaper": "",
  "clock": true,
  "date": true,
  "status": true,
  "splash": false,
  "logo": "",
  "splashColor": "#10221F",
  "logoSize": 144,
  "duration": 1500
}
```

## Reguły

Eksport zapisuje `version` równe 2. Import akceptuje wersje 1 i 2. Profil w wersji 1 zachowuje wszystkie wpisy w siatce i nie dodaje skrótów z szablonów. Inna wersja, powtórzony klucz, błędny typ lub przekroczenie zakresu powoduje odrzucenie pliku. Pominięte ustawienia otrzymują wartości domyślne. Nieznane pola są ignorowane w granicach limitów struktury. Import zastępuje cały profil. Nie łączy go z istniejącymi wartościami.

| Pole | Dopuszczalna wartość | Domyślnie |
| --- | --- | --- |
| `template` | `senior`, `classic` lub `compact`. Wybór stylu przy imporcie nie dopisuje aplikacji | `classic` |
| `apps[].dock` | `true` wyświetla ikonę w dolnym pasku i wymaga `visible: true` | `false` |
| `apps`, `starts` | Tablice do 2000 pozycji każda, w kolejności wyświetlania i startu | Puste |
| `apps[].id`, `starts[].id` | Wymagana nazwa pakietu, do 255 znaków, unikalna w danej tablicy, bez `pl.launchly` | — |
| `apps[].alias` | Do 80 znaków bez znaków sterujących. Pusty ciąg zachowuje nazwę aplikacji | Pusty |
| `apps[].visible`, `starts[].enabled` | Wartość logiczna | `false` |
| `starts[].delay` | Liczba całkowita 0–3 600 000 ms | 0 |
| `onBoot`, `onFirst` | Po restarcie i przy pierwszym świeżym otwarciu HOME w procesie | `true`, `false` |
| `theme` | `system`, `light`, `dark` | `system` |
| `icon`, `columns` | 32–128 dp, 1–12 kolumn | 64, 4 |
| `spacing`, `radius` | 0–48 dp | 12, 20 |
| `textSize` | 10–32 sp | 14 |
| `names`, `clock`, `date`, `status` | Widoczność nazw, zegara, daty i paska stanu | `true` |
| `foreground`, `background` | Kolor `#RRGGBB` lub pusty ciąg dla koloru motywu | Puste |
| `splash` | Dodatkowy ekran po systemowym ekranie startowym | `false` |
| `splashColor` | Kolor `#RRGGBB` | `#10221F` |
| `logoSize`, `duration` | 32–320 dp, 100–15 000 ms | 144, 1500 |
| `logo`, `wallpaper` | Base64 bez prefiksu URI albo pusty ciąg | Logo Launchly i brak tapety |

Powyższe wartości domyślne dotyczą brakujących pól w pliku. Przy pierwszej instalacji lub resecie Launchly stosuje szablon `senior`, z dwiema kolumnami, ikonami 76 dp i tekstem 22 sp. Na szerokim, niskim ekranie ten układ mieści cztery kafelki w wierszu. Telefon i SMS trafiają na pasek, a kontakty, aparat, zdjęcia i kalendarz do siatki, jeśli zostały rozpoznane. Szablon klasyczny zachowuje przydział do paska. Kompaktowy przenosi wszystkie ikony do siatki. Kolejność w obrębie każdego obszaru odpowiada kolejności wpisów w `apps`. Język interfejsu jest ustawieniem urządzenia i nie podlega eksportowi.

Gdy miejsca jest mało, siatka ogranicza faktyczną liczbę kolumn i rozmiar ikony. Przy bardzo niskim oknie ukrywa sekcję zegara. Ustawienia administratora pozostają zapisane. Kolory jawne zastępują kolory motywu. Sprawdź kontrast po zmianie tapety.

## Autostart i przenoszenie

Opóźnienie pierwszej pozycji biegnie od gotowości HOME po dodatkowym ekranie startowym i skanowaniu. Następne liczą się od poprzedniego żądania, z odstępem technicznym co najmniej 250 ms. Czas głębokiego uśpienia nie wlicza się do odliczania. Oba wyzwalacze razem generują jedną kolejkę. Ukrycie ikony nie wyłącza autostartu. Wyłącz go oddzielnie albo usuń wpis z kolejki.

Niedostępny pakiet zachowuje swoją pozycję. Po jego zainstalowaniu i rozpoznaniu przez PackageManager ikona może wrócić bez kolejnego importu. Pakiety są identyfikowane nazwą, dlatego przed wdrożeniem zweryfikuj źródło oraz podpisy instalowanych aplikacji.

## Pliki i odzyskiwanie

- Limit importu wynosi 15 000 000 bajtów. Weryfikacja ogranicza głębokość do 6, liczbę wartości do 50 000 i liczbę kluczy obiektu do 64.
- PNG, JPEG i WebP mają limit 4 MiB na obraz i 12 000 pikseli na dłuższy bok. W pamięci wewnętrznej oryginały są zapisane pod kluczem SHA-256 w `files/images`. Lokalny `files/config.json` używa kluczy zamiast Base64.
- Błędny import nie zastępuje aktywnego profilu. Po błędzie odczytu lokalnej konfiguracji aplikacja zgłasza problem i używa bezpiecznych wartości początkowych z pustą siatką. Przywróć sprawdzony eksport przed edycją. Brak pliku obrazu powoduje użycie domyślnego logo lub koloru.
- Wybór dostępu bez kodu, PIN, sól, skrót, licznik prób, stan rozruchu, tryb kiosku i uprawnienia Device Owner nie są przenoszone. Reset przywraca domyślny profil i usuwa jego obrazy, zachowując bieżący sposób dostępu do panelu. Przed resetem lub wyborem dokumentu wyjdź z kiosku lub przypięcia.
