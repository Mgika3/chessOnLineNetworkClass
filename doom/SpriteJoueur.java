package doom;

import java.awt.*;
import java.awt.geom.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Construit et projette un sprite de joueur à partir de formes 2D colorées.
 * Le même rendu sert à l'aperçu et à l'affichage du personnage adverse en jeu.
 */
public final class SpriteJoueur {
    private static final double D = 6; // distance de la caméra
    private static final Color PEAU = new Color(255, 209, 209); // Teinte de peau réaliste

    private final boolean femme;
    private final Color haut, bas, cheveux, yeux;

    /** Conserve les proportions et couleurs utilisées lors de la construction du modèle. */
    private SpriteJoueur(boolean femme, Color haut, Color bas, Color cheveux, Color yeux) {
        this.femme = femme;
        this.haut = haut;
        this.bas = bas;
        this.cheveux = cheveux;
        this.yeux = yeux;
    }

    // Personnage Féminin (Humaine )
    /** Crée la variante féminine du sprite. */
    public static SpriteJoueur femme() {
        return new SpriteJoueur(true, new Color(75, 60, 50), new Color(35, 35, 40), new Color(90, 55, 35), new Color(50, 100, 150));
    }

    // Personnage Masculin (Humain )
    /** Crée la variante masculine du sprite. */
    public static SpriteJoueur homme() {
        return new SpriteJoueur(false, new Color(50, 80, 120), new Color(40, 45, 50), new Color(40, 30, 20), new Color(80, 50, 30));
    }

    /** Fournit le sprite attribué au premier emplacement de joueur. */
    public static SpriteJoueur joueur1() { return femme(); }
    /** Fournit le sprite attribué au second emplacement de joueur. */
    public static SpriteJoueur joueur2() { return homme(); }

    /** Construit les formes du personnage et les dessine dans un aperçu 2D. */
    public void dessiner(Graphics2D g, double rot, double marche, boolean tire, boolean mort,
                         int ecranX, int ecranY, double echelle) {
        Scene s = new Scene(rot, mort, ecranX, ecranY, echelle);
        construireHumain(s, mort ? 0 : marche, tire && !mort);
        s.rendre(g);
    }

    // Construction d'un personnage HUMAIN
    /** Assemble les membres, vêtements, visage et arme dans la scène projetée. */
    private void construireHumain(Scene s, double m, boolean tire) {
        double sw = Math.sin(m) * 0.3;
        double proportion = femme ? 0.85 : 1.0;
        Color chaussures = new Color(30, 25, 25);
        Color metalPistolet = new Color(74, 141, 200);
        Color crossePistolet = new Color(50, 35, 25);

        // 1. JAMBES HUMAINES (Pantalon / Short et chaussures)
        Color couleurPantalon = bas;
        for (int cote = -1; cote <= 1; cote += 2) {
            double x = cote * 0.12;
            double z = cote < 0 ? sw : -sw;
            double genou = z * 0.5 + 0.03;

            // Cuisse et mollet humains
            s.capsule(x, 0.92, 0, x, 0.50, genou, 0.085 * proportion, couleurPantalon);
            s.capsule(x, 0.50, genou, x, 0.08, z, 0.075 * proportion, couleurPantalon);
            // Chaussures / Bottines
            s.capsule(x, 0.08, z, x, 0.04, z + 0.15, 0.07, chaussures);
        }

        // 2. TRONC HUMAIN (Veste / Chemise / Débardeur)
        double largeurEpaule = femme ? 0.23 : 0.30;
        if (femme) {
            s.tube(0.96, 0.14, 0.10, 1.48, 0.19, 0.11, haut); // Buste ajusté
            s.tube(0.94, 0.18, 0.11, 0.72, 0.18, 0.11, bas);  // Short / Ceinture
        } else {
            s.tube(0.95, 0.18, 0.12, 1.50, 0.26, 0.14, haut); // Torse large
            s.tube(0.88, 0.19, 0.12, 0.96, 0.20, 0.13, bas);  // Ceinture
        }

        // Épaules humaines
        s.sphere(-largeurEpaule, 1.44, 0, 0.065 * proportion, haut);
        s.sphere(largeurEpaule, 1.44, 0, 0.065 * proportion, haut);

        // 3. TÊTE & VISAGE HUMAIN
        // Cou
        s.capsule(0, 1.46, 0, 0, 1.58, 0, 0.05 * proportion, PEAU);
        // Tête (Sphère de peau)
        s.sphere(0, 1.72, 0, femme ? 0.135 : 0.145, PEAU);

        // Cheveux humains (plus longs pour la femme, courts pour l'homme)
        s.sphere(0, 1.76, -0.03, femme ? 0.15 : 0.155, cheveux);
        if (femme) {
            // Queue de cheval ou cheveux attachés
            s.capsule(0, 1.72, -0.08, 0, 1.30, -0.12, 0.09, cheveux);
        }

        // Visage : Yeux expressifs et bouche
        s.sphere(-0.05, 1.74, 0.125, 0.018, yeux);
        s.sphere(0.05, 1.74, 0.125, 0.018, yeux);
        s.sphere(0, 1.68, 0.135, 0.015, new Color(194, 36, 207)); // Nez / Bouche discrète

        // 4. BRAS HUMAINS ET PISTOLET
        // Bras gauche (mouvement naturel)
        s.capsule(-largeurEpaule, 1.44, 0, -largeurEpaule - 0.02, 1.20, -sw * 0.4, 0.065 * proportion, haut);
        s.capsule(-largeurEpaule - 0.02, 1.20, -sw * 0.4, -largeurEpaule - 0.02, 0.95, -sw, 0.055 * proportion, PEAU); // Main nue

        // Bras droit (tendu tenant le pistolet humain)
        s.capsule(largeurEpaule, 1.44, 0, largeurEpaule + 0.02, 1.34, 0.25, 0.065 * proportion, haut);
        s.capsule(largeurEpaule + 0.02, 1.34, 0.25, 0.21, 1.39, 0.50, 0.055 * proportion, PEAU); // Avant-bras + main

        // Le pistolet en main
        s.capsule(0.21, 1.41, 0.50, 0.21, 1.41, 0.78, 0.03, metalPistolet); // Canon du pistolet
        s.capsule(0.21, 1.39, 0.52, 0.21, 1.28, 0.50, 0.032, crossePistolet); // Crosse

        // Flash de tir lumineux réaliste
        if (tire) {
            s.sphere(0.21, 1.41, 0.88, 0.09, new Color(255, 220, 50));
            s.sphere(0.21, 1.41, 0.90, 0.045, Color.WHITE);
        }
    }


    // Moteur 3D interne (Scene & Pieces)

    /** Forme projetée avec sa profondeur pour ordonner le rendu. */
    private static final class Piece {
        final double profondeur;
        final Consumer<Graphics2D> action;
        Piece(double profondeur, Consumer<Graphics2D> action) {
            this.profondeur = profondeur;
            this.action = action;
        }
    }

    /** Mélange deux couleurs pour produire les ombres et reflets du sprite. */
    private static Color mix(Color a, Color b, double t) {
        return new Color(
                (int) Math.clamp(a.getRed() + (b.getRed() - a.getRed()) * t, 0, 255),
                (int) Math.clamp(a.getGreen() + (b.getGreen() - a.getGreen()) * t, 0, 255),
                (int) Math.clamp(a.getBlue() + (b.getBlue() - a.getBlue()) * t, 0, 255)
        );
    }

    /** Projection perspective et liste des primitives formant le personnage. */
    private static final class Scene {
        final double cos, sin, ox, oy, e;
        final boolean mort;
        final List<Piece> pieces = new ArrayList<>();

        Scene(double rot, boolean mort, int ox, int oy, double e) {
            this.cos = Math.cos(rot);
            this.sin = Math.sin(rot);
            this.mort = mort;
            this.ox = ox;
            this.oy = oy;
            this.e = e;
        }

        /** Convertit un point 3D local en coordonnées écran avec une perspective simple. */
        double[] p(double x, double y, double z) {
            if (mort) { double ny = z + 0.25; z = -y; y = ny; } // Couché au sol si mort
            double rx = x * cos + z * sin;
            double rz = -x * sin + z * cos;
            double k = e * D / (rz + D);
            return new double[]{ox + rx * k, oy - (y - 1) * k, k, rz};
        }

        /** Ajoute une sphère ombrée à la liste des formes à trier et dessiner. */
        void sphere(double x, double y, double z, double r, Color c) {
            double[] q = p(x, y, z);
            double R = r * q[2];
            pieces.add(new Piece(q[3], g -> {
                Paint ancien = g.getPaint();
                g.setPaint(new RadialGradientPaint(
                        new Point2D.Double(q[0] - R * 0.35, q[1] - R * 0.4),
                        (float) Math.max(1.0, R * 1.4),
                        new float[]{0f, 1f},
                        new Color[]{mix(c, Color.WHITE, 0.35), mix(c, Color.BLACK, 0.45)}));
                g.fill(new Ellipse2D.Double(q[0] - R, q[1] - R, 2 * R, 2 * R));
                g.setPaint(ancien);
            }));
        }

        /** Représente un membre par un segment épais avec un liseré lumineux. */
        void capsule(double x1, double y1, double z1, double x2, double y2, double z2,
                     double r, Color c) {
            double[] a = p(x1, y1, z1), b = p(x2, y2, z2);
            double w = Math.max(1.0, r * (a[2] + b[2]));
            pieces.add(new Piece((a[3] + b[3]) / 2, g -> {
                Stroke ancien = g.getStroke();
                g.setStroke(new BasicStroke((float) w, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(mix(c, Color.BLACK, 0.35));
                g.draw(new Line2D.Double(a[0], a[1], b[0], b[1]));
                g.setStroke(new BasicStroke((float) (w * 0.72), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(c);
                g.draw(new Line2D.Double(a[0] - w * 0.08, a[1] - w * 0.06, b[0] - w * 0.08, b[1] - w * 0.06));
                g.setStroke(new BasicStroke((float) Math.max(1.0, w * 0.25), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g.setColor(mix(c, Color.WHITE, 0.35));
                g.draw(new Line2D.Double(a[0] - w * 0.18, a[1] - w * 0.14, b[0] - w * 0.18, b[1] - w * 0.14));
                g.setStroke(ancien);
            }));
        }

        /** Ajoute un volume elliptique facetté pour le torse ou les vêtements. */
        void tube(double y1, double rx1, double rz1, double y2, double rx2, double rz2, Color c) {
            int n = 16;
            double[][] haut = new double[n + 1][], bas = new double[n + 1][];
            for (int i = 0; i <= n; i++) {
                double a = 2 * Math.PI * i / n;
                haut[i] = p(rx1 * Math.cos(a), y1, rz1 * Math.sin(a));
                bas[i] = p(rx2 * Math.cos(a), y2, rz2 * Math.sin(a));
            }
            for (int i = 0; i < n; i++) {
                double am = 2 * Math.PI * (i + 0.5) / n;
                double nx = Math.cos(am), nz = Math.sin(am);
                double nxr = nx * cos + nz * sin;
                double nzr = -nx * sin + nz * cos;
                double lum = Math.min(1, 0.45 + 0.55 * Math.max(0, -nzr * 0.7 - nxr * 0.4));
                Color col = mix(Color.BLACK, c, lum);
                Polygon poly = new Polygon();
                poly.addPoint((int) haut[i][0], (int) haut[i][1]);
                poly.addPoint((int) haut[i + 1][0], (int) haut[i + 1][1]);
                poly.addPoint((int) bas[i + 1][0], (int) bas[i + 1][1]);
                poly.addPoint((int) bas[i][0], (int) bas[i][1]);
                double prof = (haut[i][3] + haut[i + 1][3] + bas[i][3] + bas[i + 1][3]) / 4;
                pieces.add(new Piece(prof, g -> {
                    g.setColor(col);
                    g.fillPolygon(poly);
                    g.drawPolygon(poly);
                }));
            }
        }

        /** Trie les formes par profondeur puis les dessine de l'arrière vers l'avant. */
        void rendre(Graphics2D g) {
            g.setColor(new Color(0, 0, 0, 90));
            g.fill(new Ellipse2D.Double(ox - e * 0.4, oy + e - e * 0.11, e * 0.8, e * 0.22));
            pieces.sort((a, b) -> Double.compare(b.profondeur, a.profondeur));
            for (Piece piece : pieces) {
                piece.action.accept(g);
            }
        }
    }

    // Placement dans la vue 3D du labyrinthe (appelé par GamePanel)
    private static final int T = 400;          // taille de l'image de travail
    private static final double ECH = 160;     // échelle du personnage dans cette image
    private final java.awt.image.BufferedImage tampon =
            new java.awt.image.BufferedImage(T, T, java.awt.image.BufferedImage.TYPE_INT_ARGB);

    /**
     * Projette le sprite dans la vue du joueur et masque ses colonnes derrière les murs
     * grâce au tampon de profondeur calculé par le moteur de rayons.
     */
    public void dessinerDansVue(Graphics2D g,
                                double vueX, double vueY, double vueAngle,
                                double autreX, double autreY, double autreAngle,
                                double marche, boolean tire, boolean mort,
                                double[] zBuffer, int width, int height, double fov) {
        double dx = Math.cos(vueAngle), dy = Math.sin(vueAngle);
        double sx = autreX - vueX, sy = autreY - vueY;

        double profondeur = sx * dx + sy * dy;          // distance devant la caméra
        if (profondeur < 0.15) return;                  // derrière ou trop près

        double pl = Math.tan(fov / 2);
        double droite = -sx * dy + sy * dx;             // décalage à droite
        double centreX = width / 2.0 * (1 + droite / (pl * profondeur));

        double ds = (0.35 * height / profondeur) / ECH; // zoom selon la distance
        double taille = T * ds;
        if (taille < 2) return;

        double gauche = centreX - T / 2.0 * ds;
        double pieds = height / 2.0 + height / profondeur / 2.0;  // le sol
        double haut = pieds - 360 * ds;

        // dessin du personnage dans une image transparente
        Graphics2D gi = tampon.createGraphics();
        gi.setComposite(AlphaComposite.Clear);
        gi.fillRect(0, 0, T, T);
        gi.setComposite(AlphaComposite.SrcOver);
        gi.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        dessiner(gi, autreAngle - vueAngle, marche, tire, mort, T / 2, T / 2, ECH);
        gi.dispose();

        // affichage uniquement là où aucun mur n'est devant lui
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        Shape ancien = g.getClip();
        int debut = Math.max(0, (int) Math.floor(gauche));
        int fin = Math.min(width, (int) Math.ceil(gauche + taille));
        int c = debut;
        while (c < fin) {
            if (profondeur < zBuffer[c]) {
                int d = c;
                while (c < fin && profondeur < zBuffer[c]) c++;
                g.clipRect(d, 0, c - d, height);
                g.drawImage(tampon, (int) gauche, (int) haut, (int) taille, (int) taille, null);
                g.setClip(ancien);
            } else {
                c++;
            }
        }
    }

}