package com.grinandrij80blip.manik;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Visual body of a survivor the fallen angel has brought back. */
public class MinionBodyEntity extends SurvivorBodyEntity {
    public MinionBodyEntity(EntityType<? extends ManiacBodyEntity> type, Level level) {
        super(type, level);
    }
}
