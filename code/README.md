# UTBM Express

Adaptation des *Aventuriers du Rail* aux trois sites de l'UTBM, pour 2 à 5 joueurs (UE AP4B).

État : le jeu est complet, de l'accueil au classement, pour 2 à 5 joueurs, sur un seul ordinateur ou chacun sur le sien, dans un même réseau local. Le code est figé : il ne change plus que pour corriger un défaut. Il reste à l'essayer entre deux vrais ordinateurs.

## Construire et lancer

Il faut seulement le JDK 21 (Eclipse Temurin). Maven est fourni par le projet ; la première construction télécharge les bibliothèques, puis tout se fait sans Internet. Sous Windows, aucun dossier du chemin ne doit avoir d'apostrophe dans son nom : `mvnw.cmd`, le script fourni par Maven, ne l'accepte pas.

Sous Windows, dans PowerShell, depuis ce dossier :

```powershell
$env:JAVA_HOME = "C:\chemin\du\JDK 21"   # si la variable ne désigne pas déjà un JDK
.\mvnw.cmd package                       # compile, teste et crée le .jar
java -jar target\UTBM_Express.jar
```

Sous Linux ou macOS : `sh mvnw package`, puis `java -jar target/UTBM_Express.jar`.

Dans un éditeur (IntelliJ IDEA, Eclipse, VS Code), ouvrir ce dossier comme projet Maven et lancer la classe `utbmexpress.Lanceur`.

Pour jouer, un Java 17 ou plus récent suffit : le `.jar` contient les bibliothèques, les images et les polices. Il se lance aussi par un double-clic, si Windows ouvre les fichiers `.jar` avec Java. Un Java trop ancien répond `UnsupportedClassVersionError` ; la commande `java -version` dit lequel est installé.

## Jouer à plusieurs sur un ordinateur

À l'accueil : « Un seul ordinateur », le nombre de joueurs, un pseudo par joueur, puis « Lancer la partie ». Les pseudos suivent l'ordre des tours. Entre deux tours, « Au tour de… » cache la main et les tickets : le joueur suivant s'installe, puis clique sur « Voir ma main ».

- **Prendre des cartes Ligne** : cliquer sur une carte visible ou sur la pioche, deux fois.
- **Prendre une route** : cliquer sur la route. La vue plonge vers elle : il ne reste sur le plateau que ses cases et ses deux lieux. Cliquer ensuite sur une pile de sa main (un clic sur les Pass en ajoute un), puis sur « Prendre la route » : les pions arrivent un par un, et la vue revient à tout le plateau. « Annuler », ou un clic à côté de la route, y renonce. Les routes que le joueur ne peut pas prendre s'estompent.
- **Prendre des tickets mission** : cliquer sur le paquet de tickets, puis sur ceux à garder.
- Entrée vaut un clic sur le bouton blanc, Échap sur celui du dessous.

Une action interdite est refusée avec sa raison, et rien ne change.

Pour se repérer sur le plateau :

- survoler un ticket entoure ses deux lieux ; un clic les garde entourés, un second les libère ;
- survoler un lieu affiche son nom en grand ;
- survoler un joueur fait ressortir son réseau.

À la fin, le décompte retourne les tickets un par un ; « Passer le décompte » montre aussitôt le classement. Un clic sur un joueur remontre alors ses tickets et son réseau. « Retour à l'accueil » garde les pseudos : une revanche se lance d'un clic.

## Jouer chacun sur son ordinateur

**Chaque joueur doit avoir `UTBM_Express.jar` et un Java 17 ou plus récent sur son ordinateur** : c'est en lançant ce fichier qu'il crée la salle ou y entre. Le jeu n'est pas un site : il ne s'ouvre ni dans un navigateur, ni sur un téléphone. Il ne demande ni compte ni accès à Internet. À plusieurs sur un seul ordinateur, un seul fichier suffit.

1. Copier le même `UTBM_Express.jar` sur chaque ordinateur : par clé USB, par un dossier partagé en ligne ou depuis la page de téléchargement du projet (Gmail refuse les fichiers `.jar`, même dans un `.zip`). Relier ensuite tous les ordinateurs au même réseau.
2. Sur le premier, « Créer une partie », « Un ordinateur par joueur », le nombre de joueurs, un pseudo, « Créer la salle ». Windows demande une autorisation : l'accepter avec un compte administrateur, car un refus crée des règles de blocage. S'il propose plusieurs types de réseaux, cocher aussi les réseaux publics : un Wi-Fi est souvent classé ainsi.
3. Sur les autres, « Rejoindre une partie », le numéro affiché, un pseudo, « Rejoindre la salle ». Si la salle n'est pas trouvée, un champ de plus apparaît : y saisir l'adresse affichée sur l'écran de l'hôte.
4. La partie s'ouvre partout dès que la salle est complète.

Chacun ne voit que sa main et ses tickets. La vue ne plonge vers une route que sur l'écran du joueur qui la choisit : les autres gardent le plateau entier et y voient arriver les pions. L'écran dit ce que vient de faire le joueur précédent, et la colonne de gauche garde la dernière prise de chacun ; « vous » y marque le joueur de cet ordinateur. Sous Windows, l'icône du jeu clignote dans la barre des tâches quand vient son tour et qu'une autre fenêtre est devant.

**La partie se trouve sur le premier ordinateur, celui de l'hôte.** Son programme doit rester ouvert jusqu'au classement, même si l'hôte ne joue pas ou a quitté la partie : sinon, elle s'arrête pour tous. Brancher cet ordinateur et désactiver sa mise en veille.

« Quitter la partie » est possible à tout moment : les autres continuent, et celui qui part ne peut pas revenir. Un ordinateur muet plus de 30 secondes, parce qu'il a perdu le réseau ou s'est mis en veille, compte comme parti.

Sur un seul ordinateur, même sans réseau, « Ouvrir une autre fenêtre du jeu » remplace un deuxième ordinateur : le numéro de la salle y est déjà écrit.

## Où ranger quoi

| Paquetage | Contenu | Peut utiliser |
|---|---|---|
| `modele` | Les classes du diagramme de classes et les règles | aucun autre paquetage |
| `donnees` | La lecture des fichiers JSON | `modele` |
| `enligne` | Les échanges entre l'hôte et les autres postes | `modele` |
| `interfacegraphique` | Les écrans, leurs contrôleurs, les couleurs et les polices | `modele` et `enligne` |

`Lanceur`, à la racine, crée la partie, les écrans et leurs contrôleurs, et les relie. `PaquetagesTest` vérifie les trois premières lignes du tableau à chaque construction. `DiagrammeDeClassesTest` compare le code de `modele` au diagramme de classes, `../uml/3_classes/UTBM_Express_DC.drawio` ; sans ce fichier à côté du projet, il est ignoré.

Les fichiers JSON, les images et les polices vont dans `src/main/resources`, dans le dossier du paquetage qui les lit.

`noms.png` porte les noms, les arrêts et les bâtiments ; il est dessiné par-dessus les pions. Si `plateau.jpg` ou les positions de `lieux.json` changent, il faut le refaire. De près, `GrosPlan` redessine la route et ses deux lieux : un changement d'aspect de l'image est à y reporter.

## Faire jouer des parties par les tests

À chaque construction, des joueurs automatiques jouent des parties entières, de 2 à 5 joueurs, contrôlées après chaque action. Ils n'existent que dans les tests. Pour en jouer davantage :

```powershell
.\mvnw.cmd test "-Dtest=PartiesAutomatiquesTest" "-Dparties=250"
```

Pour mesurer ce que donnent d'autres nombres de cartes Ligne et de Pass :

```powershell
.\mvnw.cmd test "-Dtest=MesuresParties" "-Dparties=500"
```

## Voir la fin d'une partie sans la jouer

```powershell
java -cp "target\UTBM_Express.jar;target\test-classes" utbmexpress.modele.PartiePresqueFinie
```

Après une construction, cette commande ouvre le jeu habituel. Seule différence : les parties créées dans cette fenêtre commencent à quelques tours de la fin, jouées jusque-là par des joueurs automatiques, ce qui prend quelques secondes. Entre plusieurs ordinateurs, l'hôte est donc le seul à en avoir besoin. Sous Linux ou macOS, écrire `/` et `:` à la place de `\` et `;`.

## Travailler à cinq

Le [guide de lecture](guide_de_lecture.md) découpe le code en cinq lots. Il donne pour chacun l'ordre de lecture, les questions auxquelles savoir répondre et un petit changement à essayer.

- Une branche par lot. Avant de la réunir à la branche principale, `mvnw package` doit réussir : la branche principale s'exécute toujours.
- Chaque règle du jeu est écrite avec son test JUnit.
- `Partie` contrôle une action avant de changer quoi que ce soit. Un refus lève `ActionRefuseeException`, dont le message s'affiche tel quel.
- `Partie` ne vérifie pas qui envoie l'action : `ActionsLocales` et `Hote` s'assurent que c'est le joueur courant.
- Un écran se dessine à partir d'un `EtatVisible`, jamais à partir de `Partie`.
- Tout ce qui touche à l'écran ou à la partie se fait dans le thread de l'interface. Lecture, écriture et recherche sur le réseau se font en dehors (voir `Liaison`).
- Les textes sont en français et reprennent les mots du rapport : cartes Ligne, Pass, tickets mission, pions, salle, pseudo, hôte.
