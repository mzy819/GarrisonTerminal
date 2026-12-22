package cn.garrison.terminal;
import java.io.*;
import java.util.*;
public final class Shop {
 static final String[] names={"灰喉","地灵","慕斯","幽灵鲨","杰克","夏栎","深靛","承曦格雷伊","锡人","哈洛德"};
 final List<Ref> refs=new ArrayList<>();
 static class Ref {
  int x,y,w,h; double[] a;
  Ref(DataInputStream in)throws IOException{
   x=in.readUnsignedShort();y=in.readUnsignedShort();w=in.readUnsignedShort();h=in.readUnsignedShort();
   a=new double[w*h];double avg=0,r=0;
   for(int i=0;i<a.length;i++){a[i]=(in.readUnsignedByte()+2*in.readUnsignedByte()+in.readUnsignedByte())/4;avg+=a[i];}
   for(int i=0;i<a.length;i++){a[i]-=avg/a.length;r+=a[i]*a[i];}
   for(int i=0;i<a.length;i++)a[i]/=Math.sqrt(r);
  }
  double score(int[] p,int left){
   double best=0;
   for(int dy=-1;dy<=1;dy++)for(int dx=-2;dx<=2;dx++){
    double dot=0,sum=0,sq=0;int i=0;
    for(int j=0;j<h;j++)for(int k=0;k<w;k++){
     int c=p[(y+j+dy)*1280+left+dx+k],v=((c>>16&255)+2*(c>>8&255)+(c&255))/4;
     dot+=a[i++]*v;sum+=v;sq+=v*v;
    }
    double var=sq-sum*sum/i;
    if(var>i*64)best=Math.max(best,dot/Math.sqrt(var));
   }return best;
  }
 }
 Shop(InputStream input)throws IOException{try(DataInputStream in=new DataInputStream(new BufferedInputStream(input))){for(int i=0;i<22;i++)refs.add(new Ref(in));}}
 double s(int[] p,int i){Ref r=refs.get(i);return r.score(p,r.x);}
 static class Screen{
  int cash=-1,confirm=-1;boolean reward,refresh,valid;
  String[] cards={"","",""};
  public String toString(){return valid+" "+cash+" "+Arrays.toString(cards)+" "+confirm+" "+reward+" "+refresh;}
 }
 Screen scan(int[] p){
  Screen t=new Screen();
  if(s(p,6)<.78||s(p,8)<.73)return t;
  double best=.77;
  for(int i=0;i<6;i++){double z=s(p,i);if(z>best){t.cash=i;best=z;}}
  if(t.cash<0)return t;
  int zeros=0;
  for(int i=0;i<3;i++){
   int x=130*i;
   if(refs.get(9).score(p,774+x)>.76){t.confirm=i;t.cards[i]="确认";} 
   else {
    double max=.72;
    for(int j=0;j<names.length;j++){double v=refs.get(10+j).score(p,774+x);if(v>max){max=v;t.cards[i]=names[j];}}
    if(t.cards[i].isEmpty()&&(p[540*1280+805+x]>>16&255)<50&&(p[465*1280+812+x]>>16&255)<50)t.cards[i]="空";
   }
   int cyan=0;
   for(int y=417;y<=428;y++)for(int k=832;k<=843;k++){int c=p[y*1280+k+x];if((c&255)>(c>>16&255)+35&&(c&255)>120)cyan++;}
   if(cyan>6)zeros++;
   else if(t.cash>=2&&!t.cards[i].equals("空")&&refs.get(20).score(p,831+x)<.72)return t;
  }
  t.refresh=s(p,21)>.72&&s(p,7)>.77&&(p[370*1280+1250]>>16&255)>180;
  t.reward=zeros==3&&!t.refresh;
  t.valid=t.reward||zeros==0;return t;
 }
}
