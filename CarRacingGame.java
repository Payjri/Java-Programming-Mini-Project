import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Random;
import javax.swing.*;

/**
 * Simple Car Racing Game
 * Mini Project - Java
 *
 * Controls:
 *   LEFT  Arrow  - Move car left
 *   RIGHT Arrow  - Move car right
 *   ENTER        - Start / Restart game
 */
public class CarRacingGame extends JPanel implements ActionListener, KeyListener {

    // ── Window & Road ─────────────────────────────────────────────
    static final int WIDTH        = 400;
    static final int HEIGHT       = 600;
    static final int ROAD_LEFT    = 80;
    static final int ROAD_RIGHT   = 320;
    static final int ROAD_WIDTH   = ROAD_RIGHT - ROAD_LEFT;   // 240 px

    // ── Player car ────────────────────────────────────────────────
    static final int CAR_W  = 40;
    static final int CAR_H  = 70;
    int playerX;
    int playerY = HEIGHT - 120;

    // ── Enemy cars ────────────────────────────────────────────────
    static final int ENEMY_W = 40;
    static final int ENEMY_H = 70;
    ArrayList<int[]> enemies = new ArrayList<>();   // each: {x, y}

    // ── Road dashes ───────────────────────────────────────────────
    ArrayList<Integer> dashY = new ArrayList<>();
    static final int DASH_H = 40;
    static final int DASH_GAP = 60;

    // ── Game state ────────────────────────────────────────────────
    Timer timer;
    int score     = 0;
    int speed     = 5;           // pixels per tick
    int tickCount = 0;
    boolean gameOver  = false;
    boolean started   = false;
    boolean leftKey   = false;
    boolean rightKey  = false;

    Random rnd = new Random();

    // ── Colors ────────────────────────────────────────────────────
    Color roadColor    = new Color(50,  50,  50);
    Color grassColor   = new Color(34, 139,  34);
    Color dashColor    = Color.WHITE;
    Color playerColor  = new Color(30, 144, 255);   // dodger blue
    Color enemyColor   = new Color(220,  50,  50);   // red
    Color scoreColor   = Color.WHITE;

    // ══════════════════════════════════════════════════════════════
    public CarRacingGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(grassColor);
        setFocusable(true);
        addKeyListener(this);

        // Initialise road dashes
        for (int y = 0; y < HEIGHT; y += DASH_H + DASH_GAP) {
            dashY.add(y);
        }

        // Timer fires every 16 ms ≈ 60 fps
        timer = new Timer(16, this);
        resetGame();
    }

    // ── Reset ─────────────────────────────────────────────────────
    void resetGame() {
        playerX   = WIDTH / 2 - CAR_W / 2;
        score     = 0;
        speed     = 5;
        tickCount = 0;
        gameOver  = false;
        enemies.clear();
        // Spawn one enemy to start
        spawnEnemy();
    }

    // ── Spawn enemy in a random lane ──────────────────────────────
    void spawnEnemy() {
        // Three lanes
        int[] laneX = {
            ROAD_LEFT + 10,
            ROAD_LEFT + ROAD_WIDTH / 2 - ENEMY_W / 2,
            ROAD_RIGHT - ENEMY_W - 10
        };
        int lane = rnd.nextInt(3);
        enemies.add(new int[]{ laneX[lane], -ENEMY_H });
    }

    // ── Game loop ─────────────────────────────────────────────────
    @Override
    public void actionPerformed(ActionEvent e) {
        if (!started || gameOver) return;

        tickCount++;

        // Move player
        if (leftKey  && playerX > ROAD_LEFT + 5)         playerX -= 5;
        if (rightKey && playerX < ROAD_RIGHT - CAR_W - 5) playerX += 5;

        // Move & recycle dashes
        for (int i = 0; i < dashY.size(); i++) {
            dashY.set(i, dashY.get(i) + speed);
            if (dashY.get(i) > HEIGHT) dashY.set(i, -(DASH_H + DASH_GAP));
        }

        // Move enemies
        for (int[] en : enemies) {
            en[1] += speed;
        }

        // Remove off-screen enemies, add score
        enemies.removeIf(en -> {
            if (en[1] > HEIGHT) { score += 10; return true; }
            return false;
        });

        // Spawn new enemy every ~60 ticks (≈ 1 s)
        if (tickCount % 60 == 0) spawnEnemy();

        // Gradually increase speed every 300 ticks
        if (tickCount % 300 == 0 && speed < 18) speed++;

        // Collision detection
        Rectangle playerRect = new Rectangle(playerX + 4, playerY + 4, CAR_W - 8, CAR_H - 8);
        for (int[] en : enemies) {
            Rectangle enemyRect = new Rectangle(en[0] + 4, en[1] + 4, ENEMY_W - 8, ENEMY_H - 8);
            if (playerRect.intersects(enemyRect)) {
                gameOver = true;
                timer.stop();
                break;
            }
        }

        repaint();
    }

    // ── Paint ─────────────────────────────────────────────────────
    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Grass (background already set)
        g2.setColor(grassColor);
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        // Road
        g2.setColor(roadColor);
        g2.fillRect(ROAD_LEFT, 0, ROAD_WIDTH, HEIGHT);

        // Road edge lines
        g2.setColor(Color.YELLOW);
        g2.setStroke(new BasicStroke(4));
        g2.drawLine(ROAD_LEFT,  0, ROAD_LEFT,  HEIGHT);
        g2.drawLine(ROAD_RIGHT, 0, ROAD_RIGHT, HEIGHT);

        // Centre dashes
        g2.setColor(dashColor);
        g2.setStroke(new BasicStroke(3, BasicStroke.CAP_BUTT,
                BasicStroke.JOIN_BEVEL, 0, new float[]{DASH_H}, 0));
        int centreX = (ROAD_LEFT + ROAD_RIGHT) / 2;
        for (int y : dashY) {
            g2.fillRect(centreX - 2, y, 4, DASH_H);
        }

        // Enemy cars
        for (int[] en : enemies) {
            drawCar(g2, en[0], en[1], enemyColor);
        }

        // Player car
        drawCar(g2, playerX, playerY, playerColor);

        // HUD
        g2.setColor(scoreColor);
        g2.setFont(new Font("Consolas", Font.BOLD, 18));
        g2.drawString("Score: " + score, ROAD_LEFT + 8, 30);
        g2.drawString("Speed: " + speed,  ROAD_LEFT + 8, 52);

        // Overlays
        if (!started) drawOverlay(g2, "CAR RACING",
                new String[]{"Use  ← →  to steer", "Avoid red cars!", "Press ENTER to Start"});
        else if (gameOver) drawOverlay(g2, "GAME OVER",
                new String[]{"Score: " + score, "Press ENTER to Restart"});
    }

    // ── Draw a simple top-down car ─────────────────────────────────
    void drawCar(Graphics2D g, int x, int y, Color body) {
        // Body
        g.setColor(body);
        g.fillRoundRect(x, y + 10, CAR_W, CAR_H - 20, 8, 8);

        // Cabin / roof
        g.setColor(body.darker());
        g.fillRoundRect(x + 6, y + 18, CAR_W - 12, CAR_H - 36, 6, 6);

        // Windshield
        g.setColor(new Color(173, 216, 230, 200));
        g.fillRoundRect(x + 7, y + 16, CAR_W - 14, 14, 4, 4);

        // Rear window
        g.fillRoundRect(x + 7, y + CAR_H - 32, CAR_W - 14, 10, 4, 4);

        // Wheels (4 corners)
        g.setColor(Color.BLACK);
        g.fillRoundRect(x - 5,        y + 8,            10, 16, 4, 4);
        g.fillRoundRect(x + CAR_W - 5, y + 8,           10, 16, 4, 4);
        g.fillRoundRect(x - 5,        y + CAR_H - 24,   10, 16, 4, 4);
        g.fillRoundRect(x + CAR_W - 5, y + CAR_H - 24,  10, 16, 4, 4);

        // Headlights
        g.setColor(Color.YELLOW);
        g.fillOval(x + 5,        y + 10, 8, 6);
        g.fillOval(x + CAR_W - 13, y + 10, 8, 6);
    }

    // ── Semi-transparent overlay ───────────────────────────────────
    void drawOverlay(Graphics2D g, String title, String[] lines) {
        g.setColor(new Color(0, 0, 0, 160));
        g.fillRoundRect(ROAD_LEFT + 10, HEIGHT / 2 - 100, ROAD_WIDTH - 20, 200, 20, 20);

        g.setColor(Color.YELLOW);
        g.setFont(new Font("Consolas", Font.BOLD, 26));
        FontMetrics fm = g.getFontMetrics();
        int tx = ROAD_LEFT + (ROAD_WIDTH - fm.stringWidth(title)) / 2;
        g.drawString(title, tx, HEIGHT / 2 - 50);

        g.setColor(Color.WHITE);
        g.setFont(new Font("Consolas", Font.PLAIN, 14));
        fm = g.getFontMetrics();
        for (int i = 0; i < lines.length; i++) {
            int lx = ROAD_LEFT + (ROAD_WIDTH - fm.stringWidth(lines[i])) / 2;
            g.drawString(lines[i], lx, HEIGHT / 2 - 15 + i * 22);
        }
    }

    // ── Key events ────────────────────────────────────────────────
    @Override public void keyPressed(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_LEFT)  leftKey  = true;
        if (k == KeyEvent.VK_RIGHT) rightKey = true;
        if (k == KeyEvent.VK_ENTER) {
            if (!started) { started = true; timer.start(); }
            else if (gameOver) { resetGame(); started = true; timer.start(); }
        }
    }
    @Override public void keyReleased(KeyEvent e) {
        int k = e.getKeyCode();
        if (k == KeyEvent.VK_LEFT)  leftKey  = false;
        if (k == KeyEvent.VK_RIGHT) rightKey = false;
    }
    @Override public void keyTyped(KeyEvent e) {}

    // ── Main ──────────────────────────────────────────────────────
    public static void main(String[] args) {
        JFrame frame = new JFrame("Pema Racing Game");
        CarRacingGame game = new CarRacingGame();
        frame.add(game);
        frame.pack();
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setLocationRelativeTo(null);
        frame.setResizable(false);
        frame.setVisible(true);
        game.requestFocusInWindow();
    }
}