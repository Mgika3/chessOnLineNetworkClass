package doom;

import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.io.IOException;
import java.util.HashSet;
import java.util.Set;
import javax.swing.AbstractAction;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import reseau.GameConnection;

/**
 * Vue Swing et boucle de jeu du duel Doom.
 * Le moteur pseudo-3D est partagé par le mode local et le mode salon ;
 * en réseau, les positions et événements de tir transitent par GameConnection.
 */
public class GamePanelDuel extends JPanel {
    private static final int[][] MAP = {
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1},
            {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1},
            {1, 0, 1, 1, 1, 0, 0, 0, 1, 1, 1, 0, 0, 0, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1},
            {1, 0, 1, 0, 1, 0, 1, 1, 1, 1, 0, 1, 0, 1, 0, 1},
            {1, 0, 1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 1, 0, 1},
            {1, 0, 1, 1, 1, 0, 1, 0, 1, 1, 1, 1, 0, 1, 0, 1},
            {1, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 1, 0, 1},
            {1, 1, 1, 0, 1, 1, 1, 0, 1, 1, 0, 1, 1, 1, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1},
            {1, 0, 1, 1, 0, 1, 1, 1, 0, 1, 1, 1, 0, 1, 0, 1},
            {1, 0, 0, 0, 0, 0, 0, 1, 0, 0, 0, 0, 0, 1, 0, 1},
            {1, 0, 1, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1, 1, 0, 1},
            {1, 0, 0, 0, 1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1},
            {1, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 1},
            {1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1}
    };
    private static final double FIELD_OF_VIEW = Math.toRadians(66);
    private static final double PLAYER_RADIUS = 0.18;
    private static final long STEP_NANOS = 1_000_000_000L / 60L;
    private static final int SHADE_LEVELS = 1024;
    private static final int VIES = 3;
    private static final double COOLDOWN = 0.45;       // secondes entre deux tirs
    private static final double RAYON_TOUCHE = 0.28;   // largeur de la cible
    private static final Font HUD_TITLE_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    private static final Font HUD_BODY_FONT = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    private static final Font HUD_MONO_FONT = new Font(Font.MONOSPACED, Font.PLAIN, 12);
    private static final Font GRAND_FONT = new Font(Font.SANS_SERIF, Font.BOLD, 52);
    private static final BasicStroke CROSSHAIR_STROKE = new BasicStroke(2f);
    private static final BasicStroke RADAR_STROKE = new BasicStroke(1f);
    private static final BasicStroke PLAYER_STROKE = new BasicStroke(2f);
    private static final Color HUD_PANEL = new Color(8, 10, 14, 190);
    private static final Color HUD_POSITION = new Color(228, 230, 233);
    private static final Color HUD_CONTROLS = new Color(220, 224, 228);
    private static final Color RADAR_PANEL = new Color(5, 7, 10, 205);
    private static final Color RADAR_LABEL = new Color(235, 239, 241);
    private static final Color MAP_FLOOR = new Color(33, 38, 43);
    private static final Color RADAR_RAYS = new Color(76, 222, 213, 95);
    private static final Color PLAYER_MARKER = new Color(255, 224, 132);
    private static final Color CROSSHAIR = new Color(255, 255, 255, 100);
    private static final Color HUD_NOEL = new Color(180, 226, 243);
    private static final Color HUD_NORMAL = new Color(239, 177, 130);
    private static final Color MAP_WALL_NOEL = new Color(99, 143, 158);
    private static final Color MAP_WALL_NORMAL = new Color(130, 77, 62);

    // --- joueurs et état des manches ---
    private final Player player;
    private final Player adversaire;
    private final SpriteJoueur spriteAdversaire;
    private final GameConnection connexion;   // null = mode test seul
    private int vie = VIES;
    private int adversaireVie = VIES;

    // --- animation, effets visuels et interpolation du personnage adverse ---
    private double[] zBuffer = new double[0];
    private double tempsAnim = 0;
    private boolean adversaireBouge = false;
    private boolean jeBouge = false;
    private double cooldown = 0;
    private double flashArme = 0;
    private double flashAdversaire = 0;
    private double flashTouche = 0;
    private double marqueur = 0;

    // --- état de synchronisation réseau ---
    private double cibleX, cibleY, cibleAngle;
    private int compteurEnvoi = 0;
    private boolean reseauOk = true;
    private long dernierMessage = System.nanoTime();

    private final Set<String> pressedKeys = new HashSet<>();
    private final Timer gameTimer;
    private final boolean modeNoel;
    private long previousFrameTime;
    private long accumulatorNanos;
    private final RayHit reusableHit = new RayHit();
    private final Line2D.Double[] radarLines = new Line2D.Double[29];
    private final Color[] wallShades;
    private final Color[] wallBrickShades;
    private final Color[] alternateWallShades;
    private final Color[] alternateBrickShades;
    private GradientPaint skyGradient;
    private GradientPaint floorGradient;
    private int gradientWidth = -1;
    private int gradientHeight = -1;

    //couleur
    private Color skyTop;
    private Color skyBottom;
    private Color floorTop;
    private Color floorBottom;
    private Color base;

    /** Construit une partie locale de test avec un mannequin. */
    public GamePanelDuel() {
        this(false, null);
    }

    /** Construit une partie locale avec le thème visuel demandé. */
    public GamePanelDuel(boolean modeNoel) {
        this(modeNoel, null);
    }

    /**
     * Initialise une partie locale si la connexion est nulle, sinon place les deux
     * joueurs selon leur rôle dans le salon et commence à recevoir les événements.
     */
    public GamePanelDuel(boolean modeNoel, GameConnection connexion) {
        this.modeNoel = modeNoel;
        this.connexion = connexion;
        if (connexion == null) {
            player = new Player(1.5, 1.5);
            player.angle = 0;
            adversaire = new Player(6.5, 1.5);
            spriteAdversaire = SpriteJoueur.homme();
        } else if (connexion.estHote()) {
            player = new Player(1.5, 1.5);
            player.angle = 0;
            adversaire = new Player(14.5, 14.5);
            adversaire.angle = Math.PI;
            spriteAdversaire = SpriteJoueur.femme();
        } else {
            player = new Player(14.5, 14.5);
            player.angle = Math.PI;
            adversaire = new Player(1.5, 1.5);
            adversaire.angle = 0;
            spriteAdversaire = SpriteJoueur.homme();
        }
        cibleX = adversaire.x;
        cibleY = adversaire.y;
        cibleAngle = adversaire.angle;
        if (connexion != null) {
            connexion.definirEcouteurCoups(msg -> SwingUtilities.invokeLater(() -> recevoir(msg)));
        }

        setBackground(Color.BLACK);
        setFocusable(true);
        setPreferredSize(new java.awt.Dimension(1100, 720));
        configureKeys();
        instanciateColor();
        Color wall = modeNoel ? new Color(139, 179, 194) : new Color(153, 89, 69);
        Color alternateWall = modeNoel ? new Color(202, 222, 222) : new Color(177, 143, 101);
        wallShades = makeShadeTable(wall);
        wallBrickShades = wallShades;
        alternateWallShades = makeShadeTable(alternateWall);
        alternateBrickShades = alternateWallShades;
        for (int i = 0; i < radarLines.length; i++) {
            radarLines[i] = new Line2D.Double();
        }
        setDoubleBuffered(true);
        previousFrameTime = System.nanoTime();
        gameTimer = new Timer(16, event -> updateGame());
        gameTimer.setCoalesce(true);
        gameTimer.start();
    }

    /** Lie les touches de déplacement et de tir aux actions Swing. */
    private void configureKeys() {
        bindKey("pressed Z", "forward-on-z", "forward", true);
        bindKey("released Z", "forward-off-z", "forward", false);
        bindKey("pressed S", "backward-on", "backward", true);
        bindKey("released S", "backward-off", "backward", false);
        bindKey("pressed Q", "strafe-left-on-q", "strafe-left", true);
        bindKey("released Q", "strafe-left-off-q", "strafe-left", false);
        bindKey("pressed D", "strafe-right-on", "strafe-right", true);
        bindKey("released D", "strafe-right-off", "strafe-right", false);
        bindKey("pressed LEFT", "turn-left-on", "turn-left", true);
        bindKey("released LEFT", "turn-left-off", "turn-left", false);
        bindKey("pressed RIGHT", "turn-right-on", "turn-right", true);
        bindKey("released RIGHT", "turn-right-off", "turn-right", false);
        bindKey("pressed SHIFT", "sprint-on", "sprint", true);
        bindKey("released SHIFT", "sprint-off", "sprint", false);
        bindKey("pressed SPACE", "shoot-on", "shoot", true);
        bindKey("released SPACE", "shoot-off", "shoot", false);
        // R : recommencer, seulement en mode test seul
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("pressed R"), "reset-player");
        getActionMap().put("reset-player", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (connexion == null) {
                    vie = VIES;
                    adversaireVie = VIES;
                }
            }
        });
    }

    /** Prépare la palette du ciel, du sol et des murs pour le thème choisi. */
    private Color instanciateColor() {
        skyTop = modeNoel ? new Color(23, 45, 70) : new Color(27, 31, 41);
        skyBottom = modeNoel ? new Color(82, 105, 125) : new Color(82, 78, 72);
        floorTop = modeNoel ? new Color(48, 65, 75) : new Color(68, 61, 55);
        floorBottom = modeNoel ? new Color(13, 23, 31) : new Color(19, 19, 22);
        base = modeNoel
                ? (new Color(139, 179, 194))
                : (new Color(153, 89, 69));
        return base;
    }

    /** Ajoute ou retire une commande de l'ensemble des touches actuellement actives. */
    private void bindKey(String stroke, String actionName, String key, boolean pressed) {
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(stroke), actionName);
        getActionMap().put(actionName, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent event) {
                if (pressed) {
                    pressedKeys.add(key);
                } else {
                    pressedKeys.remove(key);
                }
            }
        });
    }

    // ------------------------------------------------------------------
    // RESEAU
    // ------------------------------------------------------------------
    /** Envoie un événement de jeu si cette fenêtre est raccordée à une partie réseau. */
    private void envoyer(String message) {
        if (connexion == null) return;
        try {
            connexion.envoyerCoup(message);
        } catch (IOException exception) {
            reseauOk = false;
        }
    }

    /** Applique sur le thread Swing un événement reçu du canal de partie. */
    private void recevoir(String message) {
        dernierMessage = System.nanoTime();
        String[] p = message.split(";");
        try {
            switch (p[0]) {
                case "POS":
                    cibleX = Double.parseDouble(p[1]);
                    cibleY = Double.parseDouble(p[2]);
                    cibleAngle = Double.parseDouble(p[3]);
                    adversaireBouge = "1".equals(p[4]);
                    break;
                case "TIR":
                    flashAdversaire = 0.15;
                    break;
                case "TOUCHE":
                    if (vie > 0) {
                        vie--;
                        flashTouche = 0.35;
                    }
                    break;
                default:
                    break;
            }
        } catch (RuntimeException exception) {
            // message mal forme : on l'ignore
        }
    }

    /** Ramène un angle en radians dans un tour complet. */
    private static double normaliser(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    // La minuterie Swing découpe les images en pas fixes pour stabiliser les déplacements.
    private void updateGame() {
        long now = System.nanoTime();
        long elapsed = Math.min(now - previousFrameTime, 50_000_000L);
        previousFrameTime = now;
        accumulatorNanos += elapsed;
        boolean updated = false;
        while (accumulatorNanos >= STEP_NANOS) {
            stepGame(STEP_NANOS / 1_000_000_000.0);
            accumulatorNanos -= STEP_NANOS;
            updated = true;
        }
        if (updated) {
            repaint();
        }
    }

    /** Met à jour les déplacements, effets, tirs et synchronisation pour un pas de temps. */
    private void stepGame(double delta) {
        boolean enJeu = vie > 0 && adversaireVie > 0;

        double forward = (pressedKeys.contains("forward") ? 1 : 0)
                - (pressedKeys.contains("backward") ? 1 : 0);
        double strafe = (pressedKeys.contains("strafe-right") ? 1 : 0)
                - (pressedKeys.contains("strafe-left") ? 1 : 0);
        if (enJeu) {
            double turn = (pressedKeys.contains("turn-right") ? 1 : 0)
                    - (pressedKeys.contains("turn-left") ? 1 : 0);
            player.rotate(turn * 2.2 * delta);

            double movementLength = Math.hypot(forward, strafe);
            if (movementLength > 1) {
                forward /= movementLength;
                strafe /= movementLength;
            }
            double speed = 3.0 * (pressedKeys.contains("sprint") ? 1.65 : 1.0);
            player.move(forward * speed * delta, strafe * speed * delta, this::isWalkable);
        }
        jeBouge = enJeu && (forward != 0 || strafe != 0);

        // timers des effets
        cooldown = Math.max(0, cooldown - delta);
        flashArme = Math.max(0, flashArme - delta);
        flashAdversaire = Math.max(0, flashAdversaire - delta);
        flashTouche = Math.max(0, flashTouche - delta);
        marqueur = Math.max(0, marqueur - delta);

        if (enJeu && pressedKeys.contains("shoot") && cooldown <= 0) {
            tirer();
        }

        if (connexion != null) {
            // envoi de ma position 20 fois par seconde
            compteurEnvoi++;
            if (compteurEnvoi >= 3) {
                compteurEnvoi = 0;
                envoyer("POS;" + player.x + ";" + player.y + ";" + player.angle
                        + ";" + (jeBouge ? "1" : "0"));
            }
            // l'adversaire glisse en douceur vers sa derniere position recue
            adversaire.x += (cibleX - adversaire.x) * 0.35;
            adversaire.y += (cibleY - adversaire.y) * 0.35;
            adversaire.angle = normaliser(adversaire.angle
                    + normaliser(cibleAngle - adversaire.angle) * 0.35);
        } else {
            // mode test : le mannequin tourne sur place
            adversaire.rotate(delta * 0.8);
            adversaireBouge = true;
        }
        if (adversaireBouge && adversaireVie > 0) {
            tempsAnim += delta * 6;
        }
    }

    /** Tire devant le joueur et signale une touche seulement si aucun mur ne bloque le tir. */
    private void tirer() {
        cooldown = COOLDOWN;
        flashArme = 0.12;
        envoyer("TIR");
        if (adversaireVie <= 0) return;

        double dx = Math.cos(player.angle);
        double dy = Math.sin(player.angle);
        RayHit mur = castRay(dx, dy);
        double distanceMur = (mur == null) ? Double.MAX_VALUE : mur.distance;

        double vx = adversaire.x - player.x;
        double vy = adversaire.y - player.y;
        double devant = vx * dx + vy * dy;               // distance le long du tir
        double lateral = Math.abs(vx * dy - vy * dx);    // ecart par rapport a la ligne de tir

        if (devant > 0.1 && devant < distanceMur && lateral < RAYON_TOUCHE) {
            adversaireVie--;
            marqueur = 0.2;
            envoyer("TOUCHE");
        }
    }

    /** Vérifie les quatre coins de la hitbox pour éviter les traversées de murs. */
    private boolean isWalkable(double x, double y) {
        int left = (int) Math.floor(x - PLAYER_RADIUS);
        int right = (int) Math.floor(x + PLAYER_RADIUS);
        int top = (int) Math.floor(y - PLAYER_RADIUS);
        int bottom = (int) Math.floor(y + PLAYER_RADIUS);
        return isFloor(left, top) && isFloor(right, top)
                && isFloor(left, bottom) && isFloor(right, bottom);
    }

    /** Indique si une case de la carte est un sol accessible. */
    private boolean isFloor(int x, int y) {
        return y >= 0 && y < MAP.length && x >= 0 && x < MAP[0].length && MAP[y][x] == 0;
    }


    // Le rendu est découpé en monde, arme, interface, radar et effets d'écran.
    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        drawWorld(g);
        if (vie > 0) {
            drawArme(g);
        }
        drawHud(g);
        drawMiniMap(g);
        drawEffets(g);
        g.dispose();
    }

    /** Projette les murs par lancer de rayons, puis dessine l'adversaire et le viseur. */
    private void drawWorld(Graphics2D g) {
        int width = getWidth();
        int height = getHeight();
        int horizon = height / 2;
        if (width != gradientWidth || height != gradientHeight) {
            int safeHorizon = Math.max(1, horizon);
            int safeHeight = Math.max(safeHorizon + 1, height);
            skyGradient = new GradientPaint(0, 0, skyTop, 0, safeHorizon, skyBottom);
            floorGradient = new GradientPaint(0, safeHorizon, floorTop, 0, safeHeight, floorBottom);
            gradientWidth = width;
            gradientHeight = height;
        }
        g.setPaint(skyGradient);
        g.fillRect(0, 0, width, horizon);
        g.setPaint(floorGradient);
        g.fillRect(0, horizon, width, height - horizon);

        double planeLength = Math.tan(FIELD_OF_VIEW / 2);
        double directionX = Math.cos(player.angle);
        double directionY = Math.sin(player.angle);
        double planeX = -directionY * planeLength;
        double planeY = directionX * planeLength;
        if (zBuffer.length != width) zBuffer = new double[width];
        for (int x = 0; x < width; x++) {
            double cameraX = 2.0 * x / width - 1.0;
            double rayX = directionX + planeX * cameraX;
            double rayY = directionY + planeY * cameraX;
            RayHit hit = castRay(rayX, rayY);
            zBuffer[x] = (hit == null) ? Double.MAX_VALUE : hit.distance;
            if (hit == null) {
                continue;
            }

            int wallHeight = (int) (height / Math.max(hit.distance, 0.001));
            int top = Math.max(0, horizon - wallHeight / 2);
            int bottom = Math.min(height, horizon + wallHeight / 2);
            double textureU = hit.side == 0
                    ? player.y + hit.distance * rayY
                    : player.x + hit.distance * rayX;
            textureU -= Math.floor(textureU);
            float brightness = (float) Math.max(0.20, 1.0 - hit.distance / 13.0);
            if (hit.side == 1) {
                brightness *= 0.72f;
            }
            if (textureU < 0.035 || textureU > 0.965) {
                brightness *= 0.68f;
            }
            if ((int) (textureU * 8) == 0) {
                brightness *= 0.82f;
            }

            boolean standardWall = hit.tile == 1;
            g.setColor(shade(standardWall ? wallShades : alternateWallShades, brightness));
            g.drawLine(x, top, x, bottom);
            if (wallHeight > 18) {
                int brickLine = top + Math.max(3, wallHeight / 4);
                if (brickLine < bottom) {
                    g.setColor(shade(standardWall ? wallBrickShades : alternateBrickShades,
                            brightness * 0.76f));
                    g.drawLine(x, brickLine, x, Math.min(bottom, brickLine + 1));
                }
            }
        }

        // l'adversaire (homme ou femme), cache par les murs grace au zBuffer
        spriteAdversaire.dessinerDansVue(g, player.x, player.y, player.angle,
                adversaire.x, adversaire.y, adversaire.angle,
                adversaireBouge ? tempsAnim : 0, flashAdversaire > 0, adversaireVie <= 0,
                zBuffer, width, height, FIELD_OF_VIEW);

        g.setColor(CROSSHAIR);
        g.setStroke(CROSSHAIR_STROKE);
        int centerX = width / 2;
        g.drawLine(centerX - 7, horizon, centerX - 2, horizon);
        g.drawLine(centerX + 2, horizon, centerX + 7, horizon);
        g.drawLine(centerX, horizon - 7, centerX, horizon - 2);
        g.drawLine(centerX, horizon + 2, centerX, horizon + 7);

        // marqueur rouge quand on touche l'adversaire
        if (marqueur > 0) {
            g.setColor(new Color(255, 60, 60));
            g.drawLine(centerX - 12, horizon - 12, centerX - 5, horizon - 5);
            g.drawLine(centerX + 12, horizon - 12, centerX + 5, horizon - 5);
            g.drawLine(centerX - 12, horizon + 12, centerX - 5, horizon + 5);
            g.drawLine(centerX + 12, horizon + 12, centerX + 5, horizon + 5);
        }
    }

    /** Dessine l'arme en vue subjective et son flash de tir temporaire. */
    private void drawArme(Graphics2D g) {
        int w = getWidth();
        int h = getHeight();
        int recul = flashArme > 0 ? 14 : 0;
        int cx = w / 2 + 70;
        int bas = h + 10 + recul;

        // crosse
        g.setColor(new Color(70, 52, 40));
        g.fillRoundRect(cx - 26, bas - 130, 52, 130, 14, 14);
        // canon / glissiere
        g.setColor(new Color(58, 61, 68));
        g.fillRoundRect(cx - 24, bas - 235, 48, 130, 10, 10);
        g.setColor(new Color(95, 99, 108));
        g.fillRect(cx - 18, bas - 232, 6, 120);
        g.setColor(new Color(25, 26, 30));
        g.fillRect(cx - 6, bas - 238, 12, 8);   // bouche du canon

        if (flashArme > 0) {
            g.setColor(new Color(255, 210, 70, 220));
            g.fill(new Ellipse2D.Double(cx - 30, bas - 285, 60, 60));
            g.setColor(new Color(255, 255, 255, 230));
            g.fill(new Ellipse2D.Double(cx - 14, bas - 270, 28, 28));
        }
    }

    /** Parcourt la grille le long d'un rayon et réutilise le résultat pour limiter les allocations. */
    private RayHit castRay(double rayX, double rayY) {
        int mapX = (int) player.x;
        int mapY = (int) player.y;
        double deltaX = rayX == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / rayX);
        double deltaY = rayY == 0 ? Double.POSITIVE_INFINITY : Math.abs(1.0 / rayY);
        int stepX = rayX < 0 ? -1 : 1;
        int stepY = rayY < 0 ? -1 : 1;
        double sideX = rayX < 0
                ? (player.x - mapX) * deltaX : (mapX + 1.0 - player.x) * deltaX;
        double sideY = rayY < 0
                ? (player.y - mapY) * deltaY : (mapY + 1.0 - player.y) * deltaY;
        int side = 0;

        for (int steps = 0; steps < 64; steps++) {
            if (sideX < sideY) {
                sideX += deltaX;
                mapX += stepX;
                side = 0;
            } else {
                sideY += deltaY;
                mapY += stepY;
                side = 1;
            }
            if (mapY < 0 || mapY >= MAP.length || mapX < 0 || mapX >= MAP[0].length) {
                return null;
            }
            if (MAP[mapY][mapX] != 0) {
                double distance = side == 0
                        ? sideX - deltaX : sideY - deltaY;
                reusableHit.set(Math.max(distance, 0.001), side, MAP[mapY][mapX]);
                return reusableHit;
            }
        }
        return null;
    }

    /** Affiche les points de vie sous forme de cœurs pleins ou vides. */
    private void barreVie(Graphics2D g, int x, int y, int points) {
        for (int i = 0; i < VIES; i++) {
            g.setColor(i < points ? new Color(220, 40, 60) : new Color(70, 70, 75));
            g.fill(coeur(x + i * 22, y, 16));
        }
    }

    /** Construit la forme d'un cœur de taille t à partir du point (x, y). */
    private static Shape coeur(double x, double y, double t) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + t / 2, y + t);
        p.curveTo(x - t * 0.3, y + t * 0.45, x + t * 0.15, y - t * 0.2, x + t / 2, y + t * 0.3);
        p.curveTo(x + t * 0.85, y - t * 0.2, x + t * 1.3, y + t * 0.45, x + t / 2, y + t);
        p.closePath();
        return p;
    }

    /** Affiche les points de vie, la position et les commandes utiles. */
    private void drawHud(Graphics2D g) {
        g.setColor(HUD_PANEL);
        g.fillRoundRect(18, 18, 255, 78, 14, 14);
        g.setColor(modeNoel ? HUD_NOEL : HUD_NORMAL);
        g.setFont(HUD_TITLE_FONT);
        g.setColor(HUD_POSITION);
        g.setFont(HUD_MONO_FONT);
        g.drawString("VOUS", 33, 40);
        barreVie(g, 125, 27, vie);
        g.drawString("ADVERSAIRE", 33, 60);
        barreVie(g, 125, 47, adversaireVie);
        g.drawString("POSITION  " + (int) (player.x * 10) + " / " + (int) (player.y * 10), 33, 84);

        String controls = "ZQSD : bouger    <- -> : regarder    ESPACE : tirer    SHIFT : courir"
                + (connexion == null ? "    R : recommencer" : "");
        g.setFont(HUD_BODY_FONT);
        FontMetrics metrics = g.getFontMetrics();
        int boxWidth = Math.min(getWidth() - 32, metrics.stringWidth(controls) + 24);
        int boxX = Math.max(16, (getWidth() - boxWidth) / 2);
        int boxY = getHeight() - 42;
        g.setColor(HUD_PANEL);
        g.fillRoundRect(boxX, boxY, boxWidth, 26, 10, 10);
        g.setColor(HUD_CONTROLS);
        g.drawString(controls, boxX + 12, boxY + 17);
    }

    // flash rouge quand on est touche, ecran de fin, avertissements reseau
    /** Affiche les dégâts, l'écran de fin et l'état de la connexion réseau. */
    private void drawEffets(Graphics2D g) {
        int w = getWidth();
        int h = getHeight();
        if (flashTouche > 0) {
            int alpha = (int) Math.min(150, flashTouche / 0.35 * 150);
            g.setColor(new Color(255, 0, 0, alpha));
            g.fillRect(0, 0, w, h);
        }

        boolean mort = vie <= 0;
        boolean gagne = adversaireVie <= 0;
        if (mort || gagne) {
            g.setColor(new Color(0, 0, 0, 140));
            g.fillRect(0, 0, w, h);
            String titre = (mort && gagne) ? "EGALITE" : gagne ? "VOUS AVEZ GAGNE !" : "VOUS ETES MORT";
            g.setFont(GRAND_FONT);
            g.setColor(gagne && !mort ? new Color(120, 230, 150) : new Color(235, 80, 80));
            FontMetrics m = g.getFontMetrics();
            g.drawString(titre, (w - m.stringWidth(titre)) / 2, h / 2);
            if (connexion == null) {
                g.setFont(HUD_BODY_FONT);
                g.setColor(Color.WHITE);
                String info = "Appuyez sur R pour recommencer";
                g.drawString(info, (w - g.getFontMetrics().stringWidth(info)) / 2, h / 2 + 34);
            }
        } else if (connexion != null) {
            boolean silence = System.nanoTime() - dernierMessage > 5_000_000_000L;
            if (!reseauOk || silence) {
                g.setFont(HUD_BODY_FONT);
                String info = !reseauOk ? "Connexion perdue" : "Adversaire injoignable...";
                int largeur = g.getFontMetrics().stringWidth(info) + 24;
                g.setColor(new Color(120, 20, 20, 210));
                g.fillRoundRect((w - largeur) / 2, 20, largeur, 28, 10, 10);
                g.setColor(Color.WHITE);
                g.drawString(info, (w - largeur) / 2 + 12, 39);
            }
        }
    }

    /** Dessine la carte radar, les murs, le joueur et les rayons de vision. */
    private void drawMiniMap(Graphics2D g) {
        int cell = Math.max(7, Math.min(12, Math.min((getWidth() - 48) / MAP[0].length,
                (getHeight() - 160) / MAP.length)));
        int mapWidth = MAP[0].length * cell;
        int mapHeight = MAP.length * cell;
        int originX = getWidth() - mapWidth - 22;
        int originY = getHeight() - mapHeight - 80;

        g.setColor(RADAR_PANEL);
        g.fillRoundRect(originX - 9, originY - 30, mapWidth + 18, mapHeight + 40, 12, 12);
        g.setColor(RADAR_LABEL);
        g.setFont(HUD_BODY_FONT);
        g.drawString("RADAR  //  RAYONS", originX, originY - 12);

        for (int y = 0; y < MAP.length; y++) {
            for (int x = 0; x < MAP[y].length; x++) {
                if (MAP[y][x] == 0) {
                    g.setColor(MAP_FLOOR);
                } else {
                    g.setColor(modeNoel ? MAP_WALL_NOEL : MAP_WALL_NORMAL);
                }
                g.fillRect(originX + x * cell, originY + y * cell, cell - 1, cell - 1);
            }
        }

        g.setColor(RADAR_RAYS);
        g.setStroke(RADAR_STROKE);
        for (int i = 0; i <= 28; i++) {
            double angle = player.angle - FIELD_OF_VIEW / 2 + FIELD_OF_VIEW * i / 28.0;
            RayHit hit = castRay(Math.cos(angle), Math.sin(angle));
            if (hit != null) {
                double endX = player.x + Math.cos(angle) * hit.distance;
                double endY = player.y + Math.sin(angle) * hit.distance;
                radarLines[i].setLine(originX + player.x * cell, originY + player.y * cell,
                        originX + endX * cell, originY + endY * cell);
                g.draw(radarLines[i]);
            }
        }

        int playerX = originX + (int) (player.x * cell);
        int playerY = originY + (int) (player.y * cell);
        g.setColor(PLAYER_MARKER);
        g.fillOval(playerX - 4, playerY - 4, 8, 8);
        g.setStroke(PLAYER_STROKE);
        g.drawLine(playerX, playerY, playerX + (int) (Math.cos(player.angle) * cell * 0.75),
                playerY + (int) (Math.sin(player.angle) * cell * 0.75));

        // point rouge = l'adversaire
        g.setColor(new Color(255, 80, 80));
        g.fillOval(originX + (int) (adversaire.x * cell) - 4,
                originY + (int) (adversaire.y * cell) - 4, 8, 8);
    }

    /** Pré-calcule les niveaux d'ombre pour éviter de créer une couleur à chaque colonne. */
    private static Color[] makeShadeTable(Color source) {
        Color[] shades = new Color[SHADE_LEVELS + 1];
        for (int i = 0; i <= SHADE_LEVELS; i++) {
            float factor = i / (float) SHADE_LEVELS;
            shades[i] = new Color((int) (source.getRed() * factor),
                    (int) (source.getGreen() * factor), (int) (source.getBlue() * factor));
        }
        return shades;
    }

    /** Sélectionne une nuance précalculée en bornant le facteur de luminosité. */
    private static Color shade(Color[] shades, float factor) {
        int index = Math.max(0, Math.min(SHADE_LEVELS, (int) (factor * SHADE_LEVELS)));
        return shades[index];
    }

    /** Arrête la minuterie lorsque la fenêtre de partie est fermée. */
    public void stopGame() {
        gameTimer.stop();
    }

    /** Résultat temporaire d'un lancer de rayon dans la carte en grille. */
    /** Résultat temporaire d'un lancer de rayon dans la carte en grille. */
    private static final class RayHit {
        private double distance;
        private int side;
        private int tile;

        private void set(double distance, int side, int tile) {
            this.distance = distance;
            this.side = side;
            this.tile = tile;
        }
    }
}