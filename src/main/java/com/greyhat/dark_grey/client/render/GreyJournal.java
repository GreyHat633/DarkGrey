package com.greyhat.dark_grey.client.render;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** The journal is keyed by registry names. No world objects, server lookups or per-frame file reads. */
final class GreyJournal {
    final List<String> groups=new ArrayList<>();
    final List<List<Entry>> sections=new ArrayList<>();
    final List<Entry> all=new ArrayList<>();
    final Map<String,Entry> byId=new LinkedHashMap<>();

    static final class Entry {
        final int category,number;
        final String id,title,search;
        final String[] blocks,links;
        Entry(int group,int index,String row,String heading) {
            category=group;number=index;
            String[] fields=row.split("[|]");
            id=fields[0];title=fields[1];
            int n=fields.length;
            links=fields[n-1].startsWith(">")?fields[--n].substring(1).split(","):new String[0];
            blocks=Arrays.copyOfRange(fields,2,n);
            String kind=ItemKinds.type(id);
            String tag=kind==null?"":kind.startsWith("护甲")||kind.startsWith("弹药")||kind.startsWith("配件")?kind:"武器 "+kind;
            search=(tag+" "+heading+" "+row.substring(0,row.indexOf("|>")<0?row.length():row.indexOf("|>"))).toLowerCase(Locale.ROOT);
        }
    }

    static GreyJournal load(){return load(false,true);}
    static GreyJournal load(boolean collecting, boolean revealSecret) {
        GreyJournal book=new GreyJournal();
        try(InputStream in=GreyJournal.class.getResourceAsStream("/assets/dark_grey/data/grey_journal.txt")){
            if(in==null)throw new IOException("Missing journal data");
            BufferedReader reader=new BufferedReader(new InputStreamReader(in,StandardCharsets.UTF_8));
            String row;
            while((row=reader.readLine())!=null){
                if(row.isEmpty())continue;
                if(row.charAt(0)=='@'){
                    book.groups.add(collecting && row.equals("@行记与披风")?"灰之行记":row.substring(1));
                    book.sections.add(new ArrayList<Entry>());
                }else{
                    if(collecting){
                        if(!revealSecret && row.startsWith("arrow_of_light|"))row=row.replace("圆环之理","一张失传的长弓");
                        if(row.startsWith("blood_banner|") || (!revealSecret && row.startsWith("law_of_cycles|")))continue;
                        int links=row.indexOf("|>");
                        if(links>=0){
                            StringJoiner join=new StringJoiner(",");
                            for(String link:row.substring(links+2).split(","))
                                if(!link.equals("blood_banner")&&(revealSecret||!link.equals("law_of_cycles")))join.add(link);
                            row=row.substring(0,links)+(join.length()==0?"":"|>"+join);
                        }
                    }
                    int g=book.groups.size()-1;
                    Entry e=new Entry(g,book.all.size(),row,book.groups.get(g));
                    book.all.add(e);book.byId.put(e.id,e);book.sections.get(g).add(e);
                }
            }
        }catch(IOException ex){throw new IllegalStateException("Cannot read grey_journal.txt",ex);}
        return book;
    }

    List<Entry> filter(String value) {
        String s=value.toLowerCase(Locale.ROOT).trim();
        List<Entry> result=new ArrayList<>();
        for(Entry e:all)if(e.title.toLowerCase(Locale.ROOT).contains(s) || e.id.equals(s))result.add(e);
        for(Entry e:all)if(e.search.contains(s) && !result.contains(e))result.add(e);
        return result;
    }

    interface Measure {int width(String text);}
    static final class Line {
        final String text;final int color;
        Line(String t,int c){text=t;color=c;}
    }
    static List<Line> layout(Entry e,int width,int rows,Measure font,String reload,String slot){
        return layout(e,width,rows,font,reload,slot,0);
    }
    static List<Line> layout(Entry e,int width,int rows,Measure font,String reload,String slot,int diagramRows){
        List<Line> lines=new ArrayList<>();
        if(rows>=diagramRows)for(int n=0;n<diagramRows;n++)lines.add(new Line("",0));
        for(String block:e.blocks){
            int sep=block.indexOf('=');
            String label=block.substring(0,sep);
            // Never strand a section title at the bottom of a page.
            if(lines.size()%rows==rows-1)lines.add(new Line("",0));
            lines.add(new Line(label,0x136665));
            String p=block.substring(sep+1).replace(" R "," "+reload+" ").replace(" V，"," "+slot+"，");
            int color=label.equals("风味")?0x625d59:0x392c26;
            int start=0;
            while(start<p.length()){
                int stop=start+1;
                while(stop<p.length() && font.width(p.substring(start,stop+1))<=width)stop++;
                if(stop<p.length()){
                    if("。，、！）】%".indexOf(p.charAt(stop))>=0 && stop>start+1)stop--;
                    int word=stop;
                    while(word>start && word<p.length() && latin(p.charAt(word)) && latin(p.charAt(word-1)))word--;
                    if(word>start)stop=word;
                }
                lines.add(new Line(p.substring(start,stop).trim(),color));
                start=stop;
                while(start<p.length() && p.charAt(start)==' ')start++;
            }
        }
        return lines;
    }
    private static boolean latin(char c){return c<128 && (Character.isLetterOrDigit(c)||c=='.'||c=='%');}
}
