import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.GeneralPath;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import javax.swing.AbstractAction;
import javax.swing.ActionMap;
import javax.swing.InputMap;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class HelloWorldSwing {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(HelloWorldSwing::createAndShowGUI);
    }

    private static void createAndShowGUI() {
        JFrame.setDefaultLookAndFeelDecorated(true);

        JFrame frame = new JFrame("AI Shooter Challenge");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.setResizable(false);
        frame.setContentPane(new GamePanel());
        frame.pack();
        frame.setLocationRelativeTo(null);
        frame.setVisible(true);
    }

    private static final class GamePanel extends JPanel implements java.awt.event.ActionListener {
        private static final int CELL_SIZE = 48;
        private static final int GRID_COLS = 14;
        private static final int GRID_ROWS = 12;
        private static final int BOARD_WIDTH = GRID_COLS * CELL_SIZE;
        private static final int BOARD_HEIGHT = GRID_ROWS * CELL_SIZE;
        private static final int SIDEBAR_WIDTH = 320;
        private static final int PANEL_WIDTH = BOARD_WIDTH + SIDEBAR_WIDTH;
        private static final int PANEL_HEIGHT = BOARD_HEIGHT;
        private static final int PLAYER_SIZE = 38;
        private static final int ENEMY_SIZE = 36;
        private static final int BULLET_WIDTH = 8;
        private static final int BULLET_HEIGHT = 16;
        private static final int TICK_MS = 16;

        private final Timer timer = new Timer(TICK_MS, this);
        private final Random random = new Random();
        private final Set<Point> obstacles = new HashSet<>();
        private final List<Bullet> bullets = new ArrayList<>();
        private final List<Enemy> enemies = new ArrayList<>();
        private final List<Point2D.Double> stars = new ArrayList<>();

        private double playerX;
        private double playerY;
        private int score;
        private int hp;
        private int level;
        private int frameCount;
        private int survivalBonusTicks;
        private boolean paused;
        private boolean gameOver;
        private boolean moveUp;
        private boolean moveDown;
        private boolean moveLeft;
        private boolean moveRight;
        private long lastShotAt;

        GamePanel() {
            setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
            setBackground(Color.BLACK);
            setFocusable(true);

            createObstacles();
            createStars();
            installKeyBindings();
            restartGame();
            timer.start();
        }

        private void createObstacles() {
            int[][] points = {
                    {1, 1}, {4, 1}, {10, 1}, {12, 1},
                    {2, 2}, {6, 2}, {8, 2},
                    {1, 4}, {3, 4}, {11, 4},
                    {2, 5}, {5, 5}, {9, 5}, {12, 5},
                    {1, 7}, {4, 7}, {8, 7}, {11, 7},
                    {2, 9}, {6, 9}, {10, 9}, {12, 9},
                    {0, 10}, {3, 10}, {7, 10}, {11, 10}
            };
            for (int[] point : points) {
                obstacles.add(new Point(point[0], point[1]));
            }
        }

        private void createStars() {
            for (int i = 0; i < 120; i++) {
                stars.add(new Point2D.Double(random.nextDouble() * BOARD_WIDTH, random.nextDouble() * BOARD_HEIGHT));
            }
        }

        private void installKeyBindings() {
            bindKey("pressed W", e -> moveUp = true);
            bindKey("released W", e -> moveUp = false);
            bindKey("pressed UP", e -> moveUp = true);
            bindKey("released UP", e -> moveUp = false);

            bindKey("pressed S", e -> moveDown = true);
            bindKey("released S", e -> moveDown = false);
            bindKey("pressed DOWN", e -> moveDown = true);
            bindKey("released DOWN", e -> moveDown = false);

            bindKey("pressed A", e -> moveLeft = true);
            bindKey("released A", e -> moveLeft = false);
            bindKey("pressed LEFT", e -> moveLeft = true);
            bindKey("released LEFT", e -> moveLeft = false);

            bindKey("pressed D", e -> moveRight = true);
            bindKey("released D", e -> moveRight = false);
            bindKey("pressed RIGHT", e -> moveRight = true);
            bindKey("released RIGHT", e -> moveRight = false);

            bindKey("pressed SPACE", e -> shoot());
            bindKey("pressed P", e -> togglePause());
            bindKey("pressed R", e -> restartGame());
        }

        private void bindKey(String keyStroke, Consumer<ActionEvent> action) {
            InputMap inputMap = getInputMap(WHEN_IN_FOCUSED_WINDOW);
            ActionMap actionMap = getActionMap();
            inputMap.put(KeyStroke.getKeyStroke(keyStroke), keyStroke);
            actionMap.put(keyStroke, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    action.accept(e);
                }
            });
        }

        private void restartGame() {
            hp = 5;
            score = 0;
            level = 1;
            frameCount = 0;
            survivalBonusTicks = 0;
            paused = false;
            gameOver = false;
            bullets.clear();
            enemies.clear();
            playerX = BOARD_WIDTH / 2.0 - PLAYER_SIZE / 2.0;
            playerY = BOARD_HEIGHT - PLAYER_SIZE - 18;
            spawnLevel(level);
            requestFocusInWindow();
            repaint();
        }

        private void spawnLevel(int currentLevel) {
            enemies.clear();
            int enemyCount = 3 + currentLevel;
            List<Point> spawnPoints = new ArrayList<>();
            spawnPoints.add(new Point(5, 0));
            spawnPoints.add(new Point(9, 0));
            spawnPoints.add(new Point(2, 1));
            spawnPoints.add(new Point(11, 1));
            spawnPoints.add(new Point(7, 2));
            spawnPoints.add(new Point(1, 3));
            spawnPoints.add(new Point(12, 3));

            for (int i = 0; i < enemyCount; i++) {
                Point cell = spawnPoints.get(i % spawnPoints.size());
                if (isBlocked(cell.x, cell.y)) {
                    continue;
                }
                enemies.add(new Enemy(cellToX(cell.x, ENEMY_SIZE), cellToY(cell.y, ENEMY_SIZE), 1.4 + currentLevel * 0.25));
            }
        }

        private void togglePause() {
            if (gameOver) {
                return;
            }
            paused = !paused;
        }

        private void shoot() {
            if (gameOver || paused) {
                return;
            }
            long now = System.currentTimeMillis();
            if (now - lastShotAt < 170L) {
                return;
            }
            lastShotAt = now;
            double bulletX = playerX + PLAYER_SIZE / 2.0 - BULLET_WIDTH / 2.0;
            double bulletY = playerY - BULLET_HEIGHT + 2;
            bullets.add(new Bullet(bulletX, bulletY, 10.5));
        }

        @Override
        public void actionPerformed(ActionEvent e) {
            updateGame();
            repaint();
        }

        private void updateGame() {
            if (paused || gameOver) {
                return;
            }

            frameCount++;
            if (frameCount % 60 == 0) {
                score += 5;
                survivalBonusTicks++;
            }

            updatePlayer();
            updateBullets();
            updateEnemies();
            handleCollisions();

            if (enemies.isEmpty()) {
                level++;
                spawnLevel(level);
            }
        }

        private void updatePlayer() {
            double speed = 4.2 + Math.min(level, 5) * 0.15;
            double nextX = playerX;
            double nextY = playerY;
            if (moveUp) {
                nextY -= speed;
            }
            if (moveDown) {
                nextY += speed;
            }
            if (moveLeft) {
                nextX -= speed;
            }
            if (moveRight) {
                nextX += speed;
            }

            nextX = clamp(nextX, 8, BOARD_WIDTH - PLAYER_SIZE - 8);
            nextY = clamp(nextY, 8, BOARD_HEIGHT - PLAYER_SIZE - 8);
            if (!intersectsObstacle(nextX, nextY, PLAYER_SIZE, PLAYER_SIZE)) {
                playerX = nextX;
                playerY = nextY;
            }
        }

        private void updateBullets() {
            List<Bullet> toRemove = new ArrayList<>();
            for (Bullet bullet : bullets) {
                bullet.y -= bullet.speed;
                if (bullet.y + BULLET_HEIGHT < 0) {
                    toRemove.add(bullet);
                }
            }
            bullets.removeAll(toRemove);
        }

        private void updateEnemies() {
            Point playerCell = toCell(playerX + PLAYER_SIZE / 2.0, playerY + PLAYER_SIZE / 2.0);
            for (Enemy enemy : enemies) {
                enemy.repathCooldown--;
                if (enemy.path.isEmpty() || enemy.repathCooldown <= 0 || !Objects.equals(enemy.targetCell, playerCell)) {
                    enemy.path = findPath(toCell(enemy.x + ENEMY_SIZE / 2.0, enemy.y + ENEMY_SIZE / 2.0), playerCell);
                    enemy.pathIndex = 0;
                    enemy.targetCell = playerCell;
                    enemy.repathCooldown = Math.max(10, 28 - level * 2);
                }

                if (enemy.path.size() > 1) {
                    Point nextCell = enemy.path.get(Math.min(enemy.pathIndex + 1, enemy.path.size() - 1));
                    moveEnemyToward(enemy, nextCell);
                }
            }
        }

        private void moveEnemyToward(Enemy enemy, Point nextCell) {
            double targetX = cellToX(nextCell.x, ENEMY_SIZE);
            double targetY = cellToY(nextCell.y, ENEMY_SIZE);
            double dx = targetX - enemy.x;
            double dy = targetY - enemy.y;
            double distance = Math.hypot(dx, dy);
            if (distance < enemy.speed) {
                enemy.x = targetX;
                enemy.y = targetY;
                if (enemy.pathIndex < enemy.path.size() - 1) {
                    enemy.pathIndex++;
                }
                return;
            }
            if (distance > 0.0001) {
                enemy.x += enemy.speed * dx / distance;
                enemy.y += enemy.speed * dy / distance;
            }
        }

        private void handleCollisions() {
            List<Enemy> defeatedEnemies = new ArrayList<>();
            List<Bullet> spentBullets = new ArrayList<>();

            for (Bullet bullet : bullets) {
                Rectangle2D bulletRect = new Rectangle2D.Double(bullet.x, bullet.y, BULLET_WIDTH, BULLET_HEIGHT);
                for (Enemy enemy : enemies) {
                    if (bulletRect.intersects(enemy.x, enemy.y, ENEMY_SIZE, ENEMY_SIZE)) {
                        spentBullets.add(bullet);
                        defeatedEnemies.add(enemy);
                        score += 100;
                        break;
                    }
                }
            }

            bullets.removeAll(spentBullets);
            enemies.removeAll(defeatedEnemies);

            Rectangle2D playerRect = new Rectangle2D.Double(playerX, playerY, PLAYER_SIZE, PLAYER_SIZE);
            for (Enemy enemy : enemies) {
                if (playerRect.intersects(enemy.x, enemy.y, ENEMY_SIZE, ENEMY_SIZE)) {
                    hp--;
                    enemy.x = randomSpawnX();
                    enemy.y = -ENEMY_SIZE - random.nextInt(60);
                    enemy.path.clear();
                    enemy.repathCooldown = 0;
                    if (hp <= 0) {
                        gameOver = true;
                        break;
                    }
                }
            }
        }

        private double randomSpawnX() {
            int column = 1 + random.nextInt(Math.max(1, GRID_COLS - 2));
            return cellToX(column, ENEMY_SIZE);
        }

        private boolean intersectsObstacle(double x, double y, double width, double height) {
            Rectangle2D rect = new Rectangle2D.Double(x, y, width, height);
            for (Point obstacle : obstacles) {
                Rectangle2D obstacleRect = cellRect(obstacle.x, obstacle.y);
                if (rect.intersects(obstacleRect)) {
                    return true;
                }
            }
            return false;
        }

        private List<Point> findPath(Point start, Point goal) {
            if (start.equals(goal)) {
                List<Point> path = new ArrayList<>();
                path.add(start);
                return path;
            }

            Queue<Point> queue = new ArrayDeque<>();
            Map<Point, Point> parent = new HashMap<>();
            queue.add(start);
            parent.put(start, null);

            int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

            while (!queue.isEmpty()) {
                Point current = queue.remove();
                for (int[] direction : directions) {
                    int nextX = current.x + direction[0];
                    int nextY = current.y + direction[1];
                    Point next = new Point(nextX, nextY);
                    if (!isInBounds(nextX, nextY) || isBlocked(nextX, nextY) || parent.containsKey(next)) {
                        continue;
                    }
                    parent.put(next, current);
                    if (next.equals(goal)) {
                        return reconstructPath(parent, next);
                    }
                    queue.add(next);
                }
            }

            List<Point> fallback = new ArrayList<>();
            fallback.add(start);
            return fallback;
        }

        private List<Point> reconstructPath(Map<Point, Point> parent, Point end) {
            List<Point> reversed = new ArrayList<>();
            Point current = end;
            while (current != null) {
                reversed.add(current);
                current = parent.get(current);
            }
            List<Point> path = new ArrayList<>();
            for (int i = reversed.size() - 1; i >= 0; i--) {
                path.add(reversed.get(i));
            }
            return path;
        }

        private boolean isInBounds(int col, int row) {
            return col >= 0 && col < GRID_COLS && row >= 0 && row < GRID_ROWS;
        }

        private boolean isBlocked(int col, int row) {
            return obstacles.contains(new Point(col, row));
        }

        private Point toCell(double centerX, double centerY) {
            int col = (int) clamp(centerX / CELL_SIZE, 0, GRID_COLS - 1);
            int row = (int) clamp(centerY / CELL_SIZE, 0, GRID_ROWS - 1);
            return new Point(col, row);
        }

        private double cellToX(int col, int entityWidth) {
            return col * CELL_SIZE + (CELL_SIZE - entityWidth) / 2.0;
        }

        private double cellToY(int row, int entityHeight) {
            return row * CELL_SIZE + (CELL_SIZE - entityHeight) / 2.0;
        }

        private Rectangle2D cellRect(int col, int row) {
            return new Rectangle2D.Double(col * CELL_SIZE + 4, row * CELL_SIZE + 4, CELL_SIZE - 8, CELL_SIZE - 8);
        }

        private double clamp(double value, double min, double max) {
            return Math.max(min, Math.min(max, value));
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                paintBackground(g2);
                paintStars(g2);
                paintGrid(g2);
                paintObstacles(g2);
                paintBullets(g2);
                paintEnemies(g2);
                paintPlayer(g2);
                paintSidebar(g2);
                paintOverlay(g2);
            } finally {
                g2.dispose();
            }
        }

        private void paintBackground(Graphics2D g2) {
            GradientPaint paint = new GradientPaint(0, 0, new Color(7, 12, 24), 0, BOARD_HEIGHT, new Color(2, 5, 12));
            g2.setPaint(paint);
            g2.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

            g2.setColor(new Color(10, 28, 60, 90));
            g2.fillRect(0, 0, BOARD_WIDTH, BOARD_HEIGHT);
            g2.setColor(new Color(4, 10, 20));
            g2.fillRect(BOARD_WIDTH, 0, SIDEBAR_WIDTH, BOARD_HEIGHT);
        }

        private void paintStars(Graphics2D g2) {
            g2.setColor(new Color(140, 220, 255, 140));
            for (int i = 0; i < stars.size(); i++) {
                Point2D.Double star = stars.get(i);
                double twinkle = 1.5 + (Math.sin((frameCount + i) * 0.08) + 1.0) * 0.7;
                g2.fill(new Ellipse2D.Double(star.x, star.y, twinkle, twinkle));
            }
        }

        private void paintGrid(Graphics2D g2) {
            g2.setColor(new Color(80, 180, 255, 28));
            for (int col = 0; col <= GRID_COLS; col++) {
                int x = col * CELL_SIZE;
                g2.drawLine(x, 0, x, BOARD_HEIGHT);
            }
            for (int row = 0; row <= GRID_ROWS; row++) {
                int y = row * CELL_SIZE;
                g2.drawLine(0, y, BOARD_WIDTH, y);
            }
        }

        private void paintObstacles(Graphics2D g2) {
            for (Point obstacle : obstacles) {
                double x = obstacle.x * CELL_SIZE + 5;
                double y = obstacle.y * CELL_SIZE + 5;
                Shape rock = new Ellipse2D.Double(x, y, CELL_SIZE - 10, CELL_SIZE - 10);
                g2.setPaint(new GradientPaint((float) x, (float) y, new Color(120, 120, 120), (float) (x + CELL_SIZE), (float) (y + CELL_SIZE), new Color(45, 45, 45)));
                g2.fill(rock);
                g2.setColor(new Color(220, 220, 220, 60));
                g2.setStroke(new BasicStroke(2f));
                g2.draw(rock);
            }
        }

        private void paintBullets(Graphics2D g2) {
            for (Bullet bullet : bullets) {
                g2.setColor(new Color(80, 170, 255));
                g2.fillRoundRect((int) bullet.x, (int) bullet.y, BULLET_WIDTH, BULLET_HEIGHT, 6, 6);
                g2.setColor(new Color(180, 240, 255));
                g2.drawRoundRect((int) bullet.x, (int) bullet.y, BULLET_WIDTH, BULLET_HEIGHT, 6, 6);
            }
        }

        private void paintEnemies(Graphics2D g2) {
            for (Enemy enemy : enemies) {
                drawShip(g2, enemy.x, enemy.y, ENEMY_SIZE, new Color(235, 55, 65), new Color(255, 165, 0), true);
            }
        }

        private void paintPlayer(Graphics2D g2) {
            drawShip(g2, playerX, playerY, PLAYER_SIZE, new Color(90, 180, 255), new Color(255, 170, 70), false);
        }

        private void drawShip(Graphics2D g2, double x, double y, int size, Color bodyColor, Color flameColor, boolean enemy) {
            Path2D ship = new Path2D.Double();
            ship.moveTo(x + size / 2.0, y);
            ship.lineTo(x + size, y + size * 0.35);
            ship.lineTo(x + size * 0.82, y + size * 0.55);
            ship.lineTo(x + size * 0.82, y + size * 0.9);
            ship.lineTo(x + size / 2.0, y + size * 0.76);
            ship.lineTo(x + size * 0.18, y + size * 0.9);
            ship.lineTo(x + size * 0.18, y + size * 0.55);
            ship.lineTo(x, y + size * 0.35);
            ship.closePath();

            g2.setPaint(new GradientPaint((float) x, (float) y, bodyColor.brighter(), (float) (x + size), (float) (y + size), bodyColor.darker()));
            g2.fill(ship);
            g2.setColor(new Color(255, 255, 255, enemy ? 100 : 140));
            g2.setStroke(new BasicStroke(1.5f));
            g2.draw(ship);

            g2.setColor(new Color(20, 30, 45, 190));
            g2.fill(new Ellipse2D.Double(x + size * 0.35, y + size * 0.18, size * 0.30, size * 0.25));

            g2.setPaint(new GradientPaint((float) x, (float) (y + size * 0.78), flameColor, (float) x, (float) (y + size), new Color(255, 80, 0)));
            g2.fill(new Ellipse2D.Double(x + size * 0.4, y + size * 0.75, size * 0.2, size * 0.26));
            g2.fill(new Ellipse2D.Double(x + size * 0.15, y + size * 0.62, size * 0.11, size * 0.18));
            g2.fill(new Ellipse2D.Double(x + size * 0.74, y + size * 0.62, size * 0.11, size * 0.18));
        }

        private void paintSidebar(Graphics2D g2) {
            int x = BOARD_WIDTH + 18;
            int w = SIDEBAR_WIDTH - 36;

            drawPanel(g2, x, 20, w, 180, "SCORE / HP / LEVEL");
            drawPanel(g2, x, 220, w, 220, "CONTROLS");
            drawPanel(g2, x, 460, w, 245, "STATUS");

            g2.setFont(new Font("SansSerif", Font.BOLD, 20));
            g2.setColor(Color.WHITE);
            g2.drawString("WASD / Arrow Keys", x + 20, 282);
            g2.drawString("Move", x + 185, 282);
            g2.drawString("SPACE", x + 20, 330);
            g2.drawString("Shoot", x + 185, 330);
            g2.drawString("R", x + 20, 378);
            g2.drawString("Restart", x + 185, 378);
            g2.drawString("P", x + 20, 426);
            g2.drawString("Pause", x + 185, 426);

            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2.drawString("BFS enemies chase the player on a grid.", x + 20, 520);
            g2.drawString("Obstacles block movement and bullets destroy ships.", x + 20, 548);
            g2.drawString("Destroy enemies to advance levels.", x + 20, 576);

            g2.setColor(new Color(140, 220, 255));
            g2.drawString(paused ? "Paused" : gameOver ? "Game Over" : "Running", x + 20, 620);
            g2.drawString("Shots fired: " + Math.max(0, score / 100), x + 20, 648);
            g2.drawString("Survival bonus: " + survivalBonusTicks, x + 20, 676);

            if (hp > 0) {
                int heartY = 164;
                int heartX = x + 98;
                for (int i = 0; i < hp; i++) {
                    drawHeart(g2, heartX + i * 34, heartY, 22, new Color(255, 70, 70));
                }
            }

            g2.setFont(new Font("SansSerif", Font.BOLD, 44));
            g2.setColor(Color.WHITE);
            g2.drawString(Integer.toString(score), x + 92, 108);
            g2.drawString(Integer.toString(level), x + 250, 164);
            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2.drawString("HP", x + 20, 166);
            g2.drawString("LEVEL", x + 20, 194);
        }

        private void drawPanel(Graphics2D g2, int x, int y, int w, int h, String title) {
            g2.setPaint(new GradientPaint(x, y, new Color(11, 24, 41, 240), x, y + h, new Color(3, 10, 18, 240)));
            g2.fillRoundRect(x, y, w, h, 18, 18);
            g2.setColor(new Color(40, 190, 255, 140));
            g2.setStroke(new BasicStroke(2f));
            g2.drawRoundRect(x, y, w, h, 18, 18);

            g2.setFont(new Font("SansSerif", Font.BOLD, 18));
            g2.setColor(new Color(140, 220, 255));
            g2.drawString(title, x + 18, y + 28);
        }

        private void drawHeart(Graphics2D g2, int x, int y, int size, Color color) {
            g2.setColor(color);
            Shape heart = createHeartShape(x, y, size);
            g2.fill(heart);
            g2.setColor(new Color(255, 255, 255, 90));
            g2.draw(heart);
        }

        private Shape createHeartShape(int x, int y, int size) {
            GeneralPath path = new GeneralPath();
            path.moveTo(x + size / 2.0, y + size * 0.9);
            path.curveTo(x - size * 0.1, y + size * 0.55, x, y + size * 0.15, x + size / 2.0, y + size * 0.35);
            path.curveTo(x + size, y + size * 0.15, x + size * 1.1, y + size * 0.55, x + size / 2.0, y + size * 0.9);
            path.closePath();
            return path;
        }

        private void paintOverlay(Graphics2D g2) {
            if (!paused && !gameOver) {
                return;
            }

            g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.62f));
            g2.setColor(Color.BLACK);
            g2.fillRect(0, 0, BOARD_WIDTH, BOARD_HEIGHT);
            g2.setComposite(AlphaComposite.SrcOver);

            String title = gameOver ? "GAME OVER" : "PAUSED";
            String subtitle = gameOver ? "Press R to restart" : "Press P to resume";

            g2.setFont(new Font("SansSerif", Font.BOLD, 60));
            FontMetrics metrics = g2.getFontMetrics();
            int titleWidth = metrics.stringWidth(title);
            int centerX = BOARD_WIDTH / 2 - titleWidth / 2;
            int centerY = BOARD_HEIGHT / 2 - 20;

            g2.setColor(new Color(0, 0, 0, 200));
            g2.fillRoundRect(centerX - 40, centerY - 70, titleWidth + 80, 160, 28, 28);
            g2.setColor(new Color(80, 200, 255));
            g2.setStroke(new BasicStroke(3f));
            g2.drawRoundRect(centerX - 40, centerY - 70, titleWidth + 80, 160, 28, 28);

            g2.setColor(Color.WHITE);
            g2.drawString(title, centerX, centerY);
            g2.setFont(new Font("SansSerif", Font.BOLD, 24));
            int subtitleWidth = g2.getFontMetrics().stringWidth(subtitle);
            g2.drawString(subtitle, BOARD_WIDTH / 2 - subtitleWidth / 2, centerY + 46);
        }
    }

    private static final class Bullet {
        double x;
        double y;
        final double speed;

        Bullet(double x, double y, double speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }

    private static final class Enemy {
        double x;
        double y;
        final double speed;
        List<Point> path = new ArrayList<>();
        int pathIndex;
        int repathCooldown;
        Point targetCell;

        Enemy(double x, double y, double speed) {
            this.x = x;
            this.y = y;
            this.speed = speed;
        }
    }
}