# Guide de lecture du code

Le code est découpé en cinq lots. Pour chacun, ce guide donne l'ordre de lecture, les questions auxquelles savoir répondre et un petit changement à essayer. But : que chaque membre du groupe puisse expliquer son lot sans notes.

**Méthode.** Lire les classes dans l'ordre, répondre aux questions à voix haute, puis faire le changement proposé : un test doit échouer. Annuler ensuite le changement. Pour lancer les tests d'une seule classe, depuis ce dossier et avec le JDK, comme dans le [mode d'emploi](README.md) :

```powershell
.\mvnw.cmd test "-Dtest=PlateauTest"
```

| Lot | Lignes de code |
|---|---|
| 1. Plateau et joueurs | 400 |
| 2. Cartes et partie | 500 |
| 3. Données et plateau cliquable | 1 690 |
| 4. Écrans et contrôleurs | 2 760 |
| 5. Échanges, réseau et livraison | 740 |

Les classes ajoutées pendant le développement sont comptées dans le lot qui s'en sert le plus. Le lot 4 est donc bien plus long que les autres. Pour partager plus également, le membre du lot 1 peut lire aussi l'accueil et la salle d'attente (`ControleurAccueil`, `EcranAccueil`, `EcranAttente`, `EcranBillet`), et celui du lot 2 le classement (`EcranClassement`, `Decompte`, `PanneauClassement`, `PanneauTicketsReveles`). Le lot 4 descend alors à 1 610 lignes.

## Ce que chacun doit savoir

**Le trajet d'un clic, quand un joueur prend une route.** C'est la séquence de conception « Prendre une route » du rapport ([image](../uml/6_sequences_conception/sequence_prendre_route.png)).

1. `PanneauPlateau` trouve la route qui est sous la souris.
2. `ControleurPartie` reçoit ce geste par l'interface `EcouteurEcran`, et la vue plonge vers la route. Le joueur choisit ses cartes, puis clique sur « Prendre la route ».
3. Le contrôleur appelle `ActionsJoueur.prendreRoute` avec des identifiants : celui de la route et ceux des cartes.
4. `Partie.prendreRoute` vérifie les règles, puis change la partie.
5. Un nouvel `EtatVisible` revient par l'interface `EcouteurPartie`, et l'écran l'affiche. En cas de refus, c'est la raison qui revient.

Sur un seul ordinateur, `ActionsLocales` fait l'étape 3 en appelant directement `Partie`. En réseau, `ActionsDistantes` envoie un message à `Hote`, qui fait la même chose sur l'ordinateur de l'hôte. Les autres étapes ne changent pas.

**Trois règles valables partout**

- Un écran ne lit jamais `Partie` : il affiche un `EtatVisible`, qui ne contient que ce que son joueur a le droit de voir.
- Une action refusée ne change rien : `Partie` vérifie tout avant de modifier quoi que ce soit.
- `modele` n'utilise aucun autre paquetage. `PaquetagesTest` le vérifie à chaque construction.

## Lot 1. Plateau et joueurs

**À lire** : `Lieu`, `Couleur` et les autres énumérations, `Route`, `Graphe`, `Plateau`, `Main`, `Joueur`. Puis les tests `PlateauTest` et `JoueurTest`.

| Question | Réponse | Où |
|---|---|---|
| Pourquoi `Plateau` hérite-t-il de `Graphe` ? | `Graphe` ne connaît que des lieux et des routes ; `Plateau` ajoute ce qui dépend des joueurs. `Graphe` sert aussi seul, pour les routes d'un seul joueur. | `Plateau.sontRelies` |
| Comment sait-on qu'un ticket est réussi ? | On part du premier lieu et on visite ses voisins, puis les leurs, sans compter deux fois le même lieu. Le ticket est réussi si l'on atteint le second. | `Graphe.sontRelies` |
| Comment trouve-t-on le plus long trajet ? | Une méthode récursive essaie chaque route qui part du lieu, puis recommence au bout avec les routes qui restent. On peut repasser par un lieu, jamais par une route. | `Plateau.plusLongDepuis` |
| Qu'est-ce qu'une route double ? | Deux objets `Route` entre les mêmes lieux. À 2 ou 3 joueurs, la seconde voie se ferme quand la première est prise. | `Plateau.getRoutesLibres` |
| Qui peut changer la main d'un joueur ? | `getCartesLigne` rend une liste non modifiable. Il faut passer par `ajouterCarteLigne` et `retirerCartesLigne` : c'est l'encapsulation. | `Main` |
| Pourquoi des énumérations ? | Une couleur ou un état n'a que les valeurs prévues : une valeur inventée ne compile pas. | `Couleur`, `EtatPartie` |

**À essayer.** Dans `Plateau.getRoutesLibres`, remplacer `nbJoueurs > 3` par `nbJoueurs > 2`. À trois joueurs, les deux voies d'une route double restent alors libres, et `PlateauTest.aDeuxOuTroisJoueursUneRouteDoubleNeSertQuUneFois` échoue.

## Lot 2. Cartes et partie

**À lire** : `Carte`, `CarteLigne`, `TicketMission`, `Pioche`, `ActionRefuseeException`, puis `Partie`, dans l'ordre de ses quatre parties : la salle, le tour du joueur courant, ce que l'on peut consulter, le déroulement. Puis les tests `PartieRoutesTest`, `PartieCartesLigneTest`, `PartieTicketsTest` et `PartieFinTest`.

| Question | Réponse | Où |
|---|---|---|
| À quoi sert la classe abstraite `Carte` ? | Elle porte ce que les cartes Ligne et les tickets mission ont en commun, leur identifiant. La même classe `Pioche<T extends Carte>` sert alors aux deux : c'est la généricité. | `Pioche` |
| Pourquoi un refus ne change-t-il rien ? | Tous les contrôles viennent avant le premier changement. Un contrôle qui échoue lève `ActionRefuseeException`, que le compilateur oblige à traiter. | `Partie.prendreRoute` |
| Comment un tour se termine-t-il ? | `finirAction` lance le dernier tour s'il reste 2 pions ou moins, puis `passerAuJoueurSuivant` saute les joueurs partis ou bloqués. | `Partie.finirAction` |
| Comment s'arrête la partie ? | Au dernier tour, `toursRestants` part du nombre de joueurs et baisse d'un à chaque joueur, même parti. Quand il n'en reste plus, vient le décompte. | `Partie.passerAuJoueurSuivant` |
| Que se passe-t-il quand trois Pass sont visibles ? | Les cinq cartes visibles partent à la défausse et cinq autres les remplacent. | `Partie.completerCartesVisibles` |
| À quoi sert la graine ? | Les deux pioches tirent leurs mélanges du même générateur : la même graine redonne les mêmes cartes. Un test peut ainsi rejouer une partie. | constructeur de `Partie` |
| Que devient un joueur qui part ? | Ses routes restent prises et il garde ses points, mais il ne joue plus et ne peut plus gagner. Les tickets qu'on lui proposait retournent sous la pioche. | `Partie.retirerJoueur` |

**À essayer.** Dans `Partie`, donner la valeur 3 à `SEUIL_DERNIER_TOUR`. Le dernier tour commence trop tôt, et `PartieFinTest.aTroisPionsLaPartieContinue` échoue.

## Lot 3. Données et plateau cliquable

**À lire** : les quatre fichiers de `src/main/resources/utbmexpress/donnees`, `ChargeurDonnees`, `PanneauDessine`, `PanneauPlateau`, `GrosPlan`. Parcourir seulement `Theme` (couleurs et polices) et `Dessins` (cartes, tickets, véhicules). Puis les tests `ChargeurDonneesTest`, `PanneauPlateauTest` et `GrosPlanTest`.

| Question | Réponse | Où |
|---|---|---|
| Comment un fichier JSON devient-il des objets ? | Gson remplit un `record` par ligne du fichier, d'après les noms. `ChargeurDonnees` en fait des `Lieu`, des `Route` et des `TicketMission`. | `ChargeurDonnees` |
| Pourquoi écrire « UTF-8 » à la lecture ? | Avant Java 18, la lecture suit par défaut le codage de l'ordinateur : sous Windows, les accents seraient faux. | `ChargeurDonnees.lire` |
| Pourquoi les positions ne sont-elles pas dans `Lieu` ? | Elles ne servent qu'à dessiner. `Lanceur` les prend dans `ChargeurDonnees` et les donne à l'écran ; le modèle les ignore. | `getPositions`, `getCotes` |
| Comment un clic trouve-t-il sa route ? | `versFenetre` mène du dessin à la fenêtre. La transformation inverse ramène le clic dans le dessin, où chaque voie a sa zone. | `PanneauDessine.versDessin`, `PanneauPlateau.sous` |
| Comment les pions suivent-ils une route en pente ? | Chaque voie a son repère : l'origine est au lieu de départ et l'axe des x suit la voie. Les pions s'y dessinent à plat. | `PanneauPlateau.repere` |
| Comment les noms restent-ils lisibles ? | Ils sont dans une deuxième image, transparente, dessinée après les pions. | `noms.png`, `PanneauPlateau.paintComponent` |
| Comment la vue plonge-t-elle vers une route ? | `GrosPlan` agrandit le plateau autour d'elle, de plus en plus, pendant qu'il s'efface ; il redessine la route et ses deux lieux, qui restent nets. `EcranPartie` fait glisser l'approche de 0, tout le plateau, à 1, la route seule. | `GrosPlan.zoomer`, `EcranPartie.approcher` |
| Pourquoi garder des images en mémoire ? | Dessiner tout le réseau est long, le recopier presque immédiat. Au survol, il ne reste que la route éclairée à dessiner. | `Dessins.calque` |

**À essayer.** Dans `tickets.json`, donner 5 points au premier ticket, Multiplexe – Tour, qui en vaut 4. `ChargeurDonneesTest.chaqueTicketVautSonPlusCourtTrajet` échoue : un ticket vaut la longueur de son plus court trajet.

## Lot 4. Écrans et contrôleurs

**À lire** : `Navigation`, `Lanceur`, `Fenetre`, `EcouteurEcran`, `ControleurPartie`, `Paiement`, `EcranPartie`, puis `ControleurAccueil`, `EcranAccueil`, `EcranAttente`, `EcranClassement` et `Decompte`. Parcourir seulement `EcranBillet` et `EcranPlateau`, dont les quatre écrans héritent, les panneaux (`PanneauMain`, `PanneauPioches`, `PanneauTickets`, `PanneauJoueurs`, `PanneauClassement`, `PanneauTicketsReveles`), `DerniereAction`, `Animation` et `CarteEnVol`. Puis les tests `ControleurPartieTest`, `LanceurTest` et `EcranClassementTest`.

| Question | Réponse | Où |
|---|---|---|
| Qui est le modèle, la vue, le contrôleur ? | Modèle : `Partie`. Vue : `EcranPartie`, qui affiche un `EtatVisible` et transmet les gestes. Contrôleur : `ControleurPartie`, qui fait d'un geste une action et d'une réponse un affichage. | les trois classes |
| Comment l'écran prévient-il le contrôleur sans le connaître ? | Par l'interface `EcouteurEcran`, que `ControleurPartie` réalise. C'est le principe des écouteurs de Swing. | `EcranPartie.ecouter` |
| Pourquoi un double-clic ne prend-il qu'une carte ? | Le panneau ignore le second clic, et le contrôleur ignore tout geste tant que la réponse n'est pas arrivée. | `PanneauDessine`, `ControleurPartie.envoyer` |
| Comment la main reste-t-elle cachée au joueur suivant ? | `passerLaMain` affiche le même état sans rien de privé, jusqu'au clic sur « Voir ma main ». | `EtatVisible.sansMain` |
| Comment passe-t-on d'un écran à l'autre ? | Les contrôleurs le demandent à l'interface `Navigation`, sans connaître la fenêtre. `Lanceur` la réalise : lui seul tient la fenêtre et lit les données. | `Lanceur` |
| Pourquoi `SwingUtilities.invokeLater` ? | Swing ne s'utilise que dans son propre thread. Tout ce qui touche à l'écran ou à la partie s'y exécute. | `Lanceur.main` |
| Comment une carte glisse-t-elle ? | `Animation` redessine environ soixante fois par seconde, avec un avancement qui va de 0 à 1. `CarteEnVol` en déduit sa place. | `Animation.jouer` |

**À essayer.** Dans `ControleurPartie.envoyer`, retirer `enAttente = true;`. Des clics rapides envoient alors plusieurs actions, et `ControleurPartieTest.tantQueLaReponseNEstPasLaLesClicsSontIgnores` échoue.

## Lot 5. Échanges, réseau et livraison

**À lire** : `ActionsJoueur`, `EcouteurPartie`, `ActionsLocales`, `EtatVisible`, `Liaison`, `Hote`, `ActionsDistantes`, puis `pom.xml`. Puis les tests `ActionsLocalesTest`, `EtatVisibleTest`, `DeuxPostesTest` et `ActionsDistantesTest`.

| Question | Réponse | Où |
|---|---|---|
| Pourquoi une interface `ActionsJoueur` ? | Elle a deux réalisations : `ActionsLocales` appelle `Partie`, `ActionsDistantes` envoie un message. Le contrôleur ignore laquelle il utilise : c'est le polymorphisme. | `ActionsJoueur` |
| Qui décide, en réseau ? | L'hôte seul, car la partie est sur son ordinateur. `ActionsLocales` vérifie que c'est le tour de l'auteur, puis `Partie` vérifie les règles. | `Hote.jouer`, `ActionsLocales.jouer` |
| Comment la main d'un joueur reste-t-elle secrète ? | L'hôte prépare un `EtatVisible` différent pour chacun. Il ne contient que des valeurs, jamais un objet du jeu. | `Hote.diffuser`, `EtatVisible.pour` |
| À quoi ressemble un message ? | Un objet JSON par ligne, au nom de l'opération, avec des identifiants : `{"action":"prendreRoute","idRoute":25,"idCartes":[37]}`. | `Liaison.Action` |
| Pourquoi UDP, puis TCP ? | UDP permet de demander à tout le réseau local qui héberge la salle, sans connaître d'adresse. TCP fait ensuite arriver tous les messages, dans l'ordre. | `ActionsDistantes.chercherHote`, `Liaison` |
| Quels threads travaillent ? | L'hôte en a un pour accueillir les postes et un pour répondre aux recherches. Chaque liaison en a un pour lire et un pour écrire. Le joueur qui cherche une salle le fait dans un `SwingWorker`. Les messages reçus sont tous traités dans le thread de l'interface, l'un après l'autre. | `Hote`, `Liaison.ecouter`, `ControleurAccueil` |
| Comment voit-on qu'un joueur a perdu le réseau ? | Chaque poste envoie une ligne vide toutes les 10 secondes. Après 30 secondes de silence, le joueur compte comme parti. | constructeur de `Liaison` |
| Pourquoi un seul `.jar` suffit-il ? | Maven Shade y réunit le code, les données, FlatLaf et Gson. Le code est compilé pour Java 17 : il fonctionne avec cette version et les suivantes. | `pom.xml` |

**À essayer.** Dans `ActionsLocales.jouer`, retirer la ligne qui commence par `if (estLeTourDUnAutre())`. Un joueur peut alors jouer à la place d'un autre, et `ActionsDistantesTest.uneActionHorsDeSonTourEstRefuseeASonAuteurSeulement` échoue.
