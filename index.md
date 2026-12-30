# Poker Assistant — index du projet

Application Android (Kotlin, Jetpack Compose) posée au milieu de la table pendant une partie de Texas Hold'em entre amis. Elle suit dealer / petite blind / grosse blind, la montée des blinds, les tapis (facultatif) et sert d'aide-mémoire pour les règles. Sans internet (partage facultatif sur le Wi-Fi local), un seul module Gradle (`app`), un seul package (`com.pokerassistant`).

Ce fichier sert à trouver le bon fichier sans tout lire. Consulter la section « Où modifier quoi » en premier.

## Où modifier quoi

| Je veux… | Fichier(s) |
|---|---|
| Ajouter ou changer un texte de règle (onglets Mains / Déroulé / Relances / Cas durs) | `ui/rules/RulesContent.kt` (structure) + `res/values/strings.xml` et `res/values-fr/strings.xml` (texte) |
| Changer le rendu d'un onglet des règles | `ui/rules/HandsTab.kt`, `FlowTab.kt`, `RuleCardsTab.kt` ; les onglets sont assemblés dans `RulesScreen.kt` |
| Changer la logique d'une main (gains, paiements, rotation dealer/blinds, élimination) | `domain/GameEngine.kt` |
| Changer la montée des blinds (niveaux, mode auto/fixe/aucune, mise à l'échelle des jetons) | `domain/BlindSchedule.kt` ; champs dans `domain/Models.kt` (`Settings`) ; formulaire dans `ui/setup/SettingsFields.kt` |
| Ajouter un cas d'erreur | `GameError` dans `domain/Models.kt`, le message dans `ui/GameErrorMessages.kt`, la chaîne `error_*` dans les deux `strings.xml` |
| Changer les règles de validation (noms, réglages) | `domain/Validation.kt` |
| Changer la sauvegarde sur disque | `data/GameStore.kt` |
| Ajouter une action utilisable par l'UI | fonction dans `domain/GameEngine.kt`, puis méthode dans `ui/GameViewModel.kt` |
| Ajouter ou changer un écran, la navigation | `ui/PokerApp.kt` (`sealed interface Screen` + `when`) |
| Écran de jeu (blinds, dealer, barre d'actions) | `ui/game/GameScreen.kt`, `RoleCards.kt`, `OrderStrip.kt` ; fin de partie : `GameOverScreen.kt` |
| Saisie du résultat d'une main | `ui/hand/HandResultScreen.kt` |
| Gérer joueurs / réglages en cours de partie | `ui/manage/PlayersScreen.kt`, `ui/manage/SettingsScreen.kt` |
| Écran de création de partie | `ui/setup/SetupScreen.kt` |
| Calculateur de cave (mallette de jetons) | `domain/ChipPlan.kt` (calcul), `ui/setup/ChipsScreen.kt`, `data/ChipCaseStore.kt` (contenu de la mallette) |
| Réutiliser ou créer un composant visuel (carte à jouer, bouton, champ, avatar, pile de jetons) | `ui/components/` |
| Recaves (demi-tapis, attente d'un tour de table, nombre et niveau limites) | `rebuy`, `handsBeforeRebuy`, `rebuyStack` dans `domain/GameEngine.kt` ; jetons réservés dans `domain/ChipPlan.kt` |
| Blinds au temps (horloge, pause) | `msUntilNextLevel`, `togglePause`, `advanceClock` dans `domain/BlindSchedule.kt` ; son dans `ui/PokerApp.kt` |
| Pots annexes | `domain/SidePots.kt`, `ui/game/SidePotsScreen.kt` ; même calcul recopié en JavaScript dans `res/raw/viewer.html` : garder les deux identiques |
| Classement et statistiques de fin | `domain/GameSummary.kt`, `ui/game/GameOverScreen.kt` |
| Partage de la partie entre téléphones (Wi-Fi local) | `share/` ; page des navigateurs : `res/raw/viewer.html` ; écrans : `ui/share/` |
| Couleurs, polices, dégradé selon le niveau de blinds | `ui/theme/Theme.kt`, `ui/theme/BlindGradient.kt` |
| Politique de confidentialité | `docs/privacy-policy.md` (à héberger pour le Play Store) et `privacy_text` dans les deux `strings.xml` : les garder identiques |
| Langues (anglais par défaut, français) | `res/values/` et `res/values-fr/` ; `res/resources.properties` déclare la langue par défaut |
| Version de l'app | `app/build.gradle.kts` (`versionCode`, `versionName`, format `année.mois.jour`) |

## Architecture en trois couches

```
ui/      Compose + ViewModel   →  appelle
domain/  fonctions pures        →  retourne Outcome
data/    sauvegarde JSON
```

- **`domain/`** : aucune dépendance Android. Toutes les fonctions prennent un `Game` immuable et retournent un `Outcome` (`Ok(game)` ou `Rejected(errors)`), jamais d'exception pour une règle de jeu. L'historique (`Game.history`) contient les états précédents et sert à l'annulation.
- **`data/`** : `GameStore` lit/écrit un `Game` en JSON (kotlinx.serialization), écriture atomique via fichier `.tmp`. Un fichier illisible donne `null`, jamais un crash.
- **`ui/`** : `GameViewModel` détient l'unique `StateFlow<Game?>`. Chaque action retourne la liste d'erreurs de domaine (vide = succès) et sauvegarde immédiatement en cas de succès.
- Pas d'injection de dépendances ni de navigation library : `PokerApp` garde l'écran courant dans un `Screen` (`Setup`, `Game`, `HandResult`, `Players`, `Settings`, `Rules`, `Chips`, `Share`, `Join`, `SidePots`). Sans partie en cours, tout écran sauf `Rules`, `Chips`, `Join` et `SidePots` retombe sur `Setup`.

## Carte des fichiers

Chemins relatifs à `app/src/main/java/com/pokerassistant/`.

### Racine
- `MainActivity.kt` : crée le `GameViewModel` avec un `GameStore` sur `filesDir/game.json`, affiche `PokerApp` dans `PokerTheme`. Écran toujours allumé, barres système transparentes.
- `BuildConfigInfo.kt` : une seule constante, `APP_NAME`.

### `domain/`
- `Models.kt` : `Player`, `PlayerStatus` (ACTIVE / ABSENT / ELIMINATED), `BlindLevel`, `Settings`, `Roles`, `Game`, enum `GameError`.
- `GameEngine.kt` : `newGame`, `finishHand` (+ `HandResult`), `computeRoles` (rotation dealer/SB/BB), `addPlayer`, `setPlayerStatus`, `setStack` (correction, recave), `firstToAct`, `movePlayer`, `undo`, `withSettings`, `splitEvenly`, `Game.winner`, `Game.activePlayers`.
- `BlindSchedule.kt` : `BlindLevels.generate`, `Settings.levelAt`, `levelIndexAt`, `nextLevelAt`, `handsUntilNextLevel`, `continuing` (réglages changés en cours de partie : les blinds en cours ne bougent pas), `scaledToChips` (calcule la hausse selon stack × joueurs).
- `Validation.kt` : `Settings.validate`, `validateNames`.
- `Outcome.kt` : `Outcome.Ok` / `Outcome.Rejected`.

### `data/`
- `GameStore.kt` : `load`, `save`, `clear`.
- `SetupStore.kt` : noms et réglages du formulaire « Nouvelle partie ». `ChipCaseStore.kt` : contenu de la mallette.

### `share/`
Pas de serveur internet : le téléphone de l'hôte sert la partie en HTTP sur le réseau local, avec un code à 4 chiffres. Les invités voient la partie et peuvent seulement annoncer un gain ou un paiement, que l'hôte valide.
- `GameServer.kt` : mini serveur (`/` = page web, `/state` = partie en JSON, `/report` = annonce d'un invité, code dans l'en-tête `X-Code`). `GameHost.kt` : démarre et arrête le partage, l'annonce sur le réseau (NSD).
- `HandReport.kt` : une annonce et son contrôle (`accepts`). Elle pré-remplit `HandResultScreen`, rien de plus.
- `GameClient.kt` : `fetchGame`, `sendReport`, `HostAddress`. `GameFinder.kt` : `joinGame` (trouve la partie avec le code seul).
- `SharedGame.kt` : ce qui est envoyé, la partie pour l'app (`game`) et des valeurs déjà calculées pour la page web (`view`).

### `ui/`
- `PokerApp.kt` : navigation, bannière, dialogues de confirmation.
- `GameViewModel.kt` : voir ci-dessus.
- `GameErrorMessages.kt` : `GameError.toMessageRes()` → id de chaîne.
- `setup/SetupScreen.kt` : liste de joueurs (2 à 10), nom auto « Joueur N » si vide. `SettingsFields.kt` : `SettingsFormState` (état du formulaire), `BlindMode` (Auto / Fixe / Aucune), `SettingsFields` (champs réutilisés par Setup et Settings).
- `game/` : `GameScreen.kt` (écran principal), `RoleCards.kt` (cartes dealer/SB/BB), `OrderStrip.kt` (ordre des places), `GameOverScreen.kt`.
- `hand/HandResultScreen.kt` : gagnants, gains, payeurs.
- `manage/` : `PlayersScreen.kt` (ajout, ordre, absent, tapis et recave, ou élimination manuelle sans suivi des jetons), `SettingsScreen.kt`.
- `rules/` : `RulesScreen.kt` (4 onglets), `RulesContent.kt` (données : `handExamples`, `flowSteps`, `relanceCards`, `hardCaseCards`, `exampleBoard`), `HandsTab.kt`, `FlowTab.kt`, `RuleCardsTab.kt`.
- `components/` : `PlayingCard.kt` (`Suit`, `CardFace`, `PlayingCard`), `GlassCard.kt`, `Controls.kt` (`PrimaryButton`, `GlassButton`, `ScreenTitle`), `Fields.kt` (`GlassTextField`), `PlayerAvatar.kt`, `ChipStack.kt`, `FadeEdge.kt`, `Format.kt` (`formatStack`).
- `theme/Theme.kt` : couleurs (`Ink`, `InkSoft`…), `PokerTheme`. `BlindGradient.kt` : fond qui change avec le niveau de blinds.

## Ressources (`app/src/main/res/`)

- `values/strings.xml` (anglais, par défaut) et `values-fr/strings.xml` (français) : **toute chaîne visible doit exister dans les deux**, avec la même clé.
- Préfixes de clés : `hand_` (cartes de mains, résultat d'une main), `hard_` (cas durs), `flow_` (déroulé), `raise_` (relances), `error_`, `setup_`, `settings_`, `players_`, `game_`, `card_`, `role_`, `rules_`.
- `values/themes.xml`, `values-v27/themes.xml` : thème système. Icône de lancement : `mipmap-anydpi-v26/` (adaptative) et `drawable/`.
- `AndroidManifest.xml` : une seule activité, portrait, `configChanges` large pour ne pas recréer l'activité (l'écran ouvert et la saisie survivent).

## Tests (`app/src/test/java/com/pokerassistant/`)

Même arborescence que `main/`. JUnit 4 + Robolectric + Compose UI test + Roborazzi.

- `domain/*Test.kt` : logique pure, rapide, sans Android. `data/GameStoreTest.kt`.
- `ui/**/…ScreenTest.kt` : tests Compose sur Robolectric. **Les textes sont cherchés en français** car `src/test/resources/robolectric.properties` force `qualifiers=fr`.
- `ui/**/…ScreenshotTest.kt` : captures Roborazzi dans `app/build/outputs/roborazzi/`.
- `ui/rules/RulesTest.kt` contient `originalRulesWordingIsKept` : liste exacte des lignes des règles en français. Toute modification de texte de règle doit y être répercutée.

## Compiler et tester

Aucun JDK global requis : tout l'outillage est dans `.tools/` (ignoré par git). Depuis la racine, en bash :

```bash
export JAVA_HOME="$PWD/.tools/jdk" ANDROID_HOME="$PWD/.tools/android-sdk" ANDROID_SDK_ROOT="$PWD/.tools/android-sdk" GRADLE_USER_HOME="$PWD/.tools/gradle"
./gradlew.bat --console=plain :app:testDebugUnitTest      # tous les tests
./gradlew.bat --console=plain :app:assembleDebug          # app/build/outputs/apk/debug/app-debug.apk
```

APK à publier : `:app:assembleRelease` **sans** `ANDROID_USER_HOME`, pour signer avec la clé de `~/.android/debug.keystore` comme toutes les versions publiées. Avec la clé de `.tools/android-user`, Android refuse la mise à jour.

Émulateur : AVD `pixel_app` (Android 15) ; ajouter `ANDROID_USER_HOME="$PWD/.tools/android-user" ANDROID_AVD_HOME="$PWD/.tools/avd"` puis lancer `.tools/android-sdk/emulator/emulator.exe -avd pixel_app`. Cibles : minSdk 26, compileSdk/targetSdk 36, Java 17. Le JDK 26 du système ne fait pas tourner Gradle 8.11.

## Documentation de conception (`docs/superpowers/`)

- `specs/2026-10-25-poker-assistant-design.md` : intention, objectifs, non-objectifs, contraintes. Lire avant d'ajouter une fonctionnalité.
- `specs/2026-10-26-refonte-visuelle-design.md` : design visuel actuel (écran de jeu, dégradé, règles illustrées). Remplace l'apparence décrite dans le premier spec.
- `plans/` : plans d'implémentation correspondants. `specs/maquette-*.html` : maquettes HTML.

## Conventions

- Commits : Conventional Commits (`feat(ui): …`, `feat(domain): …`, `chore(release): …`).
- Les raccourcis assumés sont marqués par un commentaire `shortcut:` dans le code.
- Les clés de test Compose (`testTag`) existent seulement là où le texte seul est ambigu (`flow-step-N`, `tab-deroule`, `tab-cas-durs`, `name-N`, `add-name`, `add-stack`, `blind-mode-*`, `order-strip`…).
- Le code doit rester lisible et simple à relire : le porteur du projet connaît peu Android.
