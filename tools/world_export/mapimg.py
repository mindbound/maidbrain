import pickle, numpy as np
from PIL import Image, ImageDraw
w = pickle.load(open('/root/nw/box.pkl','rb'))
X0,X1,Z0,Z1 = -48,95,-160,5
PLANT = ('grass','flower','tulip','poppy','dandelion','daisy','cornflower','allium','lilac','bush','clover','garden','sugar_cane','seagrass','torch','lichen','petal','fern','rose','peony','bluet','orchid','sprout')
top = {}
for (x,y,z),(n,p) in w.items():
    if any(k in n for k in PLANT) and 'grass_block' not in n: continue
    if (x,z) not in top or y > top[(x,z)][0]: top[(x,z)] = (y,n)
S=6
img = Image.new('RGB', ((X1-X0+1)*S, (Z1-Z0+1)*S))
d = ImageDraw.Draw(img)
for (x,z),(y,n) in top.items():
    if 'water' in n: c=(40,80,200)
    elif 'leaves' in n: c=(20,110,20)
    elif 'log' in n or 'planks' in n or 'branch' in n: c=(150,100,40)
    elif 'sand' in n: c=(230,220,150)
    else:
        g = int(np.clip((y-60)*18, 0, 255)); c=(g//2, 80+g//2, g//3)
    d.rectangle([(x-X0)*S,(z-Z0)*S,(x-X0)*S+S-1,(z-Z0)*S+S-1], fill=c)
for gx in range(X0, X1+1):
    if gx % 10 == 0: d.line([((gx-X0)*S,0),((gx-X0)*S,(Z1-Z0+1)*S)], fill=(0,0,0))
for gz in range(Z0, Z1+1):
    if gz % 10 == 0: d.line([(0,(gz-Z0)*S),((X1-X0+1)*S,(gz-Z0)*S)], fill=(0,0,0))
for (px,pz,col) in [(18,-15,(255,0,0)),(24,-94,(255,0,255)),(45,18,(255,255,0))]:
    if X0<=px<=X1 and Z0<=pz<=Z1: d.ellipse([(px-X0)*S-6,(pz-Z0)*S-6,(px-X0)*S+12,(pz-Z0)*S+12], outline=col, width=3)
img.save('/root/nw/map.png')
# heights histogram for sanity
ys=[y for (y,n) in top.values()]
print(min(ys), max(ys))
