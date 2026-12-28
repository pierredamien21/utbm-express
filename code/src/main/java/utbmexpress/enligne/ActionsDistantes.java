package utbmexpress.enligne;

import java.io.Closeable;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.InterfaceAddress;
import java.net.NetworkInterface;
import java.net.Socket;
import java.net.SocketException;
import java.net.SocketTimeoutException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.function.Consumer;
import utbmexpress.modele.ActionsJoueur;
import utbmexpress.modele.EcouteurPartie;
import utbmexpress.modele.EtatPartie;

/** Les actions d'un joueur dont le poste n'est pas celui de l'hôte : chacune part en message sur le réseau local. */
public class ActionsDistantes implements ActionsJoueur, Closeable {
    private final Liaison hote;
    private final Consumer<String> fin;
    /** Vrai quand ce poste part de lui-même : la coupure qui suit n'est alors pas une erreur. */
    private volatile boolean parti;

    /** @param fin appelée quand la liaison se termine sans que la partie soit finie ; elle reçoit la raison, vide si le joueur a quitté la partie */
    public ActionsDistantes(InetAddress adresse, EcouteurPartie ecran, Consumer<String> fin) throws IOException {
        this.fin = fin;
        Socket socket = new Socket();
        socket.connect(new InetSocketAddress(adresse, Hote.ecoute.getPort()), 3000);
        hote = new Liaison(socket);
        hote.ecouter(Liaison.Reponse.class, reponse -> {
            if (parti) return;   // une nouvelle arrivée juste après le départ ramènerait le joueur dans la salle
            if (reponse != null && reponse.etat() != null) {
                if (reponse.etat().etat() == EtatPartie.TERMINEE) close();   // le classement est complet : l'hôte peut fermer son programme
                ecran.etatRecu(reponse.etat());
            } else {
                ecran.actionRefusee(reponse == null ? "Message illisible" : reponse.raison());
            }
        }, () -> {
            if (!parti) fin.accept("La liaison avec l'hôte est coupée");
        });
    }

    /** Demande à tout le réseau local qui héberge cette salle ; null si aucun poste ne répond en deux secondes. */
    public static InetAddress chercherHote(String numeroSalle) throws IOException {
        byte[] question = Hote.question(numeroSalle);
        try (DatagramSocket socket = new DatagramSocket()) {
            socket.setSoTimeout(500);
            for (int essai = 0; essai < 4; essai++) {
                for (InetAddress adresse : adressesDeDiffusion()) {
                    try {
                        socket.send(new DatagramPacket(question, question.length, adresse, Hote.ecoute.getPort()));
                    } catch (IOException e) {
                        // Carte réseau sans liaison : la question part par les autres.
                    }
                }
                DatagramPacket recu = new DatagramPacket(new byte[512], 512);
                try {
                    socket.receive(recu);
                    if (Arrays.equals(question, Arrays.copyOf(recu.getData(), recu.getLength()))) return recu.getAddress();
                } catch (SocketTimeoutException e) {
                    // Pas encore de réponse : un message UDP peut se perdre, on repose la question.
                }
            }
            return null;
        }
    }

    /** Ce poste, puis chaque réseau auquel il est relié : le poste de l'hôte peut être l'un ou l'autre. */
    private static List<InetAddress> adressesDeDiffusion() throws SocketException {
        List<InetAddress> adresses = new ArrayList<>(List.of(InetAddress.getLoopbackAddress()));
        for (NetworkInterface carte : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            if (!carte.isUp()) continue;
            for (InterfaceAddress a : carte.getInterfaceAddresses())
                if (a.getBroadcast() != null) adresses.add(a.getBroadcast());
        }
        return adresses;
    }

    public void ajouterJoueur(String numeroSalle, String pseudo) {
        hote.envoyer(new Liaison.Action("ajouterJoueur", numeroSalle, pseudo));
    }

    @Override public void choisirTicketsDeDepart(List<Integer> idTickets) {
        hote.envoyer(new Liaison.Action("choisirTicketsDeDepart", null, null, null, idTickets));
    }

    @Override public void prendreCarteVisible(int indice) {
        hote.envoyer(new Liaison.Action("prendreCarteVisible", indice, null, null, null));
    }

    @Override public void prendreCarteCachee() {
        hote.envoyer(new Liaison.Action("prendreCarteCachee", null, null, null, null));
    }

    @Override public void prendreRoute(int idRoute, List<Integer> idCartes) {
        hote.envoyer(new Liaison.Action("prendreRoute", null, idRoute, idCartes, null));
    }

    @Override public void piocherTickets() {
        hote.envoyer(new Liaison.Action("piocherTickets", null, null, null, null));
    }

    @Override public void validerTickets(List<Integer> idTickets) {
        hote.envoyer(new Liaison.Action("validerTickets", null, null, null, idTickets));
    }

    /** Aucun message : la fin de la liaison apprend le départ à l'hôte, comme pour une fenêtre fermée ou un réseau perdu. */
    @Override public void quitter() {
        close();
        fin.accept("");
    }

    @Override public void close() {
        parti = true;
        hote.close();
    }
}
