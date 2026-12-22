package cn.garrison.terminal;
import java.io.*;
import java.nio.file.*;
class Replay{
 static Shop s;
 static Shop.Screen frame(String k)throws Exception{
 byte[] b=Files.readAllBytes(Paths.get("work/"+k+".rgb"));int[] p=new int[1280*576];
 for(int i=0;i<p.length;i++)p[i]=(b[i*3]&255)*65536+(b[i*3+1]&255)*256+(b[i*3+2]&255);
 return s.scan(p);}
 static void step(Buyer b,String k,int action)throws Exception{
 Shop.Screen t=frame(k);int r=b.next(t);if(r==-1)r=b.next(t);
 if(r!=action)throw new Error(k+" "+r+" "+b.reason+" "+t);}
 public static void main(String[] args)throws Exception{
 s=new Shop(new FileInputStream("work/sentinel/app/src/main/assets/shop.bin"));
 Buyer b=new Buyer();b.wanted.put("灰喉",2);b.wanted.put("承曦格雷伊",1);
 step(b,"1_0",1);step(b,"1_6",1);step(b,"1_13",-1);step(b,"1_13",2);step(b,"1_18",2);step(b,"1_26",-1);step(b,"1_26",0);step(b,"1_34",0);step(b,"1_38",-1);
 if(b.wanted.get("灰喉")!=0||b.wanted.get("承曦格雷伊")!=0)throw new Error();
 b=new Buyer();b.limit=3;b.wanted.put("灰喉",1);step(b,"1_26",-2);step(b,"1_47",-2);
 step(b,"0_0",0);step(b,"0_6",0);step(b,"0_17",-1);
 b=new Buyer();b.limit=1;b.wanted.put("杰克",1);step(b,"0_17",3);step(b,"0_26",-1);step(b,"0_26",-2);
 System.out.println("Replay passed");}
}
