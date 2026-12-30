package com.greyhat.dark_grey.component;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import com.greyhat.dark_grey.api.RPGItemDataManager;
import com.greyhat.dark_grey.api.capability.IOnBowShoot;
import com.greyhat.dark_grey.api.capability.IHasTooltip;
import com.greyhat.dark_grey.entity.EntityEmberArrow;

public final class ComponentEmberwake implements IOnBowShoot, IHasTooltip {
    public static final String ID="emberwake_bow";
    public static final int DRAW=50;
    public String getComponentId(){ return "滞火弓"; }
    public boolean onBowShoot(ItemStack stack, World w, EntityPlayer p, int charge) {
        if (w.isRemote || charge < DRAW || !p.isEntityAlive()) return true;
        RPGItemDataManager.ItemConfig cfg = RPGItemDataManager.getInstance().getConfig(ID);
        float damage = (cfg == null ? 128F : cfg.damage) * .35F;
        if (w.spawnEntityInWorld(new EntityEmberArrow(p, damage)))
            w.playSoundAtEntity(p,"random.bow",.7F,.69F);
        return true;
    }
    public void addTooltipLines(ItemStack stack, EntityPlayer p, List<String> lines, boolean more) {
        lines.add("§6基础伤害：128");
        lines.add("§c滞燃 §7· 右键蓄力 2.5 秒后松开发射");
        lines.add("§7火箭穿过生物，每秒前进 0.5 格，受轻微重力影响");
        lines.add("§7每 0.5 格引爆一次，碰到方块时终爆");
        lines.add("§73×3×3 范围内造成 35% 武器伤害并附加 1 层【灼痕】");
        lines.add("§8最长飞行 30 秒，总路程 15 格，不破坏地形");
    }
}
