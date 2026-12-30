package com.greyhat.dark_grey.mark.type;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.mark.*;
import com.greyhat.dark_grey.mark.api.*;

/** Shared mark lifecycle. Each target owns its expiry, source and periodic timer. */
public final class DepthMark extends AbstractMarkType {
    public static final String PRESSURE = "decompression";
    public static final String SHELTER = "tide_shelter";
    public static final String SEAL = "pressure_seal";
    public static final String REND = "tide_rend";
    private final String id;
    private final MarkVisualData visual;

    public DepthMark(String id, int color) {
        this.id = id;
        String key = "mark.dark_grey." + id;
        boolean personal = SHELTER.equals(id);
        visual = new MarkVisualData(new ResourceLocation("dark_grey","textures/gui/marks/"+id+".png"),
            key+".name", key+".description", color, color, 0xffffba64, personal ? 105 : 92, PRESSURE.equals(id),
            true, false, false, !personal, !personal, true, true, false);
    }
    public String getId() { return id; }
    public int getMaxStacks() { return PRESSURE.equals(id) ? 5 : 1; }
    public int getDefaultStableDurationTicks() { return SHELTER.equals(id) ? 600 : PRESSURE.equals(id) ? 200 : 100; }
    public MarkDecayMode getDecayMode() { return MarkDecayMode.INSTANT; }
    public int getDecayAmount() { return 1; }
    public int getDecayIntervalTicks() { return 0; }
    public MarkVisualData getVisualData() { return visual; }

    public static void give(EntityLivingBase target, String id, int count, EntityLivingBase source) {
        if (!target.isEntityAlive() || target.worldObj.isRemote) return;
        MarkApplyContext.Builder c = new MarkApplyContext.Builder().requestedStacks(count)
            .worldTime(target.worldObj.getTotalWorldTime()).source(source).refreshDuration(true);
        if (source != null) c.sourceUuid(source.getUniqueID());
        MarkManager.apply(target, id, c.build());
    }

    public static boolean blocked(EntityLivingBase target, String id) {
        if (!(PRESSURE.equals(id) || SEAL.equals(id))) return false;
        MarkContainer marks = MarkContainer.get(target);
        MarkInstance ward = marks == null ? null : marks.getMark(SHELTER);
        return ward != null && ward.getStacks() > 0 && ward.getStableUntilWorldTime() > target.worldObj.getTotalWorldTime();
    }

    static float burst(boolean bloomOnPlayer, float maximum) {
        return bloomOnPlayer ? Math.min(10F, Math.max(1F, maximum * .05F)) : 400F;
    }

    static float factor(int count) { return 1F + Math.max(0,Math.min(count,5)) * .08F; }
    public static float amplify(EntityLivingBase target, float raw) {
        return raw * factor(MarkManager.getStacks(target, PRESSURE));
    }

    @Override public void onApplied(EntityLivingBase target, MarkInstance m, MarkApplyContext c, int requested, int added) {
        long now = c.getWorldTime();
        m.setDecaying(false);
        m.setStableUntilWorldTime(now + getDefaultStableDurationTicks());
        if (REND.equals(id)) {
            // Refresh expiry only. Fast hits must never keep postponing the next bleed.
            if (m.getNextPeriodicTriggerWorldTime() <= 0) m.setNextPeriodicTriggerWorldTime(now + 20);
        } else if (PRESSURE.equals(id)) {
            // Protect players even if a weapon supplies the fifth stack after a plant hit.
            boolean plant = target instanceof net.minecraft.entity.player.EntityPlayer
                && com.greyhat.dark_grey.block.BlockTideBloom.ID.equals(c.getApplicationId());
            if (plant) m.getCustomData().setBoolean("TideBloom",true);
            if (m.getStacks() >= 5) {
                boolean capped = m.getCustomData().getBoolean("TideBloom");
                m.getCustomData().removeTag("TideBloom");
                m.setStacks(1);
                RelicCombat.fixed(target, c.getSource(), PRESSURE, burst(capped,target.getMaxHealth()));
            }
        }
    }

    private static EntityLivingBase owner(EntityLivingBase t, MarkInstance m) {
        if (m.getSourceUuid() == null) return null;
        Entity e = t.worldObj.getEntityByID(m.getSourceEntityId());
        return e instanceof EntityLivingBase && m.getSourceUuid().equals(e.getUniqueID())
            ? (EntityLivingBase)e : t.worldObj.func_152378_a(m.getSourceUuid());
    }

    @Override public void onPeriodicTrigger(EntityLivingBase target, MarkInstance m, MarkUpdateContext c) {
        if (!REND.equals(id) || c.getWorldTime() > m.getStableUntilWorldTime()) return;
        m.setNextPeriodicTriggerWorldTime(c.getWorldTime()+20);
        float damage = m.getCustomData().getFloat("RendDamage");
        RelicCombat.fixed(target, owner(target,m), REND, damage > 0 ? damage : 700F);
    }

    @Override public void onEnterDecay(EntityLivingBase target, MarkInstance m, MarkUpdateContext c) {
        m.setStacks(0);
        if (SEAL.equals(id)) give(target, PRESSURE, 1, owner(target,m));
    }

    public static void rend(EntityLivingBase target, EntityLivingBase player, float damage) {
        give(target, REND, 1, player);
        MarkContainer marks = MarkContainer.get(target);
        MarkInstance m = marks == null ? null : marks.getMark(REND);
        if (m != null) m.getCustomData().setFloat("RendDamage", damage);
    }
}
