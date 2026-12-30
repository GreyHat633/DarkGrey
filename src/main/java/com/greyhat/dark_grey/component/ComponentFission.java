package com.greyhat.dark_grey.component;
import java.util.List;
import com.greyhat.dark_grey.api.IRPGComponent;
import com.greyhat.dark_grey.api.capability.*;
import com.greyhat.dark_grey.entity.EntityFissionFlask;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;

public final class ComponentFission implements IRPGComponent,IOnRightClick,IHasTooltip {
    public String getComponentId(){return "裂解烧瓶";}
    public ItemStack onRightClick(ItemStack s,World w,EntityPlayer p) {
        if(!w.isRemote && p.isEntityAlive()){
            w.spawnEntityInWorld(new EntityFissionFlask(p));
            w.playSoundAtEntity(p,"random.bow",.48F,.82F);
        }
        return s;
    }
    public void addTooltipLines(ItemStack s,EntityPlayer p,List<String> lines,boolean more){
        lines.add("§6基础伤害：45");
        lines.add("§a右键投掷 §7· 半径 5 格，命中附加 1 层【混沌辐射】");
        lines.add("§7可命中中立怪和中立 NPC，保护友方 NPC、被动动物、村民与宠物");
        lines.add("§7持续 30 秒，叠层不续时，每 10 秒轮换两种负面效果");
        lines.add("§d十层瓦解 §7· 七种负面效果同时持续 60 秒，期间无法再叠层");
        lines.add("§7每 5 秒受到投掷者当前主手基础攻击力 100% 的伤害");
    }
}
