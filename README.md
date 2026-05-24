# TeamRadar

Mod do Minecraft 1.21.4 (Fabric) dodający system drużyn z ESP i Waypointami dla członków zespołu. Działa całkowicie po stronie klienta (Client-Side) i **nie wymaga instalacji po stronie serwera Minecraft**. Synchronizacja pozycji graczy odbywa się za pomocą zewnętrznego połączenia WebSocket.

## Wymagania
- Minecraft 1.21.4
- Java 21
- Fabric Loader 0.16.x
- Fabric API dla 1.21.4
- Node.js (opcjonalnie, do uruchomienia własnego serwera przekaźnikowego)

## Kompilacja
Aby skompilować projekt, otwórz terminal w głównym katalogu projektu i wykonaj komendę:

```bash
./gradlew build
```

Plik `.jar` moda zostanie wygenerowany w folderze `build/libs/`.

---

## Serwer Pośredniczący (WebSocket Relay Server)
Ponieważ mod działa w 100% po stronie klienta, pozycje graczy są synchronizowane przez zewnętrzny serwer WebSocket. W katalogu głównym projektu znajduje się plik `server.js`, który pozwala na uruchomienie własnego serwera w prosty sposób:

1. Zainstaluj bibliotekę `ws`:
   ```bash
   npm install ws
   ```
2. Uruchom serwer:
   ```bash
   node server.js
   ```
Serwer domyślnie nasłuchuje na porcie `8080`.

---

## Instrukcja Użycia w Grze

1. Wrzuć plik `.jar` moda z `build/libs/` do folderu `mods/` swojej instancji Minecrafta.
2. Wejdź na dowolny serwer Minecraft (vanilla, modowany, publiczny itp.).
3. Otwórz menu TeamRadar na jeden z dwóch sposobów:
   - Naciśnij domyślny klawisz **R**.
   - Wpisz w czacie komendę `/teamradar gui`.
4. W GUI:
   - Wpisz adres **Serwera WebSocket** (np. `ws://localhost:8080` jeśli serwer stoi na Twoim komputerze, lub `ws://TOWJE_IP:8080` dla znajomych).
   - Wpisz **Hasło teamu**.
   - Kliknij przycisk **"Dołącz"**.
5. Wszyscy członkowie Twojej drużyny muszą połączyć się z tym samym serwerem WebSocket i wpisać to samo hasło. Połączenia są w pełni filtrowane po stronie serwera za pomocą hashu SHA-256 – Twoja pozycja nigdy nie trafi do osób z innym hasłem.
6. Za pomocą klawisza **T** możesz przełączać tryby wyświetlania ESP (zawsze widoczny przez ściany / tylko w linii wzroku).
