import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.Semaphore;

// ═══════════════════════════════════════════════════════════════════════════════
//  SMART CITY TRAFFIC CONTROL SYSTEM  

public class CityTrafficSimulator extends JFrame {

    // Colour palette
    static final Color BG_DEEP      = new Color(6,  10,  18);
    static final Color BG_PANEL     = new Color(10, 15,  26);
    static final Color BG_CARD      = new Color(14, 20,  36);
    static final Color ACCENT_CYAN  = new Color(0,  200, 255);
    static final Color ACCENT_GREEN = new Color(30, 220, 120);
    static final Color ACCENT_RED   = new Color(255, 60,  60);
    static final Color ACCENT_AMBER = new Color(255, 180, 0);
    static final Color TEXT_PRIMARY = new Color(220, 230, 245);
    static final Color TEXT_MUTED   = new Color(100, 120, 155);
    static final Color GRID_LINE    = new Color(20,  32,  55);

    // Fonts
    static final Font FONT_MONO_SM  = new Font("Courier New", Font.PLAIN,  11);
    static final Font FONT_MONO_MED = new Font("Courier New", Font.BOLD,   12);
    static final Font FONT_TITLE    = new Font("Courier New", Font.BOLD,   14);
    static final Font FONT_TICKER   = new Font("Courier New", Font.BOLD,   11);

    private IntersectionPanel intersectionPanel;
    private Intersection      intersection;
    private TelemetryPanel    telemetryPanel;
    private LogPanel          logPanel;
    private StatusBar         statusBar;

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
        catch (Exception ignored) {}
        SwingUtilities.invokeLater(() -> new CityTrafficSimulator().setVisible(true));
    }

    public CityTrafficSimulator() {
        setTitle("SMART CITY TRAFFIC CONTROL SYSTEM  v2.0  |  OS Process Scheduling Simulator");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(BG_DEEP);

        intersection      = new Intersection(this);
        intersectionPanel = new IntersectionPanel(intersection);
        telemetryPanel    = new TelemetryPanel(intersection);
        logPanel          = new LogPanel();
        statusBar         = new StatusBar();

        intersection.setLogPanel(logPanel);
        intersection.setTelemetryPanel(telemetryPanel);
        intersection.setStatusBar(statusBar);

        buildLayout();

        // 30 fps render loop
        new javax.swing.Timer(33, e -> {
            intersectionPanel.repaint();
            telemetryPanel.repaint();
        }).start();

        // Clock
        new javax.swing.Timer(1000, e -> statusBar.tick()).start();

        pack();
        setMinimumSize(new Dimension(1280, 800));
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setLocationRelativeTo(null);
    }

    private void buildLayout() {
        add(buildHeaderBar(), BorderLayout.NORTH);

        JSplitPane hSplit = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT,
            intersectionPanel, buildRightPanel());
        hSplit.setDividerLocation(820);
        hSplit.setDividerSize(3);
        hSplit.setBackground(GRID_LINE);
        hSplit.setBorder(null);
        add(hSplit, BorderLayout.CENTER);
        add(statusBar, BorderLayout.SOUTH);
    }

    private JPanel buildHeaderBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(new Color(8, 12, 22));
        bar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, new Color(0, 160, 200, 80)),
            BorderFactory.createEmptyBorder(10, 20, 10, 20)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        left.setOpaque(false);
        JLabel icon  = new JLabel("⬡");
        icon.setForeground(ACCENT_CYAN);
        icon.setFont(new Font("Courier New", Font.BOLD, 22));
        JLabel title = new JLabel("SMART CITY TRAFFIC CONTROL");
        title.setForeground(TEXT_PRIMARY);
        title.setFont(new Font("Courier New", Font.BOLD, 16));
        JLabel sub   = new JLabel("  OS PROCESS SCHEDULING SIMULATOR");
        sub.setForeground(TEXT_MUTED);
        sub.setFont(new Font("Courier New", Font.PLAIN, 11));
        left.add(icon); left.add(title); left.add(sub);
        bar.add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        right.setOpaque(false);

        JButton startBtn = headerButton("▶  ACTIVATE",   ACCENT_GREEN);
        JButton stopBtn  = headerButton("■  STANDBY",    ACCENT_RED);
        JButton ambBtn   = headerButton("🚑 AMBULANCE",  ACCENT_AMBER);
        JButton polBtn   = headerButton("🚔 POLICE",     ACCENT_CYAN);
        JButton clrBtn   = headerButton("⊘  CLR LOG",    TEXT_MUTED);

        stopBtn.setEnabled(false);

        startBtn.addActionListener(e -> { intersection.start(); startBtn.setEnabled(false); stopBtn.setEnabled(true); });
        stopBtn.addActionListener(e  -> { intersection.stop();  startBtn.setEnabled(true);  stopBtn.setEnabled(false); });
        ambBtn.addActionListener(e   -> intersection.addEmergencyVehicle(Car.CarType.AMBULANCE));
        polBtn.addActionListener(e   -> intersection.addEmergencyVehicle(Car.CarType.POLICE));
        clrBtn.addActionListener(e   -> logPanel.clear());

        right.add(startBtn); right.add(stopBtn);
        right.add(ambBtn); right.add(polBtn); right.add(clrBtn);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private JButton headerButton(String text, Color accent) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g;
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color bg;
                if (!isEnabled()) bg = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 8);
                else if (getModel().isPressed()) bg = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 60);
                else if (getModel().isRollover()) bg = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 35);
                else bg = new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), 18);
                g2.setColor(bg);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 4, 4);
                g2.setColor(new Color(accent.getRed(), accent.getGreen(), accent.getBlue(), isEnabled() ? 120 : 40));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 4, 4);
                super.paintComponent(g);
            }
        };
        b.setForeground(accent);
        b.setFont(FONT_TICKER);
        b.setFocusPainted(false);
        b.setContentAreaFilled(false);
        b.setBorderPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private JPanel buildRightPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 0));
        p.setBackground(BG_PANEL);
        p.setPreferredSize(new Dimension(420, 0));

        JSplitPane vSplit = new JSplitPane(JSplitPane.VERTICAL_SPLIT,
            telemetryPanel, logPanel);
        vSplit.setDividerLocation(440);
        vSplit.setDividerSize(3);
        vSplit.setBackground(GRID_LINE);
        vSplit.setBorder(null);
        p.add(vSplit, BorderLayout.CENTER);
        return p;
    }
}

// =============================================================================
//  Car — represents an OS Process
//  Each car = a process waiting in the Ready Queue
// =============================================================================
class Car {
    public enum CarType  { NORMAL, AMBULANCE, POLICE, BUS }
    public enum Direction { NORTH, SOUTH, EAST, WEST }
    public enum CarState  { QUEUED, CROSSING, PASSED }

    private static final AtomicInteger ID_GEN = new AtomicInteger(100);

    final int       id;
    final CarType   type;
    final Direction direction;
    volatile CarState state = CarState.QUEUED;
    final long      arrivalTime = System.currentTimeMillis();

    // Animation fields
    float x, y, targetX, targetY, speed = 2.8f, heading = 0;
    long  crossStartMs = 0;

    static final int L = 22, W = 11;

    Car(CarType type, Direction direction) {
        this.id        = ID_GEN.getAndIncrement();
        this.type      = type;
        this.direction = direction;
    }

    // OS Concept: lower value = higher priority (like Linux nice values)
    int priority() {
        return switch (type) {
            case AMBULANCE -> 0;
            case POLICE    -> 0;
            case BUS       -> 1;
            default        -> 2;
        };
    }

    long waitMs() { return System.currentTimeMillis() - arrivalTime; }

    Color bodyColor() {
        return switch (type) {
            case AMBULANCE -> new Color(220, 45,  45);
            case POLICE    -> new Color(35,  70,  200);
            case BUS       -> new Color(210, 130, 0);
            default        -> PALETTE[id % PALETTE.length];
        };
    }

    private static final Color[] PALETTE = {
        new Color(55,  135, 215), new Color(70,  175, 95),
        new Color(170, 70,  175), new Color(90,  175, 195),
        new Color(150, 95,  55),  new Color(55,  155, 155)
    };

    @Override public String toString() {
        return String.format("CAR#%03d [%-9s %-5s]", id, type, direction.name().charAt(0));
    }
}

// =============================================================================
//  TrafficLight — Semaphore-backed signal controller
//  OS Concept: Binary semaphore protecting the intersection
// =============================================================================
class TrafficLight {
    public enum Phase { GREEN, YELLOW, RED }

    private volatile Phase phase = Phase.RED;
    private volatile long  phaseStart = 0;
    final Car.Direction    direction;

    TrafficLight(Car.Direction d) { this.direction = d; }

    Phase getPhase()  { return phase; }
    boolean isGreen() { return phase == Phase.GREEN; }

    void setPhase(Phase p) {
        phase      = p;
        phaseStart = System.currentTimeMillis();
    }

    float phaseProgress(long totalMs) {
        return Math.min(1f, (System.currentTimeMillis() - phaseStart) / (float) totalMs);
    }
}

// =============================================================================
//  Intersection — Scheduler, queue manager, synchronisation hub
//  OS Concepts:
//    PriorityQueue   → Ready queue (processes awaiting CPU)
//    Semaphore(1)    → Binary semaphore / mutex on critical section
//    Round Robin     → Time-slice scheduling (equal quanta per direction)
//    Priority sched  → Emergency vehicle preemption
//    Daemon Thread   → Background OS scheduler thread
// =============================================================================
class Intersection {

    // Ready queues — one per direction (like per-CPU run queues in the OS)
    final Map<Car.Direction, PriorityQueue<Car>> queues = new LinkedHashMap<>();

    // Traffic lights
    final Map<Car.Direction, TrafficLight> lights = new LinkedHashMap<>();

    // Cars currently animating across the intersection
    final List<Car> activeCars = Collections.synchronizedList(new ArrayList<>());

    // OS Concept: Binary semaphore — only ONE direction may cross at a time
    // This is exactly like a mutex protecting a critical section
    private final Semaphore intersectionMutex = new Semaphore(1, true);

    // Round Robin scheduling order (like the OS run-queue cycle)
    private static final Car.Direction[] RR_ORDER = {
        Car.Direction.NORTH, Car.Direction.EAST,
        Car.Direction.SOUTH, Car.Direction.WEST
    };
    private int rrIdx = 0;

    // Telemetry
    final AtomicInteger totalServed    = new AtomicInteger();
    final AtomicInteger emergencyCount = new AtomicInteger();
    final AtomicLong    totalWaitMs    = new AtomicLong();
    volatile String     activeDir      = "—";
    volatile String     schedMode      = "IDLE";
    volatile long       sliceRemainMs  = 0;

    static final int TIME_SLICE_MS = 4000;
    static final int YELLOW_MS     = 600;
    static final int CAR_PASS_MS   = 1100;

    private volatile boolean running = false;
    private Thread schedulerThread;
    private javax.swing.Timer spawnTimer;

    private final CityTrafficSimulator gui;
    private final Random rng = new Random();
    private LogPanel       logPanel;
    private TelemetryPanel telemetryPanel;
    private StatusBar      statusBar;

    volatile int cx = 400, cy = 300;

    Intersection(CityTrafficSimulator gui) {
        this.gui = gui;
        for (Car.Direction d : Car.Direction.values()) {
            queues.put(d, new PriorityQueue<>(
                Comparator.comparingInt(Car::priority)
                          .thenComparingLong(c -> c.arrivalTime)));
            lights.put(d, new TrafficLight(d));
        }
    }

    void setLogPanel(LogPanel lp)            { logPanel      = lp; }
    void setTelemetryPanel(TelemetryPanel t) { telemetryPanel = t; }
    void setStatusBar(StatusBar sb)          { statusBar      = sb; }

    // ── Start ─────────────────────────────────────────────────────────────────
    void start() {
        running = true;
        // OS Concept: Daemon thread = background system thread (the scheduler)
        schedulerThread = new Thread(this::schedulerLoop, "TrafficOS-Scheduler");
        schedulerThread.setDaemon(true);
        schedulerThread.start();

        spawnTimer = new javax.swing.Timer(1800, e -> spawnRandomCar());
        spawnTimer.start();

        log("SYS", "Traffic Control System ONLINE — Round-Robin quantum=" + TIME_SLICE_MS + "ms");
    }

    // ── Stop ──────────────────────────────────────────────────────────────────
    void stop() {
        running = false;
        if (spawnTimer     != null) spawnTimer.stop();
        if (schedulerThread != null) schedulerThread.interrupt();
        for (TrafficLight tl : lights.values()) tl.setPhase(TrafficLight.Phase.RED);
        intersectionMutex.drainPermits();
        intersectionMutex.release();
        activeCars.clear();
        activeDir = "—"; schedMode = "IDLE"; sliceRemainMs = 0;
        log("SYS", "Traffic Control System OFFLINE.");
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  SCHEDULER LOOP — the OS scheduler
    //  Implements: Preemptive Priority + Round Robin scheduling
    // ═════════════════════════════════════════════════════════════════════════
    private void schedulerLoop() {
        while (running) {
            try {
                // Step 1: Preemptive priority check
                // OS Concept: If a high-priority process (emergency vehicle) arrives,
                //             preempt the current Round Robin cycle immediately
                Car.Direction emergencyDir = findEmergencyDirection();
                Car.Direction chosen;

                if (emergencyDir != null) {
                    chosen    = emergencyDir;
                    schedMode = "PRIORITY";
                    log("PRIORITY", "Emergency in " + emergencyDir + " — preempting Round Robin!");
                    emergencyCount.incrementAndGet();
                } else {
                    // Step 2: Round Robin selection
                    // OS Concept: Each direction (process) gets a fixed time quantum
                    chosen    = roundRobinNext();
                    schedMode = "ROUND-ROBIN";
                }

                if (queues.get(chosen).isEmpty()) { Thread.sleep(150); continue; }

                activeDir = chosen.name();
                if (statusBar != null) statusBar.setActiveDir(chosen.name(), schedMode);

                // Step 3: Yellow transition (pre-green warning)
                lights.get(chosen).setPhase(TrafficLight.Phase.YELLOW);
                Thread.sleep(YELLOW_MS);

                // Step 4: Acquire semaphore → enter critical section
                // OS Concept: P(mutex) — like pthread_mutex_lock()
                //             Guarantees mutual exclusion: only one green at a time
                intersectionMutex.acquire();
                lights.get(chosen).setPhase(TrafficLight.Phase.GREEN);
                log("SCHED", "GREEN → " + chosen + "  [" + schedMode + "]  depth=" + queues.get(chosen).size());

                // Step 5: Time slice — serve cars for TIME_SLICE_MS
                // OS Concept: The time quantum. When it expires, preempt and reschedule.
                long deadline = System.currentTimeMillis() + TIME_SLICE_MS;

                while (System.currentTimeMillis() < deadline && running) {
                    sliceRemainMs = deadline - System.currentTimeMillis();
                    PriorityQueue<Car> q = queues.get(chosen);
                    Car car = q.peek();
                    if (car == null) break;

                    // OS Concept: Dequeue = dispatch process to CPU
                    q.poll();
                    car.state = Car.CarState.CROSSING;
                    car.crossStartMs = System.currentTimeMillis();
                    totalWaitMs.addAndGet(car.waitMs());
                    initCarPosition(car);
                    activeCars.add(car);

                    log("DISPATCH", car + "  wait=" + car.waitMs() + "ms");
                    totalServed.incrementAndGet();
                    if (telemetryPanel != null) telemetryPanel.onCarServed(car);

                    Thread.sleep(CAR_PASS_MS);

                    // Mid-slice emergency check
                    Car.Direction em = findEmergencyDirection();
                    if (em != null && em != chosen) break;
                }

                sliceRemainMs = 0;

                // Step 6: Yellow before switching
                lights.get(chosen).setPhase(TrafficLight.Phase.YELLOW);
                Thread.sleep(YELLOW_MS);

                // Step 7: Release semaphore → exit critical section
                // OS Concept: V(mutex) — like pthread_mutex_unlock()
                //             Next scheduler cycle can now acquire the lock
                lights.get(chosen).setPhase(TrafficLight.Phase.RED);
                intersectionMutex.release();

                activeDir  = "—";
                schedMode  = "SWITCHING";
                log("SCHED", "Quantum expired for " + chosen + ". Releasing intersection.");
                if (statusBar != null) statusBar.setActiveDir("—", "SWITCHING");
                Thread.sleep(300);

            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    // Round Robin: advance rrIdx, skip empty queues
    private Car.Direction roundRobinNext() {
        Car.Direction d = RR_ORDER[rrIdx % RR_ORDER.length];
        rrIdx = (rrIdx + 1) % RR_ORDER.length;
        return d;
    }

    // Scan for highest-priority emergency vehicle
    private Car.Direction findEmergencyDirection() {
        Car.Direction best = null;
        long bestArrival = Long.MAX_VALUE;
        for (Car.Direction d : Car.Direction.values()) {
            Car top = queues.get(d).peek();
            if (top != null && top.priority() == 0 && top.arrivalTime < bestArrival) {
                best = d; bestArrival = top.arrivalTime;
            }
        }
        return best;
    }

    // Set car start and target positions based on direction
    void initCarPosition(Car car) {
        int r = 45;
        switch (car.direction) {
            case NORTH -> { car.x = cx - r + 6; car.y = cy + 200; car.targetX = car.x; car.targetY = cy - 280; car.heading = 270; }
            case SOUTH -> { car.x = cx + 6;     car.y = cy - 200; car.targetX = car.x; car.targetY = cy + 280; car.heading = 90; }
            case EAST  -> { car.x = cx - 260;   car.y = cy - r + 6; car.targetX = cx + 260; car.targetY = car.y; car.heading = 0; }
            case WEST  -> { car.x = cx + 210;   car.y = cy + 6;     car.targetX = cx - 280; car.targetY = car.y; car.heading = 180; }
        }
    }

    void spawnRandomCar() {
        Car.Direction dir = Car.Direction.values()[rng.nextInt(4)];
        int r = rng.nextInt(100);
        Car.CarType type = r < 10 ? Car.CarType.BUS : Car.CarType.NORMAL;
        Car car = new Car(type, dir);
        if (queues.get(dir).size() < 7) {
            queues.get(dir).add(car);
            log("ARRIVE", car + "  dir=" + dir);
            if (telemetryPanel != null) telemetryPanel.onCarArrived(car);
        }
    }

    void addEmergencyVehicle(Car.CarType type) {
        Car.Direction dir = Car.Direction.values()[rng.nextInt(4)];
        Car car = new Car(type, dir);
        queues.get(dir).add(car);
        log("EMERGENCY", "PRIORITY OVERRIDE: " + car + " → " + dir);
        if (telemetryPanel != null) telemetryPanel.onCarArrived(car);
        if (statusBar != null) statusBar.flashAlert(type.name() + " DETECTED — PREEMPTING SCHEDULER");
    }

    void log(String tag, String msg) {
        if (logPanel != null) logPanel.append(tag, msg);
    }
}

// =============================================================================
//  IntersectionPanel — realistic intersection renderer
// =============================================================================
class IntersectionPanel extends JPanel {

    private final Intersection  inter;
    private BufferedImage       roadCache;
    private int                 cachedW, cachedH;
    private final List<float[]> particles = Collections.synchronizedList(new ArrayList<>());

    static final int ROAD = 84;  // full road width
    static final int HALF = ROAD / 2;

    IntersectionPanel(Intersection inter) {
        this.inter = inter;
        setBackground(CityTrafficSimulator.BG_DEEP);
        setPreferredSize(new Dimension(850, 720));
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,   RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING,      RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int cx = getWidth() / 2, cy = getHeight() / 2;
        inter.cx = cx; inter.cy = cy;

        rebuildRoadCache(cx, cy);
        g2.drawImage(roadCache, 0, 0, null);

        drawParticles(g2);
        drawQueuedCars(g2, cx, cy);
        drawActiveCars(g2);
        drawTrafficLights(g2, cx, cy);
        drawSignalTimerArcs(g2, cx, cy);
        drawHUD(g2, cx, cy);
    }

    // ── Road rendering (cached) ───────────────────────────────────────────────
    private void rebuildRoadCache(int cx, int cy) {
        if (roadCache != null && cachedW == getWidth() && cachedH == getHeight()) return;
        cachedW = getWidth(); cachedH = getHeight();
        roadCache = new BufferedImage(cachedW, cachedH, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = roadCache.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Background (city blocks)
        g.setColor(CityTrafficSimulator.BG_DEEP);
        g.fillRect(0, 0, cachedW, cachedH);

        // Grid dots for city feel
        g.setColor(CityTrafficSimulator.GRID_LINE);
        for (int x = 0; x < cachedW; x += 40)
            for (int y = 0; y < cachedH; y += 40)
                g.fillOval(x - 1, y - 1, 2, 2);

        // City block fills
        Color sidewalk = new Color(14, 22, 38);
        g.setColor(sidewalk);
        g.fillRect(0, 0, cx - HALF, cy - HALF);
        g.fillRect(cx + HALF, 0, cachedW - cx - HALF, cy - HALF);
        g.fillRect(0, cy + HALF, cx - HALF, cachedH - cy - HALF);
        g.fillRect(cx + HALF, cy + HALF, cachedW - cx - HALF, cachedH - cy - HALF);

        // Block detail lines
        g.setColor(new Color(20, 30, 50));
        g.setStroke(new BasicStroke(0.5f));
        // NW block
        g.drawRect(12, 12, cx - HALF - 24, cy - HALF - 24);
        g.drawRect(cx - HALF - 36, 12, 20, cy - HALF - 24);
        // NE block
        g.drawRect(cx + HALF + 12, 12, cachedW - cx - HALF - 24, cy - HALF - 24);
        // SW block
        g.drawRect(12, cy + HALF + 12, cx - HALF - 24, cachedH - cy - HALF - 24);
        // SE block
        g.drawRect(cx + HALF + 12, cy + HALF + 12, cachedW - cx - HALF - 24, cachedH - cy - HALF - 24);

        // Asphalt roads
        Color asphalt = new Color(26, 32, 42);
        g.setColor(asphalt);
        g.fillRect(cx - HALF, 0, ROAD, cachedH);
        g.fillRect(0, cy - HALF, cachedW, ROAD);

        // Intersection box (slightly lighter)
        g.setColor(new Color(32, 40, 52));
        g.fillRect(cx - HALF, cy - HALF, ROAD, ROAD);

        // Lane markings (dashed yellow centre lines)
        float[] dash = {20f, 14f};
        g.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, dash, 0));
        g.setColor(new Color(200, 175, 50, 150));
        g.drawLine(cx, 0, cx, cy - HALF);
        g.drawLine(cx, cy + HALF, cx, cachedH);
        g.drawLine(0, cy, cx - HALF, cy);
        g.drawLine(cx + HALF, cy, cachedW, cy);

        // White edge lane lines
        g.setStroke(new BasicStroke(1f));
        g.setColor(new Color(180, 185, 195, 80));
        int q = ROAD / 4;
        g.drawLine(cx - q, 0, cx - q, cy - HALF);
        g.drawLine(cx + q, 0, cx + q, cy - HALF);
        g.drawLine(cx - q, cy + HALF, cx - q, cachedH);
        g.drawLine(cx + q, cy + HALF, cx + q, cachedH);
        g.drawLine(0, cy - q, cx - HALF, cy - q);
        g.drawLine(0, cy + q, cx - HALF, cy + q);
        g.drawLine(cx + HALF, cy - q, cachedW, cy - q);
        g.drawLine(cx + HALF, cy + q, cachedW, cy + q);

        // Curb borders
        g.setStroke(new BasicStroke(3f));
        g.setColor(new Color(55, 70, 95));
        // Top curbs
        g.drawLine(cx - HALF, 0, cx - HALF, cy - HALF);
        g.drawLine(cx + HALF, 0, cx + HALF, cy - HALF);
        // Bottom curbs
        g.drawLine(cx - HALF, cy + HALF, cx - HALF, cachedH);
        g.drawLine(cx + HALF, cy + HALF, cx + HALF, cachedH);
        // Left curbs
        g.drawLine(0, cy - HALF, cx - HALF, cy - HALF);
        g.drawLine(0, cy + HALF, cx - HALF, cy + HALF);
        // Right curbs
        g.drawLine(cx + HALF, cy - HALF, cachedW, cy - HALF);
        g.drawLine(cx + HALF, cy + HALF, cachedW, cy + HALF);

        // Stop lines (thick white)
        g.setStroke(new BasicStroke(4f));
        g.setColor(new Color(210, 215, 220, 200));
        g.drawLine(cx - HALF, cy - HALF - 2, cx + HALF, cy - HALF - 2);
        g.drawLine(cx - HALF, cy + HALF + 2, cx + HALF, cy + HALF + 2);
        g.drawLine(cx - HALF - 2, cy - HALF, cx - HALF - 2, cy + HALF);
        g.drawLine(cx + HALF + 2, cy - HALF, cx + HALF + 2, cy + HALF);

        // Zebra crossings
        drawZebra(g, cx, cy);

        g.dispose();
    }

    private void drawZebra(Graphics2D g, int cx, int cy) {
        g.setColor(new Color(200, 205, 210, 55));
        int sw = 7, sg = 5, n = 5;
        for (int i = 0; i < n; i++) {
            // North
            g.fillRect(cx - HALF + i * (sw + sg), cy - HALF - 20, sw, 18);
            // South
            g.fillRect(cx - HALF + i * (sw + sg), cy + HALF + 2,  sw, 18);
            // West
            g.fillRect(cx - HALF - 20, cy - HALF + i * (sw + sg), 18, sw);
            // East
            g.fillRect(cx + HALF + 2,  cy - HALF + i * (sw + sg), 18, sw);
        }
    }

    // ── Traffic light heads ───────────────────────────────────────────────────
    private void drawTrafficLights(Graphics2D g2, int cx, int cy) {
        drawSignalPole(g2, inter.lights.get(Car.Direction.NORTH), cx + HALF + 10, cy - HALF - 52);
        drawSignalPole(g2, inter.lights.get(Car.Direction.SOUTH), cx - HALF - 32, cy + HALF + 4);
        drawSignalPole(g2, inter.lights.get(Car.Direction.EAST),  cx + HALF + 4,  cy + HALF + 4);
        drawSignalPole(g2, inter.lights.get(Car.Direction.WEST),  cx - HALF - 32, cy - HALF - 52);
    }

    private void drawSignalPole(Graphics2D g2, TrafficLight tl, int x, int y) {
        // Pole
        g2.setColor(new Color(45, 55, 72));
        g2.fillRect(x + 8, y + 64, 5, 30);

        // Housing background
        g2.setColor(new Color(18, 22, 32));
        g2.fillRoundRect(x, y, 22, 64, 8, 8);
        g2.setColor(new Color(38, 50, 68));
        g2.drawRoundRect(x, y, 22, 64, 8, 8);

        TrafficLight.Phase p = tl.getPhase();
        boolean red = p == TrafficLight.Phase.RED;
        boolean yel = p == TrafficLight.Phase.YELLOW;
        boolean grn = p == TrafficLight.Phase.GREEN;

        drawBulb(g2, x + 3, y + 4,  16, new Color(220, 35, 35),  red);
        drawBulb(g2, x + 3, y + 24, 16, new Color(225, 190, 0),  yel);
        drawBulb(g2, x + 3, y + 44, 16, new Color(25,  225, 100), grn);
    }

    private void drawBulb(Graphics2D g2, int x, int y, int d, Color col, boolean lit) {
        // Glow
        if (lit) {
            for (int r = d * 3; r > 0; r -= 4) {
                int alpha = (int)(50.0 * (1.0 - r / (double)(d * 3)));
                g2.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), alpha));
                g2.fillOval(x + d/2 - r, y + d/2 - r, r * 2, r * 2);
            }
        }
        // Body
        RadialGradientPaint bulb = new RadialGradientPaint(
            x + d * 0.35f, y + d * 0.3f, d * 0.8f,
            new float[]{0f, 1f},
            new Color[]{lit ? col.brighter() : col.darker().darker(), col.darker().darker()});
        g2.setPaint(bulb);
        g2.fillOval(x, y, d, d);
        g2.setColor(new Color(0, 0, 0, 80));
        g2.drawOval(x, y, d, d);
    }

    // ── Cars ──────────────────────────────────────────────────────────────────
    private void drawQueuedCars(Graphics2D g2, int cx, int cy) {
        int gap = 32;
        for (Car.Direction dir : Car.Direction.values()) {
            PriorityQueue<Car> q = new PriorityQueue<>(inter.queues.get(dir));
            List<Car> cars = new ArrayList<>();
            while (!q.isEmpty()) cars.add(q.poll());

            for (int i = 0; i < Math.min(cars.size(), 5); i++) {
                Car car = cars.get(i);
                float ix, iy, hdg;
                switch (dir) {
                    case NORTH -> { ix = cx - HALF/2f + 4;  iy = cy + HALF + 12 + i * gap; hdg = 270; }
                    case SOUTH -> { ix = cx + 4;             iy = cy - HALF - 14 - i * gap - Car.L; hdg = 90; }
                    case EAST  -> { ix = cx - HALF - 14 - i * gap - Car.L; iy = cy - HALF/2f + 4; hdg = 0; }
                    default    -> { ix = cx + HALF + 14 + i * gap;          iy = cy + 4; hdg = 180; }
                }
                renderCar(g2, car, ix, iy, hdg, false);
            }
        }
    }

    private void drawActiveCars(Graphics2D g2) {
        List<Car> snap = new ArrayList<>(inter.activeCars);
        List<Car> done = new ArrayList<>();

        for (Car car : snap) {
            float dx = car.targetX - car.x, dy = car.targetY - car.y;
            float dist = (float) Math.hypot(dx, dy);
            if (dist < 3f) { car.state = Car.CarState.PASSED; done.add(car); continue; }

            float spd = dist < 80 ? Math.max(0.9f, car.speed * (dist / 80f)) : car.speed;
            car.x += (dx / dist) * spd;
            car.y += (dy / dist) * spd;

            if (Math.random() < 0.25) {
                particles.add(new float[]{car.x, car.y,
                    (float)(Math.random()*2-1), (float)(Math.random()*-0.8f), 1f});
            }
            renderCar(g2, car, car.x, car.y, car.heading, true);
        }
        inter.activeCars.removeAll(done);
    }

    private void renderCar(Graphics2D g2, Car car, float x, float y, float heading, boolean moving) {
        AffineTransform old = g2.getTransform();
        g2.translate(x + Car.L / 2.0, y + Car.W / 2.0);
        g2.rotate(Math.toRadians(heading));

        int lh = Car.L / 2, wh = Car.W / 2;

        // Shadow
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fillRoundRect(-lh + 2, -wh + 2, Car.L, Car.W, 4, 4);

        // Body
        Color base = car.bodyColor();
        g2.setPaint(new GradientPaint(-lh, -wh, base.brighter(), -lh, wh, base.darker()));
        g2.fillRoundRect(-lh, -wh, Car.L, Car.W, 4, 4);

        // Roof
        g2.setColor(new Color(base.getRed(), base.getGreen(), base.getBlue(), 170));
        g2.fillRoundRect(-lh + 5, -wh + 2, Car.L - 10, Car.W - 4, 3, 3);

        // Windshield
        g2.setColor(new Color(150, 195, 230, 170));
        g2.fillRoundRect(-lh + 3, -wh + 2, 7, Car.W - 4, 2, 2);

        // Headlights
        g2.setColor(moving ? new Color(255, 255, 200, 230) : new Color(200, 200, 150, 90));
        g2.fillOval(-lh, -wh + 1, 4, 3); g2.fillOval(-lh, wh - 4, 4, 3);

        // Taillights
        g2.setColor(moving ? new Color(255, 55, 55, 200) : new Color(110, 25, 25, 110));
        g2.fillOval(lh - 4, -wh + 1, 4, 3); g2.fillOval(lh - 4, wh - 4, 4, 3);

        // Emergency vehicle markings
        if (car.type == Car.CarType.AMBULANCE) {
            g2.setColor(Color.WHITE);
            g2.setStroke(new BasicStroke(1.6f));
            g2.drawLine(-4, 0, 4, 0); g2.drawLine(0, -3, 0, 3);
            g2.setStroke(new BasicStroke(1f));
        } else if (car.type == Car.CarType.POLICE) {
            long t = System.currentTimeMillis();
            boolean flip = (t / 200) % 2 == 0;
            g2.setColor(flip ? new Color(0, 80, 255) : new Color(255, 0, 0));
            g2.fillRect(-5, -wh, 5, 2);
            g2.setColor(flip ? new Color(255, 0, 0) : new Color(0, 80, 255));
            g2.fillRect(0, -wh, 5, 2);
        } else if (car.type == Car.CarType.BUS) {
            g2.setColor(new Color(155, 205, 235, 130));
            for (int wi = -lh + 6; wi < lh - 6; wi += 6) {
                g2.fillRect(wi, -wh + 1, 4, 3); g2.fillRect(wi, wh - 4, 4, 3);
            }
        }

        g2.setPaint(base.darker().darker());
        g2.setStroke(new BasicStroke(0.8f));
        g2.drawRoundRect(-lh, -wh, Car.L, Car.W, 4, 4);
        g2.setStroke(new BasicStroke(1f));
        g2.setTransform(old);

        if (car.type != Car.CarType.NORMAL) {
            g2.setFont(new Font("Courier New", Font.BOLD, 9));
            g2.setColor(Color.WHITE);
            String lbl = car.type == Car.CarType.AMBULANCE ? "AMB" :
                         car.type == Car.CarType.POLICE    ? "POL" : "BUS";
            g2.drawString(lbl, x - 2, y - 3);
        }
    }

    // ── Particle exhaust ──────────────────────────────────────────────────────
    private void drawParticles(Graphics2D g2) {
        particles.removeIf(p -> p[4] <= 0);
        for (float[] p : new ArrayList<>(particles)) {
            p[0] += p[2]; p[1] += p[3]; p[4] -= 0.05f;
            int alpha = (int)(p[4] * 100);
            if (alpha > 0) {
                g2.setColor(new Color(140, 150, 165, alpha));
                g2.fillOval((int)p[0], (int)p[1], 3, 3);
            }
        }
    }

    // ── Signal timer arcs ─────────────────────────────────────────────────────
    private void drawSignalTimerArcs(Graphics2D g2, int cx, int cy) {
        for (Car.Direction dir : Car.Direction.values()) {
            TrafficLight tl = inter.lights.get(dir);
            if (!tl.isGreen()) continue;
            float prog = 1f - (inter.sliceRemainMs / (float) Intersection.TIME_SLICE_MS);
            prog = Math.max(0, Math.min(1, prog));
            int lx, ly;
            switch (dir) {
                case NORTH -> { lx = cx + HALF + 10; ly = cy - HALF - 52; }
                case SOUTH -> { lx = cx - HALF - 32; ly = cy + HALF + 4;  }
                case EAST  -> { lx = cx + HALF + 4;  ly = cy + HALF + 4;  }
                default    -> { lx = cx - HALF - 32; ly = cy - HALF - 52; }
            }
            g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(25, 220, 100, 55));
            g2.drawArc(lx - 5, ly - 5, 32, 74, 90, (int)(-360 * prog));
            g2.setStroke(new BasicStroke(1f));
        }
    }

    // ── HUD overlays ──────────────────────────────────────────────────────────
    private void drawHUD(Graphics2D g2, int cx, int cy) {
        // Direction labels
        g2.setFont(new Font("Courier New", Font.BOLD, 12));
        drawDirLabel(g2, "NORTH", cx, 16, inter.lights.get(Car.Direction.NORTH));
        drawDirLabel(g2, "SOUTH", cx, getHeight() - 4, inter.lights.get(Car.Direction.SOUTH));
        g2.setFont(new Font("Courier New", Font.BOLD, 10));
        drawDirLabel(g2, "WEST", 24, cy + 5, inter.lights.get(Car.Direction.WEST));
        drawDirLabel(g2, "EAST", getWidth() - 24, cy + 5, inter.lights.get(Car.Direction.EAST));

        // Queue badges
        g2.setFont(CityTrafficSimulator.FONT_TICKER);
        Car.Direction[] dirs = Car.Direction.values();
        int[][] badge = {{cx + HALF/2, 30}, {cx + HALF/2, getHeight() - 18},
                         {getWidth() - 48, cy - HALF/2 - 5}, {16, cy - HALF/2 - 5}};
        for (int i = 0; i < 4; i++) {
            int sz = inter.queues.get(dirs[i]).size();
            Color qc = sz > 5 ? CityTrafficSimulator.ACCENT_RED
                     : sz > 3 ? CityTrafficSimulator.ACCENT_AMBER
                     : CityTrafficSimulator.TEXT_MUTED;
            drawInfoBadge(g2, badge[i][0], badge[i][1], "Q:" + sz, qc);
        }

        // Scheduler mode (top-left)
        drawInfoBadge(g2, 14, 14, "SCHED: " + inter.schedMode,
            "PRIORITY".equals(inter.schedMode) ? CityTrafficSimulator.ACCENT_RED : CityTrafficSimulator.ACCENT_CYAN);
        drawInfoBadge(g2, 14, 34, "ACTIVE: " + inter.activeDir, CityTrafficSimulator.ACCENT_GREEN);

        // Counters (top-right)
        drawInfoBadge(g2, getWidth() - 150, 14, "SERVED: " + inter.totalServed.get(), CityTrafficSimulator.TEXT_PRIMARY);
        long avg = inter.totalServed.get() > 0 ? inter.totalWaitMs.get() / inter.totalServed.get() : 0;
        drawInfoBadge(g2, getWidth() - 150, 34, "AVG WAIT: " + avg + "ms", CityTrafficSimulator.TEXT_MUTED);
    }

    private void drawDirLabel(Graphics2D g2, String t, int x, int y, TrafficLight tl) {
        Color c = tl.isGreen() ? CityTrafficSimulator.ACCENT_GREEN : CityTrafficSimulator.TEXT_MUTED;
        g2.setColor(c);
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString(t, x - fm.stringWidth(t) / 2, y);
    }

    private void drawInfoBadge(Graphics2D g2, int x, int y, String text, Color col) {
        g2.setFont(CityTrafficSimulator.FONT_TICKER);
        FontMetrics fm = g2.getFontMetrics();
        int tw = fm.stringWidth(text);
        g2.setColor(new Color(8, 14, 26, 210));
        g2.fillRoundRect(x - 4, y - 13, tw + 12, 18, 4, 4);
        g2.setColor(new Color(col.getRed(), col.getGreen(), col.getBlue(), 70));
        g2.drawRoundRect(x - 4, y - 13, tw + 12, 18, 4, 4);
        g2.setColor(col);
        g2.drawString(text, x + 2, y);
    }
}

// =============================================================================
//  TelemetryPanel — real-time OS metrics dashboard
// =============================================================================
class TelemetryPanel extends JPanel {

    private final Intersection inter;
    private final int[]        servedPerDir  = new int[4];
    private final int[]        queueHistory  = new int[60];
    private int                histPtr       = 0;
    private final List<String> recentEvents  = new ArrayList<>();

    TelemetryPanel(Intersection inter) {
        this.inter = inter;
        setBackground(CityTrafficSimulator.BG_PANEL);
        setPreferredSize(new Dimension(400, 440));
        setBorder(BorderFactory.createMatteBorder(0, 1, 1, 0, new Color(28, 42, 68)));

        new javax.swing.Timer(500, e -> {
            int total = inter.queues.values().stream().mapToInt(PriorityQueue::size).sum();
            queueHistory[histPtr++ % 60] = total;
        }).start();
    }

    void onCarServed(Car car) {
        servedPerDir[car.direction.ordinal()]++;
        addEvent(String.format("%s #%d cleared  [wait %dms]", car.type, car.id, car.waitMs()));
    }

    void onCarArrived(Car car) {
        addEvent(String.format("%s #%d arrived  %s", car.type, car.id, car.direction));
    }

    private void addEvent(String e) {
        recentEvents.add(0, e);
        if (recentEvents.size() > 8) recentEvents.remove(recentEvents.size() - 1);
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int y = 0;
        y = sectionHdr(g2, "OS SCHEDULER TELEMETRY", y);
        y = drawSchedulerInfo(g2, y);
        y = sectionHdr(g2, "READY QUEUE MONITOR  [OS: per-direction run queues]", y + 2);
        y = drawQueueBars(g2, y);
        y = sectionHdr(g2, "TOTAL QUEUE DEPTH SPARKLINE  [last 30 seconds]", y + 2);
        y = drawSparkline(g2, y);
        y = sectionHdr(g2, "DIRECTION THROUGHPUT  [cars served]", y + 2);
        y = drawThroughputBars(g2, y);
        y = sectionHdr(g2, "RECENT EVENTS", y + 2);
        drawRecentEvents(g2, y);
    }

    private int sectionHdr(Graphics2D g2, String title, int y) {
        g2.setColor(new Color(16, 26, 46));
        g2.fillRect(0, y, getWidth(), 20);
        g2.setColor(new Color(40, 65, 105));
        g2.drawLine(0, y + 19, getWidth(), y + 19);
        g2.setFont(new Font("Courier New", Font.BOLD, 9));
        g2.setColor(CityTrafficSimulator.TEXT_MUTED);
        g2.drawString("▸ " + title, 10, y + 13);
        return y + 22;
    }

    private int drawSchedulerInfo(Graphics2D g2, int y0) {
        int y = y0 + 4, x = 12;
        g2.setFont(CityTrafficSimulator.FONT_MONO_SM);
        String[] keys = {"Algorithm", "Quantum  ", "Active   ", "Mode     ", "Served   ", "Emergency"};
        String[] vals = {
            "Round Robin + Preemptive Priority",
            Intersection.TIME_SLICE_MS + " ms",
            inter.activeDir,
            inter.schedMode,
            String.valueOf(inter.totalServed.get()),
            inter.emergencyCount.get() + " preemptions"
        };
        for (int i = 0; i < keys.length; i++) {
            g2.setColor(CityTrafficSimulator.TEXT_MUTED);
            g2.drawString(keys[i] + " :", x, y);
            Color vc = (i == 2 && !"—".equals(inter.activeDir)) ? CityTrafficSimulator.ACCENT_GREEN
                     : (i == 3 && "PRIORITY".equals(inter.schedMode)) ? CityTrafficSimulator.ACCENT_RED
                     : CityTrafficSimulator.TEXT_PRIMARY;
            g2.setColor(vc);
            g2.drawString(vals[i], x + 110, y);
            y += 16;
        }
        // Quantum progress bar
        if (inter.sliceRemainMs > 0) {
            float p = inter.sliceRemainMs / (float) Intersection.TIME_SLICE_MS;
            int bw = getWidth() - x * 2;
            g2.setColor(new Color(16, 28, 46));
            g2.fillRoundRect(x, y, bw, 8, 3, 3);
            g2.setPaint(new GradientPaint(x, y, CityTrafficSimulator.ACCENT_GREEN,
                x + (int)(bw * p), y, new Color(0, 150, 80)));
            g2.fillRoundRect(x, y, (int)(bw * p), 8, 3, 3);
            g2.setFont(new Font("Courier New", Font.PLAIN, 9));
            g2.setColor(CityTrafficSimulator.TEXT_MUTED);
            g2.drawString("QUANTUM: " + inter.sliceRemainMs + "ms remaining", x, y + 18);
            y += 22;
        }
        return y + 4;
    }

    private int drawQueueBars(Graphics2D g2, int y0) {
        Car.Direction[] dirs = Car.Direction.values();
        Color[] dc = {CityTrafficSimulator.ACCENT_CYAN, CityTrafficSimulator.ACCENT_GREEN,
                      new Color(170, 75, 240), CityTrafficSimulator.ACCENT_AMBER};
        int y = y0 + 2, bw = getWidth() - 80;

        for (int i = 0; i < 4; i++) {
            int sz = inter.queues.get(dirs[i]).size();
            Color c = sz > 5 ? CityTrafficSimulator.ACCENT_RED
                    : sz > 3 ? CityTrafficSimulator.ACCENT_AMBER : dc[i];

            g2.setFont(new Font("Courier New", Font.BOLD, 10));
            g2.setColor(inter.lights.get(dirs[i]).isGreen()
                ? CityTrafficSimulator.ACCENT_GREEN : CityTrafficSimulator.TEXT_MUTED);
            g2.drawString(dirs[i].name().substring(0, 1), 12, y + 11);

            // Track
            g2.setColor(new Color(12, 20, 36));
            g2.fillRoundRect(28, y, bw, 12, 3, 3);
            // Fill
            if (sz > 0) {
                int fw = sz * bw / 7;
                g2.setPaint(new GradientPaint(28, y, c, 28 + fw, y, c.darker()));
                g2.fillRoundRect(28, y, Math.min(fw, bw), 12, 3, 3);
            }
            // Ticks
            g2.setColor(new Color(8, 16, 30));
            for (int t = 1; t < 7; t++)
                g2.drawLine(28 + t * bw / 7, y, 28 + t * bw / 7, y + 12);

            g2.setColor(CityTrafficSimulator.TEXT_PRIMARY);
            g2.setFont(new Font("Courier New", Font.PLAIN, 10));
            g2.drawString(sz + " car" + (sz != 1 ? "s" : ""), 28 + bw + 4, y + 10);

            // Emergency indicator
            boolean hasE = inter.queues.get(dirs[i]).stream().anyMatch(c2 -> c2.priority() == 0);
            if (hasE) {
                g2.setColor(CityTrafficSimulator.ACCENT_RED);
                g2.setFont(new Font("Courier New", Font.BOLD, 10));
                g2.drawString("!", 28 + bw + 46, y + 10);
            }
            y += 18;
        }
        return y;
    }

    private int drawSparkline(Graphics2D g2, int y0) {
        int h = 44, pad = 12, w = getWidth() - pad * 2, y = y0 + 2;
        g2.setColor(new Color(10, 18, 32));
        g2.fillRect(pad, y, w, h);
        g2.setColor(new Color(20, 35, 58));
        g2.drawRect(pad, y, w, h);

        int max = 1;
        for (int v : queueHistory) max = Math.max(max, v);

        // Fill area
        g2.setColor(new Color(0, 180, 230, 18));
        int[] xs = new int[62], ys = new int[62];
        xs[0] = pad; ys[0] = y + h;
        for (int i = 0; i < 60; i++) {
            int idx = (histPtr + i) % 60;
            xs[i + 1] = pad + i * w / 59;
            ys[i + 1] = y + h - (int)((float)queueHistory[idx] / max * (h - 2));
        }
        xs[61] = pad + w; ys[61] = y + h;
        g2.fillPolygon(xs, ys, 62);

        // Line
        g2.setColor(CityTrafficSimulator.ACCENT_CYAN);
        g2.setStroke(new BasicStroke(1.5f));
        for (int i = 1; i < 60; i++) {
            int idx0 = (histPtr + i - 1) % 60, idx1 = (histPtr + i) % 60;
            int x0 = pad + (i-1) * w / 59, x1 = pad + i * w / 59;
            int y0i = y + h - (int)((float)queueHistory[idx0] / max * (h - 2));
            int y1i = y + h - (int)((float)queueHistory[idx1] / max * (h - 2));
            g2.drawLine(x0, y0i, x1, y1i);
        }
        g2.setStroke(new BasicStroke(1f));

        // Y-axis labels
        g2.setFont(new Font("Courier New", Font.PLAIN, 8));
        g2.setColor(CityTrafficSimulator.TEXT_MUTED);
        g2.drawString(String.valueOf(max), pad + 2, y + 9);
        g2.drawString("0", pad + 2, y + h - 2);
        return y + h + 4;
    }

    private int drawThroughputBars(Graphics2D g2, int y0) {
        String[] labels = {"N", "S", "E", "W"};
        Color[] cols = {CityTrafficSimulator.ACCENT_CYAN, CityTrafficSimulator.ACCENT_GREEN,
                        new Color(170, 75, 240), CityTrafficSimulator.ACCENT_AMBER};
        int total = Math.max(1, inter.totalServed.get());
        int y = y0 + 4, bw = getWidth() - 80;

        for (int i = 0; i < 4; i++) {
            int srv = servedPerDir[i];
            int fw  = (int)((float)srv / total * bw);
            g2.setFont(new Font("Courier New", Font.BOLD, 10));
            g2.setColor(CityTrafficSimulator.TEXT_MUTED);
            g2.drawString(labels[i], 12, y + 10);
            g2.setColor(new Color(12, 20, 36));
            g2.fillRoundRect(28, y, bw, 10, 2, 2);
            if (fw > 0) {
                g2.setPaint(new GradientPaint(28, y, cols[i], 28 + fw, y, cols[i].darker()));
                g2.fillRoundRect(28, y, fw, 10, 2, 2);
            }
            g2.setColor(CityTrafficSimulator.TEXT_PRIMARY);
            g2.setFont(new Font("Courier New", Font.PLAIN, 10));
            g2.drawString(srv + " cars", 28 + bw + 4, y + 10);
            y += 16;
        }
        return y + 2;
    }

    private void drawRecentEvents(Graphics2D g2, int y0) {
        int y = y0 + 4;
        g2.setFont(new Font("Courier New", Font.PLAIN, 10));
        for (int i = 0; i < Math.min(recentEvents.size(), 7); i++) {
            int brightness = Math.max(60, 180 - i * 18);
            g2.setColor(new Color(brightness - 20, brightness, brightness + 20));
            g2.drawString("›  " + recentEvents.get(i), 12, y);
            y += 14;
        }
    }
}

// =============================================================================
//  LogPanel — colour-coded event log
// =============================================================================
class LogPanel extends JPanel {

    private final JPanel     listPanel;
    private final JScrollPane scroll;

    LogPanel() {
        setLayout(new BorderLayout());
        setBackground(CityTrafficSimulator.BG_DEEP);
        setBorder(BorderFactory.createMatteBorder(1, 1, 0, 0, new Color(22, 36, 58)));

        JLabel hdr = new JLabel("  ▸ SYSTEM EVENT LOG  [OS Scheduler Activity]");
        hdr.setForeground(CityTrafficSimulator.TEXT_MUTED);
        hdr.setFont(new Font("Courier New", Font.BOLD, 10));
        hdr.setOpaque(true);
        hdr.setBackground(new Color(10, 16, 28));
        hdr.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        add(hdr, BorderLayout.NORTH);

        listPanel = new JPanel();
        listPanel.setLayout(new BoxLayout(listPanel, BoxLayout.Y_AXIS));
        listPanel.setBackground(CityTrafficSimulator.BG_DEEP);

        scroll = new JScrollPane(listPanel);
        scroll.setBorder(null);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        scroll.setBackground(CityTrafficSimulator.BG_DEEP);
        scroll.getViewport().setBackground(CityTrafficSimulator.BG_DEEP);
        add(scroll, BorderLayout.CENTER);
    }

    void append(String tag, String msg) {
        String time = new SimpleDateFormat("HH:mm:ss.SSS").format(new Date());
        SwingUtilities.invokeLater(() -> {
            JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
            row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
            row.setBackground(CityTrafficSimulator.BG_DEEP);
            row.setBorder(BorderFactory.createEmptyBorder(1, 6, 1, 0));

            JLabel tl = label(time, new Color(42, 58, 85), CityTrafficSimulator.FONT_MONO_SM);

            Color tc = tagColor(tag);
            JLabel tagl = new JLabel(" " + tag + " ");
            tagl.setFont(new Font("Courier New", Font.BOLD, 9));
            tagl.setForeground(tc);
            tagl.setOpaque(true);
            tagl.setBackground(new Color(tc.getRed()/8, tc.getGreen()/8, tc.getBlue()/8));
            tagl.setBorder(BorderFactory.createLineBorder(
                new Color(tc.getRed(), tc.getGreen(), tc.getBlue(), 90), 1));

            JLabel ml = label(msg, new Color(155, 170, 198), CityTrafficSimulator.FONT_MONO_SM);
            row.add(tl); row.add(tagl); row.add(ml);
            listPanel.add(row);

            if (listPanel.getComponentCount() > 250) listPanel.remove(0);
            listPanel.revalidate();
            SwingUtilities.invokeLater(() ->
                scroll.getVerticalScrollBar().setValue(scroll.getVerticalScrollBar().getMaximum()));
        });
    }

    private JLabel label(String t, Color c, Font f) {
        JLabel l = new JLabel(t);
        l.setForeground(c); l.setFont(f);
        return l;
    }

    void clear() {
        SwingUtilities.invokeLater(() -> {
            listPanel.removeAll();
            listPanel.revalidate();
            listPanel.repaint();
        });
    }

    private Color tagColor(String tag) {
        return switch (tag) {
            case "PRIORITY"  -> CityTrafficSimulator.ACCENT_RED;
            case "SCHED"     -> CityTrafficSimulator.ACCENT_CYAN;
            case "DISPATCH"  -> CityTrafficSimulator.ACCENT_GREEN;
            case "EMERGENCY" -> new Color(255, 135, 0);
            case "ARRIVE"    -> new Color(130, 90, 215);
            case "SYS"       -> new Color(80, 100, 140);
            default          -> CityTrafficSimulator.TEXT_MUTED;
        };
    }
}

// =============================================================================
//  StatusBar — bottom HUD
// =============================================================================
class StatusBar extends JPanel {

    private final JLabel timeLabel, dirLabel, alertLabel;
    private javax.swing.Timer alertTimer;

    StatusBar() {
        setLayout(new BorderLayout());
        setBackground(new Color(7, 11, 20));
        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, new Color(0, 110, 150, 55)),
            BorderFactory.createEmptyBorder(5, 16, 5, 16)));

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        left.setOpaque(false);
        timeLabel  = sl("--:--:--", CityTrafficSimulator.TEXT_MUTED);
        dirLabel   = sl("ACTIVE: —", CityTrafficSimulator.TEXT_MUTED);
        alertLabel = sl("", CityTrafficSimulator.ACCENT_RED);

        left.add(sl("⬡ SCTCS v2.0", new Color(0, 150, 190)));
        left.add(vSep()); left.add(timeLabel);
        left.add(vSep()); left.add(dirLabel);
        left.add(vSep()); left.add(alertLabel);
        add(left, BorderLayout.WEST);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(sl("OS Concepts: Threads  •  Semaphore / Mutex  •  Round Robin  •  Priority Scheduling",
            new Color(35, 55, 88)));
        add(right, BorderLayout.EAST);
    }

    void tick() { timeLabel.setText(new SimpleDateFormat("HH:mm:ss").format(new Date())); }

    void setActiveDir(String dir, String mode) {
        SwingUtilities.invokeLater(() ->
            dirLabel.setText("ACTIVE: " + dir + "  [" + mode + "]"));
    }

    void flashAlert(String msg) {
        SwingUtilities.invokeLater(() -> {
            alertLabel.setText("⚠  " + msg);
            if (alertTimer != null) alertTimer.stop();
            alertTimer = new javax.swing.Timer(5000, e -> alertLabel.setText(""));
            alertTimer.setRepeats(false);
            alertTimer.start();
        });
    }

    private JLabel sl(String t, Color c) {
        JLabel l = new JLabel(t);
        l.setForeground(c);
        l.setFont(CityTrafficSimulator.FONT_TICKER);
        return l;
    }

    private Component vSep() {
        JLabel l = new JLabel("│");
        l.setForeground(new Color(25, 40, 62));
        l.setFont(CityTrafficSimulator.FONT_TICKER);
        return l;
    }
}
