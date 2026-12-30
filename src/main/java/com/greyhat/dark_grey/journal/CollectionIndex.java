package com.greyhat.dark_grey.journal;

import java.util.*;

/** A stable registry key, never a translated name or numeric item ID, identifies a discovery. */
public final class CollectionIndex {
    public static final String SECRET="law_of_cycles";
    public static final String[] NAMES={"武器","套装","植物","食物","酒类","其他"};
    private static final String[] KEYS={"weapon","armor","plant","food","wine","other"};
    private static final String[] GROUPS={
        "ash_and_black eternal_punishment red_sun beyond_star suspended_clockhand polarity frost_chord eternal_tide mantle_collapse meteor bone_crusher ocean_anchor solar_flare_lance calamity_scythe helium_flash rainbow_bow law_of_cycles itanis emberwake_bow ignis solar_ray charred_fire_staff erebus shattered_bone_staff bone_meteor_star nuclear_martyr abyss_pages defilement bone_flask corruption_bomb flamegold_flask fission_flask underground_sun hydrothermal_vent dissociation dusk_rifle slag_eruptor afterglow corrosive_rain wolfsbane_m271 swamp_blaster bone_splasher helios_blast_gun bone_cannon heat_death_cannon",
        "trainee_gunsmith_helmet trainee_gunsmith_chestplate trainee_gunsmith_leggings trainee_gunsmith_boots gunsmith_helmet gunsmith_chestplate gunsmith_leggings gunsmith_boots master_gunsmith_helmet master_gunsmith_chestplate master_gunsmith_leggings master_gunsmith_boots fallen_gunsmith_helmet fallen_gunsmith_chestplate fallen_gunsmith_leggings fallen_gunsmith_boots plague_doctor_helmet plague_doctor_chestplate plague_doctor_leggings plague_doctor_boots shattered_skeleton_helmet shattered_skeleton_chestplate shattered_skeleton_leggings shattered_skeleton_boots supernova_helmet supernova_chestplate supernova_leggings supernova_boots",
        "tide_bloom lamp_kelp whale_cap star_fan air_bells moor_vine bolt_fern undertow_lotus knell_bloom pearl_coral moon_cup tether_anemone doe_bell honey_bough glaze_sun spine_pine storm_iris ankle_reed hush_lantern hearth_lotus ibex_berry aurora_plume rime_fang avalanche_bell ice_cup glacial_fin rift_oculus marrow_sac hollow_chime vein_leech fallen_spine drowned_gills abyss_maw",
        "tide_berry air_bells_part undertow_lotus_part moon_cup_part honey_bough_part spine_pine_part hush_lantern_part hearth_lotus_part ibex_berry_part aurora_plume_part rime_fang_part ice_cup_part glacial_fin_part vein_leech_part fallen_spine_part drowned_gills_part lamp_kelp_part whale_cap_part star_fan_part moor_vine_part bolt_fern_part knell_bloom_part pearl_coral_part doe_bell_part glaze_sun_part storm_iris_part ankle_reed_part tether_anemone_part avalanche_bell_part rift_oculus_part marrow_sac_part hollow_chime_part abyss_maw_part tide_chowder tide_roll tide_skewer tide_jelly lamp_kelp_jelly lamp_kelp_rice lamp_kelp_tea whale_cap_soup whale_cap_skewer whale_cap_roll star_fan_salad star_fan_cake star_fan_sugar air_bells_tea air_bells_sugar air_bells_soup moor_vine_roll moor_vine_cake moor_vine_salad bolt_fern_skewer bolt_fern_rice bolt_fern_sugar undertow_lotus_soup undertow_lotus_cake undertow_lotus_tea knell_bloom_jelly knell_bloom_roll knell_bloom_rice pearl_coral_dish1 pearl_coral_dish2 pearl_coral_dish3 moon_cup_dish1 moon_cup_dish2 moon_cup_dish3 doe_bell_dish1 doe_bell_dish2 doe_bell_dish3 honey_bough_dish1 honey_bough_dish2 honey_bough_dish3 glaze_sun_dish1 glaze_sun_dish2 glaze_sun_dish3 spine_pine_dish1 spine_pine_dish2 spine_pine_dish3 storm_iris_dish1 storm_iris_dish2 storm_iris_dish3 ankle_reed_dish1 ankle_reed_dish2 ankle_reed_dish3 tether_anemone_dish1 tether_anemone_dish2 tether_anemone_dish3 hush_lantern_dish1 hush_lantern_dish2 hush_lantern_dish3 hearth_lotus_dish1 hearth_lotus_dish2 hearth_lotus_dish3 ibex_berry_dish1 ibex_berry_dish2 ibex_berry_dish3 aurora_plume_dish1 aurora_plume_dish2 aurora_plume_dish3 rime_fang_dish1 rime_fang_dish2 rime_fang_dish3 avalanche_bell_dish1 avalanche_bell_dish2 avalanche_bell_dish3 ice_cup_dish1 ice_cup_dish2 ice_cup_dish3 glacial_fin_dish1 glacial_fin_dish2 glacial_fin_dish3 rift_oculus_dish1 rift_oculus_dish2 rift_oculus_dish3 marrow_sac_dish1 marrow_sac_dish2 marrow_sac_dish3 hollow_chime_dish1 hollow_chime_dish2 hollow_chime_dish3 vein_leech_dish1 vein_leech_dish2 vein_leech_dish3 fallen_spine_dish1 fallen_spine_dish2 fallen_spine_dish3 drowned_gills_dish1 drowned_gills_dish2 drowned_gills_dish3 abyss_maw_dish1 abyss_maw_dish2 abyss_maw_dish3",
        "wine_0 wine_1 wine_2 wine_3 wine_4 wine_5 wine_6 wine_7 wine_8 wine_9 wine_10 wine_11 wine_12 wine_13 wine_14 wine_15 wine_16 wine_17 wine_18 wine_19 wine_20 wine_21 wine_22 wine_23 wine_38 wine_39 reserve_0 reserve_1 reserve_2 reserve_3 reserve_4 reserve_5 reserve_6 reserve_7 reserve_8 reserve_9 reserve_10 reserve_11 reserve_12 reserve_13 reserve_14 reserve_15 reserve_16 reserve_17 reserve_18 reserve_19 reserve_20 reserve_21 reserve_22 reserve_23 reserve_38 reserve_39 wine_24 wine_25 wine_26 wine_27 wine_28 wine_34 wine_35 wine_29 wine_30 wine_31 wine_32 wine_33 wine_36 wine_37 reserve_24 reserve_25 reserve_26 reserve_27 reserve_28 reserve_34 reserve_35 reserve_29 reserve_30 reserve_31 reserve_32 reserve_33 reserve_36 reserve_37",
        "grey_journal grey_journal_collection arrow_of_light deconstruction_round hardened_bone_marrow sunflame_round judgment_dice scope_1x scope_2x scope_4x scope_8x brew_barrel brew_yeast sobering_dose"
    };
    public static final List<String> ITEMS=new ArrayList<>();
    private static final Map<String,Integer> BY_ID=new HashMap<>();
    private static final Map<String,Integer> CATEGORY=new HashMap<>();
    public static final int[] TOTAL=new int[6];
    public static final int BYTES;
    static {
        for(int g=0;g<GROUPS.length;g++)for(String id:GROUPS[g].split(" ")){
            if(BY_ID.put(id,ITEMS.size())!=null)throw new IllegalStateException(id);
            CATEGORY.put(id,g);ITEMS.add(id);
            if(!SECRET.equals(id))TOTAL[g]++;
        }
        BYTES=(ITEMS.size()+7)/8;
    }
    public static String key(int tier){return KEYS[tier/4]+"."+((tier%4+1)*25);}
    public static int group(String id){Integer i=CATEGORY.get(id);return i==null?5:i;}
    public static boolean seen(byte[] flags,String id){
        Integer i=BY_ID.get(id);
        return i!=null && flags!=null && flags.length==BYTES && (flags[i>>3]&(1<<(i&7)))!=0;
    }
    public static boolean discover(byte[] flags,int i){
        int bit=1<<(i&7);
        if((flags[i>>3]&bit)!=0)return false;
        flags[i>>3]|=(byte)bit;return true;
    }
    public static int count(byte[] flags,int group){
        int n=0;
        for(String s:ITEMS)if(group(s)==group && !SECRET.equals(s) && seen(flags,s))n++;
        return n;
    }
    public static boolean reached(byte[] flags,int tier){
        return tier>=0 && tier<24 && count(flags,tier/4)*4>=TOTAL[tier/4]*(tier%4+1);
    }
    private CollectionIndex(){}
}
