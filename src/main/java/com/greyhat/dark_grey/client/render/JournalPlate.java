package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.brew.Cellar;
import net.minecraft.init.Items;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;

/** Read the vanilla recipes after registration. Barrel entries use the server's blend table. */
final class JournalPlate {
    final ItemStack[] inputs;
    final ItemStack output;
    final String title;
    final boolean barrel;
    JournalPlate(ItemStack[] slots,ItemStack result,String caption,boolean ferment){
        inputs=slots;output=result;title=caption;barrel=ferment;
    }
    static JournalPlate find(String id,Item item){
        if(item==null)return null;
        if(id.startsWith("wine_")||id.startsWith("reserve_")){
            int age=id.startsWith("wine_")?0:1;
            for(Cellar.Blend b:Cellar.RECIPES)if(b.bottles[age]==item){
                int n=b.b<0?1:2;
                ItemStack[] slots={new ItemStack(Cellar.parts[b.a]),b.b<0?null:new ItemStack(Cellar.parts[b.b]),
                    new ItemStack(Items.water_bucket),new ItemStack(Cellar.yeast),new ItemStack(Items.glass_bottle,n)};
                return new JournalPlate(slots,new ItemStack(item,n),(n==1?"酿酒桶 · 单酿":"酿酒桶 · 混酿")+
                    (age==0?"  3 分钟":"  10 分钟"),true);
            }
            return null;
        }
        if(!("brew_barrel".equals(id)||"brew_yeast".equals(id)||"sobering_dose".equals(id)))return null;
        for(Object obj:CraftingManager.getInstance().getRecipeList()){
            if(!(obj instanceof ShapedRecipes || obj instanceof ShapelessRecipes))continue;
            ItemStack result=((IRecipe)obj).getRecipeOutput();
            if(result==null || result.getItem()!=item)continue;
            ItemStack[] cells=new ItemStack[9];
            if(obj instanceof ShapedRecipes){
                ShapedRecipes r=(ShapedRecipes)obj;
                if(r.recipeWidth>3 || r.recipeHeight>3)continue;
                for(int y=0;y<r.recipeHeight;y++)for(int x=0;x<r.recipeWidth;x++)
                    cells[3*y+x]=sample(r.recipeItems[y*r.recipeWidth+x]);
            }else{
                ShapelessRecipes r=(ShapelessRecipes)obj;
                if(r.recipeItems.size()>9)continue;
                for(int i=0;i<r.recipeItems.size();i++)cells[i]=sample((ItemStack)r.recipeItems.get(i));
            }
            return new JournalPlate(cells,result.copy(),obj instanceof ShapedRecipes?"工作台 · 有序合成":"工作台 · 无序合成",false);
        }
        return null;
    }
    private static ItemStack sample(ItemStack raw){
        if(raw==null)return null;
        ItemStack shown=raw.copy();
        if(shown.getMetadata()==32767)shown.setMetadata(0);
        return shown;
    }
}
