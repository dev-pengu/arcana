package io.pengudev.arcana.datagen.aspect;

import io.pengudev.arcana.Constants;

import net.minecraft.data.PackOutput;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.entity.EntityType;

import static io.pengudev.arcana.common.registry.ArcanaAspects.*;

/**
 * Arcana's entity aspect values: the research points a player gets for scanning each kind of
 * creature.
 *
 * <p>
 * TODO: these are starter values to try out scanning.
 */
public class ArcanaEntityAspectProvider extends EntityAspectProvider {

    public ArcanaEntityAspectProvider(PackOutput output) {
        super(output, Constants.MOD_ID);
    }

    @Override
    protected void addAspects() {
        file("vanilla")
                .tag(EntityTypeTags.SKELETONS, aspect(UNDEAD, 3), aspect(DEATH, 2))
                .entity(EntityType.ZOMBIE, aspect(UNDEAD, 3), aspect(FLESH, 2), aspect(HUMAN, 1))
                .entity(EntityType.CREEPER, aspect(ENERGY, 3), aspect(PLANT, 2), aspect(FIRE, 1))
                .entity(EntityType.SPIDER, aspect(BEAST, 3), aspect(VENOM, 1))
                .entity(EntityType.ENDERMAN, aspect(ENDER, 4), aspect(ELDRITCH, 2))
                .entity(EntityType.COW, aspect(BEAST, 3), aspect(FLESH, 2), aspect(LIFE, 1))
                .entity(EntityType.PIG, aspect(BEAST, 2), aspect(FLESH, 2), aspect(LIFE, 1))
                .entity(EntityType.SHEEP, aspect(BEAST, 2), aspect(FABRIC, 2), aspect(LIFE, 1))
                .entity(EntityType.CHICKEN, aspect(BEAST, 1), aspect(FLIGHT, 2), aspect(LIFE, 1))
                .entity(EntityType.VILLAGER, aspect(HUMAN, 3), aspect(MIND, 2), aspect(EXCHANGE, 2));
    }
}
