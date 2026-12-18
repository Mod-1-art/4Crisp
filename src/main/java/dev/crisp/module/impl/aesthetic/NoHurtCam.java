package dev.crisp.module.impl.aesthetic;
import dev.crisp.event.bus.EventBus;
import dev.crisp.module.Module;
import dev.crisp.module.category.Category;
/**
 * Was never actually wired to anything (onSubscribe was already an empty
 * no-op before MixinGameRenderer was removed) — the old comment claiming it
 * applied "via MixinGameRenderer" was inaccurate from the start. Needs a real
 * Mixin on the camera-shake/hurt-animation code path to actually do anything;
 * toggles safely as a no-op in the meantime.
 */
public class NoHurtCam extends Module {
    public NoHurtCam() { super("No Hurt Cam", "Removes camera shake when taking damage (not yet implemented)", Category.AESTHETIC); }
    @Override protected void onSubscribe(EventBus bus) {}
    @Override public Grade getGrade() { return Grade.WIP; }
}
