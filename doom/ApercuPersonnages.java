package doom;

import javax.swing.*;
import java.awt.*;

/** Fenêtre de démonstration des sprites, indépendante des parties jouables. */
public class ApercuPersonnages extends JPanel {
    private final SpriteJoueur p1 = SpriteJoueur.joueur1();
    private final SpriteJoueur p2 = SpriteJoueur.joueur2();
    private double angle = Math.PI;
    private double marche = 0;
    private int tick = 0;

    /** Anime en continu la rotation, la marche, le tir et la pose de mort. */
    public ApercuPersonnages() {
        new javax.swing.Timer(30, e -> { angle += 0.03; marche += 0.15; tick++; repaint(); }).start();
    }

    /** Dessine les deux personnages de démonstration sur un fond neutre. */
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics;
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setColor(new Color(40, 40, 45));
        g.fillRect(0, 0, getWidth(), getHeight());

        // joueur 1 : marche en tournant
        p1.dessiner(g, angle, marche, false, false, 220, 260, 150);

        // joueur 2 : cycle marche puis  tir -> mort (toutes les 3s environ)
        int etape = (tick / 100) % 3;
        p2.dessiner(g, Math.PI + 0.6, marche, etape == 1, etape == 2, 580, 260, 150);

        g.setColor(Color.WHITE);
        g.drawString("Joueur 1 (marche)", 160, 480);
        g.drawString(new String[]{"Joueur 2 (marche)", "Joueur 2 (tire)", "Joueur 2 (mort)"}[etape], 520, 480);
    }

    /** Lance l'aperçu seul pour vérifier le rendu des personnages. */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Personnages 3D");
            ApercuPersonnages p = new ApercuPersonnages();
            p.setPreferredSize(new Dimension(800, 520));
            f.setContentPane(p);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            f.setVisible(true);
        });
    }
}