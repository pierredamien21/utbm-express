<h1 align="center">UTBM Express</h1>

<p align="center">
  <strong><em>Les Aventuriers du Rail</em> sur le réseau de bus et de train qui relie les trois sites de l'UTBM</strong><br>
  Jeu de plateau en Java, pour 2 à 5 joueurs, sur un seul ordinateur ou en réseau local
</p>

<p align="center">
  <a href="https://github.com/pierredamien21/utbm-express/releases/latest/download/UTBM_Express.jar"><strong>Télécharger le jeu</strong></a> ·
  <a href="https://github.com/pierredamien21/utbm-express/releases/latest/download/UTBM_Express.mp4"><strong>Télécharger la vidéo</strong></a> ·
  <a href="rapport/rapport.pdf"><strong>Lire le rapport</strong></a> ·
  <a href="https://github.com/pierredamien21/utbm-express/issues/new/choose"><strong>Donner son avis</strong></a>
</p>

![L'écran de partie, à cinq joueurs : le plateau au centre, les joueurs à gauche, les pioches à droite, la main et les tickets en bas](rapport/images/ecran_partie.png)

Projet de l'UE AP4B, université de technologie de Belfort-Montbéliard (UTBM), automne 2026.

> [!IMPORTANT]
> **Aux membres du groupe : trois choses à faire**
>
> 1. **Essayer le jeu** ([partie 2](#2-essayer-le-jeu)), en suivant la [fiche d'essai](#5-tester-et-donner-son-avis).
> 2. **Donner son avis** dans une [Issue](https://github.com/pierredamien21/utbm-express/issues/new/choose) : un formulaire guide la réponse.
> 3. **Enregistrer sa voix.** La vidéo est montée, mais elle **n'a pas encore de son** ([partie 6](#6-la-vidéo-et-les-cinq-voix)).
>
> Le projet se rend le **8 janvier 2027 avant minuit** ([ce qui reste à faire](#11-ce-qui-reste-à-faire)).

## Sommaire

1. [Présentation](#1-présentation)
2. [Essayer le jeu](#2-essayer-le-jeu)
3. [Les règles en bref](#3-les-règles-en-bref)
4. [Le jeu en images](#4-le-jeu-en-images)
5. [Tester et donner son avis](#5-tester-et-donner-son-avis)
6. [La vidéo et les cinq voix](#6-la-vidéo-et-les-cinq-voix)
7. [Conception et architecture](#7-conception-et-architecture)
8. [Construire le jeu depuis les sources](#8-construire-le-jeu-depuis-les-sources)
9. [Vérifications et résultats](#9-vérifications-et-résultats)
10. [Contenu du dépôt](#10-contenu-du-dépôt)
11. [Ce qui reste à faire](#11-ce-qui-reste-à-faire)
12. [Équipe et encadrement](#12-équipe-et-encadrement)
13. [Crédits et licences](#13-crédits-et-licences)

## 1. Présentation

UTBM Express adapte *Les Aventuriers du Rail*, édité par Days of Wonder. Les villes d'Amérique du Nord y deviennent des arrêts de bus et de train et des bâtiments de l'UTBM ; les billets de destination, des tickets mission qui conduisent au bâtiment d'un cours, d'un TD ou d'un TP. Les règles sont celles de l'édition USA : seuls changent le plateau, le vocabulaire et le nombre de pions et de cartes.

Le plateau repose sur des données réelles : fichiers GTFS des réseaux Optymo et évolitY, horaires SNCF et plans des campus.

| Élément | Nombre | Détail |
|---|---|---|
| Lieux | 60 | 40 arrêts et 20 bâtiments : 10 à Belfort, 7 à Sevenans, 3 à Montbéliard |
| Routes | 83 | 35 trajets à pied, 19 routes simples, 15 routes doubles, 14 rails neutres |
| Lignes | 8 | Optymo 1, 2 et 3, Ligne X, évolitY THNS 1, THNS 2 et D, TER |
| Tickets mission | 30 | 14 Cours, 7 TD et 9 TP, de 4 à 20 points |
| Échelle | 1 case | 4 minutes de trajet, d'après les horaires officiels |

![Le plateau d'UTBM Express](rapport/images/plateau_UTBM_Express.jpg)

## 2. Essayer le jeu

Il n'y a rien à compiler : un seul fichier contient le jeu, ses données et ses images. Il faut **Java 17 ou plus récent**. Les commandes ci-dessous sont celles de Windows.

**1. Vérifier Java.** Ouvrir PowerShell et saisir :

```powershell
java -version
```

S'il manque, ou s'il est plus ancien que la version 17, l'installer, puis fermer et rouvrir PowerShell :

```powershell
winget install EclipseAdoptium.Temurin.21.JRE
```

**2. Télécharger** [UTBM_Express.jar](https://github.com/pierredamien21/utbm-express/releases/latest/download/UTBM_Express.jar) (3 Mo). Si le navigateur demande une confirmation, conserver le fichier.

**3. L'ouvrir** d'un double-clic, ou par cette commande :

```powershell
java -jar "$HOME\Downloads\UTBM_Express.jar"
```

### Un seul ordinateur pour tous

C'est la façon la plus rapide d'essayer, même sans les autres : une personne peut jouer pour tout le monde.

À l'accueil, choisir « Un seul ordinateur », le nombre de joueurs et un pseudo par joueur, puis « Lancer la partie ». Entre deux tours, « Au tour de… » cache la main : le joueur suivant s'installe et clique sur « Voir ma main ».

### Un ordinateur par joueur

> [!IMPORTANT]
> **Chaque joueur doit avoir `UTBM_Express.jar` et Java 17 ou plus récent sur son propre ordinateur**, et tous les ordinateurs doivent être reliés au **même réseau local**, par exemple le même Wi-Fi.
>
> Le jeu n'est pas un site : il ne s'ouvre ni dans un navigateur, ni sur un téléphone. Il ne demande ni compte, ni serveur, ni accès à Internet.

1. **L'hôte** choisit « Créer une partie », « Un ordinateur par joueur », le nombre de joueurs et son pseudo, puis « Créer la salle ».
2. **Windows lui demande une autorisation.** L'accepter avec un compte administrateur et, si le choix est proposé, cocher aussi les réseaux publics : un Wi-Fi est souvent classé ainsi.
3. **Les autres joueurs** choisissent « Rejoindre une partie », saisissent le numéro de salle affiché chez l'hôte et un pseudo, puis « Rejoindre la salle ».
4. La partie s'ouvre chez tout le monde dès que la salle est complète.

> [!IMPORTANT]
> La partie se trouve sur l'ordinateur de l'hôte. **Son programme doit rester ouvert jusqu'au classement**, même s'il ne joue pas ou a quitté la partie. Brancher cet ordinateur et désactiver sa mise en veille.

Sans deuxième ordinateur, le bouton « Ouvrir une autre fenêtre du jeu », dans la salle d'attente, joue le rôle d'un autre joueur.

### En cas de difficulté

| Ce qui se passe | Que faire |
|---|---|
| PowerShell ne reconnaît pas `java` | Installer Java, puis fermer et rouvrir PowerShell. |
| `UnsupportedClassVersionError` | Le Java installé est trop ancien : installer la version 21 avec la commande ci-dessus. |
| Le double-clic n'ouvre rien, ou ouvre un autre logiciel | Utiliser la commande `java -jar`. |
| « Numéro de salle incorrect » alors que le numéro est bon | Un champ « Adresse de l'hôte » apparaît : y saisir l'adresse affichée chez l'hôte. Vérifier aussi que les deux ordinateurs sont sur le même Wi-Fi et que l'autorisation de Windows a été acceptée. |
| Aucun ordinateur ne trouve l'hôte sur le Wi-Fi de l'UTBM | Ce réseau bloque peut-être les échanges entre appareils : relier les ordinateurs au partage de connexion d'un téléphone. |
| L'ordinateur est sous macOS ou Linux | Installer Java depuis [adoptium.net](https://adoptium.net/temurin/releases/?version=21), puis utiliser la commande `java -jar`. La fenêtre du jeu n'y a pas encore été essayée : dire dans un avis ce qui se passe. |

Le [mode d'emploi complet](code/README.md) décrit chaque geste du jeu.

## 3. Les règles en bref

Chaque joueur reçoit 28 pions, 4 cartes Ligne et 3 tickets mission, dont il garde au moins 2. À son tour, il fait **une seule** de ces trois actions :

| Action | Comment |
|---|---|
| **Piocher des cartes Ligne** | Deux cartes, parmi les cinq visibles ou dans la pioche. Un Pass visible compte pour deux cartes. |
| **Prendre une route** | Autant de cartes de la couleur de la route que de cases, puis autant de pions. Une route grise se paie en une seule couleur, au choix. Le Pass remplace n'importe quelle couleur. |
| **Choisir des tickets mission** | Trois tickets proposés, au moins un gardé. |

| Longueur de la route, en cases | 1 | 2 | 3 | 4 | 5 | 6 |
|---|---|---|---|---|---|---|
| Points | 1 | 2 | 4 | 7 | 10 | 15 |

Quand un joueur n'a plus que 2 pions ou moins, chacun joue un dernier tour. Un ticket réussi ajoute alors ses points, un ticket manqué les retire, et le plus long trajet continu en rapporte 10. Le total le plus élevé gagne. Les règles complètes sont dans le [rapport](rapport/rapport.pdf), section 2.4.

## 4. Le jeu en images

**Prendre une route.** Un clic, et la vue plonge vers elle : il ne reste que ses cases et ses deux lieux. Les pions y arrivent un par un, puis tout le plateau revient. Les autres joueurs gardent le plateau entier.

![Animation : la vue plonge vers la route Fontenelle – Pérouse, quatre pions y sont posés, puis le plateau entier revient](images/prendre_une_route.gif)

<table>
  <tr>
    <td width="50%" valign="top"><img src="images/accueil.jpg" alt="Écran d'accueil"><br><strong>L'accueil.</strong> Créer une partie ou en rejoindre une.</td>
    <td width="50%" valign="top"><img src="images/salle.jpg" alt="Salle d'attente"><br><strong>La salle d'attente.</strong> Son numéro se donne aux autres joueurs ; la partie se lance quand elle est complète.</td>
  </tr>
  <tr>
    <td width="50%" valign="top"><img src="images/decompte.jpg" alt="Décompte final"><br><strong>Le décompte final.</strong> Les tickets se retournent un par un et les scores changent sous les yeux des joueurs.</td>
    <td width="50%" valign="top"><img src="images/classement.jpg" alt="Classement"><br><strong>Le classement.</strong> Un clic sur un joueur montre ses tickets et son réseau.</td>
  </tr>
</table>

## 5. Tester et donner son avis

### Fiche d'essai

Sur un seul ordinateur :

| N° | À faire | Résultat attendu |
|---|---|---|
| 1 | Ouvrir `UTBM_Express.jar`. | L'accueil s'affiche en quelques secondes et aucun texte n'est coupé. |
| 2 | « Un seul ordinateur », deux joueurs, deux fois le même pseudo, « Lancer la partie ». | Refus : « Pseudo déjà pris ». |
| 3 | Donner deux pseudos différents, puis « Lancer la partie ». | « Au tour de… » cache la main ; « Voir ma main » la montre. |
| 4 | Ne cocher qu'un ticket mission et valider. | Refus : « Garder au moins 2 tickets ». |
| 5 | Survoler une route, un ticket, un lieu, puis un joueur. | La route donne sa couleur, sa longueur et ses points ; le ticket entoure ses deux lieux ; le lieu affiche son nom en grand ; le réseau du joueur ressort. |
| 6 | Cliquer sur une route que l'on ne peut pas payer. | La raison du refus s'affiche et rien ne change. |
| 7 | Prendre une carte, puis un Pass visible, s'il y en a un. | Refus : « Pass visible interdit en 2e carte ». |
| 8 | Cliquer sur une route que l'on peut payer, puis sur « Annuler ». | La vue plonge vers la route, puis revient à tout le plateau. Aucune carte n'est dépensée. |
| 9 | Recommencer, puis « Prendre la route ». | Les pions arrivent un par un, la vue revient et les points s'ajoutent. |
| 10 | Jouer jusqu'au bout. | Le dernier tour s'annonce dès qu'un joueur n'a plus que 2 pions ou moins ; viennent ensuite le décompte et le classement. |
| 11 | « Retour à l'accueil ». | Les pseudos sont gardés pour une revanche. |

Sur plusieurs ordinateurs reliés au même Wi-Fi :

| N° | À faire | Résultat attendu |
|---|---|---|
| 12 | Créer une salle sur un ordinateur, la rejoindre depuis les autres. | La partie s'ouvre partout dès que la salle est complète. |
| 13 | Comparer les écrans pendant un tour. | Le plateau, les scores et les cartes visibles sont les mêmes ; chacun ne voit que sa main et ses tickets. |
| 14 | Regarder les autres écrans pendant qu'un joueur prend une route. | La vue ne plonge que chez ce joueur ; les autres voient ses pions arriver sur le plateau entier. |
| 15 | À trois joueurs ou plus, quitter la partie sur un ordinateur. | Les autres continuent. Les routes prises restent en place et le classement indique « a quitté ». |
| 16 | À trois joueurs ou plus, couper le Wi-Fi d'un ordinateur qui n'est pas celui de l'hôte. | Après 30 secondes, ce joueur compte comme parti et la partie continue. |

Une partie complète est longue : environ 65 tours à deux joueurs, 146 à cinq. Deux joueurs suffisent pour un essai. Pour ne voir que la fin, une [commande du mode d'emploi](code/README.md#voir-la-fin-dune-partie-sans-la-jouer) ouvre une partie presque terminée, une fois le jeu construit ([partie 8](#8-construire-le-jeu-depuis-les-sources)).

### Donner son avis

Ouvrir une [Issue](https://github.com/pierredamien21/utbm-express/issues/new/choose), une par sujet : problème, idée ou simple avis. Le formulaire demande ce qui a été fait, ce qui était attendu et ce qui s'est passé ; une capture d'écran s'y glisse à la souris. Dire que tout a bien marché est utile aussi, avec l'ordinateur et la version de Java utilisés. Il faut un compte GitHub, qui est gratuit ; tout le reste se consulte et se télécharge sans compte.

### Points sur lesquels le groupe doit se prononcer

| Point | Choix actuel | À savoir |
|---|---|---|
| Nombre de cartes Ligne | 8 par couleur et 8 Pass, soit 72 | Ce sont les proportions du jeu original, ramenées à 28 pions (rapport, section 7.4). |
| Joueur qui part | Il garde les points de ses routes et ne peut plus gagner | Ses tickets mission ne sont ni ajoutés ni retirés. |
| Score négatif | Le jeton recule sur la piste : −10 est sur la case 90 | Le classement, lui, donne le total exact. |
| Pseudo | 14 caractères au plus | Plus long, il toucherait le plateau. |
| Numéro de salle | 4 chiffres | Deux salles du même réseau ont une chance sur 9 000 d'avoir le même. |

## 6. La vidéo et les cinq voix

> [!IMPORTANT]
> **La vidéo n'a pas encore de son.** Il reste à y ajouter les voix du groupe, une par membre, avant le rendu.

[UTBM_Express.mp4](https://github.com/pierredamien21/utbm-express/releases/latest/download/UTBM_Express.mp4) dure 5 min 18 s, en 1920 × 1080 (65 Mo). Elle montre une partie, puis la conception et le code. Chaque image a sa légende, et le [texte à dire](video/scenario.md) est prêt, phrase par phrase, avec le temps de chacune.

| Voix | Passage | Sujet | Membre |
|---|---|---|---|
| 1 | 0:00 à 1:10 | Le jeu et la salle | à choisir |
| 2 | 1:10 à 2:29 | Les tickets et la route | à choisir |
| 3 | 2:29 à 3:14 | Le décompte | à choisir |
| 4 | 3:14 à 4:19 | Les classes et le contrôleur | à choisir |
| 5 | 4:19 à 5:18 | La séquence, les tests et la fin | à choisir |

1. **Choisir sa voix**, puis lire son texte en regardant le passage. Demander maintenant tout changement de légende : une scène refaite peut décaler les suivantes.
2. **S'enregistrer** dans une petite pièce sans écho, si possible avec le même micro pour tous. L'enregistreur d'un téléphone convient aussi.
3. **Assembler.** Une seule personne importe la vidéo dans Clipchamp, fourni avec Windows 11, y pose chaque voix à son temps et exporte en 1080p. Le [scénario](video/scenario.md#2-ajouter-les-voix) détaille ces gestes.
4. **Regarder la vidéo en entier**, avec le son, puis la renommer `Video_AP4B_NomEquipe.mp4`.

## 7. Conception et architecture

La démarche va des besoins au code : cas d'utilisation et scénarios, séquences système et activités, états d'une partie, classes, séquences de conception, paquetages, puis programmation. Le [rapport](rapport/rapport.pdf) relie chaque cas d'utilisation aux classes qui le réalisent (chapitre 6). Les [18 diagrammes UML](uml/README.md) sont modifiables dans draw.io.

Le programme suit le patron modèle-vue-contrôleur et se divise en quatre paquetages :

![Diagramme de paquetages](uml/7_paquetages/paquetages.png)

| Paquetage | Rôle | Peut utiliser |
|---|---|---|
| `modele` | Les règles du jeu : les 11 classes et 5 énumérations du diagramme de classes, et ce qu'elles échangent avec les écrans | aucun autre paquetage |
| `donnees` | La lecture du plateau, des cartes et des tickets, en JSON | `modele` |
| `enligne` | Les échanges entre l'hôte et les autres joueurs, sur le réseau local | `modele` |
| `interfacegraphique` | Les écrans et leurs contrôleurs | `modele` et `enligne` |

**Le trajet d'une action.** Un écran signale un geste à son contrôleur, qui en fait une action. Chez l'hôte, `ActionsLocales` l'applique à la `Partie` du même programme ; chez un autre joueur, `ActionsDistantes` l'envoie à l'hôte. La `Partie` vérifie les règles avant de changer quoi que ce soit. Chaque joueur reçoit ensuite un `EtatVisible`, limité à ce qu'il a le droit de voir : la main d'un joueur n'est jamais envoyée à un autre.

| Notion de programmation orientée objet | Où la trouver |
|---|---|
| Encapsulation | `Main` : les cartes ne changent que par ses méthodes |
| Héritage | `CarteLigne` et `TicketMission` héritent de `Carte` ; `Plateau` hérite de `Graphe` |
| Polymorphisme | `ActionsJoueur`, réalisée par `ActionsLocales` et `ActionsDistantes` |
| Généricité | `Pioche<T extends Carte>`, pour les cartes Ligne et pour les tickets mission |
| Exceptions | `ActionRefuseeException` porte la raison d'un refus jusqu'à l'écran |

**Outils.** Java 17, Swing et FlatLaf 3.8 pour l'interface, Gson 2.15 pour le JSON, Maven pour construire, JUnit 5 pour les tests. Les [choix techniques](choix_techniques/choix_techniques.pdf) expliquent pourquoi.

## 8. Construire le jeu depuis les sources

Il faut [Git](https://git-scm.com) et le **JDK 21** : le JDK contient le compilateur, que n'a pas le Java de la partie 2.

```powershell
winget install EclipseAdoptium.Temurin.21.JDK
```

```powershell
git clone https://github.com/pierredamien21/utbm-express.git
```

```powershell
cd utbm-express\code
```

```powershell
.\mvnw.cmd package
```

```powershell
java -jar target\UTBM_Express.jar
```

`mvnw.cmd package` compile le code, lance les 352 tests et crée le `.jar`. Maven est fourni ; la première construction télécharge les bibliothèques.

- Si Maven répond `No compiler is provided in this environment`, il utilise un Java sans compilateur. Lui indiquer le JDK, puis recommencer : `$env:JAVA_HOME = "C:\chemin\du\JDK 21"`.
- Aucun dossier du chemin ne doit avoir d'apostrophe dans son nom.
- Sous Linux ou macOS : `sh mvnw package`.

Pour changer un fichier : une branche par changement, une construction réussie, puis une Pull Request vers `main`. Sans invitation dans le dépôt, travailler dans sa propre copie (bouton « Fork »). Le [mode d'emploi du code](code/README.md) donne les autres commandes et les règles de travail. Le [guide de lecture](code/guide_de_lecture.md) présente le code en cinq lots, avec des questions, leurs réponses et un petit changement à essayer.

## 9. Vérifications et résultats

| Vérification | Étendue | Résultat |
|---|---|---|
| Tests JUnit, à chaque construction | 352 tests : 128 pour `modele`, 140 pour `interfacegraphique`, 55 pour `enligne`, 9 pour `donnees`, 20 pour l'ensemble du programme | tous réussis |
| Accord entre le diagramme de classes et le code | attributs, associations, opérations et héritages des 11 classes et 5 énumérations | identiques |
| Dépendances entre les paquetages | `modele`, `donnees` et `enligne` | conformes au tableau de la partie 7 |
| Parties automatiques | 18 000 parties, de 2 à 5 joueurs | toutes allées jusqu'à leur fin normale |
| Parties en réseau | 48 parties entre deux programmes sous Windows et deux sous Linux, sur un même ordinateur | même classement dans les quatre programmes |

Les parties automatiques mesurent aussi l'équilibre du jeu (moyennes de 500 parties par colonne) :

| | 2 joueurs | 3 joueurs | 4 joueurs | 5 joueurs |
|---|---|---|---|---|
| Tours, tous joueurs confondus | 65 | 89 | 116 | 146 |
| Tickets mission réussis | 59 % | 35 % | 34 % | 25 % |
| Score moyen | 39 | 22 | 20 | 15 |
| Score du gagnant | 59 | 49 | 52 | 50 |

Les joueurs automatiques n'existent que dans les tests et jouent simplement : ces chiffres sont des ordres de grandeur. Le rapport en tire les limites du jeu (section 8.2) : à partir de 3 joueurs, les tickets mission sont souvent bloqués, car seuls deux ou trois arrêts mènent en bus aux bâtiments de chaque site.

**Ce qui n'a pas encore été vérifié :**

- une partie entre deux vrais ordinateurs, à travers un Wi-Fi et le pare-feu de Windows ;
- des parties entières jouées à la souris par les membres du groupe ;
- le jeu avec Java 17 même (il est compilé pour cette version et essayé avec les versions 21 et 25), sa fenêtre sous Linux, et macOS.

## 10. Contenu du dépôt

```
utbm-express/
├── README.md             cette page
├── code/                 le jeu : sources, tests, données, images et polices
├── rapport/              le rapport, en PDF et en LaTeX
├── uml/                  les 18 diagrammes (draw.io et PNG) et les scénarios
├── choix_techniques/     les choix techniques, en PDF et en LaTeX
├── video/                le texte à dire sur la vidéo
└── images/               les images de cette page
```

> [!NOTE]
> Le `.jar` et la vidéo ne sont pas dans ces dossiers. Ils se téléchargent dans la [version publiée](https://github.com/pierredamien21/utbm-express/releases/latest), rubrique « Assets ».

| Document | Contenu |
|---|---|
| [Rapport](rapport/rapport.pdf) | 35 pages : besoins, comportement, classes, réalisation, résultats |
| [Diagrammes UML](uml/README.md) | index des diagrammes, sources draw.io et images |
| [Choix techniques](choix_techniques/choix_techniques.pdf) | 9 pages : bibliothèques, architecture, réseau, organisation |
| [Mode d'emploi du code](code/README.md) | jouer, construire, tester, travailler à cinq |
| [Guide de lecture du code](code/guide_de_lecture.md) | cinq lots à relire et à savoir expliquer |
| [Texte de la vidéo](video/scenario.md) | cinq voix, avec le temps de chaque phrase |

## 11. Ce qui reste à faire

- [ ] Essayer le jeu et donner son avis : les cinq membres
- [ ] Jouer une partie entre deux vrais ordinateurs
- [ ] Se prononcer sur les [cinq choix du jeu](#points-sur-lesquels-le-groupe-doit-se-prononcer)
- [ ] Répartir les [cinq lots du code](code/guide_de_lecture.md), pour que chacun sache expliquer le sien
- [ ] Choisir et enregistrer les [cinq voix](#6-la-vidéo-et-les-cinq-voix)
- [ ] Choisir le nom d'équipe, demandé dans le nom des fichiers rendus
- [ ] Vérifier la taille de fichier acceptée pour le rendu : la vidéo pèse 65 Mo
- [ ] Rendre les trois fichiers

| Date | Échéance |
|---|---|
| 3 janvier 2027 | Partie essayée entre deux ordinateurs ; décision de garder ou non le jeu en réseau |
| 6 janvier | Code définitif ; `.jar` essayé sur un autre ordinateur |
| 7 janvier | Vidéo avec les voix ; rapport à jour |
| **8 janvier, avant minuit** | **Rendu** |

| Fichier à rendre | Contenu | Aujourd'hui |
|---|---|---|
| `Rapport_AP4B_NomEquipe.pdf` | le rapport | [rapport/rapport.pdf](rapport/rapport.pdf) |
| `Code_AP4B_NomEquipe.zip` | les sources Java et le `.jar` | [code/](code) et la [version publiée](https://github.com/pierredamien21/utbm-express/releases/latest) |
| `Video_AP4B_NomEquipe.mp4` | la vidéo, avec les voix | la [version publiée](https://github.com/pierredamien21/utbm-express/releases/latest), sans le son |

## 12. Équipe et encadrement

| Membre | Contribution à la conception |
|---|---|
| Ruphine Serena MAGWA WABO | Diagramme de cas d'utilisation |
| Mafor KENFACK DJIOGUE | Scénarios des cas d'utilisation |
| Moyinib Pierre Damien NADJAK | Diagrammes de séquence système |
| Ayaba Jolie ATTIOGBE | Diagrammes d'activité |
| Koffi Peter AYISSOU | Diagramme de classes |
| Les cinq membres | Diagrammes d'états-transitions et de paquetages, séquences de conception, rapport |

Encadrement : Franck GECHTER et Fatima-Zahrae EL-QORAYCHY.

## 13. Crédits et licences

- *Les Aventuriers du Rail* est édité par Days of Wonder. UTBM Express est un projet d'étudiants, sans lien avec l'éditeur.
- Bibliothèques : [FlatLaf](https://github.com/JFormDesigner/FlatLaf) et [Gson](https://github.com/google/gson), sous licence Apache 2.0 ; [JUnit 5](https://github.com/junit-team/junit-framework), sous licence EPL 2.0, pour les tests seulement.
- Polices : Work Sans et Instrument Sans, sous licence SIL OFL 1.1 ; leurs licences sont [avec les polices](code/src/main/resources/utbmexpress/interfacegraphique/polices).
- Données de transport : réseaux Optymo et évolitY, SNCF. Les horaires changent chaque année ; le plateau suit ceux relevés pour le rapport.
- Le logo de l'UTBM, sur la page de garde du rapport, appartient à l'université.
