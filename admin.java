import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.io.File;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class admin extends JFrame {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter TS_FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy  hh:mm a");
    private static final DateTimeFormatter CLOCK_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy");
    private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("hh:mm a");
    private static final int USERS_PER_PAGE = 5;

    private final String username;
    private final List<Item> items = new ArrayList<>();
    private final List<Account> accounts = new ArrayList<>();

    private final CardLayout cards = new CardLayout();
    private final JPanel mainCards = new JPanel(cards);
    private final List<Theme.RoundButton> menuBtns = new ArrayList<>();
    private final String[] menuIcons = {"home", "box", "chart", "users", "settings", "logout"};
    private final Timer clockTimer;

    private final JLabel dashWelcomeLbl;
    private final JLabel sidebarNameLbl;
    private final JLabel usrBadgeNameLbl;
    private final JLabel dashDateLbl = Theme.label("", Font.PLAIN, 13, Theme.GRAY);
    private final JLabel dashTimeLbl = Theme.label("", Font.PLAIN, 13, Theme.GRAY);
    private final JLabel usrDateLbl = Theme.label("", Font.PLAIN, 13, Theme.GRAY);
    private final JLabel usrTimeLbl = Theme.label("", Font.PLAIN, 13, Theme.GRAY);
    private final Theme.RoundButton notifBtn = new Theme.RoundButton("Notifications (0)", Color.WHITE, Theme.NAVY, Theme.LINE);

    private final JLabel dTotalItems = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel dTotalDelta = Theme.label("+0", Font.BOLD, 11, Theme.GREEN);
    private final JLabel dFoundItems = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel dFoundDelta = Theme.label("+0", Font.BOLD, 11, Theme.GREEN);
    private final JLabel dLostItems = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel dLostDelta = Theme.label("+0", Font.BOLD, 11, Theme.GREEN);
    private final JLabel dTotalUsers = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel dUsersDelta = Theme.label("+0", Font.BOLD, 11, Theme.GREEN);

    private final JLabel sysTitleLbl = Theme.label("All Systems Online", Font.BOLD, 14, Theme.GREEN);
    private final JLabel sysSubLbl = Theme.label("Database and services are running properly.", Font.PLAIN, 12, Theme.GRAY);

    private final DefaultTableModel recentModel = new DefaultTableModel(
            new String[]{"#", "Item Name", "Brand", "Category", "Status", "Date Reported"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable recentTable = new JTable(recentModel);
    private final List<Item> recentShown = new ArrayList<>();

    private int chartTotal = 0, chartFoundPct = 0, chartLostPct = 0, chartPendPct = 0;
    private final JLabel legFound = Theme.label("0%", Font.BOLD, 13, Theme.NAVY);
    private final JLabel legLost = Theme.label("0%", Font.BOLD, 13, Theme.NAVY);
    private final JLabel legPend = Theme.label("0%", Font.BOLD, 13, Theme.NAVY);
    private JComponent donutChart;

    private final Theme.Field itemSearch = new Theme.Field("Search items by ID, name, brand, color, category, or reporter...");
    private final JComboBox<String> itemTypeFilter = new JComboBox<>(new String[]{"All Types", "LOST", "FOUND"});
    private final JComboBox<String> itemStatusFilter = new JComboBox<>(
            new String[]{"All Status", "Pending", "Under Review", "Found", "Lost", "Available", "Claimed"});
    private final DefaultTableModel manageModel = new DefaultTableModel(
            new String[]{"#", "Photo", "Item Name", "Brand", "Color", "Category", "Location", "Reporter", "Status", "Date"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable manageTable = new JTable(manageModel);
    private final List<Item> manageShown = new ArrayList<>();

    private final JTextArea analyticsArea = new JTextArea();

    private final JLabel uTotalLbl = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel uActiveLbl = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel uBlockedLbl = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final JLabel uNewMonthLbl = Theme.label("0", Font.BOLD, 28, Theme.NAVY);
    private final Theme.Field userSearch = new Theme.Field("Search users by name, email, or username...");
    private final JComboBox<String> roleFilter = new JComboBox<>(new String[]{"All Roles", "User", "Admin"});
    private final JComboBox<String> userStatusFilter = new JComboBox<>(new String[]{"All Status", "Active", "Blocked"});
    private final DefaultTableModel usersModel = new DefaultTableModel(
            new String[]{"#", "Username", "Email", "Role", "Status", "Registered At", "Actions"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable usersTable = new JTable(usersModel);
    private final List<Account> filteredUsers = new ArrayList<>();
    private final List<Account> pageUsers = new ArrayList<>();
    private int userPage = 1;
    private final JLabel pageInfoLbl = Theme.label("Showing 0 of 0 users", Font.PLAIN, 13, Theme.GRAY);
    private final JPanel pageBtnsPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));

    public admin(String username) {
        super("FindBack - Admin Dashboard");
        this.username = username;
        String displayName = Login.display(username);
        this.dashWelcomeLbl = Theme.label("Welcome back, " + displayName + "!", Font.BOLD, 28, Theme.NAVY);
        this.sidebarNameLbl = Theme.label(displayName, Font.BOLD, 14, Color.WHITE);
        this.usrBadgeNameLbl = Theme.label(displayName, Font.BOLD, 12, Theme.NAVY);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);

        mainCards.setBackground(Theme.BG);
        mainCards.add(buildDashboardView(), "DASH");
        mainCards.add(buildManageItemsView(), "ITEMS");
        mainCards.add(buildReportsView(), "REPORTS");
        mainCards.add(buildUsersView(), "USERS");
        add(mainCards, BorderLayout.CENTER);

        clockTimer = new Timer(1000, e -> updateClock());
        clockTimer.start();
        updateClock();

        reloadAll();
        showView("DASH", 0);
    }

    private void updateClock() {
        LocalDateTime now = LocalDateTime.now();
        String d = now.format(CLOCK_DATE);
        String t = now.format(CLOCK_TIME);
        dashDateLbl.setText(d); dashTimeLbl.setText(t);
        usrDateLbl.setText(d);  usrTimeLbl.setText(t);
    }

    @Override public void dispose() {
        if (clockTimer != null) clockTimer.stop();
        super.dispose();
    }

    private JPanel buildSidebar() {
        JPanel s = new JPanel();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBackground(Theme.NAVY);
        s.setPreferredSize(new Dimension(245, 0));
        s.setBorder(new EmptyBorder(22, 18, 22, 18));

        JPanel brand = Theme.brand();
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        s.add(brand);
        s.add(Box.createVerticalStrut(20));

        Theme.RoundPanel chip = new Theme.RoundPanel(16, new Color(0x0D2464), new Color(0x213D8A));
        chip.setLayout(new FlowLayout(FlowLayout.LEFT, 10, 8));
        chip.setAlignmentX(Component.LEFT_ALIGNMENT);
        chip.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        chip.add(smallAvatar());
        JPanel info = new JPanel();
        info.setOpaque(false);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.add(sidebarNameLbl);
        JLabel roleTag = Theme.label(" Administrator ", Font.BOLD, 10, new Color(0xDCE6FF));
        roleTag.setOpaque(true);
        roleTag.setBackground(new Color(0x213D8A));
        info.add(Box.createVerticalStrut(3));
        info.add(roleTag);
        chip.add(info);
        s.add(chip);
        s.add(Box.createVerticalStrut(20));

        addMenu(s, "Dashboard", "home", () -> { reloadAll(); showView("DASH", 0); });
        addMenu(s, "Manage Items", "box", () -> { reloadAll(); showView("ITEMS", 1); });
        addMenu(s, "Reports", "chart", () -> { reloadAll(); showView("REPORTS", 2); });
        addMenu(s, "Users", "users", () -> { reloadAll(); showView("USERS", 3); });
        addMenu(s, "Settings", "settings", () -> SettingsDialog.open(this, username, this::refreshProfileNames));
        addMenu(s, "Logout", "logout", () -> {
            if (JOptionPane.showConfirmDialog(this, "Are you sure you want to logout?", "Logout",
                    JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                dispose();
                new Login().setVisible(true);
            }
        });

        s.add(Box.createVerticalGlue());
        s.add(Theme.tagline());
        return s;
    }

    private JComponent smallAvatar() {
        return new JComponent() {
            { setPreferredSize(new Dimension(38, 38)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xDCE6F7));
                g2.fillOval(0, 0, 38, 38);
                g2.setColor(new Color(0x7B8AA8));
                g2.fillOval(12, 8, 14, 14);
                g2.fillArc(7, 22, 24, 20, 0, 180);
                g2.dispose();
            }
        };
    }

    private void addMenu(JPanel s, String text, String iconKind, Runnable action) {
        Theme.RoundButton b = new Theme.RoundButton(text, Theme.NAVY, Color.WHITE, null);
        b.setIcon(Theme.icon(iconKind, 18, Color.WHITE));
        b.setIconTextGap(12);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMargin(new Insets(12, 16, 12, 16));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        b.addActionListener(e -> action.run());
        menuBtns.add(b);
        s.add(b);
        s.add(Box.createVerticalStrut(8));
    }

    private void showView(String name, int idx) {
        cards.show(mainCards, name);
        for (int i = 0; i < menuBtns.size(); i++) {
            boolean active = i == idx;
            Theme.RoundButton b = menuBtns.get(i);
            b.style(active ? Theme.YELLOW : Theme.NAVY, active ? Theme.NAVY : Color.WHITE, null);
            b.setIcon(Theme.icon(menuIcons[i], 18, active ? Theme.NAVY : Color.WHITE));
        }
    }

    private JComponent buildDashboardView() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(22, 28, 22, 28));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        JPanel hl = new JPanel();
        hl.setOpaque(false);
        hl.setLayout(new BoxLayout(hl, BoxLayout.Y_AXIS));
        hl.add(dashWelcomeLbl);
        hl.add(Box.createVerticalStrut(4));
        hl.add(Theme.label("Here's what's happening with FindBack today.", Font.PLAIN, 14, Theme.GRAY));
        top.add(hl, BorderLayout.WEST);

        JPanel clockRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        clockRow.setOpaque(false);
        notifBtn.setIcon(Theme.icon("bell", 15, Theme.NAVY));
        notifBtn.setIconTextGap(6);
        notifBtn.setMargin(new Insets(7, 12, 7, 12));
        notifBtn.addActionListener(e -> showAdminNotifications());
        clockRow.add(notifBtn);
        clockRow.add(Box.createHorizontalStrut(6));
        clockRow.add(new JLabel(Theme.icon("calendar", 15, Theme.GRAY)));
        clockRow.add(dashDateLbl);
        clockRow.add(Theme.label(" | ", Font.PLAIN, 13, Theme.LINE));
        clockRow.add(new JLabel(Theme.icon("clock", 15, Theme.GRAY)));
        clockRow.add(dashTimeLbl);
        top.add(clockRow, BorderLayout.EAST);
        root.add(top);
        root.add(Box.createVerticalStrut(18));

        JPanel stats = new JPanel(new GridLayout(1, 4, 18, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setPreferredSize(new Dimension(0, 108));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        stats.add(adminStatCard(dTotalItems, "Total Items", dTotalDelta, new Color(0x3B82F6), "box"));
        stats.add(adminStatCard(dFoundItems, "Found Items", dFoundDelta, new Color(0x6366F1), "check"));
        stats.add(adminStatCard(dLostItems, "Lost Items", dLostDelta, Theme.YELLOW, "alert"));
        stats.add(adminStatCard(dTotalUsers, "Total Users", dUsersDelta, Theme.GREEN, "users"));
        root.add(stats);
        root.add(Box.createVerticalStrut(18));

        JPanel mid = new JPanel(new GridBagLayout());
        mid.setOpaque(false);
        mid.setAlignmentX(Component.LEFT_ALIGNMENT);
        mid.setPreferredSize(new Dimension(0, 340));
        mid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 355));
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;

        Theme.RoundPanel recCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        recCard.setLayout(new BorderLayout(0, 12));
        recCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        JPanel recHead = new JPanel(new BorderLayout());
        recHead.setOpaque(false);
        JLabel recTitle = Theme.label("Recent Reports", Font.BOLD, 18, Theme.NAVY);
        recTitle.setIcon(Theme.icon("chart", 18, Theme.BLUE));
        recTitle.setIconTextGap(10);
        recHead.add(recTitle, BorderLayout.WEST);
        JLabel viewAll = Theme.label("View All \u2192", Font.BOLD, 13, Theme.BLUE);
        viewAll.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        viewAll.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { showView("ITEMS", 1); }
        });
        recHead.add(viewAll, BorderLayout.EAST);
        recCard.add(recHead, BorderLayout.NORTH);

        styleAdminRecentTable();
        JScrollPane rsp = new JScrollPane(recentTable);
        rsp.setBorder(new LineBorder(new Color(0xEEF2F9)));
        rsp.getViewport().setBackground(Color.WHITE);
        recCard.add(rsp, BorderLayout.CENTER);

        Theme.RoundPanel chartCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        chartCard.setLayout(new BorderLayout(0, 10));
        chartCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        chartCard.add(Theme.label("Item Overview", Font.BOLD, 18, Theme.NAVY), BorderLayout.NORTH);

        JPanel chartBody = new JPanel(new BorderLayout(10, 0));
        chartBody.setOpaque(false);
        donutChart = new JComponent() {
            { setPreferredSize(new Dimension(170, 170)); }
            @Override protected void paintComponent(Graphics gr) {
                Graphics2D g2 = (Graphics2D) gr.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int sz = Math.min(getWidth(), getHeight()) - 18;
                int x = (getWidth() - sz) / 2, y = (getHeight() - sz) / 2;
                float stroke = 24f;
                g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
                if (chartTotal == 0) {
                    g2.setColor(new Color(0xE5E7EB));
                    g2.drawOval(x + 12, y + 12, sz - 24, sz - 24);
                } else {
                    double aFound = 360.0 * chartFoundPct / 100.0;
                    double aLost = 360.0 * chartLostPct / 100.0;
                    double aPend = Math.max(0, 360.0 - aFound - aLost);
                    int pad = 12;
                    Arc2D.Double arc = new Arc2D.Double(x + pad, y + pad, sz - pad * 2, sz - pad * 2, 90, -aFound, Arc2D.OPEN);
                    g2.setColor(new Color(0x3B82F6));
                    g2.draw(arc);
                    arc.setAngleStart(90 - aFound);
                    arc.setAngleExtent(-aLost);
                    g2.setColor(Theme.YELLOW);
                    g2.draw(arc);
                    if (aPend > 0.5) {
                        arc.setAngleStart(90 - aFound - aLost);
                        arc.setAngleExtent(-aPend);
                        g2.setColor(new Color(0xD1D5DB));
                        g2.draw(arc);
                    }
                }
                g2.setColor(Theme.NAVY);
                g2.setFont(Theme.font(Font.BOLD, 24));
                String t = String.valueOf(chartTotal);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(t, (getWidth() - fm.stringWidth(t)) / 2, getHeight() / 2 + 2);
                g2.setColor(Theme.GRAY);
                g2.setFont(Theme.font(Font.PLAIN, 12));
                String sub = "Total";
                FontMetrics fm2 = g2.getFontMetrics();
                g2.drawString(sub, (getWidth() - fm2.stringWidth(sub)) / 2, getHeight() / 2 + 20);
                g2.dispose();
            }
        };
        chartBody.add(donutChart, BorderLayout.CENTER);

        JPanel legend = new JPanel();
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legend.add(Box.createVerticalGlue());
        legend.add(legendRow(new Color(0x3B82F6), "Found", legFound));
        legend.add(Box.createVerticalStrut(12));
        legend.add(legendRow(Theme.YELLOW, "Lost", legLost));
        legend.add(Box.createVerticalStrut(12));
        legend.add(legendRow(new Color(0xD1D5DB), "Pending", legPend));
        legend.add(Box.createVerticalGlue());
        chartBody.add(legend, BorderLayout.EAST);
        chartCard.add(chartBody, BorderLayout.CENTER);

        g.gridx = 0; g.weightx = 0.65; g.insets = new Insets(0, 0, 0, 16);
        mid.add(recCard, g);
        g.gridx = 1; g.weightx = 0.35; g.insets = new Insets(0, 0, 0, 0);
        mid.add(chartCard, g);
        root.add(mid);
        root.add(Box.createVerticalStrut(18));

        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.setPreferredSize(new Dimension(0, 128));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));

        Theme.RoundPanel quickCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        quickCard.setLayout(new BorderLayout(0, 12));
        quickCard.setBorder(new EmptyBorder(14, 20, 16, 20));
        quickCard.add(Theme.label("Quick Actions", Font.BOLD, 16, Theme.NAVY), BorderLayout.NORTH);

        JPanel qBtns = new JPanel(new GridLayout(1, 4, 12, 0));
        qBtns.setOpaque(false);
        Theme.RoundButton qa1 = new Theme.RoundButton("Add Item", Theme.NAVY, Color.WHITE, null);
        qa1.setIcon(Theme.icon("box", 16, Color.WHITE)); qa1.setIconTextGap(8);
        qa1.addActionListener(e -> new ReportForm(this, username, null, null, this::reloadAll).setVisible(true));

        Theme.RoundButton qa2 = new Theme.RoundButton("Search Item", new Color(0xEEF4FF), Theme.NAVY, new Color(0xD6E3FC));
        qa2.setIcon(Theme.icon("search", 16, Theme.NAVY)); qa2.setIconTextGap(8);
        qa2.addActionListener(e -> { showView("ITEMS", 1); itemSearch.requestFocusInWindow(); });

        Theme.RoundButton qa3 = new Theme.RoundButton("View Reports", new Color(0xEEF4FF), Theme.NAVY, new Color(0xD6E3FC));
        qa3.setIcon(Theme.icon("chart", 16, Theme.NAVY)); qa3.setIconTextGap(8);
        qa3.addActionListener(e -> showView("REPORTS", 2));

        Theme.RoundButton qa4 = new Theme.RoundButton("Manage Users", new Color(0xEEF4FF), Theme.NAVY, new Color(0xD6E3FC));
        qa4.setIcon(Theme.icon("users", 16, Theme.NAVY)); qa4.setIconTextGap(8);
        qa4.addActionListener(e -> showView("USERS", 3));

        qBtns.add(qa1); qBtns.add(qa2); qBtns.add(qa3); qBtns.add(qa4);
        quickCard.add(qBtns, BorderLayout.CENTER);

        Theme.RoundPanel sysCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        sysCard.setLayout(new BorderLayout(0, 10));
        sysCard.setBorder(new EmptyBorder(14, 20, 16, 20));
        JLabel sHead = Theme.label("System Status", Font.BOLD, 16, Theme.NAVY);
        sHead.setIcon(Theme.icon("check", 16, Theme.GREEN));
        sHead.setIconTextGap(8);
        sysCard.add(sHead, BorderLayout.NORTH);

        JPanel sysBody = new JPanel(new BorderLayout(10, 0));
        sysBody.setOpaque(false);
        JPanel sysTxt = new JPanel();
        sysTxt.setOpaque(false);
        sysTxt.setLayout(new BoxLayout(sysTxt, BoxLayout.Y_AXIS));
        sysTxt.add(sysTitleLbl);
        sysTxt.add(Box.createVerticalStrut(3));
        sysTxt.add(sysSubLbl);
        sysBody.add(sysTxt, BorderLayout.CENTER);
        sysBody.add(heartbeatWave(), BorderLayout.EAST);
        sysCard.add(sysBody, BorderLayout.CENTER);

        g.gridx = 0; g.weightx = 0.65; g.insets = new Insets(0, 0, 0, 16);
        bottom.add(quickCard, g);
        g.gridx = 1; g.weightx = 0.35; g.insets = new Insets(0, 0, 0, 0);
        bottom.add(sysCard, g);
        root.add(bottom);

        JScrollPane sp = new JScrollPane(root, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JComponent adminStatCard(JLabel valLbl, String title, JLabel deltaLbl, Color badgeColor, String iconKind) {
        Theme.RoundPanel c = new Theme.RoundPanel(18, Color.WHITE, Theme.LINE);
        c.setLayout(new BorderLayout(14, 0));
        c.setBorder(new EmptyBorder(14, 16, 14, 16));
        JComponent badge = new JComponent() {
            { setPreferredSize(new Dimension(48, 48)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(badgeColor);
                g2.fillOval(0, 2, 44, 44);
                Theme.icon(iconKind, 22, Color.WHITE).paintIcon(this, g2, 11, 13);
                g2.dispose();
            }
        };
        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        txt.add(valLbl);
        txt.add(Theme.label(title, Font.BOLD, 12, Theme.NAVY));
        JPanel dRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        dRow.setOpaque(false);
        dRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        dRow.add(deltaLbl);
        dRow.add(Theme.label("(from last week)", Font.PLAIN, 11, Theme.GRAY));
        txt.add(Box.createVerticalStrut(2));
        txt.add(dRow);

        c.add(badge, BorderLayout.WEST);
        c.add(txt, BorderLayout.CENTER);
        return c;
    }

    private JPanel legendRow(Color dot, String title, JLabel pctLbl) {
        JPanel r = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        r.setOpaque(false);
        JComponent d = new JComponent() {
            { setPreferredSize(new Dimension(12, 12)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(dot);
                g2.fillOval(0, 1, 10, 10);
                g2.dispose();
            }
        };
        r.add(d);
        JLabel t = Theme.label(title, Font.PLAIN, 13, new Color(0x374151));
        t.setPreferredSize(new Dimension(58, 18));
        r.add(t);
        r.add(pctLbl);
        return r;
    }

    private JComponent heartbeatWave() {
        return new JComponent() {
            { setPreferredSize(new Dimension(92, 42)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.GREEN);
                g2.setStroke(new BasicStroke(2.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                Path2D p = new Path2D.Float();
                p.moveTo(2, 24);
                p.lineTo(22, 24);
                p.lineTo(30, 16);
                p.lineTo(38, 34);
                p.lineTo(48, 8);
                p.lineTo(58, 30);
                p.lineTo(66, 24);
                p.lineTo(88, 24);
                g2.draw(p);
                g2.dispose();
            }
        };
    }

    private void styleAdminRecentTable() {
        recentTable.setRowHeight(42);
        recentTable.setShowGrid(false);
        recentTable.setIntercellSpacing(new Dimension(0, 0));
        recentTable.setFont(Theme.font(Font.PLAIN, 13));
        recentTable.setSelectionBackground(new Color(0xE3EDFF));
        recentTable.setSelectionForeground(Theme.NAVY);
        recentTable.setFillsViewportHeight(true);

        int[] widths = {38, 125, 100, 105, 118, 110};
        for (int i = 0; i < widths.length; i++) recentTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JTableHeader h = recentTable.getTableHeader();
        h.setPreferredSize(new Dimension(0, 38));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                l.setOpaque(true);
                l.setBackground(Theme.NAVY);
                l.setForeground(Color.WHITE);
                l.setFont(Theme.font(Font.BOLD, 12));
                l.setHorizontalAlignment(c == 0 || c == 4 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new EmptyBorder(0, c == 0 ? 4 : 12, 0, 8));
                return l;
            }
        });
        recentTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, f, r, c);
                l.setHorizontalAlignment(c == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)),
                        new EmptyBorder(0, c == 0 ? 4 : 12, 0, 8)));
                l.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
                l.setFont(Theme.font(c == 1 ? Font.BOLD : Font.PLAIN, 13));
                l.setForeground(c == 0 ? Theme.GRAY : new Color(0x1F2937));
                return l;
            }
        });
        recentTable.getColumnModel().getColumn(4).setCellRenderer(new Theme.StatusPillRenderer());
        recentTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = recentTable.getSelectedRow();
                    if (row >= 0 && row < recentShown.size())
                        user.showItemDetails(admin.this, recentShown.get(row), username, true, admin.this::reloadAll);
                }
            }
        });
    }

    private JComponent buildManageItemsView() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel hl = new JPanel();
        hl.setOpaque(false);
        hl.setLayout(new BoxLayout(hl, BoxLayout.Y_AXIS));
        hl.add(Theme.label("Manage Items", Font.BOLD, 26, Theme.NAVY));
        hl.add(Theme.label("Review, edit, update status, or remove any lost & found report.", Font.PLAIN, 13, Theme.GRAY));
        head.add(hl, BorderLayout.WEST);

        Theme.RoundButton addBtn = new Theme.RoundButton("+ Add Item", Theme.YELLOW, Theme.NAVY, null);
        addBtn.addActionListener(e -> new ReportForm(this, username, null, null, this::reloadAll).setVisible(true));
        head.add(addBtn, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);

        Theme.RoundPanel bar = new Theme.RoundPanel(16, Color.WHITE, Theme.LINE);
        bar.setLayout(new BoxLayout(bar, BoxLayout.X_AXIS));
        bar.setBorder(new EmptyBorder(10, 14, 10, 14));
        itemSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        itemSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshManageTable(); }
            public void removeUpdate(DocumentEvent e) { refreshManageTable(); }
            public void changedUpdate(DocumentEvent e) { refreshManageTable(); }
        });
        itemTypeFilter.setMaximumSize(new Dimension(130, 40));
        itemTypeFilter.setBackground(Color.WHITE);
        itemTypeFilter.addActionListener(e -> refreshManageTable());
        itemStatusFilter.setMaximumSize(new Dimension(150, 40));
        itemStatusFilter.setBackground(Color.WHITE);
        itemStatusFilter.addActionListener(e -> refreshManageTable());
        Theme.RoundButton reset = new Theme.RoundButton("Reset", Theme.BG, Theme.NAVY, Theme.LINE);
        reset.addActionListener(e -> {
            itemSearch.setText("");
            itemTypeFilter.setSelectedIndex(0);
            itemStatusFilter.setSelectedIndex(0);
            refreshManageTable();
        });
        bar.add(itemSearch);
        bar.add(Box.createHorizontalStrut(10));
        bar.add(itemTypeFilter);
        bar.add(Box.createHorizontalStrut(10));
        bar.add(itemStatusFilter);
        bar.add(Box.createHorizontalStrut(10));
        bar.add(reset);
        center.add(bar, BorderLayout.NORTH);

        user.styleTable(manageTable, 8);
        int[] widths = {45, 58, 135, 95, 75, 105, 115, 95, 118, 105};
        for (int i = 0; i < widths.length; i++) manageTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        manageTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    Item it = selectedManagedItem();
                    if (it != null) user.showItemDetails(admin.this, it, username, true, admin.this::reloadAll);
                }
            }
        });
        JScrollPane sp = new JScrollPane(manageTable);
        sp.setBorder(new LineBorder(Theme.LINE));
        sp.getViewport().setBackground(Color.WHITE);
        center.add(sp, BorderLayout.CENTER);

        JPanel actionsWrap = new JPanel(new GridLayout(2, 1, 0, 4));
        actionsWrap.setOpaque(false);

        JPanel statusActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        statusActions.setOpaque(false);
        statusActions.add(statusBtn("Pending"));
        statusActions.add(statusBtn("Under Review"));
        statusActions.add(statusBtn("Found"));
        statusActions.add(statusBtn("Lost"));
        statusActions.add(statusBtn("Available"));
        statusActions.add(statusBtn("Claimed"));

        JPanel itemActions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 2));
        itemActions.setOpaque(false);
        Theme.RoundButton viewBtn = new Theme.RoundButton("View Details", Theme.NAVY, Color.WHITE, null);
        viewBtn.setMargin(new Insets(9, 14, 9, 14));
        viewBtn.addActionListener(e -> {
            Item it = requireManagedItem();
            if (it != null) user.showItemDetails(admin.this, it, username, true, this::reloadAll);
        });
        itemActions.add(viewBtn);

        Theme.RoundButton editBtn = new Theme.RoundButton("Edit Item", Theme.BLUE, Color.WHITE, null);
        editBtn.setMargin(new Insets(9, 14, 9, 14));
        editBtn.addActionListener(e -> {
            Item it = requireManagedItem();
            if (it != null) new ReportForm(this, username, it, null, this::reloadAll).setVisible(true);
        });
        itemActions.add(editBtn);

        Theme.RoundButton delBtn = new Theme.RoundButton("Delete Item", Theme.RED, Color.WHITE, null);
        delBtn.setMargin(new Insets(9, 14, 9, 14));
        delBtn.addActionListener(e -> {
            Item it = requireManagedItem();
            if (it == null) return;
            if (JOptionPane.showConfirmDialog(this, "Delete \"" + it.name + "\" (#" + it.id + ")?",
                    "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
                if (!DB.deleteItem(it.id))
                    JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
                reloadAll();
            }
        });
        itemActions.add(delBtn);

        actionsWrap.add(statusActions);
        actionsWrap.add(itemActions);
        center.add(actionsWrap, BorderLayout.SOUTH);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    private Theme.RoundButton statusBtn(String status) {
        Theme.RoundButton b = new Theme.RoundButton("Mark " + status, Theme.NAVY, Color.WHITE, null);
        b.setMargin(new Insets(9, 12, 9, 12));
        b.addActionListener(e -> {
            Item it = requireManagedItem();
            if (it == null) return;
            if (!DB.setStatus(it.id, status))
                JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
            reloadAll();
        });
        return b;
    }

    private Item selectedManagedItem() {
        int r = manageTable.getSelectedRow();
        return (r < 0 || r >= manageShown.size()) ? null : manageShown.get(r);
    }

    private Item requireManagedItem() {
        Item it = selectedManagedItem();
        if (it == null)
            JOptionPane.showMessageDialog(this, "Select an item row first.", "No selection", JOptionPane.INFORMATION_MESSAGE);
        return it;
    }

    private JComponent buildReportsView() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        JPanel hl = new JPanel();
        hl.setOpaque(false);
        hl.setLayout(new BoxLayout(hl, BoxLayout.Y_AXIS));
        hl.add(Theme.label("System Reports & Analytics", Font.BOLD, 26, Theme.NAVY));
        hl.add(Theme.label("Live summary generated from XAMPP MySQL database (findback_db).", Font.PLAIN, 13, Theme.GRAY));
        head.add(hl, BorderLayout.WEST);

        Theme.RoundButton exportBtn = new Theme.RoundButton("Export CSV Report", Theme.NAVY, Color.WHITE, null);
        exportBtn.addActionListener(e -> exportCsv());
        head.add(exportBtn, BorderLayout.EAST);
        p.add(head, BorderLayout.NORTH);

        Theme.RoundPanel card = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        card.setLayout(new BorderLayout());
        card.setBorder(new EmptyBorder(20, 24, 20, 24));
        analyticsArea.setEditable(false);
        analyticsArea.setFont(new Font("Monospaced", Font.PLAIN, 14));
        analyticsArea.setForeground(Theme.NAVY);
        card.add(new JScrollPane(analyticsArea), BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setSelectedFile(new File("findback_reports_" + LocalDate.now() + ".csv"));
        fc.setFileFilter(new FileNameExtensionFilter("CSV File (*.csv)", "csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().toLowerCase().endsWith(".csv")) f = new File(f.getAbsolutePath() + ".csv");
        try (PrintWriter pw = new PrintWriter(f, StandardCharsets.UTF_8)) {
            pw.println("ID,Name,Brand,Color,Category,Location,Date,Type,Status,Reporter,Description");
            for (Item i : items) {
                pw.printf("%d,\"%s\",\"%s\",\"%s\",\"%s\",\"%s\",%s,%s,%s,\"%s\",\"%s\"%n",
                        i.id, esc(i.name), esc(i.brand), esc(i.color), esc(i.category),
                        esc(i.location), i.date, i.type, i.status, esc(i.reporter), esc(i.description));
            }
            JOptionPane.showMessageDialog(this, "Exported " + items.size() + " reports to:\n" + f.getAbsolutePath(),
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not export CSV: " + ex.getMessage(),
                    "Export Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private String esc(String s) { return s == null ? "" : s.replace("\"", "\"\""); }

    private JComponent buildUsersView() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(22, 28, 20, 28));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.setAlignmentX(Component.LEFT_ALIGNMENT);
        top.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));

        JPanel hLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        hLeft.setOpaque(false);
        Theme.RoundPanel iconBox = new Theme.RoundPanel(18, new Color(0xE3ECFD), new Color(0xD0DDF8));
        iconBox.setPreferredSize(new Dimension(54, 54));
        iconBox.setLayout(new GridBagLayout());
        iconBox.add(new JLabel(Theme.icon("users", 28, Theme.NAVY)));
        hLeft.add(iconBox);

        JPanel hTxt = new JPanel();
        hTxt.setOpaque(false);
        hTxt.setLayout(new BoxLayout(hTxt, BoxLayout.Y_AXIS));
        hTxt.add(Theme.label("Users Management", Font.BOLD, 28, Theme.NAVY));
        hTxt.add(Theme.label("Manage all registered users of FindBack.", Font.PLAIN, 13, Theme.GRAY));
        hLeft.add(hTxt);
        top.add(hLeft, BorderLayout.WEST);

        JPanel hRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 10));
        hRight.setOpaque(false);
        hRight.add(new JLabel(Theme.icon("calendar", 14, Theme.GRAY)));
        hRight.add(usrDateLbl);
        hRight.add(Theme.label(" | ", Font.PLAIN, 13, Theme.LINE));
        hRight.add(new JLabel(Theme.icon("clock", 14, Theme.GRAY)));
        hRight.add(usrTimeLbl);
        Theme.RoundPanel adminBadge = new Theme.RoundPanel(16, Color.WHITE, Theme.LINE);
        adminBadge.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 4));
        adminBadge.add(new JLabel(Theme.icon("users", 14, Theme.NAVY)));
        adminBadge.add(usrBadgeNameLbl);
        hRight.add(adminBadge);
        top.add(hRight, BorderLayout.EAST);
        root.add(top);
        root.add(Box.createVerticalStrut(18));

        JPanel uStats = new JPanel(new GridLayout(1, 4, 18, 0));
        uStats.setOpaque(false);
        uStats.setAlignmentX(Component.LEFT_ALIGNMENT);
        uStats.setPreferredSize(new Dimension(0, 96));
        uStats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));
        uStats.add(pastelUserCard(uTotalLbl, "Total Users", new Color(0xEDF3FE), new Color(0xD6E4FC),
                new Color(0x2563EB), "users"));
        uStats.add(pastelUserCard(uActiveLbl, "Active Users", new Color(0xE8F8EE), new Color(0xC5EED5),
                Theme.GREEN, "check"));
        uStats.add(pastelUserCard(uBlockedLbl, "Blocked Users", new Color(0xFFF3E6), new Color(0xFCE0BF),
                Theme.AMBER, "ban"));
        uStats.add(pastelUserCard(uNewMonthLbl, "New This Month", new Color(0xF3EDFF), new Color(0xE1D4FC),
                Theme.PURPLE, "calendar"));
        root.add(uStats);
        root.add(Box.createVerticalStrut(16));

        JPanel filterBar = new JPanel();
        filterBar.setLayout(new BoxLayout(filterBar, BoxLayout.X_AXIS));
        filterBar.setOpaque(false);
        filterBar.setAlignmentX(Component.LEFT_ALIGNMENT);
        filterBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));

        userSearch.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        userSearch.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { userPage = 1; refreshUsersTable(); }
            public void removeUpdate(DocumentEvent e) { userPage = 1; refreshUsersTable(); }
            public void changedUpdate(DocumentEvent e) { userPage = 1; refreshUsersTable(); }
        });
        roleFilter.setMaximumSize(new Dimension(135, 42));
        roleFilter.setBackground(Color.WHITE);
        roleFilter.addActionListener(e -> { userPage = 1; refreshUsersTable(); });

        userStatusFilter.setMaximumSize(new Dimension(135, 42));
        userStatusFilter.setBackground(Color.WHITE);
        userStatusFilter.addActionListener(e -> { userPage = 1; refreshUsersTable(); });

        Theme.RoundButton searchBtn = new Theme.RoundButton("Search", Theme.NAVY, Color.WHITE, null);
        searchBtn.setIcon(Theme.icon("search", 15, Color.WHITE));
        searchBtn.setIconTextGap(8);
        searchBtn.addActionListener(e -> { userPage = 1; refreshUsersTable(); });

        Theme.RoundButton addUserBtn = new Theme.RoundButton("Add User", Theme.YELLOW, Theme.NAVY, null);
        addUserBtn.setIcon(Theme.icon("plus", 16, Theme.NAVY));
        addUserBtn.setIconTextGap(6);
        addUserBtn.addActionListener(e -> openAddUserDialog());

        filterBar.add(userSearch);
        filterBar.add(Box.createHorizontalStrut(10));
        filterBar.add(roleFilter);
        filterBar.add(Box.createHorizontalStrut(10));
        filterBar.add(userStatusFilter);
        filterBar.add(Box.createHorizontalStrut(10));
        filterBar.add(searchBtn);
        filterBar.add(Box.createHorizontalStrut(10));
        filterBar.add(addUserBtn);
        root.add(filterBar);
        root.add(Box.createVerticalStrut(16));

        Theme.RoundPanel tableCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        tableCard.setLayout(new BorderLayout(0, 12));
        tableCard.setBorder(new EmptyBorder(14, 16, 14, 16));
        tableCard.setAlignmentX(Component.LEFT_ALIGNMENT);

        styleUsersTable();
        JScrollPane usp = new JScrollPane(usersTable);
        usp.setBorder(new LineBorder(new Color(0xEEF2F9)));
        usp.getViewport().setBackground(Color.WHITE);
        tableCard.add(usp, BorderLayout.CENTER);

        JPanel pager = new JPanel(new BorderLayout());
        pager.setOpaque(false);
        pager.add(pageInfoLbl, BorderLayout.WEST);
        pageBtnsPanel.setOpaque(false);
        pager.add(pageBtnsPanel, BorderLayout.EAST);
        tableCard.add(pager, BorderLayout.SOUTH);

        root.add(tableCard);
        return root;
    }

    private JComponent pastelUserCard(JLabel valLbl, String title, Color bg, Color border, Color badgeColor, String iconKind) {
        Theme.RoundPanel c = new Theme.RoundPanel(18, bg, border);
        c.setLayout(new BorderLayout(14, 0));
        c.setBorder(new EmptyBorder(14, 18, 14, 18));
        JComponent badge = new JComponent() {
            { setPreferredSize(new Dimension(50, 50)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(badgeColor);
                g2.fillOval(0, 2, 46, 46);
                Theme.icon(iconKind, 22, Color.WHITE).paintIcon(this, g2, 12, 14);
                g2.dispose();
            }
        };
        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        txt.add(Box.createVerticalGlue());
        txt.add(valLbl);
        txt.add(Theme.label(title, Font.PLAIN, 13, new Color(0x374151)));
        txt.add(Box.createVerticalGlue());
        c.add(badge, BorderLayout.WEST);
        c.add(txt, BorderLayout.CENTER);
        return c;
    }

    private void styleUsersTable() {
        usersTable.setRowHeight(52);
        usersTable.setShowGrid(false);
        usersTable.setIntercellSpacing(new Dimension(0, 0));
        usersTable.setFont(Theme.font(Font.PLAIN, 13));
        usersTable.setSelectionBackground(new Color(0xE3EDFF));
        usersTable.setSelectionForeground(Theme.NAVY);
        usersTable.setFillsViewportHeight(true);

        int[] widths = {42, 180, 210, 120, 100, 175, 130};
        for (int i = 0; i < widths.length; i++) usersTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JTableHeader h = usersTable.getTableHeader();
        h.setPreferredSize(new Dimension(0, 44));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                l.setOpaque(true);
                l.setBackground(Theme.NAVY);
                l.setForeground(Color.WHITE);
                l.setFont(Theme.font(Font.BOLD, 12));
                l.setHorizontalAlignment(c == 0 || c == 3 || c == 6 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new EmptyBorder(0, c == 0 ? 4 : 12, 0, 8));
                return l;
            }
        });

        usersTable.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, sel, f, r, c);
                l.setHorizontalAlignment(c == 0 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)),
                        new EmptyBorder(0, c == 0 ? 4 : 12, 0, 8)));
                l.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
                l.setFont(Theme.font(c == 1 ? Font.BOLD : Font.PLAIN, 13));
                l.setForeground(c == 0 ? Theme.GRAY : new Color(0x1F2937));
                return l;
            }
        });

        usersTable.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                String role = String.valueOf(v);
                boolean isAdm = "Administrator".equalsIgnoreCase(role);
                JPanel wrap = new JPanel(new GridBagLayout());
                wrap.setOpaque(true);
                wrap.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
                wrap.setBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)));
                JLabel pill = new JLabel(role, SwingConstants.CENTER) {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(isAdm ? new Color(0xFEF3C7) : new Color(0xDBEAFE));
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                        g2.dispose();
                        super.paintComponent(g);
                    }
                };
                pill.setFont(Theme.font(Font.BOLD, 12));
                pill.setForeground(isAdm ? new Color(0x92400E) : new Color(0x1D4ED8));
                pill.setBorder(new EmptyBorder(4, 14, 4, 14));
                wrap.add(pill);
                return wrap;
            }
        });

        usersTable.getColumnModel().getColumn(4).setCellRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                String st = String.valueOf(v);
                boolean active = !"Blocked".equalsIgnoreCase(st);
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, "\u25CF  " + st, sel, f, r, c);
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)),
                        new EmptyBorder(0, 12, 0, 8)));
                l.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
                l.setFont(Theme.font(Font.BOLD, 13));
                l.setForeground(active ? Theme.GREEN : Theme.RED);
                return l;
            }
        });

        usersTable.getColumnModel().getColumn(6).setCellRenderer((t, v, sel, f, r, c) -> new JComponent() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(sel ? t.getSelectionBackground() : Color.WHITE);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(0xEEF2F9));
                g2.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);

                int btnW = 28, gap = 8, startX = (getWidth() - (btnW * 3 + gap * 2)) / 2;
                int y = (getHeight() - btnW) / 2;

                drawActionBtn(g2, startX, y, btnW, new Color(0x2563EB), "eye");
                drawActionBtn(g2, startX + btnW + gap, y, btnW, new Color(0x2563EB), "edit");
                drawActionBtn(g2, startX + (btnW + gap) * 2, y, btnW, new Color(0xEF4444), "trash");
                g2.dispose();
            }

            private void drawActionBtn(Graphics2D g2, int x, int y, int sz, Color bg, String ic) {
                g2.setColor(bg);
                g2.fillRoundRect(x, y, sz, sz, 8, 8);
                Theme.icon(ic, 16, Color.WHITE).paintIcon(this, g2, x + 6, y + 6);
            }
        });

        usersTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                int row = usersTable.rowAtPoint(e.getPoint());
                int col = usersTable.columnAtPoint(e.getPoint());
                if (row < 0 || row >= pageUsers.size()) return;

                Account acc = pageUsers.get(row);
                if (col != 6) {
                    if (e.getClickCount() == 2) viewUserDialog(acc);
                    return;
                }

                Rectangle cellRect = usersTable.getCellRect(row, col, false);
                int relX = e.getX() - cellRect.x;
                int btnW = 28, gap = 8, startX = (cellRect.width - (btnW * 3 + gap * 2)) / 2;

                if (relX >= startX && relX <= startX + btnW) {
                    viewUserDialog(acc);
                } else if (relX >= startX + btnW + gap && relX <= startX + btnW * 2 + gap) {
                    editUserDialog(acc);
                } else if (relX >= startX + (btnW + gap) * 2 && relX <= startX + btnW * 3 + gap * 2) {
                    deleteUser(acc);
                }
            }
        });
    }

    private void viewUserDialog(Account acc) {
        long userReports = items.stream().filter(i -> i.reporter.equalsIgnoreCase(acc.username)).count();
        String msg = "User ID:  #" + acc.id
                + "\nFull Name:  " + acc.fullName
                + "\nUsername:  @" + acc.username
                + "\nEmail:  " + acc.email
                + "\nRole:  " + ("admin".equalsIgnoreCase(acc.role) ? "Administrator" : "User")
                + "\nStatus:  " + acc.status
                + "\nRegistered At:  " + (acc.createdAt == null ? "-" : acc.createdAt.format(TS_FMT))
                + "\nTotal Item Reports:  " + userReports;
        JOptionPane.showMessageDialog(this, msg, "User Details - " + acc.fullName, JOptionPane.INFORMATION_MESSAGE);
    }

    private JPanel userFormPanel(int height) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBorder(new EmptyBorder(6, 4, 6, 4));
        p.setPreferredSize(new Dimension(380, height));
        return p;
    }

    private void addUserFormRow(JPanel p, String label, JComponent comp) {
        JLabel lbl = Theme.label(label, Font.BOLD, 12, Theme.NAVY);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.add(lbl);
        p.add(Box.createVerticalStrut(5));
        comp.setAlignmentX(Component.LEFT_ALIGNMENT);
        comp.setPreferredSize(new Dimension(372, 40));
        comp.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        p.add(comp);
        p.add(Box.createVerticalStrut(12));
    }

    private void openAddUserDialog() {
        Theme.Field fullF = new Theme.Field("Full Name");
        Theme.Field userF = new Theme.Field("Username");
        Theme.Field emailF = new Theme.Field("Email Address");
        Theme.PasswordBox passF = Theme.password("At least 6 characters");
        JComboBox<String> roleC = new JComboBox<>(new String[]{"user", "admin"});
        roleC.setFont(Theme.font(Font.PLAIN, 14));
        roleC.setBackground(Color.WHITE);
        JComboBox<String> statusC = new JComboBox<>(new String[]{"Active", "Blocked"});
        statusC.setFont(Theme.font(Font.PLAIN, 14));
        statusC.setBackground(Color.WHITE);

        JPanel p = userFormPanel(440);
        addUserFormRow(p, "Full Name:", fullF);
        addUserFormRow(p, "Username:", userF);
        addUserFormRow(p, "Email:", emailF);
        addUserFormRow(p, "Password (min 6 chars):", passF);
        addUserFormRow(p, "Role:", roleC);
        addUserFormRow(p, "Status:", statusC);

        if (JOptionPane.showConfirmDialog(this, p, "Add New User", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String f = fullF.getText().trim(), u = userF.getText().trim(), m = emailF.getText().trim();
            String pw = new String(passF.getPassword());
            if (f.isEmpty() || u.isEmpty() || m.isEmpty() || pw.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please fill in all fields.", "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!u.matches("[A-Za-z0-9_]{3,30}")) {
                JOptionPane.showMessageDialog(this, "Username must be 3-30 letters, numbers, or underscore (_) only.",
                        "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid email address.", "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (pw.length() < 6) {
                JOptionPane.showMessageDialog(this, "Password must be at least 6 characters.",
                        "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String err = DB.createUserByAdmin(f, u, m, pw, (String) roleC.getSelectedItem(), (String) statusC.getSelectedItem());
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            reloadAll();
        }
    }

    private void editUserDialog(Account acc) {
        Theme.Field fullF = new Theme.Field("Full Name"); fullF.setText(acc.fullName);
        Theme.Field emailF = new Theme.Field("Email"); emailF.setText(acc.email);
        JComboBox<String> roleC = new JComboBox<>(new String[]{"user", "admin"});
        roleC.setFont(Theme.font(Font.PLAIN, 14));
        roleC.setBackground(Color.WHITE);
        roleC.setSelectedItem(acc.role == null ? "user" : acc.role.toLowerCase());
        JComboBox<String> statusC = new JComboBox<>(new String[]{"Active", "Blocked"});
        statusC.setFont(Theme.font(Font.PLAIN, 14));
        statusC.setBackground(Color.WHITE);
        statusC.setSelectedItem(acc.status);
        Theme.PasswordBox newPassF = Theme.password("Leave blank to keep current");

        JPanel p = userFormPanel(370);
        addUserFormRow(p, "Full Name:", fullF);
        addUserFormRow(p, "Email Address:", emailF);
        addUserFormRow(p, "Role:", roleC);
        addUserFormRow(p, "Status:", statusC);
        addUserFormRow(p, "Reset Password (leave blank to keep):", newPassF);

        if (JOptionPane.showConfirmDialog(this, p, "Edit User @" + acc.username, JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String f = fullF.getText().trim(), m = emailF.getText().trim();
            String newPw = new String(newPassF.getPassword());
            if (f.isEmpty() || !m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                JOptionPane.showMessageDialog(this, "Please enter a valid name and email.", "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (!newPw.isEmpty() && newPw.length() < 6) {
                JOptionPane.showMessageDialog(this, "New password must be at least 6 characters.", "Invalid input", JOptionPane.WARNING_MESSAGE);
                return;
            }
            if (acc.username.equalsIgnoreCase(username) && "Blocked".equals(statusC.getSelectedItem())) {
                JOptionPane.showMessageDialog(this, "You cannot block your own currently logged-in account.",
                        "Action denied", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String err = DB.updateUserByAdmin(acc.id, f, m, (String) roleC.getSelectedItem(), (String) statusC.getSelectedItem());
            if (err != null) {
                JOptionPane.showMessageDialog(this, err, "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!newPw.isEmpty()) {
                String pwErr = DB.resetPasswordByAdmin(acc.id, newPw);
                if (pwErr != null) {
                    JOptionPane.showMessageDialog(this, pwErr, "Password Reset Error", JOptionPane.ERROR_MESSAGE);
                }
            }
            reloadAll();
        }
    }

    private void deleteUser(Account acc) {
        if (acc.username.equalsIgnoreCase(username)) {
            JOptionPane.showMessageDialog(this, "You cannot delete your own active admin account.",
                    "Action denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete user \"" + acc.fullName + "\" (@" + acc.username + ")?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            if (!DB.deleteUserByAdmin(acc.id))
                JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
            reloadAll();
        }
    }

    private void refreshProfileNames() {
        String displayName = Login.display(username);
        dashWelcomeLbl.setText("Welcome back, " + displayName + "!");
        sidebarNameLbl.setText(displayName);
        usrBadgeNameLbl.setText(displayName);
        reloadAll();
    }

    private void showAdminNotifications() {
        List<NotificationItem> list = DB.loadNotifications("admin");
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No claim requests or notifications right now.",
                    "Notifications", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        StringBuilder sb = new StringBuilder();
        DateTimeFormatter nf = DateTimeFormatter.ofPattern("MMM dd, hh:mm a");
        for (NotificationItem n : list) {
            sb.append(n.isRead ? "  " : "* [NEW] ");
            sb.append(n.message);
            if (n.createdAt != null) sb.append("  (").append(n.createdAt.format(nf)).append(")");
            sb.append("\n\n");
        }
        JTextArea area = new JTextArea(sb.toString(), 12, 50);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Admin Notifications & Claim Requests",
                JOptionPane.INFORMATION_MESSAGE);
        DB.markAllRead("admin");
        reloadAll();
    }

    private void reloadAll() {
        List<Item> freshItems = DB.loadItems();
        List<Account> freshUsers = DB.loadAllUsers();

        int unreadAdmin = DB.unreadCount("admin");
        notifBtn.setText("Notifications (" + unreadAdmin + ")");
        notifBtn.style(unreadAdmin > 0 ? Theme.YELLOW : Color.WHITE, Theme.NAVY,
                unreadAdmin > 0 ? Theme.YELLOW : Theme.LINE);

        if (freshItems == null || freshUsers == null) {
            sysTitleLbl.setText("Database Offline");
            sysTitleLbl.setForeground(Theme.RED);
            sysSubLbl.setText("Check XAMPP MySQL connection.");
            return;
        }
        items.clear(); items.addAll(freshItems);
        accounts.clear(); accounts.addAll(freshUsers);

        sysTitleLbl.setText("All Systems Online");
        sysTitleLbl.setForeground(Theme.GREEN);
        sysSubLbl.setText("Database and services are running properly.");

        LocalDate weekAgo = LocalDate.now().minusDays(7);
        long foundCount = items.stream().filter(i -> "FOUND".equalsIgnoreCase(i.type)).count();
        long lostCount = items.stream().filter(i -> "LOST".equalsIgnoreCase(i.type)).count();
        long totalDelta = items.stream().filter(i -> i.createdAt != null && !i.createdAt.toLocalDate().isBefore(weekAgo)).count();
        long foundDelta = items.stream().filter(i -> "FOUND".equalsIgnoreCase(i.type) && i.createdAt != null && !i.createdAt.toLocalDate().isBefore(weekAgo)).count();
        long lostDelta = items.stream().filter(i -> "LOST".equalsIgnoreCase(i.type) && i.createdAt != null && !i.createdAt.toLocalDate().isBefore(weekAgo)).count();
        long usersDelta = accounts.stream().filter(a -> a.created != null && !a.created.isBefore(weekAgo)).count();

        dTotalItems.setText(String.valueOf(items.size())); dTotalDelta.setText("+" + totalDelta);
        dFoundItems.setText(String.valueOf(foundCount)); dFoundDelta.setText("+" + foundDelta);
        dLostItems.setText(String.valueOf(lostCount));   dLostDelta.setText("+" + lostDelta);
        dTotalUsers.setText(String.valueOf(accounts.size())); dUsersDelta.setText("+" + usersDelta);

        chartTotal = items.size();
        if (chartTotal == 0) {
            chartFoundPct = 0; chartLostPct = 0; chartPendPct = 0;
        } else {
            long pendItems = items.stream().filter(i -> "Pending".equalsIgnoreCase(i.status) || "Under Review".equalsIgnoreCase(i.status)).count();
            long revFound = items.stream().filter(i -> !("Pending".equalsIgnoreCase(i.status) || "Under Review".equalsIgnoreCase(i.status)) && "FOUND".equalsIgnoreCase(i.type)).count();
            long revLost = items.stream().filter(i -> !("Pending".equalsIgnoreCase(i.status) || "Under Review".equalsIgnoreCase(i.status)) && "LOST".equalsIgnoreCase(i.type)).count();
            chartFoundPct = (int) Math.round(revFound * 100.0 / chartTotal);
            chartLostPct = Math.min(100 - chartFoundPct, (int) Math.round(revLost * 100.0 / chartTotal));
            chartPendPct = pendItems == 0 ? 0 : Math.max(0, 100 - chartFoundPct - chartLostPct);
        }
        legFound.setText(chartFoundPct + "%");
        legLost.setText(chartLostPct + "%");
        legPend.setText(chartPendPct + "%");
        if (donutChart != null) donutChart.repaint();

        recentShown.clear();
        recentModel.setRowCount(0);
        int idx = 1;
        for (Item i : items) {
            if (recentShown.size() >= 5) break;
            recentShown.add(i);
            recentModel.addRow(new Object[]{
                    idx++, i.name, i.brand.isEmpty() ? "\u2014" : i.brand, i.category, i.status,
                    i.date == null ? "-" : i.date.format(FMT)
            });
        }

        long activeCount = accounts.stream().filter(a -> !"Blocked".equalsIgnoreCase(a.status)).count();
        long blockedCount = accounts.stream().filter(a -> "Blocked".equalsIgnoreCase(a.status)).count();
        LocalDate now = LocalDate.now();
        long newMonth = accounts.stream().filter(a -> a.created != null
                && a.created.getYear() == now.getYear() && a.created.getMonth() == now.getMonth()).count();

        uTotalLbl.setText(String.valueOf(accounts.size()));
        uActiveLbl.setText(String.valueOf(activeCount));
        uBlockedLbl.setText(String.valueOf(blockedCount));
        uNewMonthLbl.setText(String.valueOf(newMonth));

        refreshManageTable();
        refreshAnalytics();
        refreshUsersTable();
    }

    private void refreshManageTable() {
        String q = itemSearch.getText().trim().toLowerCase();
        String[] words = q.isEmpty() ? new String[0] : q.split("\\s+");
        String typeSel = String.valueOf(itemTypeFilter.getSelectedItem());
        String statusSel = String.valueOf(itemStatusFilter.getSelectedItem());

        manageShown.clear();
        manageModel.setRowCount(0);
        int idx = 1;
        for (Item i : items) {
            if (!"All Types".equals(typeSel) && !i.type.equalsIgnoreCase(typeSel)) continue;
            if (!"All Status".equals(statusSel) && !i.status.equalsIgnoreCase(statusSel)) continue;
            if (!Arrays.stream(words).allMatch(w -> i.text().contains(w))) continue;
            manageShown.add(i);
            manageModel.addRow(new Object[]{
                    idx++, user.thumbOrDash(i), i.name, i.brand.isEmpty() ? "\u2014" : i.brand,
                    i.color, i.category, i.location, i.reporter, i.status,
                    i.date == null ? "-" : i.date.format(FMT)
            });
        }
    }

    private void refreshAnalytics() {
        StringBuilder sb = new StringBuilder();
        sb.append("=====================================================================\n");
        sb.append("              FINDBACK LOST & FOUND - SYSTEM REPORT SUMMARY          \n");
        sb.append("=====================================================================\n");
        sb.append("Generated: ").append(LocalDateTime.now().format(TS_FMT)).append("\n");
        sb.append("Total Item Reports : ").append(items.size()).append("\n");
        sb.append("Total Users        : ").append(accounts.size()).append("\n\n");

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        Map<String, Integer> byCat = new LinkedHashMap<>();
        for (Item i : items) {
            byStatus.merge(i.status, 1, Integer::sum);
            byCat.merge(i.category, 1, Integer::sum);
        }
        sb.append("--- BREAKDOWN BY STATUS ---\n");
        byStatus.forEach((k, v) -> sb.append(String.format("  %-18s : %d%n", k, v)));
        sb.append("\n--- BREAKDOWN BY CATEGORY ---\n");
        byCat.forEach((k, v) -> sb.append(String.format("  %-18s : %d%n", k, v)));
        sb.append("\n--- RECENT NOTIFICATIONS / CLAIM REQUESTS (ADMIN) ---\n");
        List<NotificationItem> logs = DB.loadNotifications("admin");
        if (logs.isEmpty()) {
            sb.append("  No recent claim requests.\n");
        } else {
            for (NotificationItem n : logs) {
                sb.append("  * ").append(n.message).append("\n");
            }
        }
        analyticsArea.setText(sb.toString());
        analyticsArea.setCaretPosition(0);
    }

    private void refreshUsersTable() {
        String q = userSearch.getText().trim().toLowerCase();
        String roleSel = String.valueOf(roleFilter.getSelectedItem());
        String statusSel = String.valueOf(userStatusFilter.getSelectedItem());

        filteredUsers.clear();
        for (Account a : accounts) {
            if ("User".equals(roleSel) && !"user".equalsIgnoreCase(a.role)) continue;
            if ("Admin".equals(roleSel) && !"admin".equalsIgnoreCase(a.role)) continue;
            if (!"All Status".equals(statusSel) && !a.status.equalsIgnoreCase(statusSel)) continue;
            if (!q.isEmpty()) {
                String hay = (a.id + " " + a.fullName + " " + a.username + " " + a.email).toLowerCase();
                if (!hay.contains(q)) continue;
            }
            filteredUsers.add(a);
        }

        int total = filteredUsers.size();
        int totalPages = Math.max(1, (int) Math.ceil(total / (double) USERS_PER_PAGE));
        if (userPage > totalPages) userPage = totalPages;
        if (userPage < 1) userPage = 1;

        int start = (userPage - 1) * USERS_PER_PAGE;
        int end = Math.min(start + USERS_PER_PAGE, total);

        pageUsers.clear();
        usersModel.setRowCount(0);
        for (int idx = start; idx < end; idx++) {
            Account a = filteredUsers.get(idx);
            pageUsers.add(a);
            usersModel.addRow(new Object[]{
                    idx + 1,
                    a.fullName + " (@" + a.username + ")",
                    a.email,
                    "admin".equalsIgnoreCase(a.role) ? "Administrator" : "User",
                    a.status,
                    a.createdAt == null ? "-" : a.createdAt.format(TS_FMT),
                    ""
            });
        }

        pageInfoLbl.setText(total == 0 ? "Showing 0 of 0 users"
                : "Showing " + (start + 1) + " \u2013 " + end + " of " + total + " users");

        pageBtnsPanel.removeAll();
        Theme.RoundButton prev = new Theme.RoundButton("< Previous", Color.WHITE,
                userPage > 1 ? Theme.NAVY : Theme.GRAY, Theme.LINE);
        prev.setMargin(new Insets(6, 12, 6, 12));
        prev.setEnabled(userPage > 1);
        prev.addActionListener(e -> { userPage--; refreshUsersTable(); });
        pageBtnsPanel.add(prev);

        for (int p = 1; p <= totalPages; p++) {
            int pg = p;
            boolean cur = pg == userPage;
            Theme.RoundButton pb = new Theme.RoundButton(String.valueOf(pg),
                    cur ? Theme.NAVY : Color.WHITE, cur ? Color.WHITE : Theme.NAVY, Theme.LINE);
            pb.setMargin(new Insets(6, 12, 6, 12));
            pb.addActionListener(e -> { userPage = pg; refreshUsersTable(); });
            pageBtnsPanel.add(pb);
        }

        Theme.RoundButton next = new Theme.RoundButton("Next >", Color.WHITE,
                userPage < totalPages ? Theme.NAVY : Theme.GRAY, Theme.LINE);
        next.setMargin(new Insets(6, 12, 6, 12));
        next.setEnabled(userPage < totalPages);
        next.addActionListener(e -> { userPage++; refreshUsersTable(); });
        pageBtnsPanel.add(next);

        pageBtnsPanel.revalidate();
        pageBtnsPanel.repaint();
    }
}
