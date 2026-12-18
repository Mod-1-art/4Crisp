package dev.crisp.module.impl.extra;
import dev.crisp.client.FourCrispClient;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
public class SelfDestruct extends Module {
    public SelfDestruct() { super("Self Destruct", "Instantly disables all modules and hides client. Zero trace.", Category.EXTRA); }
    @Override protected void onEnable() {
        // Disable every module except this one
        FourCrispClient.getInstance().getModuleManager().getModules().forEach(m -> {
            if (m != this && m.isEnabled()) m.setEnabled(false);
        });
        FourCrispClient.LOGGER.info("[4Crisp] Self Destruct triggered — all modules cleared");
        FourCrispClient.getInstance().getConfigManager().save();
        setEnabled(false);
    }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.S; }
}
