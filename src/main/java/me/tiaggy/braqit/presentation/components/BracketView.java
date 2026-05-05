package me.tiaggy.braqit.presentation.components;

import me.tiaggy.braqit.domain.model.Match;
import me.tiaggy.braqit.domain.model.enums.Format;
import me.tiaggy.braqit.domain.model.enums.MatchStatus;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Set;
import java.util.function.Consumer;

public class BracketView extends JPanel {

    private static final int CELL_W = 240;
    private static final int CELL_H = 64;
    private static final int H_GAP  = 56;
    private static final int V_GAP  = 18;

    private NavigableMap<Integer, List<Match>> byRound;
    private Format format;
    private Map<Long, String> playerNames;
    private Set<Long> objectedMatchIds = Set.of();
    private final List<MatchHotspot> hotspots = new ArrayList<>();
    private Consumer<Match> matchClickHandler;
    private Long hoveredMatchId;

    public BracketView() {
        setOpaque(true);
        addMouseListener(new MouseAdapter() {
            @Override public void mouseClicked(MouseEvent e) {
                Match m = hitTest(e.getX(), e.getY());
                if (m != null && matchClickHandler != null) matchClickHandler.accept(m);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (hoveredMatchId != null) { hoveredMatchId = null; repaint(); }
            }
        });
        addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override public void mouseMoved(MouseEvent e) {
                Match m = hitTest(e.getX(), e.getY());
                Long id = m == null ? null : m.getId();
                if (id == null && hoveredMatchId == null) return;
                if (id != null && id.equals(hoveredMatchId)) return;
                hoveredMatchId = id;
                setCursor(Cursor.getPredefinedCursor(m != null && m.getStatus() != MatchStatus.BYE
                        ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
                repaint();
            }
        });
    }

    public void setOnMatchClick(Consumer<Match> handler) { this.matchClickHandler = handler; }

    public void update(NavigableMap<Integer, List<Match>> byRound, Format format, Map<Long, String> playerNames) {
        update(byRound, format, playerNames, Set.of());
    }

    public void update(NavigableMap<Integer, List<Match>> byRound, Format format,
                       Map<Long, String> playerNames, Set<Long> objectedMatchIds) {
        this.byRound = byRound;
        this.format = format;
        this.playerNames = playerNames;
        this.objectedMatchIds = objectedMatchIds == null ? Set.of() : objectedMatchIds;
        this.hotspots.clear();
        recomputePreferred();
        revalidate();
        repaint();
    }

    private void recomputePreferred() {
        if (byRound == null || byRound.isEmpty()) {
            setPreferredSize(new Dimension(400, 200));
            return;
        }
        int rounds = byRound.size();
        int maxMatches = byRound.values().stream().mapToInt(List::size).max().orElse(1);
        int w = rounds * (CELL_W + H_GAP) + 40;
        int h = maxMatches * (CELL_H + V_GAP) + 60;
        setPreferredSize(new Dimension(Math.max(w, 600), Math.max(h, 320)));
    }

    private Match hitTest(int x, int y) {
        for (MatchHotspot h : hotspots) {
            if (h.bounds.contains(x, y)) return h.match;
        }
        return null;
    }

    @Override
    public void updateUI() {
        super.updateUI();
        Color bg = UIManager.getColor("Panel.background");
        if (bg != null) setBackground(bg);
    }

    @Override
    protected void paintComponent(Graphics g0) {
        super.paintComponent(g0);
        hotspots.clear();
        Color textMuted = UIManager.getColor("Label.disabledForeground");
        Color textNormal = UIManager.getColor("Label.foreground");
        if (textMuted == null) textMuted = new Color(0x6B, 0x72, 0x80);
        if (textNormal == null) textNormal = Color.BLACK;

        if (byRound == null || byRound.isEmpty()) {
            g0.setColor(textMuted);
            g0.setFont(g0.getFont().deriveFont(Font.PLAIN, 14f));
            g0.drawString("No matches generated yet", 24, 40);
            return;
        }
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        if (format == Format.SINGLE_ELIMINATION) paintBracket(g);
        else paintRoundRobin(g);
        g.dispose();
    }

    private void paintBracket(Graphics2D g) {
        int firstRoundSize = byRound.firstEntry().getValue().size();
        int totalH = firstRoundSize * (CELL_H + V_GAP);
        int colIdx = 0;
        Integer[] roundNumbers = byRound.keySet().toArray(new Integer[0]);
        for (Integer round : roundNumbers) {
            List<Match> matches = byRound.get(round);
            int x = 24 + colIdx * (CELL_W + H_GAP);
            int spacing = totalH / Math.max(1, matches.size());
            int yOffset = (spacing - CELL_H) / 2;
            for (int i = 0; i < matches.size(); i++) {
                Match m = matches.get(i);
                int y = 36 + i * spacing + yOffset;
                Rectangle r = new Rectangle(x, y, CELL_W, CELL_H);
                paintMatchCell(g, r, m);
                hotspots.add(new MatchHotspot(r, m));
                if (colIdx > 0) {
                    int prevX = 24 + (colIdx - 1) * (CELL_W + H_GAP) + CELL_W;
                    int childCount = byRound.get(roundNumbers[colIdx - 1]).size();
                    int prevSpacing = totalH / Math.max(1, childCount);
                    int prevY1 = 36 + (i * 2) * prevSpacing + (prevSpacing - CELL_H) / 2 + CELL_H / 2;
                    int prevY2 = 36 + (i * 2 + 1) * prevSpacing + (prevSpacing - CELL_H) / 2 + CELL_H / 2;
                    int midY = y + CELL_H / 2;
                    g.setStroke(new BasicStroke(1.5f));
                    g.setColor(new Color(0xCB, 0xD5, 0xE1));
                    g.drawLine(prevX, prevY1, x, midY);
                    g.drawLine(prevX, prevY2, x, midY);
                }
            }
            g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
            Color labelColor = UIManager.getColor("Label.foreground");
            g.setColor(labelColor != null ? labelColor : new Color(0x37, 0x41, 0x51));
            g.drawString("R" + round, x + CELL_W / 2 - 12, 24);
            colIdx++;
        }
    }

    private void paintRoundRobin(Graphics2D g) {
        int colIdx = 0;
        for (Map.Entry<Integer, List<Match>> entry : byRound.entrySet()) {
            int round = entry.getKey();
            List<Match> matches = entry.getValue();
            int x = 24 + colIdx * (CELL_W + H_GAP);
            g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
            Color labelColor = UIManager.getColor("Label.foreground");
            g.setColor(labelColor != null ? labelColor : new Color(0x37, 0x41, 0x51));
            g.drawString("Round " + round, x, 24);
            int y = 36;
            for (Match m : matches) {
                Rectangle r = new Rectangle(x, y, CELL_W, CELL_H);
                paintMatchCell(g, r, m);
                hotspots.add(new MatchHotspot(r, m));
                y += CELL_H + V_GAP;
            }
            colIdx++;
        }
    }

    private void paintMatchCell(Graphics2D g, Rectangle r, Match m) {
        Color bg = bgFor(m.getStatus());
        Color border = borderFor(m.getStatus());
        if (hoveredMatchId != null && hoveredMatchId.equals(m.getId()) && m.getStatus() != MatchStatus.BYE) {
            border = border.darker();
        }

        g.setColor(bg);
        g.fillRoundRect(r.x, r.y, r.width, r.height, 10, 10);
        g.setColor(border);
        g.setStroke(new BasicStroke(1.5f));
        g.drawRoundRect(r.x, r.y, r.width, r.height, 10, 10);

        g.setColor(accentFor(m.getStatus()));
        g.fillRoundRect(r.x, r.y, 4, r.height, 4, 4);

        // Cell backgrounds are always pastel light tones — keep text dark in both themes.
        g.setColor(new Color(0x1F, 0x29, 0x37));
        g.setFont(g.getFont().deriveFont(Font.PLAIN, 13f));
        String p1 = nameOf(m.getPlayer1Id(), "BYE");
        String p2 = nameOf(m.getPlayer2Id(), "BYE");
        boolean p1won = m.getWinnerId() != null && m.getWinnerId().equals(m.getPlayer1Id());
        boolean p2won = m.getWinnerId() != null && m.getWinnerId().equals(m.getPlayer2Id());
        g.setFont(g.getFont().deriveFont(p1won ? Font.BOLD : Font.PLAIN));
        g.drawString(p1, r.x + 14, r.y + 24);
        g.setFont(g.getFont().deriveFont(p2won ? Font.BOLD : Font.PLAIN));
        g.drawString(p2, r.x + 14, r.y + 44);

        if (m.getScoreText() != null) {
            g.setFont(g.getFont().deriveFont(Font.BOLD, 12f));
            g.setColor(new Color(0x1F, 0x29, 0x37));
            int textW = g.getFontMetrics().stringWidth(m.getScoreText());
            g.drawString(m.getScoreText(), r.x + r.width - textW - 12, r.y + r.height - 10);
        }

        if (m.getId() != null && objectedMatchIds.contains(m.getId())) {
            int badgeR = 9;
            int bx = r.x + r.width - badgeR * 2 - 6;
            int by = r.y + 6;
            g.setColor(new Color(0xDC, 0x26, 0x26));
            g.fillOval(bx, by, badgeR * 2, badgeR * 2);
            g.setColor(Color.WHITE);
            g.setFont(g.getFont().deriveFont(Font.BOLD, 11f));
            g.drawString("!", bx + badgeR - 2, by + badgeR + 4);
        }
    }

    private Color bgFor(MatchStatus s) {
        if (s == null) return new Color(0xF3, 0xF4, 0xF6);
        return switch (s) {
            case COMPLETED   -> new Color(0xD1, 0xFA, 0xE5);
            case IN_PROGRESS -> new Color(0xFE, 0xF3, 0xC7);
            case BYE         -> new Color(0xE5, 0xE7, 0xEB);
            case SCHEDULED   -> new Color(0xF8, 0xFA, 0xFC);
        };
    }

    private Color borderFor(MatchStatus s) {
        if (s == null) return Color.GRAY;
        return switch (s) {
            case COMPLETED   -> new Color(0x10, 0xB9, 0x81);
            case IN_PROGRESS -> new Color(0xF5, 0x9E, 0x0B);
            case BYE         -> new Color(0xCB, 0xD5, 0xE1);
            case SCHEDULED   -> new Color(0xCB, 0xD5, 0xE1);
        };
    }

    private Color accentFor(MatchStatus s) {
        if (s == null) return Color.GRAY;
        return switch (s) {
            case COMPLETED   -> new Color(0x10, 0xB9, 0x81);
            case IN_PROGRESS -> new Color(0xF5, 0x9E, 0x0B);
            case BYE         -> new Color(0x9C, 0xA3, 0xAF);
            case SCHEDULED   -> new Color(0x60, 0xA5, 0xFA);
        };
    }

    private String nameOf(Long id, String fallback) {
        if (id == null) return fallback;
        if (playerNames == null) return "#" + id;
        return playerNames.getOrDefault(id, "#" + id);
    }

    private record MatchHotspot(Rectangle bounds, Match match) {}
}
