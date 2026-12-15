package io.pengudev.arcana.common.registry;

import net.minecraft.MethodsReturnNonnullByDefault;
import net.minecraftforge.eventbus.api.IEventBus;

import com.tterrag.registrate.AbstractRegistrate;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.annotation.ParametersAreNonnullByDefault;

@ParametersAreNonnullByDefault
@MethodsReturnNonnullByDefault
public class ArcanaRegistrate extends AbstractRegistrate<ArcanaRegistrate> {

    private final AtomicBoolean registered = new AtomicBoolean(false);

    protected ArcanaRegistrate(String modId) {
        super(modId);
    }

    public static ArcanaRegistrate create(String modId) {
        return new ArcanaRegistrate(modId);
    }

    public void registerRegistrate(IEventBus bus) {
        registerEventListeners(bus);
    }
}
