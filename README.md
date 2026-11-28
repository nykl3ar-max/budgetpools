# Budgetpools

[English version](README.en.md)

Dreisprachiger, vollständig offline arbeitender Budgetplaner für Android nach dem Umschlag-Prinzip: Das Monatsgeld wird in frei definierbare Pools aufgeteilt, Ausgaben werden direkt aus dem passenden Pool gebucht, Bargeld läuft getrennt vom Konto. Alle Daten bleiben auf dem Gerät.

Die App ist in Java direkt gegen das Android-Framework geschrieben. Sie hat keine Laufzeit-Abhängigkeiten von Drittanbietern, kein Tracking, keine Werbung und keine Hintergrunddienste.

Aktuelle Version: **v1.0.9** (Android 7.0 und neuer)

## Sprachen

- Deutsch, English und Polski, vollständig übersetzt.
- Beim ersten Start und im Setup-Assistenten ist die Sprache immer Deutsch, unabhängig von der Systemsprache.
- Der Umschalter „Deutsch | English | Polski“ sitzt oben rechts in Setup-Schritt 1 und in den Einstellungen und schaltet die Oberfläche sofort um.

## Offline von Grund auf

- Alle Daten liegen in einer lokalen SQLite-Datenbank auf dem Gerät.
- Nichts wird automatisch hochgeladen, synchronisiert oder geteilt.
- Die einzige Netzwerkverbindung der App gehört dem manuellen Update-Check in den Einstellungen: Release lesen, nach Bestätigung die APK laden. Es läuft nichts im Hintergrund, auch keine Prüfung beim Start.
- Kein Konto, keine Anmeldung, keine Cloud.

## Funktionen

### Budget-Pools
- Beliebig viele Pools, jeweils mit Name, Monatsbudget und eigener Akzentfarbe.
- Jede Pool-Karte zeigt den Restbetrag groß, daneben das Budget, ein Status-Badge und einen Fortschrittsbalken.
- Ampel auf den Restbetrag: grün „Gut im Plan“ (mehr als 30 % übrig), amber „Wird knapp“ (1–30 %), blau „Perfekt aufgegangen“ bei exakt 0,00 €, rot „Überzogen“ unter 0,00 €.
- Direkt auf der Karte liegt der Button „- Ausgabe“, der den Ausgabe-Dialog mit diesem Pool vorauswählt.
- Ein Tipp auf die Karte öffnet die Details: bisherige Ausgaben, Budget ändern, Geld zwischen Pools verschieben, Pool löschen.
- Optional ein Sparziel pro Pool, zum Beispiel für Rücklagen oder Urlaub.
- Pro Pool oder global einstellbar, ob ein Rest in den nächsten Finanzmonat übertragen oder auf das Standardbudget zurückgesetzt wird.

### Einrichtung
- Vier Schritte mit Fortschrittsbalken: Basis und Sprache, Einkommen, Fixkosten, Pools.
- Schritt 1: Sprache, optionaler Vorname für die Begrüßung, Währung (Standard EUR) und Starttag des Finanzmonats (Standard Tag 1).
- Schritt 2: monatliches Einkommen, entweder automatisch jeden Monat übernommen oder manuell eingetragen.
- Schritt 3: Fixkosten mit Name, Betrag und Modus; darunter live „Einkommen − Fixkosten = X frei für deine Pools“.
- Schritt 4: Vorschläge für Lebensmittel, Tabak, Mobilität/Tanken, Drogerie, Freizeit, Kleidung und Rücklagen, freie Namen, Budget und optional „diesen Monat bereits ausgegeben“. Oben steht dauerhaft „Verfügbar nach Fixkosten | Verplant in Pools | Noch nicht verplant (Puffer)“.
- Jederzeit über „Monatsplanung / Setup-Assistent öffnen“ in den Einstellungen erreichbar.

### Start
- Tageszeitabhängige Begrüßung mit Name, Finanzmonat und verbleibenden Tagen.
- Karte „Gesamt noch verfügbar“ (Pool-Reste plus freier Puffer), rechts „Pro Tag übrig“, darunter Einkommen, Fixkosten und freier Puffer.
- Aufgabenkarte nur, solange Einkommen fehlt oder manuelle Fixkosten offen sind; sie verschwindet, sobald alles erledigt ist.
- Pools, Bargeld-Karte mit „+ Bar-Einnahme“ und „- Bar-Ausgabe“, zuletzt erfasste Buchungen.

### Ausgabe erfassen
- Großes Betragsfeld mit Dezimal-Tastatur, Pool vorausgewählt und wechselbar.
- Live-Vorschau unter dem Betrag, zum Beispiel „Lebensmittel danach: 112,50 € übrig“, eingefärbt nach Ampel.
- Optionale Notiz, Zahlungsart Konto/Karte oder Bargeld und Datum (Standard heute). Bei Bargeld wird zusätzlich eine Bargeldbuchung angelegt.

### Buchungen
- Monatsauswahl mit Pfeilen sowie Umschalter „Gesamter Zeitraum“.
- Zusammenfassung Einnahmen | Ausgaben | Fixkosten und eine Verteilungsleiste, welcher Pool wie viel verbraucht hat.
- Suche nach Notiz, Pool oder Betrag, Filter-Chips für Alle, Ausgaben, Einnahmen, Fixkosten, Bargeld und einzelne Pools.
- Nach Datum gruppierte Liste, Antippen öffnet Bearbeiten oder Löschen; der Pool-Restbetrag wird sofort aktualisiert.

### Fixkosten
- Karte mit Fixkosten gesamt, bereits bezahlt und noch offen.
- Jede Fixkosten hat links eine Checkbox: Abhaken bucht den Betrag sofort und zieht ihn ab, Häkchen entfernen macht den Abzug sauber rückgängig.
- Betrag jederzeit änderbar.
- Kein doppeltes Einkommen: das Einkommen wird zentral verwaltet.

### Bargeld
- Eigener Bargeldbestand mit eigenen Ein- und Ausgaben, unabhängig von den Pools.

### Kategorien
- Voreingestellt: Tanken, Lebensmittel, Tabak, Freizeit, Abonnements, Kleidung, Drogerie, Rücklagen.
- Voreinstellungen lassen sich ausblenden und wieder einblenden, eigene Kategorien anlegen, umbenennen und löschen.

### Einstellungen
- Sprache (Deutsch / English / Polski), Name, Währung, Darstellung (Dunkel / Hell / Systemstandard), Starttag des Finanzmonats, App-Sperre über Geräte-PIN oder Biometrie.
- Einkommen, Übertragungsregel und der Setup-Assistent.
- Daten: JSON-Backup exportieren und importieren, CSV-Export aller Buchungen, alle Daten zurücksetzen mit zwei Bestätigungen.
- Über die App: Version und „Nach Updates suchen“.
- Kategorienverwaltung und optionale Erinnerungen an fällige Fixkosten (19:00).

## Design

- Hintergrund #0D0F12, Karten #161A20 mit 1dp-Rahmen #262C36, 16dp Radius und 16dp Innenabstand.
- Eingabefelder und sekundäre Buttons #1E242D, Primärtext #F3F5F8, Sekundärtext #949EAE.
- Ampel: Grün #2ECC71, Amber #F59E0B, Blau #38BDF8, Rot #EF4444.
- Dark Mode ist Standard, Light und Systemstandard sind wählbar.
- Beträge stehen in Tabellenziffern, der Restbetrag groß und fett (22–26sp), das Budget klein daneben.
- Alle Geldbeträge werden intern als Ganzzahl in Cent gespeichert und gerechnet, damit 0,00 € exakt 0 Cent bleibt.
- Prozente mit genau einem Prozentzeichen, keine Emojis, nur einfarbige Icons.

## Aufbau

Vier Tabs:

1. **Start** beantwortet „wo stehe ich gerade“ und zeigt nur den aktuellen Finanzmonat.
2. **Buchungen** ist die Monats- und Gesamtübersicht mit Suche und Filtern.
3. **Fixkosten** verwaltet die monatlichen Verpflichtungen.
4. **Einstellungen** bündelt Sprache, Planung, Daten und Updates.

Einkommen, Ausgaben, Sparen, Bargeld und Umbuchungen laufen durch ein Formular, dessen Typ-Chips nur die nötigen Felder zeigen.

## Installation

1. `Budgetpools-v1.0.9.apk` von der Release-Seite laden.
2. Für den verwendeten Dateimanager oder Browser „Installation aus unbekannten Quellen“ erlauben.
3. APK öffnen und installieren.

Spätere Versionen lassen sich auch über den Update-Check in den Einstellungen installieren. Eine bestehende Installation wird nur aktualisiert, wenn spätere Releases mit demselben Schlüssel signiert sind.

## Aus dem Quellcode bauen

Voraussetzungen: JDK 17 und Android SDK Plattform 34 mit Build Tools 34.0.0.

```
./gradlew assembleRelease
```

Der Build erwartet einen Release-Keystore unter `keystore/budgetpools-release.jks` mit dem Alias `budgetpools`. Passwörter können über `BP_KEYSTORE_PASSWORD`, `BP_KEY_PASSWORD` und `BP_KEY_ALIAS` gesetzt werden. Der Keystore gehört nicht ins Repository; bewahre eine eigene Kopie auf, denn Updates müssen mit demselben Schlüssel signiert werden.

Ergebnis: `app/build/outputs/apk/release/app-release.apk`.

## Projektstruktur

```
app/src/main/java/com/budgetpools/app    Quellcode
app/src/main/res/values                 englische Texte
app/src/main/res/values-de              deutsche Texte
app/src/main/res/values-pl              polnische Texte
app/src/main/res/values-night           dunkles Theme
```

Wichtige Klassen:

- `Db` – lokale SQLite-Ablage für Einstellungen, Pools, Buchungen, Fixkosten und Kategorien.
- `MonthEngine` – Finanzmonat, Übertrag und automatische Buchungen.
- `MainActivity` und die Screen-Klassen – eine Activity, programmatische Views, kein Layout-Inflating.
- `Backup` – JSON-Export und -Import.
- `Csv` – Semikolon-getrennter Export aller Buchungen.
- `Reminders` und `ReminderReceiver` – optionale tägliche Benachrichtigung um 19:00.
- `UpdateChecker` – manueller Release-Check, APK-Download und Übergabe an den Installer.
- `ApkProvider` – Lesezugriff auf die geladene APK für den Installer.

## Update-Check

In den Einstellungen lässt sich wählen, ob die App täglich, wöchentlich, monatlich oder nie automatisch nach einer neuen Version sucht (Standard: wöchentlich). Die Prüfung läuft im Hintergrund ohne Dialog und meldet eine neue Version als Benachrichtigung; Antippen öffnet die App und startet den Update-Ablauf.

„Nach Updates suchen“ lädt die neueste Version sofort in die App und öffnet danach den Android-Installer:

- Es wird immer das neueste Release geladen, nie eine Zwischenversion.
- Fehlt die Berechtigung „Unbekannte Apps installieren“, fragt die App danach und setzt die Installation nach der Freigabe automatisch fort.
- Die Datei landet im App-Cache und wird über einen eigenen ContentProvider an den Installer übergeben; still installiert wird nie.

Benachrichtigungen brauchen ab Android 13 die Freigabe; die App fragt danach, sobald ein Intervall aktiviert wird.

### Benachrichtigungen testen (Werkzeug außerhalb der App)

`tools/notify-test.sh` baut und installiert die Debug-Variante `com.budgetpools.app.debug`, erteilt die Benachrichtigungsfreigabe und löst die echte Update-Benachrichtigung aus. `--system` postet stattdessen eine Systembenachrichtigung, `--status` zeigt Kanäle und Freigaben. Der Test-Empfänger existiert nur im Debug-Build, die Release-APK enthält ihn nicht.

## Datenschutz

Budgetpools speichert Daten ausschließlich im privaten App-Verzeichnis. Deinstallieren entfernt die Datenbank. Nutze vorher die Backup-Funktion, wenn die Daten erhalten bleiben sollen.
