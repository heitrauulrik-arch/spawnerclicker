# Spawner Clicker 1.1 – Fabric-Mod für Minecraft 1.21.11

Die Mod öffnet automatisch den nächsten **Skeleton-Spawner** in Reichweite und klickt dann im eingestellten Abstand **auf den Dropper** im Spawner-Menü.

## Bedienung
| Taste | Funktion |
|---|---|
| **K** | Mod an/aus |
| **O** | Einstellungsmenü öffnen |

Beide Tasten kannst du unter Optionen → Steuerung → „Spawner Clicker“ ändern.

### Einstellungsmenü (Taste O)
- **Mod: AN/AUS**: Schalter zum Ein- und Ausschalten.
- **Eigene Zeit**: Sekunden ins Feld eintragen (z. B. `2`, `45` oder `120` für 2 min), dann auf **Übernehmen** klicken. Möglich sind 0,5 s bis 3600 s (1 h).
- **Schnellauswahl**: 2 s · 5 s · 10 s · 30 s · 1 min · 2 min · 5 min.
- Die Einstellungen werden in `.minecraft/config/spawnerclicker.json` gespeichert und bleiben nach einem Neustart erhalten.
- Bei Intervallen über 5 s siehst du in der Aktionsleiste einen Countdown bis zum nächsten Klick.

## Wie du die .jar bekommst

### Weg A – ohne Installation, über GitHub (empfohlen)
1. Lege auf github.com ein neues Repository an und lade den **Inhalt** dieses Ordners hoch, inklusive des Ordners `.github`.
2. Öffne den Tab **Actions**. Der Build startet automatisch und dauert etwa 3–5 Minuten.
3. Ist er grün, klicke auf den Build und lade unten unter „Artifacts“ **spawnerclicker-jar** herunter.
4. Entpacke die ZIP. Nimm die `spawnerclicker-1.1.0.jar` **ohne** `-sources`.

### Weg B – auf deinem PC
1. **Java 21 JDK** installieren (https://adoptium.net).
2. Auf https://fabricmc.net/develop/template/ ein 1.21.11-Projekt herunterladen. Kopiere von dort `gradlew`, `gradlew.bat` und den Ordner `gradle/` in diesen Ordner.
3. Führe `gradlew.bat build` (Windows) bzw. `./gradlew build` aus.
4. Die Mod liegt danach in `build/libs/`.

## Installieren
Kopiere die `.jar` zusammen mit der **Fabric API** für 1.21.11 (von Modrinth) in `.minecraft/mods`.
