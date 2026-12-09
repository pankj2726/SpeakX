import colorsys, json

PALETTE = {
 "ink-dark":       ("#141413", "Main / Dark — primary text, dark backgrounds"),
 "canvas-light":   ("#faf9f5", "Main / Light — light backgrounds, text on dark"),
 "gray-mid":       ("#b0aea5", "Main / Mid Gray — secondary elements"),
 "gray-light":     ("#e8e6dc", "Main / Light Gray — subtle backgrounds"),
 "accent-orange":  ("#d97757", "Accent / Orange — primary accent"),
 "accent-blue":    ("#6a9bcc", "Accent / Blue — secondary accent"),
 "accent-green":   ("#788c5d", "Accent / Green — tertiary accent"),
}

def hex2rgb(h):
    h=h.lstrip('#'); return tuple(int(h[i:i+2],16) for i in (0,2,4))

def lin(c):
    c=c/255.0
    return c/12.92 if c<=0.04045 else ((c+0.055)/1.055)**2.4

def rel_lum(rgb):
    r,g,b=[lin(c) for c in rgb]
    return 0.2126*r+0.7152*g+0.0722*b

def contrast(a,b):
    la,lb=rel_lum(a),rel_lum(b)
    hi,lo=max(la,lb),min(la,lb)
    return (hi+0.05)/(lo+0.05)

out=[]
for name,(hx,desc) in PALETTE.items():
    r,g,b=hex2rgb(hx)
    h,l,s=colorsys.rgb_to_hls(r/255,g/255,b/255)
    out.append({
      "token":name,"hex":hx.upper(),"rgb":[r,g,b],
      "hsl":[round(h*360,1),round(s*100,1),round(l*100,1)],
      "css":f"rgb({r} {g} {b})","role":desc
    })
print("=== PALETTE ===")
for o in out:
    print(f"{o['token']:<14} {o['hex']}  rgb{o['rgb']}  hsl({o['hsl'][0]}, {o['hsl'][1]}%, {o['hsl'][2]}%)")

print("\n=== CONTRAST MATRIX (WCAG 2.x) ===")
keys=list(PALETTE)
print(f"{'pair':<34}{'ratio':>7}  AA-normal AA-large AAA")
pairs=[("ink-dark","canvas-light"),("ink-dark","gray-light"),("ink-dark","gray-mid"),
       ("gray-mid","canvas-light"),("gray-mid","gray-light"),
       ("accent-orange","canvas-light"),("accent-orange","ink-dark"),
       ("accent-blue","canvas-light"),("accent-blue","ink-dark"),
       ("accent-green","canvas-light"),("accent-green","ink-dark"),
       ("canvas-light","ink-dark"),("canvas-light","accent-orange")]
rows=[]
for f,b in pairs:
    fc,bc=hex2rgb(PALETTE[f][0]),hex2rgb(PALETTE[b][0])
    cr=contrast(fc,bc)
    rows.append((f,b,round(cr,2)))
    print(f"{f+' on '+b:<34}{cr:>7.2f}  {'PASS' if cr>=4.5 else 'FAIL':<9} {'PASS' if cr>=3 else 'FAIL':<8} {'PASS' if cr>=7 else 'FAIL'}")

json.dump({"palette":out,"contrast":[{"fg":f,"bg":b,"ratio":r} for f,b,r in rows]},
          open('/tmp/color_data.json','w'), indent=2)
