# Consti Styles

Clientseitige Fabric-Mod für **Minecraft Java 26.2**: Texturepack Mixer, Totem-Pop-Animationen, Kill Effects, Presets.

> **Stand:** Die JAR wurde noch nicht mit dem echten Minecraft gebaut und nicht im Spiel getestet.
> Schlägt der Build fehl oder verhält sich etwas falsch, kopiere die Fehlermeldung bzw. `logs/latest.log`.

## 0. Deine Packs einlegen
Kopiere deine 16 Dateien `Consti Classic … .zip` (nicht entpacken) in den Ordner `meine-packs`.
Bei GitHub lädst du sie in diesen Ordner mit hoch (jede Datei ist kleiner als 25 MB).
Ein öffentliches Repository macht die Packs für alle sichtbar, wähle daher **Private**.

## 1. JAR bauen (einmalig)

Ergebnis: `consti-styles-1.4.0.jar`

### Weg A: auf deinem Windows-PC
1. **JDK 25** installieren (z. B. von <https://adoptium.net>, beim Installieren „JAVA_HOME setzen“ aktivieren).
2. Diese ZIP vollständig entpacken.
3. `build.bat` doppelklicken. Der erste Lauf lädt Minecraft und Fabric herunter und dauert einige Minuten.
4. Die JAR liegt im Ordner `dist`.

macOS/Linux: `chmod +x gradlew && ./gradlew build`, JAR in `build/libs/`.

### Weg B: online über GitHub (ohne Java auf dem PC)
1. Auf <https://github.com> ein neues Repository anlegen.
2. Den **Inhalt** des entpackten Ordners hochladen, inklusive des versteckten Ordners `.github`
   (am einfachsten mit GitHub Desktop).
3. Reiter **Actions** → **JAR bauen** abwarten.
4. Unten unter **Artifacts** `consti-styles-jar` herunterladen und entpacken.

## 2. Installieren
1. **Fabric Loader** für 26.2 installieren: <https://fabricmc.net/use/installer/>
2. **Fabric API** für 26.2 herunterladen: <https://modrinth.com/mod/fabric-api>
3. Beide JARs (`fabric-api-…+26.2.jar` und `consti-styles-1.4.0.jar`) in `%appdata%\.minecraft\mods` legen.
4. Minecraft mit dem Profil „fabric-loader-26.2“ starten.

## 3. Benutzen
Menü öffnen: **rechte Umschalttaste** (in einer Welt). Änderbar unter *Settings* oder in den Minecraft-Tastenoptionen.

| Bereich | Funktion |
|---|---|
| Meine Styles | 16 Consti-Classic-Packs per Klick wechseln, mit 3D-Ansicht. Die Packs werden beim Start nach `resourcepacks` kopiert. |
| Texturepack Mixer | Packs (ZIP oder Ordner in `resourcepacks`) aktivieren und mit ▲▼ sortieren. Kategorie und Suche filtern die Texturen. Textur anklicken → 3D-Vorschau (zum Drehen horizontal ziehen) → „Quelle“ legt ein bestimmtes Pack fest. „Kategorie nehmen“ übernimmt alle Texturen einer Kategorie aus einem Pack. **„Mix anwenden“** erzeugt `resourcepacks/ConstiStyles-Mix` und aktiviert es. |
| Totem Pop | 6 HUD-Stile, Farbe, Größe, Tempo, Partikel, Sound. **Pop Chams:** Geisterfigur an der Stelle des Pops, Farbe und Dauer. |
| Kill Effects | Eine Schockwelle auf Brusthöhe, Farbe wählbar. |
| Pet | 30 Mobs in Mini, folgt dir, mit eigenem Namen darüber; Größe einstellbar. |
| Presets | Alles, nur Totem, nur Kill oder nur Mixer speichern und laden. |
| Settings | Taste, Menü-Animationen, Akzentfarbe des Menüs (8 Farbfelder oder RGB-Regler), Zurücksetzen. |

## Grenzen
- Das Pet siehst nur du. Es läuft nicht um Hindernisse herum und kann in Blöcken verschwinden.
- Deine Packs sind für ältere Versionen deklariert (bis Format 75). Minecraft kann sie als „inkompatibel“
  anzeigen; einzelne Texturen oder Modelle könnten in 26.2 anders aussehen. Der Sky braucht eine Sky-Mod.
- Alles passiert nur auf deinem Client; andere Spieler sehen nichts davon.
- Der Mixer übernimmt **Texturen** (`assets/*/textures/**.png` samt `.mcmeta`), keine Modelle, Sounds,
  Schriften oder OptiFine-Funktionen. Packs mit `overlays`-Ordnern werden nur mit ihren Basistexturen gelesen.
- Ein Kill wird erkannt, wenn du das Ziel zuletzt getroffen hast (Nahkampf oder Schadenspaket, z. B. Pfeil)
  und es innerhalb von 10 Sekunden stirbt oder in den Zuschauermodus wechselt. Verschwindet ein Spieler
  in deiner Nähe in den 1,5 Sekunden nach deinem Treffer, zählt das ebenfalls (selten auch fälschlich). Sendet ein Server diese Daten nicht (z. B. Minispiele, die
  Spieler statt zu töten teleportieren), gibt es keinen Effekt.
- Pop Chams sind nicht durch Wände sichtbar.
- Die große Totem-Animation erscheint nur bei deinem eigenen Totem; bei anderen nur farbige Partikel.
- Einstellungen: `config/consti-styles/`. Defekte Dateien werden als `*.defekt` gesichert.
- Prüfe vor dem Einsatz die Regeln deines Servers zu Client-Mods.

## Projektaufbau
- `core/` – Logik ohne Minecraft: Konfiguration, Presets, Mixer, Animationen, Effekte, Kill-Erkennung
- `client/` – Anbindung an Minecraft und Fabric
- `client/gui/` – Menü
- `mixin/` – zwei lesende Hooks für Totem-, Todes- und Schadenspakete

Versionen (in `gradle.properties`): Loader 0.20.1, Fabric API 0.161.1+26.2, Loom 1.19-SNAPSHOT, Gradle 9.8.2, Java 25.
26.2 ist unverschleiert, daher gibt es keine Mappings-Abhängigkeit (Mojang-Namen).
