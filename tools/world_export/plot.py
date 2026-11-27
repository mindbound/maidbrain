import csv, sys
from PIL import Image, ImageDraw
X0,Z0,S=-48,-160,6
img=Image.open('/root/nw/map.png').convert('RGB'); d=ImageDraw.Draw(img)
cols={'north':(255,0,0),'north-east':(255,140,0),'north-west':(255,0,255),'east':(0,255,255),'north-near':(255,255,255)}
for name,c in cols.items():
    try: rows=list(csv.DictReader(open(f'/root/mb/maidbrain/run-selftest/route-{name}.csv')))
    except FileNotFoundError: continue
    pts=[((float(r['x'])-X0)*S,(float(r['z'])-Z0)*S) for r in rows]
    d.line(pts, fill=c, width=2)
    for r in rows:
        if r['water']=='true':
            x,z=(float(r['x'])-X0)*S,(float(r['z'])-Z0)*S; d.ellipse([x-2,z-2,x+2,z+2], fill=(0,0,0))
img.save('/root/nw/tracks.png')
