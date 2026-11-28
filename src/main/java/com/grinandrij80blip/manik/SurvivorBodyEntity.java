package com.grinandrij80blip.manik;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** Visual stand-in for a survivor: same player skin, but with elbows and knees. */
public class SurvivorBodyEntity extends ManiacBodyEntity {
    public SurvivorBodyEntity(EntityType<? extends ManiacBodyEntity> type, Level level) {
        super(type, level);
    }
}
