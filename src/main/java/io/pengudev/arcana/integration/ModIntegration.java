package io.pengudev.arcana.integration;

import io.pengudev.arcana.config.ConfigModules;
import io.pengudev.arcana.config.module.IntegrationConfig;
import io.pengudev.arcana.integration.appeng.ModAppEng;
import io.pengudev.arcana.integration.curios.ModCurios;
import io.pengudev.arcana.integration.theoneprobe.ModTOP;
import io.pengudev.arcana.util.ThrowingRunnable;
import io.pengudev.arcana.util.ThrowingSupplier;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;

import lombok.Getter;
import org.jetbrains.annotations.Nullable;

import java.util.Arrays;
import java.util.Optional;
import java.util.function.Supplier;

@Getter
// Content suppliers must stay lambdas, never method references: a method reference resolves its
// target class when
// this enum initializes, and the Mod* classes link against their optional mod, so a missing mod
// would crash load.
@SuppressWarnings("Convert2MethodRef")
public enum ModIntegration {

    AE2("ae2", () -> ModAppEng.instance()),
    EMI("emi"),
    JEI("jei"),
    REI("roughlyenoughitems"),
    TOP("theoneprobe", false, null, () -> ModTOP.instance()),
    JADE("jade"),
    CURIOS("curios", false, null, () -> ModCurios.instance()),
    ;

    private final String modId;
    private final boolean configurable;
    private final Supplier<Boolean> additionalEnablementChecks;

    @Nullable
    private final Supplier<ContentIntegration<? extends ContentIntegration<?>>> integrationSupplier;

    /** A display-only integration, always on when the mod is loaded. */
    ModIntegration(String modId) {
        this(modId, false, null, null);
    }

    /** A configurable content integration. */
    ModIntegration(
                   String modId,
                   Supplier<ContentIntegration<? extends ContentIntegration<?>>> integrationSupplier) {
        this(modId, true, null, integrationSupplier);
    }

    ModIntegration(
                   String modId,
                   boolean configurable,
                   @Nullable Supplier<Boolean> additionalEnablementChecks,
                   @Nullable Supplier<ContentIntegration<? extends ContentIntegration<?>>> integrationSupplier) {
        this.modId = modId;
        this.configurable = configurable;
        this.additionalEnablementChecks = additionalEnablementChecks == null ? () -> true : additionalEnablementChecks;
        this.integrationSupplier = integrationSupplier;
    }

    public boolean isLoaded() {
        return ModList.get().isLoaded(modId);
    }

    public boolean isEnabled() {
        return isLoaded() && ConfigModules.get(IntegrationConfig.class).isEnabled(this) &&
                additionalEnablementChecks.get();
    }

    public void registerIfEnabled(IEventBus modBus, IEventBus forgeBus) {
        if (isEnabled() && integrationSupplier != null) {
            integrationSupplier.get().registerEvents(modBus, forgeBus);
        }
    }

    public <E extends Throwable> void runIfEnabled(ThrowingRunnable<E> action) throws E {
        if (isEnabled()) {
            action.run();
        }
    }

    public <T, E extends Throwable> Optional<T> callIfEnabled(ThrowingSupplier<T, E> action) throws E {
        return isEnabled() ? Optional.ofNullable(action.get()) : Optional.empty();
    }

    public static void registerAll(IEventBus modBus, IEventBus forgeBus) {
        Arrays.stream(values()).forEach(integration -> integration.registerIfEnabled(modBus, forgeBus));
    }

    public static <E extends Event> void addEnabledListeners(IEventBus bus, Class<E> eventType) {
        Arrays.stream(values())
                .filter(mod -> mod.integrationSupplier != null)
                .forEach(mod -> mod.runIfEnabled(() -> mod.integrationSupplier.get().addListener(bus, eventType)));
    }

    public static <E extends Throwable> void runIfEnabled(
                                                          ModIntegration integration,
                                                          ThrowingRunnable<E> action) throws E {
        integration.runIfEnabled(action);
    }

    public static <T, E extends Throwable> Optional<T> callIfEnabled(
                                                                     ModIntegration integration,
                                                                     ThrowingSupplier<T, E> action) throws E {
        return integration.callIfEnabled(action);
    }
}
