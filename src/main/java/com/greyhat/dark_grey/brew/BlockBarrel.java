package com.greyhat.dark_grey.brew;
import java.util.List;
import cpw.mods.fml.relauncher.*;
import com.greyhat.dark_grey.DarkGrey;
import net.minecraft.block.*;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.*;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.world.World;

public final class BlockBarrel extends BlockContainer {
    @SideOnly(Side.CLIENT) private IIcon lid;
    BlockBarrel(){
        super(Material.wood);
        setUnlocalizedName("dark_grey:brew_barrel");
        setTextureName("dark_grey:brew_barrel");
        setStepSound(soundTypeWood);
        setHardness(2.5F);
        setCreativeTab(DarkGrey.foodTab);
    }
    @Override public TileEntity createNewTileEntity(World w,int m){return new BrewVat();}
    @Override @SideOnly(Side.CLIENT) public void registerIcons(IIconRegister r){
        super.registerIcons(r);lid=r.registerIcon("dark_grey:brew_lid");
    }
    @Override @SideOnly(Side.CLIENT) public IIcon getIcon(int side,int meta){return side<2?lid:blockIcon;}
    @Override public boolean onBlockActivated(World w,int x,int y,int z,EntityPlayer p,int side,float a,float b,float c){
        if(!w.isRemote && w.getTileEntity(x,y,z) instanceof BrewVat)p.openGui(DarkGrey.instance,2,w,x,y,z);
        return true;
    }
    @Override public void breakBlock(World w,int x,int y,int z,Block block,int meta){
        TileEntity te=w.getTileEntity(x,y,z);
        if(!w.isRemote && te instanceof BrewVat){
            BrewVat vat=(BrewVat)te;
            for(int i=0;i<vat.getSizeInventory();i++){
                ItemStack s=vat.getStackInSlotOnClosing(i);
                if(s!=null)w.spawnEntityInWorld(new EntityItem(w,x+.5,y+.55,z+.5,s));
            }
        }
        super.breakBlock(w,x,y,z,block,meta);
    }
    public static final class Placement extends ItemBlock{
        public Placement(Block b){super(b);}
        @Override @SideOnly(Side.CLIENT) public void addInformation(ItemStack s,EntityPlayer p,List out,boolean adv){
            out.add("§8木板里渗着一股熟透的果香");
            out.add("§7右键打开 · 放入植物食材、水桶与酒曲");
            out.add("§7单酿或混酿 · 每批最多 4 瓶");
            out.add("§7新酿 3 分钟 · 陈酿 10 分钟 · 玻璃瓶装瓶");
            out.add("§6拆桶前请装瓶，桶中未装的酒将洒掉");
            out.add("§7详细配方见《灰之行记》");
        }
    }
}