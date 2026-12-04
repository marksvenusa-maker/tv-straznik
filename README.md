# TV Strażnik

Blokada rodzicielska na Google TV Streamer 4K na koncie dziecka: kilka blokad dziennie, odblokowanie PIN-em rodzica.

**Teraz: etap 0, test wykonalności.** Ta wersja niczego jeszcze nie blokuje według harmonogramu. Sprawdza tylko, czy na Streamerze:

1. usługa ułatwień dostępu (strażnik) da się włączyć,
2. strażnik widzi aplikacje otwierane w profilu dziecka,
3. potrafi je zasłonić ekranem blokady,
4. działa dalej po restarcie Streamera.

## Instalacja z pliku

1. Na Streamerze włącz Opcje programisty: Ustawienia → System → Informacje, około 7 razy kliknij „Android TV OS build”.
2. Zainstaluj z Google Play aplikację **Downloader** (AFTVnews).
3. W Downloaderze wpisz link do najnowszej wersji:

   ```
   https://github.com/marksvenusa-maker/tv-straznik/releases/latest/download/tv-straznik.apk
   ```

   Link jest długi, więc możesz go skrócić na telefonie dowolnym skracaczem linków. Przy pierwszej instalacji zezwól Downloaderowi na instalowanie nieznanych aplikacji.
4. Otwórz **TV Strażnik** i kliknij „Ustawienia ułatwień dostępu”. Włącz tam **TV Strażnik**.

Kolejne wersje instalujesz tak samo, tym samym linkiem.

## Gdy przełącznik ułatwień dostępu sam się wyłącza

To blokada „ustawień ograniczonych” dla aplikacji instalowanych z pliku. Zdejmujesz ją raz, przez ADB z telefonu, przez Wi-Fi, bez kabla:

1. Na Streamerze: Opcje programisty → Debugowanie bezprzewodowe → parowanie kodem.
2. Na telefonie w Termuksie: `pkg install android-tools`, a potem:

   ```
   adb pair <IP>:<port z okna parowania>
   adb connect <IP>:<port z ekranu Debugowania bezprzewodowego>
   adb shell cmd appops set pl.tvstraznik ACCESS_RESTRICTED_SETTINGS allow
   ```

3. Włącz strażnika jeszcze raz w ustawieniach ułatwień dostępu.

Jeśli i to nie pomoże, strażnika można włączyć samym poleceniem. Uwaga: pierwsze polecenie zastępuje listę włączonych usług ułatwień dostępu.

```
adb shell settings put secure enabled_accessibility_services pl.tvstraznik/.GuardService
adb shell settings put secure accessibility_enabled 1
```

Aplikację da się też zainstalować przez ADB: `adb install -r tv-straznik.apk`. Na koniec wyłącz Debugowanie bezprzewodowe.

## Test

1. Otwórz TV Strażnik na swoim profilu. Ma być „Usługa działa teraz: tak”.
2. Kliknij **Blokada testowa 2 min**, przełącz się na profil dziecka i otwórz YouTube. Powinien pojawić się ekran „Przerwa od telewizora”.
3. Po 2 minutach wróć na swój profil i otwórz TV Strażnik. Dziennik pokaże, co się działo.
4. Odłącz Streamer od prądu na 10 sekund i włącz go znowu. Otwórz TV Strażnik: w dzienniku powinien być nowy wpis „Usługa uruchomiona”.

**Jak czytać dziennik:**

- Są wpisy „Na ekranie: …” z czasu, gdy działał profil dziecka: strażnik widzi profil dziecka.
- Brak takich wpisów: profil dziecka działa osobno i strażnika trzeba będzie zainstalować i włączyć także tam.
- „Blokada działa: ekran blokady (aktywność)” albo „Blokada działa: nakładka…” mówi, który sposób zasłaniania zadziałał.

## Budowanie

Każdy push buduje APK w GitHub Actions i publikuje go w zakładce Releases jako najnowszą wersję. Plik podpisuje stały klucz z folderu `signing/`. Hasło do klucza jest tylko w sekrecie repozytorium `KEYSTORE_PASSWORD`, dzięki czemu każda nowa wersja instaluje się jako aktualizacja.
