package com.example.swiftpos;
import java.util.Locale;

/** Sample café inventory, scoped to this preview session. */
final class Basket {
    static final String[] name={"Black Tea","Milk Tea","Coffee","Lime Soda","Pazham Pori","Egg Puff","Samosa","Banana Chips","Parippu Vada","Neyyappam"};
    static final String[] ml={"കട്ടൻ ചായ","പാൽ ചായ","കാപ്പി","നാരങ്ങ സോഡ","പഴംപൊരി","മുട്ട പഫ്സ്","സമൂസ","കായ വറുത്തത്","പരിപ്പുവട","നെയ്യപ്പം"};
    static final String[] sku={"TEA-001","TEA-002","COF-001","LIM-001","PAZ-001","PUF-001","SAM-001","CHI-001","VAD-001","NEY-001"};
    static final int[] price={12,15,25,30,15,25,15,60,12,18};
    final int[] stock={60,50,30,20,12,3,18,8,15,2};
    final int[] q=new int[name.length];
    int last;
    boolean change(int i,int delta) {
        long next=(long)q[i]+delta;
        if(next<0 || next>stock[i]) return false;
        q[i]=(int)next; last=i;
        if(next==0) for(int n=0;n<q.length;n++) if(q[n]>0) last=n;
        return true;
    }
    int count(){int n=0; for(int x:q)n+=x;return n;}
    int total(){int n=0;for(int i=0;i<q.length;i++)n+=price[i]*q[i];return n;}
    void clear(){java.util.Arrays.fill(q,0);last=0;}
    void finish(){for(int i=0;i<q.length;i++)stock[i]-=q[i];clear();}
    int exact(String s){for(int i=0;i<q.length;i++)if(sku[i].equalsIgnoreCase(s.trim()))return i;return -1;}
    boolean matches(int i,String s,String category) {
        if(("In cart".equals(category)&&q[i]==0)||("Snacks".equals(category)&&i<4)||("Beverages".equals(category)&&i>=4))return false;
        return (name[i]+" "+ml[i]+" "+sku[i]).toLowerCase(Locale.ROOT).contains(s.trim().toLowerCase(Locale.ROOT));
    }
    String receipt(){StringBuilder b=new StringBuilder();for(int i=0;i<q.length;i++)if(q[i]>0)b.append(name[i]).append(" × ").append(q[i]).append("  ₹").append(q[i]*price[i]).append("\n");return b.toString();}
}
