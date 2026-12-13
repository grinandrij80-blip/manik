package com.grinandrij80blip.manik;

import net.minecraft.server.level.ServerLevel;

/** The MANIK exit door opens when enough generators are ready and closes again after /game stop. */
public final class ManikExitDoorBlock extends ManikDoorBlock {
    public ManikExitDoorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected boolean shouldOpen(ServerLevel level) {
        return GameCommands.areAllGeneratorsReady(level);
    }
}
