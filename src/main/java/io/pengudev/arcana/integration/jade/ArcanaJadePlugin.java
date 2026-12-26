package io.pengudev.arcana.integration.jade;

import io.pengudev.arcana.common.block.TaintedGooBlock;

import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;

@WailaPlugin
public class ArcanaJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {}

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(TaintedGooComponent.INSTANCE, TaintedGooBlock.class);
        registration.addRayTraceCallback(
                (hit, accessor, original) -> TaintedGooComponent.rayTrace(registration, hit, accessor));
    }
}
