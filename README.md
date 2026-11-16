# MuteButton

Native Android-App (Java), ab Android 8.0. Keine externen Laufzeitbibliotheken, kein Internetzugriff.

Logo: ausgewählter roter Mute-Button aus der integrierten Bildgenerierung, unverändert unter `app/src/main/res/drawable-nodpi/logo_mute.png`. Wird auf der Startseite und als adaptives Launcher-Icon verwendet. Die weiße Benachrichtigungsgrafik bleibt separat.

- App öffnen: Startseite mit großem „Start Mute Button“-Button und „Settings“ darunter. Infotext und beide Buttons erscheinen bei deutscher Handysprache auf Deutsch, ansonsten auf Englisch.
- „Start Mute Button“ startet den schwebenden Button nach Erteilung der Overlay-Berechtigung.
- Settings: Transparenz von 0 bis 80 Prozent mit Vorschau einstellen. Der Wert wird gespeichert und am laufenden Overlay sofort übernommen. Der Button bleibt mindestens zu 20 Prozent sichtbar.
- Tippen: ausschließlich Medienlautstärke stumm-/einschalten. Android behält die vorherige Lautstärke.
- Ziehen: Button verschieben; Position wird gespeichert und bei Bildschirmdrehung begrenzt.
- Eine Sekunde ohne Ziehen gedrückt halten: Overlay und Dienst beenden. Die Haltedauer ist fest eingestellt.
- Alternativ über die Benachrichtigung beenden.
- Grünes Lautsprechersymbol mit Schallwellen: Ton aktiv. Rotes durchgestrichenes Lautsprechersymbol: Medien stumm. Die freigestellten Symbole ersetzen die Texte TON/AUS; Hardware-Lautstärkeänderungen werden nach spätestens einer halben Sekunde angezeigt.
- Beim normalen Beenden wird eine von der App gesetzte Stummschaltung aufgehoben. Ein vom System erzwungener Prozessabbruch garantiert keinen Aufräumaufruf; bei erneutem Start lässt sich der Ton wieder aktivieren.

Klingelton, Benachrichtigungen, Wecker und Telefonate werden nicht verändert. Android kann Overlays auf geschützten Bildschirmen ausblenden. Geräte mit fester Medienlautstärke können die Stummschaltung ablehnen. Die Benachrichtigungsberechtigung ist optional; der Vordergrunddienst benötigt trotzdem eine Benachrichtigung.

## APK bauen

Voraussetzungen: JDK 17, Android SDK 36, Gradle 8.13, Android Gradle Plugin 8.13.2.

Projekt in Android Studio öffnen. Gradle synchronisieren und über das Build-Menü eine Debug-APK erzeugen, oder `gradlew.bat :app:assembleDebug :app:lintDebug` ausführen. Der Gradle-Wrapper ist enthalten. Das SDK wird über Android Studio bzw. `local.properties` (`sdk.dir=...`) konfiguriert.

Ausgabe: `app/build/outputs/apk/debug/app-debug.apk`.

Alternativ liefert der manuell gestartete GitHub-Actions-Workflow „Android APK“ eine Debug-APK als herunterladbares Artefakt, sobald das Projekt in ein GitHub-Repository hochgeladen wurde.

## Prüfung am Handy

1. Erster Start: Overlay erlauben; Benachrichtigungen erlauben oder ablehnen. Button muss in beiden Fällen erscheinen.
2. Musik bei mittlerer Lautstärke starten; tippen, Stille prüfen; erneut tippen, vorige Lautstärke prüfen.
3. Button ziehen: keine Tonänderung und kein Beenden. An allen Rändern sowie nach Drehung erreichbar halten.
4. Eine Sekunde halten: Button und Benachrichtigung verschwinden; zuvor durch die App stummgeschaltete Medien werden wieder hörbar.
5. Hardware-Lautstärketasten, bereits stumme Medien, erneutes Öffnen und Entzug der Overlay-Berechtigung prüfen.
6. Klingelton und Wecker separat prüfen: Ihre Lautstärke darf unverändert bleiben.
7. Bei 80 Prozent Transparenz den echten Overlay-Button ziehen, antippen und eine Sekunde halten. Die Transparenz betrifft nur die Ansicht; das Fenster bleibt für Android vollständig berührbar.

Die Debug-APK wurde mit Java 17 und Android SDK 36 gebaut. Ein Gerätetest steht noch aus.

API-Grundlagen: [AudioManager](https://developer.android.com/reference/android/media/AudioManager), [Foreground-Service-Typen](https://developer.android.com/develop/background-work/services/fgs/service-types).
