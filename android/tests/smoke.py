import re, subprocess, time, xml.etree.ElementTree as ET

def shell(*args):
    return subprocess.check_output(["adb","shell",*map(str,args)],timeout=20).decode("utf8","replace")

def wait(t=.6):
    time.sleep(t)

def node(text):
    for attempt in range(3):
        shell("uiautomator","dump","/sdcard/panel.xml")
        xml=shell("cat","/sdcard/panel.xml")
        tree=ET.fromstring(xml)
        labels=[]
        for n in tree.iter("node"):
            s=n.attrib.get("text","")
            if s:labels.append(s)
            if text in s:
                l,t,r,b=map(int,re.findall(r"\d+",n.attrib["bounds"]))
                return (l+r)//2,(t+b)//2
        if "Testar aqui" in text:
            shell("input","swipe",1950,880,1950,340,280)
        wait()
    raise RuntimeError((text,labels))

def tap(x,y):
    shell("input","tap",int(x),int(y))
    wait()

def box(label):
    for _ in range(5):
        dump=shell("dumpsys","window","windows")
        for item in re.split(r"Window #\d+ Window",dump):
            if "PokeGio floating guide" not in item[:160] and "ty=APPLICATION_OVERLAY" not in item:continue
            if "br.com.pokegio.overlay.teste" not in item and "PokeGio floating guide" not in item:continue
            t=re.search(r"mAttrs=\{\((-?\d+),(-?\d+)\)\((\d+)x(\d+)\)",item)
            if t:
                x,y,w,h=map(int,t.groups())
                print(label,x,y,w,h,flush=True)
                assert w>0 and h>0 and w<820 and h<630
                return x,y,w,h
        wait()
    raise RuntimeError("Missing overlay window: "+label)

tap(*node("Testar aqui"))
wait(1)
x,y,w,h=box("compact")
assert w==h and x>=267 and x+w<=477 and y+h<585
tap(x+w*.5,y+h*.5)
a,b,c,d=box("menu")
assert d>h and a+c<=477 and b+d<585
tap(a+c*.5,b+d*.25)
gx,gy,gw,gh=box("guide")
assert gw>c and gx>=267 and gy>=198 and gy+gh<585
tap(gx+gw*.76,gy+gh-65)
tap(gx+gw*.24,gy+gh-65)
tap(gx+gw*.24,gy+38)
px,py,pw,ph=box("expanded")
assert pw>=gw and ph>=gh
tap(px+pw-55,py+52)
x,y,w,h=box("collapsed")
assert w==h
shell("input","swipe",x+w//2,y+h//2,x+w//2,y+h//2,850)
wait(1)
x,y,w,h=box("long press")
tap(x+w/2,y+h/2)
a,b,c,d=box("battle shortcuts")
tap(a+c/2,b+d*.75)
mx,my,mw,mh=box("battle map")
assert mw<gw and mh>gh and mx+mw<=477 and my+mh<750
tap(mx+mw*.75,my+mh-65)
tap(*node("Testar toque no fundo"))
node("Toques recebidos")
print("OK: touch reached the underlying activity with the battle map open.")
tap(mx+mw-48,my+48)
x,y,w,h=box("collapsed after battle map")
shell("input","swipe",x+w//2,y+h//2,1900,850,350)
wait()
dx,dy,dw,dh=box("clamped after drag")
assert dx+dw<=477 and dy+dh<585 and (dx!=x or dy!=y)
print("OK: a drag into the game field stayed inside the shared safe region.")
tap(*node("Voltar ao painel"))
tap(*node("Desligar overlay"))
wait(1)
assert "PokeGio floating guide" not in shell("dumpsys","window","windows")
assert "FATAL EXCEPTION" not in shell("logcat","-b","crash","-d")
print("OK: stopped cleanly.")
