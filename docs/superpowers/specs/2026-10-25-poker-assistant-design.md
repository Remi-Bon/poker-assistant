# Poker Assistant — design

Date : 2026-10-25. Statut : approuvé. L'apparence est remplacée par `2026-10-26-refonte-visuelle-design.md` (écran de jeu, dégradé, règles illustrées).

## Intention et pourquoi

Une application Android qu'on pose au milieu de la table pendant une partie de poker entre amis, avec de vrais jetons. Aujourd'hui, suivre à chaque main qui est dealer, petite blind et grosse blind, et quelle est la valeur des blinds, est pénible. Les blinds montent régulièrement pour que la partie ne s'éternise pas, et il faut s'en souvenir aussi. L'app prend en charge ce suivi, sert d'aide-mémoire pour les règles, et doit pouvoir s'enrichir de fonctions plus tard.

Le rendu doit être haut de gamme et très fini, dans l'esprit des apps Apple. Tout le monde autour de la table doit comprendre l'écran d'un coup d'œil.

## Objectifs

- Afficher à chaque main qui est dealer, petite blind et grosse blind.
- Afficher les blinds actuelles et faire monter les blinds toutes les N mains. Cette montée est facultative et paramétrable.
- Suivi facultatif des tapis (nombre de jetons de chaque joueur), saisi seulement en fin de main.
- Rappels de règles accessibles depuis l'écran de jeu.
- Structure ouverte à de futures fonctions.

## Non-objectifs

- Pas de poker en ligne, pas de cartes virtuelles, pas de distribution de cartes.
- Pas de saisie des mises pendant la main : les mises restent sur la table, avec les vrais jetons.
- Pas de compte utilisateur, pas de serveur internet. Depuis décembre 2026, la partie peut être partagée sur le réseau local (app ou navigateur, code à 4 chiffres) ; les invités annoncent leur gain ou paiement, l'hôte valide.
- Pas de version iPhone dans ce périmètre.

## Anti-objectifs (ce qui rendrait l'app ratée même si elle « marche »)

- Un écran de jeu qui oblige à plisser les yeux ou à demander « c'est qui le dealer ? ».
- Une saisie qui ralentit la partie à chaque main.
- Un rendu générique, sans finition.

## Contraintes

- Android uniquement, construit en Kotlin avec Jetpack Compose (choix du porteur du projet : le meilleur rendu possible, pas la voie la plus simple). Le SDK Android et le JDK sont déjà dans `.tools/` du projet.
- Texas Hold'em uniquement.
- Fonctionne hors ligne, sans compte.
- L'écran reste allumé pendant la partie.
- La partie est sauvegardée sur le téléphone et se retrouve si l'app se ferme.
- Le porteur du projet connaît peu le développement Android : le code doit rester lisible et simple à relire.

## Approches envisagées

1. **Android natif, Kotlin et Jetpack Compose. Choisie.** Meilleur rendu et meilleures animations, outillage déjà présent. Limite : Android seulement.
2. **Flutter.** Un seul code pour Android et iPhone, rendu possible très soigné. Il faudrait installer Flutter, la mise en place est plus lourde, et l'intérêt n'existe que si l'iPhone devient un besoin. Écartée.
3. **Application web habillée en app.** Écartée : plus rapide à faire mais rendu moins soigné.

Le porteur du projet a choisi la voie 1 pour la qualité du résultat.

## Ce qui a été décidé

### Écran de jeu

Maquette validée : fichier `maquette-ecran-jeu.html` (même dossier que ce document). Elle fait foi pour les couleurs, la mise en page et la position des pastilles. Vue « table » : joueurs en cercle autour d'un tapis ovale. Fond sombre, typographie système façon Apple, un seul dégradé (le tapis de la table), tout le reste en aplat. Contenu :

- en haut : « MAIN n · NIVEAU m » et les blinds en grand (par exemple 50 / 100) ;
- une ligne « Prochain niveau dans k mains · 100 / 200 », masquée si la montée est désactivée ;
- le tapis avec les joueurs en cercle : initiale, nom, et le nombre de jetons seulement si le suivi des jetons est activé ;
- pastilles de rôle : dealer blanche « D », petite blind bleue « PB », grosse blind orange « GB », avec une légende en bas ;
- un grand bouton « Main suivante » en bas.

La maquette montre 6 joueurs. À 9 ou 10 joueurs, le cercle devient serré : c'est un point de lisibilité à vérifier.

### Déroulement d'une main

« Main suivante » fait avancer dealer, petite blind et grosse blind d'un joueur et compte une main de plus. Si le suivi des jetons est activé, il ouvre d'abord l'écran de fin de main décrit plus bas.

### Blinds

Montée des blinds : activable ou non, toutes les N mains, N réglable. Le montant de départ et la progression sont réglables.

### Suivi des jetons

Option désactivable. Même tapis de départ pour tous, modifiable avant la partie. Un joueur à 0 jeton est éliminé et ne reçoit plus de rôle.

**Écran de fin de main (décision du porteur du projet : variante « A », à revoir si elle s'avère trop lente).** Les mises ne sont pas saisies pendant la main, donc l'app ne connaît que le résultat :

1. On touche le ou les gagnants et on saisit le gain de chacun (plusieurs gagnants possibles pour un partage).
2. On touche les joueurs qui ont payé. Le total gagné est réparti entre eux, à parts égales par défaut, modifiable à la main.
3. L'app met les tapis à jour. Le total des jetons de la table reste constant : l'app refuse de valider si les gains et les paiements ne s'équilibrent pas.

Les blinds ne sont pas retirées automatiquement : elles font partie des mises, donc des montants payés saisis à l'étape 2.

L'ordre des écrans doit rester rapide : le bouton principal est « Valider ». Le porteur du projet a dit qu'on changera si la saisie est trop lourde.

### Lancement de la partie

Au lancement, on saisit les noms des joueurs dans l'ordre de leurs places autour de la table, avec le tapis de départ commun.

### Joueurs en cours de partie

La liste des joueurs reste modifiable entre deux mains. Tout changement compte à partir de la main suivante.

- **Nouveau joueur :** ajouté entre deux joueurs, avec un tapis de départ modifiable.
- **Joueur qui part :** marqué « absent ». Il garde ses jetons et est sauté pour le dealer et les blinds.
- **Joueur qui revient :** marqué « présent », il reprend sa place.
- **Changement de place :** le joueur est déplacé dans le cercle.

Règle du dealer : simple, pas de règles de casino. Le dealer passe toujours au joueur suivant présent, la petite blind et la grosse blind suivent.

### Rappels de règles

Un bouton, depuis l'écran de jeu. Contenu : classement des mains, déroulement d'une main (blinds, flop, turn, river), relance minimum et all-in, cas difficiles (égalité, partage du pot, pots annexes).

## Mes choix (à valider à la lecture)

Le porteur du projet ne les a pas discutés. Ce sont mes décisions.

- Hors ligne, sans compte, écran allumé dans toute l'app, sauvegarde locale de la partie. Pas de version iPhone.
- Interface en français uniquement, rappels de règles en texte (pas d'images). Un retour haptique léger sur « Main suivante ».
- Téléphone en portrait seulement, tablettes non visées.
- De 2 à 10 joueurs. Au lancement, il en faut au moins 2. Quand il n'en reste qu'un, un écran de fin affiche le vainqueur.
- Les rôles (dealer, petite blind, grosse blind) sont attachés à des joueurs, pas à des numéros de place. Si le dealer est parti ou éliminé, le prochain dealer est le premier joueur présent après sa place. Un joueur inséré n'a un rôle que si c'est naturellement son tour.
- À 2 joueurs, règle standard : le dealer est aussi la petite blind.
- Annuler la dernière main est possible (une pile d'historique, au moins une main en arrière). Une main saisie par erreur ne doit pas fausser le reste de la partie.
- Un joueur éliminé qui veut rejouer est ajouté comme nouveau joueur, avec le tapis de départ.
- Réglages : montée des blinds, suivi des jetons et valeurs des blinds modifiables en cours de partie. Seul le tapis de départ est fixé au lancement. Une main déjà jouée n'est jamais recalculée.
- Montée des blinds : la main est comptée à partir de 1, et le niveau monte après N mains terminées. La progression est une liste de niveaux modifiable, que l'app génère à partir d'un montant de départ. La petite blind vaut toujours la moitié de la grosse blind (arrondie), pas d'ante.
- Une seule partie à la fois : « Nouvelle partie » remplace l'ancienne après confirmation. Pas d'historique de parties.

## Laissé au builder

- Découpage technique, architecture du code, choix des bibliothèques.
- Valeurs par défaut des réglages (progression des blinds, tapis de départ).
- Écrans de réglages, de saisie des joueurs et de rappels de règles : le style suit la maquette de l'écran de jeu.
- Textes et animations.
- Fonctions futures : aucune n'est décidée.
