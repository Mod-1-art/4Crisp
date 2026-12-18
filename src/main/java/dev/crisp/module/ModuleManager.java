package dev.crisp.module;

import dev.crisp.event.bus.EventBus;
import dev.crisp.event.impl.EventKey;
import dev.crisp.module.category.Category;
import dev.crisp.module.impl.combat.*;
import dev.crisp.module.impl.movement.*;
import dev.crisp.module.impl.render.*;
import dev.crisp.module.impl.aesthetic.*;
import dev.crisp.module.impl.explore.*;
import dev.crisp.module.impl.extra.*;

import java.util.*;
import java.util.stream.Collectors;

public class ModuleManager {
    private final List<Module> modules = new ArrayList<>();
    private final EventBus eventBus;

    public ModuleManager(EventBus bus) {
        this.eventBus = bus;
        registerAll();
        bus.subscribe(EventKey.class, e -> modules.forEach(m -> { if (m.getKeyCode() == e.getKey()) m.toggle(); }));
    }

    private void registerAll() {
        // ── COMBAT ───────────────────────────────────────────
        register(new FullAutoCombat());
        register(new CombatBot());
        register(new KillAura());
        register(new AimAssist());
        register(new AutoGapple());
        register(new CrystalAura());
        register(new AutoTotem());
        register(new AutoTotemRefill());
        register(new Reach());
        register(new MaceAura());
        register(new AutoStunSlam());
        register(new AutoHeightBomb());
        register(new AutoDTap());
        register(new SpearSuite());
        register(new AnchorAura());
        register(new GhostIncoming());
        register(new TotomBypass());
        register(new TargetStrafe());
        register(new AutoPearl());
        register(new SmartSurround());
        register(new Surround());
        register(new AutoCity());
        register(new SurroundBreaker());
        register(new SelfTrap());
        register(new AutoTrap());
        register(new ShieldBreaker());
        register(new SilentAim());
        register(new PlayerPrediction());
        register(new AntiKnockback());
        register(new CombatLogDetector());
        register(new DamageTicker());

        // ── MOVEMENT ─────────────────────────────────────────
        register(new Speed());
        register(new Fly());
        register(new NoFall());
        register(new Scaffold());
        register(new Sprint());
        register(new Step());
        register(new dev.crisp.module.impl.movement.Timer());
        register(new ElytraFly());
        register(new NoSlow());
        register(new Blink());
        register(new LongJump());
        register(new BunnyHop());
        register(new SafeWalk());
        register(new Phase());
        register(new Jesus());
        register(new HighJump());
        register(new SafeFlight());

        // ── RENDER ───────────────────────────────────────────
        register(new ESP());
        register(new Tracers());
        register(new Freecam());
        register(new Fullbright());
        register(new XRay());
        register(new NameTags());
        register(new HoleESP());
        register(new BedESP());
        register(new Trajectories());
        register(new LogoutSpots());
        register(new Breadcrumbs());
        register(new TargetHUD());
        register(new VanishESP());
        register(new BlockOutline());

        // ── AESTHETIC ────────────────────────────────────────
        register(new ArrayList2());
        register(new Watermark());
        register(new HUDModule());
        register(new AccentGlow());
        register(new NoHurtCam());
        register(new TimeChanger());
        register(new FogRemover());
        register(new HandSwing());

        // ── EXPLORE ──────────────────────────────────────────
        register(new AutoReconnect());
        register(new AntiAFK());
        register(new AutoFish());
        register(new ChestStealer());
        register(new InventoryManager());
        register(new AutoEat());
        register(new AutoTool());
        register(new HotbarRefill());
        register(new PacketMine());
        register(new AutoFarm());
        register(new BaseFinder());
        register(new AutoSell());
        register(new ForceTP());
        register(new ForceOP());
        register(new StashFinder());
        register(new PortalMapper());
        register(new AmethystFinder());
        register(new FarmFinder());
        register(new BaseRadar());
        register(new AutoMoneySystem());
        register(new SchematicBuilder());
        register(new AutoSchematic());

        // ── EXTRA ────────────────────────────────────────────
        register(new AutoSurround());
        register(new HoleFiller());
        register(new AutoWeb());
        register(new PingSpoofModule());
        register(new ModuleHider());
        register(new PacketFix());
        register(new AntiDesync());
        register(new SelfDestruct());
        register(new AutoTpaHere());
        register(new PearlCatch());
        register(new CoordLogger());
        register(new AutoDupe());
        register(new AdvancedStashIntelligence());
        register(new SmartRaidDetector());
        register(new BaseShieldNotifier());
        register(new DimensionTracker());
        register(new AutoNetherRoof());
        register(new RealmFinder());
    }

    public void register(Module m) {
        m.setEnabled(false);
        modules.add(m);
    }
    public List<Module> getModules() { return modules; }
    public List<Module> getByCategory(Category cat) {
        return modules.stream().filter(m -> m.getCategory() == cat).collect(Collectors.toList());
    }
    public Module getModule(Class<? extends Module> c) {
        return modules.stream().filter(m -> m.getClass() == c).findFirst().orElse(null);
    }
    public boolean disableCombatAndMovementOnFlag() {
        boolean disabledAny = false;
        for (Module module : modules) {
            if (!module.isEnabled() || !module.getAutoDisableOnFlag().isEnabled()) continue;
            if (module.getCategory() != Category.COMBAT && module.getCategory() != Category.MOVEMENT) continue;
            module.setEnabled(false);
            disabledAny = true;
        }
        if (disabledAny) dev.crisp.client.FourCrispClient.getInstance().getHudManager()
            .showNotification("Possible flag - module disabled");
        return disabledAny;
    }
    @SuppressWarnings("unchecked")
    public <T extends Module> T get(Class<T> c) { return (T) getModule(c); }
}
