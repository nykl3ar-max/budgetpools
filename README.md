# Budgetpools

[English version](README.en.md)

Ein Budgetplaner für Android, der ohne Konto und ohne Internet funktioniert. Du verteilst dein Monatsgeld auf Pools und buchst Ausgaben direkt daraus.

**Download:** [neueste Version](https://github.com/nykl3ar-max/Budgetpools/releases/latest)

## Version 2.1.0

- „Neue Buchung“ ist der eine Einstieg: Ausgabe, Einnahme, Sparen, Umbuchung und Bargeld in einem Sheet.
- Buchungen lassen sich bearbeiten; Löschen entfernt auch die zugehörige Bargeld-Gegenbuchung.
- Ausgaben ohne Pool kommen direkt aus dem freien Geld: die Startseite rechnet sie ab, die Liste kennzeichnet sie mit „Ohne Pool“.
- Pool löschen lässt verknüpfte Fixkosten bestehen und stellt sie wieder offen; Umbuchungen werden auf der verbleibenden Seite zurückgebucht.
- Wird eine bereits gebuchte Fixkosten nachträglich geändert, wird die alte Buchung zurückgenommen statt stillschweigend auseinanderzulaufen.
- Ruhigere Oberfläche: neutrale Grautöne, eine Akzentfarbe mit weißer Schrift, Haarlinien statt Kartenstapel, schmalere Sheets, kein animierter Einrichtungs-Hintergrund.
- Ein Doppeltipp auf Speichern legt keine zweite Buchung an. Bestehende Daten bleiben erhalten (Datenbank v7).

## Version 2.0.0

- Neue Oberfläche von Grund auf: eine Akzentfarbe, sechs Schriftgrößen, Karten mit feinen Linien statt Schatten, genau eine Hauptaktion pro Seite.
- Einrichtung in drei Schritten: Sprache und Name, Einkommen, Pools mit live gerechneter Summe. Fixkosten kommen später in der App dazu.
- Startseite mit fester Reihenfolge: Tagesbudget, Pools, offene Fixkosten, Bargeld und die letzten Buchungen.
- Buchungen mit Monatsleiste, Suche, Filtern und ausklappbarer Auswertung je Pool.
- Einstellungen auf einer Seite mit drei Gruppen; Startseiten-Bausteine und Dichte-Schalter entfallen.
- Alle Formulare als aufgeräumte Sheets, weiterhin ohne Konto und ohne Internet.

## Version 1.1.3

- Einrichtung aufgeräumt: keine Erklärkarten mehr, Fortschritt in vier Segmenten, ein fester Weiter-Button am unteren Rand, Sprache und Name direkt am Anfang.
- Startseite: Pools liegen in einer Karte mit einer Zeile pro Pool, dünnem Balken und Status; „Neuer Pool“ ist die einzige Aktion in der leeren Liste.
- Ohne Einkommen zeigt die Startseite 0,00 € und einen klaren Hinweis statt eines Platzhalters.
- Navigationsleiste liegt über der Gestenleiste, Systemleisten passen zur App-Farbe.
- Export und Import sind vollständig entfernt, auch der CSV-Export. Daten zurücksetzen startet die App neu.

## Version 1.1.1

- Export und Import entfernt. Der CSV-Export bleibt erhalten.
- Formulare bleiben bei offener Tastatur komplett sichtbar, inklusive Abbrechen und Speichern.
- Daten, Einstellungen und die eigene Startseite überstehen jedes Update; der Einrichtungsassistent erscheint nicht erneut.
- Der Monatswechsel läuft nicht mehr rückwärts, wenn der Starttag des Finanzmonats geändert wurde.

## Version 1.1.0

- Die Startseite besteht jetzt aus Bausteinen: Überblick, Aktionen, Pools, offene Fixkosten, Bargeld und Aktivität. Jeder Baustein lässt sich ein- und ausschalten und mit Pfeilen sortieren, inklusive Vorschau und Zurücksetzen.
- Bargeld ist in den Einstellungen abschaltbar. Karte, Buttons, Zahlungsart und Filter verschwinden, vorhandene Buchungen bleiben erhalten.
- Neues Design: ruhige Flächen, eine Akzentfarbe aus vier Tönen, kompakte Dichte und Navigation mit Symbolen.
- Formulare gleiten als Sheets von unten hoch, Tabwechsel blenden über, Bausteine erscheinen gestaffelt.
- Einstellungen in drei kurzen Bereichen: Allgemein, Planung sowie Daten & App.
- Deutsch, Englisch und Polnisch vollständig.

## Version 1.0.11

- Neue Einstiegshilfe auf der Startseite: in drei Sätzen, wie die App funktioniert, einmal antippbar zum Ausblenden.
- Der Einrichtungsassistent hat flüssige Übergänge, einen animierten Fortschrittsbalken und spürbares Tipp-Feedback.
- Begrüßung und Assistent sprechen dich mit deinem Namen an.
- Hinweis auf der Startseite, wenn ein Pool knapp wird.
- Kleinere Korrekturen an Einkommen und Fixkosten.

## Version 1.0.10

- Manuell geplantes Einkommen wird jetzt übernommen.
- Fixkosten ohne Pool lassen sich abhaken, ohne dass ein Pool verlangt wird.
- Fixkosten werden nicht mehr doppelt abgezogen.
- Automatische Fixkosten und automatisches Einkommen brauchen keinen Pool mehr.
- Doppelte Einträge über die Vorschläge im Assistenten werden verhindert.

## Version 1.0.9

- Updates werden in der App geladen und zur Installation übergeben.
- Einstellbarer Prüfrhythmus: täglich, wöchentlich, monatlich oder nie.
- Benachrichtigung, wenn eine neue Version bereitsteht.
- Polnisch wieder in der Release-Version enthalten.

## Ältere Versionen

Die vollständige Liste steht unter [Releases](https://github.com/nykl3ar-max/Budgetpools/releases).
