package org.microemu.app;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridLayout;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import javax.swing.Box;
import javax.swing.BorderFactory;
import javax.swing.JDialog;
import javax.swing.JList;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.ButtonGroup;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;
import javax.swing.DefaultListModel;
import java.awt.Color;
import java.awt.Font;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.Insets;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTabbedPane;
import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.event.ChangeEvent;
import javax.swing.event.ChangeListener;
import javax.swing.filechooser.FileNameExtensionFilter;

import org.microemu.app.ui.swing.SwingDeviceComponent;
import org.microemu.app.ui.swing.SwingDisplayComponent;
import org.microemu.app.ui.swing.SyncHook;
import org.microemu.app.v2.Slot;
import org.microemu.log.Logger;

/** Che779 EmulatorV2: nhieu tab game trong mot cua so (che do Tab hoac Luoi). */
public class V2Main extends Main {
	public static final List<Slot> SLOTS = new CopyOnWriteArrayList<Slot>();
	private static final Map<Slot, SlotView> VIEWS = new HashMap<Slot, SlotView>();
	private static int nextId = 1;
	private static volatile V2Main me;

	private static JPanel host;
	private static JTabbedPane tabs;
	private static JPanel grid;
	private static boolean gridMode = true;
	/** Cách phóng: 0 Tự động (cũ, tối đa 3x), 1 Số nguyên (nét, không nhòe), 2 Vừa khung (tối đa 6x). */
	static int viewMode = 0;
	/** Nội suy: 0 Tự động (cũ: gần nhất khi phóng, mượt khi thu), 1 Gần nhất, 2 Mượt. */
	static int interpMode = 0;
	/** Cửa sổ nhớ lại: x,y,w,h,maximized (null = chưa có). */
	static int[] winState = null;
	private static boolean fullscreen = false;
	/** Bố cục: 0 Cổ điển, 1 Mới (danh sách tab trái, game giữa, thông tin tab phải; chỉ ở dạng Tab). */
	static int layout = 1;
	private static SidePanels side;
	private static boolean syncing;
	private static volatile Slot selected;
	/** Giao diện: 0 Tối (mặc định), 1 Sáng. Đọc từ tabs.txt khi khởi động (áp dụng khi mở lại). */
	static int theme = 0;
	static Color BG = new Color(0x14161D), TILE = new Color(0x1C1E27), CARD = new Color(0x242733),
			ACCENT = new Color(0x00AEEF), HEAD = new Color(0x1E2A44), FG = new Color(0xE6E8EF), DIM = new Color(0x8A8FA3),
			BORDER = new Color(0x2C2F3C);
	/** Màu tab người dùng chọn (tên, RGB); chỉ số 0 = không màu. */
	static final String[] TAB_COLOR_NAMES = { "Không màu", "Đỏ", "Cam", "Vàng", "Lục", "Lam", "Tím" };
	static final int[] TAB_COLORS = { -1, 0xE5484D, 0xF08A24, 0xE5C100, 0x30A46C, 0x0091FF, 0x8E4EC6 };
	/** Ghi chú/màu/khóa theo id tab: {ghi chú, chỉ số màu, "1" nếu khóa}. Lưu trong tabs.txt dòng meta|. */
	static final java.util.Map<Integer, String[]> META = new java.util.HashMap<Integer, String[]>();

	static String[] meta(int id) {
		String[] m = META.get(id);
		return m == null ? new String[] { "", "0", "0" } : m;
	}

	static boolean isLocked(Slot s) {
		return "1".equals(meta(s.id)[2]);
	}

	/** Đóng game của tab trừ khi tab bị khóa. */
	static void closeIfUnlocked(Slot s) {
		if (!isLocked(s)) {
			s.close();
		}
	}

	/** Chọn bảng màu; gọi trước khi tạo giao diện (sau khi đã biết thư mục dữ liệu). */
	static void applyTheme(int t) {
		theme = t == 1 ? 1 : 0;
		if (theme == 1) {
			BG = new Color(0xEEF0F5);
			TILE = new Color(0xFFFFFF);
			CARD = new Color(0xF4F6FB);
			ACCENT = new Color(0x0A7FD1);
			HEAD = new Color(0xD7E6FA);
			FG = new Color(0x1B1E27);
			DIM = new Color(0x646B80);
			BORDER = new Color(0xC9CEDB);
		}
	}

	static void loadTheme() {
		try {
			File f = new File(Che779.dataDir(), "tabs.txt");
			if (!f.isFile()) {
				return;
			}
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
			try {
				String line;
				while ((line = br.readLine()) != null) {
					if (line.startsWith("theme=")) {
						applyTheme(Integer.parseInt(line.substring(6).trim()));
						return;
					}
				}
			} finally {
				br.close();
			}
		} catch (Throwable t) {
			Logger.debug("loadTheme", t.toString());
		}
	}
	private static volatile boolean syncAll = true;
	public static volatile boolean syncKeys = true, syncMouse = true;
	private static volatile boolean replaying = false;
	private static int defW = 176, defH = 208;

	// bo nho
	private static volatile int heapThreshold = 0; // % (0 = tat)
	private static long lastCpuTime;
	private static long lastCpuWall = System.nanoTime();

	public V2Main() {
		super();
		me = this;
		setTitle(Che779.NAME + " " + Che779.VERSION);
		setResizable(true);
		Che779.setIpActive(false);
		initLogging();
		ProxyManager.onSlotChange = new Runnable() {
			public void run() {
				if (javax.swing.SwingUtilities.isEventDispatchThread()) {
					saveSlotProxies();
				} else {
					javax.swing.SwingUtilities.invokeLater(new Runnable() {
						public void run() {
							saveSlotProxies();
						}
					});
				}
			}
		};
		getContentPane().setBackground(BG);
		setTransferHandler(new DropHandler(null));
		((javax.swing.JComponent) getContentPane()).setTransferHandler(new DropHandler(null));
		buildMenus();
		Main.repaintAll = new Runnable() {
			public void run() {
				for (Slot s : SLOTS) {
					if (s.isRunning()) {
						s.repaintGame();
					}
				}
			}
		};
		SwingDeviceComponent.syncHook = new SyncHook() {
			public void onEvent(Component source, java.awt.AWTEvent e) {
				replay(source, e);
			}
		};
		SwingDisplayComponent.syncHook = SwingDeviceComponent.syncHook;
		startMemoryTimer();
	}

	@Override
	protected Component createContents(Container parent) {
		// Main yeu cau devicePanel; tab that nam trong cac Slot.
		devicePanel = new SwingDeviceComponent();
		host = new JPanel(new BorderLayout());
		tabs = new JTabbedPane(JTabbedPane.TOP, JTabbedPane.SCROLL_TAB_LAYOUT);
		tabs.addChangeListener(new ChangeListener() {
			public void stateChanged(ChangeEvent e) {
				Component c = tabs.getSelectedComponent();
				if (c instanceof SlotView) {
					((SlotView) c).focusGame();
					if (layout == 1 && !syncing) {
						select(((SlotView) c).slot);
					}
					refreshSide();
				}
			}
		});
		grid = new WrapGrid();
		installDrop(host, null);
		installDrop(grid, null);
		installDrop(tabs, null);
		host.setBackground(BG);
		tabs.setBackground(BG);
		tabs.setForeground(FG);
		host.add(tabs, BorderLayout.CENTER);
		return host;
	}

	/** Chon thanh phan nhan chuot (man hinh game hay khung thiet bi) tai toa do p cua devicePanel; q = toa do tuong doi. */
	static Component mouseTarget(Slot s, java.awt.Point p, java.awt.Point q) {
		Component dc = s.devicePanel.getDisplayComponent() instanceof Component ? (Component) s.devicePanel.getDisplayComponent() : null;
		if (dc != null && dc.getBounds().contains(p)) {
			q.setLocation(p.x - dc.getX(), p.y - dc.getY());
			return dc;
		}
		q.setLocation(p);
		return s.devicePanel;
	}

	/** Khung chua man hinh game: tu thu phong cho vua o tab va chuyen toa do chuot. */
	static final class ScaleHolder extends JPanel {
		final Slot slot;
		final SwingDeviceComponent dev;
		double sc = 1;
		int ox, oy, pw = 1, ph = 1;

		ScaleHolder(final Slot s) {
			super(null);
			this.slot = s;
			this.dev = s.devicePanel;
			setOpaque(true);
			setBackground(CARD);
			dev.setOpaque(false);
			dev.repaintTarget = this;
			((SwingDisplayComponent) dev.getDisplayComponent()).repaintTarget = this;
			add(dev);
			MouseAdapter ma = new MouseAdapter() {
				public void mousePressed(MouseEvent e) {
					dev.requestFocusInWindow();
					fwd(e);
				}

				public void mouseReleased(MouseEvent e) {
					fwd(e);
				}

				public void mouseDragged(MouseEvent e) {
					fwd(e);
				}

				public void mouseMoved(MouseEvent e) {
					fwd(e);
				}

				public void mouseClicked(MouseEvent e) {
					fwd(e);
				}
			};
			addMouseListener(ma);
			addMouseMotionListener(ma);
			addMouseWheelListener(new java.awt.event.MouseWheelListener() {
				public void mouseWheelMoved(java.awt.event.MouseWheelEvent e) {
					if (slot.state != Slot.State.RUNNING) {
						return;
					}
					int x = (int) Math.round((e.getX() - ox) / sc), y = (int) Math.round((e.getY() - oy) / sc);
					java.awt.Point q = new java.awt.Point();
					Component t = mouseTarget(slot, new java.awt.Point(x, y), q);
					t.dispatchEvent(new java.awt.event.MouseWheelEvent(t, e.getID(), e.getWhen(), e.getModifiers(), q.x, q.y,
							e.getClickCount(), false, e.getScrollType(), e.getScrollAmount(), e.getWheelRotation()));
				}
			});
		}

		private void calc() {
			Dimension d = dev.getPreferredSize();
			pw = Math.max(1, d.width);
			ph = Math.max(1, d.height);
			double w = Math.max(1, getWidth() - 8), h = Math.max(1, getHeight() - 8);
			double fit = Math.min(w / pw, h / ph);
			if (viewMode == 1) {
				sc = fit >= 1 ? Math.min(Math.floor(fit), 6.0) : fit;
			} else if (viewMode == 2) {
				sc = Math.min(fit, 6.0);
			} else {
				sc = Math.min(fit, 3.0);
			}
			sc = Math.max(0.1, sc);
			ox = (int) ((getWidth() - pw * sc) / 2);
			oy = (int) ((getHeight() - ph * sc) / 2);
			if (dev.getWidth() != pw || dev.getHeight() != ph || dev.getX() != 0 || dev.getY() != 0) {
				dev.setBounds(0, 0, pw, ph);
			}
		}

		public void doLayout() {
			calc();
		}

		public Dimension getPreferredSize() {
			Dimension d = dev.getPreferredSize();
			return new Dimension(d.width + 8, d.height + 8);
		}

		public Dimension getMinimumSize() {
			return new Dimension(40, 40);
		}

		protected void paintChildren(java.awt.Graphics g) {
			// man hinh game duoc ve truc tiep trong paintComponent (khong ve component con)
		}

		protected void paintComponent(java.awt.Graphics g) {
			super.paintComponent(g);
			calc();
			java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
			try {
				g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
						interpMode == 1 ? java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
								: interpMode == 2 ? java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR
										: sc >= 1 ? java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR
												: java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
				g2.translate(ox, oy);
				((SwingDisplayComponent) dev.getDisplayComponent()).paintScaled(g2, (int) Math.round(pw * sc), (int) Math.round(ph * sc));
			} finally {
				g2.dispose();
			}
		}

		void fwd(MouseEvent e) {
			if (slot.state != Slot.State.RUNNING) {
				return;
			}
			int x = (int) Math.round((e.getX() - ox) / sc), y = (int) Math.round((e.getY() - oy) / sc);
			java.awt.Point q = new java.awt.Point();
			Component t = mouseTarget(slot, new java.awt.Point(x, y), q);
			t.dispatchEvent(new MouseEvent(t, e.getID(), e.getWhen(), e.getModifiers(), q.x, q.y, e.getClickCount(),
					e.isPopupTrigger(), e.getButton()));
		}
	}

	// ------------------------------------------------------------------ tab
	/** So thu tu hien thi cua tab (1..N, tu dong danh lai khi xoa/them). */
	static int num(Slot s) {
		return SLOTS.indexOf(s) + 1;
	}

	public static Slot addSlot() {
		return addSlot(-1);
	}

	/** forcedId: id noi bo giu nguyen (de du lieu RMS/proxy cua tab khong bi lech khi khoi phuc). */
	public static Slot addSlot(int forcedId) {
		if (forcedId <= 0 || forcedId >= nextId && false) {
			forcedId = nextId;
		}
		for (Slot o : SLOTS) {
			if (o.id == forcedId) {
				forcedId = nextId;
			}
		}
		nextId = Math.max(nextId, forcedId + 1);
		final Slot s = new Slot(forcedId, defW, defH);
		SLOTS.add(s);
		try {
			s.ensureDevice();
			s.initPanel();
		} catch (Throwable t) {
			Logger.error("Không tạo được tab", t);
		}
		SlotView v = new SlotView(s);
		VIEWS.put(s, v);
		s.addListener(new Slot.Listener() {
			public void slotChanged(Slot sl) {
				onSlotChanged(sl);
			}
		});
		rebuild();
		saveTabs();
		if (!gridMode) {
			tabs.setSelectedComponent(v);
		}
		return s;
	}

	static void onSlotChanged(Slot s) {
		SlotView v = VIEWS.get(s);
		if (v != null) {
			v.refresh();
			v.paintImmediately(0, 0, v.getWidth(), v.getHeight());
		}
		if (!gridMode) {
			int i = tabs.indexOfComponent(v);
			if (i >= 0) {
				tabs.setTitleAt(i, tabTitle(s));
			}
		}
		refreshSide();
		saveTabs();
	}

	static String tabTitle(Slot s) {
		String n = s.name;
		if (n != null && n.length() > 16) {
			n = n.substring(0, 15) + "…";
		}
		return "Tab " + num(s) + ": " + n;
	}

	public static void removeSlot(final Slot s) {
		if (SLOTS.size() <= 1) {
			JOptionPane.showMessageDialog(me, "Không thể xóa Tab cuối cùng! Cần duy trì ít nhất 1 Tab.", "Thông báo",
					JOptionPane.WARNING_MESSAGE);
			return;
		}
		SLOTS.remove(s);
		VIEWS.remove(s);
		ProxyManager.clearSlotProxy(s.id);
		if (selected == s) {
			selected = null;
		}
		Thread t = new Thread(new Runnable() {
			public void run() {
				s.dispose();
			}
		}, "slot-" + s.id + "-dispose");
		t.setDaemon(true);
		t.start();
		rebuild();
		saveTabs();
	}

	static void select(Slot s) {
		Slot old = selected;
		selected = s;
		if (old != null && VIEWS.get(old) != null) {
			VIEWS.get(old).paintBorder();
		}
		if (s != null && VIEWS.get(s) != null) {
			VIEWS.get(s).paintBorder();
		}
		refreshSide();
	}

	static void removeSelected() {
		Slot s = selected != null && SLOTS.contains(selected) ? selected : (SLOTS.isEmpty() ? null : SLOTS.get(SLOTS.size() - 1));
		if (s != null) {
			if (isLocked(s)) {
				JOptionPane.showMessageDialog(me, "Tab này đang bị khóa (bấm chuột phải vào tab để mở khóa).", "Tab bị khóa", JOptionPane.INFORMATION_MESSAGE);
				return;
			}
			removeSlot(s);
		}
	}

	static void closeAllGames() {
		if (JOptionPane.showConfirmDialog(me, "Đóng tất cả game đang chạy?", "Xác nhận", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
			for (Slot s : SLOTS) {
				closeIfUnlocked(s);
			}
		}
	}

	static void resizeDialog() {
		JPanel p = new JPanel(new GridLayout(0, 2, 6, 6));
		javax.swing.JSpinner w = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(defW, 64, 1280, 1));
		javax.swing.JSpinner h = new javax.swing.JSpinner(new javax.swing.SpinnerNumberModel(defH, 64, 1280, 1));
		p.add(new JLabel("Rộng (px):"));
		p.add(w);
		p.add(new JLabel("Cao (px):"));
		p.add(h);
		if (JOptionPane.showConfirmDialog(me, p, "Kích thước màn hình mọi tab", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
			defW = ((Number) w.getValue()).intValue();
			defH = ((Number) h.getValue()).intValue();
			for (Slot s : SLOTS) {
				s.resize(defW, defH);
			}
			saveTabs();
			host.revalidate();
		}
	}

	static void rebuild() {
		host.removeAll();
		if (gridMode) {
			int n = Math.max(1, SLOTS.size());
			int cols = (int) Math.ceil(Math.sqrt(n));
			int rows = (int) Math.ceil(n / (double) cols);
			grid.removeAll();
			for (Slot s : SLOTS) {
				grid.add(VIEWS.get(s));
			}
			JScrollPane sp = new JScrollPane(grid, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
					JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
			sp.setBorder(null);
			sp.getViewport().setBackground(BG);
			sp.getVerticalScrollBar().setUnitIncrement(24);
			host.add(sp, BorderLayout.CENTER);
		} else {
			Component sel = tabs.getSelectedComponent();
			tabs.removeAll();
			for (Slot s : SLOTS) {
				SlotView v = VIEWS.get(s);
				tabs.addTab(tabTitle(s), v);
			}
			if (sel != null && tabs.indexOfComponent(sel) >= 0) {
				tabs.setSelectedComponent(sel);
			}
			applyTabStrip();
			if (layout == 1) {
				if (side == null) {
					side = new SidePanels();
				}
				host.add(side.left, BorderLayout.WEST);
				host.add(side.center(tabs), BorderLayout.CENTER);
				host.add(side.right, BorderLayout.EAST);
			} else {
				host.add(tabs, BorderLayout.CENTER);
			}
		}
		for (SlotView v : VIEWS.values()) {
			v.refresh();
		}
		refreshSide();
		host.revalidate();
		host.repaint();
		if (me != null) {
			me.refreshExtra();
		}
	}

	static Slot current() {
		if (selected != null && SLOTS.contains(selected)) {
			return selected;
		}
		if (!gridMode) {
			Component c = tabs.getSelectedComponent();
			if (c instanceof SlotView) {
				return ((SlotView) c).slot;
			}
		} else {
			Component f = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
			for (Slot s : SLOTS) {
				if (f != null && SwingUtilities.isDescendingFrom(f, VIEWS.get(s))) {
					return s;
				}
			}
		}
		return SLOTS.isEmpty() ? null : SLOTS.get(0);
	}

	static void openInto(Slot s, String path) {
		s.open(path);
	}

	static void chooseAndOpen(Slot s) {
		JFileChooser fc = new JFileChooser(lastDir());
		fc.setFileFilter(new FileNameExtensionFilter("Game Java (*.jar, *.jad)", "jar", "jad"));
		if (fc.showOpenDialog(me) == JFileChooser.APPROVE_OPTION) {
			File f = fc.getSelectedFile();
			Config.setRecentDirectory("recentJadDirectory", f.getParent());
			openInto(s, f.getAbsolutePath());
		}
	}

	private static File lastDir() {
		String d = Config.getRecentDirectory("recentJadDirectory");
		return d == null ? null : new File(d);
	}

	// ------------------------------------------------------------------ luu tab
	private static File tabsFile() {
		File d = Che779.dataDir();
		return d == null ? null : new File(d, "tabs.txt");
	}

	private static File proxyFile() {
		File d = Che779.dataDir();
		return d == null ? null : new File(d, "tab_proxies.txt");
	}

	static volatile boolean loadingProxies;

	/** Luu proxy rieng tung tab: id|D (truc tiep) hoac id|P|host|port|user|pass|type. */
	static void saveSlotProxies() {
		if (loadingProxies) {
			return;
		}
		try {
			File f = proxyFile();
			if (f == null) {
				return;
			}
			StringBuilder sb = new StringBuilder();
			sb.append(DataStore.HEADER).append('\n');
			for (Slot s : SLOTS) {
				if (!ProxyManager.hasSlotSetting(s.id)) {
					continue;
				}
				ProxyManager.Proxy p = ProxyManager.slotProxyOf(s.id);
				if (p == null) {
					sb.append(s.id).append("|D\n");
				} else {
					// mật khẩu được mã hóa (Secret) trước khi ghi
					sb.append(s.id).append("|P|").append(p.host).append('|').append(p.port).append('|').append(p.user)
							.append('|').append(Secret.enc(p.pass)).append('|').append(p.type).append('\n');
				}
			}
			DataStore.writeAtomic(f, sb.toString());
		} catch (Throwable t) {
			Logger.debug("saveSlotProxies", t.toString());
		}
	}

	static void loadSlotProxies() {
		File f = proxyFile();
		if (f == null || !f.exists()) {
			return;
		}
		loadingProxies = true;
		boolean legacy = false;
		try {
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
			try {
				String line;
				boolean first = true;
				while ((line = br.readLine()) != null) {
					if (first) {
						first = false;
						legacy = !DataStore.isCurrent(line);
					}
					if (line.startsWith("#")) {
						continue;
					}
					String[] p = line.split("\\|", -1);
					if (p.length < 2) {
						continue;
					}
					int id = Integer.parseInt(p[0]);
					boolean exists = false;
					for (Slot s : SLOTS) {
						if (s.id == id) {
							exists = true;
						}
					}
					if (!exists) {
						continue;
					}
					if (p[1].equals("D")) {
						ProxyManager.setSlotProxy(id, null);
					} else if (p.length >= 7) {
						int port = Integer.parseInt(p[3]);
						ProxyManager.Proxy found = null;
						for (ProxyManager.Proxy x : ProxyManager.all()) {
							if (x.host.equals(p[2]) && x.port == port && x.user.equals(p[4])) {
								found = x;
							}
						}
						if (found == null) {
							found = new ProxyManager.Proxy();
							found.host = p[2];
							found.port = port;
							found.user = p[4];
							found.pass = Secret.dec(p[5]);
							found.type = p[6];
							ProxyManager.all().add(found);
							ProxyManager.save();
						}
						ProxyManager.setSlotProxy(id, found);
					}
				}
			} finally {
				br.close();
			}
		} catch (Throwable t) {
			Logger.debug("loadSlotProxies", t.toString());
		} finally {
			loadingProxies = false;
		}
		if (legacy) {
			// định dạng trước 1.4.0: sao lưu rồi ghi lại có tiêu đề và mật khẩu mã hóa
			saveSlotProxies();
		}
		for (SlotView sv : VIEWS.values()) {
			sv.refresh();
		}
	}

	// ---- menu "Xem", F11, công cụ dữ liệu (từ 1.4.0)
	private JMenu buildViewMenu(JCheckBoxMenuItem tabMode, JCheckBoxMenuItem gridItem, JMenu size) {
		JMenu v = new JMenu("Xem");
		final JCheckBoxMenuItem tm = tabMode, gm = gridItem;
		v.addMenuListener(new javax.swing.event.MenuListener() {
			public void menuSelected(javax.swing.event.MenuEvent e) {
				tm.setSelected(!gridMode); // trạng thái thật (dữ liệu tab nạp sau khi dựng menu)
				gm.setSelected(gridMode);
			}

			public void menuDeselected(javax.swing.event.MenuEvent e) {
			}

			public void menuCanceled(javax.swing.event.MenuEvent e) {
			}
		});
		v.add(tabMode);
		v.add(gridItem);
		v.add(size);
		v.addSeparator();
		JMenu lay = new JMenu("Bố cục (dạng Tab)");
		javax.swing.ButtonGroup lg = new javax.swing.ButtonGroup();
		String[] ln = { "Cổ điển (thanh tab ngang)", "Mới (danh sách tab + thông tin tab)" };
		for (int i = 0; i < ln.length; i++) {
			final int k = i;
			javax.swing.JRadioButtonMenuItem it = new javax.swing.JRadioButtonMenuItem(ln[i], layout == i);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					layout = k;
					saveTabs();
					rebuild();
				}
			});
			lg.add(it);
			lay.add(it);
		}
		v.add(lay);
		JMenu zoom = new JMenu("Phóng");
		String[] zn = { "Tự động (như cũ, tối đa 3x)", "Số nguyên (nét, không nhòe)", "Vừa khung (tối đa 6x)" };
		javax.swing.ButtonGroup zg = new javax.swing.ButtonGroup();
		for (int i = 0; i < zn.length; i++) {
			final int k = i;
			javax.swing.JRadioButtonMenuItem it = new javax.swing.JRadioButtonMenuItem(zn[i], viewMode == i);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					viewMode = k;
					repaintViews();
					saveTabs();
				}
			});
			zg.add(it);
			zoom.add(it);
		}
		v.add(zoom);
		JMenu th = new JMenu("Giao diện (áp dụng khi mở lại)");
		javax.swing.ButtonGroup tg = new javax.swing.ButtonGroup();
		String[] tn = { "Tối", "Sáng" };
		for (int i = 0; i < tn.length; i++) {
			final int k = i;
			javax.swing.JRadioButtonMenuItem it = new javax.swing.JRadioButtonMenuItem(tn[i], theme == i);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					theme = k;
					saveTabs();
					JOptionPane.showMessageDialog(V2Main.this, "Đã lưu. Giao diện " + (k == 0 ? "Tối" : "Sáng") + " sẽ áp dụng khi mở lại chương trình.", "Giao diện", JOptionPane.INFORMATION_MESSAGE);
				}
			});
			tg.add(it);
			th.add(it);
		}
		v.add(th);
		JMenu ip = new JMenu("Nội suy ảnh");
		String[] in = { "Tự động (như cũ)", "Gần nhất (sắc nét)", "Mượt (bilinear)" };
		javax.swing.ButtonGroup ig = new javax.swing.ButtonGroup();
		for (int i = 0; i < in.length; i++) {
			final int k = i;
			javax.swing.JRadioButtonMenuItem it = new javax.swing.JRadioButtonMenuItem(in[i], interpMode == i);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					interpMode = k;
					repaintViews();
					saveTabs();
				}
			});
			ig.add(it);
			ip.add(it);
		}
		v.add(ip);
		v.addSeparator();
		final JCheckBoxMenuItem fs = new JCheckBoxMenuItem("Toàn màn hình", fullscreen);
		fs.setAccelerator(javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_F11, 0));
		fs.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setFullscreen(fs.isSelected());
			}
		});
		v.add(fs);
		JMenuItem max = new JMenuItem("Phóng to / Khôi phục cửa sổ");
		max.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setExtendedState((getExtendedState() & java.awt.Frame.MAXIMIZED_BOTH) != 0 ? java.awt.Frame.NORMAL
						: java.awt.Frame.MAXIMIZED_BOTH);
			}
		});
		v.add(max);
		return v;
	}

	/** Menu chuột phải của tab: ghi chú, màu, khóa. */
	static void showMetaMenu(final Slot s, Component c, int x, int y) {
		javax.swing.JPopupMenu pm = new javax.swing.JPopupMenu();
		JMenuItem note = new JMenuItem("Ghi chú tab...");
		note.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				String cur = meta(s.id)[0];
				Object r = JOptionPane.showInputDialog(me, "Ghi chú cho tab " + num(s) + " (để trống = xóa):", "Ghi chú tab",
						JOptionPane.PLAIN_MESSAGE, null, null, cur);
				if (r != null) {
					setMeta(s, 0, r.toString().replace('\n', ' ').replace('|', '/').trim());
				}
			}
		});
		pm.add(note);
		JMenu col = new JMenu("Màu tab");
		for (int i = 0; i < TAB_COLOR_NAMES.length; i++) {
			final int k = i;
			JMenuItem it = new JMenuItem((i > 0 ? "■ " : "") + TAB_COLOR_NAMES[i]);
			if (i > 0) {
				it.setForeground(new Color(TAB_COLORS[i]));
			}
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					setMeta(s, 1, String.valueOf(k));
				}
			});
			col.add(it);
		}
		pm.add(col);
		final JCheckBoxMenuItem lock = new JCheckBoxMenuItem("Khóa tab (chặn đóng/xóa nhầm)", isLocked(s));
		lock.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setMeta(s, 2, lock.isSelected() ? "1" : "0");
			}
		});
		pm.add(lock);
		pm.show(c, x, y);
	}

	static void setMeta(Slot s, int field, String v) {
		String[] m = meta(s.id).clone();
		m[field] = v;
		META.put(s.id, m);
		SlotView sv = VIEWS.get(s);
		if (sv != null) {
			sv.refresh();
		}
		saveTabs();
	}

	private void repaintViews() {
		for (SlotView sv : VIEWS.values()) {
			sv.revalidate();
			sv.repaint();
		}
	}

	/** Toàn màn hình: bỏ viền cửa sổ + phóng tối đa; thanh menu vẫn hiện. */
	void setFullscreen(boolean on) {
		if (on == fullscreen) {
			return;
		}
		fullscreen = on;
		boolean vis = isVisible();
		dispose();
		setUndecorated(on);
		setExtendedState(on ? java.awt.Frame.MAXIMIZED_BOTH : java.awt.Frame.NORMAL);
		if (vis) {
			setVisible(true);
		}
	}

	private void addDataItems() {
		JMenuItem ex = new JMenuItem("Xuất bộ dữ liệu (.zip)...");
		ex.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				saveTabs();
				DataTools.exportBundle(V2Main.this);
			}
		});
		JMenuItem im = new JMenuItem("Nhập bộ dữ liệu (.zip)...");
		im.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (DataTools.importBundle(V2Main.this)) {
					DataTools.exitNow();
				}
			}
		});
		JMenuItem rs = new JMenuItem("Khôi phục từ sao lưu...");
		rs.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				if (DataTools.restoreBackup(V2Main.this)) {
					DataTools.exitNow();
				}
			}
		});
		JMenuItem od = new JMenuItem("Mở thư mục dữ liệu");
		od.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				DataTools.openDataDir(V2Main.this);
			}
		});
		menuFile.add(ex);
		menuFile.add(im);
		menuFile.add(rs);
		menuFile.add(od);
	}

	private void addHelpTools() {
		if (menuHelp == null) {
			return;
		}
		menuHelp.addSeparator();
		JMenuItem od = new JMenuItem("Mở thư mục dữ liệu");
		od.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				DataTools.openDataDir(V2Main.this);
			}
		});
		JMenuItem rp = new JMenuItem("Xuất báo cáo lỗi (.zip)...");
		rp.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				DataTools.exportReport(V2Main.this);
			}
		});
		menuHelp.add(od);
		menuHelp.add(rp);
	}

	/** Ghi lại vị trí/kích thước cửa sổ (không ghi khi đang toàn màn hình). */
	static void captureWindow(java.awt.Frame f) {
		if (fullscreen) {
			return;
		}
		boolean mx = (f.getExtendedState() & java.awt.Frame.MAXIMIZED_BOTH) != 0;
		java.awt.Rectangle b = f.getBounds();
		if (mx && winState != null) {
			winState[4] = 1;
		} else {
			winState = new int[] { b.x, b.y, b.width, b.height, mx ? 1 : 0 };
		}
	}

	static void saveTabs() {
		try {
			File f = tabsFile();
			if (f == null) {
				return;
			}
			StringBuilder sb = new StringBuilder();
			sb.append(DataStore.HEADER).append('\n');
			sb.append("ui=2\n");
			sb.append("grid=").append(gridMode).append('\n');
			sb.append("size=").append(defW).append('x').append(defH).append('\n');
			sb.append("theme=").append(theme).append('\n');
			sb.append("layout=").append(layout).append('\n');
			sb.append("view=").append(viewMode).append('\n');
			sb.append("interp=").append(interpMode).append('\n');
			if (winState != null) {
				sb.append("win=").append(winState[0]).append(',').append(winState[1]).append(',').append(winState[2])
						.append(',').append(winState[3]).append(',').append(winState[4]).append('\n');
			}
			for (Slot s : SLOTS) {
				String[] mt = META.get(s.id);
				if (mt != null && (mt[0].length() > 0 || !mt[1].equals("0") || mt[2].equals("1"))) {
					sb.append("meta|").append(s.id).append('|')
							.append(java.util.Base64.getEncoder().encodeToString(mt[0].getBytes("UTF-8"))).append('|')
							.append(mt[1]).append('|').append(mt[2]).append('\n');
				}
				sb.append("tab|").append(s.id).append('|').append(s.jarPath == null ? "" : s.jarPath).append('|')
						.append(s.getWidthPx()).append('|').append(s.getHeightPx()).append('\n');
			}
			// ghi nguyên tử + sao lưu bản cũ một lần mỗi phiên (DataStore)
			DataStore.writeAtomic(f, sb.toString());
		} catch (Throwable t) {
			Logger.debug("saveTabs", t.toString());
		}
	}

	static List<String[]> loadTabs() {
		List<String[]> r = new ArrayList<String[]>();
		boolean ui2 = false;
		try {
			File f = tabsFile();
			if (f == null || !f.exists()) {
				return r;
			}
			BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(f), "UTF-8"));
			try {
				String line;
				while ((line = br.readLine()) != null) {
					if (line.equals("ui=2")) {
						ui2 = true;
					} else if (line.startsWith("grid=")) {
						if (ui2) {
							gridMode = line.endsWith("true");
						}
					} else if (line.startsWith("size=") && ui2) {
						String[] p = line.substring(5).split("x");
						defW = Integer.parseInt(p[0]);
						defH = Integer.parseInt(p[1]);
					} else if (line.startsWith("layout=")) {
						layout = Integer.parseInt(line.substring(7).trim()) == 0 ? 0 : 1;
					} else if (line.startsWith("view=")) {
						viewMode = Math.max(0, Math.min(2, Integer.parseInt(line.substring(5).trim())));
					} else if (line.startsWith("interp=")) {
						interpMode = Math.max(0, Math.min(2, Integer.parseInt(line.substring(7).trim())));
					} else if (line.startsWith("win=")) {
						String[] p = line.substring(4).split(",");
						if (p.length == 5) {
							winState = new int[5];
							for (int i = 0; i < 5; i++) {
								winState[i] = Integer.parseInt(p[i].trim());
							}
						}
					} else if (line.startsWith("meta|")) {
						String[] p = line.split("\\|", -1);
						if (p.length >= 5) {
							META.put(Integer.parseInt(p[1]), new String[] {
									new String(java.util.Base64.getDecoder().decode(p[2]), "UTF-8"),
									String.valueOf(Math.max(0, Math.min(TAB_COLORS.length - 1, Integer.parseInt(p[3])))),
									p[4].equals("1") ? "1" : "0" });
						}
					} else if (line.startsWith("tab|")) {
						r.add(line.split("\\|", -1));
					}
				}
			} finally {
				br.close();
			}
		} catch (Throwable t) {
			Logger.debug("loadTabs", t.toString());
		}
		if (!ui2) {
			for (String[] t : r) {
				t[3] = String.valueOf(defW);
				t[4] = String.valueOf(defH);
			}
		}
		return r;
	}

	// ------------------------------------------------------------------ dong bo
	private static void replay(Component source, java.awt.AWTEvent e) {
		if (Boolean.getBoolean("che779.dbg") && e instanceof MouseEvent && e.getID() == MouseEvent.MOUSE_PRESSED) {
			System.out.println("ST replay? replaying=" + replaying + " syncAll=" + syncAll + " mouse=" + syncMouse + " src=" + source.getClass().getSimpleName());
		}
		if (replaying || !syncAll) {
			return;
		}
		Slot from = null;
		for (Slot s : SLOTS) {
			if (SwingUtilities.isDescendingFrom(source, s.devicePanel)) {
				from = s;
				break;
			}
		}
		if (Boolean.getBoolean("che779.dbg") && e instanceof MouseEvent && e.getID() == MouseEvent.MOUSE_PRESSED) {
			System.out.println("ST from=" + (from == null ? null : from.id + " sync=" + from.syncEnabled));
		}
		if (from == null || !from.syncEnabled) {
			return;
		}
		replaying = true;
		try {
			for (Slot to : SLOTS) {
				if (to == from || !to.syncEnabled || !to.isRunning()) {
					continue;
				}
				if (e instanceof KeyEvent && syncKeys) {
					KeyEvent k = (KeyEvent) e;
					if (k.getID() == KeyEvent.KEY_PRESSED || k.getID() == KeyEvent.KEY_RELEASED
							|| k.getID() == KeyEvent.KEY_TYPED) {
						to.fireKey(k.getID(), k.getKeyCode(), k.getKeyChar());
					}
				} else if (e instanceof MouseEvent && syncMouse) {
					MouseEvent m = (MouseEvent) e;
					java.awt.Point p = SwingUtilities.convertPoint(source, m.getPoint(), from.devicePanel);
					java.awt.Point q = new java.awt.Point();
					Component c = mouseTarget(to, p, q);
					if (m instanceof java.awt.event.MouseWheelEvent) {
						java.awt.event.MouseWheelEvent w = (java.awt.event.MouseWheelEvent) m;
						c.dispatchEvent(new java.awt.event.MouseWheelEvent(c, w.getID(), w.getWhen(), w.getModifiers(), q.x, q.y,
								w.getClickCount(), false, w.getScrollType(), w.getScrollAmount(), w.getWheelRotation()));
					} else {
						c.dispatchEvent(new MouseEvent(c, m.getID(), m.getWhen(), m.getModifiers(), q.x, q.y,
								m.getClickCount(), false, m.getButton()));
					}
				}
			}
		} catch (Throwable t) {
			Logger.debug("sync", t.toString());
			if (Boolean.getBoolean("che779.dbg")) {
				t.printStackTrace();
			}
		} finally {
			replaying = false;
		}
	}

	// ------------------------------------------------------------------ bo nho / CPU
	private void startMemoryTimer() {
		new javax.swing.Timer(2000, new ActionListener() {
			private long lastClean;

			public void actionPerformed(ActionEvent e) {
				refreshExtra();
				if (heapThreshold > 0) {
					Runtime rt = Runtime.getRuntime();
					long used = rt.totalMemory() - rt.freeMemory();
					long now = System.currentTimeMillis();
					// nghi toi thieu 30 giay giua hai lan don de khong don don dap khi heap sat nguong
					if (used * 100L / rt.maxMemory() >= heapThreshold && now - lastClean >= 30000L) {
						lastClean = now;
						try {
							com.che779.emu.CleanRam.run();
						} catch (Throwable t) {
						}
					}
				}
			}
		}).start();
	}

	private void refreshExtra() {
		Runtime rt = Runtime.getRuntime();
		long used = (rt.totalMemory() - rt.freeMemory()) >> 20;
		long max = rt.maxMemory() >> 20;
		double cpu = 0;
		try {
			java.lang.management.OperatingSystemMXBean os = ManagementFactory.getOperatingSystemMXBean();
			if (os instanceof com.sun.management.OperatingSystemMXBean) {
				cpu = ((com.sun.management.OperatingSystemMXBean) os).getProcessCpuLoad() * 100;
			}
		} catch (Throwable t) {
		}
		int running = 0;
		for (Slot s : SLOTS) {
			if (s.isRunning()) {
				running++;
			}
		}
		int nsync = 0;
		for (Slot s : SLOTS) {
			if (s.syncEnabled) {
				nsync++;
			}
		}
		Che779.extraStatus = "Sync: phím " + (syncKeys ? "BẬT" : "TẮT") + ", chuột " + (syncMouse ? "BẬT" : "TẮT") + " (" + nsync
				+ " tab), tab: " + running + "/" + SLOTS.size() + ", CPU " + (cpu < 0 ? 0 : (int) cpu) + "%, HEAP "
				+ used + "/" + max + "MB";
		Main.refreshStatusBar();
	}

	// ------------------------------------------------------------------ menu
	static JCheckBoxMenuItem keyMenu, mouseMenu;
	static javax.swing.JToggleButton keyBtn, mouseBtn;

	static void styleSync(javax.swing.JToggleButton b, String name, boolean on) {
		b.setText(name + (on ? ": BẬT" : ": TẮT"));
		b.setSelected(on);
		b.setOpaque(true);
		b.setContentAreaFilled(false);
		b.setBackground(on ? new Color(0x1F9D55) : new Color(0x4A4F5E));
		b.setForeground(Color.WHITE);
		b.setFont(b.getFont().deriveFont(Font.BOLD, 11f));
		b.setBorder(BorderFactory.createLineBorder(on ? new Color(0x16743F) : BORDER));
		b.setToolTipText(name + " giữa các tab đã tích Sync: " + (on ? "đang BẬT (bấm để tắt)" : "đang TẮT (bấm để bật)"));
	}

	static void syncButtonsRefresh() {
		if (keyMenu != null) {
			keyMenu.setSelected(syncKeys);
			mouseMenu.setSelected(syncMouse);
		}
		if (keyBtn != null) {
			styleSync(keyBtn, "Phím", syncKeys);
			styleSync(mouseBtn, "Chuột", syncMouse);
		}
		for (SlotView sv : VIEWS.values()) {
			sv.refresh();
		}
		if (me != null) {
			me.refreshExtra();
		}
	}

	static void setAllSync(boolean on) {
		for (Slot s : SLOTS) {
			s.syncEnabled = on;
		}
		for (SlotView v : VIEWS.values()) {
			v.refresh();
		}
	}

	private void buildMenus() {
		menuFile.removeAll();
		menuFile.setText("File");
		JMenuItem add = new JMenuItem("Thêm Game (tab mới)");
		add.setAccelerator(javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_T, ActionEvent.CTRL_MASK));
		add.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Slot s = addSlot();
				chooseAndOpen(s);
			}
		});
		menuFile.add(add);
		JMenuItem addEmpty = new JMenuItem("Thêm tab trống");
		addEmpty.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				addSlot();
			}
		});
		menuFile.add(addEmpty);
		JMenuItem open = new JMenuItem("Mở game vào tab đang chọn...");
		open.setAccelerator(javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_O, ActionEvent.CTRL_MASK));
		open.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Slot s = current();
				if (s != null) {
					chooseAndOpen(s);
				}
			}
		});
		menuFile.add(open);
		JMenuItem close = new JMenuItem("Đóng game của tab");
		close.setAccelerator(javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_W, ActionEvent.CTRL_MASK));
		close.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Slot s = current();
				if (s != null) {
					closeIfUnlocked(s);
				}
			}
		});
		menuFile.add(close);
		JMenuItem del = new JMenuItem("Xóa tab");
		del.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				removeSelected();
			}
		});
		menuFile.add(del);
		JMenuItem closeAll = new JMenuItem("Đóng tất cả game");
		closeAll.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				for (Slot s : SLOTS) {
					closeIfUnlocked(s);
				}
			}
		});
		menuFile.add(closeAll);
		JMenuItem logItem = new JMenuItem("Xem log tab đang chọn...");
		logItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				Slot s = current();
				if (s != null) {
					showLog(s);
				}
			}
		});
		menuFile.add(logItem);
		JMenuItem list = new JMenuItem("Danh sách tab...");
		list.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				StringBuilder sb = new StringBuilder();
				for (Slot s : SLOTS) {
					sb.append("Tab ").append(num(s)).append(": ").append(s.name).append("  [").append(s.state).append("]  ")
							.append(s.getWidthPx()).append("x").append(s.getHeightPx()).append('\n');
				}
				JOptionPane.showMessageDialog(V2Main.this, sb.length() == 0 ? "Chưa có tab." : sb.toString(),
						"Danh sách tab", JOptionPane.INFORMATION_MESSAGE);
			}
		});
		menuFile.add(list);
		menuFile.addSeparator();
		addDataItems();
		menuFile.addSeparator();
		JMenuItem exit = new JMenuItem("Thoát");
		exit.setAccelerator(javax.swing.KeyStroke.getKeyStroke(KeyEvent.VK_Q, ActionEvent.CTRL_MASK));
		exit.addActionListener(menuExitListener);
		menuFile.add(exit);

		// ---- gop "Options" vao menu Che779 (V2 khong dung menu cua ban thuong)
		javax.swing.JMenuBar bar = getJMenuBar();
		bar.remove(menuOptions);
		final JCheckBoxMenuItem tabMode = new JCheckBoxMenuItem("Dạng Tab", !gridMode);
		final JCheckBoxMenuItem gridItem = new JCheckBoxMenuItem("Dạng Lưới (xem tất cả)", gridMode);
		tabMode.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gridMode = false;
				tabMode.setSelected(true);
				gridItem.setSelected(false);
				rebuild();
				saveTabs();
			}
		});
		gridItem.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gridMode = true;
				tabMode.setSelected(false);
				gridItem.setSelected(true);
				rebuild();
				saveTabs();
			}
		});
		JMenu size = new JMenu("Kích thước màn hình tab");
		int[][] presets = { { 176, 208 }, { 176, 220 }, { 240, 320 }, { 320, 240 }, { 360, 640 } };
		for (final int[] p : presets) {
			JMenuItem it = new JMenuItem(p[0] + " x " + p[1]);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					defW = p[0];
					defH = p[1];
					for (Slot s : SLOTS) {
						s.resize(p[0], p[1]);
					}
					saveTabs();
				}
			});
			size.add(it);
		}
		JMenuItem custom = new JMenuItem("Tùy chỉnh...");
		custom.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				resizeDialog();
			}
		});
		size.add(custom);

		JMenu m = menuChe779;
		m.setText("Options");
		for (int i = m.getItemCount() - 1; i >= 0; i--) {
			JMenuItem it = m.getItem(i);
			if (it != null && it.getText() != null
					&& (it.getText().startsWith("Clean RAM") || it.getText().startsWith("Quản lý Proxy"))) {
				m.remove(i);
			}
		}
		for (int i = m.getItemCount() - 1; i >= 0; i--) {
			JMenuItem it = m.getItem(i);
			if (it != null && it.getText() != null
					&& (it.getText().startsWith("Kích hoạt thay IP") || it.getText().startsWith("Thay Ip"))) {
				m.remove(i);
			}
		}
		JMenuItem pmgr = new JMenuItem("Proxy Management...");
		pmgr.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				showProxyManager();
			}
		});
		m.add(pmgr);
		m.add(menuMIDletNetworkConnection);
		m.add(menuLogConsole);
		bar.remove(m);

		// Dong bo + proxy + bo nho (menu moi)
		JMenu sync = new JMenu("Đồng bộ");
		final JCheckBoxMenuItem keyOn = new JCheckBoxMenuItem("Đồng bộ phím (đang BẬT khi có dấu ✓)", syncKeys);
		keyOn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				syncKeys = keyOn.isSelected();
				syncButtonsRefresh();
			}
		});
		final JCheckBoxMenuItem mouseOn = new JCheckBoxMenuItem("Đồng bộ chuột (đang BẬT khi có dấu ✓)", syncMouse);
		mouseOn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				syncMouse = mouseOn.isSelected();
				syncButtonsRefresh();
			}
		});
		keyMenu = keyOn;
		mouseMenu = mouseOn;
		sync.add(keyOn);
		sync.add(mouseOn);
		sync.addSeparator();
		JMenuItem allOn = new JMenuItem("Tích Sync tất cả tab");
		allOn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setAllSync(true);
			}
		});
		sync.add(allOn);
		JMenuItem allOff = new JMenuItem("Bỏ Sync tất cả tab");
		allOff.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				setAllSync(false);
			}
		});
		sync.add(allOff);
		JMenuItem sel = new JMenuItem("Chọn tab tham gia đồng bộ...");
		sel.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				JPanel p = new JPanel(new GridLayout(0, 1));
				List<JCheckBox> boxes = new ArrayList<JCheckBox>();
				for (Slot s : SLOTS) {
					JCheckBox b = new JCheckBox("Tab " + num(s) + ": " + s.name, s.syncEnabled);
					boxes.add(b);
					p.add(b);
				}
				if (JOptionPane.showConfirmDialog(V2Main.this, p, "Đồng bộ theo tab", JOptionPane.OK_CANCEL_OPTION) == JOptionPane.OK_OPTION) {
					for (int i = 0; i < boxes.size(); i++) {
						SLOTS.get(i).syncEnabled = boxes.get(i).isSelected();
					}
					for (SlotView v : VIEWS.values()) {
						v.refresh();
					}
				}
			}
		});
		sync.add(sel);
		bar.add(buildViewMenu(tabMode, gridItem, size), 1);
		bar.add(sync, 2);

		JMenu proxy = new JMenu("Proxy tab");
		JMenuItem pm = new JMenuItem("Proxy Management...");
		pm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				showProxyManager();
			}
		});
		proxy.add(pm);
		JMenuItem rr = new JMenuItem("Chia proxy lần lượt cho các tab");
		rr.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				List<ProxyManager.Proxy> pl = new ArrayList<ProxyManager.Proxy>(ProxyManager.all());
				if (pl.isEmpty()) {
					JOptionPane.showMessageDialog(V2Main.this,
							"Chưa có proxy. Vào Che779 > Quản lý Proxy để thêm/nhập danh sách.");
					return;
				}
				int i = 0;
				for (Slot s : SLOTS) {
					ProxyManager.setSlotProxy(s.id, pl.get(i++ % pl.size()));
				}
				Main.statusMessage("Đã chia " + pl.size() + " proxy cho " + SLOTS.size() + " tab (áp dụng cho kết nối mới)");
			}
		});
		proxy.add(rr);
		JMenuItem clr = new JMenuItem("Bỏ proxy riêng của các tab (dùng chung)");
		clr.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				for (Slot s : SLOTS) {
					ProxyManager.clearSlotProxy(s.id);
				}
			}
		});
		proxy.add(clr);
		bar.add(proxy, 3);

		JMenu mem = new JMenu("Bộ nhớ");
		JMenuItem gc = new JMenuItem("Dọn RAM ngay");
		gc.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				com.che779.emu.CleanRam.run();
				refreshExtra();
			}
		});
		mem.add(gc);
		JMenu auto = new JMenu("Tự dọn khi HEAP vượt ngưỡng");
		int[] th = { 0, 60, 70, 80, 90 };
		final List<JCheckBoxMenuItem> its = new ArrayList<JCheckBoxMenuItem>();
		for (final int t : th) {
			final JCheckBoxMenuItem it = new JCheckBoxMenuItem(t == 0 ? "Tắt" : t + "%", t == heapThreshold);
			its.add(it);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					heapThreshold = t;
					for (JCheckBoxMenuItem x : its) {
						x.setSelected(x == it);
					}
				}
			});
			auto.add(it);
		}
		mem.add(auto);
		bar.add(mem, 4);
		bar.add(m, 5);
		addHelpTools();

		// thanh cong cu ben phai (giong V2 goc)
		bar.add(Box.createHorizontalGlue());
		JButton bx = flat("✕", new Color(0xD92D20));
		bx.setToolTipText("Đóng tất cả game");
		bx.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				closeAllGames();
			}
		});
		JButton bl = flat("☰", Color.DARK_GRAY);
		bl.setToolTipText("Chuyển Lưới / Tab");
		bl.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				gridMode = !gridMode;
				rebuild();
				saveTabs();
			}
		});
		JButton bp = flat("+", Color.DARK_GRAY);
		bp.setToolTipText("Thêm tab (Ctrl+T: thêm và chọn game)");
		bp.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				addSlot();
			}
		});
		JButton bm = flat("-", Color.DARK_GRAY);
		bm.setToolTipText("Xóa tab đang chọn");
		bm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				removeSelected();
			}
		});
		keyBtn = new javax.swing.JToggleButton("Phím");
		mouseBtn = new javax.swing.JToggleButton("Chuột");
		for (javax.swing.JToggleButton tb : new javax.swing.JToggleButton[] { keyBtn, mouseBtn }) {
			tb.setFocusable(false);
			tb.setMargin(new Insets(0, 4, 0, 4));
			tb.setPreferredSize(new Dimension(92, 24));
			tb.setMaximumSize(new Dimension(92, 24));
		}
		styleSync(keyBtn, "Phím", syncKeys);
		styleSync(mouseBtn, "Chuột", syncMouse);
		keyBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				syncKeys = keyBtn.isSelected();
				syncButtonsRefresh();
			}
		});
		mouseBtn.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				syncMouse = mouseBtn.isSelected();
				syncButtonsRefresh();
			}
		});
		bar.add(keyBtn);
		bar.add(Box.createHorizontalStrut(2));
		bar.add(mouseBtn);
		bar.add(Box.createHorizontalStrut(10));
		bar.add(bx);
		bar.add(Box.createHorizontalStrut(4));
		bar.add(bl);
		bar.add(Box.createHorizontalStrut(4));
		bar.add(bp);
		bar.add(Box.createHorizontalStrut(4));
		bar.add(bm);
		bar.add(Box.createHorizontalStrut(4));

		// nut Resize o thanh trang thai: doi kich thuoc man hinh moi tab
		for (ActionListener l : resizeButton.getActionListeners()) {
			resizeButton.removeActionListener(l);
		}
		resizeButton.setVisible(true);
		resizeButton.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				resizeDialog();
			}
		});
	}

	// ------------------------------------------------------------------ log theo tab
	private static final Map<Integer, java.util.LinkedList<String>> LOGS = new HashMap<Integer, java.util.LinkedList<String>>();
	private static java.io.Writer logFile;

	static synchronized void addLog(Integer sid, String line) {
		int key = sid == null ? 0 : sid.intValue();
		java.util.LinkedList<String> l = LOGS.get(key);
		if (l == null) {
			l = new java.util.LinkedList<String>();
			LOGS.put(key, l);
		}
		l.add(line);
		while (l.size() > 300) {
			l.removeFirst();
		}
		try {
			if (logFile != null) {
				logFile.write("[tab#" + key + "] " + line + "\n");
				logFile.flush();
			}
		} catch (Throwable t) {
		}
	}

	static void initLogging() {
		try {
			File d = Che779.dataDir();
			if (d != null) {
				d.mkdirs();
				logFile = new OutputStreamWriter(new java.io.FileOutputStream(new File(d, "Che779V2.log")), "UTF-8");
			}
		} catch (Throwable t) {
		}
		Logger.addAppender(new org.microemu.log.LoggerAppender() {
			public void append(org.microemu.log.LoggingEvent e) {
				StringBuilder sb = new StringBuilder();
				sb.append(e.getLevel() >= org.microemu.log.LoggingEvent.ERROR ? "ERROR " : e.getLevel() == org.microemu.log.LoggingEvent.WARN ? "WARN " : "")
						.append(e.getMessage());
				Throwable t = e.getThrowable();
				if (t != null) {
					sb.append("\n    ").append(t);
					StackTraceElement[] st = t.getStackTrace();
					for (int i = 0; i < Math.min(st.length, 10); i++) {
						sb.append("\n        at ").append(st[i]);
					}
				}
				addLog(org.microemu.MIDletBridge.getSlotId(), sb.toString());
			}
		});
		final java.io.PrintStream oerr = System.err;
		System.setErr(new java.io.PrintStream(new java.io.OutputStream() {
			private final java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();

			public void write(int b) {
				oerr.write(b);
				if (b == '\n') {
					flushLine();
				} else {
					buf.write(b);
				}
			}

			private void flushLine() {
				try {
					String s = buf.toString("UTF-8").trim();
					buf.reset();
					if (s.length() > 0) {
						addLog(org.microemu.MIDletBridge.getSlotId(), "stderr: " + s);
					}
				} catch (Throwable t) {
				}
			}
		}, true));
	}

	static String logText(Slot s) {
		StringBuilder sb = new StringBuilder();
		synchronized (V2Main.class) {
			java.util.LinkedList<String> l = LOGS.get(s.id);
			if (l != null) {
				for (String x : l) {
					sb.append(x).append('\n');
				}
			}
		}
		if (sb.length() == 0) {
			sb.append("(chưa có log cho tab này)\n");
		}
		File d = Che779.dataDir();
		sb.append("\nFile log đầy đủ: ").append(d == null ? "?" : new File(d, "Che779V2.log").getPath());
		return sb.toString();
	}

	static void showLog(Slot s) {
		javax.swing.JTextArea ta = new javax.swing.JTextArea(logText(s), 22, 80);
		ta.setEditable(false);
		ta.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
		ta.setCaretPosition(ta.getText().length());
		JOptionPane.showMessageDialog(me, new JScrollPane(ta), "Log Tab " + num(s) + " (" + s.name + ")", JOptionPane.PLAIN_MESSAGE);
	}

	// ------------------------------------------------------------------ keo tha file
	static final class DropHandler extends javax.swing.TransferHandler {
		private final Slot target;

		DropHandler(Slot target) {
			this.target = target;
		}

		public boolean canImport(TransferSupport s) {
			return s.isDataFlavorSupported(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
		}

		public boolean importData(TransferSupport s) {
			if (!canImport(s)) {
				return false;
			}
			try {
				List files = (List) s.getTransferable().getTransferData(java.awt.datatransfer.DataFlavor.javaFileListFlavor);
				List<String> paths = new ArrayList<String>();
				for (Object o : files) {
					File f = (File) o;
					String n = f.getName().toLowerCase();
					if (n.endsWith(".jar") || n.endsWith(".jad")) {
						paths.add(f.getAbsolutePath());
					}
				}
				if (paths.isEmpty()) {
					return false;
				}
				dropFiles(target, paths);
				return true;
			} catch (Exception e) {
				Logger.error("Kéo thả file", e);
				return false;
			}
		}
	}

	/** Tha vao o: game dau vao o do; cac game con lai vao cac o trong ke tiep, het o trong thi them tab. */
	static void dropFiles(Slot target, List<String> paths) {
		int i = 0;
		if (target != null) {
			target.open(paths.get(i++));
		}
		while (i < paths.size()) {
			Slot s = null;
			for (Slot c : SLOTS) {
				if (c != target && c.state == Slot.State.EMPTY && c.jarPath == null) {
					s = c;
					break;
				}
			}
			if (s == null) {
				s = addSlot();
			}
			s.open(paths.get(i++));
		}
	}

	static void installDrop(Component c, Slot target) {
		if (c instanceof javax.swing.JComponent) {
			((javax.swing.JComponent) c).setTransferHandler(new DropHandler(target));
		}
	}

	// ------------------------------------------------------------------ view cua tab
	static JButton flat(String text, Color fg) {
		JButton b = new JButton(text);
		b.setFocusable(false);
		b.setMargin(new Insets(0, 0, 0, 0));
		b.setPreferredSize(new Dimension(34, 24));
		b.setForeground(fg);
		b.setFont(b.getFont().deriveFont(Font.BOLD, 13f));
		return b;
	}

	static final class SlotView extends JPanel {
		final Slot slot;
		private final JLabel title = new JLabel();
		private final JPanel head = new JPanel(new BorderLayout(4, 0));
		private final JCheckBox syncB = new JCheckBox("Sync", true);
		private final JButton proxyB = new JButton("P");
		private final JButton closeB = new JButton("×");
		private final java.awt.CardLayout cards = new java.awt.CardLayout();
		private final JPanel body = new JPanel(cards);
		private final JLabel bigIcon = new JLabel("+", SwingConstants.CENTER);
		private final JLabel bigTitle = new JLabel("Thêm Game", SwingConstants.CENTER);
		private final JLabel bigSub = new JLabel("", SwingConstants.CENTER);
		private final JButton actionB = new JButton("Khởi động lại game");
		private final JButton logB = new JButton("Xem log");
		private final JPanel card = new JPanel(new java.awt.GridBagLayout());
		private final ScaleHolder holder;

		SlotView(final Slot s) {
			super(new BorderLayout());
			this.slot = s;
			setBackground(TILE);
			// ---- header
			head.setBackground(TILE);
			head.setBorder(BorderFactory.createEmptyBorder(4, 6, 4, 6));
			title.setForeground(FG);
			title.setFont(title.getFont().deriveFont(Font.BOLD, 12f));
			head.add(title, BorderLayout.CENTER);
			JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
			right.setOpaque(false);
			syncB.setOpaque(false);
			syncB.setForeground(FG);
			syncB.setFocusable(false);
			syncB.setFont(syncB.getFont().deriveFont(Font.BOLD, 11f));
			closeB.setFocusable(false);
			closeB.setMargin(new Insets(0, 0, 0, 0));
			closeB.setPreferredSize(new Dimension(22, 22));
			closeB.setToolTipText("Đóng game của tab");
			proxyB.setFocusable(false);
			proxyB.setMargin(new Insets(0, 0, 0, 0));
			proxyB.setPreferredSize(new Dimension(22, 22));
			proxyB.setFont(proxyB.getFont().deriveFont(Font.BOLD, 11f));
			proxyB.setToolTipText("Proxy cho tab này");
			right.add(syncB);
			right.add(proxyB);
			right.add(closeB);
			head.add(right, BorderLayout.EAST);
			add(head, BorderLayout.NORTH);

			// ---- the trang thai (+ Them Game ...)
			card.setBackground(CARD);
			JPanel col = new JPanel();
			col.setOpaque(false);
			col.setLayout(new javax.swing.BoxLayout(col, javax.swing.BoxLayout.Y_AXIS));
			bigIcon.setFont(bigIcon.getFont().deriveFont(Font.BOLD, 44f));
			bigIcon.setForeground(ACCENT);
			bigTitle.setForeground(FG);
			bigTitle.setFont(bigTitle.getFont().deriveFont(Font.BOLD, 14f));
			bigSub.setForeground(DIM);
			bigIcon.setAlignmentX(0.5f);
			bigTitle.setAlignmentX(0.5f);
			bigSub.setAlignmentX(0.5f);
			actionB.setAlignmentX(0.5f);
			actionB.setFocusable(false);
			logB.setAlignmentX(0.5f);
			logB.setFocusable(false);
			logB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					showLog(s);
				}
			});
			col.add(bigIcon);
			col.add(bigTitle);
			col.add(bigSub);
			col.add(Box.createVerticalStrut(8));
			col.add(actionB);
			col.add(Box.createVerticalStrut(4));
			col.add(logB);
			card.add(col);
			holder = new ScaleHolder(s);
			body.setBackground(TILE);
			body.setBorder(BorderFactory.createEmptyBorder(0, 6, 6, 6));
			body.add(card, "card");
			body.add(holder, "game");
			add(body, BorderLayout.CENTER);

			// ---- su kien
			MouseAdapter pick = new MouseAdapter() {
				public void mousePressed(MouseEvent e) {
					if (e.isPopupTrigger()) {
						showMetaMenu(s, e.getComponent(), e.getX(), e.getY());
					}
					select(s);
					if (s.state == Slot.State.RUNNING) {
						s.devicePanel.requestFocusInWindow();
					}
				}
			};
			addMouseListener(pick);
			card.addMouseListener(pick);
			head.addMouseListener(pick);
			holder.addMouseListener(pick);
			MouseAdapter popup = new MouseAdapter() {
				public void mouseReleased(MouseEvent e) {
					if (e.isPopupTrigger()) {
						showMetaMenu(s, e.getComponent(), e.getX(), e.getY());
					}
				}
			};
			head.addMouseListener(popup);
			title.addMouseListener(popup);
			card.addMouseListener(popup);
			title.addMouseListener(pick);
			card.addMouseListener(new MouseAdapter() {
				public void mouseClicked(MouseEvent e) {
					if (e.getButton() == MouseEvent.BUTTON1 && s.state == Slot.State.EMPTY) {
						chooseAndOpen(s);
					}
				}
			});
			card.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
			actionB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (s.jarPath != null) {
						s.open(s.jarPath);
					}
				}
			});
			closeB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					closeIfUnlocked(s);
				}
			});
			syncB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					s.syncEnabled = syncB.isSelected();
				}
			});
			proxyB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					showProxyMenu(s, proxyB);
				}
			});
			s.syncEnabled = false;
			syncB.setSelected(false);
			for (Component dc : new Component[] { this, card, head, body, holder, s.devicePanel }) {
				installDrop(dc, s);
			}
			paintBorder();
			refresh();
		}

		void paintBorder() {
			boolean sel = selected == slot;
			setBorder(BorderFactory.createLineBorder(sel ? ACCENT : BORDER, sel ? 2 : 1));
			title.setOpaque(sel);
			title.setBackground(HEAD);
		}

		public Dimension getPreferredSize() {
			return new Dimension(Math.max(176, slot.getWidthPx()) + 34, Math.max(150, slot.getHeightPx()) + 60);
		}

		/** Kich thuoc toi thieu de hien du man hinh game that. */
		Dimension needed() {
			return new Dimension(slot.getWidthPx() + 22, slot.getHeightPx() + 50);
		}

		public Dimension getMinimumSize() {
			return new Dimension(80, 100);
		}

		void focusGame() {
			slot.devicePanel.requestFocusInWindow();
		}

		void refresh() {
			String st;
			switch (slot.state) {
			case LOADING:
				st = "Đang nạp";
				break;
			case RUNNING:
				st = slot.name;
				break;
			case ENDED:
				st = "Đã thoát";
				break;
			case ERROR:
				st = "Lỗi";
				break;
			default:
				st = "Trống";
			}
			String shown = st != null && st.length() > 22 ? st.substring(0, 21) + "…" : st;
			String[] mt = meta(slot.id);
			String note = mt[0].length() > 18 ? mt[0].substring(0, 17) + "…" : mt[0];
			title.setText((isLocked(slot) ? "🔒 " : "") + "Tab " + num(slot) + ": [" + shown + "]"
					+ (note.length() > 0 ? "  · " + note : ""));
			title.setToolTipText(mt[0].length() > 0 ? mt[0] : null);
			int ci = Integer.parseInt(mt[1]);
			head.setBorder(BorderFactory.createCompoundBorder(
					ci > 0 ? BorderFactory.createMatteBorder(0, 4, 0, 0, new Color(TAB_COLORS[ci]))
							: BorderFactory.createEmptyBorder(0, 0, 0, 0),
					BorderFactory.createEmptyBorder(4, 6, 4, 6)));
			closeB.setEnabled(!isLocked(slot));
			actionB.setVisible(false);
			logB.setVisible(slot.state == Slot.State.ENDED || slot.state == Slot.State.ERROR);
			switch (slot.state) {
			case RUNNING:
				cards.show(body, "game");
				break;
			case LOADING:
				bigIcon.setText("…");
				bigTitle.setText("Đang nạp game...");
				bigSub.setText(slot.name);
				cards.show(body, "card");
				break;
			case ENDED:
				bigIcon.setText("↻");
				bigTitle.setText("Game đã thoát");
				bigSub.setText(slot.name);
				actionB.setVisible(slot.jarPath != null);
				cards.show(body, "card");
				break;
			case ERROR:
				bigIcon.setText("!");
				bigTitle.setText("Tab gặp sự cố");
				String er = String.valueOf(slot.error);
				bigSub.setText("<html><div style='width:140px;text-align:center'>" + escape(er.length() > 90 ? er.substring(0, 90) : er) + "</div></html>");
				actionB.setVisible(slot.jarPath != null);
				cards.show(body, "card");
				break;
			default:
				bigIcon.setText("+");
				bigTitle.setText("Thêm Game");
				bigSub.setText("Tab " + num(slot));
				cards.show(body, "card");
			}
			bigIcon.setForeground(slot.state == Slot.State.ERROR ? new Color(0xE5484D) : ACCENT);
			closeB.setVisible(slot.state != Slot.State.EMPTY);
			syncB.setSelected(slot.syncEnabled);
			boolean eff = slot.syncEnabled && (syncKeys || syncMouse);
			syncB.setForeground(eff ? new Color(0x3DDC84) : (slot.syncEnabled ? new Color(0xE0A030) : FG));
			syncB.setToolTipText(!slot.syncEnabled ? "Tab này KHÔNG tham gia đồng bộ"
					: (eff ? "Tab này đang đồng bộ" : "Đã tích nhưng Phím và Chuột đều đang TẮT (xem nút góc phải)"));
			boolean px = ProxyManager.hasSlotSetting(slot.id) && ProxyManager.slotProxyOf(slot.id) != null;
			proxyB.setBackground(px ? ACCENT : null);
			proxyB.setForeground(px ? Color.WHITE : null);
			revalidate();
			repaint();
		}

		private static String escape(String s) {
			return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;");
		}
	}


	/** Ẩn thanh tab ngang của JTabbedPane khi dùng bố cục Mới (danh sách tab bên trái thay thế). */
	static void applyTabStrip() {
		if (layout == 1) {
			tabs.setUI(new javax.swing.plaf.basic.BasicTabbedPaneUI() {
				protected int calculateTabAreaHeight(int tabPlacement, int horizRunCount, int maxTabHeight) {
					return 0;
				}

				protected void paintTabArea(java.awt.Graphics g, int tabPlacement, int selectedIndex) {
				}

				protected void paintContentBorder(java.awt.Graphics g, int tabPlacement, int selectedIndex) {
				}

				protected Insets getContentBorderInsets(int tabPlacement) {
					return new Insets(0, 0, 0, 0);
				}

				protected Insets getTabAreaInsets(int tabPlacement) {
					return new Insets(0, 0, 0, 0);
				}
			});
		} else {
			tabs.updateUI();
		}
		tabs.setBackground(BG);
		tabs.setForeground(FG);
	}

	static void refreshSide() {
		if (side != null) {
			side.refresh();
		}
	}

	/** Bố cục Mới: danh sách tab (trái), thanh thông tin giữa, bảng Thông tin tab (phải). */
	static final class SidePanels {
		final JPanel left = new JPanel(new BorderLayout());
		final JPanel right = new JPanel();
		private final JPanel center = new JPanel(new BorderLayout());
		private final JLabel head = new JLabel();
		private final JLabel chips = new JLabel();
		private final DefaultListModel model = new DefaultListModel();
		private final JList list = new JList(model);
		private final JLabel rName = new JLabel("-");
		private final javax.swing.JTextField rNote = new javax.swing.JTextField();
		private final JComboBox rColor = new JComboBox(TAB_COLOR_NAMES);
		private final JLabel rProxy = new JLabel("-");
		private final JCheckBox rLock = new JCheckBox("Khóa tab (chặn đóng/xóa nhầm)");
		private final JCheckBox rSync = new JCheckBox("Tham gia đồng bộ");
		private final JButton rProxyB = new JButton("Proxy...");
		private final JButton rLog = new JButton("Xem log tab");
		private final JButton rRestart = new JButton("Khởi động lại game");
		private Slot shown;
		private boolean updating;

		SidePanels() {
			// ---- trái
			left.setBackground(BG);
			left.setPreferredSize(new Dimension(236, 100));
			left.setBorder(BorderFactory.createMatteBorder(0, 0, 0, 1, BORDER));
			JLabel t = new JLabel("  Danh sách tab");
			t.setForeground(FG);
			t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
			t.setBorder(BorderFactory.createEmptyBorder(8, 4, 8, 4));
			left.add(t, BorderLayout.NORTH);
			list.setBackground(BG);
			list.setFixedCellHeight(62);
			list.setCellRenderer(new javax.swing.ListCellRenderer() {
				public Component getListCellRendererComponent(JList l, Object v, int i, boolean sel, boolean foc) {
					return new TabRow((Slot) v, sel);
				}
			});
			list.addListSelectionListener(new javax.swing.event.ListSelectionListener() {
				public void valueChanged(javax.swing.event.ListSelectionEvent e) {
					if (e.getValueIsAdjusting() || updating) {
						return;
					}
					Slot s = (Slot) list.getSelectedValue();
					SlotView v = s == null ? null : VIEWS.get(s);
					if (v != null && !gridMode) {
						syncing = true;
						try {
							tabs.setSelectedComponent(v);
						} finally {
							syncing = false;
						}
						select(s);
						v.focusGame();
					}
				}
			});
			list.addMouseListener(new MouseAdapter() {
				public void mousePressed(MouseEvent e) {
					int i = list.locationToIndex(e.getPoint());
					if (i >= 0 && e.isPopupTrigger()) {
						list.setSelectedIndex(i);
						showMetaMenu((Slot) model.get(i), list, e.getX(), e.getY());
					}
				}

				public void mouseReleased(MouseEvent e) {
					mousePressed(e);
				}
			});
			JScrollPane sp = new JScrollPane(list);
			sp.setBorder(null);
			sp.getViewport().setBackground(BG);
			left.add(sp, BorderLayout.CENTER);
			JButton add = new JButton("+ Thêm tab trống");
			add.setFocusable(false);
			add.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					addSlot();
				}
			});
			JPanel south = new JPanel(new BorderLayout());
			south.setOpaque(false);
			south.setBorder(BorderFactory.createEmptyBorder(6, 8, 8, 8));
			south.add(add, BorderLayout.CENTER);
			left.add(south, BorderLayout.SOUTH);

			// ---- giữa (thanh thông tin trên game)
			center.setBackground(BG);
			JPanel top = new JPanel(new BorderLayout());
			top.setBackground(BG);
			top.setBorder(BorderFactory.createEmptyBorder(8, 10, 8, 10));
			head.setForeground(FG);
			head.setFont(head.getFont().deriveFont(Font.BOLD, 13f));
			chips.setForeground(DIM);
			top.add(head, BorderLayout.CENTER);
			top.add(chips, BorderLayout.EAST);
			center.add(top, BorderLayout.NORTH);

			// ---- phải
			right.setLayout(new javax.swing.BoxLayout(right, javax.swing.BoxLayout.Y_AXIS));
			right.setBackground(BG);
			right.setPreferredSize(new Dimension(272, 100));
			right.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER),
					BorderFactory.createEmptyBorder(8, 12, 8, 12)));
			JLabel rt = new JLabel("Thông tin tab");
			rt.setForeground(FG);
			rt.setFont(rt.getFont().deriveFont(Font.BOLD, 13f));
			addR(rt);
			addR(label("Game"));
			rName.setForeground(FG);
			addR(rName);
			addR(label("Ghi chú"));
			addR(rNote);
			addR(label("Màu"));
			addR(rColor);
			addR(label("Proxy"));
			rProxy.setForeground(FG);
			addR(rProxy);
			addR(rProxyB);
			right.add(Box.createVerticalStrut(8));
			for (JCheckBox c : new JCheckBox[] { rLock, rSync }) {
				c.setOpaque(false);
				c.setForeground(FG);
				c.setFocusable(false);
				addR(c);
			}
			right.add(Box.createVerticalStrut(8));
			addR(rLog);
			addR(rRestart);
			right.add(Box.createVerticalGlue());
			rNote.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					commitNote();
				}
			});
			rNote.addFocusListener(new java.awt.event.FocusAdapter() {
				public void focusLost(java.awt.event.FocusEvent e) {
					commitNote();
				}
			});
			rColor.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (!updating && shown != null) {
						setMeta(shown, 1, String.valueOf(rColor.getSelectedIndex()));
					}
				}
			});
			rLock.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (!updating && shown != null) {
						setMeta(shown, 2, rLock.isSelected() ? "1" : "0");
					}
				}
			});
			rSync.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (!updating && shown != null) {
						shown.syncEnabled = rSync.isSelected();
						VIEWS.get(shown).refresh();
					}
				}
			});
			rProxyB.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (shown != null) {
						showProxyMenu(shown, rProxyB);
					}
				}
			});
			rLog.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (shown != null) {
						showLog(shown);
					}
				}
			});
			rRestart.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					if (shown != null && shown.jarPath != null) {
						shown.open(shown.jarPath);
					}
				}
			});
			// màu theo giao diện hiện tại cho ô nhập/nút của bảng phải
			rNote.setBackground(CARD);
			rNote.setForeground(FG);
			rNote.setCaretColor(FG);
			rNote.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(BORDER),
					BorderFactory.createEmptyBorder(3, 6, 3, 6)));
			rColor.setBackground(CARD);
			rColor.setForeground(FG);
			for (JButton b : new JButton[] { rProxyB, rLog, rRestart }) {
				b.setBackground(CARD);
				b.setForeground(FG);
				b.setFocusable(false);
			}
			// thu gọn theo bề rộng cửa sổ: nhỏ thì ẩn bảng phải, rất nhỏ thì thu danh sách
			host.addComponentListener(new java.awt.event.ComponentAdapter() {
				public void componentResized(java.awt.event.ComponentEvent e) {
					int w = host.getWidth();
					right.setVisible(w >= 1000);
					left.setPreferredSize(new Dimension(w < 760 ? 168 : 236, 100));
					host.revalidate();
				}
			});
		}

		private JLabel label(String s) {
			JLabel l = new JLabel(s);
			l.setForeground(DIM);
			l.setFont(l.getFont().deriveFont(11f));
			l.setBorder(BorderFactory.createEmptyBorder(8, 0, 2, 0));
			return l;
		}

		private void addR(JComponent c) {
			c.setAlignmentX(0f);
			c.setMaximumSize(new Dimension(Integer.MAX_VALUE, c.getPreferredSize().height));
			right.add(c);
		}

		private void commitNote() {
			if (!updating && shown != null && !rNote.getText().equals(meta(shown.id)[0])) {
				setMeta(shown, 0, rNote.getText().replace('\n', ' ').replace('|', '/').trim());
			}
		}

		Component center(Component tabsPane) {
			center.add(tabsPane, BorderLayout.CENTER);
			return center;
		}

		void refresh() {
			updating = true;
			try {
				Slot cur = V2Main.current();
				model.clear();
				for (Slot s : SLOTS) {
					model.addElement(s);
				}
				if (cur != null) {
					list.setSelectedValue(cur, true);
				}
				shown = cur;
				if (cur == null) {
					return;
				}
				String[] mt = meta(cur.id);
				head.setText("Tab " + num(cur) + " · " + (cur.state == Slot.State.RUNNING ? cur.name : stateText(cur))
						+ (mt[0].length() > 0 ? " — " + mt[0] : ""));
				chips.setText("Phóng: " + new String[] { "Tự động", "Số nguyên", "Vừa khung" }[viewMode] + "  ·  Nội suy: "
						+ new String[] { "Tự động", "Gần nhất", "Mượt" }[interpMode]);
				rName.setText(cur.state == Slot.State.RUNNING ? cur.name : stateText(cur));
				if (!rNote.getText().equals(mt[0]) && !rNote.hasFocus()) {
					rNote.setText(mt[0]);
				}
				rColor.setSelectedIndex(Integer.parseInt(mt[1]));
				rLock.setSelected("1".equals(mt[2]));
				rSync.setSelected(cur.syncEnabled);
				rProxy.setText(proxyText(cur));
				rRestart.setEnabled(cur.jarPath != null);
				rRestart.setVisible(true);
			} finally {
				updating = false;
				left.repaint();
				right.repaint();
			}
		}
	}

	static String stateText(Slot s) {
		switch (s.state) {
		case LOADING:
			return "Đang nạp";
		case RUNNING:
			return "Chạy";
		case ENDED:
			return "Đã thoát";
		case ERROR:
			return "Lỗi";
		default:
			return "Trống";
		}
	}

	static String proxyText(Slot s) {
		if (!ProxyManager.hasSlotSetting(s.id)) {
			return "Dùng chung";
		}
		ProxyManager.Proxy p = ProxyManager.slotProxyOf(s.id);
		return p == null ? "Trực tiếp" : p.host + ":" + p.port;
	}

	/** Một dòng của danh sách tab: dải màu, chấm trạng thái, tên, chip trạng thái, proxy. */
	static final class TabRow extends JPanel {
		private final Slot s;
		private final boolean sel;

		TabRow(Slot s, boolean sel) {
			this.s = s;
			this.sel = sel;
			setOpaque(false);
		}

		protected void paintComponent(java.awt.Graphics g0) {
			java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
			g.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
			g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
					java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
			int w = getWidth() - 12, h = getHeight() - 8;
			g.translate(6, 4);
			g.setColor(sel ? HEAD : CARD);
			g.fillRoundRect(0, 0, w, h, 12, 12);
			g.setColor(sel ? ACCENT : BORDER);
			g.drawRoundRect(0, 0, w - 1, h - 1, 12, 12);
			String[] mt = meta(s.id);
			int ci = Integer.parseInt(mt[1]);
			if (ci > 0) {
				g.setColor(new Color(TAB_COLORS[ci]));
				g.fillRoundRect(0, 6, 4, h - 12, 4, 4);
			}
			Color dot = s.state == Slot.State.RUNNING ? new Color(0x30A46C)
					: s.state == Slot.State.ERROR ? new Color(0xE5484D)
							: s.state == Slot.State.LOADING ? new Color(0xE5C100) : DIM;
			g.setColor(dot);
			g.fillOval(12, 12, 8, 8);
			g.setColor(FG);
			g.setFont(getFont().deriveFont(Font.BOLD, 12f));
			String title = (isLocked(s) ? "🔒 " : "") + "Tab " + num(s) + (mt[0].length() > 0 ? " · " + mt[0] : "");
			g.drawString(clip(g, title, w - 40), 28, 20);
			String st = stateText(s);
			g.setFont(getFont().deriveFont(Font.BOLD, 10f));
			int cw = g.getFontMetrics().stringWidth(st) + 14;
			g.setColor(dot);
			g.drawRoundRect(12, 28, cw, 16, 16, 16);
			g.drawString(st, 19, 40);
			g.setColor(DIM);
			g.setFont(getFont().deriveFont(10f));
			g.drawString(clip(g, "Proxy: " + proxyText(s), w - cw - 34), 12 + cw + 8, 40);
			g.dispose();
		}

		private static String clip(java.awt.Graphics2D g, String t, int max) {
			java.awt.FontMetrics fm = g.getFontMetrics();
			if (fm.stringWidth(t) <= max) {
				return t;
			}
			while (t.length() > 1 && fm.stringWidth(t + "…") > max) {
				t = t.substring(0, t.length() - 1);
			}
			return t + "…";
		}
	}

	/**
	 * Luoi co gian theo khung nhin: chon so cot de moi o to nhat co the (o trong co the nho dan nhu ban goc);
	 * chi hien thanh cuon doc khi khong the nho hon nua (co game dang chay can kich thuoc that).
	 */
	static final class WrapGrid extends JPanel implements Scrollable {
		private static final int GAP = 6;

		WrapGrid() {
			super(null);
			setBackground(BG);
			setLayout(new LayoutManager() {
				public void addLayoutComponent(String n, Component c) {
				}

				public void removeLayoutComponent(Component c) {
				}

				public Dimension preferredLayoutSize(Container p) {
					int w = p.getParent() != null ? p.getParent().getWidth() : 800;
					int h = p.getParent() != null ? p.getParent().getHeight() : 600;
					double[] d = fit((WrapGrid) p, w, h);
					int rows = (int) d[3];
					return new Dimension(w, (int) (GAP + rows * (d[1] + GAP)));
				}

				public Dimension minimumLayoutSize(Container p) {
					return new Dimension(100, 100);
				}

				public void layoutContainer(Container p) {
					int vw = p.getWidth();
					int vh = p.getParent() instanceof javax.swing.JViewport ? p.getParent().getHeight() : p.getHeight();
					double[] d = fit((WrapGrid) p, vw, vh);
					int cols = (int) d[2];
					int cw = (int) d[0], ch = (int) d[1];
					int i = 0;
					for (Component c : p.getComponents()) {
						int r = i / cols, k = i % cols;
						c.setBounds(GAP + k * (cw + GAP), GAP + r * (ch + GAP), cw, ch);
						i++;
					}
				}
			});
		}

		/** {cellW, cellH, cols, rows} */
		static double[] fit(WrapGrid g, int W, int H) {
			int n = Math.max(1, g.getComponentCount());
			int natW = 1, natH = 1, minW = 90, minH = 110;
			for (Component c : g.getComponents()) {
				Dimension d = c.getPreferredSize();
				natW = Math.max(natW, d.width);
				natH = Math.max(natH, d.height);

			}
			double bestScore = -1;
			int bestCols = -1;
			for (int cols = 1; cols <= n; cols++) {
				int rows = (n + cols - 1) / cols;
				double cw = (W - GAP * (cols + 1)) / (double) cols;
				double ch = (H - GAP * (rows + 1)) / (double) rows;
				if (cw < minW || ch < minH) {
					continue;
				}
				double score = Math.min(cw / natW, ch / natH);
				if (score > bestScore) {
					bestScore = score;
					bestCols = cols;
				}
			}
			if (bestCols > 0) {
				int rows = (n + bestCols - 1) / bestCols;
				return new double[] { (W - GAP * (bestCols + 1)) / (double) bestCols,
						(H - GAP * (rows + 1)) / (double) rows, bestCols, rows };
			}
			// khong vua: giu kich thuoc toi thieu, nhieu cot nhat co the, cuon doc
			int cols = Math.max(1, Math.min(n, (W - GAP) / (minW + GAP)));
			int rows = (n + cols - 1) / cols;
			double cw = (W - GAP * (cols + 1)) / (double) cols;
			return new double[] { Math.max(cw, minW), minH, cols, rows };
		}

		public Dimension getPreferredScrollableViewportSize() {
			return getPreferredSize();
		}

		public int getScrollableUnitIncrement(Rectangle r, int o, int d) {
			return 24;
		}

		public int getScrollableBlockIncrement(Rectangle r, int o, int d) {
			return Math.max(24, r.height - 24);
		}

		public boolean getScrollableTracksViewportWidth() {
			return true;
		}

		public boolean getScrollableTracksViewportHeight() {
			if (!(getParent() instanceof javax.swing.JViewport)) {
				return false;
			}
			int W = getParent().getWidth(), H = getParent().getHeight();
			double[] d = fit(this, W, H);
			return GAP + d[3] * (d[1] + GAP) <= H + 1;
		}
	}

	// ------------------------------------------------------------------ proxy
	static void showProxyMenu(final Slot s, Component anchor) {
		JPopupMenu pm = new JPopupMenu();
		JLabel t = new JLabel("  Proxy cho Tab " + num(s));
		t.setForeground(ACCENT);
		t.setFont(t.getFont().deriveFont(Font.BOLD));
		pm.add(t);
		pm.addSeparator();
		ButtonGroup g = new ButtonGroup();
		boolean has = ProxyManager.hasSlotSetting(s.id);
		ProxyManager.Proxy cur = ProxyManager.slotProxyOf(s.id);
		JRadioButtonMenuItem direct = new JRadioButtonMenuItem("Trực tiếp (Không dùng Proxy)", has && cur == null);
		direct.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				ProxyManager.setSlotProxy(s.id, null);
				VIEWS.get(s).refresh();
			}
		});
		g.add(direct);
		pm.add(direct);
		JRadioButtonMenuItem shared = new JRadioButtonMenuItem("Dùng chung (theo cài đặt Che779)", !has);
		shared.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				ProxyManager.clearSlotProxy(s.id);
				VIEWS.get(s).refresh();
			}
		});
		g.add(shared);
		pm.add(shared);
		List<ProxyManager.Proxy> list = new ArrayList<ProxyManager.Proxy>(ProxyManager.all());
		if (!list.isEmpty()) {
			pm.addSeparator();
		}
		for (final ProxyManager.Proxy px : list) {
			JRadioButtonMenuItem it = new JRadioButtonMenuItem(px.label() + (px.status == null ? "" : "  (" + px.status + ")"), cur == px);
			it.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					ProxyManager.setSlotProxy(s.id, px);
					VIEWS.get(s).refresh();
				}
			});
			g.add(it);
			pm.add(it);
		}
		pm.addSeparator();
		JMenuItem mg = new JMenuItem("⚙ Quản lý danh sách Proxy...");
		mg.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				showProxyManager();
			}
		});
		pm.add(mg);
		pm.show(anchor, 0, anchor.getHeight());
	}

	static void showProxyManager() {
		new ProxyDialog(me).setVisible(true);
		for (SlotView v : VIEWS.values()) {
			v.refresh();
		}
	}

	static ProxyManager.Proxy parseProxyLine(String line) {
		line = line.trim();
		if (line.length() == 0 || line.startsWith("#")) {
			return null;
		}
		try {
			String user = "", pass = "", host, port;
			if (line.contains("|")) {
				return ProxyManager.parseSpec(line);
			}
			if (line.contains("@")) {
				String[] a = line.split("@", 2);
				String[] up = a[0].split(":", 2);
				user = up[0];
				pass = up.length > 1 ? up[1] : "";
				String[] hp = a[1].split(":");
				host = hp[0];
				port = hp[1];
			} else {
				String[] p = line.split(":");
				host = p[0];
				port = p[1];
				if (p.length >= 4) {
					user = p[2];
					pass = p[3];
				}
			}
			ProxyManager.Proxy x = new ProxyManager.Proxy();
			x.host = host.trim();
			x.port = Integer.parseInt(port.trim());
			x.user = user;
			x.pass = pass;
			return x.host.length() > 0 ? x : null;
		} catch (Exception e) {
			return null;
		}
	}

	static final class ProxyDialog extends JDialog {
		private final DefaultListModel model = new DefaultListModel();
		private final JList list = new JList(model);
		private final List<JComboBox> combos = new ArrayList<JComboBox>();
		private final JPanel right = new JPanel(new GridLayout(0, 2, 6, 6));

		ProxyDialog(java.awt.Frame owner) {
			super(owner, "Proxy Management", true);
			setLayout(new BorderLayout(6, 6));
			JPanel left = new JPanel(new BorderLayout(4, 4));
			left.setBorder(BorderFactory.createTitledBorder("Proxies"));
			left.add(new JScrollPane(list), BorderLayout.CENTER);
			JPanel btn = new JPanel(new GridLayout(3, 2, 4, 4));
			JButton add = new JButton("Add"), edit = new JButton("Edit"), del = new JButton("Delete"),
					chk = new JButton("Check"), imp = new JButton("Import List (.txt)");
			btn.add(add);
			btn.add(edit);
			btn.add(del);
			btn.add(chk);
			btn.add(imp);
			JButton paste = new JButton("Dán từ clipboard");
			btn.add(paste);
			paste.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					// mỗi dòng một proxy: host:port, host:port:user:pass hoặc user:pass@host:port
					try {
						String t = (String) java.awt.Toolkit.getDefaultToolkit().getSystemClipboard()
								.getData(java.awt.datatransfer.DataFlavor.stringFlavor);
						int ok = 0, bad = 0;
						for (String line : t.split("\\r?\\n")) {
							if (line.trim().length() == 0) {
								continue;
							}
							ProxyManager.Proxy p = parseProxyLine(line);
							if (p == null) {
								bad++;
							} else {
								ProxyManager.all().add(p);
								ok++;
							}
						}
						if (ok > 0) {
							ProxyManager.save();
							reload();
						}
						JOptionPane.showMessageDialog(ProxyDialog.this, "Đã thêm " + ok + " proxy" + (bad > 0 ? ", bỏ qua " + bad + " dòng sai định dạng" : "") + ".");
					} catch (Throwable ex) {
						JOptionPane.showMessageDialog(ProxyDialog.this, "Clipboard không có văn bản proxy.");
					}
				}
			});
			left.add(btn, BorderLayout.SOUTH);
			JPanel rp = new JPanel(new BorderLayout());
			rp.setBorder(BorderFactory.createTitledBorder("Gán Proxy cho từng Tab"));
			JPanel rwrap = new JPanel(new BorderLayout());
			rwrap.add(right, BorderLayout.NORTH);
			rp.add(new JScrollPane(rwrap), BorderLayout.CENTER);
			javax.swing.JSplitPane sp = new javax.swing.JSplitPane(javax.swing.JSplitPane.HORIZONTAL_SPLIT, left, rp);
			sp.setResizeWeight(0.5);
			add(sp, BorderLayout.CENTER);
			JButton close = new JButton("Close");
			JPanel south = new JPanel(new FlowLayout(FlowLayout.RIGHT));
			south.add(close);
			add(south, BorderLayout.SOUTH);
			close.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					dispose();
				}
			});
			add.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					String v = JOptionPane.showInputDialog(ProxyDialog.this,
							"Nhập proxy: host:port  hoặc  host:port:user:pass  hoặc  user:pass@host:port", "");
					ProxyManager.Proxy p = v == null ? null : parseProxyLine(v);
					if (v != null && p == null) {
						JOptionPane.showMessageDialog(ProxyDialog.this, "Định dạng proxy không hợp lệ.");
					}
					if (p != null) {
						ProxyManager.all().add(p);
						ProxyManager.save();
						reload();
					}
				}
			});
			edit.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					int i = list.getSelectedIndex();
					if (i < 0) {
						return;
					}
					ProxyManager.Proxy o = ProxyManager.all().get(i);
					String cur = o.host + ":" + o.port + (o.user.length() > 0 ? ":" + o.user + ":" + o.pass : "");
					String v = JOptionPane.showInputDialog(ProxyDialog.this, "Sửa proxy:", cur);
					ProxyManager.Proxy p = v == null ? null : parseProxyLine(v);
					if (p != null) {
						p.type = o.type;
						ProxyManager.all().set(i, p);
						ProxyManager.save();
						reload();
					}
				}
			});
			del.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					int[] idx = list.getSelectedIndices();
					for (int k = idx.length - 1; k >= 0; k--) {
						ProxyManager.Proxy gone = ProxyManager.all().remove(idx[k]);
						for (Slot s : SLOTS) {
							if (ProxyManager.slotProxyOf(s.id) == gone) {
								ProxyManager.clearSlotProxy(s.id);
							}
						}
					}
					ProxyManager.save();
					reload();
				}
			});
			chk.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					final int[] idx = list.getSelectedIndices().length > 0 ? list.getSelectedIndices() : allIdx();
					new Thread(new Runnable() {
						public void run() {
							for (int i : idx) {
								if (i >= ProxyManager.all().size()) {
									continue;
								}
								ProxyManager.Proxy p = ProxyManager.all().get(i);
								p.status = "Đang kiểm tra...";
								SwingUtilities.invokeLater(new Runnable() {
									public void run() {
										reloadKeep();
									}
								});
								p.status = ProxyManager.check(p);
								SwingUtilities.invokeLater(new Runnable() {
									public void run() {
										reloadKeep();
									}
								});
							}
							ProxyManager.save();
						}
					}, "proxy-check").start();
				}
			});
			imp.addActionListener(new ActionListener() {
				public void actionPerformed(ActionEvent e) {
					JFileChooser fc = new JFileChooser();
					fc.setFileFilter(new FileNameExtensionFilter("Danh sách proxy (*.txt)", "txt"));
					if (fc.showOpenDialog(ProxyDialog.this) == JFileChooser.APPROVE_OPTION) {
						int n = 0;
						try {
							BufferedReader br = new BufferedReader(new InputStreamReader(new FileInputStream(fc.getSelectedFile()), "UTF-8"));
							try {
								String ln;
								while ((ln = br.readLine()) != null) {
									ProxyManager.Proxy p = parseProxyLine(ln);
									if (p != null) {
										ProxyManager.all().add(p);
										n++;
									}
								}
							} finally {
								br.close();
							}
						} catch (Exception ex) {
							JOptionPane.showMessageDialog(ProxyDialog.this, "Không đọc được file: " + ex);
						}
						ProxyManager.save();
						reload();
						JOptionPane.showMessageDialog(ProxyDialog.this, "Đã nhập " + n + " proxy.");
					}
				}
			});
			reload();
			setSize(820, 480);
			setLocationRelativeTo(owner);
		}

		private int[] allIdx() {
			int[] r = new int[ProxyManager.all().size()];
			for (int i = 0; i < r.length; i++) {
				r[i] = i;
			}
			return r;
		}

		private void reloadKeep() {
			int[] sel = list.getSelectedIndices();
			fillList();
			list.setSelectedIndices(sel);
		}

		private void fillList() {
			model.clear();
			for (ProxyManager.Proxy p : ProxyManager.all()) {
				model.addElement(p.label() + "   —   " + (p.status == null ? "" : p.status));
			}
		}

		private void reload() {
			fillList();
			right.removeAll();
			combos.clear();
			final List<ProxyManager.Proxy> pl = new ArrayList<ProxyManager.Proxy>(ProxyManager.all());
			for (final Slot s : SLOTS) {
				right.add(new JLabel("Tab " + num(s) + (s.state == Slot.State.RUNNING ? ": " + s.name : "")));
				final JComboBox cb = new JComboBox();
				cb.addItem("(Dùng chung)");
				cb.addItem("Trực tiếp (Không Proxy)");
				for (ProxyManager.Proxy x : pl) {
					cb.addItem(x.label());
				}
				if (ProxyManager.hasSlotSetting(s.id)) {
					ProxyManager.Proxy cur = ProxyManager.slotProxyOf(s.id);
					int idx = cur == null ? 1 : pl.indexOf(cur) + 2;
					cb.setSelectedIndex(idx < 1 ? 0 : idx);
				}
				cb.addActionListener(new ActionListener() {
					public void actionPerformed(ActionEvent e) {
						int k = cb.getSelectedIndex();
						if (k == 0) {
							ProxyManager.clearSlotProxy(s.id);
						} else if (k == 1) {
							ProxyManager.setSlotProxy(s.id, null);
						} else if (k - 2 < pl.size()) {
							ProxyManager.setSlotProxy(s.id, pl.get(k - 2));
						}
					}
				});
				right.add(cb);
			}
			right.revalidate();
			right.repaint();
		}
	}

	// ------------------------------------------------------------------ IPC
	public static boolean ipcAddTab(String path) {
		final String p = path;
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				Slot s = addSlot();
				if (p != null && p.length() > 0) {
					s.open(p);
				}
			}
		});
		return true;
	}

	public static boolean ipcOpen(final int tab, final String path) {
		SwingUtilities.invokeLater(new Runnable() {
			public void run() {
				for (Slot s : SLOTS) {
					if (num(s) == tab) {
						s.open(path);
						return;
					}
				}
			}
		});
		return true;
	}

	public static String ipcSlots() {
		StringBuilder sb = new StringBuilder("[");
		boolean first = true;
		for (Slot s : SLOTS) {
			if (!first) {
				sb.append(',');
			}
			first = false;
			sb.append("{\"id\":").append(num(s)).append(",\"state\":\"").append(s.state).append("\",\"name\":\"")
					.append(String.valueOf(s.name).replace("\\", "\\\\").replace("\"", "'")).append("\"}");
		}
		return sb.append(']').toString();
	}

	// ------------------------------------------------------------------ main
	public static void main(String[] args) {
		Che779.NAME = "Che779 EmulatorV2";
		Che779.APP_DIR = "Che779-EmulatorV2";
		loadTheme();
		Config.FILE_NAME = "Che779V2.xml";
		org.microemu.device.DeviceFactory.slotMode = true;
		try {
			UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
		} catch (Exception ex) {
			Logger.error(ex);
		}
		// Bộ giao diện chung phải cài SAU khi đặt Look&Feel, nếu không sẽ bị ghi đè
		Skin.install(BG, CARD, HEAD, FG, DIM, ACCENT, BORDER);
		final List<String> params = new ArrayList<String>();
		for (String a : args) {
			params.add(a);
		}
		final V2Main app = new V2Main();
		Main.instance = app;
		final List<String[]> saved = loadTabs();
		final boolean hasArgs = !params.isEmpty();
		try {
			SwingUtilities.invokeAndWait(new Runnable() {
				public void run() {
					for (String[] t : saved) {
						if (hasArgs) {
							break;
						}
						int sid = -1;
						try {
							sid = Integer.parseInt(t[1]);
						} catch (Throwable e) {
						}
						Slot s = addSlot(sid);
						try {
							s.resize(Integer.parseInt(t[3]), Integer.parseInt(t[4]));
						} catch (Throwable e) {
						}
						if (t[2].length() > 0 && params.isEmpty()) {
							s.open(t[2]);
						}
					}
					for (String a : params) {
						if (!a.startsWith("--")) {
							addSlot().open(a);
						}
					}
					if (SLOTS.isEmpty()) {
						for (int i = 0; i < 12; i++) {
							addSlot();
						}
					}
					rebuild();
					loadSlotProxies();
					java.awt.Dimension scr = java.awt.Toolkit.getDefaultToolkit().getScreenSize();
					app.setSize(Math.min(scr.width - 40, Math.max(700, (defW + 24) * 5 + 40)),
							Math.min(scr.height - 80, Math.max(560, (defH + 60) * 3 + 120)));
					app.setLocationRelativeTo(null);
					if (winState != null) {
						java.awt.Rectangle sb = java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
								.getMaximumWindowBounds();
						int ww = Math.max(400, Math.min(winState[2], sb.width)), hh = Math.max(300, Math.min(winState[3], sb.height));
						int xx = Math.max(sb.x, Math.min(winState[0], sb.x + sb.width - 100));
						int yy = Math.max(sb.y, Math.min(winState[1], sb.y + sb.height - 60));
						app.setBounds(xx, yy, ww, hh);
						if (winState[4] == 1) {
							app.setExtendedState(java.awt.Frame.MAXIMIZED_BOTH);
						}
					}
					app.addComponentListener(new java.awt.event.ComponentAdapter() {
						public void componentResized(java.awt.event.ComponentEvent e) {
							captureWindow(app);
						}

						public void componentMoved(java.awt.event.ComponentEvent e) {
							captureWindow(app);
						}
					});
					app.setVisible(true);
				}
			});
		} catch (Exception e) {
			Logger.error(e);
		}
	}
}
