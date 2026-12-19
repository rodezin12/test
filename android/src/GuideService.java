package br.com.pokegio.overlay.teste;

import android.app.*;
import android.content.*;
import android.content.res.Configuration;
import android.graphics.*;
import android.hardware.display.DisplayManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.Toast;
import java.util.Locale;

public final class GuideService extends Service {
    static GuideService running;
    static boolean inSettings;
    static final String CHANNEL="guia";
    final Handler ui=new Handler(Looper.getMainLooper());
    private final Runnable collapse=()->mode(Zones.IDLE);

    private WindowManager wm;
    private WindowManager.LayoutParams lp;
    private SharedPreferences pref;
    private SurfaceViewPanel view;
    private boolean attached,battle,large,held,moving;
    boolean stopping;
    private int mode=Zones.IDLE, sw,sh,offX,offY,guide,map;
    private float density,downX,downY;
    private int origX,origY;
    private Zones.Box box;
    private Context winContext;
    private final Runnable hold=()->{if(mode==Zones.IDLE && !moving){held=true;view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS);setScene(!battle);}};
    private final String[] spots={"Centro","Canal","Ginásio"};
    private final String[][] city={{"Confirme","a cidade"},{"Abra o mapa","e veja a rota"},{"Confira","a equipe"},{"Mude para","Batalha"}};
    private final String[][] fight={{"Confira","os alvos"},{"Veja o HP","da equipe"},{"Selecione","o golpe"},{"Confira","o resultado"}};

    public static void refresh(){if(running!=null && !running.stopping)running.render();}
    public static void shutdown(){if(running!=null)running.finishService();}
    @Override public IBinder onBind(Intent intent){return null;}
    @Override public void onCreate(){
        super.onCreate();pref=getSharedPreferences("ui",0);
        battle=pref.getBoolean("battle",false);guide=pref.getInt(battle?"battlePage":"cityPage",0);map=pref.getInt("map",0);
        NotificationChannel ch=new NotificationChannel(CHANNEL,"Guia em uso",NotificationManager.IMPORTANCE_LOW);
        ch.setShowBadge(false);getSystemService(NotificationManager.class).createNotificationChannel(ch);
    }
    private PendingIntent event(String action,int req){
        return PendingIntent.getService(this,req,new Intent(this,GuideService.class).setAction(action),
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
    }
    private Notification notice(){
        PendingIntent panel=PendingIntent.getActivity(this,1,new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,CHANNEL).setSmallIcon(R.drawable.notice).setColor(0xff147760)
            .setContentTitle("PokeGio  ·  "+(battle?"Batalha":"Exploração"))
            .setContentText("Visível em paisagem. Toque para abrir o painel.")
            .setOngoing(true).setOnlyAlertOnce(true).setContentIntent(panel)
            .addAction(new Notification.Action.Builder(R.drawable.notice,battle?"Exploração":"Batalha",event("toggle",2)).build())
            .addAction(new Notification.Action.Builder(R.drawable.notice,"Desligar",event("stop",3)).build()).build();
    }
    @Override public int onStartCommand(Intent it,int flags,int startId){
        String a=it==null?"stop":it.getAction();
        if("stop".equals(a)||!Settings.canDrawOverlays(this)){finishService();return START_NOT_STICKY;}
        stopping=false;
        try{
            startForeground(14,notice());
            if(view==null){
                winContext=this;
                if(Build.VERSION.SDK_INT>=30){
                    Display display=getSystemService(DisplayManager.class).getDisplay(Display.DEFAULT_DISPLAY);
                    if(display!=null)winContext=createDisplayContext(display).createWindowContext(WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,null);
                }
                wm=winContext.getSystemService(WindowManager.class);
                lp=new WindowManager.LayoutParams(1,1,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
                    WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL|
                    WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN|WindowManager.LayoutParams.FLAG_SPLIT_TOUCH,
                    PixelFormat.TRANSLUCENT);
                lp.gravity=Gravity.LEFT|Gravity.TOP;lp.setTitle("PokeGio floating guide");
                if(Build.VERSION.SDK_INT>=28)lp.layoutInDisplayCutoutMode=WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
                if(Build.VERSION.SDK_INT>=30)lp.setFitInsetsTypes(0);
                view=new SurfaceViewPanel(winContext);
            }
            running=this;
            if("toggle".equals(a))setScene(!battle);
            else{battle=pref.getBoolean("battle",false);mode(Zones.IDLE);}
        }catch(RuntimeException e){fail(e);}
        return START_NOT_STICKY;
    }
    private void fail(RuntimeException ex){
        android.util.Log.e("PokeGio","Não foi possível exibir o guia",ex);
        Toast.makeText(this,"Confira a permissão de sobreposição do PokeGio.",Toast.LENGTH_LONG).show();finishService();
    }
    void setScene(boolean choice){
        battle=choice;pref.edit().putBoolean("battle",battle).apply();guide=pref.getInt(battle?"battlePage":"cityPage",0);
        getSystemService(NotificationManager.class).notify(14,notice());
        mode(Zones.IDLE);
        if(!inSettings)Toast.makeText(this,battle?"Perfil de batalha":"Perfil de exploração",Toast.LENGTH_SHORT).show();
    }
    private void detach(){
        if(attached){try{wm.removeViewImmediate(view);}catch(IllegalArgumentException ignored){}attached=false;}
    }
    private void finishService(){
        stopping=true;ui.removeCallbacksAndMessages(null);detach();stopForeground(STOP_FOREGROUND_REMOVE);stopSelf();
    }
    @Override public void onDestroy(){
        ui.removeCallbacksAndMessages(null);detach();if(running==this)running=null;super.onDestroy();
    }
    @Override public void onConfigurationChanged(Configuration cfg){
        super.onConfigurationChanged(cfg);mode(Zones.IDLE);ui.postDelayed(()->render(),280);
    }
    private String key(){
        if(mode<=Zones.MENU)return "shortcut";
        return (battle?"b":"c")+(mode==Zones.MAP?"map":"guide");
    }
    private void mode(int which){
        ui.removeCallbacks(collapse);ui.removeCallbacks(hold);mode=which;large=false;
        if(which==Zones.MENU)ui.postDelayed(collapse,6500);
        render();
    }
    private void measureDisplay(){
        offX=offY=0;density=winContext.getResources().getDisplayMetrics().density;
        if(Build.VERSION.SDK_INT>=30){
            WindowMetrics metrics=wm.getCurrentWindowMetrics();Rect r=metrics.getBounds();
            Insets edges=metrics.getWindowInsets().getInsetsIgnoringVisibility(WindowInsets.Type.displayCutout());
            offX=edges.left;offY=edges.top;sw=r.width()-offX-edges.right;sh=r.height()-offY-edges.bottom;
        }else{
            Point pt=new Point();wm.getDefaultDisplay().getRealSize(pt);sw=pt.x;sh=pt.y;
        }
    }
    private void render(){
        if(stopping||view==null)return;
        if(inSettings){detach();return;}
        if(!Settings.canDrawOverlays(this)){finishService();return;}
        try{
            measureDisplay();
            String name=key();
            box=Zones.place(sw,sh,density,mode,battle,large,pref.getFloat(name+"x",.5f),
                 pref.getFloat(name+"y",mode<=Zones.MENU?.89f:.5f));
            if(box==null){detach();return;}
            updateBox();
            view.setContentDescription(mode==Zones.IDLE?"PokeGio, abrir atalhos. Segure para trocar o perfil.":mode==Zones.MENU?"Guia em cima, mapa embaixo.":mode==Zones.MAP?"Mapa de Sootopolis":"Guia do jogo");
        }catch(RuntimeException e){fail(e);}
    }
    private void updateBox(){
        lp.width=box.w;lp.height=box.h;lp.x=box.x+offX;lp.y=box.y+offY;
        if(!attached){wm.addView(view,lp);attached=true;}else wm.updateViewLayout(view,lp);
        view.invalidate();
    }
    private void drag(float x,float y,boolean save){
        Zones.Box safe=Zones.allowed(sw,sh,mode,battle);
        int dx=safe.w-box.w,dy=safe.h-box.h;
        int nx=Zones.clamp(origX+Math.round(x-downX),safe.x,safe.x+dx);
        int ny=Zones.clamp(origY+Math.round(y-downY),safe.y,safe.y+dy);
        box=new Zones.Box(nx,ny,box.w,box.h);
        try{updateBox();}catch(RuntimeException e){fail(e);return;}
        if(save){
            SharedPreferences.Editor ed=pref.edit();String k=key();
            if(dx>0)ed.putFloat(k+"x",(nx-safe.x)/(float)dx);
            if(dy>0)ed.putFloat(k+"y",(ny-safe.y)/(float)dy);
            ed.apply();
        }
    }
    private int navH(){return Math.min(Math.round(48*density),box.h/2);}
    private int minusW(){return Math.min(Math.round(48*density),box.w/2);}
    private int last(){return mode==Zones.MAP?spots.length-1:city.length-1;}
    private int page(){return mode==Zones.MAP?map:guide;}
    private void hit(float x,float y){
        if(mode==Zones.IDLE){mode(Zones.MENU);return;}
        if(mode==Zones.MENU){mode(y<box.h/2f?Zones.GUIDE:Zones.MAP);return;}
        if(y>=box.h-navH()){
            int next=Zones.clamp(page()+(x<box.w/2f?-1:1),0,last());
            if(mode==Zones.MAP){map=next;pref.edit().putInt("map",next).apply();}
            else {guide=next;pref.edit().putInt(battle?"battlePage":"cityPage",next).apply();}
            view.invalidate();
        }else if(x>=box.w-minusW()&&y<navH()){mode(Zones.IDLE);}
        else{large=!large;render();}
    }

    private final class SurfaceViewPanel extends View {
        final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
        final int ink=0xff0c242c, mint=0xff7feed3, gold=0xffffd987, white=0xfff1f8f7, soft=0xff99b4bb;
        final int slop;
        SurfaceViewPanel(Context c){super(c);setClickable(true);slop=ViewConfiguration.get(c).getScaledTouchSlop();}
        @Override public boolean performClick(){super.performClick();return true;}
        @Override public boolean onTouchEvent(MotionEvent e){
            if(box==null||stopping)return false;
            float x=e.getRawX(),y=e.getRawY();
            switch(e.getActionMasked()){
                case MotionEvent.ACTION_DOWN:
                    downX=x;downY=y;origX=box.x;origY=box.y;held=false;moving=false;
                    ui.removeCallbacks(collapse);ui.removeCallbacks(hold);
                    if(mode==Zones.IDLE)ui.postDelayed(hold,560);
                    break;
                case MotionEvent.ACTION_MOVE:
                    if(!held && (moving||Math.hypot(x-downX,y-downY)>slop)){
                        moving=true;ui.removeCallbacks(hold);drag(x,y,false);
                    }
                    break;
                case MotionEvent.ACTION_UP:
                    ui.removeCallbacks(hold);
                    if(moving){drag(x,y,true);if(mode==Zones.MENU)ui.postDelayed(collapse,6500);}
                    else if(!held){performClick();hit(e.getX(),e.getY());}
                    break;
                case MotionEvent.ACTION_CANCEL:
                    ui.removeCallbacks(hold);if(mode==Zones.MENU)ui.postDelayed(collapse,6500);break;
            }
            return true;
        }
        void rect(Canvas c,int color,float l,float t,float r,float b,float round){
            p.setStyle(Paint.Style.FILL);p.setColor(color);c.drawRoundRect(l,t,r,b,round,round,p);
        }
        void line(Canvas c,int color,float thick,float l,float t,float r,float b){
            p.setStyle(Paint.Style.STROKE);p.setColor(color);p.setStrokeWidth(thick);p.setStrokeCap(Paint.Cap.ROUND);
            c.drawLine(l,t,r,b,p);
        }
        void words(Canvas c,String str,float cx,float cy,float size,float max,int color){
            p.setStyle(Paint.Style.FILL);p.setTypeface(Typeface.DEFAULT_BOLD);p.setTextSize(size);
            p.setTextAlign(Paint.Align.CENTER);p.setColor(color);
            float w=p.measureText(str);if(w>max)p.setTextSize(size*max/w);
            c.drawText(str,cx,cy-(p.ascent()+p.descent())*.5f,p);
        }
        @Override protected void onDraw(Canvas c){
            float w=getWidth(),h=getHeight(),d=density;
            if(box==null||w==0||h==0)return;
            int accent=battle?gold:mint;
            if(mode==Zones.IDLE){
                float m=Math.min(w,h);
                rect(c,accent,0,0,w,h,m*.36f);rect(c,ink,m*.046f,m*.046f,w-m*.046f,h-m*.046f,m*.32f);
                for(int i=0;i<3;i++)line(c,accent,m*.065f,w*.29f,h*(.35f+.15f*i),w*(i==2?.57f:.71f),h*(.35f+.15f*i));
                return;
            }
            rect(c,ink,0,0,w,h,d*11);
            if(mode==Zones.MENU){
                rect(c,accent,d,d,w-d,h*.5f,d*10);
                words(c,"Guia",w/2,h*.25f,d*14,w*.83f,ink);words(c,"Mapa",w/2,h*.75f,d*14,w*.83f,white);
                return;
            }
            float foot=h-navH(),divider=w-minusW(),head=Math.min(foot*.37f,22*d);
            rect(c,0xff203d44,divider,0,w,navH(),10*d);
            words(c,"−",divider+minusW()*.5f,navH()*.5f,26*d,minusW()*.83f,white);
            String headText=(mode==Zones.MAP?"Mapa ":(battle?"Luta ":"Guia "))+(page()+1)+"/"+(last()+1);
            words(c,headText,divider*.39f,head/2,11*d,divider*.70f,accent);
            words(c,large?"↙":"+",divider*.87f,head/2,16*d,divider*.23f,gold);
            if(mode==Zones.MAP){
                float l=6*d,r=divider-5*d,t=head,b=foot-3*d;
                if(large && b-t>54*d){t=Math.max(t,navH()+d);r=w-6*d;}
                mapShape(c,l,t,r,b,large);
            }else{
                String[] data=(battle?fight:city)[guide];
                float free=foot-head,center=divider*.5f,span=divider*.9f;
                if(foot>navH()+38*d){head=navH()+2*d;free=foot-head;center=w*.5f;span=w*.93f;}
                float sz=Math.min(large?17*d:14*d,free*.39f);
                words(c,data[0],center,head+free*.26f,sz,span,white);
                words(c,data[1],center,head+free*.70f,sz,span,white);
            }
            line(c,0xff35575e,d,0,foot,w,foot);
            int i=page();
            rect(c,i==last()?0xff1a333c:accent,w*.5f+d,foot+2*d,w-2*d,h-2*d,9*d);
            words(c,"Back",w*.25f,foot+navH()*.5f,14*d,w*.41f,i==0?soft:white);
            words(c,"Next",w*.75f,foot+navH()*.5f,14*d,w*.41f,i==last()?soft:ink);
        }
        private void mapShape(Canvas c,float l,float t,float r,float b,boolean zoom){
            float h=b-t,w=r-l;
            if(h<5||w<5)return;
            float end=b-Math.min(h*.44f,15*density),f=end-t,focus=w*(map==0?.78f:map==1?.41f:.14f);
            c.save();c.clipRect(l,t,r,end);
            if(zoom){float scale=1.65f;c.translate(w*.5f-focus*scale,0);c.scale(scale,1,l,t);}
            rect(c,0xff437264,l,t,r,end,3*density);
            rect(c,0xff559eca,l+w*.28f,t,l+w*.53f,end,0);
            rect(c,0xff7d9986,l+w*.62f,t,r,end,0);
            float[] xs={.78f,.41f,.14f},ys={.55f,.47f,.52f};
            for(int i=0;i<3;i++){
                float cx=l+w*xs[i],cy=t+f*ys[i],m=Math.min(f*.32f,w*.066f);
                rect(c,i==map?gold:ink,cx-m,cy-m,cx+m,cy+m,m*.38f);
            }
            c.restore();
            words(c,spots[map],l+w/2,(end+b)/2,Math.min(12*density,(b-end)*.86f),w*.93f,white);
        }
    }
}
