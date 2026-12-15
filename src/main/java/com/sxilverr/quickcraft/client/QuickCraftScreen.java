package com.sxilverr.quickcraft.client;

import com.google.common.base.Predicate;
import com.sxilverr.quickcraft.QuickCraftConfig;
import com.sxilverr.quickcraft.craft.CraftPlanner;
import com.sxilverr.quickcraft.craft.EmcSource;
import com.sxilverr.quickcraft.craft.VirtualPool;
import com.sxilverr.quickcraft.crafting.Availability;
import com.sxilverr.quickcraft.crafting.CraftNode;
import com.sxilverr.quickcraft.crafting.CraftTrees;
import com.sxilverr.quickcraft.crafting.MachineRecipeOption;
import com.sxilverr.quickcraft.crafting.ItemKey;
import com.sxilverr.quickcraft.crafting.ItemOrigins;
import com.sxilverr.quickcraft.crafting.RecipeOption;
import com.sxilverr.quickcraft.crafting.RecipeResolver;
import com.sxilverr.quickcraft.crafting.Station;
import com.sxilverr.quickcraft.crafting.StationProviders;
import com.sxilverr.quickcraft.crafting.StationScan;
import com.sxilverr.quickcraft.crafting.Stations;
import com.sxilverr.quickcraft.crafting.TreeBuilder;
import com.sxilverr.quickcraft.storage.LabeledSource;
import com.sxilverr.quickcraft.integration.OriginHint;
import com.sxilverr.quickcraft.integration.QuickCraftIntegrations;
import com.sxilverr.quickcraft.integration.jer.DropLine;
import com.sxilverr.quickcraft.integration.jer.JerIntegration;
import com.sxilverr.quickcraft.integration.jer.MobDropInfo;
import com.sxilverr.quickcraft.integration.jer.MobItemSource;
import com.sxilverr.quickcraft.integration.projecte.ProjectEClient;
import com.sxilverr.quickcraft.network.QuickCraftNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.client.audio.PositionedSoundRecord;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraft.client.resources.I18n;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;

public class QuickCraftScreen extends GuiScreen {
    private final int COLOR_HAVE = QuickCraftConfig.colorAvailable();
    private final int COLOR_CRAFT = QuickCraftConfig.colorCrafted();
    private final int COLOR_MISSING = QuickCraftConfig.colorMissing();
    private final int COLOR_DISABLED = QuickCraftConfig.colorNoStation();
    private final int COLOR_ROOT = QuickCraftConfig.colorTarget();
    private final int COLOR_NODE_BG = QuickCraftConfig.colorNodeBackground();
    private final int COLOR_EDGE = QuickCraftConfig.colorLines();
    private static final int COLOR_BAR = 0xF0080808;
    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 2.5;
    private static final int PANEL_W = 174;
    private static final int PANEL_ROW_H = 20;
    private static final int Z_OVERLAY = 300;
    private static final long TREE_DEPTH_DELAY = 55;
    private static final long TREE_NODE_SLIDE = 210;
    private static final long SUMMARY_SLIDE = 150;
    private static final long SUMMARY_SWAP = 130;
    private static final long ROW_STAGGER = 20;
    private static final long ROW_SLIDE = 120;
    private static final float HOVER_BULGE = 1.12F;
    private static final double MIN_ICON_SCALE = 0.25;
    private static final double MIN_TEXT_SCALE = 0.5;
    private static final int MAX_DETAILED_NODES = 150;
    private static final int MAX_NODE_WIDTH = 300;
    private static final int COLOR_MOB = 0xFFB07CE8;
    private static final int MAX_MOB_SOURCES = 10;
    private static final long ORIGIN_CYCLE = 1500;
    private static final int MAX_ORIGIN_LABELS = 4;
    private static final int COLOR_EMC = 0xFF6FC3DF;
    private static final int DEP_X = 6;
    private static final int DEP_Y = 4;
    private static final int DEP_W = 26;
    private static final int DEP_H = 16;
    private static final int DEP_SEARCH_H = 14;
    private static final int MENU_W = 200;
    private static final int ROW_H = 18;
    private static final int HEADER_H = 14;
    private static final int MAX_VISIBLE = 8;
    private static final int CT_X = 8;
    private static final int HIST_X = 72;
    private static final int TAB_W = 60;
    private static final int TAB_H = 20;
    private static final int CTRL_W = 216;
    private static final long CONTROLS_SLIDE = 160;
    private static final int TAB_BTN_W = 28;
    private static final int COPY_DROP_W = 152;
    private static final int COPY_ROW_H = 14;
    private static final int COPY_DROP_Y = 40;
    private static final int EYE_W = 14;
    private static final int EYE_H = 12;
    private static final ResourceLocation VIEW_TREE = new ResourceLocation("quickcraft", "textures/gui/view_tree.png");
    private static final ResourceLocation HIDE_TREE = new ResourceLocation("quickcraft", "textures/gui/hide_tree.png");
    private static final String[] COPY_OPTIONS = {"quickcraft.copy.full", "quickcraft.copy.missing", "quickcraft.copy.shortages"};
    private static final String[] CONTROL_LINES = {
            "quickcraft.controls.pan",
            "quickcraft.controls.swap",
            "quickcraft.controls.view_tree",
            "quickcraft.controls.switch_tag",
            "quickcraft.controls.toggle_recipe",
            "quickcraft.controls.reset",
            "quickcraft.controls.open_viewer",
    };
    private static final String[] LEGEND = {"quickcraft.legend.target", "quickcraft.legend.have", "quickcraft.legend.crafted",
            "quickcraft.legend.missing", "quickcraft.legend.no_station"};

    private static final int ID_MINUS = 10;
    private static final int ID_PLUS = 11;
    private static final int ID_CRAFT_MAX = 12;
    private static final int ID_CONFIRM = 13;
    private static final int ID_CLOSE = 14;
    private static final int ID_INGREDIENTS = 15;
    private static final int ID_REFRESH = 16;
    private static final int ID_SHOW_MOBS = 17;

    private ItemStack target;
    private int quantity;
    private final Map<ItemKey, Integer> mobSelection = new HashMap<ItemKey, Integer>();
    private final Map<ItemKey, Integer> harvestSelection = new HashMap<ItemKey, Integer>();
    private static final int MAX_WARNING_ID = 9001;
    private int pendingMax;
    private final Map<ItemKey, ResourceLocation> overrides = new HashMap<ItemKey, ResourceLocation>();
    private final Map<String, Item> ingredientChoices = new HashMap<String, Item>();
    private final Map<ItemKey, Integer> haveCounts = new HashMap<ItemKey, Integer>();
    private final Map<ItemKey, ItemStack> sourceIcons = new HashMap<ItemKey, ItemStack>();
    private final Map<ItemKey, ItemStack> damageSamples = new HashMap<ItemKey, ItemStack>();

    private TreeBuilder builder;
    private CraftNode root;
    private TreeLayout layout;

    private double panX;
    private double panY;
    private double zoom = 1.0;
    private boolean panning;
    private double lastDragX;
    private double lastDragY;
    private boolean treeLimited;
    private Stations detectedStations;
    private Stations serverStations;
    private Station missingStation;
    private boolean hoveringStationName;
    private int stationSelectedIndex;
    private int baseQuantity;
    private boolean shiftActive;
    private boolean maxMode;
    private NodeView hoveredView;
    private boolean suppressResponder;
    private boolean applyingAvailability;
    private boolean showSummary;
    private boolean copyMenuOpen;
    private int copySelected;
    private boolean depositMenuOpen;
    private int depositScroll;
    private String depositSearch = "";
    private boolean controlsHovered;
    private long controlsAnimStart;
    private int summaryScroll;
    private List<Map.Entry<ItemKey, Integer>> summaryItems = Collections.emptyList();
    private List<Map.Entry<ItemKey, Integer>> outgoingItems = Collections.emptyList();
    private int outgoingScroll;
    private long summarySwapStart;

    private boolean animate;
    private long treeAnimStart;
    private long summaryAnimStart;
    private int summaryRowCount;
    private final Map<CraftNode, double[]> animData = new IdentityHashMap<CraftNode, double[]>();
    private final Map<CraftNode, Boolean> achievableCache = new IdentityHashMap<CraftNode, Boolean>();
    private final Map<CraftNode, Boolean> peekEmcCache = new IdentityHashMap<CraftNode, Boolean>();
    private int maxCraftableCache = -1;

    private boolean bookmarkDragging;
    private double bmGrabX;
    private double bmGrabY;

    private GuiTextField quantityBox;
    private String lastQuantityText = "";

    private final Deque<ItemStack> history = new ArrayDeque<ItemStack>();

    private boolean showMobs;
    private GuiButton showMobsButton;
    private GuiButton minusButton;
    private GuiButton plusButton;
    private GuiButton craftMaxButton;
    private GuiButton closeButton;
    private String emcTotalText;
    private String emcCostText;
    private boolean emcAffordable = true;
    private BigInteger lastEmc;
    private BigInteger emcRequired = BigInteger.ZERO;
    private boolean planFull;
    private int emcPollTicks;
    private static final int EMC_POLL_TICKS = 20;
    private final Map<ItemKey, Integer> emcSupplied = new HashMap<ItemKey, Integer>();
    private EmcSource emcSource;
    private final Map<ItemKey, String> summaryEmcText = new HashMap<ItemKey, String>();
    private final Map<ItemKey, Boolean> summaryEmcAffordable = new HashMap<ItemKey, Boolean>();
    private static final BigInteger EMC_UNLIMITED = BigInteger.ONE.shiftLeft(96);
    private boolean historyOpen;
    private int historyScroll;
    private List<CraftHistory.Entry> historyEntries = Collections.emptyList();
    private final Set<ItemKey> peekOpen = new HashSet<ItemKey>();
    private final Map<ItemKey, Long> peekStarts = new HashMap<ItemKey, Long>();
    private boolean eyeHovered;

    public QuickCraftScreen(ItemStack target, int quantity) {
        this.target = target.copy();
        this.quantity = Math.max(1, quantity);
    }

    @Override
    public void initGui() {
        Keyboard.enableRepeatEvents(true);
        this.fontRenderer = BatchedFontRenderer.get(this.mc);
        this.buttonList.clear();

        RecipeResolver resolver = ClientRecipeCache.get();
        builder = new TreeBuilder(resolver, QuickCraftConfig.preferredItems(),
                QuickCraftConfig.maxTreeDepth(), QuickCraftConfig.maxTreeNodes());
        builder.setMachines(new Function<ItemStack, List<MachineRecipeOption>>() {
            @Override
            public List<MachineRecipeOption> apply(ItemStack stack) {
                return ItemOrigins.recipes(stack);
            }
        });

        overrides.clear();
        overrides.putAll(RecipePreferences.recipeOverrides());
        ingredientChoices.clear();
        ingredientChoices.putAll(RecipePreferences.ingredientChoices());

        quantityBox = new GuiTextField(0, this.fontRenderer, this.width - 146, 4, 46, 16);
        quantityBox.setMaxStringLength(32);
        quantityBox.setValidator(new Predicate<String>() {
            @Override
            public boolean apply(String s) {
                if (s == null) return false;
                return suppressResponder || s.matches("\\d{0,6}");
            }
        });
        quantityBox.setText(String.valueOf(quantity));
        lastQuantityText = quantityBox.getText();

        minusButton = new ScalingButton(ID_MINUS, this.width - 164, 4, 16, 16, "-");
        plusButton = new ScalingButton(ID_PLUS, this.width - 98, 4, 16, 16, "+");
        craftMaxButton = new ScalingButton(ID_CRAFT_MAX, this.width - 78, 4, 72, 16, I18n.format("quickcraft.screen.craft_max"));
        closeButton = new ScalingButton(ID_CLOSE, 8, this.height - 28, 60, 22,
                I18n.format(history.isEmpty() ? "quickcraft.screen.close" : "gui.back"));

        this.buttonList.add(minusButton);
        this.buttonList.add(plusButton);
        this.buttonList.add(craftMaxButton);
        this.buttonList.add(new ScalingButton(ID_CONFIRM, this.width - 124, this.height - 28, 116, 22,
                I18n.format("quickcraft.screen.confirm")));
        this.buttonList.add(closeButton);
        this.buttonList.add(new ScalingButton(ID_INGREDIENTS, this.width / 2 - 172, this.height - 52, 112, 20,
                I18n.format("quickcraft.screen.ingredients")));
        this.buttonList.add(new ScalingButton(ID_REFRESH, this.width / 2 - 56, this.height - 52, 112, 20,
                I18n.format("quickcraft.screen.refresh")));
        if (JerIntegration.available()) {
            showMobsButton = new ScalingButton(ID_SHOW_MOBS, this.width / 2 + 62, this.height - 52, 96, 20,
                    I18n.format(showMobs ? "quickcraft.screen.hide_mobs" : "quickcraft.screen.show_mobs"));
            this.buttonList.add(showMobsButton);
        }

        computeHaveCounts();
        baseQuantity = quantity;
        applyShiftState(isShiftKeyDown());
        autoFit();
        animate = QuickCraftConfig.animationsEnabled();
        treeAnimStart = now();
        peekStarts.clear();
        QuickCraftNetwork.requestDepositTargets();
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        quantityBox.updateCursorCounter();

        String text = quantityBox.getText();
        if (!text.equals(lastQuantityText)) {
            lastQuantityText = text;
            onQuantityChanged(text);
        }

        boolean shift = isShiftKeyDown();
        if (shift != shiftActive) applyShiftState(shift);
        pollEmc();
    }

    private void pollEmc() {
        if (emcSource == null || lastEmc == null) return;
        if (++emcPollTicks < EMC_POLL_TICKS) return;
        emcPollTicks = 0;
        BigInteger owned = emcSource.emc();
        if (owned.equals(lastEmc)) return;
        boolean shrunk = owned.compareTo(lastEmc) < 0;
        lastEmc = owned;
        if (!planFull || shrunk) {
            applyingAvailability = true;
            rebuild();
            applyingAvailability = false;
            return;
        }
        emcAffordable = emcRequired.compareTo(owned) <= 0;
        if (QuickCraftConfig.showEmc()) emcTotalText = ProjectEClient.format(owned);
        computeSummaryEmc(summaryItems);
        peekEmcCache.clear();
    }

    private void close() {
        if (!history.isEmpty()) {
            retarget(history.pop(), false);
        } else {
            this.mc.displayGuiScreen(null);
        }
    }

    private void sendCraft(int recorded, int requested) {
        CraftHistory.record(target, recorded);
        Set<MachineRecipeOption> machines = new LinkedHashSet<MachineRecipeOption>();
        collectMachines(root, machines);
        QuickCraftNetwork.sendCraftRequest(target, requested, overrides, ingredientChoices,
                ClientDepositTargets.selectedId(), new ArrayList<MachineRecipeOption>(machines));
        this.mc.displayGuiScreen(null);
    }

    private static void collectMachines(CraftNode node, Set<MachineRecipeOption> out) {
        if (node.selected() instanceof MachineRecipeOption) out.add((MachineRecipeOption) node.selected());
        for (CraftNode child : node.children) collectMachines(child, out);
    }

    private void retarget(ItemStack newTarget, boolean pushHistory) {
        if (pushHistory) history.push(target.copy());
        if (animate && showSummary) {
            outgoingItems = summaryItems;
            outgoingScroll = summaryScroll;
            summarySwapStart = now();
        }
        target = newTarget.copy();
        quantity = 1;
        baseQuantity = 1;
        maxMode = false;
        summaryScroll = 0;
        hoveredView = null;
        panning = false;
        initGui();
    }

    private static long now() {
        return Minecraft.getSystemTime();
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case ID_MINUS:
                stepQuantity(-1);
                break;
            case ID_PLUS:
                stepQuantity(1);
                break;
            case ID_CRAFT_MAX:
                onCraftMax();
                break;
            case ID_CONFIRM:
                onConfirm();
                break;
            case ID_CLOSE:
                close();
                break;
            case ID_INGREDIENTS:
                toggleSummary();
                break;
            case ID_REFRESH:
                onRefresh();
                break;
            case ID_SHOW_MOBS:
                toggleShowMobs();
                break;
            default:
                break;
        }
    }

    private void toggleSummary() {
        showSummary = !showSummary;
        if (!showSummary) copyMenuOpen = false;
        summaryAnimStart = now();
    }

    private void onRefresh() {
        playClick();
        computeHaveCounts();
        rebuild();
    }

    private void toggleShowMobs() {
        showMobs = !showMobs;
        showMobsButton.displayString = I18n.format(showMobs ? "quickcraft.screen.hide_mobs" : "quickcraft.screen.show_mobs");
        hoveredView = null;
        playClick();
        if (root != null) {
            if (showMobs) attachMobSources(root);
            else detachMobSources(root);
            achievableCache.clear();
            peekEmcCache.clear();
            layout = new TreeLayout(root, widthFn());
        }
    }

    private void applyShiftState(boolean shift) {
        shiftActive = shift;
        maxMode = shift && QuickCraftConfig.shiftCraftIsMax();
        quantity = shift ? (maxMode ? CraftPlanner.MAX_QUANTITY : QuickCraftConfig.shiftCraftAmount()) : baseQuantity;
        suppressResponder = true;
        quantityBox.setText(maxMode ? I18n.format("quickcraft.max") : String.valueOf(quantity));
        lastQuantityText = quantityBox.getText();
        quantityBox.setEnabled(!shift);
        minusButton.enabled = !shift;
        plusButton.enabled = !shift;
        suppressResponder = false;
        rebuild();
    }

    private void onQuantityChanged(String value) {
        if (suppressResponder) return;
        maxMode = false;
        baseQuantity = value.isEmpty() ? 1 : Math.max(1, safeParse(value));
        quantity = baseQuantity;
        rebuild();
    }

    private void stepQuantity(int delta) {
        if (shiftActive) return;
        int next = MathHelper.clamp(baseQuantity + delta, 1, CraftPlanner.MAX_QUANTITY);
        if (next == baseQuantity) return;
        playClick();
        quantityBox.setText(String.valueOf(next));
    }

    private static int safeParse(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private TreeLayout.WidthFn widthFn() {
        return new TreeLayout.WidthFn() {
            @Override
            public int widthOf(CraftNode node) {
                return nodeWidth(node);
            }
        };
    }

    private void rebuild() {
        if (builder == null) return;
        Stations stations = serverStations != null ? serverStations : StationScan.detect(this.mc.world, this.mc.player);
        detectedStations = stations;
        boolean collapse = QuickCraftConfig.collapseOwnedItems();
        boolean hideLoop = QuickCraftConfig.hideLoopingRecipes();
        emcSource = ProjectEClient.session(this.mc.player, QuickCraftConfig.containerScanRange());
        int qty = quantity;
        if (maxMode) {
            qty = Math.max(1, maxCount(stations, collapse, hideLoop));
            suppressResponder = true;
            quantityBox.setText(I18n.format("quickcraft.max_count", qty));
            lastQuantityText = quantityBox.getText();
            suppressResponder = false;
        }
        CraftPlanner.Plan plan = planFor(qty, stations, collapse, hideLoop, null, true);
        root = plan.root();
        Set<ItemKey> requestKeys = relevantKeys();
        applyEmcPlan(plan, qty, stations, collapse, hideLoop);

        if (showMobs) attachMobSources(root);
        attachHarvestSources(root);
        primeOrigins(root);
        Station missing = CraftTrees.missingStation(root);
        if (missing != missingStation) stationSelectedIndex = 0;
        missingStation = missing;
        treeLimited = CraftTrees.truncated(root);
        achievableCache.clear();
        peekEmcCache.clear();
        maxCraftableCache = -1;
        computeSummary();
        attachPeeks(root, stations, collapse, hideLoop, requestKeys, new HashSet<ItemKey>());
        layout = new TreeLayout(root, widthFn());
        if (!applyingAvailability) {
            QuickCraftNetwork.requestAvailability(requestKeys);
        }
    }

    private void attachMobSources(CraftNode node) {
        List<CraftNode> original = new ArrayList<CraftNode>(node.children);
        for (CraftNode child : original) attachMobSources(child);
        if (node.isDisplayOnly()) return;
        List<MobItemSource> sources = JerIntegration.sourcesFor(node.output.getItem());
        if (sources.isEmpty()) return;
        if (sources.size() > MAX_MOB_SOURCES) sources = new ArrayList<MobItemSource>(sources.subList(0, MAX_MOB_SOURCES));
        CraftNode mobNode = new CraftNode(node.output.copy(), 0, Collections.<RecipeOption>emptyList(), node.depth + 1);
        mobNode.mobSources = sources;
        Integer selected = mobSelection.get(ItemKey.of(node.output));
        mobNode.mobIndex = selected == null ? 0 : selected;
        node.children.add(mobNode);
    }

    private void detachMobSources(CraftNode node) {
        for (int i = node.children.size() - 1; i >= 0; i--) {
            if (node.children.get(i).isMobSource()) node.children.remove(i);
        }
        for (CraftNode child : node.children) detachMobSources(child);
    }

    private void attachHarvestSources(CraftNode node) {
        for (CraftNode child : new ArrayList<CraftNode>(node.children)) attachHarvestSources(child);
        if (node.isDisplayOnly() || (node.selected() != null && !node.isMachine())) return;
        if (node != root && node.freeStock >= node.requiredCount) return;
        List<IBlockState> plants = ClientHarvestSources.of(node.output);
        if (plants.isEmpty()) return;
        CraftNode harvest = new CraftNode(node.output.copy(), 0, Collections.<RecipeOption>emptyList(), node.depth + 1);
        harvest.harvest = plants;
        Integer selected = harvestSelection.get(ItemKey.of(node.output));
        harvest.mobIndex = selected == null ? 0 : selected;
        node.children.add(harvest);
    }

    private static boolean recipeShown(CraftNode node) {
        for (CraftNode child : node.children) {
            if (!child.isDisplayOnly()) return true;
        }
        return false;
    }

    private int haveCount(ItemKey key) {
        Integer have = haveCounts.get(key);
        return have == null ? 0 : have;
    }

    private boolean hasEye(CraftNode node) {
        return (node.owned || node.emcBuy) && node.selected() != null;
    }

    private void attachPeeks(CraftNode node, Stations stations, boolean collapse, boolean hideLoop,
                             Set<ItemKey> keys, Set<ItemKey> path) {
        ItemKey key = ItemKey.of(node.output);
        if (hasEye(node) && peekOpen.contains(key) && !path.contains(key)) {
            CraftNode fresh = builder.build(node.output, node.requiredCount, overrides, ingredientChoices,
                    Availability.Factory.exact(haveCounts), stations, collapse, hideLoop);
            if (fresh.selected() == null || fresh.children.isEmpty()) return;
            node.selectedRecipe = fresh.selectedRecipe;
            node.autoRecipe = fresh.autoRecipe;
            node.resultPerCraft = fresh.resultPerCraft;
            node.craftsNeeded = fresh.craftsNeeded;
            node.children.addAll(0, fresh.children);
            path.add(key);
            for (CraftNode child : fresh.children) {
                collectKeys(child, keys);
                if (showMobs) attachMobSources(child);
                attachHarvestSources(child);
                primeOrigins(child);
                attachPeeks(child, stations, collapse, hideLoop, keys, path);
            }
            path.remove(key);
            return;
        }
        for (CraftNode child : node.children) attachPeeks(child, stations, collapse, hideLoop, keys, path);
    }

    private void togglePeek(CraftNode node) {
        ItemKey key = ItemKey.of(node.output);
        if (peekOpen.remove(key)) {
            peekStarts.remove(key);
        } else {
            peekOpen.add(key);
            peekStarts.put(key, now());
        }
        hoveredView = null;
        eyeHovered = false;
        playClick();
        rebuild();
    }

    private boolean overEye(NodeView view, double mouseX, double mouseY) {
        double wx = (mouseX - panX) / zoom;
        double wy = (mouseY - panY) / zoom;
        if (QuickCraftConfig.hoverBulge() && view == hoveredView) {
            double cx = view.x + view.width / 2.0;
            double cy = view.y + NodeView.HEIGHT / 2.0;
            wx = cx + (wx - cx) / HOVER_BULGE;
            wy = cy + (wy - cy) / HOVER_BULGE;
        }
        int ex = view.x + view.width - 2 - EYE_W;
        int ey = view.y + 2;
        return in(wx, wy, ex - 1, ey - 1, EYE_W + 2, EYE_H + 2);
    }

    private Set<ItemKey> relevantKeys() {
        Set<ItemKey> keys = new LinkedHashSet<ItemKey>();
        keys.add(ItemKey.of(target));
        collectKeys(root, keys);
        keys.addAll(builder.loopIngredientKeys());
        return keys;
    }

    private void collectKeys(CraftNode node, Set<ItemKey> keys) {
        if (node == null) return;
        keys.add(ItemKey.of(node.output));
        for (ItemStack option : node.tagOptions) keys.add(ItemKey.of(option));
        for (CraftNode child : node.children) collectKeys(child, keys);
    }

    private void computeSummary() {
        Map<ItemKey, Integer> totals = CraftTrees.leafTotals(root);
        List<Map.Entry<ItemKey, Integer>> list = new ArrayList<Map.Entry<ItemKey, Integer>>(totals.entrySet());
        Collections.sort(list, new Comparator<Map.Entry<ItemKey, Integer>>() {
            @Override
            public int compare(Map.Entry<ItemKey, Integer> a, Map.Entry<ItemKey, Integer> b) {
                int tierA = summaryTier(a.getKey(), a.getValue());
                int tierB = summaryTier(b.getKey(), b.getValue());
                if (tierA != tierB) return tierA - tierB;
                return b.getValue() - a.getValue();
            }
        });
        summaryItems = list;
        computeSummaryEmc(list);
    }

    private int summaryTier(ItemKey key, int need) {
        int have = effectiveHave(key);
        if (have >= need) return 0;
        if (have > 0) return 1;
        return emcSource != null && emcSource.obtainable(key) ? 2 : 3;
    }

    private void computeSummaryEmc(List<Map.Entry<ItemKey, Integer>> list) {
        summaryEmcText.clear();
        summaryEmcAffordable.clear();
        if (emcSource == null) return;
        BigInteger owned = emcSource.emc();
        BigInteger running = BigInteger.ZERO;
        for (Map.Entry<ItemKey, Integer> entry : list) {
            Integer haveValue = haveCounts.get(entry.getKey());
            int missing = entry.getValue() - (haveValue == null ? 0 : haveValue);
            if (missing <= 0) continue;
            ItemStack stack = entry.getKey().toStack(1);
            long unit = emcSource.value(stack);
            if (unit <= 0L) continue;
            if (!emcSource.learned(stack)) {
                summaryEmcText.put(entry.getKey(), I18n.format("quickcraft.ingredients.not_learned"));
                summaryEmcAffordable.put(entry.getKey(), false);
                continue;
            }
            BigInteger cost = BigInteger.valueOf(unit).multiply(BigInteger.valueOf(missing));
            running = running.add(cost);
            summaryEmcText.put(entry.getKey(), "EMC " + ProjectEClient.format(cost));
            summaryEmcAffordable.put(entry.getKey(), running.compareTo(owned) <= 0);
        }
    }

    public void setAvailability(Map<ItemKey, Integer> counts, Map<ItemKey, ItemStack> sources,
                                Map<ItemKey, ItemStack> samples, Stations stations) {
        boolean changed = !sameStations(stations, serverStations);
        for (Map.Entry<ItemKey, Integer> entry : counts.entrySet()) {
            if (!entry.getValue().equals(haveCounts.get(entry.getKey()))) changed = true;
        }
        serverStations = stations;
        haveCounts.putAll(counts);
        for (ItemKey key : counts.keySet()) {
            ItemStack src = sources.get(key);
            if (src == null) sourceIcons.remove(key);
            else sourceIcons.put(key, src);
            ItemStack sample = samples.get(key);
            if (sample == null) damageSamples.remove(key);
            else damageSamples.put(key, sample);
        }
        if (!changed) return;
        applyingAvailability = true;
        rebuild();
        applyingAvailability = false;
    }

    private static boolean sameStations(Stations a, Stations b) {
        if (a == null || b == null) return a == b;
        for (Station station : Station.values()) {
            if (!ItemStack.areItemStacksEqual(a.sourceFor(station), b.sourceFor(station))) return false;
        }
        return true;
    }

    private static void playClick() {
        Minecraft.getMinecraft().getSoundHandler().playSound(
                PositionedSoundRecord.getMasterRecord(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void computeHaveCounts() {
        haveCounts.clear();
        if (this.mc.player == null) return;
        haveCounts.putAll(BookmarkOverlay.inventoryCounts(this.mc.player.inventory));
    }

    private void autoFit() {
        if (root == null || layout == null || layout.ordered.isEmpty()) {
            panX = 40;
            panY = this.height / 2.0;
            return;
        }
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (NodeView v : layout.ordered) {
            minX = Math.min(minX, v.x);
            minY = Math.min(minY, v.y);
            maxX = Math.max(maxX, v.x + v.width);
            maxY = Math.max(maxY, v.y + NodeView.HEIGHT);
        }
        double treeW = Math.max(1, maxX - minX);
        double treeH = Math.max(1, maxY - minY);
        double availTop = 28;
        double availBottom = this.height - 60;
        double availW = this.width - 20;
        double availH = Math.max(1, availBottom - availTop);
        double fit = Math.min(availW / treeW, availH / treeH);
        zoom = MathHelper.clamp(fit, MIN_ZOOM, 1.0);
        panX = this.width / 2.0 - (minX + maxX) / 2.0 * zoom;
        panY = (availTop + availBottom) / 2.0 - (minY + maxY) / 2.0 * zoom;
    }

    private CraftPlanner.Plan planFor(int qty, Stations stations, boolean collapse, boolean hideLoop,
                                      BigInteger budget, boolean withEmc) {
        VirtualPool pool = new VirtualPool();
        for (Map.Entry<ItemKey, Integer> entry : haveCounts.entrySet()) pool.add(entry.getKey(), entry.getValue());
        return CraftPlanner.plan(builder, target, qty, overrides, ingredientChoices, pool,
                Availability.Factory.exact(haveCounts), stations, collapse, hideLoop, withEmc ? emcSource : null, budget);
    }

    private void applyEmcPlan(CraftPlanner.Plan plan, int qty, Stations stations, boolean collapse, boolean hideLoop) {
        emcSupplied.clear();
        emcTotalText = null;
        emcCostText = null;
        emcAffordable = true;
        lastEmc = null;
        if (emcSource == null) return;
        emcSupplied.putAll(plan.supplied());
        BigInteger owned = emcSource.emc();
        lastEmc = owned;
        planFull = plan.full();
        BigInteger required = plan.spentEmc();
        if (!planFull) required = planFor(qty, stations, collapse, hideLoop, EMC_UNLIMITED, true).spentEmc();
        emcRequired = required;
        emcAffordable = required.compareTo(owned) <= 0;
        if (!QuickCraftConfig.showEmc()) return;
        emcTotalText = ProjectEClient.format(owned);
        emcCostText = required.signum() > 0 ? ProjectEClient.format(required) : null;
    }

    private int effectiveHave(ItemKey key) {
        Integer owned = haveCounts.get(key);
        Integer emc = emcSupplied.get(key);
        return (owned == null ? 0 : owned) + (emc == null ? 0 : emc);
    }

    private void renderEmc() {
        if (emcTotalText == null && emcCostText == null) return;
        String totalPart = emcTotalText == null ? "" : I18n.format("quickcraft.screen.emc_total", emcTotalText);
        String costPart = emcCostText == null ? "" : I18n.format("quickcraft.screen.emc_uses", emcCostText);
        String gap = (!totalPart.isEmpty() && !costPart.isEmpty()) ? "   " : "";

        int w = this.fontRenderer.getStringWidth(totalPart + gap + costPart);
        int right = this.width - 8;
        if (summaryVisible()) right = Math.min(right, summaryPanelX() - 4);
        int x = Math.max(8, right - w);
        boolean stationBar = missingStation != null || treeLimited;
        if (!stationBar) Draw.fill(x - 6, 24, right + 8, 38, COLOR_BAR);

        if (!totalPart.isEmpty()) Draw.string(this.fontRenderer, totalPart, x, 27, COLOR_EMC, false);
        if (!costPart.isEmpty()) {
            int costX = x + this.fontRenderer.getStringWidth(totalPart + gap);
            Draw.string(this.fontRenderer, costPart, costX, 27,
                    emcAffordable ? COLOR_EMC : COLOR_MISSING, false);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();

        updateControlsHover(mouseX, mouseY);
        boolean overChrome = overDepositBox(mouseX, mouseY) || (depositMenuOpen && overDepositMenu(mouseX, mouseY))
                || overControlsArea(mouseX, mouseY) || overTab(mouseX, mouseY, HIST_X) || overHistoryPanel(mouseX, mouseY);
        hoveredView = (overChrome || (showSummary && overSummaryPanel(mouseX, mouseY))) ? null : nodeAt(mouseX, mouseY);
        eyeHovered = hoveredView != null && hasEye(hoveredView.node) && overEye(hoveredView, mouseX, mouseY);

        Draw.push();
        Draw.translate(panX, panY, 0);
        Draw.scale(zoom, zoom, 1.0);
        drawTree();
        Draw.pop();

        Draw.push();
        Draw.translate(0, 0, Z_OVERLAY);

        Draw.fill(0, 0, this.width, 24, COLOR_BAR);
        Draw.fill(0, this.height - 56, this.width, this.height, COLOR_BAR);

        String qtyLabel = I18n.format("quickcraft.screen.qty");
        int qtyWidth = this.fontRenderer.getStringWidth(qtyLabel);
        String title = Draw.trimToWidth(this.fontRenderer,
                I18n.format("quickcraft.screen.title", target.getDisplayName()), this.width - 212 - qtyWidth);
        Draw.string(this.fontRenderer, title, DEP_X + DEP_W + 6, 8, 0xFFFFFF, false);
        Draw.string(this.fontRenderer, qtyLabel, this.width - 166 - qtyWidth, 8, 0xFFFFFF, false);
        renderDepositControl(mouseX, mouseY);
        drawTab(CT_X, I18n.format("quickcraft.screen.controls"), overControlsArea(mouseX, mouseY));
        drawTab(HIST_X, I18n.format("quickcraft.screen.history"), historyOpen || overTab(mouseX, mouseY, HIST_X));

        int stationNameX = -1;
        if (missingStation != null) {
            Draw.fill(0, 24, this.width, 38, COLOR_BAR);
            List<ItemStack> options = StationProviders.icons(missingStation);
            String name = options.isEmpty()
                    ? StationIcons.name(missingStation)
                    : options.get(Math.floorMod(stationSelectedIndex, options.size())).getDisplayName();
            String prefix = I18n.format("quickcraft.screen.missing_station");
            Draw.string(this.fontRenderer, prefix, 8, 27, COLOR_MISSING, false);
            stationNameX = 8 + this.fontRenderer.getStringWidth(prefix);
            int nameW = this.fontRenderer.getStringWidth(name);
            hoveringStationName = in(mouseX, mouseY, stationNameX, 25, nameW, 12);
            Draw.string(this.fontRenderer, name, stationNameX, 27,
                    hoveringStationName ? 0xFFFFFF55 : COLOR_MISSING, false);
        } else if (treeLimited) {
            hoveringStationName = false;
            Draw.fill(0, 24, this.width, 38, COLOR_BAR);
            Draw.string(this.fontRenderer, I18n.format("quickcraft.tree_limit"), 8, 27, COLOR_MISSING, false);
        } else {
            hoveringStationName = false;
        }

        renderEmc();

        super.drawScreen(mouseX, mouseY, partialTicks);
        quantityBox.drawTextBox();

        if (summaryVisible()) renderSummary(mouseX, mouseY);

        if (BookmarkOverlay.isActive()) {
            BookmarkOverlay.render(this.width, this.height, true, mouseX, mouseY);
        }

        if (depositMenuOpen) renderDepositMenu(mouseX, mouseY);
        renderControlsPanel();
        if (historyOpen) renderHistoryPanel(mouseX, mouseY);

        if (hoveringStationName && stationNameX >= 0) {
            renderStationDropdown(stationNameX);
        } else if (hoveredView != null && eyeHovered) {
            boolean open = peekOpen.contains(ItemKey.of(hoveredView.node.output));
            Draw.tooltip(this.fontRenderer,
                    Collections.singletonList(I18n.format(open ? "quickcraft.screen.hide_tree" : "quickcraft.screen.show_tree")),
                    mouseX, mouseY);
        } else if (hoveredView != null) {
            drawTooltip(hoveredView, mouseX, mouseY);
        } else if (!depositMenuOpen && overDepositBox(mouseX, mouseY)) {
            drawDepositTooltip(mouseX, mouseY);
        } else if (depositMenuOpen && overDepositMenu(mouseX, mouseY)) {
            drawDepositRowTooltip(mouseX, mouseY);
        } else if (overCraftMax(mouseX, mouseY)) {
            Draw.tooltip(this.fontRenderer,
                    Collections.singletonList(I18n.format("quickcraft.screen.can_craft", maxCraftable())), mouseX, mouseY);
        } else if (overRefresh(mouseX, mouseY)) {
            Draw.tooltip(this.fontRenderer,
                    Collections.singletonList(I18n.format("quickcraft.screen.refresh.tooltip")), mouseX, mouseY);
        } else if (!copyMenuOpen && overCopyButton(mouseX, mouseY)) {
            Draw.tooltip(this.fontRenderer,
                    Collections.singletonList(I18n.format("quickcraft.screen.copy_tooltip")), mouseX, mouseY);
        }

        Draw.pop();
    }

    private boolean overCraftMax(double mouseX, double mouseY) {
        return in(mouseX, mouseY, craftMaxButton.x, craftMaxButton.y, craftMaxButton.width, craftMaxButton.height);
    }

    private boolean overRefresh(double mouseX, double mouseY) {
        return in(mouseX, mouseY, this.width / 2 - 56, this.height - 52, 112, 20);
    }

    private int maxCraftable() {
        if (maxCraftableCache >= 0) return maxCraftableCache;
        Stations stations = detectedStations != null
                ? detectedStations : StationScan.detect(this.mc.world, this.mc.player);
        maxCraftableCache = Math.max(0, maxCount(stations, QuickCraftConfig.collapseOwnedItems(), QuickCraftConfig.hideLoopingRecipes()));
        return maxCraftableCache;
    }

    private int maxCount(final Stations stations, final boolean collapse, final boolean hideLoop) {
        CraftPlanner.Plan plan = planFor(CraftPlanner.MAX_QUANTITY, stations, collapse, hideLoop, null, false);
        if (this.mc.player == null || !LabeledSource.SELF_ID.equals(ClientDepositTargets.selectedId())) return plan.craftable();
        return CraftPlanner.fitInventory(plan, this.mc.player.inventory.mainInventory,
                n -> planFor(n, stations, collapse, hideLoop, null, false)).craftable();
    }

    private void renderStationDropdown(int anchorX) {
        List<ItemStack> options = StationProviders.icons(missingStation);
        if (options.isEmpty()) return;
        int total = options.size();
        int selected = Math.floorMod(stationSelectedIndex, total);
        int maxVisible = 6;
        int visible = Math.min(maxVisible, total);
        int scroll = selected >= maxVisible ? selected - maxVisible + 1 : 0;
        String header = I18n.format("quickcraft.screen.station_options");
        int w = Math.max(172, this.fontRenderer.getStringWidth(header) + 10);
        int x = Math.min(anchorX, this.width - w - 4);
        int top = 40;
        int h = HEADER_H + visible * ROW_H + 4;
        Draw.fill(x, top, x + w, top + h, 0xF0080808);
        Draw.fill(x, top, x + w, top + HEADER_H, 0xF0202020);
        Draw.string(this.fontRenderer, header, x + 5, top + 3, 0xFFFFFF, false);
        int listTop = top + HEADER_H + 2;
        for (int r = 0; r < visible; r++) {
            int idx = r + scroll;
            if (idx >= total) break;
            ItemStack icon = options.get(idx);
            int ry = listTop + r * ROW_H;
            if (idx == selected) Draw.fill(x + 2, ry - 1, x + w - 2, ry + ROW_H - 3, 0x50FFFFFF);
            Draw.item(icon, x + 5, ry);
            Draw.string(this.fontRenderer, trim(icon.getDisplayName(), 24), x + 26, ry + 4,
                    idx == selected ? 0xFFFF55 : 0xFFFFFF, false);
        }
        if (total > maxVisible) {
            if (scroll > 0) Draw.string(this.fontRenderer, "^", x + w - 11, listTop, 0xFFFFFF, false);
            if (scroll + maxVisible < total) Draw.string(this.fontRenderer, "v", x + w - 11, top + h - 10, 0xFFFFFF, false);
        }
    }

    private void renderDepositControl(int mouseX, int mouseY) {
        boolean active = depositMenuOpen || overDepositBox(mouseX, mouseY);
        Draw.fill(DEP_X, DEP_Y, DEP_X + DEP_W, DEP_Y + DEP_H, active ? 0xFF3A3A3A : 0x90000000);
        Draw.outline(DEP_X, DEP_Y, DEP_W, DEP_H, active ? 0xFFAAAAAA : 0xFF555555);
        ItemStack icon = depositIcon(ClientDepositTargets.selected());
        if (!icon.isEmpty()) Draw.item(icon, DEP_X + 1, DEP_Y);
        Draw.string(this.fontRenderer, "v", DEP_X + DEP_W - 8, DEP_Y + 4, 0xFFDDDDDD, false);
    }

    private List<ClientDepositTargets.Target> depositFiltered() {
        List<ClientDepositTargets.Target> all = ClientDepositTargets.targets();
        if (depositSearch.isEmpty()) return all;
        String q = depositSearch.toLowerCase(Locale.ROOT);
        return all.stream().filter(t -> t.label().toLowerCase(Locale.ROOT).contains(q)).collect(Collectors.toList());
    }

    private int depositListTop() {
        return DEP_Y + DEP_H + 2 + HEADER_H + DEP_SEARCH_H + 2;
    }

    private void renderDepositMenu(int mouseX, int mouseY) {
        List<ClientDepositTargets.Target> list = depositFiltered();
        int total = list.size();
        int visible = Math.min(MAX_VISIBLE, total);
        int maxScroll = Math.max(0, total - MAX_VISIBLE);
        depositScroll = MathHelper.clamp(depositScroll, 0, maxScroll);
        int x = DEP_X;
        int top = DEP_Y + DEP_H + 2;
        int searchTop = top + HEADER_H;
        int listTop = depositListTop();
        int h = HEADER_H + DEP_SEARCH_H + Math.max(1, visible) * ROW_H + 6;
        Draw.fill(x, top, x + MENU_W, top + h, 0xF0080808);
        Draw.fill(x, top, x + MENU_W, top + HEADER_H, 0xF0202020);
        Draw.string(this.fontRenderer, I18n.format("quickcraft.deposit.header"), x + 5, top + 3, 0xFFFFFF, false);

        Draw.fill(x + 4, searchTop + 1, x + MENU_W - 4, searchTop + DEP_SEARCH_H - 1, 0xFF101010);
        Draw.outline(x + 4, searchTop + 1, MENU_W - 8, DEP_SEARCH_H - 2, 0xFF555555);
        boolean empty = depositSearch.isEmpty();
        Draw.string(this.fontRenderer, trim(empty ? I18n.format("quickcraft.deposit.search") : depositSearch, 34), x + 8, searchTop + 4,
                empty ? 0xFF777777 : 0xFFFFFFFF, false);

        String selectedId = ClientDepositTargets.selectedId();
        for (int r = 0; r < visible; r++) {
            int idx = r + depositScroll;
            if (idx >= total) break;
            ClientDepositTargets.Target target = list.get(idx);
            int ry = listTop + r * ROW_H;
            boolean rowHover = in(mouseX, mouseY, x + 2, ry - 1, MENU_W - 4, ROW_H - 2);
            boolean isSelected = target.id().equals(selectedId);
            if (isSelected) Draw.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x5000FF00);
            else if (rowHover) Draw.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x40FFFFFF);
            ItemStack rowIcon = depositIcon(target);
            if (!rowIcon.isEmpty()) Draw.item(rowIcon, x + 4, ry);
            Draw.string(this.fontRenderer, trim(target.label(), 30), x + 25, ry + 4,
                    isSelected ? 0x55FF55 : 0xFFFFFF, false);
        }
        if (total == 0) {
            Draw.string(this.fontRenderer, I18n.format("quickcraft.deposit.no_matches"), x + 8, listTop + 4, 0xFF888888, false);
        }
        if (total > MAX_VISIBLE) {
            if (depositScroll > 0) Draw.string(this.fontRenderer, "^", x + MENU_W - 11, listTop, 0xFFFFFF, false);
            if (depositScroll + MAX_VISIBLE < total) {
                Draw.string(this.fontRenderer, "v", x + MENU_W - 11, top + h - 10, 0xFFFFFF, false);
            }
        }
    }

    private ClientDepositTargets.Target depositRowAt(double mouseY) {
        List<ClientDepositTargets.Target> list = depositFiltered();
        int r = rowAt(mouseY, depositListTop() - 1, ROW_H, ROW_H - 2, Math.min(MAX_VISIBLE, list.size() - depositScroll));
        return r < 0 ? null : list.get(r + depositScroll);
    }

    private void drawDepositRowTooltip(int mouseX, int mouseY) {
        ClientDepositTargets.Target target = depositRowAt(mouseY);
        if (target == null) return;
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + target.label());
        if (target.totalSlots() >= 0) {
            lines.add(TextFormatting.GRAY + I18n.format("quickcraft.deposit.free_slots", target.freeSlots(), target.totalSlots()));
        }
        Draw.tooltip(this.fontRenderer, lines, mouseX, mouseY);
    }

    private void drawDepositTooltip(int mouseX, int mouseY) {
        ClientDepositTargets.Target selected = ClientDepositTargets.selected();
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + I18n.format("quickcraft.deposit.title"));
        lines.add(TextFormatting.GREEN + I18n.format("quickcraft.deposit.into", selected.label()));
        lines.add(TextFormatting.AQUA + I18n.format("quickcraft.deposit.hint"));
        Draw.tooltip(this.fontRenderer, lines, mouseX, mouseY);
    }

    private ItemStack depositIcon(ClientDepositTargets.Target target) {
        return target.id().equals("self") ? PlayerHeadIcon.get() : target.icon();
    }

    private boolean overDepositBox(double mouseX, double mouseY) {
        return in(mouseX, mouseY, DEP_X, DEP_Y, DEP_W, DEP_H);
    }

    private boolean overDepositMenu(double mouseX, double mouseY) {
        if (!depositMenuOpen) return false;
        int visible = Math.min(MAX_VISIBLE, depositFiltered().size());
        int h = HEADER_H + DEP_SEARCH_H + Math.max(1, visible) * ROW_H + 6;
        return in(mouseX, mouseY, DEP_X, DEP_Y + DEP_H + 2, MENU_W, h);
    }

    private void toggleDepositMenu() {
        depositMenuOpen = !depositMenuOpen;
        if (depositMenuOpen) {
            depositScroll = 0;
            depositSearch = "";
            quantityBox.setFocused(false);
            QuickCraftNetwork.requestDepositTargets();
        }
    }

    private void handleDepositRowClick(double mouseY) {
        ClientDepositTargets.Target target = depositRowAt(mouseY);
        if (target == null) return;
        ClientDepositTargets.select(target.id());
        playClick();
        depositMenuOpen = false;
        rebuild();
    }

    private void updateControlsHover(int mouseX, int mouseY) {
        boolean over = overControlsArea(mouseX, mouseY);
        if (over != controlsHovered) {
            controlsHovered = over;
            controlsAnimStart = now();
        }
        if (over && historyOpen) historyOpen = false;
    }

    private boolean overTab(double mouseX, double mouseY, int x) {
        return in(mouseX, mouseY, x, this.height - 52, TAB_W, TAB_H);
    }

    private void drawTab(int x, String label, boolean hover) {
        int y = this.height - 52;
        Draw.fill(x, y, x + TAB_W, y + TAB_H, hover ? 0xFF3A3A3A : 0xF0202020);
        Draw.outline(x, y, TAB_W, TAB_H, hover ? 0xFFAAAAAA : 0xFF555555);
        Draw.string(this.fontRenderer, label, x + (TAB_W - this.fontRenderer.getStringWidth(label)) / 2, y + 6,
                hover ? 0xFFFFFF : 0xFFCFCFCF, false);
    }

    private boolean overControlsPanelRect(double mouseX, double mouseY) {
        int h = controlsPanelHeight();
        return in(mouseX, mouseY, CT_X, this.height - 54 - h, controlsWidth(), h);
    }

    private int controlsWidth() {
        int w = Math.max(CTRL_W, this.fontRenderer.getStringWidth(I18n.format("quickcraft.legend.dimmed")) + 10);
        for (String key : LEGEND) w = Math.max(w, this.fontRenderer.getStringWidth(I18n.format(key)) + 20);
        for (String key : CONTROL_LINES) w = Math.max(w, this.fontRenderer.getStringWidth(I18n.format(key)) + 10);
        return w;
    }

    private boolean overControlsArea(double mouseX, double mouseY) {
        return overTab(mouseX, mouseY, CT_X) || (controlsHovered && overControlsPanelRect(mouseX, mouseY));
    }

    private int controlsPanelHeight() {
        return 5 + 5 * 15 + 12 + 5 + CONTROL_LINES.length * 11 + 6;
    }

    private void renderControlsPanel() {
        long elapsed = now() - controlsAnimStart;
        double p = MathHelper.clamp(elapsed / (double) CONTROLS_SLIDE, 0.0, 1.0);
        double slide = controlsHovered ? easeOut(p) : 1 - easeOut(p);
        if (slide <= 0.001) return;

        int h = controlsPanelHeight();
        int w = controlsWidth();
        int x = CT_X;
        int restBottom = this.height - 54;
        int top = restBottom - h + (int) ((1 - slide) * (h + 40));

        Draw.scissorOn(x, 0, w, restBottom);
        Draw.fill(x, top, x + w, top + h, 0xF0080808);
        Draw.outline(x, top, w, h, 0xFF555555);

        int pad = 5;
        int[] colors = {COLOR_ROOT, COLOR_HAVE, COLOR_CRAFT, COLOR_MISSING, COLOR_DISABLED};
        int y = top + pad;
        for (int i = 0; i < colors.length; i++) {
            Draw.fill(x + pad, y, x + w - pad, y + 12, colors[i]);
            Draw.string(this.fontRenderer, I18n.format(LEGEND[i]), x + pad + 5, y + 2, 0xFFFFFFFF, true);
            y += 15;
        }
        Draw.string(this.fontRenderer, I18n.format("quickcraft.legend.dimmed"), x + pad, y, 0xFF808080, false);
        y += 12;
        Draw.fill(x + pad, y, x + w - pad, y + 1, 0x40FFFFFF);
        y += 4;
        for (String line : CONTROL_LINES) {
            Draw.string(this.fontRenderer, I18n.format(line), x + pad, y, 0xFFC8C8C8, false);
            y += 11;
        }
        Draw.scissorOff();
    }

    private int historyPanelTop() {
        int visible = Math.min(MAX_VISIBLE, historyEntries.size());
        int h = HEADER_H + Math.max(1, visible) * ROW_H + 6;
        return this.height - 54 - h;
    }

    private boolean overHistoryPanel(double mouseX, double mouseY) {
        if (!historyOpen) return false;
        int top = historyPanelTop();
        return in(mouseX, mouseY, HIST_X, top, MENU_W, this.height - 54 - top);
    }

    private int historyRowAt(double mouseX, double mouseY) {
        if (mouseX < HIST_X + 2 || mouseX > HIST_X + MENU_W - 2) return -1;
        int firstRowY = historyPanelTop() + HEADER_H + 2;
        int r = rowAt(mouseY, firstRowY, ROW_H, ROW_H - 2, Math.min(MAX_VISIBLE, historyEntries.size() - historyScroll));
        return r < 0 ? -1 : r + historyScroll;
    }

    private void renderHistoryPanel(int mouseX, int mouseY) {
        int total = historyEntries.size();
        int visible = Math.min(MAX_VISIBLE, total);
        int maxScroll = Math.max(0, total - MAX_VISIBLE);
        historyScroll = MathHelper.clamp(historyScroll, 0, maxScroll);
        int x = HIST_X;
        int bottom = this.height - 54;
        int top = historyPanelTop();
        Draw.fill(x, top, x + MENU_W, bottom, 0xF0080808);
        Draw.fill(x, top, x + MENU_W, top + HEADER_H, 0xF0202020);
        Draw.string(this.fontRenderer, I18n.format("quickcraft.history.title"), x + 5, top + 3, 0xFFFFFF, false);
        int listTop = top + HEADER_H + 3;
        if (total == 0) {
            Draw.string(this.fontRenderer, I18n.format("quickcraft.history.empty"), x + 8, listTop + 4, 0xFF888888, false);
            return;
        }
        for (int r = 0; r < visible; r++) {
            int idx = r + historyScroll;
            if (idx >= total) break;
            CraftHistory.Entry entry = historyEntries.get(idx);
            ItemStack stack = entry.stack();
            int ry = listTop + r * ROW_H;
            boolean rowHover = in(mouseX, mouseY, x + 2, ry - 1, MENU_W - 4, ROW_H - 2);
            if (rowHover) Draw.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x40FFFFFF);
            Draw.item(stack, x + 4, ry - 1);
            Draw.string(this.fontRenderer, trim(stack.getDisplayName(), 24) + " x" + entry.count(),
                    x + 24, ry + 3, 0xFFFFFF, false);
        }
        if (total > MAX_VISIBLE) {
            if (historyScroll > 0) Draw.string(this.fontRenderer, "^", x + MENU_W - 11, listTop, 0xFFFFFF, false);
            if (historyScroll + MAX_VISIBLE < total) {
                Draw.string(this.fontRenderer, "v", x + MENU_W - 11, bottom - 10, 0xFFFFFF, false);
            }
        }
    }

    private static final class Placed {
        final NodeView view;
        final double cx;
        final double cy;
        final double scale;

        Placed(NodeView view, double cx, double cy, double scale) {
            this.view = view;
            this.cx = cx;
            this.cy = cy;
            this.scale = scale;
        }
    }

    private void drawTree() {
        if (layout == null) return;
        animData.clear();
        if (animate && root != null) {
            long clock = now();
            NodeView rootView = layout.views.get(root);
            if (rootView == null) return;
            computeAnim(root, rootView.x + rootView.width / 2.0, rootView.y + NodeView.HEIGHT / 2.0, clock - treeAnimStart, clock);
        }
        double left = -panX / zoom;
        double top = -panY / zoom;
        double right = (this.width - panX) / zoom;
        double bottom = (this.height - panY) / zoom;
        boolean bulge = QuickCraftConfig.hoverBulge() && hoveredView != null;

        List<Placed> shown = new ArrayList<Placed>();
        for (NodeView view : layout.ordered) {
            double[] a = animData.get(view.node);
            if (animate && (a == null || a[2] <= 0.001)) continue;
            double cx = a == null ? view.x + view.width / 2.0 : a[0];
            double cy = a == null ? view.y + NodeView.HEIGHT / 2.0 : a[1];
            double s = (a == null ? 1.0 : a[2]) * (bulge && view == hoveredView ? HOVER_BULGE : 1.0);
            double hw = view.width * s / 2.0 + 1;
            double hh = NodeView.HEIGHT * s / 2.0 + 1;
            if (cx + hw < left || cx - hw > right || cy + hh < top || cy - hh > bottom) continue;
            shown.add(new Placed(view, cx, cy, s));
        }

        Draw.beginFills();
        for (NodeView view : layout.ordered) {
            int py = view.y + NodeView.HEIGHT / 2;
            for (CraftNode child : view.node.children) {
                NodeView cv = layout.views.get(child);
                if (cv == null) continue;
                int cy = cv.y + NodeView.HEIGHT / 2;
                if (cv.x < left || view.x + view.width > right || Math.max(py, cy) < top || Math.min(py, cy) > bottom) continue;
                double[] ca = animData.get(child);
                drawEdge(view, cv, !animate ? 1.0 : ca == null ? 0.0 : ca[2]);
            }
        }
        Draw.endFills();
        eachShown(shown, this::drawNodeBox);
        if (shown.size() > MAX_DETAILED_NODES) return;
        double pixelScale = zoom * new ScaledResolution(this.mc).getScaleFactor();
        if (pixelScale >= MIN_ICON_SCALE) eachShown(shown, this::drawNodeIcons);
        if (pixelScale >= MIN_TEXT_SCALE) eachShown(shown, this::drawNodeText);
    }

    private static void eachShown(List<Placed> shown, Consumer<NodeView> draw) {
        for (Placed p : shown) {
            NodeView v = p.view;
            Draw.push();
            Draw.translate(p.cx, p.cy, 0);
            Draw.scale(p.scale, p.scale, 1.0);
            Draw.translate(-(v.x + v.width / 2.0), -(v.y + NodeView.HEIGHT / 2.0), 0);
            draw.accept(v);
            Draw.pop();
        }
    }

    private void computeAnim(CraftNode node, double parentCx, double parentCy, long elapsed, long clock) {
        NodeView v = layout.views.get(node);
        if (v == null) return;
        int depth = node.depth;
        double fcx = v.x + v.width / 2.0;
        double fcy = v.y + NodeView.HEIGHT / 2.0;
        double p = MathHelper.clamp((elapsed - depth * TREE_DEPTH_DELAY) / (double) TREE_NODE_SLIDE, 0.0, 1.0);
        double e = easeOut(p);
        double cx = parentCx + (fcx - parentCx) * e;
        double cy = parentCy + (fcy - parentCy) * e;
        animData.put(node, new double[]{cx, cy, e});
        long childElapsed = elapsed;
        if (!node.children.isEmpty() && hasEye(node)) {
            ItemKey key = ItemKey.of(node.output);
            if (peekOpen.contains(key)) {
                Long start = peekStarts.get(key);
                childElapsed = start == null ? elapsed - depth * TREE_DEPTH_DELAY : clock - start;
            }
        }
        for (CraftNode child : node.children) {
            computeAnim(child, cx, cy, childElapsed, clock);
        }
    }

    private static double easeOut(double p) {
        double inv = 1 - p;
        return 1 - inv * inv * inv;
    }

    private static double easeIn(double p) {
        return p * p * p;
    }

    private void renderSummary(int mouseX, int mouseY) {
        boolean opening = showSummary;
        long time = now();
        boolean swapping = animate && showSummary && (time - summarySwapStart) < 2 * SUMMARY_SWAP;
        long elapsed = animate ? time - summaryAnimStart : 0;

        int px = summaryPanelX();
        int top = 26;
        int bottom = this.height - 58;
        Draw.fill(px, top, px + PANEL_W, bottom, 0xF0080808);
        Draw.fill(px, top, px + PANEL_W, top + 15, 0xF0202020);
        Draw.string(this.fontRenderer, I18n.format("quickcraft.ingredients.title", summaryItems.size()), px + 6, top + 4,
                0xFFFFFF, false);

        int pinX = pinX(px);
        int pinW = pinWidth();
        int pinY = top + 2;
        boolean pinned = BookmarkOverlay.isActive();
        Draw.fill(pinX, pinY, pinX + pinW, pinY + 11, pinned ? 0xFF4A3A10 : 0x80000000);
        drawTabLabel(I18n.format("quickcraft.ingredients.pin"), pinX, pinY, pinW, pinned ? COLOR_CRAFT : 0xFFB0B0B0);

        int copyX = copyX(px);
        int copyW = copyWidth();
        boolean copyHover = overCopyButton(mouseX, mouseY);
        Draw.fill(copyX, pinY, copyX + copyW, pinY + 11, (copyMenuOpen || copyHover) ? 0xFF3A3A3A : 0x80000000);
        drawTabLabel(I18n.format("quickcraft.ingredients.copy"), copyX, pinY, copyW, 0xFFB0B0B0);

        int listTop = top + 17;
        int maxRows = Math.max(0, (bottom - listTop) / PANEL_ROW_H);
        int maxScroll = Math.max(0, summaryItems.size() - maxRows);
        summaryScroll = MathHelper.clamp(summaryScroll, 0, maxScroll);
        int visN = Math.min(maxRows, Math.max(0, summaryItems.size() - summaryScroll));
        summaryRowCount = visN;

        Draw.scissorOn(px, listTop, PANEL_W, bottom - listTop);
        if (swapping) {
            long se = time - summarySwapStart;
            int outDx = (int) (easeIn(MathHelper.clamp(se / (double) SUMMARY_SWAP, 0.0, 1.0)) * PANEL_W);
            int inDx = (int) ((1 - easeOut(MathHelper.clamp((se - SUMMARY_SWAP) / (double) SUMMARY_SWAP, 0.0, 1.0))) * PANEL_W);
            drawSummaryList(outgoingItems, px, listTop, maxRows, outgoingScroll, outDx);
            drawSummaryList(summaryItems, px, listTop, maxRows, summaryScroll, inDx);
        } else {
            if (!outgoingItems.isEmpty()) outgoingItems = Collections.emptyList();
            for (int r = 0; r < maxRows; r++) {
                int idx = r + summaryScroll;
                if (idx >= summaryItems.size()) break;
                int dx = rowOffset(opening, elapsed, r, visN);
                drawSummaryRow(summaryItems.get(idx), px, listTop + r * PANEL_ROW_H, dx);
            }
        }
        Draw.scissorOff();

        if (copyMenuOpen) {
            int dx = copyDropX();
            int dy = COPY_DROP_Y;
            int dw = copyDropWidth();
            int dh = COPY_OPTIONS.length * COPY_ROW_H + 2;
            Draw.fill(dx, dy, dx + dw, dy + dh, 0xF0080808);
            Draw.outline(dx, dy, dw, dh, 0xFF555555);
            for (int r = 0; r < COPY_OPTIONS.length; r++) {
                int ry = dy + 1 + r * COPY_ROW_H;
                boolean sel = r == copySelected;
                boolean hov = in(mouseX, mouseY, dx, ry, dw, COPY_ROW_H);
                if (sel) Draw.fill(dx + 1, ry, dx + dw - 1, ry + COPY_ROW_H, 0x5000FF00);
                else if (hov) Draw.fill(dx + 1, ry, dx + dw - 1, ry + COPY_ROW_H, 0x40FFFFFF);
                Draw.string(this.fontRenderer, I18n.format(COPY_OPTIONS[r]), dx + 6, ry + 3, sel ? 0x55FF55 : 0xFFFFFF, false);
            }
        }
    }

    private void drawTabLabel(String text, int x, int y, int w, int color) {
        int offset = (w - this.fontRenderer.getStringWidth(text)) / 2;
        Draw.string(this.fontRenderer, text, x + offset, y + 2, color, false);
    }

    private int pinWidth() {
        return Math.max(TAB_BTN_W, this.fontRenderer.getStringWidth(I18n.format("quickcraft.ingredients.pin")) + 6);
    }

    private int copyWidth() {
        return Math.max(TAB_BTN_W, this.fontRenderer.getStringWidth(I18n.format("quickcraft.ingredients.copy")) + 6);
    }

    private int pinX(int px) {
        return px + PANEL_W - 2 - pinWidth();
    }

    private int copyX(int px) {
        return pinX(px) - 2 - copyWidth();
    }

    private int copyDropWidth() {
        int w = COPY_DROP_W;
        for (String key : COPY_OPTIONS) w = Math.max(w, this.fontRenderer.getStringWidth(I18n.format(key)) + 12);
        return w;
    }

    private int summaryPx() {
        return this.width - PANEL_W - 6;
    }

    private int summaryPanelX() {
        long time = now();
        boolean swapping = animate && showSummary && (time - summarySwapStart) < 2 * SUMMARY_SWAP;
        long elapsed = animate ? time - summaryAnimStart : 0;
        long rowsSpan = (long) Math.max(0, summaryRowCount - 1) * ROW_STAGGER + ROW_SLIDE;
        double containerFrac;
        if (!animate || swapping) {
            containerFrac = 1.0;
        } else if (showSummary) {
            containerFrac = easeOut(MathHelper.clamp(elapsed / (double) SUMMARY_SLIDE, 0.0, 1.0));
        } else {
            containerFrac = 1 - easeOut(MathHelper.clamp((elapsed - rowsSpan) / (double) SUMMARY_SLIDE, 0.0, 1.0));
        }
        return summaryPx() + (int) ((1 - containerFrac) * (PANEL_W + 12));
    }

    private boolean overCopyButton(double mx, double my) {
        if (!showSummary) return false;
        return in(mx, my, copyX(summaryPx()), 28, copyWidth(), 11);
    }

    private int copyDropX() {
        return summaryPx() + PANEL_W - 4 - copyDropWidth();
    }

    private int copyRowAt(double mx, double my) {
        int dx = copyDropX();
        if (mx < dx || mx > dx + copyDropWidth()) return -1;
        return rowAt(my, COPY_DROP_Y + 1, COPY_ROW_H, COPY_ROW_H, COPY_OPTIONS.length);
    }

    private static int rowAt(double my, int firstRowY, int pitch, int span, int rows) {
        double off = my - firstRowY;
        int r = Math.max(0, (int) Math.ceil((off - span) / pitch));
        return r < rows && r * pitch <= off ? r : -1;
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    private void doCopy(int mode) {
        StringBuilder sb = new StringBuilder();
        String amount = maxMode ? I18n.format("quickcraft.max") : quantity + "x";
        sb.append(I18n.format("quickcraft.copy.header", amount, target.getDisplayName())).append('\n');
        for (Map.Entry<ItemKey, Integer> e : summaryItems) {
            int need = e.getValue();
            Integer owned = haveCounts.get(e.getKey());
            int have = owned == null ? 0 : owned;
            String name = e.getKey().toStack(1).getDisplayName();
            if (mode == 0) {
                sb.append("- ").append(need).append("x ").append(name).append('\n');
            } else if (mode == 1) {
                if (have <= 0) sb.append("- ").append(need).append("x ").append(name).append('\n');
            } else if (have < need) {
                sb.append("- ").append(I18n.format("quickcraft.copy.shortage", name, have, need, need - have)).append('\n');
            }
        }
        setClipboardString(sb.toString().trim());
        playClick();
    }

    private void drawSummaryList(List<Map.Entry<ItemKey, Integer>> items,
                                 int px, int listTop, int maxRows, int scroll, int dx) {
        for (int r = 0; r < maxRows; r++) {
            int idx = r + scroll;
            if (idx >= items.size()) break;
            drawSummaryRow(items.get(idx), px, listTop + r * PANEL_ROW_H, dx);
        }
    }

    private void drawSummaryRow(Map.Entry<ItemKey, Integer> entry, int px, int ry, int dx) {
        ItemStack stack = displayStack(entry.getKey(), entry.getKey().toStack(1));
        int need = entry.getValue();
        Integer owned = haveCounts.get(entry.getKey());
        int have = owned == null ? 0 : owned;
        Integer emcValue = emcSupplied.get(entry.getKey());
        int fromEmc = emcValue == null ? 0 : emcValue;
        int rx = px + dx;
        Draw.item(stack, rx + 4, ry + 1);
        Draw.itemDecorations(this.fontRenderer, stack, rx + 4, ry + 1);
        Draw.string(this.fontRenderer, trim(stack.getDisplayName(), 15), rx + 24, ry, 0xFFFFFF, false);
        boolean covered = have + fromEmc >= need || Boolean.TRUE.equals(summaryEmcAffordable.get(entry.getKey()));
        boolean viaEmc = have <= 0 && covered;
        int color = have >= need ? COLOR_HAVE : (covered ? COLOR_EMC : (have > 0 ? COLOR_CRAFT : COLOR_MISSING));
        Draw.string(this.fontRenderer, viaEmc ? "EMC" : have + " / " + need, rx + 24, ry + 10, color, false);
        String emcText = summaryEmcText.get(entry.getKey());
        if (emcText != null) {
            int ex = rx + PANEL_W - 6 - this.fontRenderer.getStringWidth(emcText);
            boolean affordable = summaryEmcAffordable.getOrDefault(entry.getKey(), true);
            Draw.string(this.fontRenderer, emcText, ex, ry + 10, affordable ? COLOR_EMC : COLOR_MISSING, false);
        }
    }

    private int rowOffset(boolean opening, long elapsed, int r, int visN) {
        if (!animate) return 0;
        double frac;
        if (opening) {
            frac = easeOut(MathHelper.clamp((elapsed - SUMMARY_SLIDE - (long) r * ROW_STAGGER) / (double) ROW_SLIDE, 0.0, 1.0));
        } else {
            long start = (long) (visN - 1 - r) * ROW_STAGGER;
            frac = 1 - easeOut(MathHelper.clamp((elapsed - start) / (double) ROW_SLIDE, 0.0, 1.0));
        }
        return (int) ((1 - frac) * PANEL_W);
    }

    private boolean summaryVisible() {
        if (showSummary) return true;
        if (!animate) return false;
        long elapsed = now() - summaryAnimStart;
        long total = (long) Math.max(0, summaryRowCount - 1) * ROW_STAGGER + ROW_SLIDE + SUMMARY_SLIDE;
        return elapsed < total;
    }

    private boolean overSummaryPanel(double mouseX, double mouseY) {
        return in(mouseX, mouseY, summaryPx(), 26, PANEL_W, this.height - 84);
    }

    private boolean overSummaryPin(double mouseX, double mouseY) {
        return in(mouseX, mouseY, pinX(summaryPx()), 28, pinWidth(), 11);
    }

    private int nodeWidth(CraftNode node) {
        if (node.isMobSource()) return mobNodeWidth(node);
        if (node.isHarvestSource()) return harvestNodeWidth(node);
        if (!QuickCraftConfig.sizeTabToFit()) return NodeView.WIDTH;
        String badge = recipeBadge(node);
        int badgeExtra = badge.isEmpty() ? 0 : this.fontRenderer.getStringWidth(badge) + 4;
        int nameNeeded = 30 + this.fontRenderer.getStringWidth(node.output.copy().getDisplayName()) + badgeExtra
                + (hasEye(node) ? EYE_W + 2 : 0);

        RecipeOption recipe = node.selected();
        boolean hasStationIcon = recipe == null
                ? hasOriginIcon(node)
                : !node.owned && !recipeIcon(recipe).isEmpty();
        int subNeeded = 26 + this.fontRenderer.getStringWidth(subLabel(node)) + (hasStationIcon ? 16 : 4);

        return MathHelper.clamp(Math.max(nameNeeded, subNeeded), NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private static String recipeBadge(CraftNode node) {
        if (node.alternatives.size() <= 1 || !recipeShown(node)) return "";
        return "[" + (node.selectedRecipe + 1) + "/" + node.alternatives.size() + "]";
    }

    private String subLabel(CraftNode node) {
        if (node == root) return "";
        StringBuilder sub = new StringBuilder(I18n.format(node.catalyst ? "quickcraft.node.keep" : "quickcraft.node.need",
                node.requiredCount));
        if (node.isTagChoice()) sub.append(" *").append(node.tagOptions.size());
        if (node.cyclic) sub.append(" ~");
        if (node.reference != null) sub.append(" ^");
        return sub.toString();
    }

    private int mobNodeWidth(CraftNode node) {
        int badge = node.mobSources.size() > 1 ? this.fontRenderer.getStringWidth("[9/9]") + 6 : 0;
        int max = 0;
        for (MobItemSource src : node.mobSources) {
            int nameW = this.fontRenderer.getStringWidth(src.mob.mobName);
            int labelW = this.fontRenderer.getStringWidth(mobDropLabel(src.drop));
            max = Math.max(max, Math.max(nameW, labelW));
        }
        return MathHelper.clamp(34 + max + badge, NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private int harvestNodeWidth(CraftNode node) {
        int badge = node.harvest.size() > 1 ? this.fontRenderer.getStringWidth("[9/9]") + 6 : 0;
        int max = this.fontRenderer.getStringWidth(I18n.format("quickcraft.harvest.label"));
        for (IBlockState plant : node.harvest) {
            max = Math.max(max, this.fontRenderer.getStringWidth(plant.getBlock().getLocalizedName()));
        }
        return MathHelper.clamp(34 + max + badge, NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private String mobDropLabel(DropLine drop) {
        String label = drop.rangeLabel();
        if (!drop.chanceLabel.isEmpty()) {
            String pct = drop.chanceLabel.endsWith("%")
                    ? drop.chanceLabel.substring(0, drop.chanceLabel.length() - 1)
                    : drop.chanceLabel;
            label += "  (" + pct + "%)";
        }
        if (drop.looting) label += "  " + I18n.format("quickcraft.mob.looting");
        return label;
    }

    private ItemStack stationIconFor(Station station) {
        if (detectedStations != null) {
            ItemStack source = detectedStations.sourceFor(station);
            if (!source.isEmpty()) return source;
        }
        return StationIcons.icon(station);
    }

    private boolean emcCovered(CraftNode node) {
        ItemKey key = ItemKey.of(node.output);
        if (effectiveHave(key) >= node.requiredCount) return true;
        Boolean affordable = summaryEmcAffordable.get(key);
        if (affordable != null) return affordable;
        return peekEmcCovered(node);
    }

    private boolean peekEmcCovered(CraftNode node) {
        return peekEmcCache.computeIfAbsent(node, this::computePeekEmcCovered);
    }

    private boolean computePeekEmcCovered(CraftNode node) {
        if (emcSource == null || lastEmc == null) return false;
        if (!emcSource.learned(node.output)) return false;
        long unit = emcSource.value(node.output);
        if (unit <= 0L) return false;
        return BigInteger.valueOf(unit).multiply(BigInteger.valueOf(node.requiredCount)).compareTo(lastEmc) <= 0;
    }

    private boolean isCompleted(CraftNode node) {
        if (node == root) return false;
        if (node.owned) return true;
        if (node.emcBuy) return emcCovered(node);
        if (node.isBlockedByStation()) return false;
        return node.freeStock >= node.requiredCount;
    }

    private ItemStack displayStack(CraftNode node) {
        if (node == root) return node.output.copy();
        return displayStack(ItemKey.of(node.output), node.output);
    }

    private ItemStack displayStack(ItemKey key, ItemStack fallback) {
        ItemStack sample = damageSamples.get(key);
        return (sample == null || sample.isEmpty() ? fallback : sample).copy();
    }

    private ItemStack cornerIconFor(CraftNode node) {
        if (isCompleted(node)) {
            ItemStack icon = sourceIcons.get(ItemKey.of(node.output));
            if (icon != null && !icon.isEmpty()) return icon;
            return originIcon(node);
        }
        RecipeOption recipe = node.selected();
        if (recipe == null) return originIcon(node);
        if (recipe.station() == Station.CRAFTING && recipe.fitsInventory()) return PlayerHeadIcon.get();
        return recipeIcon(recipe);
    }

    private ItemStack recipeIcon(RecipeOption recipe) {
        return recipe instanceof MachineRecipeOption ? ((MachineRecipeOption) recipe).icon() : stationIconFor(recipe.station());
    }

    private List<OriginHint> originsFor(CraftNode node) {
        if (node.selected() != null || node.isDisplayOnly()) return Collections.emptyList();
        return ItemOrigins.of(node.output);
    }

    private void primeOrigins(CraftNode node) {
        if (node == null) return;
        originsFor(node);
        for (CraftNode child : node.children) primeOrigins(child);
    }

    private boolean hasOriginIcon(CraftNode node) {
        for (OriginHint hint : originsFor(node)) {
            if (!hint.icon().isEmpty()) return true;
        }
        return false;
    }

    private ItemStack originIcon(CraftNode node) {
        List<OriginHint> hints = originsFor(node);
        int count = 0;
        for (OriginHint hint : hints) {
            if (!hint.icon().isEmpty()) count++;
        }
        if (count == 0) return ItemStack.EMPTY;
        int index = animate ? (int) ((now() / ORIGIN_CYCLE) % count) : 0;
        for (OriginHint hint : hints) {
            if (hint.icon().isEmpty()) continue;
            if (index-- == 0) return hint.icon();
        }
        return ItemStack.EMPTY;
    }

    private String originLabel(CraftNode node) {
        List<String> labels = new ArrayList<String>();
        for (OriginHint hint : originsFor(node)) {
            if (hint.label() != null && !hint.label().isEmpty()) labels.add(hint.label());
        }
        if (labels.isEmpty()) return "";
        int shown = Math.min(labels.size(), MAX_ORIGIN_LABELS);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < shown; i++) {
            if (i > 0) out.append(", ");
            out.append(labels.get(i));
        }
        if (labels.size() > shown) out.append(", ").append(I18n.format("quickcraft.more", labels.size() - shown));
        return out.toString();
    }

    private void drawNodeBox(NodeView view) {
        int border = COLOR_MOB;
        if (!view.node.isMobSource() && !view.node.isHarvestSource()) {
            NodeState state = stateFor(view.node);
            int base = colorFor(state);
            border = state != NodeState.MISSING && isDimmed(view.node) ? dim(base) : base;
        }
        Draw.fill(view.x - 1, view.y - 1, view.x + view.width + 1, view.y + NodeView.HEIGHT + 1, border);
        Draw.fill(view.x, view.y, view.x + view.width, view.y + NodeView.HEIGHT, COLOR_NODE_BG);
    }

    private void drawNodeIcons(NodeView view) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            EntityIcon.render(view.x + 1, view.y + 1, 28, NodeView.HEIGHT - 2, node.currentMob().mob.entityId);
            return;
        }
        if (node.isHarvestSource()) {
            BlockIcon.render(view.x + 1, view.y + 1, 28, NodeView.HEIGHT - 2, node.currentHarvest());
            return;
        }
        int sx = view.x;
        int sy = view.y;
        int w = view.width;

        ItemStack icon = displayStack(node);
        Draw.item(icon, sx + 5, sy + 7);
        Draw.itemDecorations(this.fontRenderer, icon, sx + 5, sy + 7);
        if (hasEye(node)) drawEye(view, sx + w - 2 - EYE_W, sy + 2);

        ItemStack stationIcon = cornerIconFor(node);
        if (!stationIcon.isEmpty()) {
            Draw.push();
            Draw.translate(sx + w - 14, sy + NodeView.HEIGHT - 14, 0);
            Draw.scale(0.72, 0.72, 1.0);
            Draw.item(stationIcon, 0, 0);
            Draw.pop();
        }
    }

    private void drawNodeText(NodeView view) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            MobItemSource src = node.currentMob();
            drawSourceText(view, node.mobSources.size(), src.mob.mobName, mobDropLabel(src.drop));
            return;
        }
        if (node.isHarvestSource()) {
            drawSourceText(view, node.harvest.size(), node.currentHarvest().getBlock().getLocalizedName(),
                    I18n.format("quickcraft.harvest.label"));
            return;
        }
        int sx = view.x;
        int sy = view.y;
        int w = view.width;

        NodeState state = stateFor(node);
        boolean dimmed = state != NodeState.MISSING && isDimmed(node);
        String badge = recipeBadge(node);
        int nameWidth = w - 30;
        int textRight = sx + w - 4;
        if (hasEye(node)) {
            textRight -= EYE_W + 2;
            nameWidth -= EYE_W + 2;
        }
        if (!badge.isEmpty()) {
            int badgeWidth = this.fontRenderer.getStringWidth(badge);
            Draw.string(this.fontRenderer, badge, textRight - badgeWidth, sy + 5, COLOR_CRAFT, false);
            nameWidth -= badgeWidth + 4;
        }
        String name = Draw.ellipsize(this.fontRenderer, displayStack(node).getDisplayName(), nameWidth);
        int nameColor = (state == NodeState.DISABLED || dimmed) ? 0xFF9A9A9A : 0xFFFFFF;
        Draw.string(this.fontRenderer, name, sx + 26, sy + 5, nameColor, false);

        int subWidth = cornerIconFor(node).isEmpty() ? w - 30 : w - 42;
        String subText = Draw.trimToWidth(this.fontRenderer, subLabel(node), subWidth);
        Draw.string(this.fontRenderer, subText, sx + 26, sy + 17, 0xB0B0B0, false);
    }

    private void drawEye(NodeView view, int x, int y) {
        if (eyeHovered && view == hoveredView) Draw.fill(x - 1, y - 1, x + EYE_W + 1, y + EYE_H + 1, 0x40FFFFFF);
        boolean open = peekOpen.contains(ItemKey.of(view.node.output));
        Draw.texture(open ? HIDE_TREE : VIEW_TREE, x, y, EYE_W, EYE_H);
    }

    private void drawSourceText(NodeView view, int count, String title, String label) {
        int sx = view.x;
        int sy = view.y;
        int w = view.width;

        int textX = sx + 32;
        int textRight = sx + w - 4;
        if (count > 1) {
            String badge = "[" + (Math.floorMod(view.node.mobIndex, count) + 1) + "/" + count + "]";
            int bw = this.fontRenderer.getStringWidth(badge);
            Draw.string(this.fontRenderer, badge, textRight - bw, sy + 5, COLOR_MOB, false);
            textRight -= bw + 4;
        }
        String name = Draw.ellipsize(this.fontRenderer, title, Math.max(0, textRight - textX));
        Draw.string(this.fontRenderer, name, textX, sy + 5, 0xFFFFFF, false);
        String sub = Draw.trimToWidth(this.fontRenderer, label, Math.max(0, sx + w - 4 - textX));
        Draw.string(this.fontRenderer, sub, textX, sy + 17, 0xB0B0B0, false);
    }

    private void drawEdge(NodeView parent, NodeView child, double alpha) {
        if (child == null || alpha <= 0.001) return;
        int a = MathHelper.clamp((int) (alpha * 255), 0, 255);
        int color = (a << 24) | (COLOR_EDGE & 0x00FFFFFF);
        int px = parent.x + parent.width;
        int py = parent.y + NodeView.HEIGHT / 2;
        int cx = child.x;
        int cy = child.y + NodeView.HEIGHT / 2;
        int midX = cx - TreeLayout.H_GAP / 2;
        if (parent.node.isMachine() && !child.node.isDisplayOnly()) {
            dashedH(px, midX, py, color);
            dashedV(midX, py, cy, color);
            dashedH(midX, cx, cy, color);
            return;
        }
        Draw.hLine(px, midX, py, color);
        Draw.vLine(midX, py, cy, color);
        Draw.hLine(midX, cx, cy, color);
    }

    private static void dashedH(int x1, int x2, int y, int color) {
        int end = Math.max(x1, x2);
        for (int x = Math.min(x1, x2); x <= end; x += 4) Draw.hLine(x, Math.min(x + 1, end), y, color);
    }

    private static void dashedV(int x, int y1, int y2, int color) {
        int end = Math.max(y1, y2);
        for (int y = Math.min(y1, y2); y <= end; y += 4) Draw.vLine(x, y, Math.min(y + 1, end), color);
    }

    private void drawTooltip(NodeView view, int mouseX, int mouseY) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            drawMobTooltip(node, mouseX, mouseY);
            return;
        }
        if (node.isHarvestSource()) {
            drawHarvestTooltip(node, mouseX, mouseY);
            return;
        }
        List<String> lines = new ArrayList<String>();
        lines.add(node.output.copy().getDisplayName());
        if (node == root) {
            lines.add(TextFormatting.BLUE + I18n.format("quickcraft.tooltip.end_result"));
        }
        Integer ownedValue = haveCounts.get(ItemKey.of(node.output));
        int have = ownedValue == null ? 0 : ownedValue;
        Integer emcValue = emcSupplied.get(ItemKey.of(node.output));
        int fromEmc = emcValue == null ? 0 : emcValue;
        String required = String.valueOf(node.requiredCount);
        String requiredStacks = stackBreakdown(node.requiredCount, node.output.getMaxStackSize());
        if (!requiredStacks.isEmpty()) required += " " + requiredStacks;
        lines.add(TextFormatting.GRAY + I18n.format("quickcraft.tooltip.required", required));
        String availLine = I18n.format("quickcraft.tooltip.available", have);
        if (fromEmc > 0) availLine += " " + I18n.format("quickcraft.tooltip.from_emc", fromEmc);
        if (node != root && node.freeStock < have) availLine += " " + I18n.format("quickcraft.tooltip.free_after", node.freeStock);
        lines.add(TextFormatting.GRAY + availLine);
        if (node.catalyst) lines.add(TextFormatting.GOLD + I18n.format("quickcraft.tooltip.catalyst"));
        ItemStack wear = displayStack(node);
        if (wear.isItemDamaged()) {
            int left = wear.getMaxDamage() - wear.getItemDamage();
            lines.add(TextFormatting.GRAY + I18n.format("item.durability", left, wear.getMaxDamage()));
        }
        if (isCompleted(node)) {
            String from;
            if (have < node.requiredCount && fromEmc > 0) {
                from = "EMC";
            } else {
                ItemStack src = sourceIcons.get(ItemKey.of(node.output));
                from = (src != null && !src.isEmpty()) ? src.getDisplayName() : I18n.format("quickcraft.deposit.your_inventory");
            }
            lines.add(TextFormatting.GREEN + I18n.format("quickcraft.tooltip.using", from));
        }
        if (node.isBlockedByStation()) {
            lines.add(TextFormatting.RED + I18n.format("quickcraft.tooltip.needs_station", StationIcons.name(node.requiredStation())));
        }
        if (node.isTagChoice()) {
            lines.add(TextFormatting.AQUA + I18n.format("quickcraft.tooltip.accepts"));
            int shown = 0;
            for (ItemStack option : node.tagOptions) {
                if (shown++ >= 8) {
                    lines.add(TextFormatting.DARK_GRAY + "   ... " + I18n.format("quickcraft.more", node.tagOptions.size() - 8));
                    break;
                }
                boolean current = option.getItem() == node.output.getItem()
                        && option.getMetadata() == node.output.getMetadata();
                Integer ownedOption = haveCounts.get(ItemKey.of(option));
                int owned = ownedOption == null ? 0 : ownedOption;
                TextFormatting fmt = current ? TextFormatting.WHITE
                        : (owned > 0 ? TextFormatting.GREEN : TextFormatting.GRAY);
                String prefix = current ? " > " : "    ";
                String suffix = owned > 0 ? " (" + owned + ")" : "";
                lines.add(fmt + prefix + option.getDisplayName() + suffix);
            }
        }
        if (node.emcBuy) {
            long unit = emcSource == null ? 0L : emcSource.value(node.output);
            String bought = unit > 0L
                    ? I18n.format("quickcraft.tooltip.bought_emc_each", ProjectEClient.format(BigInteger.valueOf(unit)))
                    : I18n.format("quickcraft.tooltip.bought_emc");
            lines.add(TextFormatting.AQUA + bought);
            if (!isCompleted(node)) lines.add(TextFormatting.RED + I18n.format("quickcraft.tooltip.not_enough_emc"));
        }
        if (node.reference != null) {
            lines.add(TextFormatting.DARK_AQUA + I18n.format("quickcraft.tooltip.reference"));
        }
        if (node.truncated) {
            lines.add(TextFormatting.RED + I18n.format("quickcraft.tree_limit"));
        }
        if (node.isCraftable()) {
            RecipeOption selected = node.selected();
            if (selected != null) {
                lines.add(TextFormatting.DARK_GRAY + I18n.format("quickcraft.tooltip.recipe", selected.id()));
                lines.add(TextFormatting.DARK_GRAY + I18n.format("quickcraft.tooltip.yields", node.resultPerCraft,
                        selected instanceof MachineRecipeOption
                                ? ((MachineRecipeOption) selected).label() : StationIcons.name(selected.station())));
            } else {
                lines.add(TextFormatting.YELLOW + I18n.format("quickcraft.tooltip.manual"));
            }
            if (node.alternatives.size() > 1) {
                lines.add(TextFormatting.AQUA + I18n.format("quickcraft.tooltip.swap", node.alternatives.size()));
            }
            if (hasEye(node)) {
                lines.add(TextFormatting.AQUA + I18n.format("quickcraft.tooltip.eye"));
            } else if (node != root && !node.truncated && node.reference == null && !node.emcBuy) {
                boolean expanded = recipeShown(node);
                lines.add(TextFormatting.AQUA + I18n.format(expanded
                        ? "quickcraft.tooltip.hide_recipe"
                        : "quickcraft.tooltip.reveal_recipe"));
            }
        } else {
            lines.add(TextFormatting.DARK_GRAY + I18n.format("quickcraft.tooltip.base"));
            String origins = originLabel(node);
            if (!origins.isEmpty()) lines.add(TextFormatting.GRAY + I18n.format("quickcraft.tooltip.made_in", origins));
        }
        if (node.isMachine() && !node.owned && QuickCraftConfig.collectOnFailedCraft()) {
            lines.add(TextFormatting.GRAY + I18n.format("quickcraft.tooltip.machine_inputs"));
        }
        if (!ItemKey.of(node.output).equals(ItemKey.of(target))) {
            lines.add(TextFormatting.AQUA + I18n.format("quickcraft.tooltip.view_tree"));
        }
        Draw.tooltip(this.fontRenderer, lines, mouseX, mouseY);
    }

    private void drawHarvestTooltip(CraftNode node, int mouseX, int mouseY) {
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + node.currentHarvest().getBlock().getLocalizedName());
        lines.add(TextFormatting.GRAY + I18n.format("quickcraft.harvest.tooltip", node.output.copy().getDisplayName()));
        if (node.harvest.size() > 1) {
            lines.add(TextFormatting.AQUA + I18n.format("quickcraft.harvest.next", node.harvest.size()));
        }
        Draw.tooltip(this.fontRenderer, lines, mouseX, mouseY);
    }

    private void drawMobTooltip(CraftNode node, int mouseX, int mouseY) {
        MobItemSource src = node.currentMob();
        MobDropInfo mob = src.mob;
        List<String> lines = new ArrayList<String>();
        lines.add(TextFormatting.WHITE + mob.mobName);
        lines.add(TextFormatting.GRAY + I18n.format("quickcraft.mob.drops", node.output.copy().getDisplayName(), mobDropLabel(src.drop)));
        if (!mob.biomes.isEmpty()) {
            List<String> shownBiomes = mob.biomes.size() > 6 ? mob.biomes.subList(0, 6) : mob.biomes;
            StringBuilder biomes = new StringBuilder();
            for (int i = 0; i < shownBiomes.size(); i++) {
                if (i > 0) biomes.append(", ");
                biomes.append(shownBiomes.get(i));
            }
            if (mob.biomes.size() > 6) biomes.append(", ...");
            lines.add(TextFormatting.GRAY + I18n.format("quickcraft.mob.biomes", biomes.toString()));
        }
        if (mob.lightLevel != null && !mob.lightLevel.isEmpty()) {
            lines.add(TextFormatting.GRAY + mob.lightLevel);
        }
        if (mob.exp != null && !mob.exp.isEmpty()) {
            lines.add(TextFormatting.GRAY + I18n.format("quickcraft.mob.experience", mob.exp));
        }
        lines.add(TextFormatting.AQUA + I18n.format("quickcraft.mob.all_drops"));
        int shown = 0;
        for (DropLine drop : mob.drops) {
            if (shown++ >= 12) {
                lines.add(TextFormatting.DARK_GRAY + "   ... " + I18n.format("quickcraft.more", mob.drops.size() - 12));
                break;
            }
            lines.add(TextFormatting.DARK_GRAY + "  " + drop.item.getDisplayName() + "  " + mobDropLabel(drop));
        }
        if (node.mobSources.size() > 1) {
            lines.add(TextFormatting.AQUA + I18n.format("quickcraft.mob.next", node.mobSources.size()));
        }
        Draw.tooltip(this.fontRenderer, lines, mouseX, mouseY);
    }

    private enum NodeState { ROOT, DISABLED, HAVE, EMC, MISSING, CRAFT }

    private NodeState stateFor(CraftNode node) {
        if (node == root) return NodeState.ROOT;
        if (!node.craftReachable) return NodeState.DISABLED;
        if (node.owned) return NodeState.HAVE;
        if (node.emcBuy) return emcCovered(node) ? NodeState.EMC : NodeState.MISSING;
        if (node.freeStock >= node.requiredCount) return NodeState.HAVE;
        if (node.selected() == null || node.truncated || node.isMachine()) return NodeState.MISSING;
        return NodeState.CRAFT;
    }

    private int colorFor(NodeState state) {
        switch (state) {
            case ROOT:
                return COLOR_ROOT;
            case DISABLED:
                return COLOR_DISABLED;
            case HAVE:
                return COLOR_HAVE;
            case EMC:
                return COLOR_EMC;
            case MISSING:
                return COLOR_MISSING;
            default:
                return COLOR_CRAFT;
        }
    }

    private boolean isDimmed(CraftNode node) {
        return node != root && node.craftReachable && !achievable(node);
    }

    private static int dim(int argb) {
        int a = argb >>> 24;
        int r = (int) (((argb >> 16) & 0xFF) * 0.42);
        int g = (int) (((argb >> 8) & 0xFF) * 0.42);
        int b = (int) ((argb & 0xFF) * 0.42);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    private boolean achievable(CraftNode node) {
        Boolean cached = achievableCache.get(node);
        if (cached != null) return cached;
        achievableCache.put(node, Boolean.TRUE);
        boolean result = computeAchievable(node);
        achievableCache.put(node, result);
        return result;
    }

    private boolean computeAchievable(CraftNode node) {
        if (node.owned) return true;
        if (node.emcBuy) return emcCovered(node);
        if (node.reference != null) return achievable(node.reference);
        if (node.freeStock >= node.requiredCount) return true;
        if (!node.fitsStation) return false;
        if (node.selected() == null || node.children.isEmpty()) return false;
        for (CraftNode child : node.children) {
            if (!achievable(child)) return false;
        }
        return true;
    }

    private NodeView nodeAt(double mouseX, double mouseY) {
        if (layout == null) return null;
        double wx = (mouseX - panX) / zoom;
        double wy = (mouseY - panY) / zoom;
        for (NodeView view : layout.ordered) {
            if (in(wx, wy, view.x, view.y, view.width, NodeView.HEIGHT)) return view;
        }
        return null;
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (depositMenuOpen) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                depositMenuOpen = false;
                return;
            }
            if (keyCode == Keyboard.KEY_BACK) {
                if (!depositSearch.isEmpty()) depositSearch = depositSearch.substring(0, depositSearch.length() - 1);
                depositScroll = 0;
                return;
            }
            if (typedChar >= ' ' && typedChar != 167) {
                depositSearch += typedChar;
                depositScroll = 0;
                return;
            }
        }
        if (copyMenuOpen) {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                copyMenuOpen = false;
                return;
            }
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                copySelected = Math.floorMod(copySelected + dir, COPY_OPTIONS.length);
                return;
            }
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                doCopy(copySelected);
                copyMenuOpen = false;
                return;
            }
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            close();
            return;
        }

        boolean typing = quantityBox.isFocused();
        if (!typing && hoveringStationName && missingStation != null) {
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                int count = StationProviders.icons(missingStation).size();
                if (count > 0) stationSelectedIndex = Math.floorMod(stationSelectedIndex + dir, count);
                return;
            }
        }
        if (!typing && hoveredView != null && hoveredView.node.isTagChoice()) {
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                cycleTagOption(hoveredView.node, dir);
                return;
            }
        }
        if (!typing && hoveredView != null && QuickCraftIntegrations.canShowRecipes()) {
            if (QuickCraftKeys.matches(QuickCraftKeys.SHOW_RECIPE, keyCode)) {
                QuickCraftIntegrations.showRecipe(hoveredView.node.output);
                return;
            }
            if (QuickCraftKeys.matches(QuickCraftKeys.SHOW_USES, keyCode)) {
                QuickCraftIntegrations.showUses(hoveredView.node.output);
                return;
            }
        }

        if (quantityBox.textboxKeyTyped(typedChar, keyCode)) return;
        super.keyTyped(typedChar, keyCode);
    }

    private static int tagDirection(int keyCode) {
        if (keyCode == Keyboard.KEY_W || keyCode == Keyboard.KEY_UP) return -1;
        if (keyCode == Keyboard.KEY_S || keyCode == Keyboard.KEY_DOWN) return 1;
        return 0;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0 && overDepositBox(mouseX, mouseY)) {
            toggleDepositMenu();
            playClick();
            return;
        }
        if (depositMenuOpen && mouseButton == 0) {
            if (overDepositMenu(mouseX, mouseY)) {
                handleDepositRowClick(mouseY);
                return;
            }
            depositMenuOpen = false;
        }
        if (mouseButton == 0 && overControlsArea(mouseX, mouseY)) {
            return;
        }
        if (mouseButton == 0 && overTab(mouseX, mouseY, HIST_X)) {
            historyOpen = !historyOpen;
            if (historyOpen) {
                historyEntries = CraftHistory.entries();
                historyScroll = 0;
            }
            playClick();
            return;
        }
        if (historyOpen && mouseButton == 0) {
            if (overHistoryPanel(mouseX, mouseY)) {
                int idx = historyRowAt(mouseX, mouseY);
                if (idx >= 0) {
                    ItemStack chosen = historyEntries.get(idx).stack().copy();
                    historyOpen = false;
                    playClick();
                    retarget(chosen, true);
                }
                return;
            }
            historyOpen = false;
        }
        if (mouseButton == 0 && BookmarkOverlay.handleClick(this.width, this.height, mouseX, mouseY)) {
            playClick();
            return;
        }
        if (mouseButton == 0 && BookmarkOverlay.isActive()
                && BookmarkOverlay.overHeaderDragZone(this.width, this.height, mouseX, mouseY)) {
            double[] origin = BookmarkOverlay.origin(this.width, this.height);
            bmGrabX = mouseX - origin[0];
            bmGrabY = mouseY - origin[1];
            bookmarkDragging = true;
            return;
        }
        if (mouseButton == 0 && overCopyButton(mouseX, mouseY)) {
            copyMenuOpen = !copyMenuOpen;
            if (copyMenuOpen) copySelected = 0;
            playClick();
            return;
        }
        if (mouseButton == 0 && copyMenuOpen) {
            int row = copyRowAt(mouseX, mouseY);
            if (row >= 0) {
                doCopy(row);
                copyMenuOpen = false;
                return;
            }
            copyMenuOpen = false;
        }
        if (mouseButton == 0 && showSummary && overSummaryPin(mouseX, mouseY)) {
            BookmarkOverlay.set(summaryItems);
            playClick();
            return;
        }

        quantityBox.mouseClicked(mouseX, mouseY, mouseButton);
        super.mouseClicked(mouseX, mouseY, mouseButton);

        if (showSummary && overSummaryPanel(mouseX, mouseY)) return;
        if (overButtons(mouseX, mouseY)) return;

        NodeView view = nodeAt(mouseX, mouseY);
        if (view != null) {
            if (mouseButton == 0 && hasEye(view.node) && overEye(view, mouseX, mouseY)) {
                togglePeek(view.node);
                return;
            }
            handleNodeClick(view.node, mouseButton);
            return;
        }
        if (mouseButton == 0) {
            panning = true;
            lastDragX = mouseX;
            lastDragY = mouseY;
        }
    }

    private boolean overButtons(int mouseX, int mouseY) {
        for (GuiButton button : this.buttonList) {
            if (button.visible && mouseX >= button.x && mouseY >= button.y
                    && mouseX < button.x + button.width && mouseY < button.y + button.height) {
                return true;
            }
        }
        return quantityBox.getVisible() && in(mouseX, mouseY, this.width - 146, 4, 46, 16);
    }

    private void handleNodeClick(CraftNode node, int button) {
        if (isAltKeyDown() && (button == 0 || button == 1) && QuickCraftIntegrations.canShowRecipes()) {
            if (button == 0) QuickCraftIntegrations.showRecipe(node.output);
            else QuickCraftIntegrations.showUses(node.output);
            return;
        }
        if (node.isHarvestSource()) {
            if (button == 0 && node.harvest.size() > 1) {
                node.mobIndex = Math.floorMod(node.mobIndex + 1, node.harvest.size());
                harvestSelection.put(ItemKey.of(node.output), node.mobIndex);
                playClick();
            }
            return;
        }
        if (node.isMobSource()) {
            if (button == 0 && node.mobSources.size() > 1) {
                node.mobIndex = Math.floorMod(node.mobIndex + 1, node.mobSources.size());
                mobSelection.put(ItemKey.of(node.output), node.mobIndex);
                playClick();
            }
            return;
        }
        ItemKey key = ItemKey.of(node.output);
        if (button == 2) {
            if (!key.equals(ItemKey.of(target))) {
                playClick();
                retarget(node.output.copy(), true);
            }
            return;
        }
        if (isCtrlKeyDown()) {
            boolean changed = overrides.remove(key) != null;
            RecipePreferences.clearRecipe(key);
            if (!node.tagSignature.isEmpty()) {
                if (ingredientChoices.remove(node.tagSignature) != null) changed = true;
                RecipePreferences.clearIngredient(node.tagSignature);
            }
            if (changed) {
                playClick();
                rebuild();
            }
            return;
        }
        if (button == 1) {
            if (node == root || !node.isCraftable()) return;
            boolean expanded = recipeShown(node);
            ResourceLocation choice;
            if (expanded) {
                choice = TreeBuilder.MANUAL;
            } else {
                choice = node.alternatives.get(Math.max(0, node.autoRecipe)).id();
            }
            overrides.put(key, choice);
            RecipePreferences.setRecipe(key, choice);
            playClick();
            rebuild();
            return;
        }
        if (button == 0 && node.alternatives.size() > 1) {
            int next = (node.selectedRecipe + 1) % node.alternatives.size();
            ResourceLocation chosen = node.alternatives.get(next).id();
            overrides.put(key, chosen);
            RecipePreferences.setRecipe(key, chosen);
            playClick();
            rebuild();
        }
    }

    private void cycleTagOption(CraftNode node, int direction) {
        List<ItemStack> options = node.tagOptions;
        if (options.size() <= 1) return;
        int current = 0;
        for (int i = 0; i < options.size(); i++) {
            if (options.get(i).getItem() == node.output.getItem()
                    && options.get(i).getMetadata() == node.output.getMetadata()) {
                current = i;
                break;
            }
        }
        int next = Math.floorMod(current + direction, options.size());
        Item chosen = options.get(next).getItem();
        ingredientChoices.put(node.tagSignature, chosen);
        RecipePreferences.setIngredient(node.tagSignature, chosen);
        playClick();
        rebuild();
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int clickedMouseButton, long timeSinceLastClick) {
        if (bookmarkDragging && clickedMouseButton == 0) {
            BookmarkOverlay.setOrigin(this.width, this.height, mouseX - bmGrabX, mouseY - bmGrabY);
            return;
        }
        if (panning && clickedMouseButton == 0) {
            panX += mouseX - lastDragX;
            panY += mouseY - lastDragY;
            lastDragX = mouseX;
            lastDragY = mouseY;
            return;
        }
        super.mouseClickMove(mouseX, mouseY, clickedMouseButton, timeSinceLastClick);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (state == 0) {
            panning = false;
            bookmarkDragging = false;
        }
        super.mouseReleased(mouseX, mouseY, state);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel == 0) return;

        int mouseX = Mouse.getEventX() * this.width / this.mc.displayWidth;
        int mouseY = this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1;
        int delta = Integer.signum(wheel);

        if (depositMenuOpen && overDepositMenu(mouseX, mouseY)) {
            depositScroll = Math.max(0, depositScroll - delta);
            return;
        }
        if (controlsHovered && overControlsPanelRect(mouseX, mouseY)) {
            return;
        }
        if (historyOpen && overHistoryPanel(mouseX, mouseY)) {
            historyScroll = Math.max(0, historyScroll - delta);
            return;
        }
        if (BookmarkOverlay.isActive() && BookmarkOverlay.overPanel(this.width, this.height, mouseX, mouseY)) {
            BookmarkOverlay.scroll(-delta);
            return;
        }
        if (showSummary && overSummaryPanel(mouseX, mouseY)) {
            summaryScroll = Math.max(0, summaryScroll - delta);
            return;
        }
        double previous = zoom;
        double factor = delta > 0 ? 1.1 : 1.0 / 1.1;
        zoom = MathHelper.clamp(zoom * factor, MIN_ZOOM, MAX_ZOOM);
        if (zoom != previous) {
            double treeX = (mouseX - panX) / previous;
            double treeY = (mouseY - panY) / previous;
            panX = mouseX - treeX * zoom;
            panY = mouseY - treeY * zoom;
        }
    }

    private void onConfirm() {
        if (QuickCraftConfig.creativeBypass() && this.mc.player != null
                && this.mc.player.capabilities.isCreativeMode) {
            sendCraft(CraftPlanner.creativeQuantity(target, quantity), quantity);
            return;
        }
        if (maxMode) {
            onCraftMax();
            return;
        }
        sendCraft(quantity, quantity);
    }

    private void onCraftMax() {
        int count = maxCraftable();
        if (count <= 0 || !QuickCraftConfig.maxCraftWarning()) {
            sendCraft(count, CraftPlanner.MAX_QUANTITY);
            return;
        }
        pendingMax = count;
        this.mc.displayGuiScreen(new GuiYesNo(this, I18n.format("quickcraft.screen.craft_max"),
                I18n.format("quickcraft.max_warning", count, target.copy().getDisplayName()), MAX_WARNING_ID));
    }

    @Override
    public void confirmClicked(boolean result, int id) {
        if (id != MAX_WARNING_ID) {
            super.confirmClicked(result, id);
            return;
        }
        if (result) sendCraft(pendingMax, CraftPlanner.MAX_QUANTITY);
        else this.mc.displayGuiScreen(this);
    }

    private static String stackBreakdown(int amount, int stackSize) {
        if (stackSize <= 1 || amount <= stackSize) return "";
        int stacks = amount / stackSize;
        int remainder = amount % stackSize;
        if (remainder == 0) return stacks + "(" + stackSize + ")";
        return stacks + "(" + stackSize + ") + " + remainder;
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "...";
    }
}
