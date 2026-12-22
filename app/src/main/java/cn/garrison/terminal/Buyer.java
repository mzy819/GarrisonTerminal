package cn.garrison.terminal;
import java.util.*;
final class Buyer {
 final Map<String,Integer> wanted=new LinkedHashMap<>();
 int reserve,limit,refreshes,phase,slot,cash,wait;
 boolean free;
 String target,reason="",previous="";
 // -1 wait, -2 pause, 3 refresh, 0..2 operator slots
 int pause(String msg){reason=msg;return -2;}
 int next(Shop.Screen t){
  reason="";
  if(++wait>10)return pause("画面未确认，请检查商店");
  if(!t.valid){previous="";return -1;}
  if(!previous.equals(t.toString())){previous=t.toString();return -1;}
  if(phase==1){
   if(t.confirm!=slot||t.reward!=free||cash!=t.cash)return -1;
   phase=2;wait=0;previous="";return slot;
  }
  if(phase==2){
   if(t.confirm>=0)return -1;
   if(free?t.reward||cash!=t.cash:t.cash!=cash-2||(!t.reward&&!"空".equals(t.cards[slot])))return -1;
   wanted.put(target,wanted.get(target)-1);phase=0;wait=0;previous="";
   return -1;
  }
  if(phase==3){
   if(t.reward||t.cash!=cash-1)return -1;
   phase=0;wait=0;previous="";return -1;
  }
  if(t.confirm>=0)return pause("请先退出卡牌详情");
  boolean pending=false;
  for(String n:wanted.keySet()){
   if(wanted.get(n)<=0)continue;
   pending=true;
   for(int i=0;i<3;i++)if(n.equals(t.cards[i])){
    if(!t.reward&&t.cash-2<reserve)return pause("资金不足或达到保留值");
    slot=i;target=n;cash=t.cash;free=t.reward;phase=1;previous="";wait=0;return i;
   }
  }
  if(t.reward)return pause("奖励未命中，请手选后继续");
  if(!pending)return pause("目标已完成");
  for(String c:t.cards)if(c.isEmpty())return pause("有未识别卡，请手动检查");
  if(!t.refresh||refreshes>=limit||t.cash-1<reserve)return pause("刷新不可用或已达限制");
  refreshes++;cash=t.cash;phase=3;previous="";wait=0;return 3;
 }
}
