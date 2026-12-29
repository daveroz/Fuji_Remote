"""The X100VI of the Camera tab: the camera from the front in flat pieces, a Tahusa hood on its lens, silver, its glass in the background's wine; and
in two dark tones, for while it isn't connected.

    python3 assets/x100vi.py        writes app/src/main/res/drawable/x100vi.xml and x100vi_off.xml
"""
import os


def rr(x0,y0,x1,y1,r,f):
    a=r if isinstance(r,tuple) else (r,)*4; tl,tr,br,bl=a
    return (f'M{x0+tl} {y0}H{x1-tr}A{tr} {tr} 0 0 1 {x1} {y0+tr}V{y1-br}A{br} {br} 0 0 1 {x1-br} {y1}H{x0+bl}A{bl} {bl} 0 0 1 {x0} {y1-bl}V{y0+tl}A{tl} {tl} 0 0 1 {x0+tl} {y0}Z',f)
def c(x,y,r,f,hole=0):
    k=lambda r:f'M{x-r} {y}A{r} {r} 0 1 0 {x+r} {y}A{r} {r} 0 1 0 {x-r} {y}Z'
    return (k(r)+(k(hole) if hole else ''),f)
def hood(x, y, R, w, h, f, r, t=0):
    """The Tahusa hood: a wide frame with round corners [r], half [w] by [h], its top and bottom swelling into the lens's circle
    [R] by a soft curve [f]; open inside, its sides [t] thick."""
    dx = ((R + f) ** 2 - (h + f) ** 2) ** 0.5
    k = R / (R + f)
    a, b = dx * k, (h + f) * k
    n = lambda v: f'{v:.1f}'.rstrip('0').rstrip('.')
    p = lambda u, v: f'{n(x + u)} {n(y + v)}'
    d = (f'M{p(-w + r, -h)}H{n(x - dx)}A{f} {f} 0 0 0 {p(-a, -b)}A{R} {R} 0 0 1 {p(a, -b)}A{f} {f} 0 0 0 {p(dx, -h)}H{n(x + w - r)}'
         f'A{r} {r} 0 0 1 {p(w, -h + r)}V{n(y + h - r)}A{r} {r} 0 0 1 {p(w - r, h)}H{n(x + dx)}A{f} {f} 0 0 0 {p(a, b)}'
         f'A{R} {R} 0 0 1 {p(-a, b)}A{f} {f} 0 0 0 {p(-dx, h)}H{n(x - w + r)}A{r} {r} 0 0 1 {p(-w, h - r)}V{n(y - h + r)}A{r} {r} 0 0 1 {p(-w + r, -h)}Z')
    if t:
        q = max(r - t, 14)
        d += rr(x - w + t, y - h + t, x + w - t, y + h - t, q, '')[0]
    return d


def shapes(metal,line,skin,glass,glint):
    s=[]
    ring=lambda x,d: s.append((f'M{214 if d<0 else 1322} 333H{x}A29 29 0 0 {0 if d<0 else 1} {x} 391H{214 if d<0 else 1322}Z'+f'M{x+1*(-d)-15} 362A15 15 0 1 0 {x-d+15} 362A15 15 0 1 0 {x-d-15} 362Z',metal))
    ring(186,-1); ring(1351,1)
    s+=[rr(232,241,342,268,(16,16,6,6),metal),rr(352,237,469,268,(10,10,8,8),metal),rr(371,215,449,229,(12,12,3,3),metal)]
    s.append(('M512 218H646Q658 218 662 229Q663 233 659 237L634 260Q625 268 612 268H512A16 16 0 0 1 496 252V234A16 16 0 0 1 512 218Z',metal))
    s.append(('M226 277H612Q630 277 642 266L676 233Q690 218 710 218H1306A22 22 0 0 1 1328 240V406H208V295A18 18 0 0 1 226 277Z',metal))
    s+=[rr(1318,y,1341,y+46,8,skin) for y in (538,593,648)]
    s.append(rr(208,406,1328,804,0,skin)); s.append(rr(208,803,1328,812,0,line))
    s.append(rr(208,811,1328,839,(0,0,24,24),metal))
    s.append(rr(329,330,463,380,15,line)); s+=[rr(345.5+i*18.4,343,353.5+i*18.4,367,1.5,metal) for i in range(6)]
    s+=[rr(567,288,594,320,9,line),c(580.5,353,48,line),c(580.5,353,32.5,metal)]
    s+=[c(698.5,288,22.5,line),c(698.5,288,11.5,skin),rr(763,264,912,312,14,line),rr(777,277.5,898,299,4,metal)]
    s+=[rr(1048,246,1261,381,17,line),rr(1071,265,1238,363,5,glass),c(1155,314.5,32,metal)]
    L = (872, 592)
    s += [c(*L, 200, line), c(*L, 190, metal, 181), c(*L, 181, skin), c(*L, 125, line), c(*L, 117.5, skin), c(*L, 108, line), c(875, 593, 79.5, glass)]
    s.append(('M889 527A59.5 59.5 0 0 1 945.5 593A9 9 0 0 1 927.5 594A41.5 41.5 0 0 0 886 544.6A9 9 0 0 1 889 527Z',glint))
    s += [(hood(*L, 257, 310, 194, 48, 48, 41), line), (hood(*L, 247, 300, 184, 58, 38, 21), metal)]
    return s
BOX=(155,213,1228,628)
def vector(p):
    x, y, w, h = BOX
    return ('<?xml version="1.0" encoding="utf-8"?>\n<!-- The X100VI from the front, in flat pieces of the app\'s own colours; drawn by assets/x100vi.py -->\n'
     f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{w/8.5:.1f}dp" android:height="{h/8.5:.1f}dp" android:viewportWidth="{w}" android:viewportHeight="{h}">\n'
     f'    <group android:translateX="{-x}" android:translateY="{-y}">\n'+''.join(f'        <path android:fillColor="{f}" android:fillType="evenOdd" android:pathData="{d}" />\n' for d,f in shapes(*p))+'    </group>\n</vector>\n')
# metal, lines (the card's own colour), leather, glass, the light in the glass
SILVER = ('#CFC7B9', '#150D0D', '#2C2323', '#5A2533', '#F0EFE0')
OFF = ('#4A3F3F', '#150D0D', '#2C2323', '#3A3030', '#6B5F5E')

if __name__ == '__main__':
    root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
    for name, tones in (('x100vi', SILVER), ('x100vi_off', OFF)):
        open(os.path.join(root, f'app/src/main/res/drawable/{name}.xml'), 'w').write(vector(tones))
