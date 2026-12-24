# Raezept

Raezept ist ein Paper-Plugin zum Anzeigen, Erstellen, Bearbeiten und Löschen von
Crafting-Rezepten direkt im Spiel. Dieselbe JAR unterstützt alle Paper- und
Purpur-Versionen von **1.21 bis einschließlich 26.4.1**. Minecraft 26.4.1 wurde
mit Paper 81 (Alpha) und Purpur 2668 (experimentell) geprüft.

## Installation

1. `Raezept-1.0.2.jar` in den `plugins`-Ordner des Paper-Servers kopieren.
2. Server neu starten.
3. Als Operator `/raezept` ausführen.

Rechte:

- `raezept.use` – Browser öffnen (standardmäßig OP)
- `raezept.edit` – Rezepte erstellen, bearbeiten und löschen (standardmäßig OP)

## Bedienung

- Der Item-Browser enthält alle als Item verfügbaren Materialien sowie exakte
  Spezial-Ausgaben bereits angelegter Rezepte.
- Beim Zurückgehen bleiben Suchbegriff, Kategorie und Seite im Item-Browser erhalten.
- Die Suche wird über den Kompass gestartet; anschließend wird der Suchtext in
  den Chat geschrieben. `abbrechen` oder `cancel` beendet die Eingabe.
- Trichter: Kategorienfilter weiterschalten. Wissensbuch: Deutsch/Englisch.
- Ein Item öffnet alle bekannten Rezepte dafür, einschließlich Vanilla-Rezepte
  und Rezepten anderer Plugins. Nur Raezept-Rezepte lassen sich verändern.
- Im Editor kopiert ein normaler Klick auf ein Item im Spielerinventar dieses
  in das nächste freie Zutatenfeld. Shift-Klick setzt die Ausgabe.
- Alternativ kann ein Item auf dem Mauszeiger direkt in ein Zutaten- oder das
  Ausgabefeld kopiert werden. Das echte Inventar-Item wird nicht verbraucht.
- Rechtsklick auf eine Zutat entfernt sie. Shift-Linksklick markiert sie als
  erhalten. Bei einer solchen Zutat ist Shift-Crafting absichtlich deaktiviert,
  um Duplikationsfehler zu verhindern.
- Links-/Rechtsklick auf die Ausgabe erhöht/verringert deren Menge. Damit sind
  beispielsweise 6 Treppen als Ergebnis möglich.
- Geformte und formlose Rezepte werden unterstützt. Mehrere gleiche Zutaten
  werden über mehrere Felder eingetragen. Vanilla verbraucht pro Crafting-Feld
  immer genau ein Item; eine Menge größer als 1 in nur einem Feld ist daher
  nicht möglich.
- ItemStack-Metadaten werden vollständig gespeichert und als `ExactChoice`
  registriert. Dadurch funktionieren benannte Items, Verzauberungen und
  verzauberte Bücher.

Rezepte liegen als lesbare Bukkit-YAML-Datei unter
`plugins/Raezept/recipes.yml`. Registrierte Rezepte werden Spielern beim
Betreten automatisch für das Rezeptbuch freigeschaltet.

## Bauen

Mit Gradle 8 und einem Java-21+-JDK:

```text
gradle build
```

Die fertige Datei liegt danach unter `build/libs/`.

## Lizenz

Raezept wird unter der [MIT-Lizenz](LICENSE) veröffentlicht.
