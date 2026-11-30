import re
from icons import svg, SETS, I
src=open('../v5-univers/rams-maintenant.html').read()
src=src.replace('href="base.css"','href="../v5-univers/base.css"').replace('href="rams.css"','href="../v5-univers/rams.css"><link rel="stylesheet" href="dock.css"')
src=src.replace('11 automates rangés','11 services rangés')
assert 'utomate' not in src.split('<div class="dock">')[0] and 'umain' not in src.split('<div class="dock">')[0]
def dock(set_='B', active=0, pressed=None):
    names=SETS[set_][1]; labels=['Maintenant','Personnes','Services']; badges=['2','2','11']
    ks=''
    for i,(n,l,b) in enumerate(zip(names,labels,badges)):
        cls='k'+(' on' if i==active else '')+(' pressed' if i==pressed else '')
        ks+=f'<div class="{cls}" aria-label="{l}">{svg(n)}<span class="b">{b}</span></div>'
    ks+=f'<div class="k new" aria-label="Nouveau message">{svg("plus")}</div>'
    return '<div class="dock">'+ks+'</div>'
a=src.index('<div class="dock">'); b=src.index('<div class="gesture">')
open('maintenant.html','w').write(src[:a]+dock()+'\n'+src[b:])
tip='<div class="tip" id="tip">Services</div><script>const k=document.querySelectorAll(".dock .k")[2].getBoundingClientRect(),t=document.getElementById("tip");t.style.left=(k.left+k.width/2-t.offsetWidth/2)+"px";t.style.top=(k.top-t.offsetHeight-10)+"px";</script>'
open('appui-long.html','w').write(src[:a]+dock(pressed=2)+'\n'+tip+'\n'+src[b:])
# planche
rows=''
for key,(nom,names) in SETS.items():
    cells=''
    for n,l in zip(names,['Maintenant','Personnes','Services']):
        cells+=f'<div class="cell"><div class="pair"><span class="ic on">{svg(n)}</span><span class="ic">{svg(n)}</span></div><span class="lbl">{l}</span></div>'
    rec=' rec' if key=='B' else ''
    tag='<span class="reco">Recommandé</span>' if key=='B' else ''
    mini=''.join(f'<div class="k{" on" if i==0 else ""}">{svg(n)}</div>' for i,n in enumerate(names))+f'<div class="k new">{svg("plus")}</div>'
    rows+=f'<div class="set{rec}"><div class="hd"><b>Jeu {key} · {nom}</b>{tag}</div><div class="cells">{cells}</div><div class="dock mini">{mini}</div></div>'
open('planche-icones.html','w').write(open('_planche.tpl').read().replace('{{ROWS}}',rows))
