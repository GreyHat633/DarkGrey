package com.greyhat.dark_grey.client.render;

import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.item.*;
import com.greyhat.dark_grey.network.*;
import com.greyhat.dark_grey.combat.GunGear;
import static com.greyhat.dark_grey.combat.RelicCombat.*;
import static com.greyhat.dark_grey.item.ItemDepthGun.*;
import cpw.mods.fml.client.registry.ClientRegistry;
import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.eventhandler.*;
import cpw.mods.fml.common.gameevent.TickEvent;
import net.minecraft.client.*;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.item.ItemStack;
import net.minecraftforge.client.event.*;
import net.minecraftforge.common.MinecraftForge;
import org.lwjgl.input.*;
import java.util.List;

public final class DepthHud {
    private static final KeyBinding RELOAD=new KeyBinding("key.grey.reload",Keyboard.KEY_R,"key.categories.grey");
    private static final KeyBinding ATTACH=new KeyBinding("key.grey.optic",Keyboard.KEY_V,"key.categories.grey");
    private static final Minecraft mc=Minecraft.getMinecraft();
    private static float blend,oldSensitivity;
    private static boolean adjusted;
    private static int optic,slot=-1,autoTicks;
    private static String held="";
    private static long beamAt=-1;
    private static EntityPlayer finished;
    public static void detached(int caster,int serverAge){
        EntityPlayer p=mc.thePlayer;
        if(p==null || p.getEntityId()!=caster || serverAge>=1300)return;
        // The server owns completion. Clearing here also stops the local use animation.
        finished=p;beamAt=p.worldObj.getTotalWorldTime()+1300-serverAge;
        if("ignis".equals(id(p.getItemInUse()))){
            p.clearItemInUse();
            // A held use button must not immediately start another channel on the next tick.
            KeyBinding.setKeyBindState(mc.gameSettings.keyBindUseItem.getKeyCode(),false);
        }
    }
    public static void install(){
        MinecraftForge.EVENT_BUS.register(new ItemKinds());
        AnchorPreview.install();
        MinecraftForge.EVENT_BUS.register(new TacticalArmor());
        ClientRegistry.registerKeyBinding(RELOAD);ClientRegistry.registerKeyBinding(ATTACH);
        DepthHud h=new DepthHud();MinecraftForge.EVENT_BUS.register(h);FMLCommonHandler.instance().bus().register(h);
    }
    public static String reloadKey(){return net.minecraft.client.settings.GameSettings.getKeyDisplayString(RELOAD.getKeyCode());}
    public static String attachKey(){return net.minecraft.client.settings.GameSettings.getKeyDisplayString(ATTACH.getKeyCode());}
    public static void tips(ItemStack s,List lines){
        int power=SightSlot.zoom(s);
        for(int i=lines.size()-1;i>=0;i--){
            String l=String.valueOf(lines.get(i));
            if(l.contains("右键") && l.contains("装填"))lines.remove(i);
        }
        if(!AUTO.equals(id(s)))lines.add("§e"+net.minecraft.client.settings.GameSettings.getKeyDisplayString(RELOAD.getKeyCode())+" §7· 装填弹药");
        lines.add("§e"+attachKey()+" §7· 装卸瞄具   §b"+(power==0?"空槽":power+" 倍"));
        lines.add("§7Alt + 右键 · 打开枪械操作菜单");
        lines.add("§e按住右键 §7· "+(power==0?"装入瞄具后可开镜":"开镜，松开退出"));
    }
    static float sight(){return (float)AstralFx.ease(blend);}
    private static boolean down(KeyBinding k){
        int code=k.getKeyCode();return code<0?code>=-100 && Mouse.isButtonDown(code+100):code>0 && code<Keyboard.KEYBOARD_SIZE && Keyboard.isKeyDown(code);
    }
    // 1.7.10 stores only one KeyBinding per scan code. Keep our own rising edges too.
    private static final class Press {
        final KeyBinding key;
        private boolean held,pending;
        Press(KeyBinding k){key=k;}
        void tap(int code){if(code!=0 && key.getKeyCode()==code)pending=true;}
        boolean take(){
            boolean now=down(key);
            boolean pressed=pending || (now && !held);
            while(key.isPressed())pressed=true;
            pending=false;held=now;
            return pressed;
        }
    }
    private final Press optics=new Press(ATTACH),magazine=new Press(RELOAD);
    @SubscribeEvent public void key(cpw.mods.fml.common.gameevent.InputEvent.KeyInputEvent e){
        if(!Keyboard.getEventKeyState() || Keyboard.isRepeatEvent() || mc.currentScreen!=null)return;
        int code=Keyboard.getEventKey();
        optics.tap(code);magazine.tap(code);
    }
    private static boolean special(String k,EntityPlayer p){
        return p.isSneaking() && (SWAMP.equals(k)||PISTOL.equals(k));
    }
    @SubscribeEvent(priority=EventPriority.HIGH)
    public void mouse(MouseEvent e){
        EntityPlayer p=mc.thePlayer;
        if(!e.buttonstate || mc.currentScreen!=null || p==null)return;
        if(e.button==1 && (Keyboard.isKeyDown(Keyboard.KEY_LMENU)||Keyboard.isKeyDown(Keyboard.KEY_RMENU))
            && SightSlot.accepts(p.getHeldItem()) && !p.isUsingItem()){
            e.setCanceled(true);mc.displayGuiScreen(new GunMenu(p));return;
        }
        if(e.button>=0){optics.tap(e.button-100);magazine.tap(e.button-100);}
        if(e.button!=1)return;
        ItemStack s=p.getHeldItem();
        if(SightSlot.zoom(s)>0 && !special(id(s),p))e.setCanceled(true);
    }
    @SubscribeEvent public void update(TickEvent.ClientTickEvent e){
        if(e.phase!=TickEvent.Phase.END)return;
        EntityPlayer p=mc.thePlayer;
        SetNotice.tick(p,mc.currentScreen==null && !mc.gameSettings.hideGUI);
        if(p==null || p!=finished || beamAt<=p.worldObj.getTotalWorldTime()){finished=null;beamAt=-1;}
        boolean open=optics.take(),reload=magazine.take();
        if(p==null || !p.isEntityAlive() || mc.currentScreen!=null || !mc.inGameHasFocus){
            blend=0;slot=-1;autoTicks=0;return;
        }
        ItemStack s=p.getHeldItem();String k=id(s);int power=SightSlot.zoom(s);
        if(slot!=p.inventory.currentItem || !held.equals(k) || optic!=power){
            slot=p.inventory.currentItem;held=k;optic=power;blend=0;autoTicks=0;
        }
        if((open && SightSlot.accepts(s)) || (reload && s!=null && s.getItem() instanceof ItemRPGGun
                && !"bone_cannon".equals(k) && !AUTO.equals(k))){
            DarkGrey.NETWORK.sendToServer(new GunInput(open?1:0,slot));
        }
        boolean aim=power>0 && mc.gameSettings.thirdPersonView==0 && !p.isUsingItem()
            && !special(k,p) && down(mc.gameSettings.keyBindUseItem);
        blend=aim?Math.min(1,blend+(power<=2?.34F:.25F)):Math.max(0,blend-.4F);
        if(AUTO.equals(k) && down(mc.gameSettings.keyBindAttack)){
            if(++autoTicks>1 && autoTicks%2==1)DarkGrey.NETWORK.sendToServer(new ItanisModeSwitchMessage());
        }else autoTicks=0;
    }
    @SubscribeEvent public void lock(net.minecraftforge.event.entity.living.LivingEvent.LivingUpdateEvent e){
        if(e.entityLiving==mc.thePlayer && "ignis".equals(id(mc.thePlayer.getItemInUse()))
            && mc.thePlayer.getItemInUseDuration()<1200){
            mc.thePlayer.movementInput.moveForward=mc.thePlayer.movementInput.moveStrafe=0;
            mc.thePlayer.movementInput.jump=false;
            mc.thePlayer.motionX=mc.thePlayer.motionZ=0;
        }
    }
    @SubscribeEvent public void fov(FOVUpdateEvent e){
        if(blend>0 && optic>1 && e.entity==mc.thePlayer && mc.gameSettings.thirdPersonView==0){
            double base=Math.toRadians(mc.gameSettings.fovSetting)*.5;
            if(base>.05)e.newfov*=Math.atan(Math.tan(base)/(1+(optic-1)*sight()))/base;
        }
    }
    // Scale the vanilla mouse curve only around the render pass. Never persist a zoom sensitivity.
    @SubscribeEvent public void frame(TickEvent.RenderTickEvent e){
        if(adjusted){mc.gameSettings.mouseSensitivity=oldSensitivity;adjusted=false;}
        if(e.phase!=TickEvent.Phase.START || blend<=0 || mc.currentScreen!=null || mc.thePlayer==null)return;
        oldSensitivity=mc.gameSettings.mouseSensitivity;
        double factor=1+((optic==1?1.22:Math.pow(optic,.88))-1)*sight();
        mc.gameSettings.mouseSensitivity=(float)(((oldSensitivity*.6+.2)/Math.cbrt(factor)-.2)/.6);adjusted=true;
    }
    @SubscribeEvent public void pre(RenderGameOverlayEvent.Pre e){
        if(e.type==RenderGameOverlayEvent.ElementType.CROSSHAIRS && blend>.35F && mc.currentScreen==null)e.setCanceled(true);
    }
    private static String sec(long t){return (t/20)+"."+((t%20)/2)+" 秒";}
    @SubscribeEvent public void draw(RenderGameOverlayEvent.Post e){
        EntityPlayer p=mc.thePlayer;
        if(e.type!=RenderGameOverlayEvent.ElementType.ALL || p==null || mc.gameSettings.hideGUI || mc.currentScreen!=null)return;
        int w=e.resolution.getScaledWidth(),h=e.resolution.getScaledHeight(),x=w/2,y=h/2;
        SetNotice.draw(mc,x);
        if(p==finished && beamAt>p.worldObj.getTotalWorldTime()){
            String message="§6Ignis §f· 已解放  §e"+sec(beamAt-p.worldObj.getTotalWorldTime())+"后降下激光";
            mc.fontRenderer.drawStringWithShadow(message,x-mc.fontRenderer.getStringWidth(message)/2,h-64,0xffe599);
        }
        if(blend>.35F && optic>0)reticle(w,h,x,y);
        ItemStack s=p.getHeldItem();if(s==null)return;
        String k=id(s),label=null;
        NBTTagCompound n=s.hasTagCompound()?s.getTagCompound():null;
        long now=p.worldObj.getTotalWorldTime();
        if(s.getItem() instanceof ItemDepthGun){
            ItemDepthGun gun=(ItemDepthGun)s.getItem();
            int count=n==null?0:n.getInteger(COUNT),left=n==null?0:n.getInteger(LOAD);
            label="§f"+count+" §7/ "+gun.capacity;
            if(left>0)label+="  §e装填 "+sec(left);
            if(SWAMP.equals(k))label+="  §a"+(n!=null && n.getBoolean(GRENADE)?"榴弹":"霰弹");
            if(PISTOL.equals(k) && n!=null && n.getBoolean(DEAD))label+="  §d死神解构弹";
            if(RIFLE.equals(k) && count>0)label+="  §6下发 "+(50<<n.getInteger(POWER));
            if(CANNON.equals(k) && n!=null && (left>0||count>0)){
                int used=n.getInteger(HEAT);label+="  §6主炮 "+cannonPower(used)+(left>0?"  副炮 "+(6-used):"");
            }
            if(n!=null && n.getLong(COOLDOWN)>now+2)label+="  §7"+sec(n.getLong(COOLDOWN)-now);
        }
        if(WAND.equals(k))label="§c污秽  §f"+ItemDepthRelic.filth(s)+" / 10";
        if(TIDE.equals(k) && n!=null && n.getLong(FORM)>now){
            int hits=ItemDepthRelic.tideHits(s);
            label="§b妖刀 "+sec(n.getLong(FORM)-now)+"  §f"+hits+" / 3"+(hits==3?"  §e右键冲刺":"");
        }
        if(p.isUsingItem()){
            int ticks=p.getItemInUseDuration();
            if("ignis".equals(k))label="§6Ignis  "+(ticks<100?"引导":ticks<500?"火雨":ticks<1200?"流星":"法阵展开")+"  §f"+sec(Math.min(1200,ticks))+" / 60 秒";
            int max=ANCHOR.equals(k)?160:TIDE.equals(k)?100:PISTOL.equals(k)?40:"emberwake_bow".equals(k)?50:0;
            if(max>0)label=(PISTOL.equals(k)?"§d转化 ":"§b蓄力 ")+Math.min(100,ticks*100/max)+"%";
            if(ANCHOR.equals(k))label+=AnchorPreview.hooked?"  §b可牵引":"  §7未钩住 · 不牵引";
        }
        if(label==null)return;
        int half=mc.fontRenderer.getStringWidth(label)/2,top=h-Math.max(79,net.minecraftforge.client.GuiIngameForge.left_height+18);
        Gui.drawRect(x-half-5,top-3,x+half+6,top+12,0xb0101722);
        mc.fontRenderer.drawStringWithShadow(label,x-half,top,0xffffff);
    }
    private static void reticle(int w,int h,int x,int y){
        int a=(int)(242*sight())<<24,r=(int)(h*(.46-.06*sight()));
        int tint=a|(optic==1?0xff3838:optic==2?0xffba56:optic==4?0x6fffee:0xe399ff);
        if(optic>1){
            int shade=(int)(sight()*(optic==2?114:210))<<24|0x060b14;
            for(int i=0;i<h;i+=2){
                int dy=i-y,dx=(int)Math.sqrt(Math.max(0,r*r-dy*dy));
                Gui.drawRect(0,i,x-dx,i+2,shade);Gui.drawRect(x+dx,i,w,i+2,shade);
                if(dx>0){Gui.drawRect(x-dx,i,x-dx+2,i+2,a|0x1d2630);Gui.drawRect(x+dx-2,i,x+dx,i+2,a|0x1d2630);}
            }
            for(int s:new int[]{-1,1}){
                Gui.drawRect(x+s*5,y,x+s*r,y+1,a|0x101218);
                Gui.drawRect(x,y+s*5,x+1,y+s*r,a|0x101218);
                for(int j=1;j<6;j++){
                    int d=s*j*r/7,u=j%2==0?3:2;
                    Gui.drawRect(x+d,y-u,x+d+1,y+u+1,tint);Gui.drawRect(x-u,y+d,x+u+1,y+d+1,tint);
                }
            }
        }else{
            Gui.drawRect(x-19,y+11,x+20,y+13,a|0x26303c);
            Gui.drawRect(x-19,y-9,x-17,y+11,a|0x26303c);Gui.drawRect(x+18,y-9,x+20,y+11,a|0x26303c);
        }
        Gui.drawRect(x-1,y-1,x+2,y+2,a|0x12121f);Gui.drawRect(x,y,x+1,y+1,tint);
        mc.fontRenderer.drawStringWithShadow(optic+"×",x+8,y+6,tint);
    }
}
