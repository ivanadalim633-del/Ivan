import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.QuadCurve2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

public class user extends JFrame {
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("MMM dd, yyyy");
    private static final DateTimeFormatter CLOCK_DATE = DateTimeFormatter.ofPattern("MMMM d, yyyy");
    private static final DateTimeFormatter CLOCK_TIME = DateTimeFormatter.ofPattern("hh:mm a");

    static final List<Item> ITEMS = new ArrayList<>();
    protected final String username;

    private final CardLayout cards = new CardLayout();
    private final JPanel mainCards = new JPanel(cards);
    private final List<Theme.RoundButton> menuBtns = new ArrayList<>();
    private final String[] menuIcons = {"home", "box", "report", "settings", "logout"};
    private final Timer clockTimer;

    private final JLabel welcomeNameLbl;
    private final JLabel clockDateLbl = Theme.label("", Font.PLAIN, 12, Color.WHITE);
    private final JLabel clockTimeLbl = Theme.label("", Font.PLAIN, 12, Color.WHITE);
    private final JLabel myCountLbl = Theme.label("0", Font.BOLD, 30, Theme.NAVY);
    private final JLabel availCountLbl = Theme.label("0", Font.BOLD, 30, Theme.NAVY);
    private final JLabel claimedCountLbl = Theme.label("0", Font.BOLD, 30, Theme.NAVY);
    private final JLabel notifCountLbl = Theme.label("0", Font.BOLD, 30, Theme.NAVY);
    private final JLabel sysTitleLbl = Theme.label("All Systems Online", Font.BOLD, 15, Theme.GREEN);
    private final JLabel sysSubLbl = Theme.label("The system is running properly.", Font.PLAIN, 12, Theme.GRAY);
    private final DefaultTableModel recentModel = new DefaultTableModel(
            new String[]{"#", "Photo", "Item Name", "Category", "Status", "Date Reported"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable recentTable = new JTable(recentModel);
    private final List<Item> recentList = new ArrayList<>();

    private final Theme.Field searchField = new Theme.Field("Search items by name, brand, color, category, or location...");
    private final JComboBox<String> typeBox = new JComboBox<>(new String[]{"All Types", "LOST", "FOUND"});
    private final JComboBox<String> statusBox = new JComboBox<>(
            new String[]{"All Status", "Pending", "Under Review", "Found", "Lost", "Available", "Claimed"});
    private final JLabel browseTitle = Theme.label("All Campus Reports", Font.BOLD, 24, Theme.NAVY);
    private final DefaultTableModel browseModel = new DefaultTableModel(
            new String[]{"#", "Photo", "Item Name", "Brand", "Category", "Location", "Type", "Status", "Date Reported"}, 0) {
        @Override public boolean isCellEditable(int r, int c) { return false; }
    };
    private final JTable browseTable = new JTable(browseModel);
    private final List<Item> browseList = new ArrayList<>();
    private final Theme.RoundButton editMyBtn = new Theme.RoundButton("Edit My Report", Theme.BLUE, Color.WHITE, null);
    private final Theme.RoundButton deleteMyBtn = new Theme.RoundButton("Delete My Report", Theme.RED, Color.WHITE, null);
    private boolean myOnlyMode = false;

    public user(String username) {
        super("FindBack - User Dashboard");
        this.username = username;
        this.welcomeNameLbl = Theme.label(Login.display(username) + "!", Font.BOLD, 30, Theme.YELLOW);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);

        mainCards.setBackground(Theme.BG);
        mainCards.add(buildDashboardView(), "DASH");
        mainCards.add(buildBrowseView(), "BROWSE");
        add(mainCards, BorderLayout.CENTER);

        clockTimer = new Timer(1000, e -> updateClock());
        clockTimer.start();
        updateClock();

        reload();
        showView("DASH", 0);
    }

    private void updateClock() {
        LocalDateTime now = LocalDateTime.now();
        clockDateLbl.setText(now.format(CLOCK_DATE));
        clockTimeLbl.setText(now.format(CLOCK_TIME));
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
        s.setBorder(new EmptyBorder(24, 18, 24, 18));

        JPanel brand = Theme.brand();
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);
        brand.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
        s.add(brand);
        s.add(Box.createVerticalStrut(34));

        addMenu(s, "Dashboard", "home", () -> { myOnlyMode = false; reload(); showView("DASH", 0); });
        addMenu(s, "Browse Items", "box", () -> openBrowse(false, "All Status"));
        addMenu(s, "My Reports", "report", () -> openMyReports());
        addMenu(s, "Settings", "settings", () -> SettingsDialog.open(this, username,
                () -> welcomeNameLbl.setText(Login.display(username) + "!")));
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

    private void addMenu(JPanel s, String text, String iconKind, Runnable action) {
        Theme.RoundButton b = new Theme.RoundButton(text, Theme.NAVY, Color.WHITE, null);
        b.setIcon(Theme.icon(iconKind, 18, Color.WHITE));
        b.setIconTextGap(12);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setMargin(new Insets(14, 18, 14, 18));
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        b.addActionListener(e -> action.run());
        menuBtns.add(b);
        s.add(b);
        s.add(Box.createVerticalStrut(10));
    }

    private void showView(String cardName, int activeIdx) {
        cards.show(mainCards, cardName);
        for (int i = 0; i < menuBtns.size(); i++) {
            boolean active = i == activeIdx;
            Theme.RoundButton b = menuBtns.get(i);
            b.style(active ? Theme.YELLOW : Theme.NAVY, active ? Theme.NAVY : Color.WHITE, null);
            b.setIcon(Theme.icon(menuIcons[i], 18, active ? Theme.NAVY : Color.WHITE));
        }
    }

    private JComponent buildDashboardView() {
        JPanel root = new JPanel();
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setBackground(Theme.BG);
        root.setBorder(new EmptyBorder(20, 26, 20, 26));

        JPanel banner = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                g2.setColor(Theme.NAVY);
                g2.fillRoundRect(0, 0, w, h, 24, 24);
                g2.setColor(new Color(0x0D286B));
                g2.fillOval(w - 360, -40, 320, 220);
                g2.setColor(Theme.YELLOW);
                g2.fill(new QuadCurve2D.Float(w - 260, h, w - 120, h - 24, w, h - 42));
                g2.setColor(Theme.NAVY);
                g2.fillRect(w - 260, h - 1, 260, 1);
                g2.dispose();
            }
        };
        banner.setOpaque(false);
        banner.setBorder(new EmptyBorder(22, 28, 22, 28));
        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setPreferredSize(new Dimension(0, 140));
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));

        JPanel bLeft = new JPanel(new FlowLayout(FlowLayout.LEFT, 22, 0));
        bLeft.setOpaque(false);
        bLeft.add(avatarBadge());

        JPanel bText = new JPanel();
        bText.setOpaque(false);
        bText.setLayout(new BoxLayout(bText, BoxLayout.Y_AXIS));
        bText.add(Theme.label("Welcome back,", Font.BOLD, 16, Color.WHITE));
        bText.add(welcomeNameLbl);
        bText.add(Box.createVerticalStrut(4));
        bText.add(Theme.label("Together, let's find what you're looking for.", Font.PLAIN, 13, new Color(0xD8E3FA)));
        bLeft.add(bText);
        banner.add(bLeft, BorderLayout.WEST);

        JPanel clockPill = new Theme.RoundPanel(18, new Color(0x0E235E), new Color(0x28438C));
        clockPill.setLayout(new FlowLayout(FlowLayout.CENTER, 10, 8));
        clockPill.add(new JLabel(Theme.icon("calendar", 14, new Color(0xD8E3FA))));
        clockPill.add(clockDateLbl);
        clockPill.add(Theme.label("|", Font.PLAIN, 12, new Color(0x7C93CC)));
        clockPill.add(new JLabel(Theme.icon("clock", 14, new Color(0xD8E3FA))));
        clockPill.add(clockTimeLbl);
        JPanel bRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        bRight.setOpaque(false);
        bRight.add(clockPill);
        banner.add(bRight, BorderLayout.EAST);

        root.add(banner);
        root.add(Box.createVerticalStrut(18));

        JPanel stats = new JPanel(new GridLayout(1, 4, 18, 0));
        stats.setOpaque(false);
        stats.setAlignmentX(Component.LEFT_ALIGNMENT);
        stats.setPreferredSize(new Dimension(0, 96));
        stats.setMaximumSize(new Dimension(Integer.MAX_VALUE, 96));

        stats.add(statCard(myCountLbl, "My Reports", new Color(0xE8F0FE), new Color(0xD5E4FC),
                Theme.BLUE, "box", () -> openMyReports()));
        stats.add(statCard(availCountLbl, "Available Items", new Color(0xFEF6E2), new Color(0xFCEBC2),
                Theme.AMBER, "box", () -> openBrowse(false, "Available")));
        stats.add(statCard(claimedCountLbl, "Claimed Items", new Color(0xE5F7EE), new Color(0xCEF0DF),
                Theme.GREEN, "check", () -> openBrowse(false, "Claimed")));
        stats.add(statCard(notifCountLbl, "New Notifications", new Color(0xEFEAFF), new Color(0xE2D7FE),
                Theme.PURPLE, "bell", () -> showNotifications()));
        root.add(stats);
        root.add(Box.createVerticalStrut(18));

        Theme.RoundPanel recentCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        recentCard.setLayout(new BorderLayout(0, 12));
        recentCard.setBorder(new EmptyBorder(16, 20, 16, 20));
        recentCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        recentCard.setPreferredSize(new Dimension(0, 310));
        recentCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 330));

        JPanel rHead = new JPanel(new BorderLayout());
        rHead.setOpaque(false);
        JLabel rTitle = Theme.label("Recent Reports", Font.BOLD, 18, Theme.NAVY);
        rTitle.setIcon(Theme.icon("report", 20, Theme.BLUE));
        rTitle.setIconTextGap(10);
        rHead.add(rTitle, BorderLayout.WEST);
        JLabel viewAll = Theme.label("View All \u2192", Font.BOLD, 13, Theme.BLUE);
        viewAll.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        viewAll.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { openBrowse(false, "All Status"); }
        });
        rHead.add(viewAll, BorderLayout.EAST);
        recentCard.add(rHead, BorderLayout.NORTH);

        styleTable(recentTable, 4);
        recentTable.getColumnModel().getColumn(0).setPreferredWidth(45);
        recentTable.getColumnModel().getColumn(1).setPreferredWidth(64);
        recentTable.getColumnModel().getColumn(2).setPreferredWidth(220);
        recentTable.getColumnModel().getColumn(3).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(4).setPreferredWidth(150);
        recentTable.getColumnModel().getColumn(5).setPreferredWidth(140);
        recentTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = recentTable.getSelectedRow();
                    if (row >= 0 && row < recentList.size()) showItemDetails(recentList.get(row));
                }
            }
        });
        JScrollPane rsp = new JScrollPane(recentTable);
        rsp.setBorder(new LineBorder(new Color(0xEEF2F9)));
        rsp.getViewport().setBackground(Color.WHITE);
        recentCard.add(rsp, BorderLayout.CENTER);
        root.add(recentCard);
        root.add(Box.createVerticalStrut(18));

        JPanel bottom = new JPanel(new GridBagLayout());
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);
        bottom.setPreferredSize(new Dimension(0, 128));
        bottom.setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;

        Theme.RoundPanel quickCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        quickCard.setLayout(new BorderLayout(0, 12));
        quickCard.setBorder(new EmptyBorder(14, 20, 16, 20));
        quickCard.add(Theme.label("Quick Actions", Font.BOLD, 16, Theme.NAVY), BorderLayout.NORTH);

        JPanel qBtns = new JPanel(new GridLayout(1, 4, 12, 0));
        qBtns.setOpaque(false);
        Theme.RoundButton qa1 = new Theme.RoundButton("Report Lost", Theme.NAVY, Color.WHITE, null);
        qa1.setIcon(Theme.icon("search", 16, Color.WHITE));
        qa1.setIconTextGap(8);
        qa1.addActionListener(e -> new ReportForm(this, username, null, "LOST", this::reload).setVisible(true));

        Theme.RoundButton qa2 = new Theme.RoundButton("Report Found", Theme.YELLOW, Theme.NAVY, null);
        qa2.setIcon(Theme.icon("plus", 16, Theme.NAVY));
        qa2.setIconTextGap(8);
        qa2.addActionListener(e -> new ReportForm(this, username, null, "FOUND", this::reload).setVisible(true));

        Theme.RoundButton qa3 = new Theme.RoundButton("My Reports", new Color(0xE8F0FE), Theme.NAVY, new Color(0xD0DDF8));
        qa3.setIcon(Theme.icon("report", 16, Theme.NAVY));
        qa3.setIconTextGap(8);
        qa3.addActionListener(e -> openMyReports());

        Theme.RoundButton qa4 = new Theme.RoundButton("Browse Items", new Color(0xE8F0FE), Theme.NAVY, new Color(0xD0DDF8));
        qa4.setIcon(Theme.icon("box", 16, Theme.NAVY));
        qa4.setIconTextGap(8);
        qa4.addActionListener(e -> openBrowse(false, "Available"));

        qBtns.add(qa1); qBtns.add(qa2); qBtns.add(qa3); qBtns.add(qa4);
        quickCard.add(qBtns, BorderLayout.CENTER);

        Theme.RoundPanel sysCard = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        sysCard.setLayout(new BorderLayout(0, 10));
        sysCard.setBorder(new EmptyBorder(14, 20, 16, 20));
        sysCard.add(Theme.label("System Status", Font.BOLD, 16, Theme.NAVY), BorderLayout.NORTH);

        Theme.RoundPanel sysInner = new Theme.RoundPanel(14, new Color(0xE8F8EE), new Color(0xBFEBD0));
        sysInner.setLayout(new BorderLayout(12, 0));
        sysInner.setBorder(new EmptyBorder(10, 14, 10, 14));
        JLabel okBadge = new JLabel(Theme.icon("check", 20, Theme.GREEN));
        JPanel sysTxt = new JPanel();
        sysTxt.setOpaque(false);
        sysTxt.setLayout(new BoxLayout(sysTxt, BoxLayout.Y_AXIS));
        sysTxt.add(sysTitleLbl);
        sysTxt.add(sysSubLbl);
        sysInner.add(okBadge, BorderLayout.WEST);
        sysInner.add(sysTxt, BorderLayout.CENTER);
        sysInner.add(signalBars(), BorderLayout.EAST);
        sysCard.add(sysInner, BorderLayout.CENTER);

        g.gridx = 0; g.weightx = 0.68; g.insets = new Insets(0, 0, 0, 16);
        bottom.add(quickCard, g);
        g.gridx = 1; g.weightx = 0.32; g.insets = new Insets(0, 0, 0, 0);
        bottom.add(sysCard, g);
        root.add(bottom);

        JScrollPane sp = new JScrollPane(root, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        return sp;
    }

    private JComponent avatarBadge() {
        return new JComponent() {
            { setPreferredSize(new Dimension(78, 78)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xDCE6F7));
                g2.fillOval(2, 2, 72, 72);
                g2.setColor(new Color(0x7B8AA8));
                g2.fillOval(25, 16, 26, 26);
                g2.fillArc(15, 44, 46, 36, 0, 180);
                g2.setColor(Theme.YELLOW);
                g2.fillOval(50, 50, 24, 24);
                Theme.icon("check", 16, Theme.NAVY).paintIcon(this, g2, 54, 54);
                g2.dispose();
            }
        };
    }

    private JComponent signalBars() {
        return new JComponent() {
            { setPreferredSize(new Dimension(54, 34)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0x6EE79D));
                int[] hs = {10, 15, 21, 27, 32};
                for (int i = 0; i < hs.length; i++) {
                    if (i == hs.length - 1) g2.setColor(Theme.GREEN);
                    g2.fillRoundRect(i * 10, 34 - hs[i], 6, hs[i], 3, 3);
                }
                g2.dispose();
            }
        };
    }

    private JComponent statCard(JLabel numLbl, String labelText, Color bg, Color border, Color accent,
                                String iconKind, Runnable onClick) {
        Theme.RoundPanel c = new Theme.RoundPanel(18, bg, border);
        c.setLayout(new BorderLayout(12, 0));
        c.setBorder(new EmptyBorder(14, 16, 14, 16));
        c.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JComponent badge = new JComponent() {
            { setPreferredSize(new Dimension(48, 48)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.fillOval(0, 4, 44, 44);
                Theme.icon(iconKind, 22, accent).paintIcon(this, g2, 11, 15);
                g2.dispose();
            }
        };

        JPanel txt = new JPanel();
        txt.setOpaque(false);
        txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        txt.add(Box.createVerticalGlue());
        txt.add(numLbl);
        txt.add(Theme.label(labelText, Font.PLAIN, 12, new Color(0x374151)));
        txt.add(Box.createVerticalGlue());

        JLabel arrow = Theme.label("\u2192", Font.BOLD, 16, accent);
        c.add(badge, BorderLayout.WEST);
        c.add(txt, BorderLayout.CENTER);
        c.add(arrow, BorderLayout.EAST);
        c.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { onClick.run(); }
        });
        return c;
    }

    private JComponent buildBrowseView() {
        JPanel p = new JPanel(new BorderLayout(0, 16));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(24, 28, 24, 28));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(browseTitle, BorderLayout.WEST);

        Theme.RoundButton addNew = new Theme.RoundButton("+ Report Lost / Found Item", Theme.YELLOW, Theme.NAVY, null);
        addNew.addActionListener(e -> new ReportForm(this, username, null, null, this::reload).setVisible(true));
        top.add(addNew, BorderLayout.EAST);
        p.add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);

        Theme.RoundPanel filters = new Theme.RoundPanel(16, Color.WHITE, Theme.LINE);
        filters.setLayout(new BoxLayout(filters, BoxLayout.X_AXIS));
        filters.setBorder(new EmptyBorder(10, 14, 10, 14));
        searchField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refreshBrowse(); }
            public void removeUpdate(DocumentEvent e) { refreshBrowse(); }
            public void changedUpdate(DocumentEvent e) { refreshBrowse(); }
        });
        typeBox.setMaximumSize(new Dimension(130, 40));
        typeBox.setBackground(Color.WHITE);
        typeBox.addActionListener(e -> refreshBrowse());

        statusBox.setMaximumSize(new Dimension(150, 40));
        statusBox.setBackground(Color.WHITE);
        statusBox.addActionListener(e -> refreshBrowse());

        Theme.RoundButton clearBtn = new Theme.RoundButton("Reset", Theme.BG, Theme.NAVY, Theme.LINE);
        clearBtn.addActionListener(e -> {
            searchField.setText("");
            typeBox.setSelectedIndex(0);
            statusBox.setSelectedIndex(0);
            refreshBrowse();
        });

        filters.add(searchField);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(typeBox);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(statusBox);
        filters.add(Box.createHorizontalStrut(10));
        filters.add(clearBtn);
        center.add(filters, BorderLayout.NORTH);

        styleTable(browseTable, 7);
        int[] widths = {50, 64, 160, 110, 110, 140, 80, 125, 115};
        for (int i = 0; i < widths.length; i++) browseTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        browseTable.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    int row = browseTable.getSelectedRow();
                    if (row >= 0 && row < browseList.size()) showItemDetails(browseList.get(row));
                }
            }
        });
        JScrollPane sp = new JScrollPane(browseTable);
        sp.setBorder(new LineBorder(Theme.LINE));
        sp.getViewport().setBackground(Color.WHITE);
        center.add(sp, BorderLayout.CENTER);

        JPanel foot = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        foot.setOpaque(false);
        Theme.RoundButton viewBtn = new Theme.RoundButton("View Details / Claim", Theme.NAVY, Color.WHITE, null);
        viewBtn.addActionListener(e -> {
            int row = browseTable.getSelectedRow();
            if (row < 0 || row >= browseList.size()) {
                JOptionPane.showMessageDialog(this, "Please select an item from the table first.", "Select item", JOptionPane.INFORMATION_MESSAGE);
                return;
            }
            showItemDetails(browseList.get(row));
        });
        editMyBtn.addActionListener(e -> editSelectedMyReport());
        deleteMyBtn.addActionListener(e -> deleteSelectedMyReport());
        foot.add(viewBtn);
        foot.add(editMyBtn);
        foot.add(deleteMyBtn);
        foot.add(Theme.label("Tip: Double-click any row to view photo & details.", Font.ITALIC, 12, Theme.GRAY));
        center.add(foot, BorderLayout.SOUTH);

        p.add(center, BorderLayout.CENTER);
        return p;
    }

    private void openMyReports() {
        myOnlyMode = true;
        browseTitle.setText("My Submitted Reports");
        statusBox.setSelectedIndex(0);
        typeBox.setSelectedIndex(0);
        editMyBtn.setVisible(true);
        deleteMyBtn.setVisible(true);
        reload();
        showView("BROWSE", 2);
    }

    private void openBrowse(boolean myOnly, String initialStatus) {
        myOnlyMode = myOnly;
        browseTitle.setText(myOnly ? "My Submitted Reports" : "Browse Campus Reports");
        typeBox.setSelectedIndex(0);
        statusBox.setSelectedItem(initialStatus);
        editMyBtn.setVisible(myOnly);
        deleteMyBtn.setVisible(myOnly);
        reload();
        showView("BROWSE", myOnly ? 2 : 1);
    }

    private void editSelectedMyReport() {
        int row = browseTable.getSelectedRow();
        if (row < 0 || row >= browseList.size()) {
            JOptionPane.showMessageDialog(this, "Select one of your reports to edit.", "No selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Item it = browseList.get(row);
        if (!it.reporter.equalsIgnoreCase(username)) {
            JOptionPane.showMessageDialog(this, "You can only edit your own reports.", "Permission denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        new ReportForm(this, username, it, null, this::reload).setVisible(true);
    }

    private void deleteSelectedMyReport() {
        int row = browseTable.getSelectedRow();
        if (row < 0 || row >= browseList.size()) {
            JOptionPane.showMessageDialog(this, "Select one of your reports to delete.", "No selection", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        Item it = browseList.get(row);
        if (!it.reporter.equalsIgnoreCase(username)) {
            JOptionPane.showMessageDialog(this, "You can only delete your own reports.", "Permission denied", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete report \"" + it.name + "\"?", "Confirm Delete",
                JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
            if (!DB.deleteItem(it.id))
                JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
            reload();
        }
    }

    private void showNotifications() {
        List<NotificationItem> list = DB.loadNotifications(username);
        if (list.isEmpty()) {
            JOptionPane.showMessageDialog(this, "You have no notifications right now.", "Notifications", JOptionPane.INFORMATION_MESSAGE);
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
        JTextArea area = new JTextArea(sb.toString(), 12, 46);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setFont(Theme.font(Font.PLAIN, 13));
        JOptionPane.showMessageDialog(this, new JScrollPane(area), "Notifications", JOptionPane.INFORMATION_MESSAGE);
        DB.markAllRead(username);
        reload();
    }

    static void styleTable(JTable table, int statusCol) {
        table.setRowHeight(48);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFont(Theme.font(Font.PLAIN, 13));
        table.setSelectionBackground(new Color(0xE3EDFF));
        table.setSelectionForeground(Theme.NAVY);
        table.setFillsViewportHeight(true);

        JTableHeader h = table.getTableHeader();
        h.setPreferredSize(new Dimension(0, 40));
        h.setReorderingAllowed(false);
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean s, boolean f, int r, int c) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, v, s, f, r, c);
                l.setOpaque(true);
                l.setBackground(Theme.NAVY);
                l.setForeground(Color.WHITE);
                l.setFont(Theme.font(Font.BOLD, 12));
                l.setHorizontalAlignment(c <= 1 || c == statusCol ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new EmptyBorder(0, c <= 1 ? 4 : 12, 0, 8));
                return l;
            }
        });

        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
                boolean pic = v instanceof Icon;
                JLabel l = (JLabel) super.getTableCellRendererComponent(t, pic ? null : v, sel, f, r, c);
                l.setIcon(pic ? (Icon) v : null);
                l.setHorizontalAlignment(c <= 1 ? SwingConstants.CENTER : SwingConstants.LEFT);
                l.setBorder(new CompoundBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)),
                        new EmptyBorder(0, c <= 1 ? 4 : 12, 0, 8)));
                l.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
                l.setFont(Theme.font(c == 2 ? Font.BOLD : Font.PLAIN, c == 1 ? 11 : 13));
                l.setForeground(c == 0 || c == 1 ? Theme.GRAY : new Color(0x1F2937));
                return l;
            }
        });
        table.getColumnModel().getColumn(statusCol).setCellRenderer(new Theme.StatusPillRenderer());
    }

    protected void reload() {
        List<Item> fresh = DB.loadItems();
        if (fresh == null) {
            sysTitleLbl.setText("Database Offline");
            sysTitleLbl.setForeground(Theme.RED);
            sysSubLbl.setText("Check XAMPP MySQL connection.");
            return;
        }
        ITEMS.clear();
        ITEMS.addAll(fresh);
        sysTitleLbl.setText("All Systems Online");
        sysTitleLbl.setForeground(Theme.GREEN);
        sysSubLbl.setText("The system is running properly.");

        long myCount = ITEMS.stream().filter(i -> i.reporter.equalsIgnoreCase(username)).count();
        long availCount = ITEMS.stream().filter(i -> "Available".equalsIgnoreCase(i.status) || "Found".equalsIgnoreCase(i.status)).count();
        long claimedCount = ITEMS.stream().filter(i -> "Claimed".equalsIgnoreCase(i.status)).count();
        int unread = DB.unreadCount(username);

        myCountLbl.setText(String.valueOf(myCount));
        availCountLbl.setText(String.valueOf(availCount));
        claimedCountLbl.setText(String.valueOf(claimedCount));
        notifCountLbl.setText(String.valueOf(unread));

        recentList.clear();
        recentModel.setRowCount(0);
        int idx = 1;
        for (Item i : ITEMS) {
            if (recentList.size() >= 5) break;
            recentList.add(i);
            recentModel.addRow(new Object[]{
                    idx++, thumbOrDash(i), i.name, i.category, i.status,
                    i.date == null ? "-" : i.date.format(FMT)
            });
        }

        refreshBrowse();
    }

    private void refreshBrowse() {
        String q = searchField.getText().trim().toLowerCase();
        String[] words = q.isEmpty() ? new String[0] : q.split("\\s+");
        String typeSel = String.valueOf(typeBox.getSelectedItem());
        String statusSel = String.valueOf(statusBox.getSelectedItem());

        browseList.clear();
        browseModel.setRowCount(0);
        int idx = 1;
        for (Item i : ITEMS) {
            if (myOnlyMode && !i.reporter.equalsIgnoreCase(username)) continue;
            if (!"All Types".equals(typeSel) && !i.type.equalsIgnoreCase(typeSel)) continue;
            if (!"All Status".equals(statusSel)) {
                if ("Available".equals(statusSel)) {
                    if (!("Available".equalsIgnoreCase(i.status) || "Found".equalsIgnoreCase(i.status))) continue;
                } else if (!i.status.equalsIgnoreCase(statusSel)) {
                    continue;
                }
            }
            if (!Arrays.stream(words).allMatch(w -> i.text().contains(w))) continue;
            browseList.add(i);
            browseModel.addRow(new Object[]{
                    idx++, thumbOrDash(i), i.name, i.brand.isEmpty() ? "\u2014" : i.brand,
                    i.category, i.location, i.type, i.status,
                    i.date == null ? "-" : i.date.format(FMT)
            });
        }
    }

    static Object thumbOrDash(Item i) {
        if (i.imagePath == null || i.imagePath.isEmpty()) return "\u2014";
        ImageIcon t = Pics.thumb(i.imagePath, 38);
        return t != null ? t : "Missing";
    }

    private void showItemDetails(Item i) {
        showItemDetails(this, i, username, false, this::reload);
    }

    static void showItemDetails(Component parent, Item i, String currentUsername, boolean isAdminView, Runnable onChanged) {
        if (i == null) return;
        JTextArea info = new JTextArea(
                "Report ID:  #" + i.id
                        + "\nItem:  " + i.name + "\nBrand:  " + (i.brand.isEmpty() ? "-" : i.brand)
                        + "\nColor:  " + i.color + "\nCategory:  " + i.category
                        + "\nLocation:  " + i.location + "\nDate:  " + (i.date == null ? "-" : i.date.format(FMT))
                        + "\nType:  " + i.type + "\nStatus:  " + i.status
                        + "\nReported by:  " + i.reporter
                        + "\nDetails:  " + (i.description.isEmpty() ? "-" : i.description));
        info.setEditable(false);
        info.setOpaque(false);
        info.setLineWrap(true);
        info.setWrapStyleWord(true);
        info.setColumns(26);
        info.setFont(Theme.font(Font.PLAIN, 14));

        JLabel photo = new JLabel("", SwingConstants.CENTER);
        photo.setPreferredSize(new Dimension(280, 280));
        photo.setBorder(new LineBorder(Theme.LINE));
        photo.setFont(Theme.font(Font.ITALIC, 13));
        photo.setForeground(Theme.GRAY);
        BufferedImage img = Pics.load(i.imagePath);
        if (img == null) {
            photo.setText(i.imagePath == null || i.imagePath.isEmpty() ? "No photo attached" : "Image file not found");
        } else {
            photo.setIcon(new ImageIcon(Pics.fit(img, 276)));
            photo.setToolTipText("Click to enlarge");
            photo.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            photo.addMouseListener(new MouseAdapter() {
                @Override public void mouseClicked(MouseEvent e) { Pics.showFull(photo, img); }
            });
        }

        JPanel p = new JPanel(new BorderLayout(20, 0));
        p.add(photo, BorderLayout.WEST);
        p.add(info, BorderLayout.CENTER);

        if (!isAdminView && !"Claimed".equalsIgnoreCase(i.status) && !i.reporter.equalsIgnoreCase(currentUsername)) {
            int choice = JOptionPane.showOptionDialog(parent, p, "Item details",
                    JOptionPane.YES_NO_OPTION, JOptionPane.INFORMATION_MESSAGE, null,
                    new Object[]{"Request Claim", "Close"}, "Close");
            if (choice == 0) {
                String note = JOptionPane.showInputDialog(parent,
                        "Enter proof / identifying details to claim \"" + i.name + "\":",
                        "Request Claim", JOptionPane.QUESTION_MESSAGE);
                if (note != null && !note.trim().isEmpty()) {
                    DB.addNotification("admin", "Claim request from @" + currentUsername + " for \"" + i.name
                            + "\" (#" + i.id + "): " + note.trim());
                    if (!i.reporter.isEmpty() && !"admin".equalsIgnoreCase(i.reporter)) {
                        DB.addNotification(i.reporter, "@" + currentUsername + " submitted a claim request for \""
                                + i.name + "\" (#" + i.id + ").");
                    }
                    JOptionPane.showMessageDialog(parent,
                            "Claim request sent! Please visit the Student Affairs Office for verification.",
                            "Claim Requested", JOptionPane.INFORMATION_MESSAGE);
                    if (onChanged != null) onChanged.run();
                }
            }
        } else {
            JOptionPane.showMessageDialog(parent, p, "Item details", JOptionPane.INFORMATION_MESSAGE);
        }
    }
}

class SettingsDialog extends JDialog {
    private final Account account;
    private final Runnable onUpdated;
    private final Theme.Field fullNameField = new Theme.Field("Full name");
    private final Theme.Field emailField = new Theme.Field("Email address");
    private final JLabel profileMsg = Theme.label(" ", Font.PLAIN, 13, new Color(0xC62828));
    private final Theme.PasswordBox cur = Theme.password("Current password");
    private final Theme.PasswordBox neu = Theme.password("At least 6 characters");
    private final Theme.PasswordBox conf = Theme.password("Re-enter new password");
    private final JLabel message = Theme.label(" ", Font.PLAIN, 13, new Color(0xC62828));

    static void open(JFrame owner, String username) {
        open(owner, username, null);
    }

    static void open(JFrame owner, String username, Runnable onUpdated) {
        Account a = DB.getAccount(username);
        if (a == null) {
            JOptionPane.showMessageDialog(owner, DB.error != null ? DB.error : "Account not found.",
                    "Settings", JOptionPane.ERROR_MESSAGE);
            return;
        }
        new SettingsDialog(owner, a, onUpdated).setVisible(true);
    }

    private SettingsDialog(JFrame owner, Account account, Runnable onUpdated) {
        super(owner, "Settings", true);
        this.account = account;
        this.onUpdated = onUpdated;

        JPanel body = new JPanel();
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBackground(Theme.BG);
        body.setBorder(new EmptyBorder(28, 40, 28, 40));
        body.add(left(Theme.label("Settings", Font.BOLD, 30, Theme.NAVY)));
        body.add(Box.createVerticalStrut(6));
        body.add(left(Theme.label("Manage your profile details and password.", Font.PLAIN, 14, Theme.GRAY)));
        body.add(Box.createVerticalStrut(20));
        body.add(left(accountCard()));
        body.add(Box.createVerticalStrut(20));
        body.add(left(passwordCard()));

        JScrollPane sp = new JScrollPane(body, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        setContentPane(sp);
        setSize(620, Math.min(760, scr.height - 60));
        setLocationRelativeTo(owner);
    }

    private JComponent left(JComponent c) { c.setAlignmentX(Component.LEFT_ALIGNMENT); return c; }

    private Theme.RoundPanel card(String title) {
        Theme.RoundPanel c = new Theme.RoundPanel(24, Color.WHITE, Theme.LINE);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(22, 28, 22, 28));
        c.add(left(Theme.label(title, Font.BOLD, 16, Theme.NAVY)));
        c.add(Box.createVerticalStrut(16));
        return c;
    }

    private JComponent accountCard() {
        Theme.RoundPanel c = card("ACCOUNT INFORMATION");
        fullNameField.setText(account.fullName);
        emailField.setText(account.email);

        c.add(left(Theme.label("FULL NAME", Font.BOLD, 11, Theme.GRAY)));
        c.add(Box.createVerticalStrut(4));
        fullNameField.setAlignmentX(Component.LEFT_ALIGNMENT);
        fullNameField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        c.add(fullNameField);
        c.add(Box.createVerticalStrut(12));

        c.add(left(Theme.label("EMAIL ADDRESS", Font.BOLD, 11, Theme.GRAY)));
        c.add(Box.createVerticalStrut(4));
        emailField.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        c.add(emailField);
        c.add(Box.createVerticalStrut(12));

        info(c, "USERNAME", account.username);
        info(c, "ACCOUNT ROLE", "admin".equalsIgnoreCase(account.role) ? "Administrator" : "User");
        info(c, "ACCOUNT STATUS", account.status);
        info(c, "REGISTRATION DATE", account.created == null ? "Not available"
                : account.created.format(DateTimeFormatter.ofPattern("MMMM dd, yyyy")));

        c.add(left(profileMsg));
        c.add(Box.createVerticalStrut(8));

        Theme.RoundButton saveProfile = new Theme.RoundButton("Save Profile Changes", Theme.YELLOW, Theme.NAVY, null);
        saveProfile.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveProfile.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        saveProfile.addActionListener(e -> saveProfile());
        c.add(saveProfile);
        return c;
    }

    private void info(JPanel c, String caption, String value) {
        c.add(left(Theme.label(caption, Font.BOLD, 11, Theme.GRAY)));
        c.add(Box.createVerticalStrut(3));
        c.add(left(Theme.label(value == null || value.isEmpty() ? "-" : value, Font.BOLD, 15, Theme.NAVY)));
        c.add(Box.createVerticalStrut(12));
    }

    private void saveProfile() {
        String f = fullNameField.getText().trim();
        String m = emailField.getText().trim();
        if (f.length() < 2) {
            profileMsg.setText("Full name must be at least 2 characters.");
            return;
        }
        if (!m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            profileMsg.setText("Please enter a valid email address.");
            return;
        }
        String err = DB.updateProfile(account.username, f, m);
        if (err != null) {
            profileMsg.setText(err);
            if (DB.error != null)
                JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        profileMsg.setText(" ");
        if (onUpdated != null) onUpdated.run();
        JOptionPane.showMessageDialog(this, "Profile updated successfully.", "Settings",
                JOptionPane.INFORMATION_MESSAGE);
    }

    private JComponent passwordCard() {
        Theme.RoundPanel c = card("PASSWORD MANAGEMENT");
        field(c, "CURRENT PASSWORD", cur);
        field(c, "NEW PASSWORD (AT LEAST 6 CHARACTERS)", neu);
        field(c, "CONFIRM NEW PASSWORD", conf);

        c.add(left(message));
        c.add(Box.createVerticalStrut(10));

        Theme.RoundButton change = new Theme.RoundButton("Change Password", Theme.NAVY, Color.WHITE, null);
        change.setAlignmentX(Component.LEFT_ALIGNMENT);
        change.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        change.addActionListener(e -> changePassword());
        c.add(change);
        return c;
    }

    private void field(JPanel c, String caption, Theme.PasswordBox f) {
        c.add(left(Theme.label(caption, Font.BOLD, 12, Theme.NAVY)));
        c.add(Box.createVerticalStrut(6));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        c.add(f);
        c.add(Box.createVerticalStrut(14));
    }

    private void error(String text) {
        message.setForeground(new Color(0xC62828));
        message.setText(text);
    }

    private void changePassword() {
        String current = new String(cur.getPassword());
        String newer = new String(neu.getPassword());
        String again = new String(conf.getPassword());
        if (current.isEmpty() || newer.isEmpty() || again.isEmpty()) { error("Please fill in all password fields."); return; }
        if (newer.length() < 6) { error("New password must be at least 6 characters."); return; }
        if (!newer.equals(again)) { error("New password and confirmation do not match."); return; }
        if (newer.equals(current)) { error("New password must be different from the current one."); return; }

        String err = DB.changePassword(account.username, current, newer);
        if (err != null) {
            error(err);
            if (DB.error != null)
                JOptionPane.showMessageDialog(this, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        cur.setText(""); neu.setText(""); conf.setText("");
        cur.setVisiblePassword(false); neu.setVisiblePassword(false); conf.setVisiblePassword(false);
        message.setText(" ");
        JOptionPane.showMessageDialog(this, "Your password was changed successfully.", "Settings",
                JOptionPane.INFORMATION_MESSAGE);
    }
}

class ReportForm extends JDialog {
    private static final String[] CATS = {"Select item category", "Bag", "Accessories", "Electronics", "Container",
            "School Supply", "Clothing", "IDs & Cards", "Other"};
    private static final long MAX_IMAGE_BYTES = 10L * 1024 * 1024;
    private static final DateTimeFormatter INPUT_FMT = DateTimeFormatter.ofPattern("MM/dd/yyyy");

    private final String username;
    private final Item editing;
    private final Runnable onSaved;

    private final Theme.Field name = new Theme.Field("e.g. Backpack");
    private final Theme.Field brand = new Theme.Field("e.g. Nike, Samsung, Adidas");
    private final Theme.Field color = new Theme.Field("e.g. Black, Blue, White");
    private final Theme.Field location = new Theme.Field("e.g. IT Building, Library");
    private final Theme.Field date = new Theme.Field("MM / DD / YYYY");
    private final JComboBox<String> category = new JComboBox<>(CATS);
    private final JTextArea desc = new JTextArea(4, 20);
    private Theme.RoundButton lostBtn, foundBtn, removeImgBtn;
    private JComponent previewBox;
    private BufferedImage preview;
    private String imagePath = "";
    private boolean imageChanged = false;
    private String type = null;

    public ReportForm(JFrame owner, String username, Item existing, String defaultType, Runnable onSaved) {
        super(owner, existing == null ? "Report Item" : "Edit Item #" + existing.id, true);
        this.username = username;
        this.editing = existing;
        this.onSaved = onSaved;
        setSize(1280, 820);
        setLocationRelativeTo(owner);
        setLayout(new BorderLayout());

        JLabel title = Theme.label(existing == null ? "REPORT ITEM" : "EDIT ITEM", Font.BOLD, 16, Color.WHITE);
        Theme.RoundButton back = new Theme.RoundButton("\u2190 Back to Dashboard", Theme.YELLOW, Theme.NAVY, null);
        back.addActionListener(e -> dispose());
        add(Theme.navbar(Theme.brand(), title, back), BorderLayout.NORTH);

        JPanel body = new JPanel(new BorderLayout(0, 24));
        body.setBackground(Theme.BG);
        body.setBorder(new EmptyBorder(36, 90, 40, 90));
        JPanel heads = new JPanel();
        heads.setOpaque(false);
        heads.setLayout(new BoxLayout(heads, BoxLayout.Y_AXIS));
        heads.add(Theme.label(existing == null ? "Report a Lost or Found Item" : "Edit Item Report #" + existing.id,
                Font.BOLD, 40, Theme.NAVY));
        heads.add(Box.createVerticalStrut(14));
        heads.add(Theme.label("Please provide specific details to help identify and return the item.",
                Font.PLAIN, 15, Theme.GRAY));
        body.add(heads, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridBagLayout());
        cards.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.fill = GridBagConstraints.BOTH;
        g.weighty = 1;
        g.gridx = 0; g.weightx = 0.27; g.insets = new Insets(0, 0, 0, 36);
        cards.add(imageCard(), g);
        g.gridx = 1; g.weightx = 0.73; g.insets = new Insets(0, 0, 0, 0);
        cards.add(detailsCard(), g);
        body.add(cards, BorderLayout.CENTER);
        add(body, BorderLayout.CENTER);

        if (existing != null) {
            name.setText(existing.name);
            brand.setText(existing.brand);
            color.setText(existing.color);
            category.setSelectedItem(existing.category);
            location.setText(existing.location);
            if (existing.date != null) {
                date.setText(existing.date.format(INPUT_FMT));
            }
            desc.setText(existing.description);
            imagePath = existing.imagePath == null ? "" : existing.imagePath;
            preview = Pics.load(imagePath);
            setType(existing.type);
        } else if (defaultType != null) {
            setType(defaultType);
        }
        updateImageButtons();
    }

    private JComponent imageCard() {
        Theme.RoundPanel c = new Theme.RoundPanel(50, Color.WHITE, Theme.LINE);
        c.setLayout(new BoxLayout(c, BoxLayout.Y_AXIS));
        c.setBorder(new EmptyBorder(28, 40, 28, 40));

        JLabel t = Theme.label("ITEM IMAGE", Font.BOLD, 17, Theme.NAVY);
        t.setAlignmentX(Component.CENTER_ALIGNMENT);
        c.add(t);
        c.add(Box.createVerticalStrut(22));

        previewBox = new Theme.RoundPanel(40, Theme.BG, Theme.LINE) {
            @Override protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth(), h = getHeight();
                if (preview != null) {
                    g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, 40, 40));
                    Theme.drawCover(g2, preview, w, h);
                } else {
                    int iw = 136, ih = 100, x = (w - iw) / 2, y = (h - ih) / 2;
                    g2.setColor(new Color(0xE0EBFB));
                    g2.fillRoundRect(x, y, iw, ih, 12, 12);
                    g2.setColor(Theme.BLUE);
                    g2.setStroke(new BasicStroke(2));
                    g2.drawRoundRect(x, y, iw, ih, 12, 12);
                    g2.setColor(Theme.YELLOW);
                    g2.fillOval(x + 14, y + 14, 26, 26);
                    g2.setColor(Theme.BLUE);
                    g2.drawPolyline(new int[]{x + 12, x + 64, x + 124}, new int[]{y + 88, y + 46, y + 88}, 3);
                }
                g2.dispose();
            }
        };
        previewBox.setPreferredSize(new Dimension(280, 260));
        previewBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 280));
        previewBox.setAlignmentX(Component.CENTER_ALIGNMENT);
        previewBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        previewBox.setToolTipText("Click to choose or enlarge photo");
        previewBox.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                if (preview != null) Pics.showFull(previewBox, preview);
                else chooseImage();
            }
        });
        c.add(previewBox);
        c.add(Box.createVerticalStrut(16));

        JLabel link = Theme.label("Upload or preview an item photo", Font.BOLD, 14, Theme.BLUE);
        link.setAlignmentX(Component.CENTER_ALIGNMENT);
        c.add(link);
        c.add(Box.createVerticalStrut(10));
        JLabel hint = Theme.label("<html><center>Choose a clear JPG or PNG image.<br>"
                + "A photo is optional but recommended.</center></html>", Font.PLAIN, 13, Theme.GRAY);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);
        c.add(hint);
        c.add(Box.createVerticalGlue());
        c.add(Box.createVerticalStrut(12));

        Theme.RoundButton choose = new Theme.RoundButton("Choose Image", Theme.NAVY, Color.WHITE, null);
        choose.setAlignmentX(Component.CENTER_ALIGNMENT);
        choose.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        choose.addActionListener(e -> chooseImage());
        c.add(choose);
        c.add(Box.createVerticalStrut(10));

        removeImgBtn = new Theme.RoundButton("Remove Picture", new Color(0xFEE2E2), Theme.RED, new Color(0xFCA5A5));
        removeImgBtn.setAlignmentX(Component.CENTER_ALIGNMENT);
        removeImgBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        removeImgBtn.addActionListener(e -> removeImage());
        c.add(removeImgBtn);
        return c;
    }

    private void updateImageButtons() {
        if (removeImgBtn == null) return;
        boolean hasImage = preview != null || (imagePath != null && !imagePath.isEmpty());
        removeImgBtn.setEnabled(hasImage);
        if (hasImage) {
            removeImgBtn.style(new Color(0xFEE2E2), Theme.RED, new Color(0xFCA5A5));
        } else {
            removeImgBtn.style(new Color(0xF3F4F6), Theme.GRAY, Theme.LINE);
        }
    }

    private void chooseImage() {
        JFileChooser fc = new JFileChooser();
        fc.setFileFilter(new FileNameExtensionFilter("Images (JPG, JPEG, PNG)", "jpg", "jpeg", "png"));
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        String n = f.getName().toLowerCase();
        if (!(n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".png"))) {
            JOptionPane.showMessageDialog(this, "Please choose a JPG, JPEG or PNG image.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        if (f.length() > MAX_IMAGE_BYTES) {
            JOptionPane.showMessageDialog(this, "That image is larger than 10 MB. Please choose a smaller one.",
                    "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }
        try {
            BufferedImage img = ImageIO.read(f);
            if (img == null) throw new IOException("Not an image");
            preview = img;
            imagePath = f.getAbsolutePath();
            imageChanged = true;
            previewBox.repaint();
            updateImageButtons();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Could not open that image.", "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void removeImage() {
        preview = null;
        imagePath = "";
        imageChanged = true;
        previewBox.repaint();
        updateImageButtons();
    }

    private JComponent detailsCard() {
        Theme.RoundPanel c = new Theme.RoundPanel(60, Color.WHITE, Theme.LINE);
        c.setLayout(new BorderLayout(0, 14));
        c.setBorder(new EmptyBorder(28, 50, 24, 50));
        c.add(Theme.label("ITEM DETAILS", Font.BOLD, 18, Theme.NAVY), BorderLayout.NORTH);

        category.setFont(Theme.font(Font.PLAIN, 14));
        category.setBackground(Color.WHITE);

        desc.setFont(Theme.font(Font.PLAIN, 14));
        desc.setLineWrap(true);
        desc.setWrapStyleWord(true);
        desc.setBorder(new EmptyBorder(10, 14, 10, 14));
        JScrollPane ds = new JScrollPane(desc);
        ds.setBorder(new LineBorder(Theme.LINE, 1, true));
        ds.setPreferredSize(new Dimension(0, 96));

        JPanel dateFieldPanel = new JPanel(new BorderLayout(8, 0));
        dateFieldPanel.setOpaque(false);
        dateFieldPanel.add(date, BorderLayout.CENTER);
        Theme.RoundButton calBtn = new Theme.RoundButton("", new Color(0xEEF4FF), Theme.NAVY, Theme.LINE);
        calBtn.setIcon(Theme.icon("calendar", 18, Theme.NAVY));
        calBtn.setIconTextGap(0);
        calBtn.setToolTipText("Pick date from calendar");
        calBtn.setMargin(new Insets(10, 14, 10, 14));
        calBtn.addActionListener(e -> openCalendarPicker());
        dateFieldPanel.add(calBtn, BorderLayout.EAST);

        lostBtn = new Theme.RoundButton("LOST", new Color(0xFFF4CC), new Color(0x7A5B00), new Color(0xE9D27A));
        foundBtn = new Theme.RoundButton("FOUND", new Color(0xE6F6EC), Theme.GREEN, new Color(0xA5D8B8));
        lostBtn.setMargin(new Insets(12, 32, 12, 32));
        foundBtn.setMargin(new Insets(12, 32, 12, 32));
        lostBtn.addActionListener(e -> setType("LOST"));
        foundBtn.addActionListener(e -> setType("FOUND"));
        JPanel typeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 0));
        typeRow.setOpaque(false);
        typeRow.add(lostBtn);
        typeRow.add(foundBtn);

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        place(form, "ITEM NAME *", name, 0, 0);
        place(form, "BRAND", brand, 1, 0);
        place(form, "COLOR *", color, 0, 1);
        place(form, "CATEGORY *", category, 1, 1);
        place(form, "LOCATION *", location, 0, 2);
        place(form, "DATE LOST / FOUND *", dateFieldPanel, 1, 2);
        place(form, "REPORT TYPE *", typeRow, 0, 3);
        place(form, "DESCRIPTION / DISTINGUISHING DETAILS", ds, 1, 3);
        c.add(form, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(Theme.label("* Required fields", Font.ITALIC, 12, Theme.GRAY), BorderLayout.WEST);
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 22, 0));
        btns.setOpaque(false);
        Theme.RoundButton cancel = new Theme.RoundButton("Cancel", Color.WHITE, Theme.NAVY, Theme.LINE);
        cancel.setMargin(new Insets(16, 62, 16, 62));
        cancel.addActionListener(e -> dispose());
        Theme.RoundButton submit = new Theme.RoundButton(
                editing == null ? "Submit Report  \u2192" : "Save Changes  \u2192", Theme.NAVY, Color.WHITE, null);
        submit.setMargin(new Insets(16, 48, 16, 48));
        submit.addActionListener(e -> submit());
        btns.add(cancel);
        btns.add(submit);
        south.add(btns, BorderLayout.EAST);
        c.add(south, BorderLayout.SOUTH);
        return c;
    }

    private void openCalendarPicker() {
        LocalDate today = LocalDate.now();
        LocalDate parsed = parseDate(date.getText().trim());
        LocalDate selected = (parsed != null && !parsed.isAfter(today)) ? parsed : today;

        JDialog calDlg = new JDialog(this, "Select Date Lost / Found", true);
        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(Color.WHITE);
        root.setBorder(new EmptyBorder(18, 18, 18, 18));

        final YearMonth[] viewing = {YearMonth.from(selected)};
        JLabel monthLbl = Theme.label("", Font.BOLD, 16, Color.WHITE);

        JPanel nav = new Theme.RoundPanel(12, Theme.NAVY, null);
        nav.setLayout(new BorderLayout());
        nav.setBorder(new EmptyBorder(8, 10, 8, 10));

        Theme.RoundButton prevBtn = new Theme.RoundButton("<", Theme.NAVY, Color.WHITE, new Color(0x28438C));
        prevBtn.setMargin(new Insets(6, 12, 6, 12));
        Theme.RoundButton nextBtn = new Theme.RoundButton(">", Theme.NAVY, Color.WHITE, new Color(0x28438C));
        nextBtn.setMargin(new Insets(6, 12, 6, 12));

        nav.add(prevBtn, BorderLayout.WEST);
        nav.add(Theme.centered(monthLbl), BorderLayout.CENTER);
        nav.add(nextBtn, BorderLayout.EAST);
        root.add(nav, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(7, 7, 6, 6));
        grid.setBackground(Color.WHITE);
        root.add(grid, BorderLayout.CENTER);

        DateTimeFormatter monthFmt = DateTimeFormatter.ofPattern("MMMM yyyy");
        Runnable renderGrid = () -> {
            grid.removeAll();
            monthLbl.setText(viewing[0].format(monthFmt));
            nextBtn.setEnabled(viewing[0].isBefore(YearMonth.from(today)));

            String[] days = {"Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"};
            for (String d : days) {
                JLabel dl = Theme.label(d, Font.BOLD, 12, Theme.GRAY);
                dl.setHorizontalAlignment(SwingConstants.CENTER);
                grid.add(dl);
            }

            LocalDate first = viewing[0].atDay(1);
            int leadBlanks = first.getDayOfWeek().getValue() % 7;
            for (int i = 0; i < leadBlanks; i++) {
                grid.add(new JLabel(""));
            }

            int len = viewing[0].lengthOfMonth();
            for (int day = 1; day <= len; day++) {
                LocalDate cur = viewing[0].atDay(day);
                boolean future = cur.isAfter(today);
                boolean isSel = cur.equals(selected);
                boolean isToday = cur.equals(today);

                Color bg = isSel ? Theme.YELLOW : (isToday ? new Color(0xEEF4FF) : Color.WHITE);
                Color fg = future ? new Color(0xCBD5E1) : Theme.NAVY;
                Color brd = isSel ? Theme.YELLOW : (isToday ? Theme.BLUE : Theme.LINE);

                Theme.RoundButton db = new Theme.RoundButton(String.valueOf(day), bg, fg, brd);
                db.setMargin(new Insets(6, 6, 6, 6));
                db.setFont(Theme.font(isSel || isToday ? Font.BOLD : Font.PLAIN, 13));
                db.setEnabled(!future);
                if (!future) {
                    db.addActionListener(ev -> {
                        date.setText(cur.format(INPUT_FMT));
                        calDlg.dispose();
                    });
                }
                grid.add(db);
            }

            int totalCells = 49;
            int used = 7 + leadBlanks + len;
            for (int i = used; i < totalCells; i++) {
                grid.add(new JLabel(""));
            }
            grid.revalidate();
            grid.repaint();
        };

        prevBtn.addActionListener(e -> { viewing[0] = viewing[0].minusMonths(1); renderGrid.run(); });
        nextBtn.addActionListener(e -> {
            if (viewing[0].isBefore(YearMonth.from(today))) {
                viewing[0] = viewing[0].plusMonths(1);
                renderGrid.run();
            }
        });

        JPanel foot = new JPanel(new BorderLayout());
        foot.setOpaque(false);
        Theme.RoundButton todayBtn = new Theme.RoundButton("Today", new Color(0xEEF4FF), Theme.NAVY, Theme.LINE);
        todayBtn.addActionListener(e -> {
            date.setText(today.format(INPUT_FMT));
            calDlg.dispose();
        });
        Theme.RoundButton closeBtn = new Theme.RoundButton("Cancel", Color.WHITE, Theme.GRAY, Theme.LINE);
        closeBtn.addActionListener(e -> calDlg.dispose());
        foot.add(todayBtn, BorderLayout.WEST);
        foot.add(closeBtn, BorderLayout.EAST);
        root.add(foot, BorderLayout.SOUTH);

        renderGrid.run();
        calDlg.setContentPane(root);
        calDlg.setSize(370, 390);
        calDlg.setLocationRelativeTo(this);
        calDlg.setVisible(true);
    }

    private void place(JPanel form, String label, JComponent comp, int col, int row) {
        JPanel b = new JPanel(new BorderLayout(0, 8));
        b.setOpaque(false);
        b.add(Theme.label(label, Font.BOLD, 12, Theme.NAVY), BorderLayout.NORTH);
        b.add(comp, BorderLayout.CENTER);
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = col; g.gridy = row;
        g.weightx = 1; g.weighty = 0;
        g.fill = GridBagConstraints.HORIZONTAL;
        g.anchor = GridBagConstraints.NORTH;
        g.insets = new Insets(0, col == 0 ? 0 : 30, 14, col == 0 ? 30 : 0);
        form.add(b, g);
    }

    private void setType(String t) {
        type = t;
        boolean lost = "LOST".equals(t);
        lostBtn.style(lost ? new Color(0xFFD84D) : new Color(0xFFF4CC), new Color(0x7A5B00),
                lost ? new Color(0xC99A00) : new Color(0xE9D27A));
        foundBtn.style(!lost ? new Color(0x9ADDB5) : new Color(0xE6F6EC), Theme.GREEN,
                !lost ? Theme.GREEN : new Color(0xA5D8B8));
    }

    private LocalDate parseDate(String raw) {
        String clean = raw.replace(" ", "").trim();
        for (String pattern : new String[]{"MM/dd/uuuu", "M/d/uuuu", "uuuu-MM-dd"}) {
            try {
                return LocalDate.parse(clean, DateTimeFormatter.ofPattern(pattern).withResolverStyle(ResolverStyle.STRICT));
            } catch (DateTimeParseException ignored) { }
        }
        return null;
    }

    private void submit() {
        String n = name.getText().trim(), c = color.getText().trim(), l = location.getText().trim();
        String d = date.getText().trim();
        if (n.isEmpty() || c.isEmpty() || l.isEmpty() || d.isEmpty() || category.getSelectedIndex() == 0 || type == null) {
            warn("Please fill in all required fields (*) and choose LOST or FOUND.");
            return;
        }
        LocalDate dt = parseDate(d);
        if (dt == null) {
            warn("Date must be a real date in MM/DD/YYYY format (e.g. 12/07/2026).");
            return;
        }
        if (dt.isAfter(LocalDate.now())) { warn("Date cannot be in the future."); return; }

        String savedPath = imagePath;
        if (imageChanged && !imagePath.isEmpty()) {
            try {
                savedPath = Pics.save(new File(imagePath), username);
            } catch (IOException ex) {
                warn("The image could not be saved: " + ex.getMessage());
                return;
            }
        }

        if (editing == null) {
            Item item = new Item(n, brand.getText().trim(), c, (String) category.getSelectedItem(), l, dt,
                    type, "Under Review", desc.getText().trim(), username, savedPath);
            if (!DB.insertItem(item)) {
                JOptionPane.showMessageDialog(this, "The report could not be saved:\n" + DB.error, "Database error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            if (!"admin".equalsIgnoreCase(username)) {
                DB.addNotification("admin", "New " + type + " report \"" + n + "\" (#" + item.id + ") submitted by @" + username + ".");
            }
            JOptionPane.showMessageDialog(this, "Report submitted! Status: Under Review.", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        } else {
            editing.name = n;
            editing.brand = brand.getText().trim();
            editing.color = c;
            editing.category = (String) category.getSelectedItem();
            editing.location = l;
            editing.date = dt;
            editing.type = type;
            editing.description = desc.getText().trim();
            editing.imagePath = savedPath;
            if (!DB.updateItem(editing)) {
                JOptionPane.showMessageDialog(this, "Could not update report:\n" + DB.error, "Database error",
                        JOptionPane.ERROR_MESSAGE);
                return;
            }
            JOptionPane.showMessageDialog(this, "Report updated successfully!", "Success",
                    JOptionPane.INFORMATION_MESSAGE);
        }
        onSaved.run();
        dispose();
    }

    private void warn(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Missing / invalid info", JOptionPane.WARNING_MESSAGE);
    }
}
