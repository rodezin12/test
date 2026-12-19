package br.com.pokegio.overlay.teste;

/** Small, bounded touch windows. Coordinates are fractions of the active landscape. */
final class Zones {
    static final int IDLE=0, MENU=1, GUIDE=2, MAP=3;
    static final class Box {
        final int x,y,w,h;
        Box(int x,int y,int w,int h){this.x=x;this.y=y;this.w=w;this.h=h;}
        boolean intersects(Box b){return x<b.x+b.w && b.x<x+w && y<b.y+b.h && b.y<y+h;}
        boolean contains(Box b){return b.x>=x && b.y>=y && b.x+b.w<=x+w && b.y+b.h<=y+h;}
    }
    static int clamp(int value,int a,int b){return Math.max(a,Math.min(value,b));}
    static Box allowed(int w,int h,int mode,boolean battle){
        if(mode<=MENU)return rect(w,h,184,140,308,374);
        return battle?rect(w,h,50,92,304,476):rect(w,h,186,140,534,378);
    }
    static Box rect(int w,int h,int l,int t,int r,int b){
        int x=Math.round(w*l/1600f),y=Math.round(h*t/720f);
        return new Box(x,y,Math.round(w*r/1600f)-x,Math.round(h*b/720f)-y);
    }
    static Box place(int w,int h,float density,int mode,boolean battle,boolean large,
            float fx,float fy){
        if(w<=h || h<1)return null;
        Box safe=allowed(w,h,mode,battle);
        int dp48=Math.round(48*density);
        int width,height;
        if(mode<=MENU){
            int side=Math.min(dp48,Math.min(safe.w,safe.h/2));
            width=side;
            height=side*(mode==IDLE?1:2);
        }else{
            int desire=battle?118:164;
            width=large?safe.w:Math.min(safe.w,Math.max(dp48*2,Math.round(desire*density)));
            height=large?safe.h:Math.min(safe.h,Math.max(dp48*2,Math.round((battle?146:104)*density)));
        }
        if(width<1 || height<1)return null;
        int x=safe.x+Math.round((safe.w-width)*Math.max(0f,Math.min(fx,1f)));
        int y=safe.y+Math.round((safe.h-height)*Math.max(0f,Math.min(fy,1f)));
        return new Box(x,y,width,height);
    }
}
