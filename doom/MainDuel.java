package doom;

import reseau.GameConnection;

import javax.swing.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;

/** Lanceur autonome de test de Doom, distinct du démarrage intégré au salon. */
public class MainDuel {
    /** Ouvre le menu autonome sur le thread Swing. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(MainDuel::menu);
    }

    /** Propose un test local ou une connexion pair-à-pair pour le diagnostic. */
    private static void menu() {
        String[] choix = {
                "Jouer seul (test)",
                "Heberger : l'HOMME (serveur)",
                "Rejoindre : la FEMME (client)"
        };
        int c = JOptionPane.showOptionDialog(null, "Mode de jeu ?", "Duel",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, choix, choix[0]);
        if (c == 0) {
            lancer(null);
        } else if (c == 1) {
            heberger();
        } else if (c == 2) {
            rejoindre();
        }
    }

    /** Demande un port TCP valide pour le mode autonome. */
    private static int demanderPort() {
        String texte = JOptionPane.showInputDialog(null, "Port :", "5000");
        if (texte == null) return -1;
        try {
            int port = Integer.parseInt(texte.trim());
            if (port < 1 || port > 65535) throw new NumberFormatException();
            return port;
        } catch (NumberFormatException exception) {
            JOptionPane.showMessageDialog(null, "Port invalide (1 a 65535).");
            return -1;
        }
    }

    /** Attend une connexion directe sans passer par le salon central. */
    private static void heberger() {
        int port = demanderPort();
        if (port < 0) return;

        JFrame attente = new JFrame("Duel - en attente");
        attente.add(new JLabel("  En attente de l'adversaire sur le port " + port + " ...  "));
        attente.pack();
        attente.setLocationRelativeTo(null);
        attente.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        attente.setVisible(true);

        new Thread(() -> {
            try {
                // "checkers" n'est qu'une etiquette : GameConnection exige chess ou checkers
                GameConnection connexion = GameConnection.host(port, "checkers", false);
                SwingUtilities.invokeLater(() -> {
                    attente.dispose();
                    lancer(connexion);
                });
            } catch (IOException exception) {
                SwingUtilities.invokeLater(() -> {
                    attente.dispose();
                    JOptionPane.showMessageDialog(null, "Erreur : " + exception.getMessage());
                });
            }
        }, "attente-adversaire").start();
    }

    /** Se connecte directement à un hôte du mode autonome. */
    private static void rejoindre() {
        String adresse = JOptionPane.showInputDialog(null, "Adresse IP de l'homme (serveur) :", "localhost");
        if (adresse == null || adresse.trim().isEmpty()) return;
        int port = demanderPort();
        if (port < 0) return;

        new Thread(() -> {
            try {
                GameConnection connexion = GameConnection.join(adresse.trim(), port);
                SwingUtilities.invokeLater(() -> lancer(connexion));
            } catch (IOException exception) {
                SwingUtilities.invokeLater(() ->
                        JOptionPane.showMessageDialog(null, "Connexion impossible : " + exception.getMessage()));
            }
        }, "connexion-adversaire").start();
    }

    /** Crée la fenêtre de test et libère le canal réseau à sa fermeture. */
    private static void lancer(GameConnection connexion) {
        String titre = connexion == null ? "Duel (test seul)"
                : connexion.estHote() ? "Duel - vous etes l'HOMME" : "Duel - vous etes la FEMME";
        JFrame f = new JFrame(titre);
        GamePanelDuel jeu = new GamePanelDuel(false, connexion);
        f.setContentPane(jeu);
        f.pack();
        f.setMinimumSize(new java.awt.Dimension(760, 520));
        f.setLocationRelativeTo(null);
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        f.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                jeu.stopGame();
                if (connexion != null) {
                    connexion.close();
                }
            }
        });
        f.setVisible(true);
        jeu.requestFocusInWindow();
    }
}
