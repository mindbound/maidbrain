from anvil import *
import pickle, sys
X0,X1,Z0,Z1,Y0,Y1 = -48,95,-160,5,50,95
world = {}  # (x,y,z) -> (name, props)
for reg in ['/root/nw/r.0.-1.mca','/root/nw/r.-1.-1.mca']:
    for ch in chunks(reg):
        cx,cz=int(ch['xPos']),int(ch['zPos'])
        if cx*16+15 < X0 or cx*16 > X1 or cz*16+15 < Z0 or cz*16 > Z1: continue
        for sy,pal,idx in blocks(ch):
            if sy*16+15 < Y0 or sy*16 > Y1: continue
            for i in range(4096):
                p = pal[0] if idx is None else pal[idx[i]]
                if p[0] == 'minecraft:air': continue
                x = cx*16 + (i & 15); z = cz*16 + ((i >> 4) & 15); y = sy*16 + (i >> 8)
                if X0<=x<=X1 and Z0<=z<=Z1 and Y0<=y<=Y1:
                    world[(x,y,z)] = (p[0], tuple(sorted(p[1].items())))
pickle.dump(world, open('/root/nw/box.pkl','wb'))
print(len(world))
