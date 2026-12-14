# Instalacja i eksploatacja

## Wariant standardowy

1. Wybierz właściwe urządzenie, sprawdzając `adb devices`. Dla instalacji testowej użyj z katalogu `src`

   ```text
   adb -s SERIAL install -r app/build/outputs/apk/debug/app-debug.apk
   adb -s SERIAL shell am start -n pl.launchly/.ui.launcher.LauncherActivity
   ```

2. Ustaw PIN administratora (4–12 cyfr) lub wybierz **Kontynuuj bez PIN-u**. Skonfiguruj aplikacje i przetestuj autostart. Przejdź do **Ustawienia systemowe → Wybierz domyślny ekran główny** i wybierz Launchly. Na części urządzeń opcja znajduje się w ustawieniach aplikacji domyślnych Androida.
3. Naciśnij HOME z innej aplikacji i ponownie uruchom urządzenie. Jeśli urządzenie jest chronione blokadą ekranu, odblokuj je po uruchomieniu. BOOT_COMPLETED może zostać opóźniony lub niedostarczony np. po wymuszonym zatrzymaniu. Launchly sprawdza także licznik rozruchów przy wejściu do HOME.
4. Aby zrezygnować z Launchly, wybierz inny ekran główny w ustawieniach Androida.

W tym wariancie filtr ikon działa wyłącznie w Launchly. Użytkownik może otworzyć ustawienia, panel powiadomień i inne aplikacje przez funkcje Androida. Ukrycie paska stanu jest preferencją wyglądu. **Bezpieczeństwo → Przypnij ekran** wywołuje opcjonalne przypięcie systemowe. Może wymagać potwierdzenia, ograniczać przełączanie do innych aplikacji i daje się zakończyć gestem lub kombinacją klawiszy przewidzianą przez system.

## Kiosk dla urządzeń firmowych

Pełny wariant wymaga, aby pakiet `pl.launchly` był kontrolerem DPC z rolą Device Owner. Samo aktywowanie administratora urządzenia nie przyznaje tej roli. Na terminalu mającym już innego Device Owner uzgodnij polityki z administratorem floty. Aplikacja nie przejmuje zarządzania od istniejącego DPC.

### Przygotowanie stanowiska testowego

Nadanie roli jest trwałą zmianą zarządzania całym urządzeniem. Stosuj tę procedurę tylko na własnym, dedykowanym urządzeniu laboratoryjnym, które można przywrócić do ustawień fabrycznych. Użyj świeżego urządzenia bez kont i innych użytkowników lub profili. Niektóre wersje Androida i polityki producenta odrzucają konfigurację przez ADB. Przed nadaniem roli przygotuj procedurę odzyskiwania i bezpieczną kopię PIN.

Po instalacji i pierwszej konfiguracji uprawniony administrator może użyć [procedury testowej Android Enterprise](https://developer.android.com/work/dpc/dedicated-devices/cookbook) z odbiornikiem tego projektu

```text
adb -s SERIAL shell dpm set-device-owner pl.launchly/.receivers.AdminReceiver
adb -s SERIAL shell dumpsys device_policy
```

Produkcja wymaga zatwierdzonego procesu rejestracji firmowej, właściwego podpisu i testów na wybranym obrazie systemu. Projekt nie dostarcza serwera EMM ani automatycznego procesu rejestracji przez QR.

### Włączenie i wyjście

1. Zarządzany kiosk wymaga PIN-u, który można usunąć dopiero po wyłączeniu kiosku. Upewnij się, że działają PIN, HOME i długie przytrzymanie przycisku ustawień. Zapisz eksport konfiguracji w bezpiecznym miejscu.
2. Przejrzyj **wszystkie widoczne aplikacje i aktywne wpisy autostartu**. Obie grupy są dopuszczane w kiosku. Usuń z nich ustawienia systemowe, alternatywne launchery i aplikacje pozwalające na niepożądany dostęp. Zweryfikuj także funkcje udostępniania i linki wewnątrz dopuszczonych aplikacji.
3. W **Bezpieczeństwie** sprawdź status Device Owner, wybierz **Włącz kiosk** i potwierdź. Po powrocie do HOME kontroler ustawia trwały ekran główny, listę pakietów i funkcję HOME w Lock Task. Nie włącza funkcji powiadomień ani ostatnich aplikacji. Od API 30 ustawia też blokadę startu niedozwolonych aktywności w bieżącym zadaniu. Po zmianie listy zasady są synchronizowane przy powrocie do HOME.
4. W celu wyjścia naciśnij HOME, przytrzymaj suwaki, podaj PIN i wybierz **Bezpieczeństwo → Wyłącz kiosk**. Launchly kończy Lock Task, czyści swoją trwałą preferencję HOME i listę pakietów. Rola Device Owner pozostaje nadana. Przed wycofaniem terminala zastosuj zatwierdzoną procedurę usunięcia zarządzania. Może wymagać resetu urządzenia.
5. Przy utracie PIN nie ma kodu serwisowego. Nie usuwaj danych aplikacji na działającym zarządzanym terminalu. Skorzystaj z procedury odzyskiwania floty.

Zakres działania zależy od implementacji [Lock Task Mode](https://developer.android.com/work/dpc/dedicated-devices/lock-task-mode) przez Androida i producenta. Kiosk nie zastępuje ochrony fizycznej urządzenia, kontroli instalacji pakietów ani polityki systemu.

## Wydanie produkcyjne

APK debug jest podpisany kluczem testowym. W Android Studio użyj **Build → Generate Signed Bundle / APK → APK**, wybierz wariant release i klucz organizacji. Alternatywnie użyj `zipalign` oraz `apksigner` z Android SDK Build Tools w kontrolowanym procesie wydawniczym. Zweryfikuj `apksigner verify --verbose`. Nie umieszczaj kluczy ani haseł w repozytorium. Aktualizacje wymagają zgodnego podpisu i zwiększenia versionCode. Nie ustanawiaj wersji debug właścicielem urządzenia produkcyjnego.

## Testy odbiorcze

- Sprawdź świeżą instalację, dostęp bez kodu, włączenie czterocyfrowego PIN-u, zmianę i usunięcie kodu, pięć nieudanych prób, przerwę czasową oraz ponowne uwierzytelnienie po wyjściu.
- Przetestuj terminal pionowy i poziomy, tablet, klawiaturę, rękawice i zwiększoną czcionkę. Sprawdź tryb automatyczny oraz polską, angielską, niemiecką i ukraińską lokalizację.
- Przejrzyj skróty dodane przez szablon, także na dolnym pasku. Odblokuj układ i przenieś ikonę między obszarami. Zakończ edycję i sprawdź zapis kolejności. Dodaj i ukryj ikonę. Sprawdź aktualizację, odinstalowanie i ponowną instalację pakietu.
- Sprawdź dwa wpisy autostartu, opóźnienia, wyłączenie jednego wpisu, ręczny test i restart. Ostatnia uruchomiona aplikacja może przejąć pierwszy plan.
- Zmień logo i tapetę. Sprawdź błędny dokument, przeniesienie profilu na drugi terminal i przywrócenie ustawień.
- Na zarządzanym stanowisku sprawdź blokadę aplikacji spoza listy, panel powiadomień, HOME wewnątrz dopuszczonej aplikacji, restart kiosku oraz uwierzytelnione wyjście. Te próby wymagają rzeczywistej roli Device Owner.
