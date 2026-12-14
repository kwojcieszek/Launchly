# Launchly

Lokalny ekran główny dla Androida 9–16 (minSdk 28, targetSdk 36). Wyświetla aplikacje wybrane przez administratora. Nadaje się do skonfigurowania telefonu służbowego, tabletu lub terminala. Android decyduje, jakie ograniczenia może nałożyć zwykły launcher oraz kontroler urządzenia.

## Pierwsze użycie

1. Zainstaluj APK i otwórz Launchly. Na nowej instalacji aktywny jest szablon **Dla seniorów**. Zawiera duże kafelki dostępnych aplikacji i dolny pasek z telefonem i SMS-ami. Aktualizacja zachowuje dotychczasową konfigurację.
2. Przytrzymaj ikonę suwaków w prawym górnym rogu. Ustaw i potwierdź PIN (4–12 cyfr) albo wybierz **Kontynuuj bez PIN-u**. Bez kodu każda osoba z dostępem do urządzenia może zmienić ustawienia. W sekcji **Bezpieczeństwo** można później ustawić, zmienić lub usunąć PIN. Pierwszą konfigurację wykonaj przed przekazaniem terminala użytkownikowi.
3. W **Aplikacjach → Wszystkie** wybierz pakiet, ewentualnie nadaj nazwę i włącz **Na ekranie głównym**. Zakładka **Wybrane** pokazuje tylko pozycje wybrane do siatki lub dolnego paska. Sam autostart nie dodaje aplikacji do tej listy. Wyszukiwanie działa w obu zakładkach. W **Kolejności ikon** przytrzymaj i przeciągnij wiersz lub użyj strzałek. Zmiany zapisują się automatycznie.
4. W **Ustawieniach systemowych** wybierz Launchly jako domyślny ekran główny. HOME wraca do siatki. Jeśli PIN jest włączony, kolejne wejście do panelu wymaga podania kodu.
5. Autostart jest niezależny od widoczności. Włącz go przy wybranych pakietach, ustaw opóźnienia, a następnie sprawdź kolejkę w **Autostarcie**.

## Ekran główny

- **Odblokuj** w lewym górnym rogu włącza edycję po podaniu PIN-u, jeśli kod jest ustawiony. Podczas weryfikacji widoczny jest wskaźnik postępu. Przytrzymaj ikonę i przeciągnij ją w inne miejsce, także z siatki na dolny pasek lub odwrotnie. Stuknięcie ikony w trybie edycji otwiera listę dostępnych przesunięć. **Gotowe**, Wstecz, HOME i opuszczenie ekranu kończą edycję. Kolejność zapisuje się po każdej zmianie.
- W **Aplikacjach** można włączyć dla wybranego pakietu opcję **Dolny pasek**. Pasek pozostaje na miejscu podczas przewijania siatki. Jeśli ikony się nie mieszczą, można przewijać go w poziomie. Pusty pasek pojawia się tylko w trybie edycji.
- **Szablony** pozwalają wybrać układ **Dla seniorów**, **Klasyczny** lub **Kompaktowy**. Przed zastosowaniem sprawdź listę aplikacji w oknie potwierdzenia. Wybór szablonu przywraca kolory motywu i usuwa tapetę z profilu. Zachowuje aliasy, aktywne aplikacje i kolejkę autostartu.
- W **Języku** wybierz **Automatycznie**, polski, angielski, niemiecki lub ukraiński. Na Androidzie 13 i nowszym wybór jest wspólny z ustawieniami języka aplikacji w Androidzie. Tryb automatyczny korzysta z preferowanych języków urządzenia. Jeśli żaden nie jest obsługiwany, używany jest angielski. Nazwy zewnętrznych aplikacji mogą pochodzić z systemu. Własne podpisy mają pierwszeństwo.

## Kompilacja

Otwórz w Android Studio ten katalog, czyli `src`. Projekt korzysta z Javy 17, układów XML, AndroidX Activity, RecyclerView, Core SplashScreen i biblioteki Gson. Kod aplikacji nie zawiera Kotlina ani Compose. AndroidX może przechodnio dostarczyć środowisko uruchomieniowe Kotlina.

- Zainstaluj Android SDK Platform 36, Build Tools 36.0.0 i Platform Tools. Wskaż SDK przez `ANDROID_HOME` lub lokalny, pomijany przez Git plik `local.properties`.
- Użyj dołączonego Gradle Wrapper 9.1.0 i AGP 9.0.1. Do uruchomienia wrappera użyj JDK 17+ (sprawdzono z JDK 21). Plik `gradle/gradle-daemon-jvm.properties` wskazuje JetBrains JDK 25 dla demona Gradle. Gradle może go automatycznie pobrać.
- Pierwsze pobranie narzędzi i zależności wymaga połączenia z repozytoriami. Po zapełnieniu cache można dodać `--offline`. Zainstalowana aplikacja nie wymaga Internetu.

W PowerShell z katalogu `src` uruchom

```powershell
.\gradlew.bat assembleDebug test lintDebug assembleRelease
```

Na macOS i Linuksie użyj `sh gradlew assembleDebug test lintDebug assembleRelease`.

| Wynik | Ścieżka |
| --- | --- |
| APK testowy | `app/build/outputs/apk/debug/app-debug.apk` |
| APK do podpisania | `app/build/outputs/apk/release/app-release-unsigned.apk` |
| Raport JUnit | `app/build/reports/tests/testDebugUnitTest/index.html` |
| Raport Android Lint | `app/build/reports/lint-results-debug.html` |

## Weryfikacja

Wersję 1.1.1 zbudowano w wariantach debug i release. Przeszło 26 testów JVM. Lint zgłosił 0 błędów i 8 ostrzeżeń o dostępnych aktualizacjach, odświeżaniu list i strukturze widoków. Na emulatorze Androida 16 sprawdzono start z szablonem dla seniorów, układ pionowy i poziomy, przenoszenie ikon między siatką a paskiem, zmianę języka i szablonu oraz komunikat w trakcie weryfikacji PIN-u. We wcześniejszych testach potwierdzono zachowanie PIN-u po aktualizacji z 1.0.0, dostęp bez kodu, ustawianie i usuwanie PIN-u, odrzucenie trzech cyfr oraz odblokowanie czterocyfrowym kodem zaczynającym się od zera. W wersji 1.0.0 sprawdzono również widoczność i przeciąganie ikon, uruchomienie aplikacji, HOME, restart z autostartem, obrót oraz eksport i ponowny import JSON.

Przed wdrożeniem wymagane są podpis produkcyjny i testy na docelowych modelach. Tryb Device Owner nie był testowany na zarządzanym urządzeniu.

## Dalsza dokumentacja

- [Architektura i cykl życia](ARCHITECTURE.md)
- [Format JSON, ograniczenia i wartości domyślne](CONFIGURATION.md)
- [Instalacja, tryb kiosku i testy odbiorcze](DEPLOYMENT.md)
- [Historia zmian](CHANGELOG.md)
