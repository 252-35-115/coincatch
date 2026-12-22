package game;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

public class CoinCatcherGame extends JPanel implements ActionListener {
    private static final long serialVersionUID = 1L;

    private static final int WIDTH = 640;
    private static final int HEIGHT = 520;
    private static final int BASKET_WIDTH = 96;
    private static final int BASKET_HEIGHT = 22;
    private static final int BASKET_SPEED = 8;

    private static final class FallingItem {
        double x;
        double y;
        int radius;
        double speed;
        boolean bomb;

        FallingItem(double x, double y, int radius, double speed, boolean bomb) {
            this.x = x;
            this.y = y;
            this.radius = radius;
            this.speed = speed;
            this.bomb = bomb;
        }
    }

    private final Timer timer = new Timer(16, this); // ~60 FPS
    private final Random random = new Random();
    private final List<FallingItem> items = new ArrayList<>();

    private int basketX = (WIDTH - BASKET_WIDTH) / 2;
    private final int basketY = HEIGHT - 56;
    private boolean moveLeft;
    private boolean moveRight;

    private int score;
    private int highScore;
    private int lives = 3;
    private int spawnCooldown;
    private boolean paused;
    private boolean gameOver;

    public CoinCatcherGame() {
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
        setBackground(new Color(24, 28, 42));
        setFocusable(true);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
                    moveLeft = true;
                } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
                    moveRight = true;
                } else if (code == KeyEvent.VK_P && !gameOver) {
                    paused = !paused;
                } else if (code == KeyEvent.VK_R) {
                    resetGame();
                }
            }

            @Override
            public void keyReleased(KeyEvent e) {
                int code = e.getKeyCode();
                if (code == KeyEvent.VK_LEFT || code == KeyEvent.VK_A) {
                    moveLeft = false;
                } else if (code == KeyEvent.VK_RIGHT || code == KeyEvent.VK_D) {
                    moveRight = false;
                }
            }
        });

        MouseAdapter mouseHandler = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                moveBasketToMouse(e.getX());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                moveBasketToMouse(e.getX());
            }
        };
        addMouseMotionListener(mouseHandler);

        timer.start();
    }

    private void moveBasketToMouse(int mouseX) {
        if (paused || gameOver) {
            return;
        }
        basketX = clamp(mouseX - BASKET_WIDTH / 2, 0, WIDTH - BASKET_WIDTH);
    }

    private void resetGame() {
        items.clear();
        basketX = (WIDTH - BASKET_WIDTH) / 2;
        score = 0;
        lives = 3;
        spawnCooldown = 0;
        paused = false;
        gameOver = false;
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (!paused && !gameOver) {
            updateGame();
        }
        repaint();
    }

    private void updateGame() {
        if (moveLeft) {
            basketX -= BASKET_SPEED;
        }
        if (moveRight) {
            basketX += BASKET_SPEED;
        }
        basketX = clamp(basketX, 0, WIDTH - BASKET_WIDTH);

        if (--spawnCooldown <= 0) {
            spawnItem();
            int difficultyBonus = Math.min(28, score / 4);
            spawnCooldown = Math.max(14, 42 - difficultyBonus + random.nextInt(14));
        }

        Iterator<FallingItem> it = items.iterator();
        while (it.hasNext()) {
            FallingItem item = it.next();
            item.y += item.speed;

            if (collidesWithBasket(item)) {
                if (item.bomb) {
                    lives--;
                    if (lives <= 0) {
                        lives = 0;
                        gameOver = true;
                    }
                } else {
                    score++;
                    if (score > highScore) {
                        highScore = score;
                    }
                }
                it.remove();
            } else if (item.y - item.radius > HEIGHT) {
                it.remove();
            }
        }
    }

    private void spawnItem() {
        int radius = 14;
        double x = radius + random.nextInt(Math.max(1, WIDTH - radius * 2));
        double speed = 3.0 + Math.min(5.5, score * 0.08) + random.nextDouble() * 1.8;
        boolean bomb = random.nextDouble() < 0.28;
        items.add(new FallingItem(x, -radius, radius, speed, bomb));
    }

    private boolean collidesWithBasket(FallingItem item) {
        double closestX = clamp((int) item.x, basketX, basketX + BASKET_WIDTH);
        double closestY = clamp((int) item.y, basketY, basketY + BASKET_HEIGHT);
        double dx = item.x - closestX;
        double dy = item.y - closestY;
        return (dx * dx + dy * dy) <= (item.radius * item.radius);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background horizon line
        g2.setColor(new Color(45, 52, 74));
        g2.drawLine(0, basketY + BASKET_HEIGHT + 12, WIDTH, basketY + BASKET_HEIGHT + 12);

        // Falling coins and bombs
        for (FallingItem item : items) {
            int d = item.radius * 2;
            int ix = (int) (item.x - item.radius);
            int iy = (int) (item.y - item.radius);
            if (item.bomb) {
                g2.setColor(new Color(220, 68, 82));
                g2.fillOval(ix, iy, d, d);
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(2f));
                g2.drawLine(ix + 6, iy + 6, ix + d - 6, iy + d - 6);
                g2.drawLine(ix + d - 6, iy + 6, ix + 6, iy + d - 6);
            } else {
                g2.setColor(new Color(250, 204, 21));
                g2.fillOval(ix, iy, d, d);
                g2.setColor(new Color(202, 138, 4));
                g2.setStroke(new BasicStroke(2f));
                g2.drawOval(ix, iy, d, d);
            }
        }

        // Player basket
        g2.setColor(new Color(56, 189, 248));
        g2.fillRoundRect(basketX, basketY, BASKET_WIDTH, BASKET_HEIGHT, 12, 12);
        g2.setColor(new Color(186, 230, 253));
        g2.setStroke(new BasicStroke(2f));
        g2.drawRoundRect(basketX, basketY, BASKET_WIDTH, BASKET_HEIGHT, 12, 12);

        // HUD
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 18));
        g2.drawString("Score: " + score, 16, 28);
        g2.drawString("Best: " + highScore, 140, 28);
        g2.drawString("Lives: " + lives, WIDTH - 110, 28);

        g2.setColor(new Color(148, 163, 184));
        g2.setFont(new Font("SansSerif", Font.PLAIN, 12));
        g2.drawString("Move: A/D, Arrows, or Mouse   |   P: Pause   |   R: Restart", 16, HEIGHT - 14);

        if (paused && !gameOver) {
            drawOverlay(g2, "PAUSED", "Press P to resume");
        } else if (gameOver) {
            drawOverlay(g2, "GAME OVER", "Score: " + score + "  -  Press R to play again");
        }

        g2.dispose();
    }

    private void drawOverlay(Graphics2D g2, String title, String subtitle) {
        g2.setColor(new Color(0, 0, 0, 155));
        g2.fillRect(0, 0, WIDTH, HEIGHT);

        g2.setColor(Color.WHITE);
        g2.setFont(new Font("SansSerif", Font.BOLD, 42));
        FontMetrics fmTitle = g2.getFontMetrics();
        g2.drawString(title, (WIDTH - fmTitle.stringWidth(title)) / 2, HEIGHT / 2 - 12);

        g2.setFont(new Font("SansSerif", Font.PLAIN, 18));
        FontMetrics fmSub = g2.getFontMetrics();
        g2.drawString(subtitle, (WIDTH - fmSub.stringWidth(subtitle)) / 2, HEIGHT / 2 + 28);
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Coin Catcher (Single-Class Swing Demo)");
            CoinCatcherGame gamePanel = new CoinCatcherGame();

            JButton restartButton = new JButton("Restart");
            restartButton.setFocusable(false);
            restartButton.addActionListener(e -> {
                gamePanel.resetGame();
                gamePanel.requestFocusInWindow();
            });

            JPanel topBar = new JPanel();
            topBar.setBackground(new Color(15, 23, 42));
            topBar.add(restartButton);

            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setLayout(new BorderLayout());
            frame.add(topBar, BorderLayout.NORTH);
            frame.add(gamePanel, BorderLayout.CENTER);
            frame.pack();
            frame.setResizable(false);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
            gamePanel.requestFocusInWindow();
        });
    }
}