# Architektura Launchly

Aplikacja ma jeden moduł Android i jeden proces. Współdzielone obiekty składa klasa `Launchly`. Przechowuje kontekst aplikacji, wykonawcę operacji wejścia i wyjścia, repozytorium i usługi. Aktywności rejestrują i usuwają obserwatorów w swoim cyklu życia.

| Pakiet | Odpowiedzialność |
| --- | --- |
| `ui.launcher` | `LayoutEditor` obsługuje przeciąganie między siatką i paskiem oraz menu przesunięć. `LauncherActivity` obsługuje HOME, ekran startowy, animację, zegar, datę, tło i wejście administratora. |
| `ui.settings` | `SettingsActivity` zarządza nawigacją i wynikiem systemowego wyboru pliku. `PinPanel`, `AppPanel` i `AppearancePanel` obsługują formularze i podgląd. |
| `ui.adapters` | `GridAdapter` dopasowuje siatkę. `ManageAdapter` realizuje filtrowanie, przesuwanie strzałkami i przeciąganie przez ItemTouchHelper. |
| `models` | `Config` opisuje ustawienia, kolejność i dostęp. `InstalledApp` wiąże pakiet z aktywnością. |
| `repositories` | `ApplicationRepository` pobiera aktualny katalog, wersje i ikony. `ShortcutResolver` rozpoznaje role aplikacji wśród dostępnych pakietów. |
| `configuration` | `ConfigCodec` weryfikuje schemat i przenosi obrazy. `ConfigurationManager` zarządza plikiem lokalnym, importem oraz eksportem. |
| `services` | `ApplicationLauncher`, `AutoStartManager`, `StartPolicy`, `KioskManager` i `LogoManager` realizują operacje platformy. |
| `receivers` | `BootReceiver` odnotowuje restart. `PackageChangeReceiver` odświeża katalog. `AdminReceiver` jest punktem wejścia Android Device Administration. |
| `security` | `SecurityManager` i `PinHash` odpowiadają za weryfikację, zmianę PIN i ograniczenie prób. |
| `utils` | Operacje na strumieniach i plikach atomowych oraz wspólne funkcje widoków. |

## Start i katalog aplikacji

1. System uruchamia aktywność `singleTask` przez filtr MAIN/HOME/DEFAULT lub MAIN/LAUNCHER. [SplashScreen](https://developer.android.com/develop/ui/views/launch/splash-screen) czeka na odczyt konfiguracji. Opcjonalne logo korzysta z nakładki w tej samej aktywności, więc nie dodaje ekranu do stosu Wstecz.
2. Repozytorium odpytuje PackageManager o eksportowane aktywności MAIN/LAUNCHER bieżącego użytkownika. Filtr `queries` odpowiada [regułom widoczności Androida](https://developer.android.com/training/package-visibility/declaring). Dla danego pakietu wybierana jest pierwsza dostępna aktywność. Launchly pomija własny pakiet.
3. Aktualizacje są scalane w krótkim oknie czasowym. Odbiornik działa przez czas życia procesu. Po nowym starcie wykonywany jest pełny skan. Brakująca aplikacja pozostaje w konfiguracji i panelu administratora, ale znika z HOME.
4. Osobny wykonawca renderuje ikony do bitmap. Cache LRU ma limit 6 MiB. Znaczniki widoków zapobiegają podmianie ikony po przewinięciu. Obrazy dużych rozmiarów są próbkowane przed dekodowaniem.

## Układ i języki

Pierwszy skan nowego profilu zasila `HomeTemplate.SENIOR`. Profile zapisane wcześniej, także w formacie v1, nie dostają automatycznie nowych ikon. Szablon nie instaluje aplikacji. Siatka i pasek filtrują wspólną listę według `visible` i `dock`. Przeciąganie przekazuje obiekt lokalny Androida. Odbiornik sprawdza tryb edycji i źródło, a `Config.move` sprawdza widoczność oraz obszar docelowy. Zezwolenie na edycję wraca z nieeksportowanego panelu jako wynik aktywności i wygasa przy utracie pierwszego planu.

`Languages` używa [systemowych języków aplikacji](https://developer.android.com/guide/topics/resources/app-languages) od API 33. Dla wcześniejszych wersji opakowuje kontekst aktywności konfiguracją z wybranym językiem. Zasoby językowe trafiają do paczki razem. Weryfikacja PIN-u ma oddzielny wątek roboczy i okno postępu.

## Konfiguracja i sesja

Wątek UI edytuje model w pamięci. Zapis przekazuje kopię do kolejki szeregowej. Publikacja importu następuje po udanym zapisie AtomicFile. Zmiany wyglądu widać w podglądzie, a HOME odczytuje bieżący stan przy wznowieniu. Stan urządzenia i PIN nie są częścią modelu eksportowego.

Panel jest nieeksportowany i ma FLAG_SECURE. Przy pierwszym wejściu użytkownik może ustawić PIN (4–12 cyfr) lub jawnie wybrać dostęp bez kodu. Wybór jest zapisywany lokalnie. Obecność soli lub skrótu ma pierwszeństwo przed flagą dostępu bez kodu. Usunięcie PIN-u wymaga wejścia do odblokowanego panelu i potwierdzenia. W zarządzanym kiosku ochrona pozostaje włączona. Weryfikacja PBKDF2-HMAC-SHA256 wykorzystuje losową sól 32 B, 600 000 iteracji i porównanie MessageDigest.isEqual. Wyliczenia odbywają się poza UI. Po pięciu nieudanych próbach obowiązuje przerwa od 30 sekund do godziny. Odblokowanie wygasa po zatrzymaniu panelu z wyjątkiem odtworzenia widoku przy zmianie konfiguracji. Pliki pochodzą z systemowego Storage Access Framework. Wybranie pliku może wymagać ponownego podania PIN.

## Kolejka

Odbiornik BOOT_COMPLETED zapisuje żądanie. Przy pierwszym HOME sprawdzany jest także systemowy BOOT_COUNT, ponieważ ekran główny może pojawić się wcześniej niż komunikat. StartPolicy dopuszcza co najwyżej jedną automatyczną sekwencję na proces. Wznowienie kontynuuje oczekującą kolejkę. Test ręczny zastępuje ją nową kopią. Wejście do panelu anuluje oczekujące pozycje.

Handler stosuje czas aktywności urządzenia, z odstępem co najmniej 250 ms między kolejnymi startami. W trybie standardowym po utracie pierwszego planu następny start czeka na HOME. Device Owner może kontynuować, o ile system na to pozwala. Kolejka w toku nie jest odtwarzana po ubiciu procesu. Android może opóźnić albo odrzucić start. Szczegóły opisują [zasady uruchamiania aktywności z tła](https://developer.android.com/guide/components/activities/background-starts).

## Diagnostyka

`adb logcat -s Launchly:I AndroidRuntime:E` pokazuje zdarzenia startu oraz błędy. Logi mogą zawierać identyfikatory pakietów. Nie są wysyłane do serwera. Testy JVM obejmują kodek, kopie ustawień, kolejkę, warunki startowe, listę pakietów kiosku i mechanizm PIN.
