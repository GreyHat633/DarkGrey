package com.greyhat.dark_grey.item;

import java.util.List;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import com.greyhat.dark_grey.api.IRPGComponent;
import cpw.mods.fml.relauncher.*;

public final class ItemSight extends ItemRPGAmmo {
    public final int power;
    public ItemSight(String id,List<IRPGComponent> components){
        super(id,components);power=id.charAt(6)-'0';setMaxStackSize(1);
    }
    @SideOnly(Side.CLIENT) @Override public void addInformation(ItemStack s,EntityPlayer p,List lines,boolean advanced){
        lines.add("§b枪械配件 · "+power+" 倍"+(power==1?"红点瞄具":"瞄准镜"));
        lines.add("§7手持非炮类枪械按 §f"+com.greyhat.dark_grey.client.render.DepthHud.attachKey()+" §7装卸，按住右键瞄准");
    }
}
