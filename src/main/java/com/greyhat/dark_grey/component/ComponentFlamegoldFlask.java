package com.greyhat.dark_grey.component;

import java.util.List;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.world.World;

import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.entity.EntityFlamegoldFlask;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class ComponentFlamegoldFlask implements IRPGComponent, IOnRightClick, IHasTooltip {

    private float fieldRadius = 4.0F;
    private int fieldDurationTicks = 200;
    private int pulseIntervalTicks = 10;
    private float pulseDamage = 30.0F;
    private float scorchApplyChance = 0.25F;
    private int scorchStacks = 1;
    private float projectileVelocity = 0.75F;
    private float projectileInaccuracy = 1.0F;
    private float projectileGravity = 0.03F;
    private int projectileLifetimeTicks = 200;
    private float fieldHeight = 4.0F;
    private boolean respectHorizontalWalls = false;

    @Override
    public String getComponentId() {
        return "焰金瓶";
    }

    @Override
    public void configure(JsonObject params) {
        if (params.has("fieldRadius")) {
            this.fieldRadius = clampFinite(params.get("fieldRadius").getAsFloat(), 0.01F, 64.0F, 4.0F);
        }
        if (params.has("fieldDurationTicks")) {
            this.fieldDurationTicks = clampInt(params.get("fieldDurationTicks").getAsInt(), 1, 72000, 200);
        }
        if (params.has("pulseIntervalTicks")) {
            this.pulseIntervalTicks = clampInt(params.get("pulseIntervalTicks").getAsInt(), 1, 72000, 10);
        }
        if (params.has("pulseDamage")) {
            this.pulseDamage = clampFinite(params.get("pulseDamage").getAsFloat(), 0.0F, 1000000.0F, 30.0F);
        }
        if (params.has("scorchApplyChance")) {
            this.scorchApplyChance = clampFinite(params.get("scorchApplyChance").getAsFloat(), 0.0F, 1.0F, 0.25F);
        }
        if (params.has("scorchStacks")) {
            this.scorchStacks = clampInt(params.get("scorchStacks").getAsInt(), 0, 7, 1);
        }
        if (params.has("projectileVelocity")) {
            this.projectileVelocity = clampFinite(params.get("projectileVelocity").getAsFloat(), 0.01F, 10.0F, 0.75F);
        }
        if (params.has("projectileInaccuracy")) {
            this.projectileInaccuracy = clampFinite(params.get("projectileInaccuracy").getAsFloat(), 0.0F, 180.0F, 1.0F);
        }
        if (params.has("projectileGravity")) {
            this.projectileGravity = clampFinite(params.get("projectileGravity").getAsFloat(), 0.0F, 1.0F, 0.03F);
        }
        if (params.has("projectileLifetimeTicks")) {
            this.projectileLifetimeTicks = clampInt(params.get("projectileLifetimeTicks").getAsInt(), 1, 72000, 200);
        }
        if (params.has("fieldHeight")) {
            this.fieldHeight = clampFinite(params.get("fieldHeight").getAsFloat(), 0.01F, 64.0F, 4.0F);
        }
        if (params.has("respectHorizontalWalls")) {
            this.respectHorizontalWalls = params.get("respectHorizontalWalls").getAsBoolean();
        }
    }

    @Override
    public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        if (player == null || player.isDead || stack == null || stack.stackSize <= 0) return stack;

        if (!world.isRemote) {
            EntityFlamegoldFlask flask = new EntityFlamegoldFlask(world, player);
            flask.fieldRadius = this.fieldRadius;
            flask.fieldDurationTicks = this.fieldDurationTicks;
            flask.pulseIntervalTicks = this.pulseIntervalTicks;
            flask.pulseDamage = this.pulseDamage;
            flask.scorchApplyChance = this.scorchApplyChance;
            flask.scorchStacks = this.scorchStacks;
            flask.fieldHeight = this.fieldHeight;
            flask.respectHorizontalWalls = this.respectHorizontalWalls;
            flask.projectileGravity = this.projectileGravity;
            flask.projectileLifetimeTicks = this.projectileLifetimeTicks;
            flask.refreshBoundingBox();

            net.minecraft.util.Vec3 look = player.getLookVec();
            flask.setThrowableHeading(
                look.xCoord,
                look.yCoord,
                look.zCoord,
                this.projectileVelocity,
                this.projectileInaccuracy);

            boolean success = world.spawnEntityInWorld(flask);
            if (success) {
                world.playSoundAtEntity(
                    player,
                    "random.bow",
                    0.55F,
                    0.45F / (world.rand.nextFloat() * 0.4F + 0.8F));
                if (!player.capabilities.isCreativeMode) {
                    stack.stackSize--;
                }
            } else {
                player.addChatComponentMessage(new ChatComponentText("焰金瓶投掷失败，未消耗物品。"));
            }
        }
        return stack;
    }

    private static int clampInt(int value, int minimum, int maximum, int fallback) {
        if (value < minimum || value > maximum) return fallback;
        return value;
    }

    private static float clampFinite(float value, float minimum, float maximum, float fallback) {
        if (Float.isNaN(value) || Float.isInfinite(value)) return fallback;
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> tooltipLines, boolean showAdvanced) {
        tooltipLines.add(EnumChatFormatting.YELLOW + "右键：投掷焰金瓶");
        tooltipLines.add("");
        tooltipLines.add(EnumChatFormatting.GOLD + "焰金领域：");
        tooltipLines.add(EnumChatFormatting.GRAY + "  命中后生成半径4格的圆形高温领域，持续10秒。");
        tooltipLines.add(EnumChatFormatting.GRAY + "  每0.5秒造成30点伤害，25%概率施加1层【灼痕】。");
    }
}
