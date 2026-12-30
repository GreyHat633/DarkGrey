package com.greyhat.dark_grey.item;

import com.greyhat.dark_grey.DarkGrey;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.world.World;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import java.util.List;

/** The journal is a normal registered item. Its reader and text stay on the client. */
public final class ItemGreyJournal extends Item {
    public static final String ID="grey_journal";
    public static final String COLLECTION="grey_journal_collection";
    private final boolean collect;
    public static boolean collector(ItemStack stack){
        return stack!=null && stack.getItem() instanceof ItemGreyJournal && ((ItemGreyJournal)stack.getItem()).collect;
    }
    public ItemGreyJournal(){this(false);}
    public ItemGreyJournal(boolean locked){
        collect=locked;
        setUnlocalizedName("dark_grey:"+(collect?COLLECTION:ID));
        setTextureName("dark_grey:"+(collect?COLLECTION:ID));
        setCreativeTab(DarkGrey.creativeTab);
        setMaxStackSize(1);
    }
    @Override public ItemStack onItemRightClick(ItemStack stack,World world,EntityPlayer player){
        if(world.isRemote)DarkGrey.proxy.openJournal(collect);
        return stack;
    }
    @Override @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack,EntityPlayer player,List list,boolean advanced){
        list.add("§8记下沿途见过的器物、海草和吃食。");
        list.add(collect?"§8有些纸页上还只留着淡淡的墨影":"§8摊贩把整本抄本借给了远道而来的旅人");
        list.add("");
        list.add(collect?"§7类型  §b图鉴 · 收集版":"§7类型  §b图鉴 · 全解锁版");
        list.add(collect?"§7曾放入背包或穿戴的物品永久解锁。":"§7右键查看全部条目。阅读不会增加收集进度。");
        list.add(collect?"§7点击「收集」查看进度与领取奖励。":"§7需要领取奖励时，请使用收集版。");
    }
}
