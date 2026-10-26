# Refonte visuelle pastel — plan d'implémentation

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Habiller toute l'app Poker Assistant dans l'esprit « Samsung Météo » en pastel : fond dégradé qui suit le niveau de blinds, cartes de verre, gros chiffres fins, jetons et cartes à jouer dessinés, règles illustrées.

**Architecture:** La couche métier (`domain`, `data`, `GameViewModel`) ne change pas. On ajoute un socle visuel (palette, dégradé piloté par le niveau, carte de verre) puis des composants dessinés en Compose (carte à jouer, pile de jetons, avatar), puis on refait chaque écran dessus. Les anciens jetons de couleur sombres restent définis jusqu'à la dernière tâche pour que l'app compile à chaque commit.

**Tech Stack:** Kotlin 2.0.21, Jetpack Compose (BOM 2024.10.01, aucune nouvelle dépendance), Material3, JUnit4, Robolectric 4.14.1 (`@Config(sdk = [34])`), Compose UI test, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-10-26-refonte-visuelle-design.md`. Maquettes qui font foi : `docs/superpowers/specs/maquette-refonte-pastel.html` (jeu aux niveaux 1/3/5/7 + page Mains) et `maquette-regles-deroule.html` (structure de la frise Déroulé uniquement ; ses couleurs sont remplacées par le pastel). L'ancien spec `2026-10-25-poker-assistant-design.md` reste valable pour tout le comportement.

## Global Constraints

- Avant toute commande Gradle : `export JAVA_HOME="C:/Users/Admin/Desktop/Poker Assistant/.tools/jdk"` (JDK 17). Tests : `./gradlew :app:testDebugUnitTest`. Le SDK est dans `.tools/android-sdk` (déclaré dans `local.properties`, non commité).
- Travailler sur la branche `feature/refonte-visuelle` créée depuis `main`. Messages de commit en anglais, style existant (`feat(ui): …`), terminés par `Co-Authored-By: Claude Sonnet 5.5 <noreply@anthropic.com>`.
- Aucun changement dans `domain/`, `data/`, `GameViewModel.kt`, `GameErrorMessages.kt`. Tous les tests existants hors `ui/` restent verts sans modification.
- Aucune nouvelle dépendance Gradle. Pas de flou d'arrière-plan : les cartes de verre sont des fonds blancs translucides.
- Textes en français. Chaîne nouvelle → `app/src/main/res/values/strings.xml` ; le contenu des règles reste en Kotlin dans `RulesContent.kt` comme aujourd'hui.
- Couleur de texte : uniquement `Ink` (`#1F2F4D`) et `InkSoft`, plus `OnInk` (blanc) sur fond encre. Aucune autre teinte de texte, aucune transparence qui éclaircit le texte : la hiérarchie passe par la taille et la graisse (seuls les contrôles désactivés peuvent être atténués). Contraste ≥ 4,5 : 1 de `Ink` et `InkSoft` sur les trois couleurs de chaque ancre du dégradé (les maquettes utilisent du texte à 60–70 % d'opacité qui ne passe pas : on s'en écarte).
- Dégradé : ancres aux indices de niveau 0, 2, 4, 6 (niveaux 1, 3, 5, 7 affichés) ; interpolation continue des trois couleurs entre ancres ; au-delà de l'indice 6 ou en dessous de 0 : l'ancre la plus proche. Sans partie ou montée désactivée : indice 0. Transition animée ≈ 1500 ms. Valeurs des ancres (haut / milieu / bas) : menthe `D3F5E8` `A6DCDC` `92BFD8` ; ciel `D6E8FF` `AEC9F6` `97ACE8` ; lavande `EADCFC` `CAB3F2` `A99BE0` ; pêche `FFE3CF` `FBBCB0` `E497B4`. Jetons (corps / tranche) : `6CC4B4`/`4A9C94`, `7AA2EE`/`5679C4`, `A98AF0`/`7B62C4`, `F28B78`/`C4604F`.
- Rôles : points de couleur Dealer blanc `FFFFFF`, Petite blind `8EC5FF`, Grosse blind `FFC58F`. Libellés de rôle : « DEALER », « PETITE BLIND », « GROSSE BLIND » ; à deux joueurs la carte du dealer porte « DEALER · PETITE BLIND ».
- Couleurs des joueurs, indexées par `(player.id - 1) % 10` : `FFB3C1`, `FFE08A`, `A8EBC9`, `B5C9FF`, `E2BDFF`, `9FE8EE`, `FFC8A2`, `A7D8FF`, `D5EC9C`, `E8D3B0`.
- Conserver tels quels les `testTag` (`name-$i`, `starting-stack`, `hands-per-level`, `start-big-blind`, `add-name`, `add-stack`, `after-$id`, `gain-$id`, `share-$id`), les libellés d'accessibilité et les chaînes existantes dont des tests dépendent, les cibles tactiles ≥ 48 dp, `formatStack` (U+00A0) et `safeDrawingPadding`.
- Ne pas corriger l'écran de démarrage blanc d'Android (refusé par le porteur du projet).

## Review Focus

- **Contraste** : le texte doit rester lisible sur les trois couleurs de chaque ancre du dégradé, y compris le bas (barre d'actions). Test en Tâche 1.
- **Montants énormes** : « 100 000 / 200 000 » ou un tapis à 7 chiffres ne doit ni chevaucher la pile de jetons ni passer à la ligne. Test en Tâche 3.
- **10 joueurs, noms de 16 caractères, joueurs absents ou éliminés** : la frise d'ordre ne doit pas se chevaucher ; les absents et éliminés sont atténués, les noms longs coupés avec « … ». Test en Tâche 3.
- **Deux joueurs** : une seule carte « DEALER · PETITE BLIND » puis la carte « GROSSE BLIND ». Test en Tâche 3.
- **Petit écran / grande police** : sur 360 × 640 dp et police ×1,3, « Main suivante » reste visible et tout le reste est atteignable en défilant. Test en Tâche 3.

---

### Task 1: Socle visuel — palette, dégradé, carte de verre, fond de l'app

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/ui/theme/Theme.kt`, `app/src/main/java/com/pokerassistant/ui/PokerApp.kt`, `app/src/main/res/values/themes.xml`
- Create: `app/src/main/java/com/pokerassistant/ui/theme/BlindGradient.kt`, `app/src/main/java/com/pokerassistant/ui/components/GlassCard.kt`
- Test: `app/src/test/java/com/pokerassistant/ui/theme/BlindGradientTest.kt`

**Interfaces:**
- Consumes: `Settings.levelIndexAt(hand: Int): Int` (domain, déjà utilisé par `GameScreen`).
- Produces (package `com.pokerassistant.ui.theme`):
  - tokens dans `Theme.kt` : `Ink`, `InkSoft`, `OnInk`, `GlassFill` (blanc 42 %), `GlassFillStrong` (blanc 70 %), `GlassBorder`, `DealerDot`, `SmallBlindDot`, `BigBlindDot`, `ErrorInk` ; les anciens tokens (`Background`, `SurfaceColor`, `TextPrimary`, …, `Felt*`) restent inchangés ;
  - `data class GradientStops(val top: Color, val mid: Color, val bottom: Color, val chip: Color, val chipEdge: Color)` ;
  - `fun blindGradient(levelIndex: Int): GradientStops` ;
  - `@Composable fun GradientBackground(levelIndex: Int, modifier: Modifier = Modifier, content: @Composable BoxScope.() -> Unit)` ;
  - `@Composable fun GlassCard(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit)` (package `ui.components`, forme 20 dp, `GlassFill`, liseré `GlassBorder` 1 dp, légère ombre).

- [ ] **Step 1: Write the failing tests** in `BlindGradientTest.kt` (JUnit4 simple, sans Robolectric) :
  - `anchorsMatchTheSpecValues` : `blindGradient(0).top == Color(0xFFD3F5E8)`, `blindGradient(2).mid == Color(0xFFAEC9F6)`, `blindGradient(4).bottom == Color(0xFFA99BE0)`, `blindGradient(6).chip == Color(0xFFF28B78)`.
  - `clampsOutsideTheRange` : `blindGradient(-3) == blindGradient(0)` et `blindGradient(40) == blindGradient(6)`.
  - `interpolatesBetweenAnchors` : `blindGradient(1).top` est strictement entre `blindGradient(0).top` et `blindGradient(2).top` composante par composante (rouge, vert, bleu).
  - `inkAndInkSoftReadOnEveryGradientColor` : pour les indices 0 à 6, pour `top`, `mid` et `bottom`, le rapport de contraste WCAG (luminance relative sRGB, `(L1+0.05)/(L2+0.05)`) de `Ink` et de `InkSoft` avec cette couleur est ≥ 4,5.
  - `inkOnInkButtonReads` : contraste `OnInk` sur `Ink` ≥ 4,5.

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.BlindGradientTest"`. Expected: échec de compilation (symboles inconnus).

- [ ] **Step 3: Implement** `BlindGradient.kt` : table des quatre ancres (valeurs des Global Constraints), `blindGradient` interpole avec `androidx.compose.ui.graphics.lerp` entre les deux ancres encadrantes (indice divisé par 2). `GradientBackground` : `Box(fillMaxSize)`, trois `animateColorAsState(tween(1500))` pour `top`/`mid`/`bottom`, dessin dans `drawBehind` d'un `Brush.linearGradient` d'environ 165° (de `Offset(0,0)` vers `Offset(size.width * 0.27f, size.height)`) ; le contenu est posé par-dessus. Dans `Theme.kt` : ajouter les tokens ; `InkSoft` = `#2D3D5C`, à assombrir jusqu'à ce que le test de contraste passe ; passer `PokerTheme` en `lightColorScheme` (`primary = Ink`, `onPrimary = OnInk`, `background = Color.Transparent`, `onBackground = Ink`, `surface = Color(0xFFF7F9FD)`, `onSurface = Ink`) en gardant la typographie actuelle. `GlassCard` : `Column` avec `shadow(6.dp, shape, clip = false, ambientColor = Ink.copy(alpha = 0.08f))`, `background(GlassFill, shape)`, `border(1.dp, GlassBorder, shape)`.

- [ ] **Step 4: Wire the app.** Dans `PokerApp.kt`, remplacer le `Box(Modifier.fillMaxSize().background(Background).safeDrawingPadding())` racine par `GradientBackground(levelIndex)` contenant `Box(Modifier.fillMaxSize().safeDrawingPadding())`, avec `levelIndex = current?.let { it.settings.levelIndexAt(it.handNumber) } ?: 0`. Les `AlertDialog` prennent `containerColor = Color(0xFFF7F9FD)`, titre `Ink`, texte `InkSoft`, boutons `Ink`. `Banner` devient une pastille `GlassCard` centrée (texte `InkSoft`). `themes.xml` : parent `android:Theme.Material.Light.NoActionBar`, `windowBackground` `#D3F5E8`, barres d'état et de navigation transparentes, `windowLightStatusBar` à `true` ; ajouter `app/src/main/res/values-v27/themes.xml` avec `windowLightNavigationBar` à `true`.

- [ ] **Step 5: Run** `./gradlew :app:testDebugUnitTest :app:assembleDebug`. Expected: `BUILD SUCCESSFUL`, tous les tests verts (les écrans non migrés gardent leur look sombre, ce qui est normal à ce stade).

- [ ] **Step 6: Commit** — `feat(ui): pastel palette, blind-level gradient background and glass card`.

---

### Task 2: Composants dessinés — carte à jouer, pile de jetons, avatar

**Files:**
- Create: `app/src/main/java/com/pokerassistant/ui/components/PlayingCard.kt`, `ChipStack.kt`, `PlayerAvatar.kt`
- Test: `app/src/test/java/com/pokerassistant/ui/components/DrawnComponentsTest.kt`

**Interfaces:**
- Consumes: `blindGradient(levelIndex).chip / chipEdge` (Tâche 1), `Player` (domain : `id: Long`, `name`, `stack`, `status`).
- Produces (package `ui.components`) :
  - `enum class Suit(val symbol: String, val frenchName: String, val red: Boolean)` : `SPADES("♠","pique",false)`, `HEARTS("♥","cœur",true)`, `DIAMONDS("♦","carreau",true)`, `CLUBS("♣","trèfle",false)` ;
  - `data class CardFace(val rank: String, val suit: Suit)` avec `rank` parmi `A K Q J 10 9 8 7 6 5 4 3 2`, et `fun CardFace.description(): String` (« As de pique », « Roi de cœur », « Dame de carreau », « Valet de trèfle », « 10 de pique ») ;
  - `enum class CardSize(val width: Dp, val height: Dp)` : `Normal(40.dp, 56.dp)`, `Small(30.dp, 42.dp)` ;
  - `@Composable fun PlayingCard(face: CardFace?, modifier: Modifier = Modifier, size: CardSize = CardSize.Normal, dimmed: Boolean = false)` — `face = null` dessine le dos (blanc, cadre intérieur aux couleurs du jeton `chip`) ; la carte est un nœud d'accessibilité avec `contentDescription` = `face.description()` (« Carte face cachée » pour le dos) ;
  - `fun chipCount(levelIndex: Int): Int` ; `@Composable fun ChipStack(levelIndex: Int, modifier: Modifier = Modifier)` (ellipses empilées, une sur deux blanche, pointillés, tranche plus sombre, décalage horizontal ≤ 2 dp, de bas en haut) ;
  - `fun playerColor(playerId: Long): Color` ; `@Composable fun PlayerAvatar(player: Player, size: Dp = 40.dp, modifier: Modifier = Modifier)` (disque de la couleur du joueur, liseré blanc 2 dp, relief léger, initiale en `Ink`, sans sémantique propre : l'appelant décrit).

- [ ] **Step 1: Write the failing tests** in `DrawnComponentsTest.kt` :
  - `chipCountGrowsWithLevelAndIsCapped` : `chipCount(0) == 4`, `chipCount(2) == 6`, `chipCount(4) == 9`, `chipCount(6) == 12`, `chipCount(40) == 12`, `chipCount(-5) == 3` (formule `(3 + (levelIndex + 1) * 1.3).toInt().coerceIn(3, 12)`).
  - `playerColorsAreTenDistinctValuesThatWrap` : `(1L..10L).map(::playerColor).toSet().size == 10` et `playerColor(11) == playerColor(1)`, `playerColor(1) == Color(0xFFFFB3C1)`.
  - `cardDescriptionsAreFrench` : `CardFace("A", Suit.SPADES).description() == "As de pique"`, `("10", HEARTS)` → « 10 de cœur », `("Q", DIAMONDS)` → « Dame de carreau », `("J", CLUBS)` → « Valet de trèfle », `("K", SPADES)` → « Roi de pique ».
  - (Robolectric, `PokerTheme`) `playingCardExposesItsDescription` : `PlayingCard(CardFace("K", Suit.HEARTS))` → `onNodeWithContentDescription("Roi de cœur")` affiché ; `PlayingCard(null)` → « Carte face cachée ».
  - `playerAvatarShowsTheUppercaseInitial` : `PlayerAvatar(Player(1, "léa", 100))` → texte « L » (`useUnmergedTree = true`).

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.DrawnComponentsTest"`. Expected: échec de compilation.

- [ ] **Step 3: Implement** les trois fichiers selon les interfaces. Carte : fond blanc, coins 6 dp, ombre légère, rang et symbole en haut à gauche, grand symbole au centre ; rouge `#E5586B` pour cœur et carreau, `#1C1C28` pour pique et trèfle ; `dimmed` = alpha 0,4 sans ombre. Mise à l'échelle des textes selon `CardSize`. Pile de jetons : `Canvas` de ratio 92 × 122, jeton d'ellipse `rx` 28 / `ry` 8 / épaisseur 8 (unités de la maquette, mises à l'échelle à la taille reçue).

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest --tests "*.DrawnComponentsTest"`. Expected: PASS.

- [ ] **Step 5: Commit** — `feat(ui): drawn playing card, chip stack and player avatar`.

---

### Task 3: Écran de jeu (piste B, rôles en grand)

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/ui/game/GameScreen.kt`, `app/src/main/res/values/strings.xml`, `app/src/test/java/com/pokerassistant/ui/game/GameScreenTest.kt`, `GameScreenScreenshotTest.kt`, `app/src/test/java/com/pokerassistant/ui/PokerAppTest.kt` et `PokerAppScreenshotTest.kt` (seulement si leurs assertions visent l'ancien écran)
- Delete: `ui/components/TableFelt.kt`, `PlayerSeat.kt`, `RoleBadge.kt`, `SeatLayout.kt`, `app/src/test/.../ui/components/SeatLayoutTest.kt`, et dans `ComponentsTest.kt` les tests de `RoleBadge` et `PlayerSeat` (garder `formatStack…`)
- Create: `app/src/main/java/com/pokerassistant/ui/game/RoleCards.kt`, `OrderStrip.kt`

**Interfaces:**
- Consumes: Tâches 1 et 2 ; `Game` (`players`, `roles` avec `dealerId` / `smallBlindId` / `bigBlindId`, `settings`, `handNumber`), `settings.levelAt(hand)`, `handsUntilNextLevel`, `nextLevelAt`, `levelIndexAt`, `formatStack`.
- Produces: `GameScreen(game, canAdvance, onNextHand, onOpenRules, onOpenPlayers, onOpenSettings, onUndo)` (signature inchangée) ; `fun bigBlindFontSize(text: String): TextUnit` (≤ 8 caractères 44 sp, ≤ 11 → 36 sp, ≤ 14 → 30 sp, sinon 26 sp) ; `internal fun roleCardsOf(game: Game): List<RoleCardModel>` avec `data class RoleCardModel(val caption: String, val player: Player, val amount: Long?)`.

Structure : le contenu au-dessus du bouton est dans un `Column` à `verticalScroll` ; « Main suivante » (54 dp, pilule `Ink`, texte `OnInk`, désactivé = verre) et la barre Annuler · Règles · Joueurs · Réglages (texte `InkSoft`, 14 sp) restent fixes en bas. De haut en bas : en-tête « MAIN n · NIVEAU m » (11 sp, espacé) ; ligne blinds (gauche : numéro en `ExtraLight`, taille `bigBlindFontSize`, une ligne, sans retour à la ligne ; dessous « PETITE · GROSSE BLIND » ; à droite `ChipStack` 92 × 122 dp, ramenée à 64 dp de large si le texte des blinds dépasse 11 caractères) ; `GlassCard` « Prochain niveau dans k mains · montant » (texte d'un seul nœud, mains en gras, comme aujourd'hui) avec barre de progression `(handsPerLevel - k) / handsPerLevel`, masquée si la montée est désactivée ; trois cartes de rôle `GlassCard` (avatar 42 dp, légende en petites capitales précédée du point de rôle, nom 19 sp, à droite le montant à miser pour les blinds, `formatStack`) — chaque carte est un seul nœud d'accessibilité fusionné ; « ORDRE AUTOUR DE LA TABLE » puis `OrderStrip`.

`OrderStrip` : `Row` à défilement horizontal de tous les joueurs dans l'ordre des places, reliés par un trait de 2 dp ; item = `PlayerAvatar` 28 dp + point de rôle éventuel + prénom (10 sp, une ligne, ellipse) + tapis (10 sp) seulement si le suivi des jetons est actif ; les joueurs non `ACTIVE` sont à 0,45 d'alpha, les éliminés barrés.

- [ ] **Step 1: Write the failing tests.** Réécrire `GameScreenTest.kt` (mêmes helpers `sampleGame` / `sampleLevels`) : conserver tels quels `showsHandLevelAndBlinds`, `nextLevelLineSaysOneHandInSingular`, `nextLevelLineHiddenWhenEscalationDisabled`, `nextHandButtonCallsCallbackAndIsDisabledWhenCannotAdvance`, `secondaryActionsCallTheirCallbacks`, `undoActionHiddenWhenNothingToUndo`, `stacksHiddenWhenTrackingDisabled`, `stacksShownWhenTrackingEnabled` (les noms apparaissent maintenant deux fois : utiliser `onAllNodesWithText(...)` ou l'arbre non fusionné pour la frise). Ajouter :
  - `roleCardsNameTheRightPlayers` : sur `sampleGame()`, un nœud fusionné `hasText("Léa") and hasText("DEALER")`, `hasText("Tom") and hasText("PETITE BLIND") and hasText("50")`, `hasText("Sam") and hasText("GROSSE BLIND") and hasText("100")`.
  - `headsUpHasOneDealerAndSmallBlindCard` (Review Focus) : `sampleGame(names = listOf("Léa", "Tom"))` → un nœud `hasText("Léa") and hasText("DEALER · PETITE BLIND")` et un nœud `hasText("Tom") and hasText("GROSSE BLIND")` ; aucun nœud « PETITE BLIND » seul.
  - `tenPlayersAreAllInTheOrderStrip` (Review Focus) : 10 noms, tous existent (arbre non fusionné) ; avec « Marie-Antoinette » (16 caractères) la ligne est coupée par une ellipse (test en `GraphicsMode.NATIVE`, comme l'ancien `sixteenCharacterName…`) ; un joueur `ABSENT` reste présent dans la frise.
  - `bigBlindFontSizeShrinksWithLength` : `bigBlindFontSize("50 / 100") == 44.sp`, `"1 000 / 2 000"` (avec U+00A0) → 30 sp, `"100 000 / 200 000"` → 26 sp.
  - `hugeBlindsStayOnOneLine` (Review Focus) : `Settings` avec un niveau `BlindLevel(100000, 200000)` : le nœud « 100 000 / 200 000 » existe et `lineCount == 1` (GraphicsMode.NATIVE).
  - `smallScreenAndLargeFontKeepTheMainButtonReachable` (Review Focus) : `@Config(qualifiers = "w360dp-h640dp")`, police ×1,3 via `LocalDensity` modifié ; « Main suivante » est `assertIsDisplayed`, et `onNodeWithText("ORDRE AUTOUR DE LA TABLE").performScrollTo()` réussit.
  - `progressBarIsHiddenWhenEscalationIsOff` n'est pas requis ; la carte entière disparaît (couvert par `nextLevelLineHiddenWhenEscalationDisabled`).

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.GameScreenTest"`. Expected: échec (compilation ou assertions).

- [ ] **Step 3: Implement** `GameScreen.kt`, `RoleCards.kt`, `OrderStrip.kt` ; chaînes à ajouter : `game_blinds_label` (« PETITE · GROSSE BLIND »), `role_dealer_caption` (« DEALER »), `role_small_blind_caption` (« PETITE BLIND »), `role_big_blind_caption` (« GROSSE BLIND »), `role_dealer_small_blind_caption` (« DEALER · PETITE BLIND »), `game_order_title` (« ORDRE AUTOUR DE LA TABLE »). Supprimer les fichiers listés (et `game_table_suit`, `role_*_letter`, `role_*_description` seulement s'ils ne sont plus utilisés, vérifier par recherche). Mettre à jour `GameScreenScreenshotTest` (6 joueurs, 2 joueurs, 10 joueurs) et corriger `PokerAppTest` / `PokerAppScreenshotTest` si leurs assertions visent l'ancien écran.

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: tout vert.

- [ ] **Step 5: Visual check.** `./gradlew :app:recordRoborazziDebug`, ouvrir les PNG de `app/build/outputs/roborazzi/` (`game_6_players`, `game_2_players`, `game_10_players`) et les comparer à `maquette-refonte-pastel.html` : couleurs, taille des blinds, pile de jetons sans chevauchement, frise lisible à 10 joueurs. Corriger les écarts puis relancer le test.

- [ ] **Step 6: Commit** — `feat(ui): game screen with role cards, order strip and chip stack`.

---

### Task 4: Règles — page à onglets et onglet « Mains »

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/ui/rules/RulesContent.kt`, `RulesScreen.kt`, `app/src/test/java/com/pokerassistant/ui/rules/RulesTest.kt`
- Create: `app/src/main/java/com/pokerassistant/ui/rules/HandsTab.kt`

**Interfaces:**
- Consumes: `PlayingCard`, `CardFace`, `Suit`, `CardSize` (Tâche 2) ; `GlassCard`, `GradientBackground` déjà fourni par la racine ; `BackButton` (existant, `ui.manage`).
- Produces: `enum class RulesTab(val label: String) { MAINS("Mains"), DEROULE("Déroulé"), RELANCES("Relances"), CAS_DURS("Cas durs") }` ; `data class HandExample(val name: String, val definition: String, val cards: List<CardFace>, val counted: Int)` ; `val handExamples: List<HandExample>` ; `@Composable fun RulesScreen(onBack: () -> Unit)` (signature inchangée) qui affiche le titre « Règles » (34 sp, `ExtraLight`), les quatre pilules (sélection = `Ink` / texte `OnInk`, sinon verre ; `selectable(role = Role.Tab)`, état gardé par `rememberSaveable`), le contenu de l'onglet dans un `verticalScroll`, et `BackButton` fixe en bas. Les onglets autres que « Mains » affichent provisoirement un `GlassCard` vide (remplis en Tâche 5).

Les dix exemples, dans cet ordre, `counted` = nombre de cartes de gauche qui forment la main (les autres sont atténuées) :
1. Quinte flush royale — « 10 à l'As, même couleur » — A♠ K♠ Q♠ J♠ 10♠ — 5
2. Quinte flush — « 5 cartes qui se suivent, même couleur » — 9♥ 8♥ 7♥ 6♥ 5♥ — 5
3. Carré — « 4 cartes de même valeur » — K♠ K♥ K♦ K♣ 3♦ — 4
4. Full — « Un brelan et une paire » — Q♠ Q♥ Q♦ 8♣ 8♠ — 5
5. Couleur — « 5 cartes de même couleur, sans suite » — A♦ J♦ 8♦ 6♦ 3♦ — 5
6. Quinte — « 5 cartes qui se suivent, couleurs mélangées (l'As vaut haut ou bas : A-2-3-4-5 ou 10-V-D-R-A, pas de R-A-2) » — 9♠ 8♥ 7♦ 6♣ 5♠ — 5
7. Brelan — « 3 cartes de même valeur » — 7♠ 7♥ 7♦ K♣ 2♠ — 3
8. Double paire — « Deux paires » — J♠ J♦ 4♥ 4♣ A♠ — 4
9. Paire — « 2 cartes de même valeur » — 10♠ 10♥ A♦ 7♣ 3♠ — 2
10. Carte haute — « Aucune combinaison : la plus haute carte compte » — A♠ J♦ 8♥ 5♣ 2♠ — 1

- [ ] **Step 1: Write the failing tests** (`RulesTest.kt` réécrit) :
  - `tabsAreInSpecOrder` : `RulesTab.entries.map { it.label } == listOf("Mains", "Déroulé", "Relances", "Cas durs")`.
  - `handExamplesAreTenStrongestFirst` : 10 entrées, premier « Quinte flush royale », dernier « Carte haute », chacune a 5 cartes, `counted` dans `1..5`.
  - `everyExampleIsReallyThatHand` (Review Focus) : une petite fonction de test `classify(cards: List<CardFace>): String` (valeurs de rang A = 14 … 2 = 2, A peut valoir 1 pour la suite ; détecte couleur, suite, groupes) et l'assertion que `classify(example.cards)` vaut le `name` de chaque exemple, en particulier que le n° 5 n'est pas une suite, le n° 10 ni couleur ni suite, et que les `counted` correspondent à la taille de la combinaison (carré 4, brelan 3, double paire 4, paire 2, carte haute 1).
  - Robolectric `handsTabShowsEveryHandNameAndItsCards` : le nom de chaque main existe (avec `performScrollTo`) et les cartes de la quinte flush royale ont la description « As de pique », « 10 de pique » ; les cartes au-delà de `counted` existent aussi.
  - `tabsSwitchContent` : toucher « Déroulé » affiche le contenu de cet onglet (un nœud avec le `testTag("tab-deroule")` posé sur son conteneur) et fait disparaître « Quinte flush royale ».
  - `backButtonCallsOnBack` (conservé).

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.RulesTest"`. Expected: échec de compilation.

- [ ] **Step 3: Implement** : `RulesContent.kt` (supprimer `RulesSection` et `rulesSections` ; ajouter `RulesTab`, `HandExample`, `handExamples`). `HandsTab.kt` : une `GlassCard` par main — ligne titre (numéro 11 sp, nom 14 sp `SemiBold`, définition à droite 10,5 sp en `InkSoft`, renvoi à la ligne autorisé) puis une rangée de cinq `PlayingCard` (`dimmed` pour les index ≥ `counted`, espacement 8 dp). `RulesScreen.kt` selon l'interface.

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: tout vert.

- [ ] **Step 5: Visual check.** Test Roborazzi `RulesScreenshotTest` (onglet Mains) puis `recordRoborazziDebug` ; comparer à la page « Mains » de `maquette-refonte-pastel.html`.

- [ ] **Step 6: Commit** — `feat(ui): rules screen with tabs and illustrated hand rankings`.

---

### Task 5: Règles — Déroulé (frise), Relances, Cas durs

**Files:**
- Modify: `app/src/main/java/com/pokerassistant/ui/rules/RulesContent.kt`, `RulesScreen.kt`, `app/src/test/java/com/pokerassistant/ui/rules/RulesTest.kt`
- Create: `app/src/main/java/com/pokerassistant/ui/rules/FlowTab.kt`, `RuleCardsTab.kt`

**Interfaces:**
- Consumes: Tâche 4.
- Produces: `data class FlowStep(val title: String, val lines: List<String>, val holeCards: Boolean, val board: Int)` ; `val flowSteps: List<FlowStep>` ; `data class RuleCard(val title: String, val lines: List<String>)` ; `val relanceCards: List<RuleCard>` ; `val hardCaseCards: List<RuleCard>`.

Contenu (texte repris mot pour mot des anciennes lignes, seulement regroupé) :
- `flowSteps` : 1 « Blinds et cartes » (holeCards, board 0) : « Blinds : la petite blind puis la grosse blind sont posées avant la distribution. », « Chaque joueur reçoit 2 cartes privées. » — 2 « Pré-flop » (holeCards, board 0) : « Premier tour d'enchères (pré-flop) : le joueur à gauche de la grosse blind parle en premier. », « À 2 joueurs, le donneur (petite blind) parle en premier avant le flop. » — 3 « Flop » (board 3) : « Flop : 3 cartes communes. Le premier joueur actif à gauche du donneur parle en premier. » — 4 « Turn » (board 4) : « Turn : 4e carte commune, puis un tour d'enchères. » — 5 « River » (board 5) : « River : 5e carte commune, puis le dernier tour d'enchères. » — 6 « Abattage » (board 5) : « Abattage : chacun fait sa meilleure main de 5 cartes parmi ses 7 (2 privées + 5 communes). », « Au dernier tour d'enchères, le dernier joueur qui a misé ou relancé montre ses cartes en premier ; si personne n'a misé, c'est le premier joueur à gauche du donneur. »
- `relanceCards` : « Suivre » (« Suivre : égaler la plus haute mise du tour. ») ; « Mise minimale » (« La mise minimale d'ouverture est égale à la grosse blind. ») ; « Relance minimale » (« La relance minimale est au moins égale à la mise ou relance précédente du même tour. », « Ex. : mise de 100, relance d'au moins 100 de plus, soit 200 au total. ») ; « All-in » (« All-in : miser tout le reste de son tapis. », « Un joueur all-in ne peut gagner, de chaque adversaire, que le montant qu'il a lui-même misé. »).
- `hardCaseCards` : « Égalité » (« Égalité : à mains équivalentes, le pot est partagé à parts égales. », « S'il reste un jeton impair, il va au premier gagnant à gauche du donneur. ») ; « Kicker » (« Kicker : à rang égal, la plus haute carte restante départage. », « Ex. : paire de Rois avec As bat paire de Rois avec Dame. ») ; « Le board peut jouer » (« Le board peut jouer : si les 5 cartes communes sont la meilleure main, le pot est partagé. ») ; « Les couleurs » (« Les couleurs n'ont pas de rang : cœur, carreau, trèfle et pique se valent. ») ; « Pots annexes » (« Pots annexes : un joueur all-in ne joue que pour les pots auxquels sa mise lui donne accès. », « Les mises en plus forment un pot annexe, pour ceux qui les ont payées. », « Ex. : A all-in 100, B et C misent 300. Pot principal 300 (A, B, C), pot annexe 400 (B, C). », « Chaque pot revient à la meilleure main parmi ses joueurs. »).

- [ ] **Step 1: Write the failing tests** :
  - `flowHasSixOrderedSteps` : titres dans l'ordre ci-dessus, `board` = 0, 0, 3, 4, 5, 5.
  - `everyRuleLineIsNonBlankAndEveryCardHasATitle` sur `flowSteps`, `relanceCards`, `hardCaseCards`.
  - `originalRulesWordingIsKept` : la liste des 10 lignes de « Cas difficiles », des 6 de « Relances et all-in » et des 9 de « Déroulement » (copiées dans le test depuis les contenus ci-dessus) se retrouve exactement, dans l'ordre, en aplatissant les `lines` des trois listes.
  - Robolectric `flowTabShowsStepsAndBoardCards` : onglet Déroulé → « Flop » existe, 3 cartes `Small` communes face visible dans l'étape Flop (par `contentDescription`), le dos « Carte face cachée » deux fois à l'étape « Blinds et cartes ».
  - Robolectric `relancesAndHardCasesTabsShowTheirCards` : onglet Relances → « All-in » existe ; onglet Cas durs → « Pots annexes » existe (avec `performScrollTo`).

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.RulesTest"`. Expected: échec.

- [ ] **Step 3: Implement** `FlowTab.kt` : frise verticale, pastille numérotée blanche (chiffre `Ink`, 26 dp) reliée par un trait de 2 dp (`Ink` à 15 %), à droite une `GlassCard` avec titre 14 sp `SemiBold`, phrases 10,5–12 sp, puis une rangée de cinq emplacements : pour `holeCards` deux `PlayingCard(null, size = Small)` ; sinon `board` cartes `Small` de la main-exemple K♠ 7♥ 2♦ Q♣ 9♠ suivies d'emplacements en pointillés (30 × 42 dp, trait `Ink` à 40 %). `RuleCardsTab.kt` : une `GlassCard` par carte (titre 14 sp `SemiBold`, lignes 13 sp `InkSoft`). Brancher les trois onglets dans `RulesScreen`.

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: tout vert.

- [ ] **Step 5: Visual check.** Captures Roborazzi des quatre onglets, comparées aux maquettes (`maquette-regles-deroule.html` pour la frise, avec les couleurs pastel).

- [ ] **Step 6: Commit** — `feat(ui): rules flow timeline and structured rule cards`.

---

### Task 6: Contrôles communs, installation et réglages

**Files:**
- Modify: `ui/setup/SetupScreen.kt`, `ui/setup/SettingsFields.kt`, `ui/manage/SettingsScreen.kt`, `ui/manage/PlayersScreen.kt` (uniquement `BackButton` et `ErrorLines`), `ui/PokerApp.kt` (`NewGameAction`), tests `SetupScreenTest.kt`, `SettingsScreenTest.kt` si une assertion vise un style
- Create: `app/src/main/java/com/pokerassistant/ui/components/Controls.kt`

**Interfaces:**
- Produces (package `ui.components`) : `@Composable fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)` (pilule `Ink`, texte `OnInk` 17 sp `SemiBold`, ≥ 54 dp, désactivé = `GlassFill` + texte `InkSoft`) ; `@Composable fun GlassButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true)` (pilule verre + liseré, texte `Ink`, ≥ 48 dp) ; `@Composable fun ScreenTitle(text: String, modifier: Modifier = Modifier)` (34 sp `ExtraLight`, `Ink`, sémantique `heading()`). `fieldColors()` (dans `SettingsFields.kt`) est conservé avec le même nom mais renvoie des couleurs de verre : fond `GlassFill` focalisé ou non, texte et curseur `Ink`, bordure `Ink` au focus et `GlassBorder` sinon, libellé `InkSoft`, erreur `ErrorInk`.

- [ ] **Step 1: Write the failing tests** `ControlsTest.kt` : `primaryButtonCallsOnClickAndDisabledDoesNot` ; `glassButtonShowsItsTextAndIsAtLeast48dpTall` (`assertHeightIsAtLeast(48.dp)`) ; `screenTitleIsAHeading`.

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.ControlsTest"`. Expected: échec.

- [ ] **Step 3: Implement** `Controls.kt`, puis migrer : titres → `ScreenTitle` ; « Commencer », « Enregistrer » → `PrimaryButton` ; « Ajouter un joueur » → `GlassButton` (vrai bouton, plus un lien texte) ; `RowButton` (↑ ↓ ✕) → glyphes `Ink`, désactivés `InkSoft` à 40 % d'alpha (le bouton, pas le texte lisible) ; `SwitchRow` : piste active `Ink`, pouce actif `OnInk`, piste inactive `GlassFill` avec liseré `InkSoft`, pouce inactif `InkSoft` ; champs → `fieldColors()` ; erreurs → `ErrorInk` ; `BackButton` → `GlassButton` pleine largeur ; `NewGameAction` → bouton texte `InkSoft`. Retirer les `.background(Background)` des racines de ces écrans (le fond est fourni par `GradientBackground`). Libellés, tags et sémantique inchangés.

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: tout vert (`SetupScreenTest`, `SettingsScreenTest`, `SettingsFormStateTest` inchangés).

- [ ] **Step 5: Visual check.** Ajouter `SetupScreenshotTest` et `SettingsScreenshotTest` (Roborazzi), `recordRoborazziDebug`, vérifier lisibilité et cohérence avec le jeu et les règles.

- [ ] **Step 6: Commit** — `feat(ui): glass controls, setup and settings restyle`.

---

### Task 7: Joueurs, fin de main, fin de partie

**Files:**
- Modify: `ui/manage/PlayersScreen.kt`, `ui/hand/HandResultScreen.kt`, `ui/game/GameOverScreen.kt`, tests `PlayersScreenTest.kt`, `HandResultScreenTest.kt` si une assertion vise un style

**Interfaces:**
- Consumes: Tâches 1, 2, 6 (`PlayerAvatar`, `playerColor`, `GlassCard`, `PrimaryButton`, `GlassButton`, `ScreenTitle`, `fieldColors`).
- Produces: aucune signature publique ne change.

- [ ] **Step 1: Write the failing tests** : `PlayersScreenTest` — `playerRowsShowAnAvatarWithTheInitial` (« L » pour Léa, arbre non fusionné) ; `absentPlayerKeepsItsToggleAndIsDimmed` (le bouton « Marquer Léa présent » existe). `HandResultScreenTest` — `selectedWinnerRowIsStillACheckedCheckbox` (état `assertIsOn` conservé sur la ligne). `GameOverScreenTest` (nouveau, Robolectric) — le nom du vainqueur et « VAINQUEUR » existent, `Nouvelle partie` et `Annuler la dernière main` déclenchent leurs callbacks.

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests "*.PlayersScreenTest" --tests "*.HandResultScreenTest" --tests "*.GameOverScreenTest"`. Expected: échec.

- [ ] **Step 3: Implement.** `PlayersScreen` : bannière → `GlassCard` ; une ligne par joueur dans une `GlassCard` avec `PlayerAvatar` 36 dp, nom 16 sp et tapis / statut ; absents et éliminés atténués (alpha 0,6) ; « Absent / Présent » en pilule `GlassButton` ; formulaire « Nouveau joueur » dans une `GlassCard` ; sélecteur « S'asseoir après » en pastilles (sélectionnée = `Ink` / `OnInk`, sinon verre) ; « Ajouter » → `PrimaryButton`. `HandResultScreen` : lignes joueur en `GlassCard` avec avatar, sélectionnée = fond `GlassFillStrong` (blanc ≈ 70 %) et liseré `Ink` ; champs `fieldColors()` (partager la fonction, supprimer la copie locale) ; « À répartir » non nul en `ErrorInk` ; « Valider » / « Suivant » → `PrimaryButton`, liens Annuler / Retour / Passer → boutons texte `InkSoft`. `GameOverScreen` : légende « VAINQUEUR », nom en 48 sp `ExtraLight`, `PlayerAvatar` 96 dp et `ChipStack` au niveau courant sous le nom, `PrimaryButton` « Nouvelle partie », bouton texte « Annuler la dernière main ». Retirer tous les `.background(Background)` restants.

- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: tout vert.

- [ ] **Step 5: Visual check.** Captures Roborazzi des trois écrans ; vérifier la cohérence avec le reste.

- [ ] **Step 6: Commit** — `feat(ui): players, hand result and game over restyle`.

---

### Task 8: Nettoyage, vérification complète et contrôle sur émulateur

**Files:**
- Modify: `ui/theme/Theme.kt`, `res/values/strings.xml`, tests d'écran éventuels ; Modify: `docs/superpowers/specs/2026-10-26-refonte-visuelle-design.md` (statut « approuvé et implémenté »)

- [ ] **Step 1: Find dead code.** Rechercher dans `app/src` toute référence à `Background`, `SurfaceColor`, `SurfaceBorder`, `Avatar`, `AvatarBorder`, `AvatarBorderRole`, `TextPrimary`, `TextSecondary`, `TextMuted`, `TextFaint`, `DealerColor`, `SmallBlindColor`, `BigBlindColor`, `ErrorColor`, `Felt*`, `TableFelt`, `PlayerSeat`, `RoleBadge`, `seatPositions`. Migrer ce qui reste (il ne doit rester que des définitions) puis supprimer ces tokens de `Theme.kt`, ainsi que les chaînes inutilisées (`game_table_suit`, `role_*_letter`, `role_*_description` si rien ne les lit).

- [ ] **Step 2: Contrast guard.** Ajouter à `BlindGradientTest` un test qui vérifie que chaque couleur de texte déclarée dans `Theme.kt` (`Ink`, `InkSoft`, `ErrorInk`) lit sur `GlassFill` composé sur chaque couleur de dégradé (blanc 42 % au-dessus) à ≥ 4,5 : 1 ; assombrir `ErrorInk` si nécessaire.

- [ ] **Step 3: Full verification.** `./gradlew :app:testDebugUnitTest :app:assembleDebug :app:recordRoborazziDebug`. Expected: `BUILD SUCCESSFUL`, aucun test rouge.

- [ ] **Step 4: Emulator check.** Démarrer l'AVD `pixel_app` (dans `.tools`, comme à la session précédente), installer l'APK debug, parcourir : installation → partie → fin de main → règles (4 onglets) → joueurs → réglages → fin de partie ; relever la couleur du fond à plusieurs niveaux (régler « mains par niveau » à 1 pour passer vite) et la rotation ; capturer des images dans `.tools/` (non commitées) et les examiner. Corriger tout écart visible (chevauchement, texte illisible, saut de dégradé).

- [ ] **Step 5: Commit** — `chore(ui): remove the dark theme tokens and old table components`.
