package com.greyhat.dark_grey.block;

import java.util.List;
import java.util.Random;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.potion.Potion;
import net.minecraft.potion.PotionEffect;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.DamageSource;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import com.greyhat.dark_grey.entity.EntityTideBubble;
import com.greyhat.dark_grey.mark.MarkManager;
import com.greyhat.dark_grey.mark.api.MarkApplyContext;
import com.greyhat.dark_grey.mark.type.DepthMark;

/** Water-compatible rooted plants. No ticking tile, no server animation and no world generation. */
public final class BlockReefPlant extends BlockTideBloom {
    public static final int LAMP=0,CAP=1,FAN=2,LILY=3,VINE=4,FERN=5,LOTUS=6,BELL=7;
    private final int kind,interval,range;
    private final Item part;
    private final String[] lore;
    private final String action,id;
    @SideOnly(Side.CLIENT) private IIcon picked;
    public BlockReefPlant(int kind,String id,String lore,String action,int period,int range,float emission,Item part){
        this.kind=kind;this.interval=period;this.range=range;this.part=part;
        this.lore=lore.split("[|]");this.action=action;this.id=id;
        setUnlocalizedName("dark_grey:"+id);
        setTextureName("dark_grey:"+id);
        setLightLevel(emission);
        setBlockBounds(.05F,0,.05F,.95F,1,.95F);
    }
    // All reef species share the bloom's 3D renderer and its inventory transform.
    public int plantKind(){return kind;}
    @SideOnly(Side.CLIENT) private IIcon glints;
    @SideOnly(Side.CLIENT) public IIcon glints(){return glints;}
    @Override @SideOnly(Side.CLIENT)
    public void registerIcons(IIconRegister r){
        super.registerIcons(r);
        picked=r.registerIcon("dark_grey:"+id+"_picked");
        glints=r.registerIcon("dark_grey:reef_glints");
    }
    @Override @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side,int meta){return hasFruit(meta)?blockIcon:picked;}
    private boolean hanging(){return kind==LAMP || kind==BELL;}
    @Override public boolean canBlockStay(World w,int x,int y,int z){
        if(!hanging())return super.canBlockStay(w,x,y,z);
        return y>0 && y<255 && w.getBlock(x,y-1,z).getMaterial()==Material.water &&
            w.isSideSolid(x,y+1,z,ForgeDirection.DOWN);
    }
    @Override protected boolean inWater(World w,int x,int y,int z){
        return w.getBlock(x,y+(hanging()?-1:1),z).getMaterial()==Material.water;
    }
    @Override public void onBlockAdded(World w,int x,int y,int z){
        if(!w.isRemote && interval>0)BloomClock.after(w,x,y,z,this,interval);
    }
    @Override public void breakBlock(World w,int x,int y,int z,Block b,int meta){
        if(!w.isRemote && kind==LILY)BloomHarvests.air(w).clear(BloomHarvests.pos(x,y,z));
        super.breakBlock(w,x,y,z,b,meta);
    }
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float a,float b,float c){
        if(w.isRemote)return true;
        if(!rooted(w,x,y,z))return false;
        long key=BloomHarvests.pos(x,y,z),now=w.getTotalWorldTime();
        if(kind==LILY && !p.isSneaking()){
            if(BloomHarvests.air(w).pick(key,now,600)){
                p.setAir(300);
                w.addBlockEvent(x,y,z,this,1,0);
                w.playSoundEffect(x+.5,y+.5,z+.5,"random.fizz",.28F,1.75F);
            }
            return true;
        }
        return pickFruit(w,x,y,z,p);
    }
    @Override public boolean pickFruit(World w,int x,int y,int z,EntityPlayer p){
        if(w.isRemote || (kind==LILY && !p.isSneaking()) || w.getBlock(x,y,z)!=this || !canBlockStay(w,x,y,z))return false;
        if(harvest(w,x,y,z,p,part,hanging()?.18:.73) && interval==0)
            BloomClock.after(w,x,y,z,this,BloomHarvests.REGROW);
        return true;
    }
    int clockInterval(){return interval;}
    @Override public void updateTick(World w,int x,int y,int z,Random rng){
        if(w.isRemote || BloomClock.waiting(w,x,y,z,this))return;
        if(!rooted(w,x,y,z))return;
        int m=w.getBlockMetadata(x,y,z);
        boolean ripe=hasFruit(m) || BloomHarvests.get(w).ready(BloomHarvests.pos(x,y,z),w.getTotalWorldTime());
        boolean pulling=kind==LOTUS && open(m);
        boolean start=false;
        if(interval>0)start=activate(w,x,y,z,pulling);
        int next=state(start,ripe);
        if(next!=m)w.setBlockMetadataWithNotify(x,y,z,next,2);
        if(interval>0)BloomClock.after(w,x,y,z,this,start?12:pulling?interval-12:interval);
        else if(!ripe)BloomClock.after(w,x,y,z,this,100);
    }
    private boolean activate(World w,int x,int y,int z,boolean pulling){
        double cx=x+.5,cy=y+.52,cz=z+.5;
        AxisAlignedBB area=AxisAlignedBB.getBoundingBox(cx-range,cy-range,cz-range,cx+range,cy+range,cz+range);
        EntityLivingBase nearest=null;
        double best=Double.MAX_VALUE;
        for(Object obj:w.getEntitiesWithinAABB(EntityLivingBase.class,area)){
            EntityLivingBase t=(EntityLivingBase)obj;
            double d=EntityTideBubble.distanceSq(t,cx,cy,cz);
            if(d>range*range || !EntityTideBubble.eligible(t))continue;
            if(d<best){best=d;nearest=t;}
            if(kind==VINE){
                if(!com.greyhat.dark_grey.mark.type.MealWard.has(t,com.greyhat.dark_grey.mark.type.MealWard.FOOTING)){
                    t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,30,9));
                    t.motionX=0;t.motionZ=0;t.velocityChanged=true;
                }
                t.attackEntityFrom(new DamageSource(id),3F);
            }else if(kind==LOTUS){
                if(!pulling){
                    double scale=Math.min(.42,1.25/Math.max(.1,Math.sqrt(d)));
                    t.motionX=(cx-t.posX)*scale;t.motionZ=(cz-t.posZ)*scale;
                    t.motionY=(cy-(t.boundingBox.minY+t.boundingBox.maxY)*.5)*scale;
                    t.velocityChanged=true;
                }else t.attackEntityFrom(new DamageSource(id),5F);
            }else if(kind==BELL && t.attackEntityFrom(new DamageSource(id),8F) && t.isEntityAlive()){
                // Use the plant-specific player cap, never the 400 point weapon burst.
                MarkManager.apply(t,DepthMark.PRESSURE,new MarkApplyContext.Builder()
                    .applicationId(BlockTideBloom.ID).worldTime(w.getTotalWorldTime())
                    .requestedStacks(1).refreshDuration(true).build());
            }
        }
        if(nearest==null)return false;
        if(kind==FERN)w.spawnEntityInWorld(EntityTideBubble.spine(w,cx,cy,cz,nearest));
        w.addBlockEvent(x,y,z,this,pulling?3:2,0);
        if(kind==BELL)w.playSoundEffect(cx,cy,cz,"note.harp",.65F,.56F);
        return kind==LOTUS && !pulling;
    }

    // One vanilla block event per activation. The server never sends per-particle messages.
    @Override public boolean onBlockEventReceived(World w,int x,int y,int z,int event,int data){
        if(w.isRemote)burst(w,x+.5,y+.5,z+.5,event);
        return true;
    }
    @SideOnly(Side.CLIENT)
    private void burst(World w,double x,double y,double z,int event){
        int n=kind==BELL?48:kind==LOTUS?32:16;
        for(int i=0;i<n;i++){
            double a=i*Math.PI*2/n,dx=Math.cos(a),dz=Math.sin(a);
            boolean draw=kind==LOTUS && event==2;
            double r=draw?2.5:kind==VINE?1.7:.25;
            double speed=draw?-.34:kind==BELL?.65:.14;
            w.spawnParticle("bubble",x+r*dx,y+(w.rand.nextFloat()-.5)*.4,z+r*dz,
                speed*dx,kind==LILY?.25:.03,speed*dz);
            if(kind==BELL || kind==LOTUS || kind==VINE){
                double rr=kind==BELL?range:kind==VINE?2.5:1.2;
                w.spawnParticle("reddust",x+rr*dx,y,z+rr*dz,kind==BELL?.64:.1,.31,kind==VINE?.52:1);
            }
        }
    }
    @Override @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w,int x,int y,int z,Random r){
        com.greyhat.dark_grey.client.render.ReefLight.show(w,x,y,z,kind,r);
        if(kind==CAP && r.nextInt(4)==0)w.spawnParticle("suspended",x+r.nextDouble(),y+.64,z+r.nextDouble(),0,.02,0);
        else if((kind==LILY || kind==LAMP) && r.nextInt(8)==0)
            w.spawnParticle("bubble",x+.5,y+.5,z+.5,0,.05,0);
    }
    public static final class Seed extends ItemBlock {
        private final BlockReefPlant plant;
        public Seed(Block b){super(b);plant=(BlockReefPlant)b;}
        @Override @SideOnly(Side.CLIENT)
        public String getItemStackDisplayName(ItemStack s){return "§3"+super.getItemStackDisplayName(s);}
        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
            for(String l:plant.lore)out.add("§8"+l);
            out.add("");out.add("§7类型  §b水生植物  §7· 高 1 格");
            out.add(plant.hanging()?"§3右键种在水下坚实方块底面，下方需留一格水":"§3右键种在水下坚实方块顶面，上方需留一格水");
            String name=net.minecraft.util.EnumChatFormatting.getTextWithoutFormattingCodes(new ItemStack(plant.part).getDisplayName());
            out.add("§d"+(plant.kind==LILY?"潜行右键":"右键")+"摘落 1 份"+name+"，靠近拾取。3 分钟再生");
            if(plant.interval>0)out.add("§b目标  §7水下玩家和敌对怪物，采后仍会攻击");
            out.add("§7"+plant.action);
        }
    }
}
