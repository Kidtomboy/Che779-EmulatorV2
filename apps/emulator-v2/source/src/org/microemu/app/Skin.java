package org.microemu.app;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.ButtonModel;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.ComponentUI;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.UIResource;
import javax.swing.plaf.basic.BasicButtonUI;
import javax.swing.plaf.basic.BasicCheckBoxUI;
import javax.swing.plaf.basic.BasicMenuBarUI;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * Bộ giao diện chung (từ 1.4.0): nút bo tròn, công tắc gạt, thanh cuộn mảnh, menu/hộp thoại/ô nhập cùng bảng màu.
 * Phải gọi {@link #install} trước khi tạo bất kỳ thành phần Swing nào.
 */
public final class Skin {
	static Color BG, CARD, HEAD, FG, DIM, ACCENT, BORDER;

	private Skin() {
	}

	/** Cài bảng màu và các lớp UI tùy biến cho toàn bộ ứng dụng. */
	public static void install(Color bg, Color card, Color head, Color fg, Color dim, Color accent, Color border) {
		BG = bg;
		CARD = card;
		HEAD = head;
		FG = fg;
		DIM = dim;
		ACCENT = accent;
		BORDER = border;
		UIManager.put("ButtonUI", RoundButtonUI.class.getName());
		UIManager.put("ToggleButtonUI", RoundButtonUI.class.getName());
		UIManager.put("CheckBoxUI", SwitchUI.class.getName());
		UIManager.put("MenuBarUI", FlatBarUI.class.getName());
		UIManager.put("ScrollBarUI", ThinScrollUI.class.getName());
		java.awt.Font base = UIManager.getFont("Label.font");
		FontUIResource f = new FontUIResource(base.deriveFont(12f));
		FontUIResource fb = new FontUIResource(base.deriveFont(java.awt.Font.BOLD, 12f));
		String[] fonts = { "Label.font", "Button.font", "Menu.font", "MenuItem.font", "MenuBar.font", "CheckBox.font",
				"RadioButton.font", "ComboBox.font", "TextField.font", "List.font", "PopupMenu.font", "CheckBoxMenuItem.font",
				"RadioButtonMenuItem.font", "OptionPane.messageFont", "OptionPane.buttonFont", "TitledBorder.font",
				"ToolTip.font", "TextArea.font", "PasswordField.font", "Table.font" };
		for (String k : fonts) {
			UIManager.put(k, f);
		}
		UIManager.put("TitledBorder.font", fb);
		ColorUIResource cbg = new ColorUIResource(bg), ccard = new ColorUIResource(card), cfg = new ColorUIResource(fg),
				chead = new ColorUIResource(head), cdim = new ColorUIResource(dim), cacc = new ColorUIResource(accent),
				cbor = new ColorUIResource(border);
		String[] bgs = { "Panel.background", "OptionPane.background", "RootPane.background", "Viewport.background",
				"ScrollPane.background", "SplitPane.background", "TabbedPane.background", "TabbedPane.tabAreaBackground",
				"CheckBox.background", "RadioButton.background", "Label.background", "ToolBar.background",
				"MenuBar.background", "Menu.background", "MenuItem.background", "PopupMenu.background",
				"CheckBoxMenuItem.background", "RadioButtonMenuItem.background", "Separator.background", "control",
				"Dialog.background", "ColorChooser.background" };
		for (String k : bgs) {
			UIManager.put(k, cbg);
		}
		String[] cards = { "TextField.background", "TextArea.background", "PasswordField.background",
				"ComboBox.background", "List.background", "Table.background", "FormattedTextField.background",
				"TextPane.background", "EditorPane.background", "ComboBox.disabledBackground", "ToolTip.background" };
		for (String k : cards) {
			UIManager.put(k, ccard);
		}
		String[] fgs = { "Panel.foreground", "Label.foreground", "OptionPane.messageForeground", "CheckBox.foreground",
				"RadioButton.foreground", "Menu.foreground", "MenuItem.foreground", "MenuBar.foreground",
				"PopupMenu.foreground", "CheckBoxMenuItem.foreground", "RadioButtonMenuItem.foreground",
				"TextField.foreground", "TextArea.foreground", "PasswordField.foreground", "ComboBox.foreground",
				"List.foreground", "Table.foreground", "ToolTip.foreground", "Button.foreground", "TitledBorder.titleColor",
				"TabbedPane.foreground", "text", "textText", "controlText", "infoText", "menuText" };
		for (String k : fgs) {
			UIManager.put(k, cfg);
		}
		String[] sels = { "Menu.selectionBackground", "MenuItem.selectionBackground", "CheckBoxMenuItem.selectionBackground",
				"RadioButtonMenuItem.selectionBackground", "List.selectionBackground", "Table.selectionBackground",
				"ComboBox.selectionBackground", "TextField.selectionBackground", "TextArea.selectionBackground" };
		for (String k : sels) {
			UIManager.put(k, chead);
		}
		String[] selfg = { "Menu.selectionForeground", "MenuItem.selectionForeground", "CheckBoxMenuItem.selectionForeground",
				"RadioButtonMenuItem.selectionForeground", "List.selectionForeground", "Table.selectionForeground",
				"ComboBox.selectionForeground", "TextField.selectionForeground", "TextArea.selectionForeground" };
		for (String k : selfg) {
			UIManager.put(k, cfg);
		}
		UIManager.put("MenuItem.acceleratorForeground", cdim);
		UIManager.put("MenuItem.acceleratorSelectionForeground", cdim);
		UIManager.put("Button.disabledText", cdim);
		UIManager.put("Label.disabledForeground", cdim);
		UIManager.put("MenuItem.disabledForeground", cdim);
		UIManager.put("CheckBox.disabledText", cdim);
		UIManager.put("TextField.caretForeground", cfg);
		UIManager.put("PopupMenu.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(cbor),
				BorderFactory.createEmptyBorder(3, 0, 3, 0)));
		UIManager.put("MenuBar.border", BorderFactory.createMatteBorder(0, 0, 1, 0, cbor));
		UIManager.put("TextField.border", BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(cbor),
				BorderFactory.createEmptyBorder(3, 6, 3, 6)));
		UIManager.put("ScrollPane.border", BorderFactory.createEmptyBorder());
		UIManager.put("ToolTip.border", BorderFactory.createLineBorder(cbor));
		UIManager.put("Separator.foreground", cbor);
		UIManager.put("TitledBorder.border", BorderFactory.createLineBorder(cbor));
		UIManager.put("OptionPane.border", BorderFactory.createEmptyBorder(12, 14, 12, 14));
	}

	static void aa(Graphics2D g) {
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
	}

	static Color mix(Color a, Color b, float t) {
		return new Color((int) (a.getRed() * (1 - t) + b.getRed() * t), (int) (a.getGreen() * (1 - t) + b.getGreen() * t),
				(int) (a.getBlue() * (1 - t) + b.getBlue() * t));
	}

	/** Nút bo tròn; tôn trọng màu nền do code đặt riêng (không phải mặc định của LAF). */
	public static class RoundButtonUI extends BasicButtonUI {
		public static ComponentUI createUI(JComponent c) {
			return new RoundButtonUI();
		}

		public void installUI(JComponent c) {
			super.installUI(c);
			AbstractButton b = (AbstractButton) c;
			b.setOpaque(false);
			b.setRolloverEnabled(true);
			b.setFocusPainted(false);
			b.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
			if (b.getForeground() instanceof UIResource) {
				b.setForeground(FG);
			}
		}

		public void paint(Graphics g0, JComponent c) {
			AbstractButton b = (AbstractButton) c;
			ButtonModel m = b.getModel();
			Graphics2D g = (Graphics2D) g0.create();
			aa(g);
			boolean custom = c.getBackground() != null && !(c.getBackground() instanceof UIResource);
			boolean primary = Boolean.TRUE.equals(c.getClientProperty("primary"));
			Color base = primary ? ACCENT : custom ? c.getBackground() : CARD;
			if (!c.isEnabled()) {
				base = mix(base, BG, 0.5f);
			} else if (m.isPressed()) {
				base = mix(base, Color.BLACK, 0.25f);
			} else if (m.isRollover() || m.isSelected()) {
				base = mix(base, ACCENT, primary ? 0.15f : 0.3f);
			}
			g.setColor(base);
			g.fillRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
			if (!primary) {
				g.setColor(m.isSelected() || m.isRollover() ? ACCENT : BORDER);
				g.drawRoundRect(0, 0, c.getWidth() - 1, c.getHeight() - 1, 10, 10);
			}
			g.dispose();
			if (primary && c.isEnabled()) {
				c.setForeground(new Color(0x08121C));
			}
			super.paint(g0, c);
		}

		protected void paintText(Graphics g, AbstractButton b, Rectangle r, String text) {
			if (!b.isEnabled()) {
				b.setForeground(DIM);
			}
			super.paintText(g, b, r, text);
		}

		public Dimension getPreferredSize(JComponent c) {
			Dimension d = super.getPreferredSize(c);
			return new Dimension(d.width, Math.max(d.height, 24));
		}
	}

	/** Ô tích dạng công tắc gạt. */
	public static class SwitchUI extends BasicCheckBoxUI {
		public static ComponentUI createUI(JComponent c) {
			return new SwitchUI();
		}

		public void installUI(JComponent c) {
			super.installUI(c);
			c.setOpaque(false);
		}

		public Dimension getPreferredSize(JComponent c) {
			AbstractButton b = (AbstractButton) c;
			FontMetrics fm = c.getFontMetrics(c.getFont());
			String t = b.getText();
			int tw = t == null || t.length() == 0 ? 0 : fm.stringWidth(t) + 8;
			return new Dimension(34 + tw, Math.max(20, fm.getHeight() + 4));
		}

		public void paint(Graphics g0, JComponent c) {
			AbstractButton b = (AbstractButton) c;
			Graphics2D g = (Graphics2D) g0.create();
			aa(g);
			int h = c.getHeight(), ty = (h - 16) / 2;
			boolean on = b.isSelected();
			g.setColor(!c.isEnabled() ? mix(BORDER, BG, 0.4f) : on ? ACCENT : BORDER);
			g.fillRoundRect(0, ty, 30, 16, 16, 16);
			g.setColor(Color.WHITE);
			g.fillOval(on ? 15 : 2, ty + 2, 12, 12);
			String t = b.getText();
			if (t != null && t.length() > 0) {
				g.setColor(c.isEnabled() ? c.getForeground() : DIM);
				g.setFont(c.getFont());
				FontMetrics fm = g.getFontMetrics();
				g.drawString(t, 38, (h + fm.getAscent() - fm.getDescent()) / 2);
			}
			g.dispose();
		}
	}

	/** Thanh cuộn mảnh, bo tròn, không có nút mũi tên. */
	public static class ThinScrollUI extends BasicScrollBarUI {
		public static ComponentUI createUI(JComponent c) {
			return new ThinScrollUI();
		}

		protected JButton createDecreaseButton(int o) {
			return zero();
		}

		protected JButton createIncreaseButton(int o) {
			return zero();
		}

		private JButton zero() {
			JButton b = new JButton();
			b.setPreferredSize(new Dimension(0, 0));
			b.setMinimumSize(new Dimension(0, 0));
			b.setMaximumSize(new Dimension(0, 0));
			return b;
		}

		public Dimension getPreferredSize(JComponent c) {
			return new Dimension(10, 10);
		}

		protected void paintTrack(Graphics g, JComponent c, Rectangle r) {
			g.setColor(BG);
			g.fillRect(r.x, r.y, r.width, r.height);
		}

		protected void paintThumb(Graphics g0, JComponent c, Rectangle r) {
			if (r.isEmpty() || !scrollbar.isEnabled()) {
				return;
			}
			Graphics2D g = (Graphics2D) g0.create();
			aa(g);
			g.setColor(isThumbRollover() || isDragging ? ACCENT : mix(BORDER, FG, 0.15f));
			g.fillRoundRect(r.x + 2, r.y + 2, r.width - 4, r.height - 4, 8, 8);
			g.dispose();
		}
	}

	/** Thanh menu phẳng, cùng màu nền với cửa sổ (Windows/Metal đều tự vẽ nền riêng nên phải ghi đè). */
	public static class FlatBarUI extends BasicMenuBarUI {
		public static ComponentUI createUI(JComponent c) {
			return new FlatBarUI();
		}

		public void paint(Graphics g, JComponent c) {
			g.setColor(BG);
			g.fillRect(0, 0, c.getWidth(), c.getHeight());
			g.setColor(BORDER);
			g.fillRect(0, c.getHeight() - 1, c.getWidth(), 1);
		}
	}
}
