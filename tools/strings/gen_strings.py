import sys, os
sys.path.insert(0, os.path.dirname(__file__))
from strings_en_de import EN, DE
from strings_fr_it import FR, IT
from privacy_fr_it import FR_PRIV, IT_PRIV
FR["privacy_text"]=FR_PRIV; IT["privacy_text"]=IT_PRIV
from strings_v2 import EN2, DE2, FR2, IT2
for a,b in [(EN,EN2),(DE,DE2),(FR,FR2),(IT,IT2)]: a.update(b)
def esc(v):
    v=v.replace("\\","\\\\").replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("'","\\'").replace('"','\\"').replace("\n","\\n")
    if v[:1] in "@?": v="\\"+v
    return v
res=sys.argv[1]
for d,lang in [(EN,"values"),(DE,"values-de"),(FR,"values-fr"),(IT,"values-it")]:
    missing=set(EN)-set(d); extra=set(d)-set(EN)
    assert not missing and not extra, (lang, missing, extra)
    out=['<?xml version="1.0" encoding="utf-8"?>','<resources>']
    for k in EN:
        attr=' translatable="false"' if (k=="app_name" and lang!="values") else ""
        if k=="app_name" and lang!="values": continue
        out.append(f'    <string name="{k}">{esc(d[k])}</string>')
    out.append('</resources>')
    open(f"{res}/{lang}/strings.xml","w").write("\n".join(out)+"\n")
    print(lang, len(d))
