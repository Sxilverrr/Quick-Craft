package com.sxilverr.quickcraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.sxilverr.quickcraft.integration.jer.JerIntegration;
import com.sxilverr.quickcraft.network.QuickCraftNetwork;
import com.sxilverr.quickcraft.craft.EmcFormat;
import com.sxilverr.quickcraft.platform.Services;
import com.mojang.blaze3d.systems.RenderSystem;
import com.sxilverr.quickcraft.config.QuickCraftClientConfig;
import com.sxilverr.quickcraft.config.QuickCraftConfig;
import com.sxilverr.quickcraft.crafting.Availability;
import com.sxilverr.quickcraft.crafting.CraftNode;
import com.sxilverr.quickcraft.integration.jer.DropLine;
import com.sxilverr.quickcraft.integration.jer.MobDropInfo;
import com.sxilverr.quickcraft.integration.jer.MobItemSource;
import com.sxilverr.quickcraft.craft.CraftPlanner;
import com.sxilverr.quickcraft.craft.EmcSource;
import com.sxilverr.quickcraft.craft.VirtualPool;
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
import net.minecraft.ChatFormatting;
import net.minecraft.util.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import com.sxilverr.quickcraft.integration.OriginHint;
import com.sxilverr.quickcraft.integration.QuickCraftIntegrations;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

import java.math.BigInteger;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;

public class QuickCraftScreen extends Screen {
    private final int COLOR_HAVE = QuickCraftClientConfig.colorAvailable();
    private final int COLOR_CRAFT = QuickCraftClientConfig.colorCrafted();
    private final int COLOR_MISSING = QuickCraftClientConfig.colorMissing();
    private final int COLOR_DISABLED = QuickCraftClientConfig.colorNoStation();
    private final int COLOR_ROOT = QuickCraftClientConfig.colorTarget();
    private final int COLOR_NODE_BG = QuickCraftClientConfig.colorNodeBackground();
    private final int COLOR_EDGE = QuickCraftClientConfig.colorLines();
    private static final int COLOR_BAR = 0xF0080808;
    private static final double MIN_ZOOM = 0.1;
    private static final double MAX_ZOOM = 2.5;
    private static final int PANEL_W = 174;
    private static final int PANEL_ROW_H = 20;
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
    private static final Identifier VIEW_TREE = Identifier.fromNamespaceAndPath("quickcraft", "textures/gui/view_tree.png");
    private static final Identifier HIDE_TREE = Identifier.fromNamespaceAndPath("quickcraft", "textures/gui/hide_tree.png");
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

    private ItemStack target;
    private int quantity;
    private final Map<ItemKey, Integer> mobSelection = new HashMap<>();
    private final Map<ItemKey, Integer> harvestSelection = new HashMap<>();
    private final Map<ItemKey, Identifier> overrides = new HashMap<>();
    private final Map<String, Item> ingredientChoices = new HashMap<>();
    private final Map<ItemKey, Integer> haveCounts = new HashMap<>();
    private final Map<ItemKey, ItemStack> sourceIcons = new HashMap<>();
    private final Map<ItemKey, ItemStack> damageSamples = new HashMap<>();

    private TreeBuilder builder;
    private CraftNode root;
    private TreeLayout layout;

    private double panX;
    private double panY;
    private double zoom = 1.0;
    private boolean panning;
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
    private List<Map.Entry<ItemKey, Integer>> summaryItems = List.of();
    private List<Map.Entry<ItemKey, Integer>> outgoingItems = List.of();
    private int outgoingScroll;
    private long summarySwapStart;

    private boolean animate;
    private long treeAnimStart;
    private long summaryAnimStart;
    private int summaryRowCount;
    private final Map<CraftNode, double[]> animData = new IdentityHashMap<>();
    private final Map<CraftNode, Boolean> achievableCache = new IdentityHashMap<>();
    private final Map<CraftNode, Boolean> peekEmcCache = new IdentityHashMap<>();
    private int maxCraftableCache = -1;

    private boolean bookmarkDragging;
    private double bmGrabX;
    private double bmGrabY;

    private EditBox quantityBox;

    private final Deque<ItemStack> history = new ArrayDeque<>();

    private boolean showMobs;
    private Button showMobsButton;
    private Button minusButton;
    private Button plusButton;
    private Button craftMaxButton;
    private String emcTotalText;
    private String emcCostText;
    private boolean emcAffordable = true;
    private BigInteger lastEmc;
    private BigInteger emcRequired = BigInteger.ZERO;
    private boolean planFull;
    private int emcPollTicks;
    private static final int EMC_POLL_TICKS = 20;
    private final Map<ItemKey, Integer> emcSupplied = new HashMap<>();
    private EmcSource emcSource;
    private final Map<ItemKey, String> summaryEmcText = new HashMap<>();
    private final Map<ItemKey, Boolean> summaryEmcAffordable = new HashMap<>();
    private static final BigInteger EMC_UNLIMITED = BigInteger.ONE.shiftLeft(96);
    private boolean historyOpen;
    private int historyScroll;
    private List<CraftHistory.Entry> historyEntries = List.of();
    private final Set<ItemKey> peekOpen = new HashSet<>();
    private final Map<ItemKey, Long> peekStarts = new HashMap<>();
    private boolean eyeHovered;

    public QuickCraftScreen(ItemStack target, int quantity) {
        super(Component.literal("Quick Craft"));
        this.target = target.copy();
        this.quantity = Math.max(1, quantity);
    }

    @Override
    public void onClose() {
        if (!history.isEmpty()) {
            retarget(history.pop(), false);
        } else {
            QuickCraftClient.setScreen(null);
        }
    }

    private void sendCraft(int recorded, int requested) {
        CraftHistory.record(target, recorded);
        Set<MachineRecipeOption> machines = new LinkedHashSet<>();
        collectMachines(root, machines);
        QuickCraftNetwork.sendCraftRequest(target, requested, overrides, ingredientChoices, ClientDepositTargets.selectedId(), List.copyOf(machines));
        QuickCraftClient.setScreen(null);
    }

    private static void collectMachines(CraftNode node, Set<MachineRecipeOption> out) {
        if (node.selected() instanceof MachineRecipeOption machine) out.add(machine);
        for (CraftNode child : node.children) collectMachines(child, out);
    }

    private void retarget(ItemStack newTarget, boolean pushHistory) {
        if (pushHistory) history.push(target.copy());
        if (animate && showSummary) {
            outgoingItems = summaryItems;
            outgoingScroll = summaryScroll;
            summarySwapStart = Util.getMillis();
        }
        target = newTarget.copy();
        quantity = 1;
        baseQuantity = 1;
        maxMode = false;
        summaryScroll = 0;
        hoveredView = null;
        panning = false;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        RecipeResolver resolver = ClientRecipeCache.get(level);
        builder = new TreeBuilder(resolver, QuickCraftConfig.preferredItems(),
                QuickCraftConfig.maxTreeDepth(), QuickCraftConfig.maxTreeNodes());
        builder.setMachines(stack -> ItemOrigins.recipes(ClientRecipeCache.recipes(), level, stack));

        overrides.clear();
        overrides.putAll(RecipePreferences.recipeOverrides());
        ingredientChoices.clear();
        ingredientChoices.putAll(RecipePreferences.ingredientChoices());

        quantityBox = new EditBox(this.font, this.width - 146, 4, 46, 16, Component.translatable("quickcraft.screen.quantity"));
        quantityBox.setValue(String.valueOf(quantity));
        quantityBox.setResponder(this::onQuantityChanged);
        addRenderableWidget(quantityBox);

        minusButton = Button.builder(Component.literal("-"), b -> stepQuantity(-1))
                .bounds(this.width - 164, 4, 16, 16).build();
        addRenderableWidget(minusButton);
        plusButton = Button.builder(Component.literal("+"), b -> stepQuantity(1))
                .bounds(this.width - 98, 4, 16, 16).build();
        addRenderableWidget(plusButton);

        craftMaxButton = Button.builder(Component.translatable("quickcraft.screen.craft_max"), b -> onCraftMax())
                .bounds(this.width - 78, 4, 72, 16).build();
        addRenderableWidget(craftMaxButton);

        addRenderableWidget(Button.builder(Component.translatable("quickcraft.screen.confirm"), b -> onConfirm())
                .bounds(this.width - 124, this.height - 28, 116, 22).build());
        addRenderableWidget(Button.builder(Component.translatable(history.isEmpty() ? "quickcraft.screen.close" : "gui.back"), b -> onClose())
                .bounds(8, this.height - 28, 60, 22).build());
        addRenderableWidget(Button.builder(Component.translatable("quickcraft.screen.ingredients"), b -> toggleSummary())
                .bounds(this.width / 2 - 172, this.height - 52, 112, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("quickcraft.screen.refresh"), b -> onRefresh())
                .bounds(this.width / 2 - 56, this.height - 52, 112, 20)
                .tooltip(Tooltip.create(Component.translatable("quickcraft.screen.refresh.tooltip"))).build());
        if (Services.PLATFORM.isModLoaded("jeresources")) {
            showMobsButton = Button.builder(Component.translatable(showMobs ? "quickcraft.screen.hide_mobs" : "quickcraft.screen.show_mobs"), b -> toggleShowMobs())
                    .bounds(this.width / 2 + 62, this.height - 52, 96, 20).build();
            addRenderableWidget(showMobsButton);
        }

        computeHaveCounts();
        baseQuantity = quantity;
        applyShiftState(Minecraft.getInstance().hasShiftDown());
        autoFit();
        animate = QuickCraftConfig.animationsEnabled();
        treeAnimStart = Util.getMillis();
        peekStarts.clear();
        QuickCraftNetwork.requestDepositTargets();
    }

    private CraftPlanner.Plan planFor(int qty, Stations stations, boolean collapse, boolean hideLoop,
                                      BigInteger budget, boolean withEmc) {
        VirtualPool pool = new VirtualPool();
        for (Map.Entry<ItemKey, Integer> entry : haveCounts.entrySet()) pool.add(entry.getKey(), entry.getValue());
        return CraftPlanner.plan(builder, target, qty, overrides, ingredientChoices, pool, Availability.exact(haveCounts),
                stations, collapse, hideLoop, withEmc ? emcSource : null, budget);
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
        if (!QuickCraftClientConfig.showEmc()) return;
        emcTotalText = EmcFormat.format(owned);
        emcCostText = required.signum() > 0 ? EmcFormat.format(required) : null;
    }

    private int effectiveHave(ItemKey key) {
        return haveCounts.getOrDefault(key, 0) + emcSupplied.getOrDefault(key, 0);
    }

    private void renderEmc(GuiGraphicsExtractor g) {
        if (emcTotalText == null && emcCostText == null) return;
        String totalPart = emcTotalText == null ? "" : I18n.get("quickcraft.screen.emc_total", emcTotalText);
        String costPart = emcCostText == null ? "" : I18n.get("quickcraft.screen.emc_uses", emcCostText);
        String gap = (!totalPart.isEmpty() && !costPart.isEmpty()) ? "   " : "";

        int w = this.font.width(totalPart + gap + costPart);
        int right = this.width - 8;
        if (summaryVisible()) right = Math.min(right, summaryPanelX() - 4);
        int x = Math.max(8, right - w);
        boolean stationBar = missingStation != null || treeLimited;
        if (!stationBar) g.fill(x - 6, 24, right + 8, 38, COLOR_BAR);

        if (!totalPart.isEmpty()) g.text(this.font, totalPart, x, 27, COLOR_EMC, false);
        if (!costPart.isEmpty()) {
            int costX = x + this.font.width(totalPart + gap);
            g.text(this.font, costPart, costX, 27, emcAffordable ? COLOR_EMC : COLOR_MISSING, false);
        }
    }

    private void toggleSummary() {
        showSummary = !showSummary;
        if (!showSummary) copyMenuOpen = false;
        summaryAnimStart = Util.getMillis();
    }

    private void onRefresh() {
        playClick();
        computeHaveCounts();
        rebuild();
    }

    private void toggleShowMobs() {
        showMobs = !showMobs;
        showMobsButton.setMessage(Component.translatable(showMobs ? "quickcraft.screen.hide_mobs" : "quickcraft.screen.show_mobs"));
        hoveredView = null;
        playClick();
        if (root != null) {
            if (showMobs) attachMobSources(root);
            else detachMobSources(root);
            achievableCache.clear();
            peekEmcCache.clear();
            layout = new TreeLayout(root, this::nodeWidth);
        }
    }

    private boolean overCraftMax(double mouseX, double mouseY) {
        return in(mouseX, mouseY, craftMaxButton.getX(), craftMaxButton.getY(), craftMaxButton.getWidth(), craftMaxButton.getHeight());
    }

    private int maxCraftable() {
        if (maxCraftableCache >= 0) return maxCraftableCache;
        Minecraft mc = Minecraft.getInstance();
        Stations stations = detectedStations != null ? detectedStations : StationScan.detect(mc.level, mc.player);
        maxCraftableCache = Math.max(0, maxCount(stations, QuickCraftConfig.collapseOwnedItems(), QuickCraftConfig.hideLoopingRecipes()));
        return maxCraftableCache;
    }

    private int maxCount(Stations stations, boolean collapse, boolean hideLoop) {
        CraftPlanner.Plan plan = planFor(CraftPlanner.MAX_QUANTITY, stations, collapse, hideLoop, null, false);
        Player player = Minecraft.getInstance().player;
        if (player == null || !LabeledSource.SELF_ID.equals(ClientDepositTargets.selectedId())) return plan.craftable();
        return CraftPlanner.fitInventory(plan, player.getInventory().getNonEquipmentItems(),
                n -> planFor(n, stations, collapse, hideLoop, null, false)).craftable();
    }

    @Override
    public void tick() {
        super.tick();
        boolean shift = Minecraft.getInstance().hasShiftDown();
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
        if (QuickCraftClientConfig.showEmc()) emcTotalText = EmcFormat.format(owned);
        computeSummaryEmc(summaryItems);
        peekEmcCache.clear();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (depositMenuOpen && keyCode == InputConstants.KEY_ESCAPE) {
            depositMenuOpen = false;
            return true;
        }
        if (depositMenuOpen && keyCode == InputConstants.KEY_BACKSPACE) {
            if (!depositSearch.isEmpty()) depositSearch = depositSearch.substring(0, depositSearch.length() - 1);
            depositScroll = 0;
            return true;
        }
        if (copyMenuOpen) {
            if (keyCode == InputConstants.KEY_ESCAPE) {
                copyMenuOpen = false;
                return true;
            }
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                copySelected = Math.floorMod(copySelected + dir, COPY_OPTIONS.length);
                return true;
            }
            if (keyCode == InputConstants.KEY_RETURN || keyCode == InputConstants.KEY_NUMPADENTER) {
                doCopy(copySelected);
                copyMenuOpen = false;
                return true;
            }
        }
        if (isShiftKey(keyCode) && !shiftActive) applyShiftState(true);
        boolean typing = depositMenuOpen || quantityBox.isFocused();
        if (!typing && hoveringStationName && missingStation != null) {
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                int count = StationProviders.icons(missingStation).size();
                if (count > 0) stationSelectedIndex = Math.floorMod(stationSelectedIndex + dir, count);
                return true;
            }
        }
        if (!typing && hoveredView != null && hoveredView.node.isTagChoice()) {
            int dir = tagDirection(keyCode);
            if (dir != 0) {
                cycleTagOption(hoveredView.node, dir);
                return true;
            }
        }
        if (!typing && hoveredView != null && QuickCraftIntegrations.canShowRecipes()) {
            if (QuickCraftClient.SHOW_RECIPE_KEY.matches(event)) {
                QuickCraftIntegrations.showRecipe(hoveredView.node.output);
                return true;
            }
            if (QuickCraftClient.SHOW_USES_KEY.matches(event)) {
                QuickCraftIntegrations.showUses(hoveredView.node.output);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        int codePoint = event.codepoint();
        if (depositMenuOpen && codePoint >= ' ' && codePoint != 167) {
            depositSearch += event.codepointAsString();
            depositScroll = 0;
            return true;
        }
        return super.charTyped(event);
    }

    private static int tagDirection(int keyCode) {
        if (keyCode == InputConstants.KEY_W || keyCode == InputConstants.KEY_UP) return -1;
        if (keyCode == InputConstants.KEY_S || keyCode == InputConstants.KEY_DOWN) return 1;
        return 0;
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (isShiftKey(event.key()) && shiftActive) applyShiftState(false);
        return super.keyReleased(event);
    }

    private static boolean isShiftKey(int keyCode) {
        return keyCode == InputConstants.KEY_LSHIFT || keyCode == InputConstants.KEY_RSHIFT;
    }

    private void applyShiftState(boolean shift) {
        shiftActive = shift;
        maxMode = shift && QuickCraftConfig.shiftCraftIsMax();
        quantity = shift ? (maxMode ? CraftPlanner.MAX_QUANTITY : QuickCraftConfig.shiftCraftAmount()) : baseQuantity;
        suppressResponder = true;
        quantityBox.setValue(maxMode ? I18n.get("quickcraft.max") : String.valueOf(quantity));
        quantityBox.setEditable(!shift);
        minusButton.active = !shift;
        plusButton.active = !shift;
        suppressResponder = false;
        rebuild();
    }

    private void onQuantityChanged(String value) {
        if (suppressResponder) return;
        String digits = value.replaceAll("\\D", "");
        if (digits.length() > 6) digits = digits.substring(0, 6);
        if (!digits.equals(value)) {
            quantityBox.setValue(digits);
            return;
        }
        maxMode = false;
        baseQuantity = value.isEmpty() ? 1 : Math.max(1, safeParse(value));
        quantity = baseQuantity;
        rebuild();
    }

    private void stepQuantity(int delta) {
        if (shiftActive) return;
        int next = Mth.clamp(baseQuantity + delta, 1, CraftPlanner.MAX_QUANTITY);
        if (next == baseQuantity) return;
        playClick();
        quantityBox.setValue(String.valueOf(next));
    }

    private static int safeParse(String value) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 1;
        }
    }

    private void rebuild() {
        Minecraft mc = Minecraft.getInstance();
        Stations stations = serverStations != null ? serverStations : StationScan.detect(mc.level, mc.player);
        detectedStations = stations;
        boolean collapse = QuickCraftConfig.collapseOwnedItems();
        boolean hideLoop = QuickCraftConfig.hideLoopingRecipes();
        emcSource = null;
        int qty = quantity;
        if (maxMode) {
            qty = Math.max(1, maxCount(stations, collapse, hideLoop));
            suppressResponder = true;
            quantityBox.setValue(I18n.get("quickcraft.max_count", qty));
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
        attachPeeks(root, stations, collapse, hideLoop, requestKeys, new HashSet<>());
        layout = new TreeLayout(root, this::nodeWidth);
        if (!applyingAvailability) {
            QuickCraftNetwork.requestAvailability(requestKeys);
        }
    }

    private void attachMobSources(CraftNode node) {
        List<CraftNode> original = new ArrayList<>(node.children);
        for (CraftNode child : original) attachMobSources(child);
        if (node.isDisplayOnly()) return;
        List<MobItemSource> sources = JerIntegration.sourcesFor(node.output.getItem());
        if (sources.isEmpty()) return;
        if (sources.size() > MAX_MOB_SOURCES) sources = new ArrayList<>(sources.subList(0, MAX_MOB_SOURCES));
        CraftNode mobNode = new CraftNode(node.output.copy(), 0, List.of(), node.depth + 1);
        mobNode.mobSources = sources;
        mobNode.mobIndex = mobSelection.getOrDefault(ItemKey.of(node.output), 0);
        node.children.add(mobNode);
    }

    private void attachHarvestSources(CraftNode node) {
        for (CraftNode child : new ArrayList<>(node.children)) attachHarvestSources(child);
        if (node.isDisplayOnly() || (node.selected() != null && !node.isMachine())) return;
        if (node != root && node.freeStock >= node.requiredCount) return;
        List<BlockState> plants = ClientHarvestSources.of(node.output.getItem());
        if (plants.isEmpty()) return;
        CraftNode harvest = new CraftNode(node.output.copy(), 0, List.of(), node.depth + 1);
        harvest.harvest = plants;
        harvest.mobIndex = harvestSelection.getOrDefault(ItemKey.of(node.output), 0);
        node.children.add(harvest);
    }

    private void detachMobSources(CraftNode node) {
        node.children.removeIf(CraftNode::isMobSource);
        for (CraftNode child : node.children) detachMobSources(child);
    }

    private static boolean recipeShown(CraftNode node) {
        return node.children.stream().anyMatch(child -> !child.isDisplayOnly());
    }

    private boolean hasEye(CraftNode node) {
        return (node.owned || node.emcBuy) && node.selected() != null;
    }

    private void attachPeeks(CraftNode node, Stations stations, boolean collapse, boolean hideLoop,
                             Set<ItemKey> keys, Set<ItemKey> path) {
        ItemKey key = ItemKey.of(node.output);
        if (hasEye(node) && peekOpen.contains(key) && !path.contains(key)) {
            CraftNode fresh = builder.build(node.output, node.requiredCount, overrides, ingredientChoices,
                    Availability.exact(haveCounts), stations, collapse, hideLoop);
            if (fresh.selected() == null || fresh.children.isEmpty()) return;
            node.selectedRecipe = fresh.selectedRecipe;
            node.autoRecipe = fresh.autoRecipe;
            node.resultPerCraft = fresh.resultPerCraft;
            node.craftsNeeded = fresh.craftsNeeded;
            node.children.addAll(0, fresh.children);
            path.add(key);
            for (CraftNode child : fresh.children) {
                collectTreeKeys(child, keys);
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
            peekStarts.put(key, Util.getMillis());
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
        Set<ItemKey> keys = new LinkedHashSet<>();
        keys.add(ItemKey.of(target));
        collectTreeKeys(root, keys);
        keys.addAll(builder.loopIngredientKeys());
        return keys;
    }

    private void collectTreeKeys(CraftNode node, Set<ItemKey> keys) {
        if (node == null) return;
        keys.add(ItemKey.of(node.output));
        for (ItemStack option : node.tagOptions) keys.add(ItemKey.of(option));
        for (CraftNode child : node.children) collectTreeKeys(child, keys);
    }

    private void computeSummary() {
        Map<ItemKey, Integer> totals = CraftTrees.leafTotals(root);
        List<Map.Entry<ItemKey, Integer>> list = new ArrayList<>(totals.entrySet());
        list.sort(Comparator
                .comparingInt((Map.Entry<ItemKey, Integer> e) -> summaryTier(e.getKey(), e.getValue()))
                .thenComparing(e -> -e.getValue()));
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
            int missing = entry.getValue() - haveCounts.getOrDefault(entry.getKey(), 0);
            if (missing <= 0) continue;
            ItemStack stack = entry.getKey().toStack(1);
            long unit = emcSource.value(stack);
            if (unit <= 0L) continue;
            if (!emcSource.learned(stack)) {
                summaryEmcText.put(entry.getKey(), I18n.get("quickcraft.ingredients.not_learned"));
                summaryEmcAffordable.put(entry.getKey(), false);
                continue;
            }
            BigInteger cost = BigInteger.valueOf(unit).multiply(BigInteger.valueOf(missing));
            running = running.add(cost);
            summaryEmcText.put(entry.getKey(), "EMC " + EmcFormat.format(cost));
            summaryEmcAffordable.put(entry.getKey(), running.compareTo(owned) <= 0);
        }
    }

    public void setAvailability(Map<ItemKey, Integer> counts, Map<ItemKey, ItemStack> sources,
                                Map<ItemKey, ItemStack> samples, Stations stations) {
        boolean changed = !stations.equals(serverStations);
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

    private static void playClick() {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
    }

    private void computeHaveCounts() {
        haveCounts.clear();
        haveCounts.putAll(BookmarkOverlay.inventoryCounts(Minecraft.getInstance().player.getInventory()));
    }

    private void autoFit() {
        if (root == null || layout.ordered.isEmpty()) {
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
        zoom = Mth.clamp(fit, MIN_ZOOM, 1.0);
        panX = this.width / 2.0 - (minX + maxX) / 2.0 * zoom;
        panY = (availTop + availBottom) / 2.0 - (minY + maxY) / 2.0 * zoom;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(g, mouseX, mouseY, partialTick);

        updateControlsHover(mouseX, mouseY);
        boolean overChrome = overDepositBox(mouseX, mouseY) || (depositMenuOpen && overDepositMenu(mouseX, mouseY))
                || overControlsArea(mouseX, mouseY) || overTab(mouseX, mouseY, HIST_X) || overHistoryPanel(mouseX, mouseY);
        hoveredView = (overChrome || (showSummary && overSummaryPanel(mouseX, mouseY))) ? null : nodeAt(mouseX, mouseY);
        eyeHovered = hoveredView != null && hasEye(hoveredView.node) && overEye(hoveredView, mouseX, mouseY);

        g.pose().pushMatrix();
        g.pose().translate((float) panX, (float) panY);
        g.pose().scale((float) zoom, (float) zoom);
        if (root != null) drawTree(g);
        g.pose().popMatrix();

        g.nextStratum();

        g.fill(0, 0, this.width, 24, COLOR_BAR);
        g.fill(0, this.height - 56, this.width, this.height, COLOR_BAR);

        String qtyLabel = I18n.get("quickcraft.screen.qty");
        int qtyWidth = this.font.width(qtyLabel);
        String title = this.font.plainSubstrByWidth(I18n.get("quickcraft.screen.title", target.getHoverName().getString()),
                this.width - 212 - qtyWidth);
        g.text(this.font, title, DEP_X + DEP_W + 6, 8, 0xFFFFFFFF, false);
        g.text(this.font, qtyLabel, this.width - 166 - qtyWidth, 8, 0xFFFFFFFF, false);
        renderDepositControl(g, mouseX, mouseY);
        drawTab(g, CT_X, I18n.get("quickcraft.screen.controls"), overControlsArea(mouseX, mouseY));
        drawTab(g, HIST_X, I18n.get("quickcraft.screen.history"), historyOpen || overTab(mouseX, mouseY, HIST_X));

        int stationNameX = -1;
        if (missingStation != null) {
            g.fill(0, 24, this.width, 38, COLOR_BAR);
            List<ItemStack> options = StationProviders.icons(missingStation);
            String name = options.isEmpty()
                    ? StationIcons.name(missingStation)
                    : options.get(Math.floorMod(stationSelectedIndex, options.size())).getHoverName().getString();
            String prefix = I18n.get("quickcraft.screen.missing_station");
            g.text(this.font, prefix, 8, 27, COLOR_MISSING, false);
            stationNameX = 8 + this.font.width(prefix);
            int nameW = this.font.width(name);
            hoveringStationName = in(mouseX, mouseY, stationNameX, 25, nameW, 12);
            g.text(this.font, name, stationNameX, 27, hoveringStationName ? 0xFFFFFF55 : COLOR_MISSING, false);
        } else if (treeLimited) {
            hoveringStationName = false;
            g.fill(0, 24, this.width, 38, COLOR_BAR);
            g.text(this.font, I18n.get("quickcraft.tree_limit"), 8, 27, COLOR_MISSING, false);
        } else {
            hoveringStationName = false;
        }

        renderEmc(g);

        super.extractRenderState(g, mouseX, mouseY, partialTick);

        if (summaryVisible()) renderSummary(g, mouseX, mouseY);

        if (BookmarkOverlay.isActive()) {
            BookmarkOverlay.render(g, this.width, this.height, true, mouseX, mouseY);
        }

        if (depositMenuOpen) renderDepositMenu(g, mouseX, mouseY);
        renderControlsPanel(g);
        if (historyOpen) renderHistoryPanel(g, mouseX, mouseY);

        if (hoveringStationName && stationNameX >= 0) {
            renderStationDropdown(g, stationNameX);
        } else if (hoveredView != null && eyeHovered) {
            boolean open = peekOpen.contains(ItemKey.of(hoveredView.node.output));
            g.setTooltipForNextFrame(this.font, Component.translatable(open ? "quickcraft.screen.hide_tree" : "quickcraft.screen.show_tree"), mouseX, mouseY);
        } else if (hoveredView != null) {
            drawTooltip(g, hoveredView, mouseX, mouseY);
        } else if (!depositMenuOpen && overDepositBox(mouseX, mouseY)) {
            drawDepositTooltip(g, mouseX, mouseY);
        } else if (depositMenuOpen && overDepositMenu(mouseX, mouseY)) {
            drawDepositRowTooltip(g, mouseX, mouseY);
        } else if (overCraftMax(mouseX, mouseY)) {
            g.setTooltipForNextFrame(this.font, Component.translatable("quickcraft.screen.can_craft", maxCraftable()), mouseX, mouseY);
        } else if (!copyMenuOpen && overCopyButton(mouseX, mouseY)) {
            g.setTooltipForNextFrame(this.font, Component.translatable("quickcraft.screen.copy_tooltip"), mouseX, mouseY);
        }
    }

    private void renderStationDropdown(GuiGraphicsExtractor g, int anchorX) {
        List<ItemStack> options = StationProviders.icons(missingStation);
        if (options.isEmpty()) return;
        int total = options.size();
        int selected = Math.floorMod(stationSelectedIndex, total);
        int maxVisible = 6;
        int visible = Math.min(maxVisible, total);
        int scroll = selected >= maxVisible ? selected - maxVisible + 1 : 0;
        String header = I18n.get("quickcraft.screen.station_options");
        int w = Math.max(172, this.font.width(header) + 10);
        int x = Math.min(anchorX, this.width - w - 4);
        int top = 40;
        int h = HEADER_H + visible * ROW_H + 4;
        g.fill(x, top, x + w, top + h, 0xF0080808);
        g.fill(x, top, x + w, top + HEADER_H, 0xF0202020);
        g.text(this.font, header, x + 5, top + 3, 0xFFFFFFFF, false);
        int listTop = top + HEADER_H + 2;
        for (int r = 0; r < visible; r++) {
            int idx = r + scroll;
            if (idx >= total) break;
            ItemStack icon = options.get(idx);
            int ry = listTop + r * ROW_H;
            if (idx == selected) g.fill(x + 2, ry - 1, x + w - 2, ry + ROW_H - 3, 0x50FFFFFF);
            g.item(icon, x + 5, ry);
            g.text(this.font, trim(icon.getHoverName().getString(), 24), x + 26, ry + 4,
                    idx == selected ? 0xFFFFFF55 : 0xFFFFFFFF, false);
        }
        if (total > maxVisible) {
            if (scroll > 0) g.text(this.font, "▲", x + w - 11, listTop, 0xFFFFFFFF, false);
            if (scroll + maxVisible < total) g.text(this.font, "▼", x + w - 11, top + h - 10, 0xFFFFFFFF, false);
        }
    }

    private void renderDepositControl(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        boolean active = depositMenuOpen || overDepositBox(mouseX, mouseY);
        g.fill(DEP_X, DEP_Y, DEP_X + DEP_W, DEP_Y + DEP_H, active ? 0xFF3A3A3A : 0x90000000);
        g.outline(DEP_X, DEP_Y, DEP_W, DEP_H, active ? 0xFFAAAAAA : 0xFF555555);
        ItemStack icon = depositIcon(ClientDepositTargets.selected());
        if (!icon.isEmpty()) g.item(icon, DEP_X + 1, DEP_Y);
        g.text(this.font, "▾", DEP_X + DEP_W - 8, DEP_Y + 4, 0xFFDDDDDD, false);
    }

    private List<ClientDepositTargets.Target> depositFiltered() {
        List<ClientDepositTargets.Target> all = ClientDepositTargets.targets();
        if (depositSearch.isEmpty()) return all;
        String q = depositSearch.toLowerCase(Locale.ROOT);
        return all.stream().filter(t -> t.label().getString().toLowerCase(Locale.ROOT).contains(q)).toList();
    }

    private int depositListTop() {
        return DEP_Y + DEP_H + 2 + HEADER_H + DEP_SEARCH_H + 2;
    }

    private void renderDepositMenu(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        List<ClientDepositTargets.Target> list = depositFiltered();
        int total = list.size();
        int visible = Math.min(MAX_VISIBLE, total);
        int maxScroll = Math.max(0, total - MAX_VISIBLE);
        depositScroll = Mth.clamp(depositScroll, 0, maxScroll);
        int x = DEP_X;
        int top = DEP_Y + DEP_H + 2;
        int searchTop = top + HEADER_H;
        int listTop = depositListTop();
        int h = HEADER_H + DEP_SEARCH_H + Math.max(1, visible) * ROW_H + 6;
        g.fill(x, top, x + MENU_W, top + h, 0xF0080808);
        g.fill(x, top, x + MENU_W, top + HEADER_H, 0xF0202020);
        g.text(this.font, I18n.get("quickcraft.deposit.header"), x + 5, top + 3, 0xFFFFFFFF, false);

        g.fill(x + 4, searchTop + 1, x + MENU_W - 4, searchTop + DEP_SEARCH_H - 1, 0xFF101010);
        g.outline(x + 4, searchTop + 1, MENU_W - 8, DEP_SEARCH_H - 2, 0xFF555555);
        boolean empty = depositSearch.isEmpty();
        g.text(this.font, trim(empty ? I18n.get("quickcraft.deposit.search") : depositSearch, 34), x + 8, searchTop + 4,
                empty ? 0xFF777777 : 0xFFFFFFFF, false);

        String selectedId = ClientDepositTargets.selectedId();
        for (int r = 0; r < visible; r++) {
            int idx = r + depositScroll;
            if (idx >= total) break;
            ClientDepositTargets.Target target = list.get(idx);
            int ry = listTop + r * ROW_H;
            boolean rowHover = in(mouseX, mouseY, x + 2, ry - 1, MENU_W - 4, ROW_H - 2);
            boolean isSelected = target.id().equals(selectedId);
            if (isSelected) g.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x5000FF00);
            else if (rowHover) g.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x40FFFFFF);
            ItemStack rowIcon = depositIcon(target);
            if (!rowIcon.isEmpty()) g.item(rowIcon, x + 4, ry);
            g.text(this.font, trim(target.label().getString(), 30), x + 25, ry + 4, isSelected ? 0xFF55FF55 : 0xFFFFFFFF, false);
        }
        if (total == 0) {
            g.text(this.font, I18n.get("quickcraft.deposit.no_matches"), x + 8, listTop + 4, 0xFF888888, false);
        }
        if (total > MAX_VISIBLE) {
            if (depositScroll > 0) g.text(this.font, "▲", x + MENU_W - 11, listTop, 0xFFFFFFFF, false);
            if (depositScroll + MAX_VISIBLE < total) g.text(this.font, "▼", x + MENU_W - 11, top + h - 10, 0xFFFFFFFF, false);
        }
    }

    private ClientDepositTargets.Target depositRowAt(double mouseY) {
        List<ClientDepositTargets.Target> list = depositFiltered();
        int r = rowAt(mouseY, depositListTop() - 1, ROW_H, ROW_H - 2, Math.min(MAX_VISIBLE, list.size() - depositScroll));
        return r < 0 ? null : list.get(r + depositScroll);
    }

    private void drawDepositRowTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        ClientDepositTargets.Target target = depositRowAt(mouseY);
        if (target == null) return;
        List<Component> lines = new ArrayList<>();
        lines.add(target.label().copy().withStyle(ChatFormatting.WHITE));
        if (target.totalSlots() >= 0) {
            lines.add(Component.translatable("quickcraft.deposit.free_slots", target.freeSlots(), target.totalSlots())
                    .withStyle(ChatFormatting.GRAY));
        }
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    private void drawDepositTooltip(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        ClientDepositTargets.Target selected = ClientDepositTargets.selected();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("quickcraft.deposit.title").withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("quickcraft.deposit.into", selected.label()).withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("quickcraft.deposit.hint").withStyle(ChatFormatting.AQUA));
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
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
            this.setFocused(null);
            //? if >=26.3
            /*this.minecraft.textInputManager().startTextInput(this);*/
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
            controlsAnimStart = Util.getMillis();
        }
        if (over && historyOpen) historyOpen = false;
    }

    private boolean overTab(double mouseX, double mouseY, int x) {
        return in(mouseX, mouseY, x, this.height - 52, TAB_W, TAB_H);
    }

    private void drawTab(GuiGraphicsExtractor g, int x, String label, boolean hover) {
        int y = this.height - 52;
        g.fill(x, y, x + TAB_W, y + TAB_H, hover ? 0xFF3A3A3A : 0xF0202020);
        g.outline(x, y, TAB_W, TAB_H, hover ? 0xFFAAAAAA : 0xFF555555);
        g.text(this.font, label, x + (TAB_W - this.font.width(label)) / 2, y + 6, hover ? 0xFFFFFFFF : 0xFFCFCFCF, false);
    }

    private boolean overControlsPanelRect(double mouseX, double mouseY) {
        int h = controlsPanelHeight();
        return in(mouseX, mouseY, CT_X, this.height - 54 - h, controlsWidth(), h);
    }

    private int controlsWidth() {
        int w = Math.max(CTRL_W, this.font.width(I18n.get("quickcraft.legend.dimmed")) + 10);
        for (String key : LEGEND) w = Math.max(w, this.font.width(I18n.get(key)) + 20);
        for (String key : CONTROL_LINES) w = Math.max(w, this.font.width(I18n.get(key)) + 10);
        return w;
    }

    private boolean overControlsArea(double mouseX, double mouseY) {
        return overTab(mouseX, mouseY, CT_X) || (controlsHovered && overControlsPanelRect(mouseX, mouseY));
    }

    private int controlsPanelHeight() {
        return 5 + 5 * 15 + 12 + 5 + CONTROL_LINES.length * 11 + 6;
    }

    private void renderControlsPanel(GuiGraphicsExtractor g) {
        long elapsed = Util.getMillis() - controlsAnimStart;
        double p = Mth.clamp(elapsed / (double) CONTROLS_SLIDE, 0.0, 1.0);
        double slide = controlsHovered ? easeOut(p) : 1 - easeOut(p);
        if (slide <= 0.001) return;

        int h = controlsPanelHeight();
        int w = controlsWidth();
        int x = CT_X;
        int restBottom = this.height - 54;
        int top = restBottom - h + (int) ((1 - slide) * (h + 40));

        g.enableScissor(x, 0, x + w, restBottom);
        g.fill(x, top, x + w, top + h, 0xF0080808);
        g.outline(x, top, w, h, 0xFF555555);

        int pad = 5;
        int[] colors = {COLOR_ROOT, COLOR_HAVE, COLOR_CRAFT, COLOR_MISSING, COLOR_DISABLED};
        int y = top + pad;
        for (int i = 0; i < colors.length; i++) {
            g.fill(x + pad, y, x + w - pad, y + 12, colors[i]);
            g.text(this.font, I18n.get(LEGEND[i]), x + pad + 5, y + 2, 0xFFFFFFFF, true);
            y += 15;
        }
        g.text(this.font, I18n.get("quickcraft.legend.dimmed"), x + pad, y, 0xFF808080, false);
        y += 12;
        g.fill(x + pad, y, x + w - pad, y + 1, 0x40FFFFFF);
        y += 4;
        for (String line : CONTROL_LINES) {
            g.text(this.font, I18n.get(line), x + pad, y, 0xFFC8C8C8, false);
            y += 11;
        }
        g.disableScissor();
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

    private void renderHistoryPanel(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        int total = historyEntries.size();
        int visible = Math.min(MAX_VISIBLE, total);
        int maxScroll = Math.max(0, total - MAX_VISIBLE);
        historyScroll = Mth.clamp(historyScroll, 0, maxScroll);
        int x = HIST_X;
        int bottom = this.height - 54;
        int top = historyPanelTop();
        g.fill(x, top, x + MENU_W, bottom, 0xF0080808);
        g.fill(x, top, x + MENU_W, top + HEADER_H, 0xF0202020);
        g.text(this.font, I18n.get("quickcraft.history.title"), x + 5, top + 3, 0xFFFFFFFF, false);
        int listTop = top + HEADER_H + 3;
        if (total == 0) {
            g.text(this.font, I18n.get("quickcraft.history.empty"), x + 8, listTop + 4, 0xFF888888, false);
            return;
        }
        for (int r = 0; r < visible; r++) {
            int idx = r + historyScroll;
            if (idx >= total) break;
            CraftHistory.Entry entry = historyEntries.get(idx);
            ItemStack stack = entry.stack();
            int ry = listTop + r * ROW_H;
            boolean rowHover = in(mouseX, mouseY, x + 2, ry - 1, MENU_W - 4, ROW_H - 2);
            if (rowHover) g.fill(x + 2, ry - 1, x + MENU_W - 2, ry + ROW_H - 3, 0x40FFFFFF);
            g.item(stack, x + 4, ry - 1);
            g.text(this.font, trim(stack.getHoverName().getString(), 24) + " x" + entry.count(), x + 24, ry + 3, 0xFFFFFFFF, false);
        }
        if (total > MAX_VISIBLE) {
            if (historyScroll > 0) g.text(this.font, "▲", x + MENU_W - 11, listTop, 0xFFFFFFFF, false);
            if (historyScroll + MAX_VISIBLE < total) g.text(this.font, "▼", x + MENU_W - 11, bottom - 10, 0xFFFFFFFF, false);
        }
    }

    private String ellipsize(String text, int maxWidth) {
        if (this.font.width(text) <= maxWidth) return text;
        int ellipsisWidth = this.font.width("…");
        String head = this.font.plainSubstrByWidth(text, Math.max(0, maxWidth - ellipsisWidth));
        return head + "…";
    }

    private record Placed(NodeView view, double cx, double cy, double scale) {
    }

    private void drawTree(GuiGraphicsExtractor g) {
        animData.clear();
        if (animate) {
            long now = Util.getMillis();
            NodeView rootView = layout.views.get(root);
            computeAnim(root, rootView.x + rootView.width / 2.0, rootView.y + NodeView.HEIGHT / 2.0, now - treeAnimStart, now);
        }
        double left = -panX / zoom;
        double top = -panY / zoom;
        double right = (this.width - panX) / zoom;
        double bottom = (this.height - panY) / zoom;
        boolean bulge = QuickCraftConfig.hoverBulge() && hoveredView != null;

        List<Placed> shown = new ArrayList<>();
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

        for (NodeView view : layout.ordered) {
            int py = view.y + NodeView.HEIGHT / 2;
            for (CraftNode child : view.node.children) {
                NodeView cv = layout.views.get(child);
                int cy = cv.y + NodeView.HEIGHT / 2;
                if (cv.x < left || view.x + view.width > right || Math.max(py, cy) < top || Math.min(py, cy) > bottom) continue;
                double[] ca = animData.get(child);
                drawEdge(g, view, cv, !animate ? 1.0 : ca == null ? 0.0 : ca[2]);
            }
        }
        eachShown(g, shown, this::drawNodeBox);
        if (shown.size() > MAX_DETAILED_NODES) return;
        double pixelScale = zoom * Minecraft.getInstance().getWindow().getGuiScale();
        if (pixelScale >= MIN_ICON_SCALE) eachShown(g, shown, this::drawNodeIcons);
        if (pixelScale >= MIN_TEXT_SCALE) eachShown(g, shown, this::drawNodeText);
    }

    private static void eachShown(GuiGraphicsExtractor g, List<Placed> shown, BiConsumer<GuiGraphicsExtractor, NodeView> draw) {
        for (Placed p : shown) {
            NodeView v = p.view();
            g.pose().pushMatrix();
            g.pose().translate((float) p.cx(), (float) p.cy());
            g.pose().scale((float) p.scale(), (float) p.scale());
            g.pose().translate((float) (-(v.x + v.width / 2.0)), (float) (-(v.y + NodeView.HEIGHT / 2.0)));
            draw.accept(g, v);
            g.pose().popMatrix();
        }
    }

    private void computeAnim(CraftNode node, double parentCx, double parentCy, long elapsed, long now) {
        NodeView v = layout.views.get(node);
        if (v == null) return;
        int depth = node.depth;
        double fcx = v.x + v.width / 2.0;
        double fcy = v.y + NodeView.HEIGHT / 2.0;
        double p = Mth.clamp((elapsed - depth * TREE_DEPTH_DELAY) / (double) TREE_NODE_SLIDE, 0.0, 1.0);
        double e = easeOut(p);
        double cx = parentCx + (fcx - parentCx) * e;
        double cy = parentCy + (fcy - parentCy) * e;
        animData.put(node, new double[]{cx, cy, e});
        long childElapsed = elapsed;
        if (!node.children.isEmpty() && hasEye(node)) {
            ItemKey key = ItemKey.of(node.output);
            if (peekOpen.contains(key)) {
                Long start = peekStarts.get(key);
                childElapsed = start == null ? elapsed - depth * TREE_DEPTH_DELAY : now - start;
            }
        }
        for (CraftNode child : node.children) {
            computeAnim(child, cx, cy, childElapsed, now);
        }
    }

    private static double easeOut(double p) {
        double inv = 1 - p;
        return 1 - inv * inv * inv;
    }

    private static double easeIn(double p) {
        return p * p * p;
    }

    private void renderSummary(GuiGraphicsExtractor g, int mouseX, int mouseY) {
        boolean opening = showSummary;
        long now = Util.getMillis();
        boolean swapping = animate && showSummary && (now - summarySwapStart) < 2 * SUMMARY_SWAP;
        long elapsed = animate ? now - summaryAnimStart : 0;

        int px = summaryPanelX();
        int top = 26;
        int bottom = this.height - 58;
        g.fill(px, top, px + PANEL_W, bottom, 0xF0080808);
        g.fill(px, top, px + PANEL_W, top + 15, 0xF0202020);
        g.text(this.font, I18n.get("quickcraft.ingredients.title", summaryItems.size()), px + 6, top + 4, 0xFFFFFFFF, false);

        int pinX = pinX(px);
        int pinW = pinWidth();
        int pinY = top + 2;
        boolean pinned = BookmarkOverlay.isActive();
        g.fill(pinX, pinY, pinX + pinW, pinY + 11, pinned ? 0xFF4A3A10 : 0x80000000);
        drawTabLabel(g, I18n.get("quickcraft.ingredients.pin"), pinX, pinY, pinW, pinned ? COLOR_CRAFT : 0xFFB0B0B0);

        int copyX = copyX(px);
        int copyW = copyWidth();
        boolean copyHover = overCopyButton(mouseX, mouseY);
        g.fill(copyX, pinY, copyX + copyW, pinY + 11, (copyMenuOpen || copyHover) ? 0xFF3A3A3A : 0x80000000);
        drawTabLabel(g, I18n.get("quickcraft.ingredients.copy"), copyX, pinY, copyW, 0xFFB0B0B0);

        int listTop = top + 17;
        int maxRows = Math.max(0, (bottom - listTop) / PANEL_ROW_H);
        int maxScroll = Math.max(0, summaryItems.size() - maxRows);
        summaryScroll = Mth.clamp(summaryScroll, 0, maxScroll);
        int visN = Math.min(maxRows, Math.max(0, summaryItems.size() - summaryScroll));
        summaryRowCount = visN;

        g.enableScissor(px, listTop, px + PANEL_W, bottom);
        if (swapping) {
            long se = now - summarySwapStart;
            int outDx = (int) (easeIn(Mth.clamp(se / (double) SUMMARY_SWAP, 0.0, 1.0)) * PANEL_W);
            int inDx = (int) ((1 - easeOut(Mth.clamp((se - SUMMARY_SWAP) / (double) SUMMARY_SWAP, 0.0, 1.0))) * PANEL_W);
            drawSummaryList(g, outgoingItems, px, listTop, maxRows, outgoingScroll, outDx);
            drawSummaryList(g, summaryItems, px, listTop, maxRows, summaryScroll, inDx);
        } else {
            if (!outgoingItems.isEmpty()) outgoingItems = List.of();
            for (int r = 0; r < maxRows; r++) {
                int idx = r + summaryScroll;
                if (idx >= summaryItems.size()) break;
                int dx = rowOffset(opening, elapsed, r, visN);
                drawSummaryRow(g, summaryItems.get(idx), px, listTop + r * PANEL_ROW_H, dx);
            }
        }
        g.disableScissor();

        if (copyMenuOpen) {
            int dx = copyDropX();
            int dy = COPY_DROP_Y;
            int dw = copyDropWidth();
            int dh = COPY_OPTIONS.length * COPY_ROW_H + 2;
            g.fill(dx, dy, dx + dw, dy + dh, 0xF0080808);
            g.outline(dx, dy, dw, dh, 0xFF555555);
            for (int r = 0; r < COPY_OPTIONS.length; r++) {
                int ry = dy + 1 + r * COPY_ROW_H;
                boolean sel = r == copySelected;
                boolean hov = in(mouseX, mouseY, dx, ry, dw, COPY_ROW_H);
                if (sel) g.fill(dx + 1, ry, dx + dw - 1, ry + COPY_ROW_H, 0x5000FF00);
                else if (hov) g.fill(dx + 1, ry, dx + dw - 1, ry + COPY_ROW_H, 0x40FFFFFF);
                g.text(this.font, I18n.get(COPY_OPTIONS[r]), dx + 6, ry + 3, sel ? 0xFF55FF55 : 0xFFFFFFFF, false);
            }
        }
    }

    private void drawTabLabel(GuiGraphicsExtractor g, String text, int x, int y, int w, int color) {
        g.text(this.font, text, x + (w - this.font.width(text)) / 2, y + 2, color, false);
    }

    private int pinWidth() {
        return Math.max(TAB_BTN_W, this.font.width(I18n.get("quickcraft.ingredients.pin")) + 6);
    }

    private int copyWidth() {
        return Math.max(TAB_BTN_W, this.font.width(I18n.get("quickcraft.ingredients.copy")) + 6);
    }

    private int pinX(int px) {
        return px + PANEL_W - 2 - pinWidth();
    }

    private int copyX(int px) {
        return pinX(px) - 2 - copyWidth();
    }

    private int copyDropWidth() {
        int w = COPY_DROP_W;
        for (String key : COPY_OPTIONS) w = Math.max(w, this.font.width(I18n.get(key)) + 12);
        return w;
    }

    private int summaryPx() {
        return this.width - PANEL_W - 6;
    }

    private int summaryPanelX() {
        long now = Util.getMillis();
        boolean swapping = animate && showSummary && (now - summarySwapStart) < 2 * SUMMARY_SWAP;
        long elapsed = animate ? now - summaryAnimStart : 0;
        long rowsSpan = (long) Math.max(0, summaryRowCount - 1) * ROW_STAGGER + ROW_SLIDE;
        double containerFrac;
        if (!animate || swapping) {
            containerFrac = 1.0;
        } else if (showSummary) {
            containerFrac = easeOut(Mth.clamp(elapsed / (double) SUMMARY_SLIDE, 0.0, 1.0));
        } else {
            containerFrac = 1 - easeOut(Mth.clamp((elapsed - rowsSpan) / (double) SUMMARY_SLIDE, 0.0, 1.0));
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
        String amount = maxMode ? I18n.get("quickcraft.max") : quantity + "x";
        sb.append(I18n.get("quickcraft.copy.header", amount, target.getHoverName().getString())).append('\n');
        for (Map.Entry<ItemKey, Integer> e : summaryItems) {
            int need = e.getValue();
            int have = haveCounts.getOrDefault(e.getKey(), 0);
            String name = e.getKey().toStack(1).getHoverName().getString();
            if (mode == 0) {
                sb.append("- ").append(need).append("x ").append(name).append('\n');
            } else if (mode == 1) {
                if (have <= 0) sb.append("- ").append(need).append("x ").append(name).append('\n');
            } else if (have < need) {
                sb.append("- ").append(I18n.get("quickcraft.copy.shortage", name, have, need, need - have)).append('\n');
            }
        }
        Minecraft.getInstance().keyboardHandler.setClipboard(sb.toString().stripTrailing());
        playClick();
    }

    private void drawSummaryList(GuiGraphicsExtractor g, List<Map.Entry<ItemKey, Integer>> items,
                                 int px, int listTop, int maxRows, int scroll, int dx) {
        for (int r = 0; r < maxRows; r++) {
            int idx = r + scroll;
            if (idx >= items.size()) break;
            drawSummaryRow(g, items.get(idx), px, listTop + r * PANEL_ROW_H, dx);
        }
    }

    private void drawSummaryRow(GuiGraphicsExtractor g, Map.Entry<ItemKey, Integer> entry, int px, int ry, int dx) {
        ItemStack stack = displayStack(entry.getKey(), entry.getKey().toStack(1));
        int need = entry.getValue();
        int have = haveCounts.getOrDefault(entry.getKey(), 0);
        int fromEmc = emcSupplied.getOrDefault(entry.getKey(), 0);
        int rx = px + dx;
        g.item(stack, rx + 4, ry + 1);
        g.itemDecorations(this.font, stack, rx + 4, ry + 1);
        g.text(this.font, trim(stack.getHoverName().getString(), 15), rx + 24, ry, 0xFFFFFFFF, false);
        boolean covered = have + fromEmc >= need || Boolean.TRUE.equals(summaryEmcAffordable.get(entry.getKey()));
        boolean viaEmc = have <= 0 && covered;
        int color = have >= need ? COLOR_HAVE : (covered ? COLOR_EMC : (have > 0 ? COLOR_CRAFT : COLOR_MISSING));
        g.text(this.font, viaEmc ? "EMC" : have + " / " + need, rx + 24, ry + 10, color, false);
        String emcText = summaryEmcText.get(entry.getKey());
        if (emcText != null) {
            int ex = rx + PANEL_W - 6 - this.font.width(emcText);
            g.text(this.font, emcText, ex, ry + 10, summaryEmcAffordable.getOrDefault(entry.getKey(), true) ? COLOR_EMC : COLOR_MISSING, false);
        }
    }

    private int rowOffset(boolean opening, long elapsed, int r, int visN) {
        if (!animate) return 0;
        double frac;
        if (opening) {
            frac = easeOut(Mth.clamp((elapsed - SUMMARY_SLIDE - (long) r * ROW_STAGGER) / (double) ROW_SLIDE, 0.0, 1.0));
        } else {
            long start = (long) (visN - 1 - r) * ROW_STAGGER;
            frac = 1 - easeOut(Mth.clamp((elapsed - start) / (double) ROW_SLIDE, 0.0, 1.0));
        }
        return (int) ((1 - frac) * PANEL_W);
    }

    private boolean summaryVisible() {
        if (showSummary) return true;
        if (!animate) return false;
        long elapsed = Util.getMillis() - summaryAnimStart;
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
        int badgeExtra = badge.isEmpty() ? 0 : this.font.width(badge) + 4;
        int nameNeeded = 30 + this.font.width(node.output.getHoverName().getString()) + badgeExtra + (hasEye(node) ? EYE_W + 2 : 0);

        RecipeOption recipe = node.selected();
        boolean hasStationIcon = recipe == null
                ? hasOriginIcon(node)
                : !node.owned && !recipeIcon(recipe).isEmpty();
        int subNeeded = 26 + this.font.width(subLabel(node)) + (hasStationIcon ? 16 : 4);

        return Mth.clamp(Math.max(nameNeeded, subNeeded), NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private static String recipeBadge(CraftNode node) {
        if (node.alternatives.size() <= 1 || !recipeShown(node)) return "";
        return "[" + (node.selectedRecipe + 1) + "/" + node.alternatives.size() + "]";
    }

    private String subLabel(CraftNode node) {
        if (node == root) return "";
        StringBuilder sub = new StringBuilder(I18n.get(node.catalyst ? "quickcraft.node.keep" : "quickcraft.node.need", node.requiredCount));
        if (node.isTagChoice()) sub.append(" •").append(node.tagOptions.size());
        if (node.cyclic) sub.append(" ~");
        if (node.reference != null) sub.append(" ^");
        return sub.toString();
    }

    private int mobNodeWidth(CraftNode node) {
        int badge = node.mobSources.size() > 1 ? this.font.width("[9/9]") + 6 : 0;
        int max = 0;
        for (MobItemSource src : node.mobSources) {
            int nameW = this.font.width(src.mob().mobName());
            int labelW = this.font.width(mobDropLabel(src.drop()));
            max = Math.max(max, Math.max(nameW, labelW));
        }
        return Mth.clamp(34 + max + badge, NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private int harvestNodeWidth(CraftNode node) {
        int badge = node.harvest.size() > 1 ? this.font.width("[9/9]") + 6 : 0;
        int max = this.font.width(I18n.get("quickcraft.harvest.label"));
        for (BlockState plant : node.harvest) max = Math.max(max, this.font.width(plant.getBlock().getName().getString()));
        return Mth.clamp(34 + max + badge, NodeView.WIDTH, MAX_NODE_WIDTH);
    }

    private String mobDropLabel(DropLine drop) {
        String label = drop.rangeLabel();
        if (!drop.chanceLabel().isEmpty()) {
            String pct = drop.chanceLabel().endsWith("%")
                    ? drop.chanceLabel().substring(0, drop.chanceLabel().length() - 1)
                    : drop.chanceLabel();
            label += "  (" + pct + "%)";
        }
        if (drop.looting()) label += "  " + I18n.get("quickcraft.mob.looting");
        return label;
    }

    private ItemStack stationIconFor(Station station) {
        if (detectedStations != null) {
            var source = detectedStations.sourceFor(station);
            if (source != null) return new ItemStack(source);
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
            ItemStack source = sourceIcons.getOrDefault(ItemKey.of(node.output), ItemStack.EMPTY);
            return source.isEmpty() ? originIcon(node) : source;
        }
        RecipeOption recipe = node.selected();
        if (recipe == null) return originIcon(node);
        if (recipe.station() == Station.CRAFTING && recipe.fitsInventory()) return PlayerHeadIcon.get();
        return recipeIcon(recipe);
    }

    private ItemStack recipeIcon(RecipeOption recipe) {
        return recipe instanceof MachineRecipeOption machine ? machine.icon() : stationIconFor(recipe.station());
    }

    private List<OriginHint> originsFor(CraftNode node) {
        if (node.selected() != null || node.isDisplayOnly()) return List.of();
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return List.of();
        return ItemOrigins.of(ClientRecipeCache.recipes(), level, node.output);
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
        int index = animate ? (int) ((Util.getMillis() / ORIGIN_CYCLE) % count) : 0;
        for (OriginHint hint : hints) {
            if (hint.icon().isEmpty()) continue;
            if (index-- == 0) return hint.icon();
        }
        return ItemStack.EMPTY;
    }

    private void drawNodeBox(GuiGraphicsExtractor g, NodeView view) {
        int border = COLOR_MOB;
        if (!view.node.isMobSource() && !view.node.isHarvestSource()) {
            NodeState state = stateFor(view.node);
            int base = colorFor(state);
            border = state != NodeState.MISSING && isDimmed(view.node) ? dim(base) : base;
        }
        g.fill(view.x - 1, view.y - 1, view.x + view.width + 1, view.y + NodeView.HEIGHT + 1, border);
        g.fill(view.x, view.y, view.x + view.width, view.y + NodeView.HEIGHT, COLOR_NODE_BG);
    }

    private void drawNodeIcons(GuiGraphicsExtractor g, NodeView view) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            EntityIcon.render(g, view.x + 1, view.y + 1, 28, NodeView.HEIGHT - 2, node.currentMob().mob().entityId());
            return;
        }
        if (node.isHarvestSource()) {
            BlockIcon.render(g, view.x + 1, view.y + 1, 28, NodeView.HEIGHT - 2, node.currentHarvest());
            return;
        }
        int sx = view.x;
        int sy = view.y;
        int w = view.width;

        ItemStack icon = displayStack(node);
        g.item(icon, sx + 5, sy + 7);
        g.itemDecorations(this.font, icon, sx + 5, sy + 7);
        if (hasEye(node)) drawEye(g, view, sx + w - 2 - EYE_W, sy + 2);

        ItemStack stationIcon = cornerIconFor(node);
        if (!stationIcon.isEmpty()) {
            g.pose().pushMatrix();
            g.pose().translate((float) (sx + w - 14), (float) (sy + NodeView.HEIGHT - 14));
            g.pose().scale(0.72F, 0.72F);
            g.item(stationIcon, 0, 0);
            g.pose().popMatrix();
        }
    }

    private void drawNodeText(GuiGraphicsExtractor g, NodeView view) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            MobItemSource src = node.currentMob();
            drawSourceText(g, view, node.mobSources.size(), src.mob().mobName(), mobDropLabel(src.drop()));
            return;
        }
        if (node.isHarvestSource()) {
            drawSourceText(g, view, node.harvest.size(), node.currentHarvest().getBlock().getName().getString(),
                    I18n.get("quickcraft.harvest.label"));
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
            int badgeWidth = this.font.width(badge);
            g.text(this.font, badge, textRight - badgeWidth, sy + 5, COLOR_CRAFT, false);
            nameWidth -= badgeWidth + 4;
        }
        String name = ellipsize(displayStack(node).getHoverName().getString(), nameWidth);
        int nameColor = (state == NodeState.DISABLED || dimmed) ? 0xFF9A9A9A : 0xFFFFFFFF;
        g.text(this.font, name, sx + 26, sy + 5, nameColor, false);

        int subWidth = cornerIconFor(node).isEmpty() ? w - 30 : w - 42;
        String subText = this.font.plainSubstrByWidth(subLabel(node), subWidth);
        g.text(this.font, subText, sx + 26, sy + 17, 0xFFB0B0B0, false);
    }

    private void drawEye(GuiGraphicsExtractor g, NodeView view, int x, int y) {
        if (eyeHovered && view == hoveredView) g.fill(x - 1, y - 1, x + EYE_W + 1, y + EYE_H + 1, 0x40FFFFFF);
        boolean open = peekOpen.contains(ItemKey.of(view.node.output));
        g.blit(RenderPipelines.GUI_TEXTURED, open ? HIDE_TREE : VIEW_TREE, x, y, 0, 0, EYE_W, EYE_H, EYE_W, EYE_H);
    }

    private void drawSourceText(GuiGraphicsExtractor g, NodeView view, int count, String title, String label) {
        int sx = view.x;
        int sy = view.y;
        int w = view.width;

        int textX = sx + 32;
        int textRight = sx + w - 4;
        if (count > 1) {
            String badge = "[" + (Math.floorMod(view.node.mobIndex, count) + 1) + "/" + count + "]";
            int bw = this.font.width(badge);
            g.text(this.font, badge, textRight - bw, sy + 5, COLOR_MOB, false);
            textRight -= bw + 4;
        }
        String name = ellipsize(title, Math.max(0, textRight - textX));
        g.text(this.font, name, textX, sy + 5, 0xFFFFFFFF, false);
        String sub = this.font.plainSubstrByWidth(label, Math.max(0, sx + w - 4 - textX));
        g.text(this.font, sub, textX, sy + 17, 0xFFB0B0B0, false);
    }

    private void drawEdge(GuiGraphicsExtractor g, NodeView parent, NodeView child, double alpha) {
        if (alpha <= 0.001) return;
        int a = Mth.clamp((int) (alpha * 255), 0, 255);
        int color = (a << 24) | (COLOR_EDGE & 0x00FFFFFF);
        int px = parent.x + parent.width;
        int py = parent.y + NodeView.HEIGHT / 2;
        int cx = child.x;
        int cy = child.y + NodeView.HEIGHT / 2;
        int midX = cx - TreeLayout.H_GAP / 2;
        if (parent.node.isMachine() && !child.node.isMobSource()) {
            dashedH(g, px, midX, py, color);
            dashedV(g, midX, py, cy, color);
            dashedH(g, midX, cx, cy, color);
            return;
        }
        g.horizontalLine(px, midX, py, color);
        g.verticalLine(midX, py, cy, color);
        g.horizontalLine(midX, cx, cy, color);
    }

    private static void dashedH(GuiGraphicsExtractor g, int x1, int x2, int y, int color) {
        int end = Math.max(x1, x2);
        for (int x = Math.min(x1, x2); x <= end; x += 4) g.horizontalLine(x, Math.min(x + 1, end), y, color);
    }

    private static void dashedV(GuiGraphicsExtractor g, int x, int y1, int y2, int color) {
        int end = Math.max(y1, y2);
        for (int y = Math.min(y1, y2); y <= end; y += 4) g.verticalLine(x, y - 1, Math.min(y + 1, end), color);
    }

    private void drawTooltip(GuiGraphicsExtractor g, NodeView view, int mouseX, int mouseY) {
        CraftNode node = view.node;
        if (node.isMobSource()) {
            drawMobTooltip(g, node, mouseX, mouseY);
            return;
        }
        if (node.isHarvestSource()) {
            drawHarvestTooltip(g, node, mouseX, mouseY);
            return;
        }
        List<Component> lines = new ArrayList<>();
        lines.add(node.output.getHoverName());
        if (node == root) {
            lines.add(Component.translatable("quickcraft.tooltip.end_result").withStyle(ChatFormatting.BLUE));
        }
        int have = haveCounts.getOrDefault(ItemKey.of(node.output), 0);
        int fromEmc = emcSupplied.getOrDefault(ItemKey.of(node.output), 0);
        String required = String.valueOf(node.requiredCount);
        String requiredStacks = stackBreakdown(node.requiredCount, node.output.getMaxStackSize());
        if (!requiredStacks.isEmpty()) required += " " + requiredStacks;
        lines.add(Component.translatable("quickcraft.tooltip.required", required).withStyle(ChatFormatting.GRAY));
        MutableComponent availLine = Component.translatable("quickcraft.tooltip.available", have);
        if (fromEmc > 0) availLine.append(" ").append(Component.translatable("quickcraft.tooltip.from_emc", fromEmc));
        if (node != root && node.freeStock < have) {
            availLine.append(" ").append(Component.translatable("quickcraft.tooltip.free_after", node.freeStock));
        }
        lines.add(availLine.withStyle(ChatFormatting.GRAY));
        if (node.catalyst) {
            lines.add(Component.translatable("quickcraft.tooltip.catalyst").withStyle(ChatFormatting.GOLD));
        }
        ItemStack wear = displayStack(node);
        if (wear.isDamaged()) {
            int left = wear.getMaxDamage() - wear.getDamageValue();
            lines.add(Component.translatable("item.durability", left, wear.getMaxDamage()).withStyle(ChatFormatting.GRAY));
        }
        if (isCompleted(node)) {
            Component from;
            if (have < node.requiredCount && fromEmc > 0) {
                from = Component.literal("EMC");
            } else {
                ItemStack src = sourceIcons.get(ItemKey.of(node.output));
                from = (src != null && !src.isEmpty()) ? src.getHoverName() : Component.translatable("quickcraft.deposit.your_inventory");
            }
            lines.add(Component.translatable("quickcraft.tooltip.using", from).withStyle(ChatFormatting.GREEN));
        }
        if (node.isBlockedByStation()) {
            lines.add(Component.translatable("quickcraft.tooltip.needs_station", StationIcons.name(node.requiredStation()))
                    .withStyle(ChatFormatting.RED));
        }
        if (node.isTagChoice()) {
            lines.add(Component.translatable("quickcraft.tooltip.accepts").withStyle(ChatFormatting.AQUA));
            int shown = 0;
            for (ItemStack option : node.tagOptions) {
                if (shown++ >= 8) {
                    lines.add(Component.literal("   … ").append(Component.translatable("quickcraft.more", node.tagOptions.size() - 8))
                            .withStyle(ChatFormatting.DARK_GRAY));
                    break;
                }
                boolean current = option.getItem() == node.output.getItem();
                int owned = haveCounts.getOrDefault(ItemKey.of(option), 0);
                ChatFormatting fmt = current ? ChatFormatting.WHITE : (owned > 0 ? ChatFormatting.GREEN : ChatFormatting.GRAY);
                String prefix = current ? " ▶ " : "    ";
                String suffix = owned > 0 ? " (" + owned + ")" : "";
                lines.add(Component.literal(prefix + option.getHoverName().getString() + suffix).withStyle(fmt));
            }
        }
        if (node.emcBuy) {
            long unit = emcSource == null ? 0L : emcSource.value(node.output);
            Component bought = unit > 0L
                    ? Component.translatable("quickcraft.tooltip.bought_emc_each", EmcFormat.format(BigInteger.valueOf(unit)))
                    : Component.translatable("quickcraft.tooltip.bought_emc");
            lines.add(bought.copy().withStyle(ChatFormatting.AQUA));
            if (!isCompleted(node)) lines.add(Component.translatable("quickcraft.tooltip.not_enough_emc").withStyle(ChatFormatting.RED));
        }
        if (node.reference != null) {
            lines.add(Component.translatable("quickcraft.tooltip.reference").withStyle(ChatFormatting.DARK_AQUA));
        }
        if (node.truncated) {
            lines.add(Component.translatable("quickcraft.tree_limit").withStyle(ChatFormatting.RED));
        }
        if (node.isCraftable()) {
            RecipeOption selected = node.selected();
            if (selected != null) {
                lines.add(Component.translatable("quickcraft.tooltip.recipe", selected.id().toString()).withStyle(ChatFormatting.DARK_GRAY));
                lines.add(Component.translatable("quickcraft.tooltip.yields", node.resultPerCraft,
                                selected instanceof MachineRecipeOption machine ? machine.label() : StationIcons.name(selected.station()))
                        .withStyle(ChatFormatting.DARK_GRAY));
            } else {
                lines.add(Component.translatable("quickcraft.tooltip.manual").withStyle(ChatFormatting.YELLOW));
            }
            if (node.alternatives.size() > 1) {
                lines.add(Component.translatable("quickcraft.tooltip.swap", node.alternatives.size()).withStyle(ChatFormatting.AQUA));
            }
            if (hasEye(node)) {
                lines.add(Component.translatable("quickcraft.tooltip.eye").withStyle(ChatFormatting.AQUA));
            } else if (node != root && !node.truncated && node.reference == null && !node.emcBuy) {
                boolean expanded = recipeShown(node);
                lines.add(Component.translatable(expanded ? "quickcraft.tooltip.hide_recipe" : "quickcraft.tooltip.reveal_recipe")
                        .withStyle(ChatFormatting.AQUA));
            }
        } else {
            lines.add(Component.translatable("quickcraft.tooltip.base").withStyle(ChatFormatting.DARK_GRAY));
            String origins = originLabel(node);
            if (!origins.isEmpty()) {
                lines.add(Component.translatable("quickcraft.tooltip.made_in", origins).withStyle(ChatFormatting.GRAY));
            }
        }
        if (node.isMachine() && !node.owned && QuickCraftConfig.collectOnFailedCraft()) {
            lines.add(Component.translatable("quickcraft.tooltip.machine_inputs").withStyle(ChatFormatting.GRAY));
        }
        if (!ItemKey.of(node.output).equals(ItemKey.of(target))) {
            lines.add(Component.translatable("quickcraft.tooltip.view_tree").withStyle(ChatFormatting.AQUA));
        }
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    private String originLabel(CraftNode node) {
        List<String> labels = new ArrayList<>();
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
        if (labels.size() > shown) out.append(", ").append(I18n.get("quickcraft.more", labels.size() - shown));
        return out.toString();
    }

    private void drawHarvestTooltip(GuiGraphicsExtractor g, CraftNode node, int mouseX, int mouseY) {
        List<Component> lines = new ArrayList<>();
        lines.add(node.currentHarvest().getBlock().getName().withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("quickcraft.harvest.tooltip", node.output.getHoverName()).withStyle(ChatFormatting.GRAY));
        if (node.harvest.size() > 1) {
            lines.add(Component.translatable("quickcraft.harvest.next", node.harvest.size()).withStyle(ChatFormatting.AQUA));
        }
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
    }

    private void drawMobTooltip(GuiGraphicsExtractor g, CraftNode node, int mouseX, int mouseY) {
        MobItemSource src = node.currentMob();
        MobDropInfo mob = src.mob();
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(mob.mobName()).withStyle(ChatFormatting.WHITE));
        lines.add(Component.translatable("quickcraft.mob.drops", node.output.getHoverName(), mobDropLabel(src.drop()))
                .withStyle(ChatFormatting.GRAY));
        if (!mob.biomes().isEmpty()) {
            List<String> shownBiomes = mob.biomes().size() > 6 ? mob.biomes().subList(0, 6) : mob.biomes();
            String biomes = String.join(", ", shownBiomes);
            if (mob.biomes().size() > 6) biomes += ", …";
            lines.add(Component.translatable("quickcraft.mob.biomes", biomes).withStyle(ChatFormatting.GRAY));
        }
        if (mob.lightLevel() != null && !mob.lightLevel().isEmpty()) {
            lines.add(Component.literal(mob.lightLevel()).withStyle(ChatFormatting.GRAY));
        }
        if (mob.exp() != null && !mob.exp().isEmpty()) {
            lines.add(Component.translatable("quickcraft.mob.experience", mob.exp()).withStyle(ChatFormatting.GRAY));
        }
        lines.add(Component.translatable("quickcraft.mob.all_drops").withStyle(ChatFormatting.AQUA));
        int shown = 0;
        for (DropLine drop : mob.drops()) {
            if (shown++ >= 12) {
                lines.add(Component.literal("   … ").append(Component.translatable("quickcraft.more", mob.drops().size() - 12))
                        .withStyle(ChatFormatting.DARK_GRAY));
                break;
            }
            lines.add(Component.literal("  " + drop.item().getHoverName().getString() + "  " + mobDropLabel(drop))
                    .withStyle(ChatFormatting.DARK_GRAY));
        }
        if (node.mobSources.size() > 1) {
            lines.add(Component.translatable("quickcraft.mob.next", node.mobSources.size()).withStyle(ChatFormatting.AQUA));
        }
        g.setComponentTooltipForNextFrame(this.font, lines, mouseX, mouseY);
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
        return switch (state) {
            case ROOT -> COLOR_ROOT;
            case DISABLED -> COLOR_DISABLED;
            case HAVE -> COLOR_HAVE;
            case EMC -> COLOR_EMC;
            case MISSING -> COLOR_MISSING;
            case CRAFT -> COLOR_CRAFT;
        };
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
        double wx = (mouseX - panX) / zoom;
        double wy = (mouseY - panY) / zoom;
        for (NodeView view : layout.ordered) {
            if (in(wx, wy, view.x, view.y, view.width, NodeView.HEIGHT)) return view;
        }
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (button == 0 && overDepositBox(mouseX, mouseY)) {
            toggleDepositMenu();
            playClick();
            return true;
        }
        if (depositMenuOpen && button == 0) {
            if (overDepositMenu(mouseX, mouseY)) {
                handleDepositRowClick(mouseY);
                return true;
            }
            depositMenuOpen = false;
        }
        if (button == 0 && overControlsArea(mouseX, mouseY)) {
            return true;
        }
        if (button == 0 && overTab(mouseX, mouseY, HIST_X)) {
            historyOpen = !historyOpen;
            if (historyOpen) {
                historyEntries = CraftHistory.entries();
                historyScroll = 0;
            }
            playClick();
            return true;
        }
        if (historyOpen && button == 0) {
            if (overHistoryPanel(mouseX, mouseY)) {
                int idx = historyRowAt(mouseX, mouseY);
                if (idx >= 0) {
                    ItemStack chosen = historyEntries.get(idx).stack().copy();
                    historyOpen = false;
                    playClick();
                    retarget(chosen, true);
                }
                return true;
            }
            historyOpen = false;
        }
        if (button == 0 && BookmarkOverlay.handleClick(this.width, this.height, mouseX, mouseY)) {
            playClick();
            return true;
        }
        if (button == 0 && BookmarkOverlay.isActive()
                && BookmarkOverlay.overHeaderDragZone(this.width, this.height, mouseX, mouseY)) {
            double[] origin = BookmarkOverlay.origin(this.width, this.height);
            bmGrabX = mouseX - origin[0];
            bmGrabY = mouseY - origin[1];
            bookmarkDragging = true;
            return true;
        }
        if (button == 0 && overCopyButton(mouseX, mouseY)) {
            copyMenuOpen = !copyMenuOpen;
            if (copyMenuOpen) copySelected = 0;
            playClick();
            return true;
        }
        if (button == 0 && copyMenuOpen) {
            int row = copyRowAt(mouseX, mouseY);
            if (row >= 0) {
                doCopy(row);
                copyMenuOpen = false;
                return true;
            }
            copyMenuOpen = false;
        }
        if (button == 0 && showSummary && overSummaryPin(mouseX, mouseY)) {
            BookmarkOverlay.set(summaryItems);
            playClick();
            return true;
        }
        if (super.mouseClicked(event, doubleClick)) return true;
        if (showSummary && overSummaryPanel(mouseX, mouseY)) return true;
        NodeView view = nodeAt(mouseX, mouseY);
        if (view != null) {
            if (button == 0 && hasEye(view.node) && overEye(view, mouseX, mouseY)) {
                togglePeek(view.node);
                return true;
            }
            handleNodeClick(view.node, button);
            return true;
        }
        if (button == 0) {
            panning = true;
            return true;
        }
        return false;
    }

    private void handleNodeClick(CraftNode node, int button) {
        if (Minecraft.getInstance().hasAltDown() && (button == 0 || button == 1) && QuickCraftIntegrations.canShowRecipes()) {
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
        if (Minecraft.getInstance().hasControlDown()) {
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
            Identifier choice;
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
            Identifier chosen = node.alternatives.get(next).id();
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
            if (options.get(i).getItem() == node.output.getItem()) {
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
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = event.button();
        if (bookmarkDragging && button == 0) {
            BookmarkOverlay.setOrigin(this.width, this.height, mouseX - bmGrabX, mouseY - bmGrabY);
            return true;
        }
        if (panning && button == 0) {
            panX += dragX;
            panY += dragY;
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == 0) {
            panning = false;
            bookmarkDragging = false;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double delta) {
        if (depositMenuOpen && overDepositMenu(mouseX, mouseY)) {
            depositScroll = Math.max(0, depositScroll - (int) Math.signum(delta));
            return true;
        }
        if (controlsHovered && overControlsPanelRect(mouseX, mouseY)) {
            return true;
        }
        if (historyOpen && overHistoryPanel(mouseX, mouseY)) {
            historyScroll = Math.max(0, historyScroll - (int) Math.signum(delta));
            return true;
        }
        if (BookmarkOverlay.isActive() && BookmarkOverlay.overPanel(this.width, this.height, mouseX, mouseY)) {
            BookmarkOverlay.scroll(-(int) Math.signum(delta));
            return true;
        }
        if (showSummary && overSummaryPanel(mouseX, mouseY)) {
            summaryScroll = Math.max(0, summaryScroll - (int) Math.signum(delta));
            return true;
        }
        double previous = zoom;
        double factor = delta > 0 ? 1.1 : 1.0 / 1.1;
        zoom = Mth.clamp(zoom * factor, MIN_ZOOM, MAX_ZOOM);
        if (zoom != previous) {
            double treeX = (mouseX - panX) / previous;
            double treeY = (mouseY - panY) / previous;
            panX = mouseX - treeX * zoom;
            panY = mouseY - treeY * zoom;
        }
        return true;
    }

    private void onConfirm() {
        Minecraft mc = Minecraft.getInstance();
        if (QuickCraftConfig.creativeBypass() && mc.player != null && mc.player.getAbilities().instabuild) {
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
        QuickCraftClient.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) sendCraft(count, CraftPlanner.MAX_QUANTITY);
            else QuickCraftClient.setScreen(this);
        }, Component.translatable("quickcraft.screen.craft_max"),
                Component.translatable("quickcraft.max_warning", count, target.getHoverName())));
    }

    private static String stackBreakdown(int amount, int stackSize) {
        if (stackSize <= 1 || amount <= stackSize) return "";
        int stacks = amount / stackSize;
        int remainder = amount % stackSize;
        if (remainder == 0) return stacks + "(" + stackSize + ")";
        return stacks + "(" + stackSize + ") + " + remainder;
    }

    private static String trim(String text, int max) {
        return text.length() <= max ? text : text.substring(0, max - 1) + "…";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
