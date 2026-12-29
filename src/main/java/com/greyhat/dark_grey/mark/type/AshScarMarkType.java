package com.greyhat.dark_grey.mark.type;

import net.minecraft.util.ResourceLocation;

import com.greyhat.dark_grey.mark.api.AbstractMarkType;
import com.greyhat.dark_grey.mark.api.MarkDecayMode;
import com.greyhat.dark_grey.mark.api.MarkVisualData;

public final class AshScarMarkType extends AbstractMarkType {

    public static final String ID = "ash_scar";
    public static final int MAX = 5;
    private final MarkVisualData visual = new MarkVisualData(
        new ResourceLocation("dark_grey", "textures/gui/marks/ash_scar.png"),
        "mark.dark_grey.ash_scar.name", "mark.dark_grey.ash_scar.description",
        0xFF9C8BFF, 0xFF7973CD, 0xFFB4F4FF, 100, true, false, false, false, true, true, true, false, true);

    @Override
    public String getId() { return ID; }

    @Override
    public int getMaxStacks() { return MAX; }

    @Override
    public MarkDecayMode getDecayMode() { return MarkDecayMode.INSTANT; }

    @Override
    public int getDefaultStableDurationTicks() { return 0; }

    @Override
    public int getDecayIntervalTicks() { return 0; }

    @Override
    public int getDecayAmount() { return 1; }

    @Override
    public MarkVisualData getVisualData() { return visual; }
}
