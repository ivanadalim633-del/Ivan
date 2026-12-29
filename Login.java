import javax.imageio.ImageIO;
import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.swing.table.DefaultTableCellRenderer;

public class Login extends JFrame {
    private final BufferedImage hero = loadHero();

    static String display(String username) {
        Account a = DB.getAccount(username);
        return a != null ? a.fullName : username;
    }

    public Login() {
        setTitle("FindBack - Lost and Found Management System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1280, 820);
        setLocationRelativeTo(null);

        JPanel page = new JPanel();
        page.setLayout(new BoxLayout(page, BoxLayout.Y_AXIS));
        page.setBackground(Color.WHITE);
        page.add(buildNav());
        page.add(buildHero());
        page.add(buildFeatures());

        JScrollPane sp = new JScrollPane(page, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        setContentPane(sp);
    }

    private JPanel buildNav() {
        JPanel school = new JPanel();
        school.setOpaque(false);
        school.setLayout(new BoxLayout(school, BoxLayout.Y_AXIS));
        school.add(Theme.label("University of Science and Technology", Font.BOLD, 13, Color.WHITE));
        school.add(Theme.label("of Southern Philippines - Jasaan Campus", Font.BOLD, 13, Color.WHITE));

        JPanel links = new JPanel(new FlowLayout(FlowLayout.RIGHT, 34, 0));
        links.setOpaque(false);
        links.add(link("Home", Theme.YELLOW, () -> { }));
        links.add(link("About", Color.WHITE, () -> JOptionPane.showMessageDialog(this,
                "FindBack is the Lost and Found Management System of USTP Jasaan Campus.\n"
                        + "Report lost or found items, search the records and help return belongings.",
                "About", JOptionPane.INFORMATION_MESSAGE)));
        links.add(link("Contact", Color.WHITE, () -> JOptionPane.showMessageDialog(this,
                "Visit the Student Affairs Office, USTP Jasaan Campus.", "Contact",
                JOptionPane.INFORMATION_MESSAGE)));

        Theme.RoundButton logIn = new Theme.RoundButton("Log In", new Color(0x0B2A7A), Color.WHITE, Theme.LINE);
        logIn.addActionListener(e -> showLogin());
        Theme.RoundButton signUp = new Theme.RoundButton("Sign Up", Theme.YELLOW, Theme.NAVY, null);
        signUp.addActionListener(e -> showSignUp());
        links.add(logIn);
        links.add(signUp);

        return Theme.navbar(school, Theme.brand(), links);
    }

    private JPanel buildHero() {
        JPanel hero = new JPanel(new GridLayout(1, 2, 40, 0));
        hero.setBackground(Theme.BG);
        hero.setBorder(new CompoundBorder(new MatteBorder(0, 0, 14, 0, Theme.YELLOW),
                new EmptyBorder(50, 100, 50, 80)));
        hero.setPreferredSize(new Dimension(0, 640));
        hero.setMaximumSize(new Dimension(Integer.MAX_VALUE, 640));

        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.add(Box.createVerticalGlue());
        left.add(lefty(Theme.label("A SMARTER WAY TO FIND YOUR LOST & FOUND ITEM", Font.BOLD, 14, Theme.BLUE)));
        left.add(Box.createVerticalStrut(50));
        left.add(lefty(Theme.label("Lost something", Font.BOLD, 54, Theme.NAVY)));
        left.add(lefty(Theme.label("on campus?", Font.BOLD, 54, Theme.BLUE)));
        left.add(Box.createVerticalStrut(24));
        left.add(lefty(Theme.label("Report. Search. Reclaim.", Font.BOLD, 28, Theme.NAVY)));
        left.add(Box.createVerticalStrut(24));
        left.add(lefty(Theme.label("<html>A smart and organized way to report lost items and find<br>"
                + "what you need across the USTPJ campus.</html>", Font.PLAIN, 17, Theme.GRAY)));
        left.add(Box.createVerticalGlue());

        hero.add(left);
        hero.add(new HeroImage());
        return hero;
    }

    private JPanel buildFeatures() {
        JPanel row = new JPanel(new GridLayout(1, 3, 54, 0));
        row.setBackground(Color.WHITE);
        row.setBorder(new EmptyBorder(30, 100, 50, 100));
        row.setPreferredSize(new Dimension(0, 190));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 190));
        row.add(card("01", "Easy Reporting", "Submit a clear lost or found item report."));
        row.add(card("02", "Search Items", "Search by name, brand, color, or keyword."));
        row.add(card("03", "Campus Community", "Help return belongings to their owners."));
        return row;
    }

    private JComponent card(String num, String title, String text) {
        Theme.RoundPanel c = new Theme.RoundPanel(20, Color.WHITE, Theme.LINE);
        c.setLayout(new BorderLayout(20, 0));
        c.setBorder(new EmptyBorder(24, 26, 24, 26));
        JComponent badge = new JComponent() {
            { setPreferredSize(new Dimension(70, 70)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0xFFF6CC));
                g2.fillOval(0, 0, 68, 68);
                g2.setColor(Theme.NAVY);
                g2.setFont(Theme.font(Font.BOLD, 16));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(num, (68 - fm.stringWidth(num)) / 2, 34 + fm.getAscent() / 2 - 2);
                g2.dispose();
            }
        };
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(Theme.label(title, Font.BOLD, 20, Theme.NAVY));
        t.add(Box.createVerticalStrut(18));
        t.add(Theme.label(text, Font.PLAIN, 14, Theme.GRAY));
        JPanel wrap = new JPanel(new GridBagLayout());
        wrap.setOpaque(false);
        wrap.add(badge);
        c.add(wrap, BorderLayout.WEST);
        c.add(t, BorderLayout.CENTER);
        return c;
    }

    private JLabel link(String text, Color color, Runnable r) {
        JLabel l = Theme.label(text, Font.BOLD, 15, color);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) { r.run(); }
        });
        return l;
    }

    private JComponent lefty(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private void showLogin() {
        JDialog d = new JDialog(this, "Log In", true);
        JPanel p = formPanel("Welcome back", "Log in to report or search items.");

        Theme.Field user = new Theme.Field("Username");
        Theme.PasswordBox pass = Theme.password("Enter password");
        JLabel error = Theme.label(" ", Font.PLAIN, 13, new Color(0xC62828));

        addRow(p, "USERNAME", user);
        addRow(p, "PASSWORD", pass);

        JPanel pwRow = new JPanel(new BorderLayout());
        pwRow.setOpaque(false);
        pwRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        pwRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        JLabel forgot = link("Forgot password?", Theme.BLUE, () -> { d.dispose(); showForgotPassword(); });
        forgot.setFont(Theme.font(Font.BOLD, 12));
        pwRow.add(forgot, BorderLayout.EAST);
        p.add(pwRow);
        p.add(Box.createVerticalStrut(4));
        p.add(lefty(error));
        p.add(Box.createVerticalStrut(10));

        Theme.RoundButton go = new Theme.RoundButton("Log In", Theme.NAVY, Color.WHITE, null);
        go.setAlignmentX(Component.LEFT_ALIGNMENT);
        go.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        p.add(go);
        p.add(Box.createVerticalStrut(14));

        JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        switchRow.setOpaque(false);
        switchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        switchRow.add(Theme.label("Don't have an account?", Font.PLAIN, 13, Theme.GRAY));
        JLabel goSignUp = link("Sign Up", Theme.BLUE, () -> { d.dispose(); showSignUp(); });
        goSignUp.setFont(Theme.font(Font.BOLD, 13));
        switchRow.add(goSignUp);
        p.add(switchRow);
        p.add(Box.createVerticalStrut(12));
        p.add(lefty(Theme.label("<html>Starter accounts:<br>admin / admin123 &nbsp;&nbsp; user / user123</html>",
                Font.ITALIC, 12, Theme.GRAY)));

        ActionListener attempt = e -> {
            String name = user.getText().trim();
            String pw = new String(pass.getPassword());
            if (name.isEmpty() || pw.isEmpty()) {
                error.setText("Please enter both username and password.");
                return;
            }
            Account acc = DB.login(name, pw);
            if (acc == null) {
                error.setText(DB.error != null ? "Cannot reach the database." : "Invalid username or password.");
                if (DB.error != null)
                    JOptionPane.showMessageDialog(d, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            if ("Blocked".equalsIgnoreCase(acc.status)) {
                error.setText("This account has been blocked by an administrator.");
                return;
            }
            d.dispose();
            dispose();
            if ("admin".equalsIgnoreCase(acc.role)) new admin(acc.username).setVisible(true);
            else new user(acc.username).setVisible(true);
        };
        go.addActionListener(attempt);
        user.addActionListener(attempt);
        pass.addActionListener(attempt);
        show(d, p, 450, 560);
    }

    private void showSignUp() {
        JDialog d = new JDialog(this, "Sign Up", true);
        JPanel p = formPanel("Create account", "Sign up to report or search items.");

        Theme.Field full = new Theme.Field("Full name");
        Theme.Field uname = new Theme.Field("Username");
        Theme.Field mail = new Theme.Field("name@example.com");
        Theme.PasswordBox pass = Theme.password("At least 6 characters");
        Theme.PasswordBox pass2 = new Theme.password("Re-enter password");
        JLabel error = Theme.label(" ", Font.PLAIN, 13, new Color(0xC62828));

        addRow(p, "FULL NAME", full);
        addRow(p, "USERNAME", uname);
        addRow(p, "EMAIL ADDRESS", mail);
        addRow(p, "PASSWORD (AT LEAST 6 CHARACTERS)", pass);
        addRow(p, "CONFIRM PASSWORD", pass2);
        p.add(lefty(error));
        p.add(Box.createVerticalStrut(10));

        Theme.RoundButton go = new Theme.RoundButton("Create Account", Theme.NAVY, Color.WHITE, null);
        go.setAlignmentX(Component.LEFT_ALIGNMENT);
        go.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        p.add(go);
        p.add(Box.createVerticalStrut(14));

        JPanel switchRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        switchRow.setOpaque(false);
        switchRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        switchRow.add(Theme.label("Already have an account?", Font.PLAIN, 13, Theme.GRAY));
        JLabel goLogIn = link("Log In", Theme.BLUE, () -> { d.dispose(); showLogin(); });
        goLogIn.setFont(Theme.font(Font.BOLD, 13));
        switchRow.add(goLogIn);
        p.add(switchRow);

        ActionListener submit = e -> {
            String f = full.getText().trim(), u = uname.getText().trim(), m = mail.getText().trim();
            String p1 = new String(pass.getPassword()), p2 = new String(pass2.getPassword());
            if (f.isEmpty() || u.isEmpty() || m.isEmpty() || p1.isEmpty()) { error.setText("Please fill in all fields."); return; }
            if (f.length() < 2) { error.setText("Full name must be at least 2 characters."); return; }
            if (!u.matches("[A-Za-z0-9_]{3,30}")) { error.setText("Username: 3-30 letters, numbers or _ only."); return; }
            if (!m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) { error.setText("Please enter a valid email address."); return; }
            if (p1.length() < 6) { error.setText("Password must be at least 6 characters."); return; }
            if (!p1.equals(p2)) { error.setText("Passwords do not match."); return; }
            String err = DB.register(f, u, m, p1);
            if (err != null) {
                if (DB.error != null)
                    JOptionPane.showMessageDialog(d, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
                error.setText(err);
                return;
            }
            d.dispose();
            JOptionPane.showMessageDialog(this, "Account created! You can now log in.", "Sign Up",
                    JOptionPane.INFORMATION_MESSAGE);
            showLogin();
        };
        go.addActionListener(submit);
        pass2.addActionListener(submit);
        showScrollable(d, p, 460, 740);
    }

    private void showForgotPassword() {
        JDialog d = new JDialog(this, "Reset Password", true);
        JPanel p = formPanel("Reset password", "Verify your username and registered email.");

        Theme.Field uname = new Theme.Field("Username");
        Theme.Field mail = new Theme.Field("Registered email address");
        Theme.PasswordBox pass = Theme.password("At least 6 characters");
        Theme.PasswordBox pass2 = Theme.password("Confirm new password");
        JLabel error = Theme.label(" ", Font.PLAIN, 13, new Color(0xC62828));

        addRow(p, "USERNAME", uname);
        addRow(p, "EMAIL ADDRESS", mail);
        addRow(p, "NEW PASSWORD (AT LEAST 6 CHARACTERS)", pass);
        addRow(p, "CONFIRM NEW PASSWORD", pass2);
        p.add(lefty(error));
        p.add(Box.createVerticalStrut(10));

        Theme.RoundButton resetBtn = new Theme.RoundButton("Reset Password", Theme.NAVY, Color.WHITE, null);
        resetBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        resetBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 48));
        p.add(resetBtn);
        p.add(Box.createVerticalStrut(14));

        JLabel backLink = link("\u2190 Back to Log In", Theme.BLUE, () -> { d.dispose(); showLogin(); });
        backLink.setFont(Theme.font(Font.BOLD, 13));
        p.add(lefty(backLink));

        ActionListener submit = e -> {
            String u = uname.getText().trim(), m = mail.getText().trim();
            String p1 = new String(pass.getPassword()), p2 = new String(pass2.getPassword());
            if (u.isEmpty() || m.isEmpty() || p1.isEmpty() || p2.isEmpty()) {
                error.setText("Please fill in all fields.");
                return;
            }
            if (!m.matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
                error.setText("Please enter a valid email address.");
                return;
            }
            if (p1.length() < 6) {
                error.setText("New password must be at least 6 characters.");
                return;
            }
            if (!p1.equals(p2)) {
                error.setText("Passwords do not match.");
                return;
            }
            String err = DB.resetPasswordByEmail(u, m, p1);
            if (err != null) {
                if (DB.error != null)
                    JOptionPane.showMessageDialog(d, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
                error.setText(err);
                return;
            }
            d.dispose();
            JOptionPane.showMessageDialog(this, "Password reset successfully! You can now log in.",
                    "Reset Password", JOptionPane.INFORMATION_MESSAGE);
            showLogin();
        };
        resetBtn.addActionListener(submit);
        pass2.addActionListener(submit);
        showScrollable(d, p, 460, 680);
    }

    private JPanel formPanel(String title, String sub) {
        JPanel p = new JPanel();
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setBackground(Theme.BG);
        p.setBorder(new EmptyBorder(30, 40, 30, 40));
        p.add(lefty(Theme.label(title, Font.BOLD, 28, Theme.NAVY)));
        p.add(Box.createVerticalStrut(6));
        p.add(lefty(Theme.label(sub, Font.PLAIN, 14, Theme.GRAY)));
        p.add(Box.createVerticalStrut(22));
        return p;
    }

    private void addRow(JPanel p, String label, JComponent field) {
        p.add(lefty(Theme.label(label, Font.BOLD, 12, Theme.NAVY)));
        p.add(Box.createVerticalStrut(6));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        p.add(field);
        p.add(Box.createVerticalStrut(14));
    }

    private void show(JDialog d, JPanel p, int w, int h) {
        d.setContentPane(p);
        d.setSize(w, h);
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private void showScrollable(JDialog d, JPanel p, int w, int h) {
        JScrollPane sp = new JScrollPane(p, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setBorder(null);
        sp.getVerticalScrollBar().setUnitIncrement(16);
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        d.setContentPane(sp);
        d.setSize(w, Math.min(h, scr.height - 60));
        d.setLocationRelativeTo(this);
        d.setVisible(true);
    }

    private class HeroImage extends JComponent {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            int w = getWidth(), h = getHeight();
            g2.setClip(new RoundRectangle2D.Float(0, 0, w, h, 60, 60));
            if (hero != null) Theme.drawCover(g2, hero, w, h);
            else { g2.setColor(Theme.BLUE); g2.fillRect(0, 0, w, h); }
            g2.setColor(Theme.YELLOW);
            g2.fillRect(0, 0, w, 10);
            g2.dispose();
        }
    }

    private static BufferedImage loadHero() {
        try {
            List<File> folders = new ArrayList<>();
            java.net.URL dir = Login.class.getResource("/image");
            if (dir != null && "file".equals(dir.getProtocol())) folders.add(new File(dir.toURI()));
            folders.add(new File("src/image"));
            folders.add(new File("image"));
            for (File folder : folders) {
                File[] files = folder.listFiles((d, n) -> n.toLowerCase().matches(".*\\.(jpe?g|png)"));
                if (files == null || files.length == 0) continue;
                File pick = files[0];
                for (File f : files) if (f.length() > pick.length()) pick = f;
                return ImageIO.read(pick);
            }
        } catch (Exception ignored) { }
        return null;
    }

    public static void main(String[] args) {
        try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { }
        boolean ok = DB.setup();
        SwingUtilities.invokeLater(() -> {
            new Login().setVisible(true);
            if (!ok) JOptionPane.showMessageDialog(null, DB.error, "Database error", JOptionPane.ERROR_MESSAGE);
        });
    }
}

class Theme {
    public static final Color NAVY   = new Color(0x06, 0x19, 0x4D);
    public static final Color YELLOW = new Color(0xFF, 0xC8, 0x00);
    public static final Color BG     = new Color(0xF3, 0xF7, 0xFF);
    public static final Color BLUE   = new Color(0x25, 0x63, 0xEB);
    public static final Color GRAY   = new Color(0x6B, 0x72, 0x80);
    public static final Color LINE   = new Color(0xDC, 0xE5, 0xF5);
    public static final Color GREEN  = new Color(0x16, 0xA3, 0x4A);
    public static final Color AMBER  = new Color(0xD9, 0x77, 0x06);
    public static final Color PURPLE = new Color(0x6D, 0x28, 0xD9);
    public static final Color RED    = new Color(0xDC, 0x26, 0x26);

    public static Font font(int style, int size) {
        return new Font("SansSerif", style, size);
    }

    public static JLabel label(String text, int style, int size, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font(style, size));
        l.setForeground(color);
        return l;
    }

    public static Border fieldBorder() {
        return new CompoundBorder(new LineBorder(LINE, 1, true), new EmptyBorder(8, 14, 8, 14));
    }

    public static PasswordBox password() {
        return new PasswordBox("Enter password");
    }

    public static PasswordBox password(String hint) {
        return new PasswordBox(hint);
    }

    public static Color[] statusColors(String status) {
        if ("Found".equalsIgnoreCase(status))
            return new Color[]{new Color(0xDC, 0xFC, 0xE7), new Color(0x15, 0x80, 0x3D)};
        if ("Available".equalsIgnoreCase(status))
            return new Color[]{new Color(0xDB, 0xEA, 0xFE), new Color(0x1D, 0x4E, 0xD8)};
        if ("Under Review".equalsIgnoreCase(status) || "Pending".equalsIgnoreCase(status))
            return new Color[]{new Color(0xFE, 0xF3, 0xC7), new Color(0xB4, 0x53, 0x09)};
        if ("Lost".equalsIgnoreCase(status))
            return new Color[]{new Color(0xFE, 0xE2, 0xE2), new Color(0xB9, 0x1C, 0x1C)};
        return new Color[]{new Color(0xE5, 0xE7, 0xEB), new Color(0x37, 0x41, 0x51)};
    }

    private static BufferedImage resize(BufferedImage src, int w, int h) {
        BufferedImage out = new BufferedImage(Math.max(1, w), Math.max(1, h), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.drawImage(src, 0, 0, out.getWidth(), out.getHeight(), null);
        g.dispose();
        return out;
    }

    public static BufferedImage smooth(BufferedImage src, int w, int h) {
        BufferedImage cur = src;
        while (cur.getWidth() / 2 >= w && cur.getHeight() / 2 >= h)
            cur = resize(cur, cur.getWidth() / 2, cur.getHeight() / 2);
        return resize(cur, w, h);
    }

    private static BufferedImage lastSrc, lastOut;
    private static int lastW, lastH;

    public static void drawCover(Graphics2D g2, BufferedImage img, int w, int h) {
        double s = Math.max((double) w / img.getWidth(), (double) h / img.getHeight());
        int iw = (int) Math.ceil(img.getWidth() * s), ih = (int) Math.ceil(img.getHeight() * s);
        if (img != lastSrc || iw != lastW || ih != lastH) {
            lastOut = smooth(img, iw, ih);
            lastSrc = img; lastW = iw; lastH = ih;
        }
        g2.drawImage(lastOut, (w - iw) / 2, (h - ih) / 2, null);
    }

    public static JPanel centered(JComponent c) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setOpaque(false);
        p.add(c);
        return p;
    }

    public static JPanel navbar(JComponent west, JComponent center, JComponent east) {
        JPanel p = new JPanel(new BorderLayout());
        p.setBackground(NAVY);
        p.setBorder(new CompoundBorder(new MatteBorder(0, 0, 8, 0, YELLOW), new EmptyBorder(10, 44, 10, 44)));
        p.setPreferredSize(new Dimension(0, 108));
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 108));
        if (west != null) p.add(centered(west), BorderLayout.WEST);
        if (center != null) p.add(centered(center), BorderLayout.CENTER);
        if (east != null) p.add(centered(east), BorderLayout.EAST);
        return p;
    }

    public static JPanel brand() {
        JPanel p = new JPanel(new BorderLayout(12, 0));
        p.setOpaque(false);
        p.add(new Logo(52), BorderLayout.WEST);
        JPanel t = new JPanel();
        t.setOpaque(false);
        t.setLayout(new BoxLayout(t, BoxLayout.Y_AXIS));
        t.add(label("FindBack", Font.BOLD, 24, Color.WHITE));
        t.add(label("<html>Lost and Found Management<br>System</html>", Font.PLAIN, 10, new Color(0xC7D2F0)));
        p.add(t, BorderLayout.CENTER);
        return p;
    }

    public static JComponent tagline() {
        JComponent c = new JComponent() {
            { setPreferredSize(new Dimension(210, 42)); setMaximumSize(new Dimension(240, 42)); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("SansSerif", Font.ITALIC | Font.BOLD, 13));
                String text = "Find. Report. Reclaim.";
                FontMetrics fm = g2.getFontMetrics();
                int x = (getWidth() - fm.stringWidth(text)) / 2;
                g2.drawString(text, x, 18);
                g2.setColor(YELLOW);
                g2.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new QuadCurve2D.Float(x - 4, 28, getWidth() / 2f, 22, x + fm.stringWidth(text) + 4, 29));
                g2.dispose();
            }
        };
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    public static class Logo extends JComponent {
        public Logo(int size) { setPreferredSize(new Dimension(size, size)); }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            float s = Math.min(getWidth(), getHeight());
            float sw = s * 0.16f, pad = sw / 2 + 1, d = s * 0.68f;
            g2.setColor(YELLOW);
            g2.setStroke(new BasicStroke(sw, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Ellipse2D.Float(pad, pad, d, d));
            float c = pad + d / 2, off = d / 2 * 0.707f;
            g2.draw(new Line2D.Float(c + off, c + off, c + off + s * 0.22f, c + off + s * 0.22f));
            g2.dispose();
        }
    }

    public static Icon icon(String kind, int size, Color color) {
        return new Icon() {
            @Override public int getIconWidth() { return size; }
            @Override public int getIconHeight() { return size; }
            @Override public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.translate(x, y);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color);
                g2.setStroke(new BasicStroke(Math.max(1.6f, size * 0.1f), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                float s = size;
                switch (kind) {
                    case "home":
                        g2.drawPolygon(
                                new int[]{(int) (s * .15), (int) (s * .5), (int) (s * .85), (int) (s * .85), (int) (s * .15)},
                                new int[]{(int) (s * .48), (int) (s * .15), (int) (s * .48), (int) (s * .86), (int) (s * .86)}, 5);
                        g2.drawRect((int) (s * .4), (int) (s * .56), (int) (s * .2), (int) (s * .3));
                        break;
                    case "box":
                        g2.drawRoundRect((int) (s * .16), (int) (s * .25), (int) (s * .68), (int) (s * .6), 4, 4);
                        g2.drawLine((int) (s * .16), (int) (s * .42), (int) (s * .84), (int) (s * .42));
                        g2.drawLine((int) (s * .5), (int) (s * .15), (int) (s * .5), (int) (s * .42));
                        break;
                    case "report":
                        g2.drawRoundRect((int) (s * .22), (int) (s * .15), (int) (s * .56), (int) (s * .72), 4, 4);
                        g2.drawLine((int) (s * .34), (int) (s * .38), (int) (s * .66), (int) (s * .38));
                        g2.drawLine((int) (s * .34), (int) (s * .54), (int) (s * .66), (int) (s * .54));
                        g2.drawLine((int) (s * .34), (int) (s * .70), (int) (s * .54), (int) (s * .70));
                        break;
                    case "chart":
                        g2.fillRect((int) (s * .18), (int) (s * .52), (int) (s * .16), (int) (s * .32));
                        g2.fillRect((int) (s * .42), (int) (s * .24), (int) (s * .16), (int) (s * .60));
                        g2.fillRect((int) (s * .66), (int) (s * .38), (int) (s * .16), (int) (s * .46));
                        break;
                    case "users":
                        g2.drawOval((int) (s * .22), (int) (s * .2), (int) (s * .28), (int) (s * .28));
                        g2.drawArc((int) (s * .12), (int) (s * .54), (int) (s * .48), (int) (s * .36), 0, 180);
                        g2.drawOval((int) (s * .54), (int) (s * .26), (int) (s * .22), (int) (s * .22));
                        g2.drawArc((int) (s * .50), (int) (s * .56), (int) (s * .36), (int) (s * .30), 0, 180);
                        break;
                    case "settings":
                        g2.drawOval((int) (s * .32), (int) (s * .32), (int) (s * .36), (int) (s * .36));
                        for (int i = 0; i < 8; i++) {
                            double a = i * Math.PI / 4;
                            g2.drawLine((int) (s * .5 + Math.cos(a) * s * .22), (int) (s * .5 + Math.sin(a) * s * .22),
                                    (int) (s * .5 + Math.cos(a) * s * .38), (int) (s * .5 + Math.sin(a) * s * .38));
                        }
                        break;
                    case "logout":
                        g2.drawRoundRect((int) (s * .18), (int) (s * .18), (int) (s * .38), (int) (s * .64), 4, 4);
                        g2.drawLine((int) (s * .44), (int) (s * .5), (int) (s * .84), (int) (s * .5));
                        g2.drawLine((int) (s * .68), (int) (s * .34), (int) (s * .84), (int) (s * .5));
                        g2.drawLine((int) (s * .68), (int) (s * .66), (int) (s * .84), (int) (s * .5));
                        break;
                    case "search":
                        g2.drawOval((int) (s * .16), (int) (s * .16), (int) (s * .50), (int) (s * .50));
                        g2.drawLine((int) (s * .60), (int) (s * .60), (int) (s * .84), (int) (s * .84));
                        break;
                    case "check":
                        g2.drawLine((int) (s * .20), (int) (s * .52), (int) (s * .42), (int) (s * .74));
                        g2.drawLine((int) (s * .42), (int) (s * .74), (int) (s * .82), (int) (s * .28));
                        break;
                    case "bell":
                        g2.drawArc((int) (s * .24), (int) (s * .18), (int) (s * .52), (int) (s * .54), 0, 180);
                        g2.drawLine((int) (s * .24), (int) (s * .45), (int) (s * .18), (int) (s * .70));
                        g2.drawLine((int) (s * .76), (int) (s * .45), (int) (s * .82), (int) (s * .70));
                        g2.drawLine((int) (s * .18), (int) (s * .70), (int) (s * .82), (int) (s * .70));
                        g2.fillOval((int) (s * .44), (int) (s * .74), (int) (s * .12), (int) (s * .12));
                        break;
                    case "alert":
                        g2.drawLine((int) (s * .5), (int) (s * .20), (int) (s * .5), (int) (s * .58));
                        g2.fillOval((int) (s * .44), (int) (s * .68), (int) (s * .12), (int) (s * .12));
                        break;
                    case "ban":
                        g2.drawOval((int) (s * .18), (int) (s * .18), (int) (s * .64), (int) (s * .64));
                        g2.drawLine((int) (s * .28), (int) (s * .28), (int) (s * .72), (int) (s * .72));
                        break;
                    case "calendar":
                        g2.drawRoundRect((int) (s * .18), (int) (s * .24), (int) (s * .64), (int) (s * .58), 4, 4);
                        g2.drawLine((int) (s * .18), (int) (s * .42), (int) (s * .82), (int) (s * .42));
                        g2.drawLine((int) (s * .34), (int) (s * .14), (int) (s * .34), (int) (s * .28));
                        g2.drawLine((int) (s * .66), (int) (s * .14), (int) (s * .66), (int) (s * .28));
                        break;
                    case "clock":
                        g2.drawOval((int) (s * .16), (int) (s * .16), (int) (s * .68), (int) (s * .68));
                        g2.drawLine((int) (s * .5), (int) (s * .28), (int) (s * .5), (int) (s * .52));
                        g2.drawLine((int) (s * .5), (int) (s * .52), (int) (s * .68), (int) (s * .58));
                        break;
                    case "eye":
                        g2.drawArc((int) (s * .12), (int) (s * .26), (int) (s * .76), (int) (s * .48), 0, 180);
                        g2.drawArc((int) (s * .12), (int) (s * .26), (int) (s * .76), (int) (s * .48), 180, 180);
                        g2.fillOval((int) (s * .40), (int) (s * .40), (int) (s * .20), (int) (s * .20));
                        break;
                    case "eye-off":
                        g2.drawArc((int) (s * .12), (int) (s * .26), (int) (s * .76), (int) (s * .48), 0, 180);
                        g2.drawArc((int) (s * .12), (int) (s * .26), (int) (s * .76), (int) (s * .48), 180, 180);
                        g2.fillOval((int) (s * .40), (int) (s * .40), (int) (s * .20), (int) (s * .20));
                        g2.drawLine((int) (s * .18), (int) (s * .80), (int) (s * .82), (int) (s * .20));
                        break;
                    case "edit":
                        g2.drawLine((int) (s * .22), (int) (s * .78), (int) (s * .72), (int) (s * .28));
                        g2.drawLine((int) (s * .62), (int) (s * .22), (int) (s * .78), (int) (s * .38));
                        g2.drawLine((int) (s * .20), (int) (s * .80), (int) (s * .34), (int) (s * .76));
                        break;
                    case "trash":
                        g2.drawLine((int) (s * .22), (int) (s * .28), (int) (s * .78), (int) (s * .28));
                        g2.drawLine((int) (s * .40), (int) (s * .18), (int) (s * .60), (int) (s * .18));
                        g2.drawRoundRect((int) (s * .28), (int) (s * .28), (int) (s * .44), (int) (s * .54), 3, 3);
                        g2.drawLine((int) (s * .42), (int) (s * .40), (int) (s * .42), (int) (s * .70));
                        g2.drawLine((int) (s * .58), (int) (s * .40), (int) (s * .58), (int) (s * .70));
                        break;
                    case "plus":
                        g2.drawLine((int) (s * .5), (int) (s * .22), (int) (s * .5), (int) (s * .78));
                        g2.drawLine((int) (s * .22), (int) (s * .5), (int) (s * .78), (int) (s * .5));
                        break;
                }
                g2.dispose();
            }
        };
    }

    public static class RoundButton extends JButton {
        private Color bg, fg, border;
        private int radius = 12;

        public RoundButton(String text, Color bg, Color fg, Color border) {
            super(text);
            style(bg, fg, border);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setFont(font(Font.BOLD, 14));
            setMargin(new Insets(10, 20, 10, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        }

        public void style(Color bg, Color fg, Color border) {
            this.bg = bg; this.fg = fg; this.border = border;
            setForeground(fg);
            repaint();
        }

        public void setRadius(int radius) {
            this.radius = radius;
            repaint();
        }

        @Override public void setEnabled(boolean b) {
            super.setEnabled(b);
            setCursor(b ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            repaint();
        }

        @Override public Dimension getPreferredSize() {
            FontMetrics fm = getFontMetrics(getFont());
            Insets m = getMargin();
            int iw = getIcon() != null ? getIcon().getIconWidth() + getIconTextGap() : 0;
            return new Dimension(fm.stringWidth(getText()) + iw + m.left + m.right,
                    Math.max(fm.getHeight(), getIcon() != null ? getIcon().getIconHeight() : 0) + m.top + m.bottom);
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            Shape r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            if (bg != null) { g2.setColor(bg); g2.fill(r); }
            if (border != null) { g2.setColor(border); g2.draw(r); }
            g2.setFont(getFont());
            FontMetrics fm = g2.getFontMetrics();
            Icon ic = getIcon();
            int iw = ic != null ? ic.getIconWidth() + getIconTextGap() : 0;
            int totalW = iw + fm.stringWidth(getText());
            int x = getHorizontalAlignment() == SwingConstants.LEFT
                    ? getMargin().left : (getWidth() - totalW) / 2;
            if (ic != null) {
                ic.paintIcon(this, g2, x, (getHeight() - ic.getIconHeight()) / 2);
                x += ic.getIconWidth() + getIconTextGap();
            }
            int y = (getHeight() - fm.getHeight()) / 2 + fm.getAscent();
            g2.setColor(fg);
            g2.drawString(getText(), x, y);
            g2.dispose();
        }
    }

    public static class RoundPanel extends JPanel {
        private final int radius;
        private Color bg, border;

        public RoundPanel(int radius, Color bg, Color border) {
            this.radius = radius; this.bg = bg; this.border = border;
            setOpaque(false);
        }

        public void setColors(Color bg, Color border) {
            this.bg = bg; this.border = border;
            repaint();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Shape r = new RoundRectangle2D.Float(0, 0, getWidth() - 1, getHeight() - 1, radius, radius);
            g2.setColor(bg); g2.fill(r);
            if (border != null) { g2.setColor(border); g2.draw(r); }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    public static class StatusPillRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(JTable t, Object v, boolean sel, boolean f, int r, int c) {
            String text = v == null ? "" : String.valueOf(v);
            Color[] colors = statusColors(text);
            JPanel wrap = new JPanel(new GridBagLayout());
            wrap.setOpaque(true);
            wrap.setBackground(sel ? t.getSelectionBackground() : Color.WHITE);
            wrap.setBorder(new MatteBorder(0, 0, 1, 0, new Color(0xEEF2F9)));
            JLabel pill = new JLabel(text, SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(colors[0]);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 16, 16);
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            pill.setFont(font(Font.BOLD, 12));
            pill.setForeground(colors[1]);
            pill.setBorder(new EmptyBorder(4, 14, 4, 14));
            wrap.add(pill);
            return wrap;
        }
    }

    public static class Field extends JTextField {
        private final String hint;

        public Field(String hint) {
            this.hint = hint;
            setFont(font(Font.PLAIN, 14));
            setForeground(NAVY);
            setCaretColor(NAVY);
            setBackground(Color.WHITE);
            setBorder(fieldBorder());
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 180), Math.max(d.height, 40));
        }

        @Override public Dimension getMinimumSize() {
            Dimension d = super.getMinimumSize();
            return new Dimension(d.width, Math.max(d.height, 40));
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (getText().isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g2.setColor(new Color(0x8A94A6));
                g2.setFont(getFont());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                g2.dispose();
            }
        }
    }

    public static class PasswordBox extends JPanel {
        private final JPasswordField field;
        private final JButton eyeBtn;
        private final char defaultEcho;
        private boolean shown = false;

        public PasswordBox(String hint) {
            super(new BorderLayout());
            setBackground(Color.WHITE);
            setBorder(new LineBorder(LINE, 1, true));

            field = new JPasswordField() {
                @Override protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    if (hint != null && !hint.isEmpty() && getPassword().length == 0) {
                        Graphics2D g2 = (Graphics2D) g.create();
                        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                        g2.setColor(new Color(0x8A94A6));
                        g2.setFont(getFont());
                        FontMetrics fm = g2.getFontMetrics();
                        g2.drawString(hint, getInsets().left, (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                        g2.dispose();
                    }
                }
            };
            field.setFont(font(Font.PLAIN, 14));
            field.setForeground(NAVY);
            field.setCaretColor(NAVY);
            field.setBorder(new EmptyBorder(8, 14, 8, 6));
            field.setOpaque(false);
            defaultEcho = field.getEchoChar();

            eyeBtn = new JButton(icon("eye", 18, GRAY));
            eyeBtn.setContentAreaFilled(false);
            eyeBtn.setBorderPainted(false);
            eyeBtn.setFocusPainted(false);
            eyeBtn.setOpaque(false);
            eyeBtn.setBorder(new EmptyBorder(0, 8, 0, 12));
            eyeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            eyeBtn.setToolTipText("Show password");
            eyeBtn.addActionListener(e -> setVisiblePassword(!shown));

            add(field, BorderLayout.CENTER);
            add(eyeBtn, BorderLayout.EAST);
        }

        @Override public Dimension getPreferredSize() {
            Dimension d = super.getPreferredSize();
            return new Dimension(Math.max(d.width, 180), Math.max(d.height, 40));
        }

        @Override public Dimension getMinimumSize() {
            Dimension d = super.getMinimumSize();
            return new Dimension(d.width, Math.max(d.height, 40));
        }

        public void setVisiblePassword(boolean visible) {
            this.shown = visible;
            field.setEchoChar(visible ? (char) 0 : defaultEcho);
            eyeBtn.setIcon(icon(visible ? "eye-off" : "eye", 18, visible ? NAVY : GRAY));
            eyeBtn.setToolTipText(visible ? "Hide password" : "Show password");
        }

        public boolean isPasswordVisible() { return shown; }
        public char[] getPassword() { return field.getPassword(); }
        public void setText(String t) { field.setText(t); }
        public void addActionListener(ActionListener l) { field.addActionListener(l); }
        public JPasswordField input() { return field; }
    }
}

class Pics {
    static final String DIR = "uploads";
    private static final Map<String, ImageIcon> THUMBS = new HashMap<>();

    static File file(String path) {
        File f = new File(path);
        return f.isAbsolute() ? f : new File(System.getProperty("user.dir"), path);
    }

    static BufferedImage load(String path) {
        if (path == null || path.isEmpty()) return null;
        try {
            File f = file(path);
            return f.isFile() ? ImageIO.read(f) : null;
        } catch (Exception e) {
            return null;
        }
    }

    static String save(File source, String username) throws IOException {
        String n = source.getName().toLowerCase();
        String ext = n.contains(".") ? n.substring(n.lastIndexOf('.') + 1) : "png";
        File dir = file(DIR);
        if (!dir.exists() && !dir.mkdirs()) throw new IOException("Cannot create the uploads folder.");
        String name = username.replaceAll("[^A-Za-z0-9]", "") + "_" + System.currentTimeMillis() + "." + ext;
        Files.copy(source.toPath(), new File(dir, name).toPath(), StandardCopyOption.REPLACE_EXISTING);
        return DIR + "/" + name;
    }

    static ImageIcon thumb(String path, int size) {
        String key = path + "#" + size;
        ImageIcon cached = THUMBS.get(key);
        if (cached != null) return cached;
        BufferedImage img = load(path);
        if (img == null) return null;
        double s = Math.max((double) size / img.getWidth(), (double) size / img.getHeight());
        int iw = Math.max(size, (int) Math.ceil(img.getWidth() * s));
        int ih = Math.max(size, (int) Math.ceil(img.getHeight() * s));
        BufferedImage big = Theme.smooth(img, iw, ih);
        ImageIcon icon = new ImageIcon(big.getSubimage(Math.max(0, (iw - size) / 2), Math.max(0, (ih - size) / 2), size, size));
        THUMBS.put(key, icon);
        return icon;
    }

    static BufferedImage fit(BufferedImage img, int maxSize) {
        return fit(img, maxSize, maxSize);
    }

    static BufferedImage fit(BufferedImage img, int maxW, int maxH) {
        double s = Math.min(1.0, Math.min((double) maxW / img.getWidth(), (double) maxH / img.getHeight()));
        return Theme.smooth(img, Math.max(1, (int) (img.getWidth() * s)), Math.max(1, (int) (img.getHeight() * s)));
    }

    static void showFull(Component parent, BufferedImage img) {
        Dimension scr = Toolkit.getDefaultToolkit().getScreenSize();
        BufferedImage shown = fit(img, (int) (scr.width * 0.8), (int) (scr.height * 0.8));
        JDialog d = new JDialog(SwingUtilities.getWindowAncestor(parent), "Item photo", Dialog.ModalityType.APPLICATION_MODAL);
        d.setContentPane(new JLabel(new ImageIcon(shown)));
        d.pack();
        d.setLocationRelativeTo(parent);
        d.setVisible(true);
    }
}
