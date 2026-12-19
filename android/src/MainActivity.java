package br.com.pokegio.overlay.teste;

import android.Manifest;
import android.app.*;
import android.os.*;
import android.graphics.*;
import android.graphics.drawable.*;
import android.view.*;
import android.widget.*;
import android.provider.Settings;
import android.content.*;
import android.content.pm.PackageManager;
import android.net.Uri;

public final class MainActivity extends Activity {
    static final int BG=0xff09191f, PANEL=0xff112b32, TEAL=0xff78edc6, WHITE=0xfff3fcfa,
            DIM=0xffb5cdd0, GOLD=0xffffd889;
    private boolean testing, pendingLaunch, asked;
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private boolean permitted(){return Settings.canDrawOverlays(this);}
    private boolean battle(){return getSharedPreferences("ui",0).getBoolean("battle",false);}
    static GradientDrawable tile(int color,int radius){
        GradientDrawable d=new GradientDrawable(); d.setCornerRadius(radius);d.setColor(color);return d;
    }
    private TextView label(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setTypeface(Typeface.create("sans-serif",bold?Typeface.BOLD:Typeface.NORMAL));
        t.setIncludeFontPadding(false); return t;
    }
    private LinearLayout stack(boolean row){
        LinearLayout l=new LinearLayout(this); l.setOrientation(row?LinearLayout.HORIZONTAL:LinearLayout.VERTICAL);return l;
    }
    private void add(LinearLayout l,View v,int gap){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);p.topMargin=dp(gap);l.addView(v,p);
    }
    private Button button(String s,int bg,int fg,View.OnClickListener click){
        Button b=new Button(this); b.setText(s);b.setTextSize(14);b.setAllCaps(false);
        b.setTypeface(Typeface.DEFAULT_BOLD); b.setTextColor(fg); b.setMinHeight(dp(48));b.setMinimumHeight(dp(48));b.setMinWidth(0);
        b.setBackground(new RippleDrawable(android.content.res.ColorStateList.valueOf(0x4036ccb1),tile(bg,dp(13)),null));
        b.setPadding(dp(7),dp(9),dp(7),dp(9));b.setOnClickListener(click);return b;
    }
    private void pair(LinearLayout l,View a,View b){
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1);p.rightMargin=dp(5);l.addView(a,p);
        LinearLayout.LayoutParams q=new LinearLayout.LayoutParams(0,-2,1);q.leftMargin=dp(5);l.addView(b,q);
    }
    private void profile(boolean flag){
        getSharedPreferences("ui",0).edit().putBoolean("battle",flag).apply();
        if(GuideService.running!=null)GuideService.running.setScene(flag);
        home();
    }
    @Override public void onCreate(Bundle b){super.onCreate(b); getWindow().setStatusBarColor(BG);getWindow().setNavigationBarColor(BG);}
    @Override public void onResume(){
        super.onResume();if(!testing){GuideService.inSettings=true;GuideService.refresh();home();}
    }
    @Override public void onStop(){
        super.onStop();GuideService.inSettings=false;GuideService.refresh();
    }
    @Override protected void onNewIntent(Intent it){super.onNewIntent(it);testing=false;}
    @Override public void onBackPressed(){
        if(testing){testing=false;GuideService.inSettings=true;GuideService.refresh();home();}
        else super.onBackPressed();
    }
    private void allow(){
        try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName())));}
        catch(ActivityNotFoundException ex){
            try{startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION));}
            catch(ActivityNotFoundException fail){hint("Procure Exibir sobre outros apps nas configurações do Android.");}
        }
    }
    private void hint(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private void start(boolean game){
        if(!permitted()){allow();return;}
        if(Build.VERSION.SDK_INT>=33 && !asked && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){
            asked=true;pendingLaunch=game;requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},41);return;
        }
        try{
            startForegroundService(new Intent(this,GuideService.class).setAction("start"));
        }catch(RuntimeException e){hint("O Android impediu o início do overlay. Confira a permissão.");return;}
        if(game){
            Intent intent=getPackageManager().getLaunchIntentForPackage("eu.pokemmo.client");
            if(intent!=null){
                try{startActivity(intent);return;}catch(ActivityNotFoundException ignored){}
            }
            hint("Overlay ativo. Abra o jogo em paisagem.");moveTaskToBack(true);
        }else preview();
    }
    @Override public void onRequestPermissionsResult(int code,String[] names,int[] state){
        super.onRequestPermissionsResult(code,names,state);if(code==41)start(pendingLaunch);
    }
    private void home(){
        boolean run=GuideService.running!=null && !GuideService.running.stopping;
        boolean fight=battle();
        View decor=getWindow().getDecorView();
        decor.setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(BG);scroll.setFillViewport(true);
        LinearLayout columns=stack(true); columns.setGravity(Gravity.CENTER_VERTICAL);
        columns.setPadding(dp(19),dp(16),dp(19),dp(16));
        LinearLayout info=stack(false),actions=stack(false);
        info.setPadding(dp(8),dp(5),dp(14),dp(5));actions.setPadding(dp(16),dp(16),dp(16),dp(16));
        actions.setBackground(tile(PANEL,dp(21)));pair(columns,info,actions);
        LinearLayout brand=stack(true);brand.setGravity(Gravity.CENTER_VERTICAL);
        ImageView icon=new ImageView(this);icon.setImageResource(R.drawable.icon);
        brand.addView(icon,new LinearLayout.LayoutParams(dp(36),dp(36)));
        TextView title=label("  POKEGIO   /   TESTE  0.1",12,TEAL,true);title.setLetterSpacing(0.09f);brand.addView(title);
        add(info,brand,0);
        add(info,label("Guia flutuante",26,WHITE,true),12);
        add(info,label("Toque em ≡ para abrir o guia ou o mapa. Segure o botão para trocar de perfil e arraste para ajustar a posição.",14,DIM,false),10);
        add(info,label("O mapa é ilustrativo. O perfil é manual e o app não lê a tela do jogo.",12,DIM,false),10);
        add(info,label(run?"●  Ativo em paisagem":permitted()?"●  Permissão concedida":"●  Falta permitir a sobreposição",13,run||permitted()?TEAL:GOLD,true),12);
        add(actions,label("Posição do balão",15,WHITE,true),0);
        LinearLayout buttons=stack(true);int off=0xff213e46;
        pair(buttons,button("Exploração",fight?off:TEAL,fight?WHITE:BG,v->profile(false)),
              button("Batalha",fight?TEAL:off,fight?BG:WHITE,v->profile(true)));
        add(actions,buttons,10);
        if(!permitted()){
            add(actions,label("Ative “Exibir sobre outros apps” para PokeGio Overlay e volte aqui.",14,DIM,false),12);
            add(actions,button("Abrir permissões",TEAL,BG,v->allow()),14);
        }else{
            add(actions,button(run?"Abrir PokeMMO":"Ativar e abrir PokeMMO",GOLD,BG,v->start(true)),12);
            add(actions,button("Testar aqui",off,WHITE,v->start(false)),8);
            if(run)add(actions,button("Desligar overlay",0xff482c36,0xffffbcc4,v->{GuideService.shutdown();home();}),8);
            else add(actions,label("A notificação permite trocar o perfil e desligar o overlay.",12,DIM,false),10);
        }
        scroll.addView(columns,new ScrollView.LayoutParams(-1,-2));insets(scroll);setContentView(scroll);
    }
    private void insets(View v){
        v.setOnApplyWindowInsetsListener((view,in)->{
            view.setPadding(in.getSystemWindowInsetLeft(),in.getSystemWindowInsetTop(),in.getSystemWindowInsetRight(),in.getSystemWindowInsetBottom());return in;
        });
    }
    private void preview(){
        testing=true;GuideService.inSettings=false;
        FrameLayout f=new FrameLayout(this);f.setBackgroundColor(BG);
        LinearLayout box=stack(false);box.setGravity(Gravity.CENTER);
        add(box,label("Teste de toque",23,WHITE,true),0);
        TextView note=label("Abra ≡ e toque abaixo para testar o espaço fora do balão.",14,DIM,false);
        add(box,note,10);
        final int[] count={0};
        add(box,button("Testar toque no fundo  ·  0",TEAL,BG,v->((Button)v).setText("Toques recebidos  ·  "+(++count[0]))),14);
        add(box,button("Voltar ao painel",PANEL,WHITE,v->{testing=false;GuideService.inSettings=true;GuideService.refresh();home();}),8);
        FrameLayout.LayoutParams q=new FrameLayout.LayoutParams(Math.min(dp(296),(int)(getResources().getDisplayMetrics().widthPixels*.48)),-2,Gravity.CENTER_VERTICAL|Gravity.RIGHT);
        q.rightMargin=dp(40);f.addView(box,q);insets(f);setContentView(f);GuideService.refresh();
    }
}
