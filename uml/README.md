# Conception UML d'UTBM Express

Ce dossier contient les 18 diagrammes du projet et les scénarios des cas d'utilisation. Le [rapport](../rapport/rapport.pdf) les reprend et les commente ; le [jeu](../code) en est la réalisation.

**Tous les diagrammes sont faits avec [draw.io](https://www.drawio.com).** Le fichier `.drawio` est la version de référence, l'image du même dossier en est l'export. Pour modifier un diagramme : ouvrir le `.drawio`, le corriger, puis l'exporter en PNG sous le même nom. Le rapport lit ces images : il suffit ensuite de le compiler de nouveau.

## 1. Les diagrammes

| Livrable | Source et images | Contenu |
|---|---|---|
| **Cas d'utilisation** | [UTBM_Express_CU.drawio](1_cas_utilisation/UTBM_Express_CU.drawio)<br>[image](1_cas_utilisation/cas_utilisation.png) | 2 acteurs (Joueur, Hôte) et 7 cas : « Jouer son tour » et ses 3 spécialisations, « Rejoindre une partie » et « S'authentifier » en « include », « Créer une partie ». |
| **Scénarios** | [Word](1_cas_utilisation/scenarios/Scenario_corrige_propre.docx), [PDF](1_cas_utilisation/scenarios/Scenario_corrige_propre.pdf) | Scénario nominal et alternatives des 4 cas : S'authentifier, Créer une partie (lancement automatique quand la salle est complète), Rejoindre une partie (avec la mise en place), Jouer son tour (avec ses 3 actions et la fin de la partie). |
| **Séquences système** (7) | [UTBM_Express_DSS.drawio](2_sequences_systeme/UTBM_Express_DSS.drawio), une page par séquence ; images dans la partie 2 | Chaque séquence suit son scénario étape par étape, avec toutes ses alternatives. |
| **Activités** (4) | [UTBM_Express_Diagrammes_activite.drawio](4_activites/UTBM_Express_Diagrammes_activite.drawio), une page par cas<br>[S'authentifier](4_activites/activite_sauthentifier.png), [Créer une partie](4_activites/activite_creer_partie.png), [Rejoindre une partie](4_activites/activite_rejoindre_partie.png), [Jouer son tour](4_activites/activite_jouer_son_tour.png) | Couloirs Joueur (ou Hôte) et Système. Mêmes alternatives que les scénarios et les séquences système. |
| **Classes de la conception** | [UTBM_Express_DC.drawio](3_classes/UTBM_Express_DC.drawio)<br>[image](3_classes/diagramme_classes.png) | 11 classes et 5 énumérations : le plateau (`Graphe`, `Plateau`, `Route`, `Lieu`), la partie et la salle (`Partie`, `Joueur`, `Main`), les cartes (`Carte`, `CarteLigne`, `TicketMission`, `Pioche<T>`). À chaque construction du jeu, un test compare ce diagramme au code : on ne change pas l'un sans l'autre. |
| **Classes de la réalisation** | [UTBM_Express_DC_realisation.drawio](3_classes/UTBM_Express_DC_realisation.drawio)<br>[image](3_classes/diagramme_classes_realisation.png) | Les classes ajoutées pendant la programmation, autour du modèle, selon le patron modèle-vue-contrôleur : écrans, contrôleurs, `Lanceur`, lecture des données, réseau (`Hote`, `ActionsDistantes`, `Liaison`) et types échangés avec le modèle (`ActionsJoueur`, `EcouteurPartie`, `EtatVisible`). |
| **États-transitions** | [UTBM_Express_Etats_transitions.drawio](5_etats_transitions/UTBM_Express_Etats_transitions.drawio)<br>[image](5_etats_transitions/etats_transitions_partie.png) | Le cycle de vie d'une `Partie`, de la salle ouverte au classement, avec les 5 valeurs de `EtatPartie`. Le départ d'un joueur et le cas où plus personne ne peut jouer y figurent. |
| **Séquences de conception** (2) | [UTBM_Express_Sequences_conception.drawio](6_sequences_conception/UTBM_Express_Sequences_conception.drawio), une page par séquence<br>[Prendre une route](6_sequences_conception/sequence_prendre_route.png), [Décompte final](6_sequences_conception/sequence_decompte_final.png) | Les appels entre objets. Chaque message est une opération du diagramme de classes ; seule l'interface graphique, en gris, n'y figure pas. |
| **Paquetages** | [UTBM_Express_Paquetages.drawio](7_paquetages/UTBM_Express_Paquetages.drawio)<br>[image](7_paquetages/paquetages.png) | Les 4 paquetages Java et leurs classes : `modele`, `donnees`, `interfacegraphique` et `enligne`. `Lanceur`, à la racine, les relie. `modele` n'utilise aucun autre paquetage : il se teste sans interface. |

## 2. Les 7 séquences système

| Page | Image | Contenu |
|---|---|---|
| 1 | [Créer une partie](2_sequences_systeme/dss_creer_partie.png) | L'hôte et le système (boîte noire) ; alternatives A et B dans un `alt`, ajout de l'hôte comme joueur dans un `opt`, attente des joueurs dans un `loop` (E) puis lancement automatique ; départ de l'hôte (D), avec transmission du rôle d'hôte avant le lancement. |
| 2 | [S'authentifier](2_sequences_systeme/dss_sauthentifier.png) | Le joueur entre dans la partie avec le numéro de salle et son pseudo ; alternatives A, B, C et E (pseudo déjà pris) dans un `alt`, annulation D dans un `break`. |
| 3 | [Rejoindre une partie](2_sequences_systeme/dss_rejoindre_partie.png) | Le joueur entre dans la salle (fragment `ref` vers « S'authentifier »), reçoit sa couleur de pions, puis la mise en place et ses tickets ; départs 5a et 7b dans des `break`, moins de 2 tickets gardés (7a) dans un `alt`. |
| 4 | [Jouer son tour](2_sequences_systeme/dss_jouer_son_tour.png) | Le tour d'un joueur : les 3 actions dans un `alt` de fragments `ref` vers leurs séquences ; dernier tour (4a) dans un `opt`, aucune action possible (2a), fin de partie (décompte et classement), départ d'un joueur (*a). |
| 5 | [Piocher des cartes Ligne](2_sequences_systeme/dss_piocher_cartes_ligne.png) | Action 3a : `loop` sur 2 cartes (1 seule si la première est un Pass visible) ; pioche vide, remplacement de la carte visible, 3 Pass visibles, refus d'un Pass visible en 2e carte. |
| 6 | [Prendre une route](2_sequences_systeme/dss_prendre_route.png) | Action 3b : vérifications (route libre, cartes, pions), pose des pions, défausse des cartes et points ; refus dans un `alt`. Routes grises, routes doubles et barème des points en note. |
| 7 | [Choisir des tickets mission](2_sequences_systeme/dss_choisir_tickets_mission.png) | Action 3c : 3 tickets proposés (ou ceux qui restent), au moins 1 gardé, les autres remis sous la pioche ; refus dans un `alt`. |

## 3. Les types de diagrammes UML et leur place dans le projet

UML 2 compte 14 types de diagrammes. Les deux tableaux disent, pour chacun, s'il sert à UTBM Express.

**Légende :** ✅ fait · ⚪ facultatif · ➖ inutile ici

### Diagrammes comportementaux : ce que fait le système

| Diagramme | À quoi il sert ici | État |
|---|---|---|
| **Cas d'utilisation** | Qui fait quoi avec l'application (Joueur, Hôte), avec un scénario textuel par cas. | ✅ |
| **Séquence** | Les messages échangés dans l'ordre du temps : avec le système vu comme une boîte noire, puis entre les objets. | ✅ 7 séquences système et 2 séquences de conception |
| **Activité** | Le déroulement d'un scénario, avec ses branches. | ✅ 4 diagrammes, un par cas |
| **États-transitions** | Le cycle de vie d'une partie. | ✅ |
| **Communication** | La même information qu'une séquence, présentée comme un réseau d'objets. | ➖ redondant |
| **Vue d'ensemble des interactions** | L'enchaînement de plusieurs séquences. | ➖ la séquence « Jouer son tour » enchaîne déjà les 3 actions |
| **Temps** | Des contraintes de durée précises. | ➖ |

### Diagrammes structurels : de quoi est fait le système

| Diagramme | À quoi il sert ici | État |
|---|---|---|
| **Classes** | Les classes, leurs attributs, leurs méthodes et leurs liens. C'est la base du code Java. | ✅ 2 diagrammes : la conception, puis la réalisation |
| **Paquetages** | Les grands modules et leurs dépendances. | ✅ |
| **Objets** | Un instantané d'une partie en cours. | ⚪ |
| **Déploiement** | Les machines : les ordinateurs des joueurs, sur un même réseau local. | ⚪ le rapport le décrit en un paragraphe (« Partie en réseau local ») |
| **Composants** | Les briques logicielles. | ➖ un seul programme, le même pour l'hôte et les autres joueurs : les paquetages suffisent |
| **Structure composite**, **Profil** | Trop fins pour ce projet. | ➖ |

Un nouveau diagramme irait dans un dossier numéroté à la suite (`8_…/`), avec son `.drawio` et ses images.
