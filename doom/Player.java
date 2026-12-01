package doom;

import java.util.function.BiPredicate;

/**
 * Position et orientation continues d'un joueur sur la carte de Doom.
 * Les déplacements sont exprimés relativement à son angle et testés contre les murs.
 */
public class Player {
    public double x;
    public double y;
    public double angle = -Math.PI / 2;
    private final double startX;
    private final double startY;

    public Player(double x, double y) {
        this.x = x;
        this.y = y;
        startX = x;
        startY = y;
    }

    /** Fait tourner le joueur et conserve son angle dans l'intervalle [-pi, pi]. */
    public void rotate(double amount) {
        angle += amount;
        if (angle > Math.PI) {
            angle -= Math.PI * 2;
        } else if (angle < -Math.PI) {
            angle += Math.PI * 2;
        }
    }

    /**
     * Déplace le joueur en avant/arrière et latéralement.
     * Chaque axe est vérifié séparément afin de permettre de longer un mur.
     */
    public void move(double forward, double strafe, BiPredicate<Double, Double> canOccupy) {
        double movementX = Math.cos(angle) * forward - Math.sin(angle) * strafe;
        double movementY = Math.sin(angle) * forward + Math.cos(angle) * strafe;

        double nextX = x + movementX;
        double nextY = y + movementY;
        if (canOccupy.test(nextX, y)) {
            x = nextX;
        }
        if (canOccupy.test(x, nextY)) {
            y = nextY;
        }
    }

    /** Replace le joueur à son point de départ avec son orientation initiale. */
    public void reset() {
        x = startX;
        y = startY;
        angle = -Math.PI / 2;
    }
}
