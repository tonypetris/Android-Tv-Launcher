# Lite Launcher per Android TV

Launcher minimale per Philips 50PUS8556/12 (e qualsiasi Android TV):
una sola schermata con paesaggio che segue l'ora, orologio, meteo, preferiti, dock delle cartelle,
Spegni e Riavvia. In alto a destra la fila **Continua a guardare** riprende film e serie da dove li hai lasciati
(Netflix, YouTube, Prime Video e le altre app che la usano). Niente pubblicità, nessuna libreria esterna.

## Comandi sul telecomando
- **OK**: apre l'app
- **OK tenuto premuto** (o tasto **Menu**): sposta all'inizio / a sinistra / a destra, nascondi, info app
- **App nascoste** (in alto): rimette in griglia un'app nascosta
- **Home**: torna alla prima app
- **Sorgenti HDMI**: gli ingressi del TV compaiono come app (la prima volta nella cartella Visione TV).
  Mettili nei Preferiti per passare a una console o a un decoder con un solo OK; sono anche nel menu laterale.
- **Canali TV**: sotto i Preferiti i tuoi canali preferiti (all'inizio Rai 1 … La7); un OK e il TV si sintonizza.
  Si scelgono dal menu laterale o tenendo premuto OK su un canale.
- **Aspetto** (menu laterale): paesaggio delle stagioni (neve d'inverno, petali in primavera, lucciole d'estate,
  foglie in autunno), colore della selezione che segue l'ora, riflesso sulla scheda selezionata e carattere
  dell'orologio (Sottile, Arrotondato, Leggero, Elegante, Stretto). Il carattere Arrotondato è Quicksand (licenza OFL).
- **Recenti**: sotto l'orologio le ultime app aperte (tranne quelle già nei Preferiti).
- **Modalità quadro**: dopo qualche minuto senza tasti restano solo paesaggio e orologio, più scuri la sera.
  Un tasto qualsiasi riporta tutto. Il tempo (2, 5, 10, 30 minuti o spenta) si sceglie dal menu laterale.
- **Freccia ‹ sul bordo destro** (ci arrivi con →) o pulsante **⚙️**: apre il menu laterale, che scorre da destra.
  Dentro: impostazioni del TV, suoni, città del meteo e la fila Continua a guardare, con un interruttore per ogni app.
  Si chiude con Indietro o ←.

## 1. Compilare l'APK (gratis, senza installare nulla)
1. Crea un account su github.com, poi un nuovo repository (anche privato).
2. Carica tutti i file di questa cartella (su GitHub: "Add file" → "Upload files" e trascina il contenuto, compresa la cartella `.github`).
   Nota: la cartella `.github` inizia con un punto: su Mac/Linux può essere nascosta; su Windows è visibile.
3. Vai nella scheda **Actions**: la compilazione parte da sola (2–4 minuti).
4. Apri l'esecuzione completata e scarica l'artefatto **LiteLauncher-apk** (è uno zip con dentro `app-release.apk`).

In alternativa: apri la cartella con Android Studio → Build → Build APK.

## 2. Installarlo sul TV
```
adb connect IP_DEL_TV:5555
adb install app-release.apk
```

### Permesso per «Continua a guardare»
Al primo avvio il TV chiede di consentire l'accesso agli «Elenchi TV»: rispondi Consenti.
Oppure concedilo da ADB:
```
adb shell pm grant it.tony.litelauncher android.permission.READ_TV_LISTINGS
```
Tieni premuto OK su un titolo per riprenderlo, aprire l'app, nascondere quel titolo o tutti i titoli dell'app.
La fila e le singole app si accendono e spengono dal menu laterale.

## 3. Impostarlo come Home
Prova prima così:
```
adb shell cmd package set-home-activity it.tony.litelauncher/.MainActivity
```
Premi Home sul telecomando. Se si apre ancora il launcher Google, disattivalo:
```
adb shell pm disable-user --user 0 com.google.android.tvlauncher
```
Per tornare indietro in qualsiasi momento:
```
adb shell pm enable com.google.android.tvlauncher
adb uninstall it.tony.litelauncher
```
