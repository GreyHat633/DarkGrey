package com.greyhat.dark_grey.block;

import java.util.*;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.*;
import net.minecraft.entity.monster.IMob;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.item.*;
import net.minecraft.potion.*;
import net.minecraft.util.*;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import cpw.mods.fml.relauncher.*;
import com.greyhat.dark_grey.combat.RelicCombat;
import com.greyhat.dark_grey.mark.type.*;

/** A column shares a single scheduled root. Upper sections are passive and have no collision. */
public final class BlockWildBloom extends BlockTideBloom {
    public static final int CORAL=0,CUP=1,DOE=2,HONEY=3,GLAZE=4,PINE=5,STORM=6,REED=7,ANEMONE=8,LANTERN=9;
    public static final int HEARTH=10,BERRY=11,AURORA=12,FANG=13,BELL=14,EYE=15,SAC=16,CHIME=17,
        LEECH=18,CROWN=19,ICECUP=20,FIN=21,GILLS=22,MAW=23,COUNT=24;
    private boolean chaos(){return (kind>=EYE && kind<=CROWN) || kind==GILLS || kind==MAW;}
    private boolean snowAttack(){return kind==FANG || kind==BELL || kind==FIN;}
    private boolean support(){return kind<GLAZE || kind==HEARTH || kind==BERRY || kind==ICECUP;}
    private boolean aimed(){return kind==GLAZE || kind==FANG || kind==EYE || kind==FIN || kind==GILLS;}
    private boolean telegraph(){return aimed() || kind==BELL || kind==CHIME || kind==CROWN || kind==MAW;}
    private static boolean survival(EntityPlayer p){
        if(p instanceof net.minecraftforge.common.util.FakePlayer)return false;
        return !(p instanceof net.minecraft.entity.player.EntityPlayerMP) ||
            ((net.minecraft.entity.player.EntityPlayerMP)p).theItemInWorldManager.getGameType()==net.minecraft.world.WorldSettings.getGameTypeById(0);
    }
    public final int kind,height,period,range,color,tip;
    private final String id,lore,action;
    private final Item part;
    private final boolean sea;
    @SideOnly(Side.CLIENT) private IIcon spark;
    private static boolean aquatic(int k){return k==CORAL||k==CUP||k==ANEMONE||k>=ICECUP;}
    public BlockWildBloom(int k,String name,int h,int seconds,int r,int rgb,int accent,String desc,String effect,Item part){
        super(aquatic(k)?Material.water:Material.plants);
        kind=k;id=name;height=h;period=seconds*20;range=r;color=rgb;tip=accent;
        sea=aquatic(k);lore=desc;action=effect;this.part=part;
        setUnlocalizedName("dark_grey:"+id);setTextureName("dark_grey:"+id);
        setLightOpacity(sea?3:0);setLightLevel(k==AURORA?.8F:k==LANTERN?.66F:sea?.38F:chaos()?.31F:.18F);
        setBlockBounds(.06F,0,.06F,.94F,1,.94F);
    }
    @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r){
        super.registerIcons(r);spark=r.registerIcon("dark_grey:reef_glints");
    }
    @SideOnly(Side.CLIENT) public IIcon glints(){return spark;}
    public static int level(int m){return m>=11?1+(m-11)%2:0;}
    public static boolean ripe(int m){return m<11?hasFruit(m):m<13;}
    private static int segment(int i,boolean ripe){return 10+i+(ripe?0:2);}
    private boolean free(World w,int x,int y,int z){
        Block b=w.getBlock(x,y,z);
        return sea?b==Blocks.water||b==Blocks.flowing_water:w.isAirBlock(x,y,z);
    }
    private boolean base(World w,int x,int y,int z){
        return y>0 && y+height<256 && w.isSideSolid(x,y-1,z,ForgeDirection.UP)
            && (!sea||w.getBlock(x,y+height,z).getMaterial()==Material.water);
    }
    @Override public boolean canPlaceBlockAt(World w,int x,int y,int z){
        if(!base(w,x,y,z))return false;
        for(int i=0;i<height;i++)if(!free(w,x,y+i,z))return false;
        return true;
    }
    @Override public boolean canBlockStay(World w,int x,int y,int z){
        if(w.getBlock(x,y,z)!=this)return canPlaceBlockAt(w,x,y,z);
        y-=level(w.getBlockMetadata(x,y,z));
        if(!base(w,x,y,z))return false;
        for(int i=0;i<height;i++)if(w.getBlock(x,y+i,z)!=this||level(w.getBlockMetadata(x,y+i,z))!=i)return false;
        return true;
    }
    @Override public void onBlockAdded(World w,int x,int y,int z){
        if(w.isRemote||level(w.getBlockMetadata(x,y,z))!=0)return;
        for(int i=1;i<height;i++){
            if(free(w,x,y+i,z))w.setBlock(x,y+i,z,this,segment(i,true),2);
        }
        if(period>0)BloomClock.after(w,x,y,z,this,period);
    }
    private void clear(World w,int x,int y,int z){
        // Avoid creating water sources if a map editor has moved the plant onto dry land.
        boolean wet=sea && w.getBlock(x,y+1,z).getMaterial()==Material.water;
        if(w.getBlock(x,y,z)==this)w.setBlock(x,y,z,wet?Blocks.water:Blocks.air,0,2);
    }
    @Override public void breakBlock(World w,int x,int y,int z,Block old,int m){
        int origin=y-level(m);
        super.breakBlock(w,x,y,z,old,m);
        if(w.isRemote)return;
        for(int i=0;i<height;i++)if(origin+i!=y && w.getBlock(x,origin+i,z)==this &&
                level(w.getBlockMetadata(x,origin+i,z))==i)clear(w,x,origin+i,z);
    }
    @Override public boolean removedByPlayer(World w,EntityPlayer p,int x,int y,int z,boolean harvest){
        return w.setBlock(x,y,z,sea?Blocks.water:Blocks.air,0,w.isRemote?11:3);
    }
    @Override public void onNeighborBlockChange(World w,int x,int y,int z,Block neighbor){
        if(w.isRemote||w.getBlock(x,y,z)!=this||canBlockStay(w,x,y,z))return;
        clear(w,x,y,z);dropBlockAsItem(w,x,y,z,0,0);
    }
    private void fruit(World w,int x,int y,int z,boolean ripe){
        for(int i=1;i<height;i++)if(w.getBlock(x,y+i,z)==this)
            w.setBlockMetadataWithNotify(x,y+i,z,segment(i,ripe),2);
    }
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float a,float b,float c){
        return w.isRemote || pickFruit(w,x,y,z,p);
    }
    @Override public boolean pickFruit(World w,int x,int y,int z,EntityPlayer p){
        if(w.isRemote || w.getBlock(x,y,z)!=this)return false;
        y-=level(w.getBlockMetadata(x,y,z));
        if(w.getBlock(x,y,z)==this && canBlockStay(w,x,y,z) && harvest(w,x,y,z,p,part,height-.23)){
            fruit(w,x,y,z,false);
            if(period==0)BloomClock.after(w,x,y,z,this,3600);
        }
        return true;
    }
    private static final class Aim {
        final double x,y,z;final long tick;
        Aim(EntityLivingBase e,long t){x=e.posX;y=e.boundingBox.minY+e.height*.5;z=e.posZ;tick=t;}
    }
    private final Map<World,Map<Long,Aim>> pending=new WeakHashMap<>();
    int clockInterval(){return period;}
    @Override public void updateTick(World w,int x,int y,int z,Random random){
        if(w.isRemote || BloomClock.waiting(w,x,y,z,this))return;
        if(w.isRemote || w.getBlock(x,y,z)!=this || level(w.getBlockMetadata(x,y,z))!=0)return;
        if(!canBlockStay(w,x,y,z)){onNeighborBlockChange(w,x,y,z,this);return;}
        int m=w.getBlockMetadata(x,y,z);
        long key=BloomHarvests.pos(x,y,z),now=w.getTotalWorldTime();
        boolean ready=hasFruit(m)||BloomHarvests.get(w).ready(key,now);
        if(ready!=hasFruit(m))fruit(w,x,y,z,ready);
        if(period==0){
            if(ready && !hasFruit(m))w.setBlockMetadataWithNotify(x,y,z,state(false,true),2);
            else if(!ready)BloomClock.after(w,x,y,z,this,20);
            return;
        }
        boolean warning=telegraph() && open(m);
        boolean begin=pulse(w,x,y,z,key,now,warning);
        int nm=state(begin,ready);
        if(m!=nm)w.setBlockMetadataWithNotify(x,y,z,nm,2);
        BloomClock.after(w,x,y,z,this,begin?20:warning?period-20:period);
    }
    private boolean eligible(EntityLivingBase t){
        if(!t.isEntityAlive() || t.isInsideOfMaterial(Material.water)!=sea)return false;
        if(t instanceof EntityPlayer){
            EntityPlayer p=(EntityPlayer)t;
            if(p.capabilities.isCreativeMode || p.capabilities.disableDamage || RelicCombat.protectedNow(t))return false;
            if((chaos() || kind==BERRY) && !survival(p))return false;
        }else if(support() || chaos() || !(t instanceof IMob))return false;
        if(kind==BERRY)return ((EntityPlayer)t).getFoodStats().needFood();
        if(kind==ICECUP)return t.getAir()<300;
        return !support() || t.getHealth()<t.getMaxHealth() || (kind==CUP && t.getAir()<300);
    }
    private static void heal(EntityLivingBase t,float amount){t.heal(amount);}
    private void frontier(World w,EntityLivingBase t,long now){
        if(support()){
            String key="GreyFloraCare"+kind;
            long end=t.getEntityData().getLong(key);
            if(end>now && end-now<=period)return;
            t.getEntityData().setLong(key,now+period);
            if(kind==HEARTH)heal(t,4);
            if(kind==BERRY)((EntityPlayer)t).getFoodStats().addStats(2,.25F);
            if(kind==ICECUP)t.setAir(Math.min(300,t.getAir()+80));
            return;
        }
        if(snowAttack()){
            boolean warm=MealWard.has(t,MealWard.WARM);
            if(!warm && !t.attackEntityFrom(DamageSource.magic,kind==FANG?6:kind==FIN?5:4))return;
            if(t.isEntityAlive() && !MealWard.has(t,MealWard.FOOTING))
                t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,kind==FANG?60:80,kind==BELL?2:1));
            return;
        }
        int damage=kind==CHIME?2:kind==SAC||kind==MAW?3:kind==LEECH||kind==CROWN?5:4;
        if(!t.attackEntityFrom(DamageSource.magic,damage)||!t.isEntityAlive())return;
        int venom=kind==SAC||kind==CROWN?3:kind==LEECH?4:kind==MAW?2:0;
        if(venom>0)DepthMark.give(t,"poison",venom,null);
        if(kind!=SAC && kind!=LEECH){
            ChaosMark.expose(t,null);
            if(kind==CHIME)ChaosMark.expose(t,null);
        }
    }
    private boolean pulse(World w,int x,int y,int z,long key,long now,boolean warning){
        double cx=x+.5,cy=y+height-.43,cz=z+.5;
        Vec3 src=Vec3.createVectorHelper(cx,cy,cz);
        Map<Long,Aim> map=aimed()?pending.computeIfAbsent(w,v->new HashMap<Long,Aim>()):null;
        Aim shot=warning && aimed()?map.remove(key):null;
        if(warning && aimed() && (shot==null || now-shot.tick>60))return false;
        AxisAlignedBB box=AxisAlignedBB.getBoundingBox(cx-range,cy-range,cz-range,cx+range,cy+range,cz+range);
        EntityLivingBase near=null;double best=Double.MAX_VALUE;
        boolean area=kind==CUP||kind==HONEY||kind==STORM||kind==LANTERN||kind==HEARTH||kind==ICECUP
            ||kind==SAC||kind==CHIME||kind==CROWN||kind==BELL||kind==MAW;
        boolean preparing=telegraph() && !warning;
        for(Object o:w.getEntitiesWithinAABB(EntityLivingBase.class,box)){
            EntityLivingBase t=(EntityLivingBase)o;
            if(!eligible(t))continue;
            double px=t.posX,py=t.boundingBox.minY+t.height*.5,pz=t.posZ;
            double d=src.squareDistanceTo(Vec3.createVectorHelper(px,py,pz));
            if(d>range*range || (!area && d>=best))continue;
            if(shot!=null && t.getDistanceSq(shot.x,shot.y-t.height*.5,shot.z)>1.3*1.3)continue;
            if((kind==REED||kind==ANEMONE) && t.getEntityData().getLong("GreyReedFree")>now)continue;
            if(RelicCombat.blockHit(w,src,Vec3.createVectorHelper(px,py,pz))!=null)continue;
            if(area && !preparing)apply(w,t,now);
            if(d<best){near=t;best=d;}
        }
        if(preparing && near!=null){
            if(!aimed()){
                w.addBlockEvent(x,y,z,this,3,range);
                w.playSoundEffect(cx,cy,cz,"note.pling",.3F,snowAttack()?1.7F:.65F);
                return true;
            }
            if(map.size()>256)map.values().removeIf(a->now-a.tick>60);
            map.put(key,new Aim(near,now));
            int angle=(int)Math.round(128*Math.atan2(near.posZ-cz,near.posX-cx)/Math.PI)&255;
            w.addBlockEvent(x,y,z,this,1,angle);
            w.playSoundEffect(cx,cy,cz,"random.fizz",.32F,1.7F);return true;
        }
        if(near!=null && !area)apply(w,near,now);
        if(near!=null || shot!=null || warning){
            if(aimed() || kind==PINE || kind==LEECH){
                double dx=(near!=null?near.posX:shot.x)-cx,dz=(near!=null?near.posZ:shot.z)-cz;
                double dy=(near!=null?near.boundingBox.minY+near.height*.5:shot.y)-cy;
                int yaw=(int)Math.round(128*Math.atan2(dz,dx)/Math.PI)&255;
                int span=Math.min(15,(int)Math.round(Math.sqrt(dx*dx+dz*dz)));
                int lift=Math.max(-6,Math.min(7,(int)Math.round(dy)));
                w.addBlockEvent(x,y,z,this,16*(lift+7)+span,yaw);
            }else w.addBlockEvent(x,y,z,this,2,0);
        }
        return false;
    }
    private void apply(World w,EntityLivingBase t,long now){
        if(kind>=HEARTH){frontier(w,t,now);return;}
        if(kind<GLAZE){
            String key="GreyFloraCare"+kind;
            long end=t.getEntityData().getLong(key);
            if(end>now && end-now<=period)return;
            t.getEntityData().setLong(key,now+period);
            if(kind==CORAL)heal(t,Math.max(2,Math.min(8,t.getMaxHealth()*.04F)));
            if(kind==CUP){heal(t,2);t.setAir(Math.min(300,t.getAir()+60));}
            if(kind==DOE)heal(t,Math.max(3,Math.min(12,t.getMaxHealth()*.06F)));
            if(kind==HONEY){heal(t,4);t.addPotionEffect(new PotionEffect(Potion.regeneration.id,60,0));}
            return;
        }
        float damage=kind==PINE?7:kind==REED?2:kind==ANEMONE||kind==LANTERN?3:4;
        if(!t.attackEntityFrom(DamageSource.magic,damage) || !t.isEntityAlive())return;
        if(kind==GLAZE)ChaosMark.expose(t,null);
        if(kind==STORM)t.addPotionEffect(new PotionEffect(Potion.weakness.id,60,0));
        if(kind==LANTERN)t.addPotionEffect(new PotionEffect(Potion.blindness.id,40,0));
        if((kind==REED || kind==ANEMONE) && !MealWard.has(t,MealWard.FOOTING)){
            int time=kind==REED?30:40;
            t.addPotionEffect(new PotionEffect(Potion.moveSlowdown.id,time,9));
            t.motionX=t.motionZ=0;t.velocityChanged=true;
            t.getEntityData().setLong("GreyReedFree",now+time+80);
        }
    }
    @Override public boolean onBlockEventReceived(World w,int x,int y,int z,int event,int data){
        if(w.isRemote)burst(w,x+.5,y+height-.43,z+.5,event,data);
        return true;
    }
    @SideOnly(Side.CLIENT) private void burst(World w,double x,double y,double z,int event,int data){
        if(event==3 || (event==2 && kind>=HEARTH)){
            boolean dual=kind==CROWN || kind==MAW;
            int dots=event==3?32:24;
            for(int i=0;i<dots;i++){
                double angle=2*Math.PI*i/dots;
                double radius=event==3?range:range*(.25+.7*((i*7)%dots)/dots);
                int rgb=dual && i%2==0?0xd18bff:tip;
                double h=event==3?y-height+.65:y+.15*Math.cos(angle*3);
                w.spawnParticle("reddust",x+Math.cos(angle)*radius,h,z+Math.sin(angle)*radius,
                    ((rgb>>16)&255)/255.,((rgb>>8)&255)/255.,(rgb&255)/255.);
                if(dual && event==3)w.spawnParticle("reddust",x+Math.cos(angle)*radius*.67,h+.12,
                    z+Math.sin(angle)*radius*.67,.64,.94,.21);
            }
            return;
        }
        double a=data*Math.PI/128;
        if(event>=16){
            for(int i=1;i<=24;i++){
                double f=i/24.,r=(event&15)*f;
                w.spawnParticle("reddust",x+Math.cos(a)*r,y+((event>>4)-7)*f,z+Math.sin(a)*r,
                   ((tip>>16)&255)/255.,((tip>>8)&255)/255.,(tip&255)/255.);
            }
            return;
        }
        for(int i=0;i<18;i++){
            double dir=event==1?a:Math.PI*2*i/18;
            double r=event==1?.2+i*.11:.38+i*.025;
            w.spawnParticle("reddust",x+Math.cos(dir)*r,y+(i%3)*.07,z+Math.sin(dir)*r,
                ((tip>>16)&255)/255.,((tip>>8)&255)/255.,(tip&255)/255.);
        }
    }
    @Override @SideOnly(Side.CLIENT) public void randomDisplayTick(World w,int x,int y,int z,Random r){
        if(level(w.getBlockMetadata(x,y,z))==height-1)
            com.greyhat.dark_grey.client.render.ReefLight.wild(w,x,y,z,this,r);
    }
    public static final class Seed extends ItemBlock{
        private final BlockWildBloom plant;
        public Seed(Block b){super(b);plant=(BlockWildBloom)b;}
        @Override @SideOnly(Side.CLIENT) public String getItemStackDisplayName(ItemStack s){return "§3"+super.getItemStackDisplayName(s);}
        @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List out,boolean more){
            for(String l:plant.lore.split("，"))out.add("§8"+l);
            out.add("");
            String region=plant.kind<HEARTH?"":plant.chaos()?"  §5混沌之地":"  §f雪山";
            out.add("§7类型  §b"+(plant.sea?"水生植物":"陆生植物")+region+"  §7· 高 "+plant.height+" 格");
            if(plant.sea)out.add("§3右键种在水下坚实方块顶面，水深至少 "+(plant.height+1)+" 格");
            else out.add("§3右键种在陆地坚实方块顶面，留出 "+plant.height+" 格空间");
            String name=EnumChatFormatting.getTextWithoutFormattingCodes(new ItemStack(plant.part).getDisplayName());
            out.add("§d右键摘落 1 份"+name+"，靠近拾取。3 分钟再生");
            if(plant.height>1)out.add("§d右键任意一段即可采收，整株共享一份");
            if(plant.period!=0){
                String targets=plant.chaos()?"仅生存玩家":plant.support()?"玩家":"玩家和敌对怪物";
                out.add("§b每 "+plant.period/20+" 秒  §7半径 "+plant.range+" 格 · "+targets);
                out.add("§7采后仍会"+(plant.support()?"提供补给":"攻击")+"，不穿墙");
            }
            for(String l:plant.action.split("[，。]"))out.add("§7"+l);
        }
    }
}
