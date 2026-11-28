# Budgetpools

[English version](README.en.md)

Budgetpools ist ein Budgetplaner für Android, der ohne Konto und ohne Internet auskommt. Du teilst dein Monatsgeld in Pools auf – Lebensmittel, Tanken, Freizeit und so weiter – und buchst jede Ausgabe direkt aus dem passenden Pool. So siehst du jederzeit, wie viel in jedem Bereich noch übrig ist, statt erst am Monatsende abzurechnen.

Aktuelle Version: **1.0.10** (Android 7.0 oder neuer)

## Installation

1. Auf der [Release-Seite](https://github.com/nykl3ar-max/Budgetpools/releases/latest) die Datei `Budgetpools-v1.0.10.apk` herunterladen.
2. Beim Öffnen erlaubt Android einmalig die Installation aus dieser Quelle.
3. Installieren und starten.

Ein Update ersetzt die alte Version, deine Daten bleiben erhalten.

## Was die App kann

- **Pools anlegen**: beliebig viele Budgets mit eigenem Namen und eigener Farbe. Jede Karte zeigt den Restbetrag und einen Balken, der sich nach Verbrauch färbt.
- **Ampel**: grün, solange mehr als 30 % übrig sind, amber in den letzten 30 %, blau bei genau 0,00 € und rot erst, wenn mehr ausgegeben wurde als geplant.
- **Schnell buchen**: „- Ausgabe“ direkt auf der Pool-Karte, Betrag eintippen, fertig. Der Dialog zeigt vorher, was danach übrig bleibt.
- **Fixkosten**: Miete, Strom, Abos – automatisch zum Monatsanfang oder per Häkchen selbst abgehakt. Änderungen am Betrag sind jederzeit möglich.
- **Bargeld**: eigener Bestand neben dem Konto.
- **Buchungen**: nach Monat oder gesamt, mit Suche, Filtern und der Möglichkeit, alles nachträglich zu ändern.
- **Sicherung**: Backup als JSON, Buchungen als CSV. Beides bleibt auf dem Gerät.
- **App-Sperre**: optional per Geräte-PIN oder Fingerabdruck.

Beim ersten Start führt ein Assistent in vier Schritten durch Name, Einkommen, Fixkosten und Pools. Er lässt sich jederzeit in den Einstellungen erneut öffnen.

## Sprachen

Deutsch, English und Polski. Die App startet immer auf Deutsch; umschalten kannst du im Assistenten und in den Einstellungen, die Oberfläche wechselt sofort.

## Updates

In den Einstellungen steht, ob die App täglich, wöchentlich, monatlich oder nie nach einer neuen Version sucht. Standard ist wöchentlich. Findet sie eine, erscheint eine Benachrichtigung. Ein Tipp auf „Nach Updates suchen“ lädt die neueste Version direkt in die App und öffnet die Installation; fehlt die Berechtigung dafür, fragt Android danach und die Installation läuft danach weiter.

Es wird immer die neueste Version geladen, nie eine Zwischenversion.

## Deine Daten

Alles bleibt auf dem Handy. Kein Konto, keine Cloud, keine Auswertung, keine Werbung. Netzwerk nutzt die App nur für die Update-Suche, und auch die läuft ausschließlich, wenn du sie antippst oder das eingestellte Intervall erreicht ist.

Vor dem Deinstallieren lohnt sich ein Backup, denn dabei wird die Datenbank gelöscht.

## Hinweis zur Version

Diese Fassung behebt den Fehler, dass manuell geplantes Einkommen nach dem Assistenten als fehlend galt und Fixkosten ohne Pool beim Abhaken einen Pool verlangten. Außerdem wurde Polnisch wieder in die Release-APK aufgenommen.
