import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CopyOnWriteArrayList;

public class MultithreadedPlaneGame extends JPanel implements KeyListener {
    // Window dimensions
    private static final int WIDTH = 800;
    private static final int HEIGHT = 600;

    // Player variables
    private int playerX = 50;
    private int playerY = 300;
    private final int playerWidth = 50;
    private final int playerHeight = 30;

    // Game state
    private int score = 0;
    private boolean gameOver = false;
    private boolean running = true;

    // Speeds
    private int enemySpeed = 3;
    private final int bulletSpeed = 7;

    // Thread-safe lists for bullets and enemies
    // We use CopyOnWriteArrayList because multiple threads will be reading and modifying these lists.
    private List<Rectangle> bullets = new CopyOnWriteArrayList<>();
    private List<Rectangle> enemies = new CopyOnWriteArrayList<>();

    private Random random = new Random();

    // Threads
    private Thread enemyThread;
    private Thread bulletThread;
    private Thread repaintThread;

    public MultithreadedPlaneGame() {
        this.setFocusable(true);
        this.addKeyListener(this);
        this.setPreferredSize(new Dimension(WIDTH, HEIGHT));
        this.setBackground(Color.BLACK);

        spawnEnemy();
        spawnEnemy();
        spawnEnemy();

        startThreads();
    }

    /**
     * MULTITHREADING EXPLANATION:
     * Here we start 3 separate threads to handle different game tasks simultaneously:
     * 1. enemyThread: Responsible for moving enemies and checking collisions.
     * 2. bulletThread: Responsible for moving bullets across the screen.
     * 3. repaintThread: Responsible for constantly refreshing the UI (calling repaint).
     */
    private void startThreads() {
        running = true;

        // Thread 1: Move enemies
        enemyThread = new Thread(() -> {
            while (running) {
                if (!gameOver) {
                    moveEnemies();
                    checkCollisions();
                }
                try {
                    // Sleep to control enemy movement speed update rate
                    Thread.sleep(20);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        // Thread 2: Move bullets
        bulletThread = new Thread(() -> {
            while (running) {
                if (!gameOver) {
                    moveBullets();
                }
                try {
                    // Sleep to control bullet movement speed update rate
                    Thread.sleep(15);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        // Thread 3: Repaint screen
        repaintThread = new Thread(() -> {
            while (running) {
                repaint();
                try {
                    // Target ~60 FPS update rate for screen rendering
                    Thread.sleep(16);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        });

        enemyThread.start();
        bulletThread.start();
        repaintThread.start();
    }

    private void spawnEnemy() {
        int enemyWidth = 40;
        int enemyHeight = 30;
        int yPos = random.nextInt(HEIGHT - enemyHeight);
        enemies.add(new Rectangle(WIDTH, yPos, enemyWidth, enemyHeight));
    }

    private void moveEnemies() {
        for (Rectangle enemy : enemies) {
            enemy.x -= enemySpeed;
            // If enemy goes off-screen, remove and spawn a new one
            if (enemy.x + enemy.width < 0) {
                enemies.remove(enemy);
                spawnEnemy();
            }
        }
    }

    private void moveBullets() {
        for (Rectangle bullet : bullets) {
            bullet.x += bulletSpeed;
            // Remove bullet if it goes off-screen
            if (bullet.x > WIDTH) {
                bullets.remove(bullet);
            }
        }
    }

    private void checkCollisions() {
        Rectangle playerRect = new Rectangle(playerX, playerY, playerWidth, playerHeight);

        for (Rectangle enemy : enemies) {
            // 1. Crash detection (Player vs Enemy)
            if (playerRect.intersects(enemy)) {
                gameOver = true;
            }

            // 2. Bullet hitting Enemy
            for (Rectangle bullet : bullets) {
                if (bullet.intersects(enemy)) {
                    bullets.remove(bullet);
                    enemies.remove(enemy);
                    score += 10;
                    spawnEnemy();

                    // Automatically increase speed at certain score points
                    if (score > 0 && score % 50 == 0) {
                        enemySpeed += 1;
                    }
                }
            }
        }
    }

    private void restartGame() {
        score = 0;
        enemySpeed = 3;
        playerX = 50;
        playerY = 300;
        bullets.clear();
        enemies.clear();

        spawnEnemy();
        spawnEnemy();
        spawnEnemy();

        gameOver = false;
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        // Draw sky/background
        g.setColor(new Color(135, 206, 235));
        g.fillRect(0, 0, WIDTH, HEIGHT);

        if (gameOver) {
            g.setColor(Color.RED);
            g.setFont(new Font("Arial", Font.BOLD, 40));
            g.drawString("GAME OVER", WIDTH / 2 - 120, HEIGHT / 2);
            g.setFont(new Font("Arial", Font.PLAIN, 20));
            g.drawString("Score: " + score, WIDTH / 2 - 40, HEIGHT / 2 + 40);
            g.drawString("Press 'R' to Restart", WIDTH / 2 - 90, HEIGHT / 2 + 80);
            return;
        }

        // Draw Player (Aeroplane design with polygons)
        g.setColor(new Color(200, 200, 200)); // Silver body
        g.fillRoundRect(playerX, playerY + 10, playerWidth, 15, 10, 10);

        g.setColor(Color.RED); // Cockpit
        g.fillArc(playerX + 30, playerY + 5, 20, 15, 0, 180);

        g.setColor(Color.GRAY); // Top wing
        int[] topWingX = {playerX + 10, playerX + 30, playerX + 15};
        int[] topWingY = {playerY + 10, playerY + 10, playerY - 5};
        g.fillPolygon(topWingX, topWingY, 3);

        // Bottom wing
        int[] bottomWingX = {playerX + 10, playerX + 30, playerX + 15};
        int[] bottomWingY = {playerY + 25, playerY + 25, playerY + 40};
        g.fillPolygon(bottomWingX, bottomWingY, 3);

        // Tail
        int[] tailX = {playerX, playerX + 10, playerX};
        int[] tailY = {playerY + 10, playerY + 10, playerY - 5};
        g.fillPolygon(tailX, tailY, 3);

        // Draw Bullets
        g.setColor(Color.ORANGE);
        for (Rectangle bullet : bullets) {
            g.fillRoundRect(bullet.x, bullet.y, bullet.width, bullet.height, 5, 5);
        }

        // Draw Enemies (Angry looking rockets)
        for (Rectangle enemy : enemies) {
            // Rocket body
            g.setColor(Color.DARK_GRAY);
            g.fillRoundRect(enemy.x, enemy.y + 5, enemy.width, 20, 5, 5);

            // Rocket nose
            g.setColor(Color.RED);
            int[] noseX = {enemy.x, enemy.x - 10, enemy.x};
            int[] noseY = {enemy.y + 5, enemy.y + 15, enemy.y + 25};
            g.fillPolygon(noseX, noseY, 3);

            // Rocket fins
            g.setColor(Color.ORANGE);
            int[] finTopX = {enemy.x + 30, enemy.x + 40, enemy.x + 40};
            int[] finTopY = {enemy.y + 5, enemy.y - 5, enemy.y + 15};
            g.fillPolygon(finTopX, finTopY, 3);

            int[] finBotX = {enemy.x + 30, enemy.x + 40, enemy.x + 40};
            int[] finBotY = {enemy.y + 25, enemy.y + 35, enemy.y + 15};
            g.fillPolygon(finBotX, finBotY, 3);
        }

        // Draw HUD (Score and Speed)
        g.setColor(Color.BLACK);
        g.setFont(new Font("Arial", Font.BOLD, 16));
        g.drawString("Score: " + score, 10, 20);
        g.drawString("Enemy Speed: " + enemySpeed, 10, 40);
        g.drawString("Press +/- to change speed", 10, 60);
    }

    // --- KeyListener Methods ---

    @Override
    public void keyPressed(KeyEvent e) {
        int key = e.getKeyCode();

        if (gameOver) {
            if (key == KeyEvent.VK_R) {
                restartGame();
            }
            return;
        }

        // Player movement
        int moveAmount = 15;
        if (key == KeyEvent.VK_UP) {
            playerY -= moveAmount;
            if (playerY < 0) playerY = 0;
        } else if (key == KeyEvent.VK_DOWN) {
            playerY += moveAmount;
            if (playerY > HEIGHT - playerHeight) playerY = HEIGHT - playerHeight;
        } else if (key == KeyEvent.VK_LEFT) {
            playerX -= moveAmount;
            if (playerX < 0) playerX = 0;
        } else if (key == KeyEvent.VK_RIGHT) {
            playerX += moveAmount;
            if (playerX > WIDTH - playerWidth) playerX = WIDTH - playerWidth;
        }

        // Shooting
        if (key == KeyEvent.VK_SPACE) {
            bullets.add(new Rectangle(playerX + playerWidth, playerY + playerHeight / 2 - 2, 10, 4));
        }

        // Changing Enemy Speed
        if (key == KeyEvent.VK_EQUALS || key == KeyEvent.VK_ADD) { // '+' key
            enemySpeed++;
        } else if (key == KeyEvent.VK_MINUS || key == KeyEvent.VK_SUBTRACT) { // '-' key
            if (enemySpeed > 1) {
                enemySpeed--;
            }
        }

        // We don't need to call repaint() here because of the repaintThread!
    }

    @Override
    public void keyTyped(KeyEvent e) {}

    @Override
    public void keyReleased(KeyEvent e) {}

    // Main Method
    public static void main(String[] args) {
        JFrame frame = new JFrame("Multithreaded Flying Aeroplane Shooting Game");
        MultithreadedPlaneGame gamePanel = new MultithreadedPlaneGame();

        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.getContentPane().add(gamePanel);
        frame.pack();
        frame.setLocationRelativeTo(null); // Center the window
        frame.setResizable(false);
        frame.setVisible(true);
    }
}
