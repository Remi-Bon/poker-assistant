# Poker Assistant — plan de construction

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal :** Construire l'app Android « Poker Assistant » : suivi du dealer, des blinds et (en option) des tapis pour une partie de poker entre amis, avec rappels de règles.

**Architecture :** Un seul module Gradle `app`. Un cœur `domain` en Kotlin pur (règles de rotation, blinds, résultat de main, annulation), entièrement testé en JVM, sans dépendance Android. Une couche `data` (sauvegarde JSON locale), un `GameViewModel` qui relie les deux, puis une interface Jetpack Compose qui suit la maquette validée.

**Tech Stack :** Kotlin 2.0.21, Jetpack Compose (BOM 2024.12.01), AGP 8.7.3, Gradle 8.9, kotlinx.serialization 1.7.3, JUnit 4.13.2, Robolectric 4.14.1 + Compose UI test, Roborazzi (captures). Ces versions sont ma meilleure connaissance : la première compilation (tâche 1) les confirme, sinon prendre la version voisine compatible.

**Spec :** `docs/superpowers/specs/2026-10-25-poker-assistant-design.md`, maquette : `docs/superpowers/specs/maquette-ecran-jeu.html` (fait foi pour couleurs et mise en page).

## Global Constraints

- Android seulement, Kotlin + Jetpack Compose, `minSdk 26`, `targetSdk` et `compileSdk 35`, package `com.pokerassistant`.
- Texas Hold'em uniquement. Interface en français uniquement (chaînes dans `res/values/strings.xml`).
- Hors ligne, sans compte, aucune permission Android.
- Portrait seulement, écran allumé dans toute l'app, retour haptique léger sur « Main suivante ».
- De 2 à 10 joueurs. Noms de 1 à 16 caractères (choix du plan, pour tenir à 10 joueurs sur le cercle), uniques sans tenir compte de la casse.
- Un seul dégradé dans toute l'app : le tapis de la table. Tout le reste est uni.
- Couleurs de la maquette : fond `#0A0B0F`, surface `#17181E`, avatar `#1D2029`, texte `#F5F5F7`, texte discret `#8E8E93`, dealer `#F5F5F7`, petite blind `#5AC8FA`, grosse blind `#FF9F0A`, tapis `linear-gradient(160°, #1F8F6C, #0F4A43 55%, #0A2F33)`.
- Les changements de joueurs ou de réglages ne comptent qu'à partir de la main suivante. Une main jouée n'est jamais recalculée.
- Avant toute commande Gradle, définir `JAVA_HOME` sur `C:\Users\Admin\Desktop\Poker Assistant\.tools\jdk` (JDK 17). Le SDK est dans `.tools\android-sdk` (plateforme 35, build-tools 35.0.0), déclaré dans `local.properties`.

## Review Focus

Entrées que le spec n'écrit pas mais qui casseraient l'app, la plus probable d'abord. Chacune a son test dans la tâche indiquée.

1. Le dealer devient absent, éliminé, ou est déplacé dans le cercle avant la main suivante : le dealer suivant est quand même le premier joueur présent après sa place (tâches 3 et 4).
2. Fichier de sauvegarde vide, tronqué ou corrompu : l'app ouvre l'écran de configuration, sans planter (tâche 7).
3. Noms vides, en double, trop longs, ou 1 / 11 joueurs : refusés avec un message (tâches 2 et 12).
4. Un joueur qui paie plus que son tapis, un gain à 0, des gains et paiements qui ne s'équilibrent pas, une saisie non numérique : refusés, rien ne change (tâches 5 et 11).
5. Réglages invalides (N de mains à 0, liste de niveaux vide) et annulation d'une main qui avait fait passer au niveau suivant : le niveau revient aussi (tâches 2 et 6).

---

### Task 1: Projet Android, outillage et premier test

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/com/pokerassistant/MainActivity.kt`, `app/src/main/res/values/strings.xml`, `app/src/test/java/com/pokerassistant/SmokeTest.kt`
- Modify: `.gitignore` (ajouter `.superpowers/`, `.idea/`, `*.iml`)

**Interfaces:**
- Produces : projet qui compile, tâche `:app:testDebugUnitTest`, plugin `kotlinx-serialization` et plugin Compose actifs, Robolectric et Compose UI test déclarés.

- [ ] **Step 1: Initialiser git** — le dossier n'est pas un dépôt. Demander l'accord de l'utilisateur, puis `git init`, premier commit avec `docs/` et `.gitignore`.
- [ ] **Step 2: Installer Gradle 8.9 et générer le wrapper** — télécharger `gradle-8.9-bin.zip` dans `.tools/gradle` (téléchargement : demander l'accord de l'utilisateur), puis `gradle wrapper --gradle-version 8.9`. Le wrapper (`gradlew`, `gradlew.bat`, `gradle/wrapper/*`) est commité.
- [ ] **Step 3: Écrire le test qui échoue** — `SmokeTest.appNameIsPokerAssistant` : `assertEquals("Poker Assistant", BuildConfigInfo.APP_NAME)` ne compile pas encore.
- [ ] **Step 4: Lancer le test** — `./gradlew :app:testDebugUnitTest`. Attendu : échec de compilation (symbole inconnu).
- [ ] **Step 5: Créer le projet** — `object BuildConfigInfo { const val APP_NAME = "Poker Assistant" }` dans `app/src/main/java/com/pokerassistant/BuildConfigInfo.kt`. `MainActivity : ComponentActivity` affiche un `Text` vide dans `setContent`. Manifest : `screenOrientation="portrait"`, aucune permission. Catalogue de versions : AGP 8.7.3, Kotlin 2.0.21 (plugins `org.jetbrains.kotlin.android`, `org.jetbrains.kotlin.plugin.compose`, `org.jetbrains.kotlin.plugin.serialization`), Compose BOM, `activity-compose 1.9.3`, `lifecycle-viewmodel-compose 2.8.7`, `kotlinx-serialization-json 1.7.3`, JUnit 4.13.2, Robolectric 4.14.1, `ui-test-junit4`, `ui-test-manifest`, Roborazzi (plugin + `roborazzi`, `roborazzi-compose`, `roborazzi-junit-rule`). `testOptions.unitTests.isIncludeAndroidResources = true`.
- [ ] **Step 6: Lancer le test, puis la compilation** — `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Attendu : `BUILD SUCCESSFUL`, un APK dans `app/build/outputs/apk/debug`.
- [ ] **Step 7: Commit** — `feat: project scaffold`.

### Task 2: Modèles du domaine, erreurs, noms, réglages, calendrier des blinds

**Files:**
- Create: `app/src/main/java/com/pokerassistant/domain/Models.kt`, `Outcome.kt`, `BlindSchedule.kt`, `Validation.kt`
- Test: `app/src/test/java/com/pokerassistant/domain/BlindScheduleTest.kt`, `ValidationTest.kt`

**Interfaces:**
- Produces (tout `@Serializable`) :
  - `enum class PlayerStatus { ACTIVE, ABSENT, ELIMINATED }`
  - `data class Player(val id: Long, val name: String, val stack: Long, val status: PlayerStatus = PlayerStatus.ACTIVE)`
  - `data class BlindLevel(val smallBlind: Long, val bigBlind: Long)`
  - `data class Settings(val startingStack: Long = 1000, val chipTrackingEnabled: Boolean = true, val escalationEnabled: Boolean = true, val handsPerLevel: Int = 8, val levels: List<BlindLevel> = BlindLevels.generate(20, 12))`
  - `data class Roles(val dealerId: Long, val smallBlindId: Long, val bigBlindId: Long)`
  - `data class Game(val players: List<Player>, val settings: Settings, val handNumber: Int, val roles: Roles, val nextPlayerId: Long, val history: List<Game> = emptyList())` (la liste `players` est l'ordre des places, dans le sens des aiguilles d'une montre ; les instantanés de `history` ont eux-mêmes `history` vide)
  - `enum class GameError { TOO_FEW_PLAYERS, TOO_MANY_PLAYERS, NAME_BLANK, NAME_DUPLICATE, NAME_TOO_LONG, UNKNOWN_PLAYER, CANNOT_CHANGE_ELIMINATED, GAIN_NOT_POSITIVE, PAYMENT_NOT_POSITIVE, PAYMENT_EXCEEDS_STACK, UNBALANCED, WINNER_ALSO_PAYS, NOT_ENOUGH_ACTIVE_PLAYERS, GAME_OVER, NOTHING_TO_UNDO, STARTING_STACK_LOCKED, STACK_NOT_POSITIVE, HANDS_PER_LEVEL_NOT_POSITIVE, LEVELS_EMPTY }`
  - `sealed interface Outcome { data class Ok(val game: Game) : Outcome; data class Rejected(val errors: List<GameError>) : Outcome }`
  - `object BlindLevels { fun generate(startBigBlind: Long, count: Int, growth: Double = 1.5): List<BlindLevel> }`
  - `fun Settings.levelAt(handNumber: Int): BlindLevel`, `fun Settings.nextLevelAt(handNumber: Int): BlindLevel?`, `fun Settings.handsUntilNextLevel(handNumber: Int): Int?` (null si la montée est désactivée ou au dernier niveau)
  - `fun Settings.validate(): List<GameError>`, `fun validateNames(names: List<String>): List<GameError>` (2 à 10 noms, 1 à 16 caractères après `trim()`, uniques sans casse)

- [ ] **Step 1: Écrire les tests qui échouent** (noms et assertions) :
  - `generateStartingAt100ReturnsFiveLevels` : `BlindLevels.generate(100, 5).map { it.bigBlind } == listOf(100L,150L,230L,340L,510L)` et les petites blinds `listOf(50L,75L,115L,170L,255L)`.
  - `generateStartingAt20RoundsBelow100ToWholeNumbers` : grosses blinds `20, 30, 45, 68, 100`.
  - `levelRisesAfterNCompletedHands` : avec `handsPerLevel = 8`, `levelAt(8)` = niveau 0 et `levelAt(9)` = niveau 1.
  - `levelStaysOnLastLevel` : `levelAt(10_000)` = dernier niveau ; `nextLevelAt(10_000)` = null.
  - `escalationDisabledKeepsFirstLevel` : `levelAt(100)` = niveau 0, `handsUntilNextLevel(1)` = null.
  - `handsUntilNextLevelCountsDown` : `handsUntilNextLevel(1)` = 8, `(8)` = 1, `(9)` = 8.
  - `validateRejectsZeroHandsPerLevel` → `[HANDS_PER_LEVEL_NOT_POSITIVE]` ; `validateRejectsEmptyLevels` → `[LEVELS_EMPTY]` ; `validateRejectsZeroStack` → `[STACK_NOT_POSITIVE]`.
  - `namesRejectBlankDuplicateLongAndCount` : `[" "]`→`NAME_BLANK`, `["Léa","léa"]`→`NAME_DUPLICATE`, nom de 17 caractères → `NAME_TOO_LONG`, 1 nom → `TOO_FEW_PLAYERS`, 11 noms → `TOO_MANY_PLAYERS`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "com.pokerassistant.domain.*"`. Attendu : échec de compilation.
- [ ] **Step 3: Implémenter** les types et fonctions ci-dessus. `generate` : grosse blind de rang i = `start * growth^i` arrondie à 2 chiffres significatifs (demi vers le haut, aucun arrondi sous 100 sauf à l'entier) ; petite blind = `(grosse + 1) / 2`. `levelAt` : `min((handNumber - 1) / handsPerLevel, levels.lastIndex)` si la montée est active, sinon l'indice 0.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(domain): models, blind schedule, validation`.

### Task 3: Nouvelle partie et rotation des rôles

**Files:**
- Create: `app/src/main/java/com/pokerassistant/domain/GameEngine.kt`
- Test: `app/src/test/java/com/pokerassistant/domain/RotationTest.kt`

**Interfaces:**
- Consumes : `Game`, `Outcome`, `GameError`, `validateNames`, `Settings.validate`.
- Produces :
  - `fun newGame(names: List<String>, settings: Settings): Outcome` (main 1, ids 1..n, tapis = `startingStack`, le premier joueur est dealer)
  - `fun Game.finishHand(result: HandResult? = null): Outcome` — pour l'instant sans `result` : passe à la main suivante. Pousse l'état d'avant dans `history`.
  - `fun Game.activePlayers(): List<Player>`
  - `val Game.winner: Player?` (exactement un joueur non éliminé)
  - `internal fun computeRoles(players: List<Player>, afterPlayerId: Long?): Roles?`
  - (le type `HandResult` arrive à la tâche 5 ; déclarer ici `data class HandResult(val gains: Map<Long, Long>, val payments: Map<Long, Long>)` vide de logique)

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `newGameStartsHandOneWithFirstPlayerAsDealer` : places `[A,B,C]` → dealer A, petite blind B, grosse blind C, `handNumber = 1`.
  - `rolesRotateOneSeatPerHand` : après `finishHand()`, dealer B, PB C, GB A, `handNumber = 2`.
  - `headsUpDealerIsSmallBlind` : `[A,B]` → dealer A, PB A, GB B ; main suivante → dealer B, PB B, GB A.
  - `absentDealerIsSkippedAndNextDealerIsFirstPresentAfterHisSeat` : `[A,B,C,D]`, dealer A, A passé absent (en modifiant directement la liste dans le test), `finishHand()` → dealer B.
  - `eliminatedAndAbsentPlayersGetNoRole` : `[A,B,C,D]`, C absent → rôles sur A, B, D uniquement.
  - `finishHandRejectedBelowTwoActivePlayers` : un seul joueur actif et un absent → `Rejected([NOT_ENOUGH_ACTIVE_PLAYERS])`, partie inchangée.
  - `newGameRejectsInvalidNamesAndSettings` : reprend les erreurs de la tâche 2.
  - `winnerIsOnlyNonEliminatedPlayer` : trois joueurs dont deux `ELIMINATED` → `winner` = le troisième ; un absent non éliminé empêche tout vainqueur.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.RotationTest"`. Attendu : échec de compilation.
- [ ] **Step 3: Implémenter** dans `GameEngine.kt`. Algorithme de `computeRoles` : le dealer est le premier joueur actif après la place de `afterPlayerId` (ou le premier actif si `null`), en bouclant ; à 2 actifs, petite blind = dealer et grosse blind = l'autre ; sinon petite blind = actif suivant le dealer, grosse blind = actif suivant la petite blind. Renvoie `null` sous 2 actifs.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(domain): new game and role rotation`.

### Task 4: Modification des joueurs en cours de partie

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/domain/GameEngine.kt`
- Test: `app/src/test/java/com/pokerassistant/domain/RosterTest.kt`

**Interfaces:**
- Consumes : `Game`, `validateNames`, `Outcome`.
- Produces :
  - `fun Game.addPlayer(name: String, afterPlayerId: Long, stack: Long = settings.startingStack): Outcome` (nouvel id = `nextPlayerId`, statut actif, inséré juste après `afterPlayerId`)
  - `fun Game.setPlayerStatus(playerId: Long, status: PlayerStatus): Outcome` (actif ↔ absent seulement ; un joueur éliminé est refusé avec `CANNOT_CHANGE_ELIMINATED`)
  - `fun Game.movePlayer(playerId: Long, toIndex: Int): Outcome`
  - Aucune de ces fonctions ne modifie `roles` ni `handNumber`, ni `history`.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `addedPlayerSitsRightAfterGivenPlayerWithStartingStack` : `[A,B,C]`, ajout de D après A → ordre `[A,D,B,C]`, tapis de D = tapis de départ.
  - `addedPlayerGetsNoRoleUntilHisTurn` : dealer A, PB B, GB C ; ajout de D après A → rôles inchangés ; `finishHand()` → dealer D.
  - `addPlayerRejectsDuplicateNameBlankAndEleventhPlayer`.
  - `absentPlayerKeepsStackAndComesBack` : A absent puis actif, tapis intact.
  - `eliminatedPlayerCannotBeRevived` : `Rejected([CANNOT_CHANGE_ELIMINATED])`.
  - `movedDealerKeepsDealerRoleThisHandThenNextDealerFollowsNewSeat` : `[A,B,C,D]`, dealer B, B déplacé en dernière place → `[A,C,D,B]`, rôles inchangés ; `finishHand()` → dealer A.
  - `unknownPlayerRejected` : `UNKNOWN_PLAYER`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.RosterTest"`. Attendu : échec de compilation.
- [ ] **Step 3: Implémenter** les trois fonctions.
- [ ] **Step 4: Lancer** — mêmes tests plus `RotationTest`. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(domain): roster edits between hands`.

### Task 5: Résultat de main (suivi des jetons, variante A)

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/domain/GameEngine.kt`
- Test: `app/src/test/java/com/pokerassistant/domain/HandResultTest.kt`

**Interfaces:**
- Consumes : `Game.finishHand(result)`, `HandResult(gains, payments)`.
- Produces :
  - `fun splitEvenly(total: Long, payerIds: List<Long>): Map<Long, Long>` (reste réparti d'1 en 1 aux premiers payeurs)
  - `finishHand(result)` applique le résultat : le tapis de chaque gagnant augmente de son gain, celui de chaque payeur baisse de son paiement ; un tapis à 0 passe le joueur en `ELIMINATED` ; si, après cela, un seul joueur non éliminé reste, la partie est terminée (`winner != null`), les rôles et le numéro de main ne changent pas ; sinon les rôles tournent sans compter les éliminés.
  - `result = null` : aucun tapis ne change (bouton « Passer »).
  - Erreurs : `GAIN_NOT_POSITIVE`, `PAYMENT_NOT_POSITIVE`, `PAYMENT_EXCEEDS_STACK`, `UNBALANCED` (somme des gains ≠ somme des paiements), `WINNER_ALSO_PAYS`, `UNKNOWN_PLAYER`, `GAME_OVER` (partie déjà terminée).
  - Si le suivi des jetons est désactivé dans les réglages, un `result` non nul est ignoré.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `winnerGainsAndPayersPay` : tapis 1000 chacun ; gain A = 300, paiements B = 200 et C = 100 → A 1300, B 800, C 900 ; total constant.
  - `splitEvenlyGivesRemainderToFirstPayers` : `splitEvenly(100, [B,C,D])` = `{B:34, C:33, D:33}`.
  - `paymentAboveStackRejectedAndNothingChanges` (Review Focus 4) : paiement de 1500 avec un tapis de 1000 → `Rejected([PAYMENT_EXCEEDS_STACK])`, partie identique.
  - `zeroOrNegativeGainRejected` → `GAIN_NOT_POSITIVE`.
  - `unbalancedRejected` : gains 300, paiements 200 → `UNBALANCED`.
  - `playerCannotBothWinAndPay` → `WINNER_ALSO_PAYS`.
  - `playerAtZeroIsEliminatedAndSkippedForRoles` : B paie tout son tapis → statut `ELIMINATED`, aucun rôle à la main suivante.
  - `lastSurvivorEndsTheGame` : 2 joueurs, A prend tout → `winner` = A, `handNumber` inchangé ; un nouvel appel de `finishHand` → `Rejected([GAME_OVER])`.
  - `nullResultLeavesStacksUntouched`.
  - `chipTrackingDisabledIgnoresResult`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.HandResultTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** dans `finishHand` : valider d'abord toute la saisie (on cumule toutes les erreurs), puis appliquer. Les blinds ne sont pas déduites automatiquement : elles font partie des paiements saisis.
- [ ] **Step 4: Lancer** — tous les tests du domaine. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(domain): hand results with stack tracking`.

### Task 6: Annulation et réglages en cours de partie

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/domain/GameEngine.kt`
- Test: `app/src/test/java/com/pokerassistant/domain/UndoSettingsTest.kt`

**Interfaces:**
- Produces :
  - `fun Game.undo(): Outcome` (restaure le dernier instantané de `history` ; `NOTHING_TO_UNDO` si vide)
  - `fun Game.withSettings(settings: Settings): Outcome` (refuse si `settings.validate()` n'est pas vide, ou si `startingStack` change : `STARTING_STACK_LOCKED`)

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `undoRestoresStacksRolesAndHandNumber` : après `finishHand(result)`, `undo()` renvoie exactement la partie d'avant.
  - `undoAcrossLevelBoundaryRestoresLevel` (Review Focus 5) : `handsPerLevel = 2`, jouer 2 mains, `settings.levelAt(game.handNumber)` est le niveau 1 ; `undo()` → niveau 0.
  - `undoAfterGameOverReopensTheGame` : après la fin de partie, `undo()` → `winner == null`.
  - `undoWithNothingRejected` → `NOTHING_TO_UNDO`.
  - `canUndoMultipleHandsOneByOne` : trois mains, trois annulations.
  - `settingsCanBeChangedMidGameButNotStartingStack`.
  - `invalidSettingsRejected` : `handsPerLevel = 0` → `HANDS_PER_LEVEL_NOT_POSITIVE`.
  - `changedSettingsDoNotAlterHistory`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.UndoSettingsTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** `undo` et `withSettings`.
- [ ] **Step 4: Lancer** — tous les tests du domaine. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(domain): undo and mid-game settings`.

### Task 7: Sauvegarde locale

**Files:**
- Create: `app/src/main/java/com/pokerassistant/data/GameStore.kt`
- Test: `app/src/test/java/com/pokerassistant/data/GameStoreTest.kt`

**Interfaces:**
- Consumes : `Game` (sérialisable, tâche 2).
- Produces : `class GameStore(private val file: File) { fun load(): Game?; fun save(game: Game); fun clear() }`. `Json { ignoreUnknownKeys = true; encodeDefaults = true }`. L'écriture passe par un fichier temporaire puis un renommage.

- [ ] **Step 1: Écrire les tests qui échouent** (avec `TemporaryFolder`) :
  - `saveThenLoadRoundTripsGameWithHistory`.
  - `loadReturnsNullWhenFileMissing`.
  - `loadReturnsNullWhenFileEmptyOrCorrupt` (Review Focus 2) : contenus `""`, `"{"`, `"not json"`, JSON valide d'un autre type → `null`, sans exception.
  - `clearDeletesTheFile`.
  - `saveOverwritesPreviousGame`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.GameStoreTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** `GameStore` : `load` attrape toute exception de lecture ou de décodage et renvoie `null`.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(data): local game store`.

### Task 8: GameViewModel

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/GameViewModel.kt`
- Test: `app/src/test/java/com/pokerassistant/ui/GameViewModelTest.kt`

**Interfaces:**
- Consumes : `GameStore`, fonctions du domaine.
- Produces : `class GameViewModel(private val store: GameStore) : ViewModel()` avec :
  - `val game: StateFlow<Game?>` (initialisé par `store.load()`)
  - `fun startNewGame(names: List<String>, settings: Settings): List<GameError>`
  - `fun finishHand(result: HandResult?): List<GameError>`
  - `fun addPlayer(name: String, afterPlayerId: Long, stack: Long): List<GameError>`
  - `fun setPlayerStatus(playerId: Long, status: PlayerStatus): List<GameError>`
  - `fun movePlayer(playerId: Long, toIndex: Int): List<GameError>`
  - `fun updateSettings(settings: Settings): List<GameError>`
  - `fun undo(): List<GameError>`
  - `fun abandonGame()`
  - Chaque action renvoie la liste d'erreurs (vide = succès) ; en cas de succès l'état est mis à jour et sauvegardé tout de suite ; en cas de refus rien ne change ni n'est écrit. Pas de coroutines : actions synchrones.

- [ ] **Step 1: Écrire les tests qui échouent** (store sur dossier temporaire) :
  - `startsWithoutGameWhenStoreEmpty`, `resumesSavedGameOnCreation`.
  - `startNewGamePersistsGame` : un nouveau `GameViewModel` sur le même fichier retrouve la partie.
  - `rejectedActionKeepsStateAndFileUntouched`.
  - `finishHandPersistsAfterEachHand`.
  - `abandonGameClearsStateAndFile`.
  - `undoPersists`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.GameViewModelTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** avec `MutableStateFlow`.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): game view model`.

### Task 9: Thème, mise en page circulaire, composants de base

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/theme/Theme.kt`, `ui/components/SeatLayout.kt`, `ui/components/RoleBadge.kt`, `ui/components/PlayerSeat.kt`, `ui/components/TableFelt.kt`
- Test: `app/src/test/java/com/pokerassistant/ui/components/SeatLayoutTest.kt`, `ComponentsTest.kt` (Robolectric + `createComposeRule`)

**Interfaces:**
- Produces :
  - `@Composable fun PokerTheme(content: @Composable () -> Unit)` (thème sombre fixe, couleurs des Global Constraints, police système)
  - `data class SeatPosition(val x: Float, val y: Float)` et `fun seatPositions(count: Int): List<SeatPosition>` (valeurs de −1 à 1 sur une ellipse ; la place 0 est en haut au centre `(0,-1)`, les suivantes dans le sens des aiguilles d'une montre)
  - `enum class Role { DEALER, SMALL_BLIND, BIG_BLIND }`
  - `@Composable fun RoleBadge(role: Role)` (texte « D », « PB », « GB » ; `contentDescription` « Dealer », « Petite blind », « Grosse blind »)
  - `@Composable fun PlayerSeat(player: Player, role: Role?, showStack: Boolean, modifier: Modifier)` (avatar rond avec initiale, nom, tapis seulement si `showStack` ; un joueur absent est atténué, un éliminé est barré)
  - `@Composable fun TableFelt(modifier: Modifier)` (ovale avec le seul dégradé de l'app)

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `seatPositionsFourSeatsAreTopRightBottomLeft` : `(0,-1)`, `(1,0)`, `(0,1)`, `(-1,0)` à 1e-4 près.
  - `seatPositionsAreDistinctFor2To10Seats` : toutes les places différentes entre elles pour 2 à 10.
  - `roleBadgeShowsLetters` : « D », « PB », « GB » présents ; descriptions d'accessibilité présentes.
  - `playerSeatHidesStackWhenTrackingOff` : le texte « 1 850 » (tapis formaté avec espace fine) n'existe pas quand `showStack = false`.
  - `longNameStaysOnOneLineEllipsized` (16 caractères) : le composant s'affiche sans erreur.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.components.*"`. Attendu : échec.
- [ ] **Step 3: Implémenter** les composants en reprenant les tailles de la maquette (avatar 46 dp, badge 22 dp avec liseré `#0A0B0F`, dégradé du tapis 160°). Un `fun formatStack(value: Long): String` regroupe les milliers par espace.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): theme, seat layout, core components`.

### Task 10: Écran de jeu

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/game/GameScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/com/pokerassistant/ui/game/GameScreenTest.kt`

**Interfaces:**
- Consumes : composants de la tâche 9, `Settings.levelAt`, `handsUntilNextLevel`, `nextLevelAt`.
- Produces : `@Composable fun GameScreen(game: Game, canAdvance: Boolean, onNextHand: () -> Unit, onOpenRules: () -> Unit, onOpenPlayers: () -> Unit, onOpenSettings: () -> Unit, onUndo: (() -> Unit)?)` — `onUndo` est null quand il n'y a rien à annuler. Éléments : en-tête « MAIN n · NIVEAU m », blinds en grand, ligne « Prochain niveau dans k mains · SB / BB » (absente si la montée est désactivée ou au dernier niveau), table avec les joueurs placés par `seatPositions`, légende des trois rôles, bouton principal « Main suivante », actions secondaires (règles, joueurs, réglages, annuler) en barre discrète.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `showsHandLevelAndBlinds` : « MAIN 7 · NIVEAU 2 » et « 50 / 100 » pour une partie à la main 7.
  - `nextLevelLineHiddenWhenEscalationDisabled`.
  - `stacksHiddenWhenTrackingDisabled`.
  - `nextHandButtonCallsCallbackAndIsDisabledWhenCannotAdvance`.
  - `undoActionHiddenWhenNothingToUndo`.
  - `tenPlayersAllRendered` : dix noms présents.
  - `eachRoleBadgeAppearsOnItsPlayer` : un seul « D », un seul « PB », un seul « GB » (à 2 joueurs, le dealer porte « D » et « PB »).
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.GameScreenTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** l'écran selon la maquette. Le bouton « Main suivante » est un bouton blanc plein de 54 dp de haut, bord arrondi complet.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Capture et comparaison** — test Roborazzi `GameScreenScreenshotTest` qui enregistre une image de l'écran avec 6 joueurs (même contenu que la maquette) et une avec 10 joueurs : `./gradlew :app:recordRoborazziDebug`. Ouvrir les deux PNG, les comparer à la maquette. Corriger les écarts de couleurs, de tailles ou de chevauchement, surtout à 10 joueurs (point de lisibilité du spec).
- [ ] **Step 6: Commit** — `feat(ui): game screen`.

### Task 11: Écran de fin de main (variante A)

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/hand/HandResultScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/com/pokerassistant/ui/hand/HandResultScreenTest.kt`

**Interfaces:**
- Consumes : `HandResult`, `splitEvenly`, `GameError`.
- Produces : `@Composable fun HandResultScreen(players: List<Player>, onValidate: (HandResult) -> List<GameError>, onSkip: () -> Unit, onCancel: () -> Unit)`. Étape 1 : toucher les gagnants et saisir le gain de chacun (clavier numérique). Étape 2 : toucher les payeurs, montant du total gagné réparti à parts égales avec `splitEvenly`, chaque part modifiable. Un total restant « à répartir » affiche l'écart ; « Valider » appelle `onValidate` et affiche les messages d'erreur retournés. N'affiche que les joueurs actifs ; « Passer » appelle `onSkip`.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `selectingWinnerAndPayerValidatesBalancedResult` : A gagne 300 payé par B seul → `onValidate` reçoit `HandResult({A:300},{B:300})`.
  - `severalPayersSplitEvenlyByDefault` : B et C paient 300 → 150 / 150.
  - `nonNumericOrEmptyGainShowsErrorAndDoesNotCallValidate` (Review Focus 4).
  - `errorsReturnedByValidateAreShown` : `onValidate` renvoie `[PAYMENT_EXCEEDS_STACK]` → message visible.
  - `absentAndEliminatedPlayersNotListed`.
  - `skipCallsOnSkip`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.HandResultScreenTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** l'écran. Entrées numériques filtrées sur les chiffres, 12 chiffres au plus.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): hand result screen`.

### Task 12: Écran de configuration d'une partie

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/setup/SetupScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/com/pokerassistant/ui/setup/SetupScreenTest.kt`

**Interfaces:**
- Consumes : `Settings`, `BlindLevels.generate`, `validateNames`, `Settings.validate`.
- Produces : `@Composable fun SetupScreen(onStart: (names: List<String>, settings: Settings) -> List<GameError>)`. Contenu : liste de noms dans l'ordre des places (2 au départ, ajouter jusqu'à 10, supprimer, déplacer), tapis de départ, interrupteur « Suivi des jetons », interrupteur « Montée des blinds » avec N mains par niveau et grosse blind de départ (la liste de niveaux est générée par `BlindLevels.generate`).

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `startButtonCallsOnStartWithTrimmedNamesInOrder`.
  - `errorsFromOnStartAreDisplayed` (noms en double, vide, 11 joueurs).
  - `addPlayerButtonDisabledAtTen`.
  - `escalationFieldsHiddenWhenEscalationOff`.
  - `settingsPassedMatchTheForm` : tapis 500, N = 5, grosse blind 40, suivi des jetons désactivé → `Settings` correspondant.
  - `nonPositiveStackOrHandsPerLevelShowsError` (Review Focus 5).
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.SetupScreenTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter**. Valeurs initiales : celles des `Settings` par défaut.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): setup screen`.

### Task 13: Joueurs et réglages en cours de partie

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/manage/PlayersScreen.kt`, `ui/manage/SettingsScreen.kt`
- Modify: `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/com/pokerassistant/ui/manage/PlayersScreenTest.kt`, `SettingsScreenTest.kt`

**Interfaces:**
- Consumes : `Game`, `PlayerStatus`, `Settings`.
- Produces :
  - `@Composable fun PlayersScreen(game: Game, onAdd: (name: String, afterPlayerId: Long, stack: Long) -> List<GameError>, onSetStatus: (Long, PlayerStatus) -> List<GameError>, onMove: (Long, Int) -> List<GameError>, onBack: () -> Unit)`. Liste dans l'ordre des places, bouton absent/présent par joueur, haut/bas pour déplacer, ajout avec choix du joueur après lequel on s'assoit et tapis de départ pré-rempli. Un bandeau rappelle que les changements comptent à partir de la main suivante.
  - `@Composable fun SettingsScreen(settings: Settings, onChange: (Settings) -> List<GameError>, onBack: () -> Unit)`. Les mêmes réglages que la tâche 12 sauf le tapis de départ, affiché sans modification.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `toggleAbsentCallsOnSetStatus`, `eliminatedPlayerHasNoToggle`.
  - `addPlayerFormPassesNameAfterIdAndStack`, `addErrorsShown`.
  - `moveUpAndDownCallOnMoveWithNewIndex`, `firstPlayerCannotMoveUp`.
  - `settingsScreenShowsStartingStackReadOnly`.
  - `settingsChangeCallsOnChangeAndShowsReturnedErrors`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.manage.*"`. Attendu : échec.
- [ ] **Step 3: Implémenter** les deux écrans.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): players and settings screens`.

### Task 14: Rappels de règles

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/rules/RulesContent.kt`, `ui/rules/RulesScreen.kt`
- Test: `app/src/test/java/com/pokerassistant/ui/rules/RulesTest.kt`

**Interfaces:**
- Produces :
  - `data class RulesSection(val title: String, val lines: List<String>)` et `val rulesSections: List<RulesSection>` (texte français en dur)
  - `@Composable fun RulesScreen(onBack: () -> Unit)`
- Contenu des sections, dans l'ordre : « Classement des mains » (dix lignes de la quinte flush royale à la carte haute : quinte flush royale, quinte flush, carré, full, couleur, quinte, brelan, double paire, paire, carte haute) ; « Déroulement d'une main » (blinds, flop, turn, river, abattage) ; « Relances et all-in » ; « Cas difficiles » (égalité, partage du pot, pots annexes).

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `sectionsAreInSpecOrder` : les quatre titres ci-dessus dans cet ordre.
  - `handRankingHasTenEntriesStrongestFirst` : 10 lignes, la première contient « Quinte flush royale », la dernière « Carte haute ».
  - `screenShowsEverySectionTitle` (Robolectric) et `backButtonCallsOnBack`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.RulesTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** le contenu et l'écran défilant.
- [ ] **Step 4: Lancer** — mêmes tests. Attendu : PASS.
- [ ] **Step 5: Commit** — `feat(ui): rules reminders`.

### Task 15: Assemblage de l'app

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/PokerApp.kt`, `ui/game/GameOverScreen.kt`
- Modify: `app/src/main/java/com/pokerassistant/MainActivity.kt`, `app/src/main/res/values/strings.xml`
- Test: `app/src/test/java/com/pokerassistant/ui/PokerAppTest.kt`

**Interfaces:**
- Consumes : tous les écrans, `GameViewModel`, `GameStore`.
- Produces :
  - `@Composable fun PokerApp(viewModel: GameViewModel)` : écrans par un état simple (`sealed interface Screen { Setup, Game, HandResult, Players, Settings, Rules }`, `rememberSaveable`), pas de bibliothèque de navigation. L'écran de départ est `Game` si une partie est sauvegardée, sinon `Setup`.
  - `@Composable fun GameOverScreen(winner: Player, onUndo: () -> Unit, onNewGame: () -> Unit)`.
  - `MainActivity` crée `GameViewModel(GameStore(File(filesDir, "game.json")))`, garde l'écran allumé (`FLAG_KEEP_SCREEN_ON` sur la fenêtre) et fournit un retour haptique léger (`HapticFeedbackType`) sur « Main suivante ».
  - « Main suivante » ouvre `HandResultScreen` si le suivi des jetons est actif, sinon appelle directement `viewModel.finishHand(null)`.
  - « Nouvelle partie » demande une confirmation avant de remplacer la partie.

- [ ] **Step 1: Écrire les tests qui échouent** :
  - `startsOnSetupWhenNoSavedGame` et `startsOnGameScreenWhenSavedGameExists` (Review Focus 2 : un fichier corrompu mène à l'écran de configuration).
  - `startingAGameShowsGameScreenWithFirstPlayerAsDealer`.
  - `nextHandWithTrackingOffAdvancesDirectly`.
  - `nextHandWithTrackingOnOpensHandResultScreen`.
  - `gameOverScreenShowsWinnerAndUndoReopensGame`.
  - `newGameAsksConfirmationBeforeReplacing`.
- [ ] **Step 2: Lancer** — `./gradlew :app:testDebugUnitTest --tests "*.PokerAppTest"`. Attendu : échec.
- [ ] **Step 3: Implémenter** `PokerApp`, `GameOverScreen` et `MainActivity`.
- [ ] **Step 4: Lancer toute la suite et construire** — `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Attendu : `BUILD SUCCESSFUL`, tous les tests passent.
- [ ] **Step 5: Vérifier sur un appareil** — sans émulateur dans `.tools`, l'APK de `app/build/outputs/apk/debug` est à installer par l'utilisateur sur son téléphone. Parcours à lui faire essayer : lancer une partie à 4 joueurs, trois mains avec le suivi des jetons, annuler, couper l'app puis la rouvrir (la partie revient), la règle des blinds après N mains, la fin de partie. Le dire clairement dans le compte rendu : ce parcours n'est pas vérifié sans appareil.
- [ ] **Step 6: Commit** — `feat: app shell, navigation, game over`.
