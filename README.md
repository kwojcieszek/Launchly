# Launchly

Launchly zastępuje ekran główny Androida prostą siatką wybranych aplikacji. Na telefonie seniora możesz ustawić duże kafelki kontaktów i zdjęć, a skróty do połączeń i SMS-ów przypiąć do dolnego paska. Na tablecie lub terminalu możesz pokazać tylko narzędzia potrzebne do pracy.

**Android 9 lub nowszy** · **Wersja 1.1.1** · Działa bez internetu · [Licencja MIT](LICENSE)

| Dla seniorów | Edycja układu | Ciemny motyw |
| :---: | :---: | :---: |
| [![Duże kafelki i dolny pasek z telefonem i SMS-ami](src/docs/screenshots/home.png)](src/docs/screenshots/home.png) | [![Przenoszenie ikon między siatką a dolnym paskiem](src/docs/screenshots/edit.png)](src/docs/screenshots/edit.png) | [![Ekran główny z ciemnym tłem i jasnymi podpisami](src/docs/screenshots/dark.png)](src/docs/screenshots/dark.png) |

<details>
<summary>Zobacz ekran główny w poziomie</summary>

![Cztery kafelki w jednym rzędzie i szeroki dolny pasek](src/docs/screenshots/landscape.png)

</details>

## Pierwsze uruchomienie

1. [Zbuduj i zainstaluj testową wersję aplikacji](#budowanie-i-instalacja), a następnie otwórz Launchly. Domyślny szablon **Dla seniorów** dobiera aplikacje dostępne na urządzeniu.
2. Przytrzymaj ikonę suwaków w prawym górnym rogu. Ustaw PIN (4–12 cyfr) albo wybierz **Kontynuuj bez PIN-u**. Bez kodu każdy użytkownik urządzenia może zmienić ustawienia.
3. Przejdź do **Aplikacje → Wszystkie** i wybierz, które ikony trafią na ekran główny lub dolny pasek. W zakładce **Wybrane** zobaczysz tylko aplikacje z tych dwóch miejsc.
4. Wybierz **Ustawienia systemowe → Wybierz domyślny ekran główny → Launchly**. Od tej pory przycisk lub gest HOME otworzy Launchly.

Aby zmienić kolejność, naciśnij **Odblokuj** w lewym górnym rogu i podaj PIN, jeśli został ustawiony. Przytrzymaj ikonę i przeciągnij ją w nowe miejsce albo stuknij ją, aby wybrać miejsce z listy. Zmiany zapisują się automatycznie. Naciśnij **Gotowe**, aby zakończyć edycję.

## Panel administratora

| Ustawienia | Wybrane aplikacje | Podgląd wyglądu |
| :---: | :---: | :---: |
| [![Panel administratora z listą ustawień](src/docs/screenshots/settings.png)](src/docs/screenshots/settings.png) | [![Zakładka Wybrane z czterema aplikacjami w siatce i dwiema na pasku](src/docs/screenshots/selected.png)](src/docs/screenshots/selected.png) | [![Podgląd kafelków i suwaki rozmiaru ikon, odstępów i tekstu](src/docs/screenshots/appearance.png)](src/docs/screenshots/appearance.png) |

*Zrzuty pochodzą z emulatora Androida 16. Panel administratora pokazano w kopii demonstracyjnej, ponieważ w standardowej aplikacji jest chroniony przed przechwytywaniem ekranu.*

- **Układ i wygląd** — wybierz szablon Dla seniorów, Klasyczny lub Kompaktowy. Dostosuj liczbę kolumn, rozmiar ikon, podpisy, tapetę i zegar.
- **Język** — domyślnie Launchly korzysta z preferencji językowych Androida. Możesz też wybrać polski, angielski, niemiecki lub ukraiński.
- **Autostart** — ustal kolejność i opóźnienia uruchamiania aplikacji po restarcie urządzenia. Jeśli Android ogranicza start w tle, Launchly czeka na powrót do ekranu głównego.
- **Import i eksport** — zapisz [konfigurację w pliku JSON](src/CONFIGURATION.md), aby odtworzyć układ na kolejnym urządzeniu.

> **Tryb kiosku** wymaga zarządzanego urządzenia z rolą Device Owner dla Launchly i ustawionego PIN-u. W zwykłym trybie ukrycie ikony nie blokuje dostępu do aplikacji przez inne funkcje Androida. Zobacz [instrukcję wdrożenia](src/DEPLOYMENT.md).

## Budowanie i instalacja

W Android Studio otwórz katalog [`src`](src). Do uruchomienia dołączonego Gradle Wrappera potrzebujesz JDK 17 lub nowszego. Zainstaluj Android SDK Platform 36, Build Tools 36.0.0 i Platform Tools. Wskaż lokalizację SDK w `ANDROID_HOME` lub `src/local.properties`.

Z katalogu głównego repozytorium zbuduj APK, uruchom testy i sprawdź kod narzędziem Android Lint.

**Windows (PowerShell)**

```powershell
Set-Location src
.\gradlew.bat assembleDebug test lintDebug
```

**Linux i macOS**

```sh
cd src
./gradlew assembleDebug test lintDebug
```

Podłącz urządzenie z włączonym debugowaniem USB lub uruchom emulator. Zainstaluj aplikację poniższym poleceniem z katalogu `src`.

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Wariant produkcyjny wymaga podpisania APK. [Przewodnik techniczny](src/README.md) opisuje konfigurację Gradle, warianty kompilacji i lokalizacje raportów.

## Dokumentacja

- [Instalacja, tryb kiosku i testy na urządzeniu](src/DEPLOYMENT.md)
- [Format konfiguracji JSON i przykładowe ustawienia](src/CONFIGURATION.md)
- [Architektura aplikacji i cykl życia](src/ARCHITECTURE.md)
- [Historia zmian](src/CHANGELOG.md)
