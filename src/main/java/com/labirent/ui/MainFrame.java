package com.labirent.ui;

import com.labirent.ai.AlgorithmType;
import com.labirent.ai.Pathfinder;
import com.labirent.ai.SearchResult;
import com.labirent.model.Direction;
import com.labirent.model.GameEngine;
import com.labirent.model.GameMode;
import com.labirent.model.Maze;
import com.labirent.model.PlayerState;
import com.labirent.model.Position;
import com.labirent.network.GameClient;
import com.labirent.network.GameServer;
import com.labirent.network.NetworkProtocol;
import com.labirent.network.NetworkUtils;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.IOException;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Modern koyu slate tasarımlı ana Java Swing masaüstü penceresi.
 * 3 Oyun Modu (canlı arama yaparken hareket eden AI faresi, Kullanıcı, TCP Soket Çoklu Oyuncu) ve Hamle Modu.
 */
public class MainFrame extends JFrame {

    private static final AtomicInteger OPEN_WINDOWS = new AtomicInteger(0);

    private enum AiPhase {
        IDLE,
        SEARCHING,
        TRANSITION_TO_OPTIMAL,
        RUNNING_OPTIMAL,
        FINISHED
    }

    private GameMode currentMode = GameMode.SINGLE_PLAYER;
    private Maze currentMaze;
    private GameEngine engine;

    // Üst sekme butonları
    private final ModernUI.ModernButton tabAiBtn;
    private final ModernUI.ModernButton tabSingleBtn;
    private final ModernUI.ModernButton tabMultiBtn;
    private final JComboBox<Maze.Preset> presetCombo;
    private final ModernUI.ModernButton newRandomBtn;
    private final JCheckBox soundCheck;

    // Orta alan
    private final ModernUI.RoundedPanel statusPill;
    private final JLabel statusBanner;
    private final MazePanel mazePanel;
    private final MoveSliderBar moveSliderBar;

    // KPI Kartları ve Hamle Modu
    private final JLabel p1MovesValue;
    private final JLabel secondTileCaption;
    private final JLabel secondTileValue;
    private final JLabel optimalMovesValue;
    private final JLabel timerValue;
    private final JCheckBox moveLimitCheck;
    private final JSpinner moveLimitSpinner;

    // Sağ mod kartları
    private final CardLayout rightCardLayout = new CardLayout();
    private final JPanel rightCardsPanel = new JPanel(rightCardLayout);

    // AI Modu kontrolleri
    private final JComboBox<AlgorithmType> algoCombo;
    private final JSlider aiSpeedSlider;
    private final JCheckBox showSearchCheck;
    private final JCheckBox replayOptimalCheck;
    private final ModernUI.ModernButton aiStartBtn;
    private final ModernUI.ModernButton aiPauseBtn;
    private final ModernUI.ModernButton aiStepBtn;
    private final ModernUI.ModernButton aiResetBtn;
    private final JLabel aiVisitedLabel;
    private final JLabel aiPathLenLabel;
    private final JLabel aiStatusLabel;

    // Tek Oyuncu kontrolleri
    private final ModernUI.ModernButton hintBtn;
    private final ModernUI.ModernButton singleResetBtn;

    // Çoklu Oyuncu (Soket) kontrolleri
    private final JTextField playerNameField;
    private final JTextField hostIpField;
    private final JTextField portField;
    private final JCheckBox turnBasedCheck;
    private final ModernUI.ModernButton hostServerBtn;
    private final ModernUI.ModernButton joinServerBtn;
    private final ModernUI.ModernButton openSecondWindowBtn;
    private final ModernUI.ModernButton rematchBtn;
    private final ModernUI.ModernButton applyHostMazeBtn;
    private final ModernUI.ModernButton disconnectBtn;
    private final JLabel netRoleLabel;
    private final JLabel netStatusLabel;
    private final JTextArea netLogArea;
    private final JTextField chatInputField;
    private final ModernUI.ModernButton chatSendBtn;

    // AI canlı arama ve animasyon durumu
    private Timer aiTimer;
    private Timer transitionTimer;
    private SearchResult activeSearch;
    private AiPhase aiPhase = AiPhase.IDLE;
    private int aiWalkIndex = 0;
    private int aiPathIndex = 1;
    private boolean aiPaused = false;
    private final Set<Position> aiDisplayedVisited = new LinkedHashSet<>();

    private Timer elapsedTimer;
    private long startTimeMs = 0;
    private boolean roundActive = false;

    // Ağ durumu
    private GameServer gameServer;
    private GameClient gameClient;
    private int localNetPlayerId = -1;
    private boolean netRoundDialogShown = false;

    public MainFrame() {
        this("Oyuncu 1", GameMode.SINGLE_PLAYER, "127.0.0.1", 5555);
    }

    public MainFrame(String defaultPlayerName, GameMode initialMode, String initialHost, int initialPort) {
        super("Maze Runner: Fare & Peynir");
        OPEN_WINDOWS.incrementAndGet();

        this.currentMaze = Maze.fromPreset(Maze.Preset.KLASIK);
        this.engine = new GameEngine(currentMaze, false);

        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setMinimumSize(new Dimension(1140, 790));
        setLayout(new BorderLayout(0, 0));
        getContentPane().setBackground(ModernUI.BG_APP);

        // ==================== MODERN ÜST BAŞLIK ====================
        JPanel topBar = new JPanel(new BorderLayout(12, 0));
        topBar.setBackground(ModernUI.BG_HEADER);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, ModernUI.BORDER_SUBTLE),
                new EmptyBorder(10, 18, 10, 18)
        ));

        // Sol logo + başlık
        JPanel brandBox = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        brandBox.setOpaque(false);
        ModernUI.RoundedPanel logoBadge = new ModernUI.RoundedPanel(10, ModernUI.ACCENT_CYAN_DARK, ModernUI.ACCENT_CYAN);
        logoBadge.setLayout(new BorderLayout());
        logoBadge.setPreferredSize(new Dimension(32, 32));
        JLabel badgeTxt = new JLabel("M", SwingConstants.CENTER);
        badgeTxt.setForeground(Color.WHITE);
        badgeTxt.setFont(new Font("SansSerif", Font.BOLD, 16));
        logoBadge.add(badgeTxt, BorderLayout.CENTER);

        JPanel titleStack = new JPanel(new GridLayout(2, 1, 0, 0));
        titleStack.setOpaque(false);
        JLabel titleLbl = new JLabel("Maze Runner");
        titleLbl.setForeground(ModernUI.TEXT_PRIMARY);
        titleLbl.setFont(new Font("SansSerif", Font.BOLD, 15));
        JLabel subTitleLbl = new JLabel("Fare & Peynir  |  AI & TCP Soket");
        subTitleLbl.setForeground(ModernUI.TEXT_SECONDARY);
        subTitleLbl.setFont(new Font("SansSerif", Font.PLAIN, 10));
        titleStack.add(titleLbl);
        titleStack.add(subTitleLbl);

        brandBox.add(logoBadge);
        brandBox.add(titleStack);
        topBar.add(brandBox, BorderLayout.WEST);

        // Orta: 3 Modern Mod Sekmesi (Pill Tabs)
        JPanel modeTabsWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 6, 2));
        modeTabsWrap.setOpaque(false);
        tabAiBtn = ModernUI.tabButton("Bilgisayar (AI)");
        tabSingleBtn = ModernUI.tabButton("Kullanıcı");
        tabMultiBtn = ModernUI.tabButton("Çoklu (Soket)");
        modeTabsWrap.add(tabAiBtn);
        modeTabsWrap.add(tabSingleBtn);
        modeTabsWrap.add(tabMultiBtn);
        topBar.add(modeTabsWrap, BorderLayout.CENTER);

        // Sağ: Harita seçici + Rastgele + Ses
        JPanel rightTop = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 2));
        rightTop.setOpaque(false);
        presetCombo = new JComboBox<>(Maze.Preset.values());
        ModernUI.styleComboBox(presetCombo);
        presetCombo.setPreferredSize(new Dimension(215, 32));

        newRandomBtn = ModernUI.secondaryButton("Rastgele");
        newRandomBtn.setBorder(new EmptyBorder(6, 10, 6, 10));

        soundCheck = new JCheckBox("Ses", true);
        ModernUI.styleCheckBox(soundCheck);

        rightTop.add(presetCombo);
        rightTop.add(newRandomBtn);
        rightTop.add(soundCheck);
        topBar.add(rightTop, BorderLayout.EAST);
        add(topBar, BorderLayout.NORTH);

        // ==================== ORTA ALAN (LABİRENT + HAMLE ÇUBUĞU) ====================
        JPanel centerWrap = new JPanel(new BorderLayout(0, 10));
        centerWrap.setBackground(ModernUI.BG_APP);
        centerWrap.setBorder(new EmptyBorder(12, 16, 14, 10));

        statusPill = new ModernUI.RoundedPanel(12, new Color(18, 36, 58), new Color(34, 82, 120));
        statusPill.setLayout(new BorderLayout());
        statusPill.setBorder(new EmptyBorder(9, 14, 9, 14));
        statusBanner = new JLabel("Peynire ulaşmak için yön tuşlarını veya WASD kullanın.", SwingConstants.CENTER);
        statusBanner.setForeground(new Color(186, 230, 253));
        statusBanner.setFont(new Font("SansSerif", Font.BOLD, 13));
        statusPill.add(statusBanner, BorderLayout.CENTER);
        centerWrap.add(statusPill, BorderLayout.NORTH);

        ModernUI.RoundedPanel mazeCard = new ModernUI.RoundedPanel(16, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        mazeCard.setLayout(new BorderLayout());
        mazeCard.setBorder(new EmptyBorder(6, 6, 6, 6));
        mazePanel = new MazePanel(engine);
        mazeCard.add(mazePanel, BorderLayout.CENTER);
        centerWrap.add(mazeCard, BorderLayout.CENTER);

        ModernUI.RoundedPanel sliderCard = new ModernUI.RoundedPanel(14, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        sliderCard.setLayout(new BorderLayout());
        sliderCard.setBorder(new EmptyBorder(6, 12, 4, 12));
        moveSliderBar = new MoveSliderBar();
        sliderCard.add(moveSliderBar, BorderLayout.CENTER);
        centerWrap.add(sliderCard, BorderLayout.SOUTH);

        add(centerWrap, BorderLayout.CENTER);

        // ==================== SAĞ MODERN KONTROL PANELİ ====================
        JPanel rightPanel = new JPanel(new BorderLayout(0, 10));
        rightPanel.setBackground(ModernUI.BG_APP);
        rightPanel.setPreferredSize(new Dimension(350, 620));
        rightPanel.setBorder(new EmptyBorder(12, 4, 14, 16));

        // 1. KPI & Hamle Modu Kartı
        ModernUI.RoundedPanel moveStatsCard = new ModernUI.RoundedPanel(16, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        moveStatsCard.setLayout(new GridBagLayout());
        moveStatsCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        GridBagConstraints gc = new GridBagConstraints();
        gc.gridx = 0;
        gc.weightx = 1.0;
        gc.fill = GridBagConstraints.HORIZONTAL;
        gc.anchor = GridBagConstraints.NORTHWEST;

        gc.gridy = 0;
        gc.insets = new Insets(0, 0, 8, 0);
        moveStatsCard.add(ModernUI.sectionTitle("Hamle Modu & İstatistikler"), gc);

        JPanel kpiGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        kpiGrid.setOpaque(false);
        p1MovesValue = new JLabel("0");
        secondTileValue = new JLabel("0");
        optimalMovesValue = new JLabel("16");
        timerValue = new JLabel("00:00");

        ModernUI.RoundedPanel tile1 = ModernUI.createMetricTile("HAMLE (O1)", p1MovesValue, ModernUI.ACCENT_CYAN);
        ModernUI.RoundedPanel tile2 = new ModernUI.RoundedPanel(10, ModernUI.BG_INPUT, ModernUI.BORDER_SUBTLE);
        tile2.setLayout(new BorderLayout(0, 2));
        tile2.setBorder(new EmptyBorder(7, 10, 7, 10));
        secondTileCaption = new JLabel("KEŞİF / O2");
        secondTileCaption.setFont(new Font("SansSerif", Font.BOLD, 10));
        secondTileCaption.setForeground(ModernUI.TEXT_SECONDARY);
        secondTileValue.setFont(new Font("SansSerif", Font.BOLD, 16));
        secondTileValue.setForeground(ModernUI.ACCENT_ROSE);
        tile2.add(secondTileCaption, BorderLayout.NORTH);
        tile2.add(secondTileValue, BorderLayout.CENTER);

        ModernUI.RoundedPanel tile3 = ModernUI.createMetricTile("EN KISA YOL (BFS)", optimalMovesValue, ModernUI.ACCENT_AMBER);
        ModernUI.RoundedPanel tile4 = ModernUI.createMetricTile("GEÇEN SÜRE", timerValue, ModernUI.ACCENT_EMERALD);

        kpiGrid.add(tile1);
        kpiGrid.add(tile2);
        kpiGrid.add(tile3);
        kpiGrid.add(tile4);
        gc.gridy = 1;
        gc.insets = new Insets(0, 0, 10, 0);
        moveStatsCard.add(kpiGrid, gc);

        moveLimitCheck = new JCheckBox("Sınırlı Hamle Modu Aktif");
        ModernUI.styleCheckBox(moveLimitCheck);
        moveLimitCheck.setFont(new Font("SansSerif", Font.BOLD, 12));
        gc.gridy = 2;
        gc.insets = new Insets(0, 0, 6, 0);
        moveStatsCard.add(moveLimitCheck, gc);

        JPanel limitRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        limitRow.setOpaque(false);
        limitRow.add(ModernUI.fieldLabel("Limit:"));
        moveLimitSpinner = new JSpinner(new SpinnerNumberModel(35, 5, 300, 1));
        ModernUI.styleSpinner(moveLimitSpinner);
        moveLimitSpinner.setEnabled(false);
        ModernUI.ModernButton autoLimitBtn = ModernUI.secondaryButton("Önerilen");
        autoLimitBtn.setBorder(new EmptyBorder(5, 10, 5, 10));
        autoLimitBtn.addActionListener(e -> applyRecommendedMoveLimit());
        limitRow.add(moveLimitSpinner);
        limitRow.add(autoLimitBtn);
        gc.gridy = 3;
        gc.insets = new Insets(0, 0, 8, 0);
        moveStatsCard.add(limitRow, gc);

        JLabel legendLbl = new JLabel("<html><font color='#e67652'>■</font> <font color='#94a3b8'>Duvar</font> &nbsp;&nbsp; "
                + "<font color='#fbbf24'>▲</font> <font color='#94a3b8'>Peynir (Hedef)</font></html>");
        legendLbl.setFont(new Font("SansSerif", Font.PLAIN, 11));
        gc.gridy = 4;
        gc.insets = new Insets(0, 0, 0, 0);
        moveStatsCard.add(legendLbl, gc);

        rightPanel.add(moveStatsCard, BorderLayout.NORTH);

        // 2. Mod Kartları
        // --- KART A: BİLGİSAYAR (AI) ---
        ModernUI.RoundedPanel aiCard = new ModernUI.RoundedPanel(16, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        aiCard.setLayout(new GridBagLayout());
        aiCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        GridBagConstraints ag = new GridBagConstraints();
        ag.gridx = 0;
        ag.weightx = 1.0;
        ag.fill = GridBagConstraints.HORIZONTAL;
        ag.anchor = GridBagConstraints.NORTHWEST;
        ag.insets = new Insets(4, 0, 4, 0);

        ag.gridy = 0;
        aiCard.add(ModernUI.sectionTitle("Bilgisayar Peyniri Bulsun (Canlı AI)"), ag);

        JPanel algoRow = new JPanel(new BorderLayout(8, 0));
        algoRow.setOpaque(false);
        algoRow.add(ModernUI.fieldLabel("Algoritma:"), BorderLayout.WEST);
        algoCombo = new JComboBox<>(AlgorithmType.values());
        ModernUI.styleComboBox(algoCombo);
        algoRow.add(algoCombo, BorderLayout.CENTER);
        ag.gridy = 1;
        ag.insets = new Insets(8, 0, 6, 0);
        aiCard.add(algoRow, ag);

        JLabel speedLbl = ModernUI.fieldLabel("Arama & Hareket Hızı (Yavaş — Hızlı):");
        ag.gridy = 2;
        ag.insets = new Insets(4, 0, 0, 0);
        aiCard.add(speedLbl, ag);

        aiSpeedSlider = new JSlider(1, 10, 6);
        aiSpeedSlider.setOpaque(false);
        aiSpeedSlider.setMajorTickSpacing(3);
        aiSpeedSlider.setPaintTicks(true);
        aiSpeedSlider.setFocusable(false);
        ag.gridy = 3;
        ag.insets = new Insets(0, 0, 4, 0);
        aiCard.add(aiSpeedSlider, ag);

        showSearchCheck = new JCheckBox("Aranan Hücreleri & Aktif Dalı Göster", true);
        ModernUI.styleCheckBox(showSearchCheck);
        ag.gridy = 4;
        ag.insets = new Insets(2, 0, 2, 0);
        aiCard.add(showSearchCheck, ag);

        replayOptimalCheck = new JCheckBox("Peynir Bulununca En Kısa Yolu Koş", true);
        ModernUI.styleCheckBox(replayOptimalCheck);
        ag.gridy = 5;
        ag.insets = new Insets(0, 0, 8, 0);
        aiCard.add(replayOptimalCheck, ag);

        JPanel aiBtnGrid = new JPanel(new GridLayout(2, 2, 8, 8));
        aiBtnGrid.setOpaque(false);
        aiStartBtn = ModernUI.emeraldButton("Başlat");
        aiPauseBtn = ModernUI.secondaryButton("Duraklat");
        aiStepBtn = ModernUI.primaryButton("Adım Adım");
        aiResetBtn = ModernUI.secondaryButton("Sıfırla");
        aiPauseBtn.setEnabled(false);
        aiBtnGrid.add(aiStartBtn);
        aiBtnGrid.add(aiPauseBtn);
        aiBtnGrid.add(aiStepBtn);
        aiBtnGrid.add(aiResetBtn);
        ag.gridy = 6;
        ag.insets = new Insets(2, 0, 10, 0);
        aiCard.add(aiBtnGrid, ag);

        ModernUI.RoundedPanel aiInfoBox = new ModernUI.RoundedPanel(10, ModernUI.BG_INPUT, ModernUI.BORDER_SUBTLE);
        aiInfoBox.setLayout(new GridLayout(3, 1, 0, 4));
        aiInfoBox.setBorder(new EmptyBorder(8, 10, 8, 10));
        aiVisitedLabel = ModernUI.fieldLabel("Keşfedilen Hücre: 0");
        aiPathLenLabel = ModernUI.fieldLabel("Çözüm Yolu: -");
        aiStatusLabel = new JLabel("Durum: Hazır — Fare aramaya bekliyor");
        aiStatusLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        aiStatusLabel.setForeground(ModernUI.ACCENT_CYAN);
        aiInfoBox.add(aiVisitedLabel);
        aiInfoBox.add(aiPathLenLabel);
        aiInfoBox.add(aiStatusLabel);
        ag.gridy = 7;
        ag.insets = new Insets(2, 0, 0, 0);
        aiCard.add(aiInfoBox, ag);

        ag.gridy = 8;
        ag.weighty = 1.0;
        aiCard.add(Box.createVerticalGlue(), ag);

        // --- KART B: TEK OYUNCU ---
        ModernUI.RoundedPanel singleCard = new ModernUI.RoundedPanel(16, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        singleCard.setLayout(new GridBagLayout());
        singleCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        GridBagConstraints sg = new GridBagConstraints();
        sg.gridx = 0;
        sg.weightx = 1.0;
        sg.fill = GridBagConstraints.HORIZONTAL;
        sg.anchor = GridBagConstraints.NORTHWEST;

        sg.gridy = 0;
        sg.insets = new Insets(0, 0, 8, 0);
        singleCard.add(ModernUI.sectionTitle("Kullanıcı Peyniri Bulsun"), sg);

        JLabel guideLbl = new JLabel("<html><body style='width: 225px; color: #94a3b8'>Fareyi hareket ettirmek için <b style='color:#f1f5f9'>Ok Tuşları</b> veya <b style='color:#f1f5f9'>W / A / S / D</b> tuşlarını, ya da aşağıdaki yön butonlarını kullanın.</body></html>");
        guideLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        sg.gridy = 1;
        sg.insets = new Insets(0, 0, 12, 0);
        singleCard.add(guideLbl, sg);

        JPanel dpadWrap = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        dpadWrap.setOpaque(false);
        JPanel dpad = new JPanel(new GridLayout(3, 3, 8, 8));
        dpad.setOpaque(false);
        dpad.setPreferredSize(new Dimension(196, 142));
        dpad.add(new JLabel());
        dpad.add(createDpadButton("▲", Direction.UP));
        dpad.add(new JLabel());
        dpad.add(createDpadButton("◄", Direction.LEFT));
        dpad.add(createDpadButton("▼", Direction.DOWN));
        dpad.add(createDpadButton("►", Direction.RIGHT));
        dpad.add(new JLabel());
        dpad.add(new JLabel());
        dpad.add(new JLabel());
        dpadWrap.add(dpad);
        sg.gridy = 2;
        sg.insets = new Insets(4, 0, 14, 0);
        singleCard.add(dpadWrap, sg);

        JPanel singleBtns = new JPanel(new GridLayout(1, 2, 8, 0));
        singleBtns.setOpaque(false);
        hintBtn = ModernUI.primaryButton("İpucu (BFS)");
        singleResetBtn = ModernUI.secondaryButton("Baştan Başla");
        singleBtns.add(hintBtn);
        singleBtns.add(singleResetBtn);
        sg.gridy = 3;
        sg.insets = new Insets(0, 0, 0, 0);
        singleCard.add(singleBtns, sg);

        sg.gridy = 4;
        sg.weighty = 1.0;
        singleCard.add(Box.createVerticalGlue(), sg);

        // --- KART C: ÇOKLU OYUNCU (SOKET) ---
        ModernUI.RoundedPanel multiCard = new ModernUI.RoundedPanel(16, ModernUI.BG_CARD, ModernUI.BORDER_SUBTLE);
        multiCard.setLayout(new BorderLayout(0, 8));
        multiCard.setBorder(new EmptyBorder(12, 14, 12, 14));

        JPanel netForm = new JPanel(new GridBagLayout());
        netForm.setOpaque(false);
        GridBagConstraints ng = new GridBagConstraints();
        ng.insets = new Insets(2, 2, 2, 2);
        ng.fill = GridBagConstraints.HORIZONTAL;

        playerNameField = new JTextField(defaultPlayerName);
        hostIpField = new JTextField(initialHost);
        portField = new JTextField(Integer.toString(initialPort));
        ModernUI.styleTextField(playerNameField);
        ModernUI.styleTextField(hostIpField);
        ModernUI.styleTextField(portField);

        turnBasedCheck = new JCheckBox("Sıra Tabanlı Hamle (Kapalıysa Yarış)");
        ModernUI.styleCheckBox(turnBasedCheck);
        turnBasedCheck.setFont(new Font("SansSerif", Font.PLAIN, 11));

        ng.gridx = 0; ng.gridy = 0; ng.gridwidth = 2;
        netForm.add(ModernUI.sectionTitle("Çoklu Kullanıcı (TCP Soket)"), ng);

        JLabel lanIpLabel = new JLabel("Yerel Ağ (LAN) IP: " + NetworkUtils.getPrimaryLocalIp());
        lanIpLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        lanIpLabel.setForeground(ModernUI.ACCENT_EMERALD);
        ng.gridy = 1;
        netForm.add(lanIpLabel, ng);

        ng.gridwidth = 1; ng.gridy = 2; ng.gridx = 0; ng.weightx = 0.34;
        netForm.add(ModernUI.fieldLabel("Oyuncu:"), ng);
        ng.gridx = 1; ng.weightx = 0.66;
        netForm.add(playerNameField, ng);

        ng.gridy = 3; ng.gridx = 0; ng.weightx = 0.34;
        netForm.add(ModernUI.fieldLabel("Sunucu IP:"), ng);
        ng.gridx = 1; ng.weightx = 0.66;
        netForm.add(hostIpField, ng);

        ng.gridy = 4; ng.gridx = 0; ng.weightx = 0.34;
        netForm.add(ModernUI.fieldLabel("Port:"), ng);
        ng.gridx = 1; ng.weightx = 0.66;
        netForm.add(portField, ng);

        ng.gridy = 5; ng.gridx = 0; ng.gridwidth = 2;
        netForm.add(turnBasedCheck, ng);

        JPanel connectBtns = new JPanel(new GridLayout(2, 2, 5, 5));
        connectBtns.setOpaque(false);
        hostServerBtn = ModernUI.emeraldButton("Sunucu Kur");
        joinServerBtn = ModernUI.primaryButton("Oyuna Katıl");
        openSecondWindowBtn = ModernUI.secondaryButton("2. Pencere Aç");
        disconnectBtn = ModernUI.dangerButton("Bağlantıyı Kes");
        EmptyBorder compactBtnPad = new EmptyBorder(6, 8, 6, 8);
        hostServerBtn.setBorder(compactBtnPad);
        joinServerBtn.setBorder(compactBtnPad);
        openSecondWindowBtn.setBorder(compactBtnPad);
        disconnectBtn.setBorder(compactBtnPad);
        disconnectBtn.setEnabled(false);
        connectBtns.add(hostServerBtn);
        connectBtns.add(joinServerBtn);
        connectBtns.add(openSecondWindowBtn);
        connectBtns.add(disconnectBtn);
        ng.gridy = 6;
        netForm.add(connectBtns, ng);

        JPanel matchBtns = new JPanel(new GridLayout(1, 2, 5, 5));
        matchBtns.setOpaque(false);
        rematchBtn = ModernUI.secondaryButton("Rövanş");
        applyHostMazeBtn = ModernUI.secondaryButton("Harita Uygula");
        rematchBtn.setBorder(compactBtnPad);
        applyHostMazeBtn.setBorder(compactBtnPad);
        rematchBtn.setEnabled(false);
        applyHostMazeBtn.setEnabled(false);
        matchBtns.add(rematchBtn);
        matchBtns.add(applyHostMazeBtn);
        ng.gridy = 7;
        netForm.add(matchBtns, ng);

        netRoleLabel = new JLabel("Rol: Bağlı değil");
        netRoleLabel.setFont(new Font("SansSerif", Font.BOLD, 11));
        netRoleLabel.setForeground(ModernUI.ACCENT_CYAN);
        netStatusLabel = ModernUI.fieldLabel("Durum: Bekleniyor");
        netStatusLabel.setFont(new Font("SansSerif", Font.PLAIN, 11));
        ng.gridy = 8;
        netForm.add(netRoleLabel, ng);
        ng.gridy = 9;
        netForm.add(netStatusLabel, ng);

        multiCard.add(netForm, BorderLayout.NORTH);

        netLogArea = new JTextArea(5, 20);
        netLogArea.setEditable(false);
        netLogArea.setLineWrap(true);
        netLogArea.setWrapStyleWord(true);
        netLogArea.setBackground(ModernUI.BG_INPUT);
        netLogArea.setForeground(ModernUI.TEXT_PRIMARY);
        netLogArea.setFont(new Font("Monospaced", Font.PLAIN, 11));
        netLogArea.setBorder(new EmptyBorder(6, 6, 6, 6));
        JScrollPane logScroll = new JScrollPane(netLogArea);
        logScroll.setPreferredSize(new Dimension(280, 95));
        logScroll.setMinimumSize(new Dimension(240, 75));
        logScroll.setBorder(BorderFactory.createLineBorder(ModernUI.BORDER_SUBTLE));
        logScroll.getViewport().setBackground(ModernUI.BG_INPUT);
        multiCard.add(logScroll, BorderLayout.CENTER);

        JPanel chatRow = new JPanel(new BorderLayout(6, 0));
        chatRow.setOpaque(false);
        chatInputField = new JTextField();
        ModernUI.styleTextField(chatInputField);
        chatSendBtn = ModernUI.primaryButton("Gönder");
        chatSendBtn.setBorder(new EmptyBorder(6, 10, 6, 10));
        chatSendBtn.setEnabled(false);
        chatRow.add(chatInputField, BorderLayout.CENTER);
        chatRow.add(chatSendBtn, BorderLayout.EAST);
        multiCard.add(chatRow, BorderLayout.SOUTH);

        rightCardsPanel.setOpaque(false);
        rightCardsPanel.add(aiCard, GameMode.COMPUTER_AI.name());
        rightCardsPanel.add(singleCard, GameMode.SINGLE_PLAYER.name());
        rightCardsPanel.add(multiCard, GameMode.MULTIPLAYER.name());
        rightPanel.add(rightCardsPanel, BorderLayout.CENTER);

        add(rightPanel, BorderLayout.EAST);

        moveSliderBar.setInteractive(false, null);

        bindEvents();
        bindKeyboardShortcuts();

        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                cleanupAll();
                if (OPEN_WINDOWS.decrementAndGet() <= 0) {
                    System.exit(0);
                }
            }
        });

        switchMode(initialMode);
        pack();
        setLocationRelativeTo(null);
    }

    private ModernUI.ModernButton createDpadButton(String symbol, Direction dir) {
        ModernUI.ModernButton b = ModernUI.secondaryButton(symbol);
        b.setFont(new Font("SansSerif", Font.BOLD, 17));
        b.setRadius(12);
        b.addActionListener(e -> handlePlayerMoveInput(dir));
        return b;
    }

    private void bindEvents() {
        tabAiBtn.addActionListener(e -> switchMode(GameMode.COMPUTER_AI));
        tabSingleBtn.addActionListener(e -> switchMode(GameMode.SINGLE_PLAYER));
        tabMultiBtn.addActionListener(e -> switchMode(GameMode.MULTIPLAYER));

        presetCombo.addActionListener(e -> {
            Maze.Preset preset = (Maze.Preset) presetCombo.getSelectedItem();
            if (preset != null) {
                loadMaze(Maze.fromPreset(preset));
            }
        });

        newRandomBtn.addActionListener(e -> {
            presetCombo.setSelectedItem(Maze.Preset.RASTGELE);
            loadMaze(Maze.generateRandom(13, 19, System.nanoTime()));
        });

        soundCheck.addActionListener(e -> SoundEffects.setEnabled(soundCheck.isSelected()));

        moveLimitCheck.addActionListener(e -> {
            boolean enabled = moveLimitCheck.isSelected();
            moveLimitSpinner.setEnabled(enabled);
            engine.setMoveLimitEnabled(enabled);
            engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
            updateMoveSliderAndHud();
        });

        moveLimitSpinner.addChangeListener(e -> {
            engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
            updateMoveSliderAndHud();
        });

        // AI kontrolleri
        aiStartBtn.addActionListener(e -> startAiSolver());
        aiPauseBtn.addActionListener(e -> toggleAiPause());
        aiStepBtn.addActionListener(e -> stepAiOnce());
        aiResetBtn.addActionListener(e -> resetLocalRound());
        aiSpeedSlider.addChangeListener(e -> {
            if (aiTimer != null) {
                aiTimer.setDelay(computeAiDelayMs());
            }
        });

        // Tek oyuncu kontrolleri
        hintBtn.addActionListener(e -> showSinglePlayerHint());
        singleResetBtn.addActionListener(e -> resetLocalRound());

        // Çoklu oyuncu kontrolleri
        hostServerBtn.addActionListener(e -> hostMultiplayerServer());
        joinServerBtn.addActionListener(e -> joinMultiplayerServer());
        openSecondWindowBtn.addActionListener(e -> openSecondTestWindow());
        disconnectBtn.addActionListener(e -> disconnectMultiplayer());
        rematchBtn.addActionListener(e -> {
            if (gameClient != null && gameClient.isConnected()) {
                gameClient.sendRematch();
            }
        });
        applyHostMazeBtn.addActionListener(e -> {
            if (gameServer != null && gameServer.isRunning()) {
                gameServer.updateMazeAndRestart(
                        currentMaze,
                        moveLimitCheck.isSelected(),
                        (Integer) moveLimitSpinner.getValue(),
                        turnBasedCheck.isSelected()
                );
            }
        });

        Runnable sendChat = () -> {
            String txt = chatInputField.getText().trim();
            if (!txt.isEmpty() && gameClient != null && gameClient.isConnected()) {
                gameClient.sendChat(txt);
                chatInputField.setText("");
                mazePanel.requestFocusInWindow();
            }
        };
        chatSendBtn.addActionListener(e -> sendChat.run());
        chatInputField.addActionListener(e -> sendChat.run());
    }

    private void bindKeyboardShortcuts() {
        JComponent root = getRootPane();
        bindKey(root, KeyEvent.VK_UP, Direction.UP);
        bindKey(root, KeyEvent.VK_W, Direction.UP);
        bindKey(root, KeyEvent.VK_DOWN, Direction.DOWN);
        bindKey(root, KeyEvent.VK_S, Direction.DOWN);
        bindKey(root, KeyEvent.VK_LEFT, Direction.LEFT);
        bindKey(root, KeyEvent.VK_A, Direction.LEFT);
        bindKey(root, KeyEvent.VK_RIGHT, Direction.RIGHT);
        bindKey(root, KeyEvent.VK_D, Direction.RIGHT);
    }

    private void bindKey(JComponent root, int keyCode, Direction dir) {
        String actionKey = "move_" + keyCode;
        root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                .put(KeyStroke.getKeyStroke(keyCode, 0), actionKey);
        root.getActionMap().put(actionKey, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                Component focusOwner = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
                if (focusOwner instanceof JTextField || focusOwner instanceof JTextArea) {
                    return;
                }
                handlePlayerMoveInput(dir);
            }
        });
    }

    private void updateTabStyles(GameMode mode) {
        tabAiBtn.setActiveTab(mode == GameMode.COMPUTER_AI);
        tabAiBtn.setForeground(mode == GameMode.COMPUTER_AI ? Color.WHITE : ModernUI.TEXT_SECONDARY);

        tabSingleBtn.setActiveTab(mode == GameMode.SINGLE_PLAYER);
        tabSingleBtn.setForeground(mode == GameMode.SINGLE_PLAYER ? Color.WHITE : ModernUI.TEXT_SECONDARY);

        tabMultiBtn.setActiveTab(mode == GameMode.MULTIPLAYER);
        tabMultiBtn.setForeground(mode == GameMode.MULTIPLAYER ? Color.WHITE : ModernUI.TEXT_SECONDARY);
    }

    private void switchMode(GameMode newMode) {
        stopAiTimers();
        stopElapsedTimer();
        if (currentMode == GameMode.MULTIPLAYER && newMode != GameMode.MULTIPLAYER) {
            disconnectMultiplayer();
        }

        currentMode = newMode;
        updateTabStyles(newMode);
        rightCardLayout.show(rightCardsPanel, newMode.name());

        boolean isMulti = (newMode == GameMode.MULTIPLAYER);
        engine.setTwoPlayerMode(isMulti);
        engine.reset(currentMaze, isMulti);
        engine.setMoveLimitEnabled(moveLimitCheck.isSelected());
        engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
        mazePanel.clearAiOverlay();
        mazePanel.setHintCell(null);
        resetAiUiLabels();
        applyRecommendedMoveLimit();

        switch (newMode) {
            case COMPUTER_AI -> {
                secondTileCaption.setText("KEŞİF ADIMI");
                secondTileValue.setForeground(ModernUI.ACCENT_INDIGO);
                secondTileValue.setText("0");
                setStatus("Bilgisayar Modu: Başlat'a basın — bilgisayar ararken fare canlı hareket edecektir!", false);
            }
            case SINGLE_PLAYER -> {
                secondTileCaption.setText("VERİMLİLİK");
                secondTileValue.setForeground(ModernUI.ACCENT_EMERALD);
                secondTileValue.setText("%100");
                setStatus("Kullanıcı Modu: Yön tuşları veya W/A/S/D ile peynire ulaşın!", false);
            }
            case MULTIPLAYER -> {
                secondTileCaption.setText("HAMLE (O2)");
                secondTileValue.setForeground(ModernUI.ACCENT_ROSE);
                secondTileValue.setText("0");
                setStatus("Çoklu Kullanıcı Modu: 'Sunucu Kur' veya 'Oyuna Katıl' ile ağ yarışını başlatın.", false);
            }
        }

        updateMoveSliderAndHud();
        mazePanel.repaint();
    }

    private void loadMaze(Maze newMaze) {
        this.currentMaze = newMaze;
        stopAiTimers();
        stopElapsedTimer();

        if (currentMode == GameMode.MULTIPLAYER && gameClient != null && gameClient.isConnected()) {
            if (gameServer != null && gameServer.isRunning()) {
                setStatus("Yeni harita seçildi. Sunucuya göndermek için 'Harita Uygula' butonuna basın.", false);
            }
            return;
        }

        engine.reset(currentMaze, currentMode == GameMode.MULTIPLAYER);
        mazePanel.clearAiOverlay();
        mazePanel.setHintCell(null);
        applyRecommendedMoveLimit();
        resetAiUiLabels();
        updateMoveSliderAndHud();
        mazePanel.repaint();
    }

    private void applyRecommendedMoveLimit() {
        SearchResult bfs = Pathfinder.bfs(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition());
        int optimal = bfs.isFound() ? bfs.getMoveCount() : 30;
        int recommended = Math.max(10, optimal + Math.max(5, optimal / 3));
        moveLimitSpinner.setValue(recommended);
        engine.setMoveLimit(recommended);
        optimalMovesValue.setText(bfs.isFound() ? optimal + " hamle" : "Yok");
        updateMoveSliderAndHud();
    }

    private void resetLocalRound() {
        stopAiTimers();
        stopElapsedTimer();
        engine.resetSameMaze();
        engine.setMoveLimitEnabled(moveLimitCheck.isSelected());
        engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
        mazePanel.clearAiOverlay();
        mazePanel.setHintCell(null);
        timerValue.setText("00:00");
        roundActive = false;
        resetAiUiLabels();
        updateMoveSliderAndHud();
        mazePanel.repaint();

        if (currentMode == GameMode.COMPUTER_AI) {
            secondTileValue.setText("0");
            setStatus("Bilgisayar sıfırlandı. Canlı arama ve fare hareketi için 'Başlat' seçin.", false);
        } else if (currentMode == GameMode.SINGLE_PLAYER) {
            secondTileValue.setText("%100");
            setStatus("Oyun sıfırlandı! Peynire ulaşmak için hareket edin.", false);
        }
    }

    private void resetAiUiLabels() {
        activeSearch = null;
        aiPhase = AiPhase.IDLE;
        aiWalkIndex = 0;
        aiPathIndex = 1;
        aiPaused = false;
        aiDisplayedVisited.clear();
        aiStartBtn.setEnabled(true);
        aiPauseBtn.setEnabled(false);
        aiPauseBtn.setText("Duraklat");
        aiVisitedLabel.setText("Keşfedilen Hücre: 0");
        aiPathLenLabel.setText("Çözüm Yolu: -");
        aiStatusLabel.setText("Durum: Hazır — Fare aramaya bekliyor");
        aiStatusLabel.setForeground(ModernUI.ACCENT_CYAN);
    }

    // ==================== TEK OYUNCU & AĞ HAREKET ====================

    private void handlePlayerMoveInput(Direction dir) {
        if (currentMode == GameMode.SINGLE_PLAYER) {
            handleSinglePlayerMove(dir);
        } else if (currentMode == GameMode.MULTIPLAYER) {
            if (gameClient != null && gameClient.isConnected()) {
                gameClient.sendMove(dir);
            }
        }
    }

    private void handleSinglePlayerMove(Direction dir) {
        if (engine.isGameOver()) {
            return;
        }
        if (!roundActive) {
            startElapsedTimer();
        }
        mazePanel.setHintCell(null);

        GameEngine.MoveOutcome outcome = engine.attemptMove(1, dir);
        switch (outcome) {
            case MOVED -> {
                SoundEffects.playStep();
                setStatus("Hareket: " + dir.getLabel() + "  |  Toplam Hamle: " + engine.getPlayer1().getMoveCount(), false);
            }
            case BLOCKED_WALL -> {
                SoundEffects.playWallBump();
                mazePanel.triggerWallBump(1);
                setStatus("Duvara çarptınız! Başka bir yön deneyin.", true);
            }
            case WON -> {
                stopElapsedTimer();
                SoundEffects.playWin();
                int moves = engine.getPlayer1().getMoveCount();
                SearchResult bfs = Pathfinder.bfs(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition());
                int opt = bfs.isFound() ? bfs.getMoveCount() : moves;
                int eff = moves > 0 ? Math.min(100, (int) Math.round((opt * 100.0) / moves)) : 100;
                secondTileValue.setText("%" + eff);
                setStatus("Tebrikler! Peyniri " + moves + " hamlede buldunuz! (Verimlilik: %" + eff + ")", false);
                updateMoveSliderAndHud();
                mazePanel.repaint();
                JOptionPane.showMessageDialog(this,
                        "Tebrikler! Peyniri buldunuz!\n\n"
                                + "Toplam Hamle: " + moves + "\n"
                                + "En Kısa Yol (BFS): " + opt + " hamle\n"
                                + "Verimlilik: %" + eff + "\n"
                                + "Süre: " + timerValue.getText(),
                        "Kazandınız!",
                        JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            case OUT_OF_MOVES -> {
                stopElapsedTimer();
                SoundEffects.playLose();
                setStatus("Hamle limitiniz doldu! Peynire ulaşamadınız.", true);
                updateMoveSliderAndHud();
                mazePanel.repaint();
                JOptionPane.showMessageDialog(this,
                        "Hamle limitiniz tükendi!\n"
                                + "Yapılan Hamle: " + engine.getPlayer1().getMoveCount() + "\n"
                                + "Tekrar denemek için 'Baştan Başla' butonunu kullanabilirsiniz.",
                        "Hamle Bitti",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            default -> {
            }
        }

        updateMoveSliderAndHud();
        mazePanel.repaint();
    }

    private void showSinglePlayerHint() {
        if (engine.isGameOver()) {
            return;
        }
        SearchResult bfs = Pathfinder.bfs(currentMaze, engine.getPlayer1().getPosition(), currentMaze.getCheesePosition());
        if (bfs.isFound() && bfs.getPath().size() > 1) {
            Position nextStep = bfs.getPath().get(1);
            mazePanel.setHintCell(nextStep);
            setStatus("İpucu: Altın halka ile işaretli hücreye ilerleyin (Kalan mesafe: " + bfs.getMoveCount() + " hamle).", false);
        } else {
            setStatus("Peynire ulaşan bir yol bulunamadı.", true);
        }
    }

    // ==================== BİLGİSAYAR (AI) CANLI ARAMA + HAREKET ====================

    private void prepareAiSearchIfNeeded() {
        if (activeSearch != null && aiPhase != AiPhase.IDLE) {
            return;
        }
        engine.resetSameMaze();
        engine.setMoveLimitEnabled(moveLimitCheck.isSelected());
        engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
        mazePanel.clearAiOverlay();
        aiDisplayedVisited.clear();
        aiWalkIndex = 0;
        aiPathIndex = 1;

        AlgorithmType algo = (AlgorithmType) algoCombo.getSelectedItem();
        if (algo == null) {
            algo = AlgorithmType.BFS;
        }
        activeSearch = Pathfinder.findPath(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition(), algo);

        if (!activeSearch.isFound()) {
            aiPhase = AiPhase.FINISHED;
            aiStatusLabel.setText("Durum: Yol bulunamadı!");
            aiStatusLabel.setForeground(ModernUI.ACCENT_ROSE);
            setStatus("Algoritma peynire giden bir yol bulamadı!", true);
            return;
        }

        aiPhase = AiPhase.SEARCHING;
        aiDisplayedVisited.add(currentMaze.getStartP1());
        aiWalkIndex = activeSearch.getExplorationWalk().size() > 1 ? 1 : 0;
        aiPathLenLabel.setText("Çözüm Yolu: Hesaplanıyor...");
        aiStatusLabel.setText("Durum: Sokak sokak aranıyor (Fare ilerliyor)");
        aiStatusLabel.setForeground(ModernUI.ACCENT_CYAN);
    }

    private void startAiSolver() {
        if (aiPhase == AiPhase.FINISHED || engine.isGameOver()) {
            resetLocalRound();
        }
        prepareAiSearchIfNeeded();
        if (activeSearch == null || !activeSearch.isFound()) {
            return;
        }
        if (!roundActive) {
            startElapsedTimer();
        }
        aiPaused = false;
        aiStartBtn.setEnabled(false);
        aiPauseBtn.setEnabled(true);
        aiPauseBtn.setText("Duraklat");

        stopAiTimers();
        aiTimer = new Timer(computeAiDelayMs(), e -> tickAiLive());
        aiTimer.start();
    }

    private void toggleAiPause() {
        if (aiTimer == null) {
            return;
        }
        if (aiPaused) {
            aiPaused = false;
            aiPauseBtn.setText("Duraklat");
            aiStatusLabel.setText(aiPhase == AiPhase.SEARCHING
                    ? "Durum: Arama devam ediyor..."
                    : "Durum: Optimal rota koşuluyor...");
            aiTimer.start();
        } else {
            aiPaused = true;
            aiPauseBtn.setText("Devam Et");
            aiStatusLabel.setText("Durum: Duraklatıldı");
            aiTimer.stop();
        }
    }

    private void stepAiOnce() {
        if (aiPhase == AiPhase.FINISHED || engine.isGameOver()) {
            resetLocalRound();
        }
        prepareAiSearchIfNeeded();
        if (activeSearch == null || !activeSearch.isFound()) {
            return;
        }
        if (aiTimer != null && aiTimer.isRunning()) {
            aiTimer.stop();
            aiPaused = true;
            aiPauseBtn.setText("Devam Et");
        }
        if (aiPhase == AiPhase.TRANSITION_TO_OPTIMAL) {
            beginOptimalPathPhase(false);
            return;
        }
        tickAiLive();
    }

    /**
     * Bilgisayar arama yaparken fareyi her adımda canlı hareket ettirir;
     * peynir bulunduğunda isteğe bağlı olarak en kısa rota üzerinde resmi hamle koşusunu yapar.
     */
    private void tickAiLive() {
        if (activeSearch == null) {
            stopAiTimers();
            return;
        }

        if (aiPhase == AiPhase.SEARCHING) {
            List<Position> walk = activeSearch.getExplorationWalk();
            if (aiWalkIndex < walk.size()) {
                Position prevPos = engine.getPlayer1().getPosition();
                Position nextPos = walk.get(aiWalkIndex++);

                // Farenin yüzünü geldiği yöne (komşuysa doğrudan, değilse arama ağacındaki ebeveyninden) döndür
                Direction facing = directionBetween(prevPos, nextPos);
                if (facing == null) {
                    Position parent = activeSearch.getParentOf(nextPos);
                    if (parent != null) {
                        facing = directionBetween(parent, nextPos);
                    }
                }
                if (facing != null) {
                    engine.getPlayer1().setFacing(facing);
                }

                // Fare arama esnasında canlı olarak yeni taranan hücreye hareket eder!
                engine.getPlayer1().setPosition(nextPos);
                aiDisplayedVisited.add(nextPos);

                List<Position> branch = showSearchCheck.isSelected()
                        ? activeSearch.getBranchTo(nextPos)
                        : List.of();
                Set<Position> visibleVisited = showSearchCheck.isSelected() ? aiDisplayedVisited : Set.of();

                boolean discoveredCheese = nextPos.equals(currentMaze.getCheesePosition()) || aiWalkIndex >= walk.size();
                List<Position> optimalOverlay = discoveredCheese ? activeSearch.getPath() : List.of();

                mazePanel.setAiSearchOverlay(visibleVisited, nextPos, branch, optimalOverlay, !discoveredCheese);

                aiVisitedLabel.setText("Keşfedilen Hücre: " + aiDisplayedVisited.size());
                secondTileValue.setText(Integer.toString(aiWalkIndex));
                p1MovesValue.setText(Integer.toString(Math.max(0, branch.size() - 1)));

                // Alt çubuğu canlı arama ilerlemesine göre güncelle
                double searchProgress = aiWalkIndex / (double) Math.max(1, walk.size());
                moveSliderBar.setRatio(searchProgress);
                moveSliderBar.setLabels(
                        "Keşif Adımı: " + aiWalkIndex,
                        activeSearch.getAlgorithm().getDisplayName() + " — Konum Aranıyor...",
                        "Hücre: " + aiDisplayedVisited.size()
                );

                setStatus("Bilgisayar (" + activeSearch.getAlgorithm().getDisplayName()
                        + ") arıyor — Fare (" + nextPos.row() + "," + nextPos.col()
                        + ") konumunu inceliyor | Keşif Adımı: " + aiWalkIndex, false);
                mazePanel.repaint();

                if (discoveredCheese) {
                    onAiCheeseDiscovered();
                }
            }
            return;
        }

        if (aiPhase == AiPhase.RUNNING_OPTIMAL) {
            advanceAiOptimalOneMove();
        }
    }

    private void onAiCheeseDiscovered() {
        aiPathLenLabel.setText("Çözüm Yolu: " + activeSearch.getMoveCount() + " hamle");
        SoundEffects.playBonus();

        if (!replayOptimalCheck.isSelected()) {
            // Doğrudan peynirin üzerinde aramayı bitir
            stopAiTimers();
            stopElapsedTimer();
            aiPhase = AiPhase.FINISHED;
            engine.getPlayer1().setMoveCount(activeSearch.getMoveCount());
            engine.getPlayer1().setReachedCheese(true);
            engine.setGameOver(true);
            engine.setWinnerPlayerId(1);
            aiStartBtn.setEnabled(true);
            aiPauseBtn.setEnabled(false);
            aiStatusLabel.setText("Durum: Peynir bulundu! (" + activeSearch.getMoveCount() + " hamle)");
            aiStatusLabel.setForeground(ModernUI.ACCENT_EMERALD);
            SoundEffects.playWin();
            setStatus("Bilgisayar peyniri buldu! Keşif adımı: " + aiWalkIndex
                    + " | Çözüm yolu: " + activeSearch.getMoveCount() + " hamle.", false);
            updateMoveSliderAndHud();
            mazePanel.repaint();
            return;
        }

        // Kısa bir vurgu sonrası bulunan en kısa/çözüm rotasında resmi koşuyu başlat
        boolean wasRunning = (aiTimer != null && aiTimer.isRunning());
        stopAiTimers();
        aiPhase = AiPhase.TRANSITION_TO_OPTIMAL;
        aiStatusLabel.setText("Durum: Peynir bulundu! En kısa yol koşuluyor...");
        aiStatusLabel.setForeground(ModernUI.ACCENT_AMBER);
        setStatus("Peynir keşfedildi! Altın rota (" + activeSearch.getMoveCount()
                + " hamle) üzerinde fare ilerliyor...", false);

        if (wasRunning) {
            transitionTimer = new Timer(480, e -> {
                transitionTimer.stop();
                beginOptimalPathPhase(true);
            });
            transitionTimer.setRepeats(false);
            transitionTimer.start();
        }
    }

    private void beginOptimalPathPhase(boolean resumeTimer) {
        engine.resetSameMaze();
        engine.setMoveLimitEnabled(moveLimitCheck.isSelected());
        engine.setMoveLimit((Integer) moveLimitSpinner.getValue());
        aiPathIndex = 1;
        aiPhase = AiPhase.RUNNING_OPTIMAL;
        Set<Position> visibleVisited = showSearchCheck.isSelected() ? aiDisplayedVisited : Set.of();
        mazePanel.setAiSearchOverlay(visibleVisited, null, List.of(), activeSearch.getPath(), false);
        updateMoveSliderAndHud();
        mazePanel.repaint();

        if (resumeTimer) {
            aiTimer = new Timer(Math.max(40, computeAiDelayMs()), e -> tickAiLive());
            aiTimer.start();
        }
    }

    private void advanceAiOptimalOneMove() {
        List<Position> path = activeSearch.getPath();
        if (aiPathIndex >= path.size() || engine.isGameOver()) {
            stopAiTimers();
            stopElapsedTimer();
            aiPhase = AiPhase.FINISHED;
            aiStartBtn.setEnabled(true);
            aiPauseBtn.setEnabled(false);
            return;
        }

        Position current = engine.getPlayer1().getPosition();
        Position next = path.get(aiPathIndex++);
        Direction dir = directionBetween(current, next);
        if (dir == null) {
            stopAiTimers();
            return;
        }

        GameEngine.MoveOutcome outcome = engine.attemptMove(1, dir);
        updateMoveSliderAndHud();
        mazePanel.repaint();

        if (outcome == GameEngine.MoveOutcome.WON) {
            stopAiTimers();
            stopElapsedTimer();
            SoundEffects.playWin();
            aiPhase = AiPhase.FINISHED;
            aiStartBtn.setEnabled(true);
            aiPauseBtn.setEnabled(false);
            aiStatusLabel.setText("Durum: Tamamlandı (" + engine.getPlayer1().getMoveCount() + " hamle)");
            aiStatusLabel.setForeground(ModernUI.ACCENT_EMERALD);
            setStatus("Bilgisayar (" + activeSearch.getAlgorithm().getDisplayName() + ") peyniri "
                    + engine.getPlayer1().getMoveCount() + " hamlede ulaştı! (Keşif: " + aiWalkIndex + " adım)", false);
        } else if (outcome == GameEngine.MoveOutcome.OUT_OF_MOVES) {
            stopAiTimers();
            stopElapsedTimer();
            SoundEffects.playLose();
            aiPhase = AiPhase.FINISHED;
            aiStartBtn.setEnabled(true);
            aiPauseBtn.setEnabled(false);
            aiStatusLabel.setText("Durum: Hamle limiti doldu!");
            aiStatusLabel.setForeground(ModernUI.ACCENT_ROSE);
            setStatus("Bilgisayar seçili hamle limiti (" + engine.getMoveLimit()
                    + ") içinde peynire ulaşamadı! BFS veya A* deneyin.", true);
        }
    }

    private Direction directionBetween(Position from, Position to) {
        int dr = to.row() - from.row();
        int dc = to.col() - from.col();
        for (Direction d : Direction.values()) {
            if (d.getDRow() == dr && d.getDCol() == dc) {
                return d;
            }
        }
        return null;
    }

    private int computeAiDelayMs() {
        int speed = aiSpeedSlider.getValue(); // 1..10
        return Math.max(30, 310 - speed * 28);
    }

    private void stopAiTimers() {
        if (aiTimer != null) {
            aiTimer.stop();
            aiTimer = null;
        }
        if (transitionTimer != null) {
            transitionTimer.stop();
            transitionTimer = null;
        }
    }

    // ==================== ÇOKLU OYUNCU (TCP SOKET) ====================

    private void hostMultiplayerServer() {
        disconnectMultiplayer();
        int port = parsePort();
        if (port < 1024 || port > 65535) {
            JOptionPane.showMessageDialog(this, "Lütfen 1024 - 65535 arasında geçerli bir port girin.",
                    "Geçersiz Port", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String name = playerNameField.getText().trim();
        if (name.isEmpty()) {
            name = "Oyuncu 1";
            playerNameField.setText(name);
        }

        try {
            gameServer = new GameServer(
                    port,
                    currentMaze,
                    moveLimitCheck.isSelected(),
                    (Integer) moveLimitSpinner.getValue(),
                    turnBasedCheck.isSelected(),
                    msg -> SwingUtilities.invokeLater(() -> appendNetLog(msg))
            );
            gameServer.start();
            appendNetLog("Oda kuruldu! LAN IP: " + NetworkUtils.getPrimaryLocalIp() + " Port: " + port);
            connectClientTo("127.0.0.1", port, name);
            applyHostMazeBtn.setEnabled(true);
        } catch (IOException ex) {
            appendNetLog("Sunucu başlatılamadı: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Sunucu başlatılamadı (Port kullanımda olabilir):\n" + ex.getMessage(),
                    "Sunucu Hatası", JOptionPane.ERROR_MESSAGE);
            disconnectMultiplayer();
        }
    }

    private void joinMultiplayerServer() {
        disconnectMultiplayer();
        int port = parsePort();
        String host = hostIpField.getText().trim();
        String name = playerNameField.getText().trim();
        if (host.isEmpty()) {
            host = "127.0.0.1";
            hostIpField.setText(host);
        }
        if (name.isEmpty()) {
            name = "Oyuncu 2";
            playerNameField.setText(name);
        }
        connectClientTo(host, port, name);
    }

    private void connectClientTo(String host, int port, String playerName) {
        gameClient = new GameClient(new SwingClientListener());
        try {
            gameClient.connect(host, port, playerName);
            setNetButtonsConnected(true);
            netStatusLabel.setText("Durum: Bağlandı (" + host + ":" + port + ")");
            appendNetLog("Sunucuya bağlanıldı: " + host + ":" + port);
            mazePanel.requestFocusInWindow();
        } catch (IOException ex) {
            gameClient = null;
            appendNetLog("Bağlantı hatası: " + ex.getMessage());
            JOptionPane.showMessageDialog(this, "Sunucuya bağlanılamadı:\n" + ex.getMessage(),
                    "Bağlantı Hatası", JOptionPane.ERROR_MESSAGE);
            setNetButtonsConnected(false);
        }
    }

    private void openSecondTestWindow() {
        int port = parsePort();
        MainFrame second = new MainFrame("Oyuncu 2", GameMode.MULTIPLAYER, "127.0.0.1", port);
        second.setLocation(getX() + 45, getY() + 35);
        second.setVisible(true);
    }

    private void disconnectMultiplayer() {
        if (gameClient != null) {
            gameClient.disconnect();
            gameClient = null;
        }
        if (gameServer != null) {
            gameServer.stop();
            gameServer = null;
        }
        localNetPlayerId = -1;
        netRoundDialogShown = false;
        setNetButtonsConnected(false);
        netRoleLabel.setText("Rol: Bağlı değil");
        netStatusLabel.setText("Durum: Bağlantı kapalı");
    }

    private void setNetButtonsConnected(boolean connected) {
        hostServerBtn.setEnabled(!connected);
        joinServerBtn.setEnabled(!connected);
        playerNameField.setEnabled(!connected);
        hostIpField.setEnabled(!connected);
        portField.setEnabled(!connected);
        disconnectBtn.setEnabled(connected);
        rematchBtn.setEnabled(connected);
        chatSendBtn.setEnabled(connected);
        applyHostMazeBtn.setEnabled(connected && gameServer != null && gameServer.isRunning());
    }

    private int parsePort() {
        try {
            return Integer.parseInt(portField.getText().trim());
        } catch (NumberFormatException e) {
            return 5555;
        }
    }

    private void appendNetLog(String line) {
        netLogArea.append(line + "\n");
        netLogArea.setCaretPosition(netLogArea.getDocument().getLength());
    }

    private class SwingClientListener implements GameClient.Listener {
        @Override
        public void onWelcome(int playerId, String assignedName) {
            SwingUtilities.invokeLater(() -> {
                localNetPlayerId = playerId;
                String colorTag = (playerId == 1) ? "Mavi Fare (O1)" : "Kırmızı Fare (O2)";
                netRoleLabel.setText("Rol: " + assignedName + " — " + colorTag);
                setStatus("Bağlandınız: " + assignedName + " [" + colorTag + "]. Ok tuşları / WASD ile oynayın.", false);
            });
        }

        @Override
        public void onInit(NetworkProtocol.InitPayload payload) {
            SwingUtilities.invokeLater(() -> {
                currentMaze = payload.maze();
                engine.reset(currentMaze, true);
                engine.setMoveLimitEnabled(payload.moveLimitEnabled());
                engine.setMoveLimit(payload.moveLimit());
                engine.setTurnBased(payload.turnBased());
                engine.getPlayer1().setName(payload.player1Name());
                engine.getPlayer2().setName(payload.player2Name());
                moveLimitCheck.setSelected(payload.moveLimitEnabled());
                moveLimitSpinner.setEnabled(payload.moveLimitEnabled());
                moveLimitSpinner.setValue(payload.moveLimit());
                turnBasedCheck.setSelected(payload.turnBased());
                netRoundDialogShown = false;

                SearchResult bfs = Pathfinder.bfs(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition());
                optimalMovesValue.setText(bfs.isFound() ? bfs.getMoveCount() + " hamle" : "-");
                startElapsedTimer();
                updateMoveSliderAndHud();
                mazePanel.repaint();
            });
        }

        @Override
        public void onState(NetworkProtocol.StatePayload s) {
            SwingUtilities.invokeLater(() -> {
                PlayerState p1 = engine.getPlayer1();
                PlayerState p2 = engine.getPlayer2();
                boolean moved = !p1.getPosition().equals(s.p1Pos()) || !p2.getPosition().equals(s.p2Pos());

                p1.setPosition(s.p1Pos());
                p1.setFacing(s.p1Facing());
                p1.setMoveCount(s.p1Moves());
                p1.setOutOfMoves(s.p1Out());

                p2.setPosition(s.p2Pos());
                p2.setFacing(s.p2Facing());
                p2.setMoveCount(s.p2Moves());
                p2.setOutOfMoves(s.p2Out());

                engine.setCurrentTurnPlayerId(s.currentTurnPlayerId());
                engine.setGameOver(s.gameOver());
                engine.setWinnerPlayerId(s.winnerId());

                if (moved && !s.gameOver()) {
                    SoundEffects.playStep();
                }

                String turnInfo = engine.isTurnBased() && !s.gameOver()
                        ? "  |  Sıra: Oyuncu " + s.currentTurnPlayerId()
                        : "";
                setStatus(s.eventText() + turnInfo, false);
                netStatusLabel.setText("Durum: " + (s.gameOver() ? "Oyun Bitti" : "Aktif Maç" + turnInfo));

                updateMoveSliderAndHud();
                mazePanel.repaint();

                if (s.gameOver() && !netRoundDialogShown) {
                    netRoundDialogShown = true;
                    stopElapsedTimer();
                    if (s.winnerId() == localNetPlayerId) {
                        SoundEffects.playWin();
                    } else {
                        SoundEffects.playLose();
                    }
                    String winnerSummary;
                    if (s.winnerId() == 1) {
                        winnerSummary = p1.getName() + " (Mavi Fare) kazandı!";
                    } else if (s.winnerId() == 2) {
                        winnerSummary = p2.getName() + " (Kırmızı Fare) kazandı!";
                    } else {
                        winnerSummary = "Berabere / Hamleler bitti!";
                    }
                    JOptionPane.showMessageDialog(MainFrame.this,
                            winnerSummary + "\n\n"
                                    + p1.getName() + " Hamle: " + p1.getMoveCount() + "\n"
                                    + p2.getName() + " Hamle: " + p2.getMoveCount() + "\n\n"
                                    + "Yeni tur için 'Rövanş' butonuna basabilirsiniz.",
                            "Çoklu Oyuncu Sonucu",
                            JOptionPane.INFORMATION_MESSAGE);
                }
            });
        }

        @Override
        public void onChat(String sender, String message) {
            SwingUtilities.invokeLater(() -> appendNetLog(sender + ": " + message));
        }

        @Override
        public void onInfo(String message) {
            SwingUtilities.invokeLater(() -> appendNetLog("* " + message));
        }

        @Override
        public void onFeedback(String code, String message) {
            SwingUtilities.invokeLater(() -> {
                if ("WALL".equals(code)) {
                    SoundEffects.playWallBump();
                    mazePanel.triggerWallBump(Math.max(1, localNetPlayerId));
                }
                setStatus(message, true);
            });
        }

        @Override
        public void onError(String message) {
            SwingUtilities.invokeLater(() -> {
                appendNetLog("[HATA] " + message);
                setStatus("Hata: " + message, true);
            });
        }

        @Override
        public void onDisconnected(String reason) {
            SwingUtilities.invokeLater(() -> {
                stopElapsedTimer();
                appendNetLog("* " + reason);
                netStatusLabel.setText("Durum: Bağlantı koptu");
                setNetButtonsConnected(false);
            });
        }
    }

    // ==================== HUD & ZAMANLAYICI ====================

    private void updateMoveSliderAndHud() {
        PlayerState p1 = engine.getPlayer1();
        PlayerState p2 = engine.getPlayer2();

        if (currentMode == GameMode.MULTIPLAYER) {
            p1MovesValue.setText(formatPlayerMoves(1));
            secondTileValue.setText(formatPlayerMoves(2));

            if (engine.isMoveLimitEnabled() && localNetPlayerId > 0) {
                int effLimit = Math.max(1, engine.getEffectiveMoveLimit(localNetPlayerId));
                int rem = engine.getRemainingMoves(localNetPlayerId);
                moveSliderBar.setRatio(rem / (double) effLimit);
                moveSliderBar.setLabels(
                        "Kalan: " + rem,
                        "Sınırlı Hamle Modu (O" + localNetPlayerId + ")",
                        "Harcanan: " + engine.getPlayer(localNetPlayerId).getMoveCount()
                );
            } else {
                int m1 = p1.getMoveCount();
                int m2 = p2.getMoveCount();
                double ratio = (m1 + m2 == 0) ? 0.5 : (m1 / (double) (m1 + m2));
                moveSliderBar.setRatio(ratio);
                moveSliderBar.setLabels(
                        p1.getName() + ": " + m1,
                        "Hamle Karşılaştırması",
                        p2.getName() + ": " + m2
                );
            }
        } else {
            p1MovesValue.setText(formatPlayerMoves(1));
            if (currentMode == GameMode.SINGLE_PLAYER) {
                SearchResult bfs = Pathfinder.bfs(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition());
                int opt = bfs.isFound() ? Math.max(1, bfs.getMoveCount()) : 1;
                int moves = p1.getMoveCount();
                int eff = moves == 0 ? 100 : Math.min(100, (int) Math.round((opt * 100.0) / Math.max(opt, moves)));
                secondTileValue.setText("%" + eff);
            }

            if (engine.isMoveLimitEnabled()) {
                int effLimit = Math.max(1, engine.getEffectiveMoveLimit(1));
                int rem = engine.getRemainingMoves(1);
                moveSliderBar.setRatio(rem / (double) effLimit);
                moveSliderBar.setLabels(
                        "Kalan Hamle: " + rem,
                        "Hamle Modu (" + p1.getMoveCount() + " / " + effLimit + ")",
                        "Harcanan: " + p1.getMoveCount()
                );
            } else {
                SearchResult bfs = Pathfinder.bfs(currentMaze, currentMaze.getStartP1(), currentMaze.getCheesePosition());
                int target = bfs.isFound() ? Math.max(1, bfs.getMoveCount()) : 25;
                int distNow = p1.getPosition().manhattanDistance(currentMaze.getCheesePosition());
                int distStart = Math.max(1, currentMaze.getStartP1().manhattanDistance(currentMaze.getCheesePosition()));
                double progress = p1.hasReachedCheese()
                        ? 1.0
                        : Math.max(0.08, Math.min(0.95, 1.0 - (distNow / (double) (distStart + 2))));
                moveSliderBar.setRatio(progress);
                moveSliderBar.setLabels(
                        "Hamle: " + p1.getMoveCount(),
                        "Hedef En Kısa Yol: " + target + " hamle",
                        "Sınırsız Mod"
                );
            }
        }
    }

    private String formatPlayerMoves(int playerId) {
        PlayerState p = engine.getPlayer(playerId);
        if (engine.isMoveLimitEnabled()) {
            return p.getMoveCount() + " / " + engine.getEffectiveMoveLimit(playerId);
        }
        return Integer.toString(p.getMoveCount());
    }

    private void startElapsedTimer() {
        stopElapsedTimer();
        startTimeMs = System.currentTimeMillis();
        roundActive = true;
        elapsedTimer = new Timer(500, e -> {
            long sec = (System.currentTimeMillis() - startTimeMs) / 1000;
            timerValue.setText(String.format("%02d:%02d", sec / 60, sec % 60));
        });
        elapsedTimer.start();
    }

    private void stopElapsedTimer() {
        if (elapsedTimer != null) {
            elapsedTimer.stop();
            elapsedTimer = null;
        }
        roundActive = false;
    }

    private void setStatus(String message, boolean warning) {
        statusBanner.setText(message);
        if (warning) {
            statusPill.setFillColor(new Color(68, 22, 34));
            statusPill.setBorderColor(ModernUI.ACCENT_ROSE);
            statusBanner.setForeground(new Color(254, 205, 211));
        } else {
            statusPill.setFillColor(new Color(18, 36, 58));
            statusPill.setBorderColor(new Color(34, 82, 120));
            statusBanner.setForeground(new Color(186, 230, 253));
        }
    }

    private void cleanupAll() {
        stopAiTimers();
        stopElapsedTimer();
        disconnectMultiplayer();
    }
}
