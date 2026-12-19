package br.com.pokegio.overlay.teste;
public final class ZonesTest {
    static void check(boolean ok){if(!ok)throw new AssertionError("unsafe overlay");}
    public static void main(String[] args){
        int[][][] fixed={{{70,0,178,720},{180,0,552,132},{1124,0,1592,96},{1126,88,1366,296},{1472,181,1592,713},{191,390,436,640},{1164,453,1460,610},{558,122,1104,635},{0,672,1600,720},{0,0,40,720},{1560,0,1600,720}},{{318,48,1344,204},{766,0,894,48},{1302,0,1590,96},{370,210,1366,588},{1266,366,1600,478},{1190,480,1594,564},{52,500,288,720},{546,600,1116,720},{1350,588,1600,720},{0,672,1600,720},{0,0,40,720},{1560,0,1600,720}}};
        int[][] sizes={{1600,720,2},{2400,1080,3},{1920,1080,3},{1280,720,2},{3200,1440,4},{2340,1080,3}};
        int cases=0;
        for(int[] screen:sizes){
            int w=screen[0],h=screen[1];float d=screen[2];
            for(int notch:new int[]{0,Math.round(24*d),Math.round(41*d)})
            for(int scene=0;scene<2;scene++)for(int mode=0;mode<4;mode++)
            for(boolean large:new boolean[]{false,true})for(float x:new float[]{-1f,0f,.5f,1f,2f})
            for(float y:new float[]{-1f,0f,.89f,1f,2f}){
                Zones.Box box=Zones.place(w,h,d,mode,scene==1,large,x,y,notch);
                check(box!=null && Zones.allowed(w,h,mode,scene==1,notch,d).contains(box) && box.x>=notch);
                for(int[] blocker:fixed[scene]){
                    Zones.Box area=Zones.rect(w,h,blocker[0],blocker[1],blocker[2],blocker[3]);
                    check(!box.intersects(area));
                }
                if(mode<=Zones.MENU)check(box.w>=48*d);
                if(mode>=Zones.GUIDE)check(box.w>=96*d && box.h>=96*d);
                cases++;
            }
            check(Zones.place(h,w,d,0,false,false,0,0,0)==null);
        }
        System.out.println("OK: "+cases+" geometry cases, 6 landscape resolutions, 3 cutout widths, portrait hidden.");
    }
}
