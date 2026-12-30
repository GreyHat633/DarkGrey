package com.greyhat.dark_grey.block;

import java.util.List;
import java.util.Random;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.entity.EntityTideBubble;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.Item;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.ItemStack;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

/** A rooted, submerged block. Its only server timer is a scheduled block update. */
public class BlockTideBloom extends Block {
    public static final String ID = "tide_bloom";
    public static final int INTERVAL = 100;
    public static final double RANGE = 8.0;
    public static int renderId = -1;

    public BlockTideBloom() {
        this(Material.water);
    }
    protected BlockTideBloom(Material material) {
        super(material);
        setUnlocalizedName("dark_grey:" + ID);
        setTextureName("wool_colored_light_blue");
        setCreativeTab(DarkGrey.plantTab);
        setBlockBounds(.075F, 0, .075F, .925F, .94F, .925F);
        setHardness(.3F);
        setStepSound(soundTypeGrass);
        setLightOpacity(3);
        setLightLevel(.34F);
    }

    @Override public int getRenderType() { return renderId; }
    @Override public boolean isOpaqueCube() { return false; }
    @Override public boolean renderAsNormalBlock() { return false; }
    @Override public boolean isReplaceable(IBlockAccess w, int x, int y, int z) { return false; }
    @Override public AxisAlignedBB getCollisionBoundingBoxFromPool(World w,int x,int y,int z) { return null; }

    @Override public boolean canPlaceBlockAt(World w, int x, int y, int z) {
        Block b = w.getBlock(x, y, z);
        return (b == Blocks.water || b == Blocks.flowing_water) && canBlockStay(w, x, y, z);
    }
    @Override public boolean canBlockStay(World w, int x, int y, int z) {
        return y > 0 && y < 255 && w.getBlock(x,y+1,z).getMaterial() == Material.water
            && w.isSideSolid(x, y-1, z, ForgeDirection.UP);
    }

    public static boolean open(int metadata) { return metadata==8 || metadata==10; }
    public static boolean hasFruit(int metadata) { return metadata!=9 && metadata!=10; }
    public static int state(boolean open,boolean ripe) { return ripe ? (open?8:0) : (open?10:9); }
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float a,float b,float c) {
        if (w.isRemote) return true;
        if (!rooted(w,x,y,z)) return false;
        pickFruit(w,x,y,z,p);
        return true;
    }
    public boolean pickFruit(World w,int x,int y,int z,EntityPlayer p){
        if(w.isRemote || w.getBlock(x,y,z)!=this || !canBlockStay(w,x,y,z))return false;
        harvest(w,x,y,z,p,com.greyhat.dark_grey.item.ItemTideMeal.fruit,.90);
        return true;
    }

    // Reserve the harvest before posting Forge's join event. If the drop is rejected,
    // keep the mature mesh and allow another attempt without waiting three minutes.
    protected final boolean harvest(World w,int x,int y,int z,EntityPlayer p,Item product,double height){
        if(w.isRemote || product==null)return false;
        BloomHarvests data=BloomHarvests.get(w);
        long key=BloomHarvests.pos(x,y,z);
        if(!data.pick(key,w.getTotalWorldTime()))return false;
        boolean spawned=false;
        try {
            double dx=p.posX-(x+.5),dz=p.posZ-(z+.5);
            double scale=.085/Math.max(.2,Math.sqrt(dx*dx+dz*dz));
            EntityItem drop=new EntityItem(w,x+.5,y+height,z+.5,new ItemStack(product,1));
            drop.motionX=dx*scale;
            drop.motionY=height<.4 ? -.035 : .10;
            drop.motionZ=dz*scale;
            drop.delayBeforeCanPickup=10;
            spawned=w.spawnEntityInWorld(drop);
        } finally {
            if(!spawned)data.clear(key);
        }
        if(!spawned)return false;
        if(w.getBlock(x,y,z)==this){
            int meta=w.getBlockMetadata(x,y,z);
            w.setBlockMetadataWithNotify(x,y,z,state(open(meta),false),2);
        }else data.clear(key);
        w.playSoundEffect(x+.5,y+height,z+.5,"random.pop",.45F,1.26F);
        return true;
    }
    @Override public void breakBlock(World w,int x,int y,int z,Block old,int metadata) {
        if(!w.isRemote)BloomClock.forget(w,x,y,z);
        if (!w.isRemote && !hasFruit(metadata)) BloomHarvests.get(w).clear(BloomHarvests.pos(x,y,z));
        super.breakBlock(w,x,y,z,old,metadata);
    }
    @Override public void onBlockAdded(World w,int x,int y,int z) {
        if (!w.isRemote) BloomClock.after(w,x,y,z,this,INTERVAL);
    }
    @Override public boolean removedByPlayer(World w, EntityPlayer p,int x,int y,int z,boolean harvest) {
        return w.setBlock(x,y,z,Blocks.water,0,w.isRemote ? 11 : 3);
    }
    protected boolean inWater(World w,int x,int y,int z){
        return w.getBlock(x,y+1,z).getMaterial()==Material.water;
    }
    protected boolean rooted(World w,int x,int y,int z) {
        if (w.isRemote || w.getBlock(x,y,z) != this) return false;
        if (canBlockStay(w,x,y,z)) return true;
        // Do not create a water source on dry land when a map editor places the block.
        boolean submerged = inWater(w,x,y,z);
        w.setBlock(x,y,z,submerged ? Blocks.water : Blocks.air,0,3);
        dropBlockAsItem(w,x,y,z,0,0);
        return false;
    }
    @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor) {
        rooted(w,x,y,z);
    }

    int clockInterval(){return INTERVAL;}
    @Override public void updateTick(World w,int x,int y,int z,Random rng) {
        if(w.isRemote || BloomClock.waiting(w,x,y,z,this))return;
        if (!rooted(w,x,y,z)) return;
        BloomClock.after(w,x,y,z,this,INTERVAL);
        double cx=x+.5, cy=y+.8, cz=z+.5;
        AxisAlignedBB area=AxisAlignedBB.getBoundingBox(cx-RANGE,cy-RANGE,cz-RANGE,
            cx+RANGE,cy+RANGE,cz+RANGE);
        double best=RANGE*RANGE;
        EntityLivingBase nearest=null;
        for (Object o:w.getEntitiesWithinAABB(EntityLivingBase.class,area)) {
            EntityLivingBase t=(EntityLivingBase)o;
            double d=EntityTideBubble.distanceSq(t,cx,cy,cz);
            if (d<=best && (nearest==null || d<best) && EntityTideBubble.eligible(t)) {
                best=d;
                nearest=t;
            }
        }
        // Water treats metadata 0 and 8..15 as the same flow level.
        int meta=w.getBlockMetadata(x,y,z);
        boolean ripe=hasFruit(meta) || BloomHarvests.get(w).ready(BloomHarvests.pos(x,y,z),w.getTotalWorldTime());
        int bloom=state(nearest!=null,ripe);
        if (meta!=bloom) w.setBlockMetadataWithNotify(x,y,z,bloom,2);
        if (nearest!=null) w.spawnEntityInWorld(new EntityTideBubble(w,cx,cy,cz,nearest));
    }

    @Override @SideOnly(Side.CLIENT)
    public void randomDisplayTick(World w,int x,int y,int z,Random rng) {
        com.greyhat.dark_grey.client.render.ReefLight.show(w,x,y,z,8,rng);
        if (rng.nextInt(5)==0) w.spawnParticle("bubble",x+.35+rng.nextFloat()*.3,
            y+.85,z+.35+rng.nextFloat()*.3,0,.035,0);
    }

    public static final class PlantItem extends ItemBlock {
        public PlantItem(Block b) { super(b); }
        @Override @SideOnly(Side.CLIENT)
        public String getItemStackDisplayName(ItemStack s) { return "§3"+super.getItemStackDisplayName(s); }
        @Override @SideOnly(Side.CLIENT)
        public void addInformation(ItemStack s, EntityPlayer p, List lines, boolean advanced) {
            lines.add("§8长在海底岩石缝里的花");
            lines.add("§8花心里一次只结一颗果子");
            lines.add("§8即便摘掉果子，花里冒出的水泡");
            lines.add("§8还是会追着采果的人跑");
            lines.add("");
            lines.add("§7类型  §b水生植物");
            lines.add("§3右键种在水下坚实方块上，花顶需保留一格水");
            lines.add("§d右键摘落 1 颗蚀潮果，靠近拾取。3 分钟再生，期间仍会攻击");
            lines.add("§b每 5 秒 §7向 8 格内最近的水下玩家或敌对怪物发射追踪水泡");
            lines.add("§7遇墙消散，命中造成 5 点基础伤害，附加 1 层减压症");
            lines.add("§7五层爆发 · 怪物 400，玩家最大生命的 5%（1～10 点）");
        }
    }
}
