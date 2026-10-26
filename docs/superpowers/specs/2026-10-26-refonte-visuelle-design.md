# Poker Assistant — refonte visuelle

Date : 2026-10-26. Statut : en attente d'approbation.

Ce document remplace, pour l'apparence uniquement, le document `2026-10-25-poker-assistant-design.md`. Il en retire deux règles : « un seul dégradé, celui du tapis » et « rappels de règles en texte, pas d'images ». Tout le reste de l'ancien document (règles de jeu, blinds, suivi des jetons, joueurs, sauvegarde) reste valable et n'est pas modifié.

## Intention et pourquoi

L'app construite fonctionne, mais le porteur du projet la juge « pas très haut de gamme » et « pas très jolie ». L'écran des règles est « une bouillie de texte ». Il a donné comme référence l'application Météo de Samsung : fond dégradé plein écran qui change selon la situation, cartes de verre arrondies, très gros chiffres fins, illustrations plates. Il veut le même esprit et la même qualité, adaptés au poker, sans copie : une inspiration, avec de l'invention.

## Objectifs

- Un rendu premium et cohérent sur tous les écrans : mêmes fond, cartes, typographie, couleurs.
- Un fond dégradé pastel qui évolue avec la montée des blinds : calme au début, plus chaud au fil de la partie.
- Des illustrations plates : une pile de jetons qui grandit, les mains de poker dessinées avec de vraies cartes, une frise pour le déroulé d'une main.
- L'écran de jeu reste lisible de loin par toute la table.

## Non-objectifs

- Aucun changement de règles, de logique, de sauvegarde ni de comportement. La couche métier (`domain`) n'est pas touchée.
- Pas de mode sombre : l'app est en clair, pastel, comme dans les maquettes.
- Pas de dégradé lié à l'heure ou à la météo réelle.
- Pas de nouvelle fonction. Seul l'habillage change.
- Pas de correction de l'écran de démarrage blanc d'Android (refusée plus tôt). Un fond clair s'y accorde mieux qu'avant, mais on n'y touche pas.

## Anti-objectifs

- Une app jolie mais où l'on ne distingue plus d'un coup d'œil qui est dealer, petite blind, grosse blind.
- Du texte illisible sur le pastel (contraste insuffisant).
- Des couleurs agressives ou saturées. Le porteur du projet a demandé du pastel.
- Des éléments qui se chevauchent à 9 ou 10 joueurs ou avec de gros montants (1 000 / 2 000, tapis à 6 chiffres).

## Maquettes (elles font foi)

- `maquette-refonte-pastel.html` : écran de jeu aux niveaux 1, 3, 5 et 7, et page « Mains » des règles. Fait foi pour les couleurs, les formes et la mise en page.
- `maquette-regles-deroule.html` : page « Déroulé » des règles (frise blinds, flop, turn, river). Fait foi pour la structure de la frise seulement : ses couleurs (blanc sur fond saturé) sont remplacées par celles de la maquette pastel.

## Approches envisagées

1. **Tout dessiner en Compose (Canvas et dégradés dans le code). Choisie.** Jetons, cartes, mains, frise et fonds sont dessinés par le code. Net à toute taille d'écran, aucune image à fournir, couleurs pilotées par le niveau de blinds, testable par captures d'écran.
2. **Images exportées (SVG ou PNG) depuis un outil de dessin.** Dessins plus libres, mais il faut produire et maintenir dix mains en plusieurs versions, et ils ne s'adaptent pas à la couleur du fond.
3. **Animations Lottie.** Très fluides, mais ajoutent une bibliothèque, et il faut produire les animations : disproportionné ici.

Le porteur du projet a demandé de prendre le résultat le plus qualitatif, pas le plus simple. Ce choix est un choix du builder, à valider.

## Ce qui a été décidé avec le porteur du projet

- **Le dégradé suit la montée des blinds** (pas l'heure, pas l'état de la partie).
- **Pastel**, texte bleu nuit (`#1F2F4D`) et non blanc. Bouton principal bleu nuit, texte blanc.
- **Blinds de taille réduite** : 44 px (équivalent), petite et grosse blind sur une seule ligne « 100 / 200 », avec la mention « PETITE · GROSSE BLIND » en dessous.
- **Écran de jeu = piste B, « rôles en grand »** : trois grandes cartes de verre (Dealer, Petite blind, Grosse blind), chacune avec le joueur et, pour les blinds, le montant à miser. Dessous, une frise « ordre autour de la table ».
- **Chaque joueur a sa propre couleur pastel** (avatar rond avec initiale, liseré blanc, relief léger).
- **Les mains de poker sont illustrées** : cinq cartes dessinées par main ; les cartes qui comptent sont blanches, les autres grisées.

## Détail du design

### Fond et dégradé

Un dégradé diagonal (environ 165°), trois couleurs, plein écran, derrière tous les écrans. Il est choisi par le **niveau de blinds courant** et passe de l'un à l'autre en continu (interpolation entre les ancres), sans à-coup.

| Niveau | Nom | Haut | Milieu | Bas |
|---|---|---|---|---|
| 1 | Aube, menthe | `#D3F5E8` | `#A6DCDC` | `#92BFD8` |
| 3 | Jour, ciel | `#D6E8FF` | `#AEC9F6` | `#97ACE8` |
| 5 | Crépuscule, lavande | `#EADCFC` | `#CAB3F2` | `#A99BE0` |
| 7 | Braise, pêche | `#FFE3CF` | `#FBBCB0` | `#E497B4` |

Entre deux ancres, interpolation des trois couleurs. Au-delà du niveau 7, le dégradé reste sur « braise » : on ne cherche pas à prévoir plus loin. Quand la montée des blinds est désactivée, le niveau reste à 1 : menthe, fixe. Quand le niveau change, le fond se transforme en environ 1,5 s.

Mes choix : toutes les pages de l'app (installation, joueurs, réglages, règles, fin de main) utilisent le dégradé du niveau courant de la partie ; sans partie en cours (écran d'installation), menthe. Les ancres sont les valeurs des maquettes ; un builder peut les ajuster d'un cran pour le contraste, pas de teinte.

### Typographie

Police système. Gros chiffres (blinds) en graisse très fine (200, ou la plus fine disponible), chiffres alignés (tabulaires). Libellés en petites capitales espacées, texte courant en graisse normale. Couleur d'encre `#1F2F4D` partout. Le contraste texte/fond doit rester d'au moins 4,5 : 1 sur toutes les ancres du dégradé, à vérifier.

### Cartes de verre

Fond blanc translucide (environ 40 %), liseré blanc fin, coins très arrondis (20 dp), légère ombre. Remplacent les fonds plats et les lignes de texte nues.

### Écran de jeu

De haut en bas :

1. En-tête « MAIN n · NIVEAU m » en petites capitales.
2. Blinds en gros, une ligne, « PETITE · GROSSE BLIND » dessous. À droite, la **pile de jetons** (voir plus bas).
3. Carte de verre « Niveau suivant dans k mains · montant » avec une barre de progression. Masquée si la montée est désactivée.
4. Trois cartes de rôle : Dealer (point blanc), Petite blind (point bleu clair, montant), Grosse blind (point orange clair, montant).
5. « Ordre autour de la table » : une ligne d'avatars reliés par un trait, les joueurs sans rôle plus atténués.
6. Bouton « Main suivante », bleu nuit, pleine largeur.
7. Barre discrète Annuler · Règles · Joueurs · Réglages.

Ma décision, à valider : à deux joueurs (le dealer est aussi la petite blind), une seule carte « Dealer · Petite blind » est affichée avec les deux mentions, et la carte de grosse blind suit. Avec le suivi des jetons actif, la frise d'ordre montre le tapis de chaque joueur sous son nom, et défile horizontalement si elle ne tient pas ; à 9 ou 10 joueurs, les avatars rétrécissent plutôt que de se chevaucher. L'ancien tapis vert ovale disparaît.

### Pile de jetons

Une illustration plate à droite des blinds, remplaçant l'icône météo de la référence. Elle grandit avec le niveau : environ 3 jetons au niveau 1, jusqu'à 12 aux niveaux élevés. Jetons alternés blanc et couleur d'accent (l'accent suit le dégradé : menthe, ciel, lavande, pêche), bord à pointillés. La mise en page garantit qu'elle ne chevauche pas les blinds, même à « 1 000 / 2 000 » : le texte rétrécit ou la pile se réduit (défaut de la maquette au niveau 7).

### Couleurs des joueurs

Dix couleurs pastel, attribuées dans l'ordre de création du joueur et conservées pendant la partie : corail `#FFB3C1`, jaune `#FFE08A`, menthe `#A8EBC9`, bleuet `#B5C9FF`, lilas `#E2BDFF`, turquoise `#9FE8EE`, plus quatre autres à choisir par le builder, tout aussi douces et bien distinctes des six premières. Texte de l'initiale en encre bleu nuit atténuée.

### Règles

Une page à quatre onglets en pilules : Mains · Déroulé · Relances · Cas durs.

- **Mains** : dix cartes de verre, de la quinte flush royale à la carte haute, chacune avec son nom, une courte définition et cinq cartes dessinées. Les cartes qui comptent sont blanches ; les autres sont atténuées (ex. le « 3 » à côté d'un carré). Un exemple par main, dans les maquettes pour les cinq premières ; le builder dessine les cinq autres sur le même modèle.
- **Déroulé** : une frise verticale numérotée : blinds et cartes, flop, turn, river, abattage. Chaque étape a une carte de verre avec une phrase et une rangée de cinq emplacements : cartes retournées pour les 2 cartes en main, cartes communes qui apparaissent, emplacements en pointillés pour celles à venir.
- **Relances** et **Cas durs** : mêmes cartes de verre, une idée par carte, titre court et une ou deux phrases. Pas d'illustration obligatoire ; un petit schéma (partage de pot, pot annexe) est bienvenu si le builder le trouve net. Contenu du texte inchangé (voir l'ancien document).

### Autres écrans

Installation, joueurs, réglages, fin de main, fin de partie : même fond, mêmes cartes de verre, même encre, mêmes boutons. Les boutons « Ajouter » deviennent de vrais boutons (pilule bleu nuit ou verre), ce que le porteur du projet n'avait pas trouvé dans l'app actuelle. Les champs de saisie sont des cartes de verre. Aucune autre fonction ne change.

### Animations

Fondu du dégradé au changement de niveau (≈ 1,5 s). Les cartes de verre apparaissent avec un léger glissement. Le bouton « Main suivante » réagit à l'appui. Rien de plus : sobriété.

### Technique

- L'habillage est dessiné par le code (voir l'approche 1) : dégradés, jetons, cartes, mains, frise.
- Les composants communs (fond, carte de verre, avatar, pile de jetons, carte à jouer) vivent dans `ui/components/`, remplaçant `TableFelt`.
- Barre d'état et de navigation transparentes avec icônes sombres (fond clair).
- Les tests de capture d'écran (Roborazzi) sont mis à jour pour les écrans refaits ; aucun test de la couche métier ne change.

## Laissé au builder

- Découpage en composants, noms, valeurs exactes de rayons, ombres, espacements, tailles de police (à la maquette).
- Les quatre couleurs de joueur manquantes, l'interpolation exacte, les courbes d'animation.
- Le dessin des cinq mains de plus, de la carte retournée, des schémas facultatifs.
- La mise en page des écrans non maquettés (installation, joueurs, réglages, fin de main, fin de partie), dans le style des maquettes.

## Mes choix (à valider à la lecture)

- Approche 1 (tout dessiner en code).
- Ancres du dégradé aux niveaux 1, 3, 5, 7 ; « braise » au-delà ; menthe fixe sans montée de blinds ; dégradé identique sur tous les écrans.
- Frise d'ordre défilante avec les tapis quand le suivi des jetons est actif ; une carte « Dealer · Petite blind » à deux joueurs.
- Pas de mode sombre.
- Pile de jetons de 3 à 12 jetons.
- Pas de revue par un sous-agent « builder » pour ce document : la maquette validée sert de référence.
