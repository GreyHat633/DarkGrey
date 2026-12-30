package com.greyhat.dark_grey.component;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import com.google.gson.JsonObject;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.api.capability.IOnRightClick;
import com.greyhat.dark_grey.combat.FrostCombat;

public final class ComponentFrostChord implements IRPGComponent, IOnRightClick, IHasTooltip {
    @Override public String getComponentId() { return "霜弦"; }
    @Override public void configure(JsonObject json) {}

    @Override public ItemStack onRightClick(ItemStack stack, World world, EntityPlayer player) {
        player.clearItemInUse();
        if (!world.isRemote) FrostCombat.draw(player);
        return stack;
    }

    @Override public void addTooltipLines(ItemStack stack, EntityPlayer player, List<String> lines, boolean advanced) {
        WeaponLore lore = new WeaponLore(lines, stack, "刀已入鞘，霜痕仍悬于空。");
        lore.key("右键  瞬击   §f›   §e左键  崩解   §f›   §e左键  斩");
        lore.detail("每式结束后有 3 秒接招，连招期间减伤 65%");
        lore.detail("斩出、超时或换下武器后，冷却 " + WeaponLore.seconds(com.greyhat.dark_grey.combat.FrostPath.COOLDOWN));
        lore.section("§b壹  瞬击");
        lore.detail("瞬行 10 格，刀痕宽 3 格，造成 2500 点伤害并标记敌人");
        lore.section("§b贰  崩解");
        lore.detail("沿刀痕依次引爆，半径 2 / 3 / 4 格，每次造成 1500 点伤害");
        lore.detail("整条刀痕再爆发 2000 点伤害，随后闪回起点");
        lore.section("§b叁  斩");
        lore.detail("悬停 0.4 秒，斜斩撕开 18 × 7 格的裂缝");
        lore.detail("造成 5000 点伤害并施加 7 层灼痕，4 秒后闭合再造成 3000 点伤害");
    }
}
