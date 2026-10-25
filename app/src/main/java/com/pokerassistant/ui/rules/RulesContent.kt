package com.pokerassistant.ui.rules

data class RulesSection(val title: String, val lines: List<String>)

/** Texas Hold'em quick reference, shown at the table. One idea per line, strongest hand first. */
val rulesSections: List<RulesSection> = listOf(
    RulesSection(
        "Classement des mains",
        listOf(
            "Quinte flush royale : 10-V-D-R-As de la même couleur",
            "Quinte flush : cinq cartes qui se suivent, même couleur (ex. 5-6-7-8-9 de cœur)",
            "Carré : quatre cartes de même valeur (ex. quatre Rois)",
            "Full : un brelan et une paire (ex. trois 8 et deux Rois)",
            "Couleur : cinq cartes de même couleur, sans suite (ex. cinq piques)",
            "Quinte : cinq cartes qui se suivent, couleurs mélangées (l'As vaut haut ou bas : A-2-3-4-5 ou 10-V-D-R-A, pas de R-A-2)",
            "Brelan : trois cartes de même valeur (ex. trois Dames)",
            "Double paire : deux paires (ex. deux Valets et deux 4)",
            "Paire : deux cartes de même valeur (ex. deux 9)",
            "Carte haute : aucune combinaison, la carte la plus haute compte",
        ),
    ),
    RulesSection(
        "Déroulement d'une main",
        listOf(
            "Blinds : la petite blind puis la grosse blind sont posées avant la distribution.",
            "Chaque joueur reçoit 2 cartes privées.",
            "Premier tour d'enchères (pré-flop) : le joueur à gauche de la grosse blind parle en premier.",
            "À 2 joueurs, le donneur (petite blind) parle en premier avant le flop.",
            "Flop : 3 cartes communes. Le premier joueur actif à gauche du donneur parle en premier.",
            "Turn : 4e carte commune, puis un tour d'enchères.",
            "River : 5e carte commune, puis le dernier tour d'enchères.",
            "Abattage : chacun fait sa meilleure main de 5 cartes parmi ses 7 (2 privées + 5 communes).",
            "Au dernier tour d'enchères, le dernier joueur qui a misé ou relancé montre ses cartes en premier ; si personne n'a misé, c'est le premier joueur à gauche du donneur.",
        ),
    ),
    RulesSection(
        "Relances et all-in",
        listOf(
            "Suivre : égaler la plus haute mise du tour.",
            "La mise minimale d'ouverture est égale à la grosse blind.",
            "La relance minimale est au moins égale à la mise ou relance précédente du même tour.",
            "Ex. : mise de 100, relance d'au moins 100 de plus, soit 200 au total.",
            "All-in : miser tout le reste de son tapis.",
            "Un joueur all-in ne peut gagner, de chaque adversaire, que le montant qu'il a lui-même misé.",
        ),
    ),
    RulesSection(
        "Cas difficiles",
        listOf(
            "Égalité : à mains équivalentes, le pot est partagé à parts égales.",
            "S'il reste un jeton impair, il va au premier gagnant à gauche du donneur.",
            "Kicker : à rang égal, la plus haute carte restante départage.",
            "Ex. : paire de Rois avec As bat paire de Rois avec Dame.",
            "Le board peut jouer : si les 5 cartes communes sont la meilleure main, le pot est partagé.",
            "Les couleurs n'ont pas de rang : cœur, carreau, trèfle et pique se valent.",
            "Pots annexes : un joueur all-in ne joue que pour les pots auxquels sa mise lui donne accès.",
            "Les mises en plus forment un pot annexe, pour ceux qui les ont payées.",
            "Ex. : A all-in 100, B et C misent 300. Pot principal 300 (A, B, C), pot annexe 400 (B, C).",
            "Chaque pot revient à la meilleure main parmi ses joueurs.",
        ),
    ),
)
