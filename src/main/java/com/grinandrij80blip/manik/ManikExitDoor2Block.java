package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerLevel;

/** Special door 2: opens when the exit lever is pulled, closes again after the round. */
public final class ManikExitDoor2Block extends ManikDoorBlock {
    public ManikExitDoor2Block(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean shouldOpen(ServerLevel level) {
        return ExitManager.isDoorsOpen(level);
    }
}
