package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.item.ItemArrowOfLight;
import com.greyhat.dark_grey.item.ItemBloodBanner;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

/** Display categories are independent of the registry's implementation types. */
public final class ItemKinds {
    @SubscribeEvent
    public void tooltip(ItemTooltipEvent event) {
        ItemStack stack = event.itemStack;
        if (stack == null) return;
        String kind;
        if (stack.getItem() instanceof ItemArrowOfLight) kind = "弹药 · 箭矢";
        else if (stack.getItem() instanceof com.greyhat.dark_grey.item.ItemGreyJournal) kind = "书籍 · 图鉴";
        else if (ItemBloodBanner.isCape(stack)) kind = "披风";
        else kind = type(RelicCombat.id(stack));
        if (kind != null) event.toolTip.add(Math.min(1, event.toolTip.size()), "§7类型  §b" + kind);
    }

    static String type(String id) {
        if (id == null || id.isEmpty()) return null;
        switch (id) {
            case "rainbow_bow": case "law_of_cycles": case "itanis": case "emberwake_bow":
                return "弓";
            case "bone_splasher": case "helios_blast_gun": return "枪 · 霰弹枪";
            case "wolfsbane_m271": return "枪";
            case "slag_eruptor": case "dissociation": return "枪 · 自动枪";
            case "dusk_rifle": return "枪 · 步枪";
            case "afterglow": return "枪 · 狙击枪";
            case "corrosive_rain": return "枪 · 手枪";
            case "swamp_blaster": return "枪 · 霰弹枪 / 榴弹枪";
            case "bone_cannon": case "heat_death_cannon": return "炮";
            case "charred_fire_staff": case "erebus": case "shattered_bone_staff":
            case "bone_meteor_star": case "nuclear_martyr": case "solar_ray": case "ignis":
                return "法杖";
            case "abyss_pages": return "法书";
            case "defilement": return "御币";
            case "bone_crusher": case "mantle_collapse": case "meteor": return "锤";
            case "red_sun": case "beyond_star": case "polarity": case "suspended_clockhand":
            case "ash_and_black": return "剑";
            case "eternal_punishment": return "剑 · 大剑";
            case "frost_chord": case "eternal_tide": return "剑 · 太刀";
            case "solar_flare_lance": return "长枪 · 近战";
            case "calamity_scythe": case "helium_flash": return "镰刀";
            case "ocean_anchor": return "重锚";
            case "bone_flask": case "corruption_bomb": case "flamegold_flask": case "fission_flask":
                return "投掷物 · 烧瓶";
            case "underground_sun": return "法器 · 光球";
            case "hydrothermal_vent": return "法器 · 喷泉";
            case "arrow_of_light": return "弹药 · 箭矢";
            case "hardened_bone_marrow": case "judgment_dice": case "sunflame_round":
            case "deconstruction_round": return "弹药";
            case "scope_1x": case "scope_2x": case "scope_4x": case "scope_8x": return "配件 · 瞄具";
            default:
                if (id.endsWith("_helmet")) return "护甲 · 头盔";
                if (id.endsWith("_chestplate")) return "护甲 · 胸甲";
                if (id.endsWith("_leggings")) return "护甲 · 护腿";
                if (id.endsWith("_boots")) return "护甲 · 靴子";
                return null;
        }
    }
}
