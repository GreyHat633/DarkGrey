package com.greyhat.dark_grey.client.render;

import java.util.*;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.entity.RenderItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;
import org.lwjgl.opengl.GL11;
import cpw.mods.fml.common.registry.GameRegistry;
import com.greyhat.dark_grey.DarkGrey;
import com.greyhat.dark_grey.network.JournalSync;
import com.greyhat.dark_grey.journal.CollectionIndex;
import com.greyhat.dark_grey.client.render.GreyJournal.Entry;
import com.greyhat.dark_grey.client.render.GreyJournal.Line;

/** Left leaf: directory / search. Right leaf: one entry, with links to related pages. */
public final class GreyJournalScreen extends GuiScreen {
    private static final GreyJournal FULL=GreyJournal.load();
    private static final GreyJournal COLLECT=GreyJournal.load(true,false);
    private static final GreyJournal FINISHED=GreyJournal.load(true,true);
    private GreyJournal BOOK;
    private static volatile JournalSync reply;
    private static int nextSerial;
    private final int serial=++nextSerial;
    private final boolean collecting;
    private JournalSync state;
    private int rewardGroup=-1,age,waitForReply;
    private String feedback="";
    private final int[] totals=new int[6];

    public GreyJournalScreen(boolean collect){
        collecting=collect;BOOK=collect?COLLECT:FULL;
    }
    public static void receive(JournalSync s){reply=s;}
    private boolean known(String id){
        return !collecting || (state!=null && CollectionIndex.seen(state.flags,id));
    }
    private List<Entry> searchEntries(String term){
        List<Entry> hits=BOOK.filter(term);
        if(collecting){
            String word=term.trim().toLowerCase(Locale.ROOT);
            hits.removeIf(e->!known(e.id) && !e.title.toLowerCase(Locale.ROOT).contains(word)
                && !BOOK.groups.get(e.category).toLowerCase(Locale.ROOT).contains(word));
        }
        return hits;
    }
    private void request(int tier){
        DarkGrey.NETWORK.sendToServer(new JournalSync.Request(serial,tier));
        waitForReply=40;
    }
    private void sync(JournalSync packet){
        state=packet;waitForReply=0;turn.stop();prior=null;
        for(int i=0;i<6;i++)totals[i]=CollectionIndex.count(packet.flags,i);
        feedback=packet.result==2?"背包空间不足，可稍后再领":packet.result==1?"已领取，物品已放入背包":packet.result==3?"请核对领取条件":"";
        GreyJournal view=known(CollectionIndex.SECRET)?FINISHED:COLLECT;
        if(BOOK!=view){BOOK=view;selected=view.byId.get(selected.id);}
        if(matches!=null)matches=searchEntries(find.getText());
        rebuild();reveal();
    }
    private static final int INK=0x392b24, SEA=0x135956, RED=0x913d32, GOLD=0xad7945;
    private static final RenderItem ICONS=new RenderItem();
    private static final String[] bookmark={"grey_journal","grey_journal_collection"};
    private final Map<String,ItemStack> icons=new HashMap<>();
    private final Map<String,JournalPlate> diagrams=new HashMap<>();
    private JournalPlate plate;
    private final Deque<String> back=new ArrayDeque<>();
    private GuiTextField find;
    private int l,t,r,b,spine,x0,x1,listRows,rows,rowIndex,leaf;
    private int category=-1;
    private Entry selected;
    private List<Entry> matches;
    private List<Line> lines;
    private String tip;
    private boolean repeat,searching,turnForward;
    private final JournalTurn turn=new JournalTurn();
    private Spread prior;
    private final class Spread {
        final JournalPlate chart=plate;final Entry entry=selected;
        final int page=leaf,group=category,first=rowIndex,panel=rewardGroup;
        final List<Entry> hits=matches;
        final List<Line> text=lines;
        void restore(){rewardGroup=panel;plate=chart;selected=entry;leaf=page;category=group;rowIndex=first;matches=hits;lines=text;}
    }
    private void flip(boolean next){
        if(searching)return;
        turn.stop();prior=new Spread();turnForward=next;
    }

    @Override public boolean doesGuiPauseGame(){return false;}
    @Override public void initGui(){
        prior=null;turn.close();if(find==null)repeat=Keyboard.areRepeatEventsEnabled();
        Keyboard.enableRepeatEvents(true);
        String old=find==null?"":find.getText();
        int w=Math.min(width-12,448),h=Math.min(height-18,278);
        l=(width-w)/2;r=l+w;t=(height-h)/2;b=t+h;
        spine=l+w*43/100;
        x0=spine+12;x1=r-11;
        listRows=Math.max(1,(h-74)/13);rows=Math.max(2,(h-87)/11);
        find=new GuiTextField(fontRendererObj,l+14,t+26,spine-l-40,12);
        find.setMaxStringLength(48);find.setEnableBackgroundDrawing(false);find.setTextColor(0xff2b3936);
        find.setText(old);matches=old.trim().isEmpty()?null:searchEntries(old);
        if(selected==null){
            selected=BOOK.byId.get(bookmark[collecting?1:0]);
            if(selected==null)selected=BOOK.byId.get("grey_journal_collection");
            if(selected.category!=0)category=selected.category;
            if(collecting)request(-1);
        }
        rebuild();
        reveal();
    }
    @Override public void onGuiClosed(){prior=null;turn.close();Keyboard.enableRepeatEvents(repeat);}
    @Override public void updateScreen(){
        find.updateCursorCounter();
        if(!collecting)return;
        JournalSync incoming=reply;
        if(incoming!=null && incoming.serial==serial && incoming!=state)sync(incoming);
        if(waitForReply>0 && --waitForReply==0 && ++age<4)request(-1);
    }
    private void rebuild(){
        if(!known(selected.id)){
            leaf=0;plate=null;lines=Collections.singletonList(new Line("",INK));return;
        }
        if(!diagrams.containsKey(selected.id))
            diagrams.put(selected.id,JournalPlate.find(selected.id,GameRegistry.findItem(DarkGrey.MODID,selected.id)));
        plate=diagrams.get(selected.id);
        lines=GreyJournal.layout(selected,x1-x0,rows,fontRendererObj::getStringWidth,DepthHud.reloadKey(),DepthHud.attachKey(),plate==null?0:plate.barrel?5:7);
        leaf=Math.min(leaf,(lines.size()-1)/rows);
    }
    private List<Entry> entries(){return matches!=null?matches:category==-1?null:BOOK.sections.get(category);}
    private int count(){return entries()==null?BOOK.groups.size():entries().size();}
    private void reveal(){
        List<Entry> items=entries();
        int i=items==null?selected.category:items.indexOf(selected);
        rowIndex=i<0?0:i/listRows*listRows;
    }
    private void directory(){
        if(matches!=null || category>=0 || rewardGroup>=0)flip(false);
        rewardGroup=-1;
        find.setText("");find.setFocused(false);matches=null;category=-1;reveal();
    }
    private void open(Entry e,boolean remember){
        if(e==null)return;
        if(e!=selected||leaf!=0||rewardGroup>=0)flip(remember && (e.number>selected.number || e==BOOK.all.get(0)));
        if(remember && selected!=e){
            if(back.size()==32)back.removeLast();
            back.push(selected.id);
        }
        rewardGroup=-1;selected=e;bookmark[collecting?1:0]=e.id;leaf=0;
        if(matches==null || !matches.contains(e)){
            matches=null;find.setText("");category=e.category;
        }
        rebuild();reveal();
    }
    private void history(){
        if(rewardGroup>=0){flip(false);rewardGroup=-1;return;}
        if(back.isEmpty()){directory();return;}
        open(BOOK.byId.get(back.pop()),false);
    }
    private void move(int dir){
        if(rewardGroup>=0){int tab=rewardGroup+dir;if(tab>=0&&tab<6){flip(dir>0);feedback="";rewardGroup=tab;}return;}
        int next=leaf+dir;
        if(next>=0 && next*rows<lines.size()){flip(dir>0);leaf=next;return;}
        List<Entry> seq=matches==null?BOOK.all:matches;
        int index=seq.indexOf(selected)+dir;
        if(index<0 || index>=seq.size())return;
        open(seq.get(index),true);
        turnForward=dir>0;if(dir<0)leaf=(lines.size()-1)/rows;
    }
    private void scrollList(int dir){
        int n=rowIndex+dir*listRows;
        if(n>=0 && n<count()){flip(dir>0);rowIndex=n;}
    }
    private void search(){
        String s=find.getText().trim();
        matches=s.isEmpty()?null:searchEntries(s);
        category=-1;rowIndex=0;
        turn.stop();prior=null;searching=true;
        try{if(matches!=null && !matches.isEmpty())open(matches.get(0),false);}
        finally{searching=false;}
    }
    private static boolean in(int x,int y,int a,int b,int c,int d){return x>=a&&y>=b&&x<c&&y<d;}
    private void label(String text,int x,int y,int rgb){fontRendererObj.drawString(text,x,y,rgb);}
    private void center(String text,int x,int y,int rgb){label(text,x-fontRendererObj.getStringWidth(text)/2,y,rgb);}
    private void rule(int x,int y,int end){
        drawRect(x,y,end,y+1,0xffbf9b69);
        int p=(x+end)/2;
        drawRect(p-2,y-1,p+2,y+2,0xff916040);
    }
    private void button(String caption,int x,int y,int w,int mx,int my){
        boolean over=in(mx,my,x,y,x+w,y+14);
        drawRect(x,y,x+w,y+14,over?0xff206561:0xffdfc89a);
        center(caption,x+w/2,y+3,over?0xfff4d1:INK);
    }
    private void paper(){
        drawRect(l-3,t+3,r+5,b+6,0x60000000);
        drawRect(l-4,t-4,r+4,b+4,0xff171b25);
        drawRect(l-3,t-3,r+3,b+3,0xff235155);
        drawRect(l-2,t-2,r+2,b+2,0xff956a38);
        drawRect(l,t,r,b,0xffc19865);
        drawRect(l+1,t+1,r-1,b-2,0xfff6e9c6);
        drawRect(l+1,t+1,spine-3,b-2,0xffecdbb4);
        drawRect(spine-5,t,spine+6,b-1,0xffe3c997);
        drawRect(spine-2,t,spine+3,b-1,0xffc39f70);
        drawRect(spine,t,spine+1,b,0xff886442);
        for(int i=0;i<5;i++){
            int y=t+16+(b-t-32)*i/4;
            drawRect(spine-3,y,spine+4,y+2,0xff74452f);
            drawRect(spine-2,y,spine+3,y+1,0xffedcb90);
        }
        drawRect(r-32,t-3,r-22,t+16,0xff96392d);
        drawRect(r-31,t-2,r-30,t+15,0xffce7052);
        drawRect(r-29,t+7,r-25,t+10,0xfff1c56b);
        drawRect(r-28,t+6,r-26,t+11,0xfff1c56b);
        rule(x0,t+36,x1);rule(x0,b-45,x1);
    }
    private void icon(String id,int x,int y){
        if(!icons.containsKey(id)){
            Item item=GameRegistry.findItem(DarkGrey.MODID,id);
            icons.put(id,item==null?null:new ItemStack(item));
        }
        if(known(id))sprite(icons.get(id),x,y);
        else silhouette(icons.get(id),x,y);
    }
    private void silhouette(ItemStack item,int x,int y){
        GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try{
            GL11.glEnable(GL11.GL_COLOR_LOGIC_OP);GL11.glLogicOp(GL11.GL_CLEAR);
            GL11.glColorMask(true,true,true,false);
            GL11.glEnable(GL11.GL_ALPHA_TEST);GL11.glAlphaFunc(GL11.GL_GREATER,.10f);
            sprite(item,x,y);
        }finally{GL11.glPopAttrib();}
    }
    private void sprite(ItemStack s,int x,int y){
        if(s==null)return;
        GL11.glPushMatrix();GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS);
        try{
            GL11.glColor4f(1,1,1,1);GL11.glEnable(GL11.GL_DEPTH_TEST);
            RenderHelper.enableGUIStandardItemLighting();
            // Same inventory render path as GuiContainer, including Forge INVENTORY overrides.
            ICONS.renderItemAndEffectIntoGUI(fontRendererObj,mc.getTextureManager(),s,x,y);
        }finally{
            RenderHelper.disableStandardItemLighting();
            GL11.glPopAttrib();GL11.glPopMatrix();
        }
    }
    private void cell(ItemStack s,int x,int y,boolean result,int mx,int my){
        boolean hover=s!=null && in(mx,my,x,y,x+18,y+18);
        drawRect(x,y,x+18,y+18,result?0xff96652e:0xffa38962);
        drawRect(x+1,y+1,x+17,y+17,hover?0xfffff7d9:result?0xffedcb80:0xffd8c59c);
        String key=collecting && s!=null ? Item.itemRegistry.getNameForObject(s.getItem()) : null;
        if(key!=null && key.startsWith("dark_grey:") && !known(key.substring(10)))silhouette(s,x+1,y+1);
        else sprite(s,x+1,y+1);
        if(s!=null && s.stackSize>1){
            String n=String.valueOf(s.stackSize);
            fontRendererObj.drawStringWithShadow(n,x+17-fontRendererObj.getStringWidth(n),y+9,0xffffff);
        }
        if(hover)tip=s.getDisplayName()+(s.stackSize>1?" × "+s.stackSize:"");
    }
    private void diagram(int mx,int my){
        if(plate==null || leaf!=0 || rows<(plate.barrel?5:7))return;
        int mid=(x0+x1)/2,y=t+42;
        center(plate.title,mid,y,SEA);
        int a=mid-(plate.barrel?66:52),by=y+(plate.barrel?22:13);
        for(int i=0;i<plate.inputs.length;i++){
            int xx=a+18*(plate.barrel?i:i%3);
            if(plate.barrel)center(i==0?"主":i==1?"辅":i==2?"水":i==3?"曲":"瓶",xx+9,by-10,RED);
            cell(plate.inputs[i],xx,by+(plate.barrel?0:18*(i/3)),false,mx,my);
        }
        int ex=a+(plate.barrel?94:61),ey=by+(plate.barrel?9:27);
        drawRect(ex,ey-1,ex+12,ey+2,0xff98683a);
        for(int i=0;i<6;i++)drawRect(ex+10+i,ey-5+i,ex+11+i,ey+6-i,0xff98683a);
        cell(plate.output,ex+20,ey-9,true,mx,my);
    }
    private String fit(String s,int max){
        return fontRendererObj.getStringWidth(s)<=max?s:fontRendererObj.trimStringToWidth(s,max-9)+"..";
    }
    @Override public void drawScreen(int mx,int my,float partial){
        drawDefaultBackground();
        if(prior!=null){
            Spread from=prior;prior=null;
            if(turn.prepare(mc,l,t,r,b,spine,turnForward)){
                Spread destination=new Spread();
                try{
                    from.restore();spread(-100,-100);turn.capture(0);
                }finally{destination.restore();}
                spread(-100,-100);turn.capture(1);
            }else spread(mx,my);
        }else spread(mx,my);
        if(turn.active())turn.draw();
        else if(tip!=null)drawHoveringText(Collections.singletonList(tip),mx,my,fontRendererObj);
    }
    private boolean ready(int tier){
        return state!=null && (state.available&(1<<tier))!=0 && (state.taken&(1<<tier))==0
            && 4*totals[tier/4]>=CollectionIndex.TOTAL[tier/4]*(tier%4+1);
    }
    private void progress(int mx,int my){
        int mid=(x0+x1)/2,cell=(x1-x0)/3;
        center("收集进度",mid,t+8,SEA);
        for(int i=0;i<6;i++){
            int x=x0+(i%3)*cell,y=t+21+i/3*16;
            if(i!=rewardGroup)button(CollectionIndex.NAMES[i],x,y,cell-2,mx,my);
            else{drawRect(x,y,x+cell-2,y+14,0xff175551);center(CollectionIndex.NAMES[i],x+(cell-2)/2,y+3,0xfff5cb);}
        }
        if(state==null){center(age<4?"正在同步进度":"请重新手持本书打开",mid,t+76,RED);}
        else{
            int n=totals[rewardGroup],max=CollectionIndex.TOTAL[rewardGroup],width=x1-x0;
            drawRect(x0,t+57,x1,t+66,0xffaf8958);drawRect(x0+1,t+58,x1-1,t+65,0xffdfc99d);
            if(n>0)drawRect(x0+1,t+58,x0+1+(width-2)*n/max,t+65,0xff227773);
            for(int k=1;k<=3;k++)drawRect(x0+width*k/4,t+56,x0+width*k/4+1,t+67,0xff80592e);
            center(n+" / "+max+"   "+(n*100/max)+"%",mid,t+71,INK);
            for(int k=0;k<4;k++){
                int tier=rewardGroup*4+k,y=t+88+21*k;
                boolean got=(state.taken&(1<<tier))!=0,active=(state.available&(1<<tier))!=0;
                label((k+1)*25+"%",x0,y+3,INK);
                String reward=got&&tier==3?"圆环之理":!active?"待定":tier==3?"神秘奖励":"收集奖励";
                label(reward,x0+32,y+3,active?SEA:0x785d49);
                if(ready(tier)&&waitForReply==0)button("领取",x1-36,y,36,mx,my);
                else center(got?"已领":4*n<(k+1)*max?"未达":active?"同步中":"达标",x1-18,y+3,got?SEA:RED);
            }
            center(fit(feedback.isEmpty()?"各档每人限领一次":feedback,width),mid,b-36,feedback.isEmpty()?INK:RED);
        }
        button("返回",x1-30,b-20,30,mx,my);
    }
    private void progressClick(int x,int y){
        int cell=(x1-x0)/3;
        for(int i=0;i<6;i++){
            int a=x0+(i%3)*cell,c=t+21+i/3*16;
            if(in(x,y,a,c,a+cell-2,c+14)){if(i!=rewardGroup){flip(i>rewardGroup);rewardGroup=i;feedback="";}return;}
        }
        if(in(x,y,x1-30,b-20,x1,b-6)){history();return;}
        for(int k=0;k<4;k++){
            int tier=rewardGroup*4+k,a=t+88+21*k;
            if(in(x,y,x1-36,a,x1,a+14)&&ready(tier)&&waitForReply==0){
                feedback="正在核对进度";age=0;request(tier);return;
            }
        }
    }
    private void locked(int mx,int my){
        int mid=(x0+x1)/2,cy=(t+b)/2-8;
        center(fit(selected.title,x1-x0-26),mid,t+17,INK);
        if(in(mx,my,x0,t+9,x1,t+32))tip=selected.title;
        GL11.glPushMatrix();
        try{
            GL11.glTranslatef(mid-32,cy-38,0);GL11.glScalef(4,4,1);
            icon(selected.id,0,0);
        }finally{GL11.glPopMatrix();}
        drawRect(mid-4,cy+33,mid+4,cy+41,0xff754630);
        drawRect(mid-2,cy+35,mid+2,cy+40,0xfff6e9c6);
        drawRect(mid-6,cy+38,mid+6,cy+46,0xff93552d);
        drawRect(mid-1,cy+40,mid+1,cy+44,0xffffcf68);
        center(state==null?"正在同步":"尚未收集",mid,cy+51,RED);
        button("上页",x0,b-20,29,mx,my);button("下页",x1-29,b-20,29,mx,my);
        button("返回",x1-27,b-41,27,mx,my);
    }
    private void spread(int mx,int my){
        tip=null;paper();
        int mid=(l+spine)/2;
        label("灰之行记",l+10,t+9,SEA);
        if(collecting)button("收集",spine-71,t+6,29,mx,my);
        button("目录",spine-39,t+6,29,mx,my);
        drawRect(l+10,t+22,spine-10,t+38,find.isFocused()?0xff367d76:0xffb29968);
        drawRect(l+11,t+23,spine-11,t+37,0xfff9efcf);
        if(find.getText().isEmpty()&&!find.isFocused())label("查名称、用途或按键",l+14,t+26,0x807352);
        find.drawTextBox();
        if(!find.getText().isEmpty())label("×",spine-22,t+26,RED);
        List<Entry> items=entries();
        String heading=matches!=null?"找到 "+matches.size()+" 条":category<0?"总目 · "+BOOK.all.size()+" 件":BOOK.groups.get(category);
        center(heading,mid,t+42,RED);
        if(count()==0)center("试试更短的词",mid,t+72,INK);
        for(int i=0;i<listRows && i+rowIndex<count();i++){
            int k=i+rowIndex,y=t+54+i*13;
            boolean hover=in(mx,my,l+8,y,spine-8,y+13);
            boolean active=items==null?selected.category==k:selected==items.get(k);
            if(active||hover)drawRect(l+8,y,spine-8,y+12,hover?0xff397671:0xff1b5959);
            int color=active||hover?0xfff4d4:INK;
            String title=items==null?BOOK.groups.get(k):items.get(k).title;
            String shortName=fit(title,spine-l-(items==null?46:28));
            label(shortName,l+13,y+2,color);
            if(hover&&!title.equals(shortName))tip=title;
            if(items==null){
                String n=Integer.toString(BOOK.sections.get(k).size());
                label(n,spine-14-fontRendererObj.getStringWidth(n),y+2,active||hover?0xe7c790:RED);
            }
        }
        button("<",l+10,b-19,18,mx,my);button(">",spine-28,b-19,18,mx,my);
        center((rowIndex/listRows+1)+" / "+Math.max(1,(count()+listRows-1)/listRows),mid,b-16,INK);
        if(rewardGroup>=0){progress(mx,my);return;}
        if(!known(selected.id)){locked(mx,my);return;}
        drawRect(x0,t+9,x0+22,t+31,0xffbc9763);
        drawRect(x0+1,t+10,x0+21,t+30,0xffe6d3a5);
        icon(selected.id,x0+3,t+12);
        label(fit(selected.title,x1-x0-47),x0+27,t+10,INK);
        if(in(mx,my,x0,t+7,x1-22,t+22))tip=selected.title;
        label(fit(BOOK.groups.get(selected.category)+" · "+(selected.number+1),x1-x0-26),x0+27,t+23,RED);
        diagram(mx,my);
        for(int i=0;i<rows && leaf*rows+i<lines.size();i++){
            Line line=lines.get(leaf*rows+i);
            label(line.text,x0,t+42+11*i,line.color);
        }
        label("关联",x0,b-37,RED);
        for(int j=0;j<selected.links.length;j++){
            int x=x0+22+j*19;
            Entry e=BOOK.byId.get(selected.links[j]);
            if(in(mx,my,x,b-43,x+18,b-25)){
                drawRect(x,b-43,x+18,b-25,0xffd7bb82);tip=e.title;
            }
            icon(e.id,x+1,b-42);
        }
        button("上页",x0,b-20,29,mx,my);button("下页",x1-29,b-20,29,mx,my);
        center((leaf+1)+" / "+((lines.size()+rows-1)/rows),(x0+x1)/2,b-17,INK);
        button("返回",x1-27,b-41,27,mx,my);

    }
    @Override protected void mouseClicked(int x,int y,int key){
        if(key==1){history();return;}
        if(key!=0)return;
        if(in(x,y,spine-27,t+22,spine-10,t+38)){directory();return;}
        if(in(x,y,l+10,t+22,spine-10,t+38)){find.setFocused(true);find.mouseClicked(x,y,key);find.setFocused(true);return;}
        find.setFocused(false);
        if(collecting && in(x,y,spine-71,t+6,spine-42,t+20)){
            if(rewardGroup>=0)history();
            else{flip(true);rewardGroup=CollectionIndex.group(selected.id);feedback="";age=0;request(-1);}
            return;
        }
        if(rewardGroup>=0 && x>=spine){progressClick(x,y);return;}
        if(in(x,y,spine-39,t+6,spine-10,t+20)){directory();return;}
        if(in(x,y,l+8,t+54,spine-8,t+54+listRows*13)){
            int n=rowIndex+(y-t-54)/13;
            if(n>=count())return;
            if(entries()==null){
                Spread before=new Spread();category=n;open(BOOK.sections.get(n).get(0),true);
                prior=before;turnForward=true;
            }
            else open(entries().get(n),true);
            return;
        }
        if(in(x,y,l+10,b-19,l+28,b-5))scrollList(-1);
        else if(in(x,y,spine-28,b-19,spine-10,b-5))scrollList(1);
        else if(in(x,y,x0,b-20,x0+29,b-6))move(-1);
        else if(in(x,y,x1-29,b-20,x1,b-6))move(1);
        else if(in(x,y,x1-27,b-41,x1,b-27))history();
        else if(known(selected.id) && in(x,y,x0+22,b-43,x0+22+selected.links.length*19,b-25))
            open(BOOK.byId.get(selected.links[(x-x0-22)/19]),true);
    }
    @Override protected void keyTyped(char c,int key){
        if(find.isFocused()){
            if(key==Keyboard.KEY_ESCAPE || key==Keyboard.KEY_RETURN){find.setFocused(false);return;}
            String old=find.getText();find.textboxKeyTyped(c,key);
            if(!old.equals(find.getText()))search();
        }else if(key==Keyboard.KEY_BACK)history();
        else if(key==Keyboard.KEY_LEFT || key==Keyboard.KEY_PRIOR)move(-1);
        else if(key==Keyboard.KEY_RIGHT || key==Keyboard.KEY_NEXT)move(1);
        else if(key==Keyboard.KEY_HOME)directory();
        else if(key==Keyboard.KEY_F) find.setFocused(true);
        else super.keyTyped(c,key);
    }
    @Override public void handleMouseInput(){
        super.handleMouseInput();
        int d=Mouse.getEventDWheel();if(d==0)return;
        if(Mouse.getEventX()*width/mc.displayWidth<spine)scrollList(d<0?1:-1);
        else move(d<0?1:-1);
    }
}
