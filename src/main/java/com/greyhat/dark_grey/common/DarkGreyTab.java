package com.greyhat.dark_grey.common;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.ItemStack;
import com.greyhat.dark_grey.item.ItemRPGArmor;
import net.minecraft.item.Item;

import com.greyhat.dark_grey.DarkGrey;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

public class DarkGreyTab extends CreativeTabs {

    private final String iconId;

    public DarkGreyTab(String label) {
        this(label, null);
    }

    public DarkGreyTab(String label, String iconId) {
        super(label);
        this.iconId = iconId;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public Item getTabIconItem() {
        // Items are registered after the tabs are constructed.
        Item icon = iconId == null ? null : GameRegistry.findItem(DarkGrey.MODID, iconId);
        return icon != null ? icon : DarkGrey.tabIcon;
    }

    public static final class Plants extends DarkGreyTab {
        public Plants(){super("dark_grey.plants","tide_bloom");}
        @Override @SideOnly(Side.CLIENT) @SuppressWarnings({"unchecked","rawtypes"})
        public void displayAllReleventItems(List items){
            for(String name:new String[]{"tide_bloom","lamp_kelp","whale_cap","star_fan","air_bells","moor_vine","bolt_fern","undertow_lotus","knell_bloom","pearl_coral","moon_cup","tether_anemone","doe_bell","honey_bough","glaze_sun","spine_pine","storm_iris","ankle_reed","hush_lantern","hearth_lotus","ibex_berry","aurora_plume","rime_fang","avalanche_bell","ice_cup","glacial_fin","rift_oculus","marrow_sac","hollow_chime","vein_leech","fallen_spine","drowned_gills","abyss_maw"}){
                Item it=GameRegistry.findItem(DarkGrey.MODID,name);
                if(it!=null)items.add(new ItemStack(it));
            }
        }
    }
    public static final class ArmorSets extends DarkGreyTab {
        private static final String[] SET_ORDER = {
            "supernova_", "shattered_skeleton_", "trainee_gunsmith_", "gunsmith_",
            "master_gunsmith_", "fallen_gunsmith_", "plague_doctor_"
        };

        public ArmorSets() {
            super("dark_grey.sets", "supernova_helmet");
        }

        private static int rank(ItemStack stack) {
            if (stack == null || !(stack.getItem() instanceof ItemRPGArmor)) return Integer.MAX_VALUE;
            ItemRPGArmor armor = (ItemRPGArmor) stack.getItem();
            String id = armor.getRpgItemId();
            for (int i = 0; i < SET_ORDER.length; i++) {
                if (id.startsWith(SET_ORDER[i])) return i * 4 + armor.armorType;
            }
            return Integer.MAX_VALUE;
        }

        @Override
        @SideOnly(Side.CLIENT)
        @SuppressWarnings({"unchecked", "rawtypes"})
        public void displayAllReleventItems(List items) {
            int first = items.size();
            super.displayAllReleventItems(items);
            // Keep the normal per-item stack initialization and leave other tabs' entries untouched.
            Collections.sort(items.subList(first, items.size()), new Comparator<ItemStack>() {
                @Override public int compare(ItemStack a, ItemStack b) {
                    return Integer.compare(rank(a), rank(b));
                }
            });
        }
    }
}
