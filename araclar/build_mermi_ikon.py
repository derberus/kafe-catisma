# Mermi ve araba simgeleri. Kullanım: python -P build_mermi_ikon.py <cizmdl.py klasörü>
import sys; sys.path.insert(0,sys.argv[1]); import numpy as np; from cizmdl import ciz; from PIL import Image, ImageDraw
A='app/src/main/assets/'; M=A+'models/'
def al(p,y,t,W):
    a=ciz(M+p,y,t,W); m=~(a==205).all(2); im=np.dstack([a,(m*255).astype('u1')]); return Image.fromarray(im,'RGBA')
def kucult(im,w,h):
    k=min(w/im.width,h/im.height); a=np.asarray(im,float); p=a.copy(); p[...,:3]*=a[...,3:]/255; f=lambda q:np.asarray(Image.fromarray(q.clip(0,255).astype('u1')).resize((max(1,int(im.width*k)),max(1,int(im.height*k))),Image.LANCZOS),float)
    s=np.dstack([f(p[...,:3]),f(a[...,3])]); s[...,:3]=s[...,:3]*255/np.maximum(s[...,3:],1); return Image.fromarray(s.clip(0,255).astype('u1'),'RGBA')
for i in range(4):
    s=kucult(al(f'mermi{i}.mdl',-28,30,700),168,168); s=Image.fromarray(np.dstack([(np.asarray(s,float)[...,:3]*1.35).clip(0,255),np.asarray(s)[...,3]]).astype('u1'),'RGBA'); o=Image.new('RGBA',(176,176)); o.paste(s,((176-s.width)//2,(176-s.height)//2)); o.save(A+f'canta/mermi{i}.png')
# olum mesaji: beyaz araba simgesi; camlar koyu
s=al('car_sedan.mdl',90,0,900); a=np.asarray(s)[...,3]; h,w=a.shape; q=np.full((h,w,4),250,'u1'); q[...,3]=a; s=Image.fromarray(q,'RGBA'); D=ImageDraw.Draw(s); koyu=(60,66,76,255)
xs=[np.nonzero(a[int(h*f)])[0] for f in (.10,.36)]; u0,u1,d0,d1=xs[0][0],xs[0][-1],xs[1][0],xs[1][-1]; mid=(u0+u1)/2; g=w*.03
D.polygon([(u0+g*.2,h*.11),(mid-g*.3,h*.11),(mid-g*.3,h*.34),(u0-(u0-d0)*.62+g*.6,h*.34)],fill=koyu); D.polygon([(mid+g*.3,h*.11),(u1-g*.2,h*.11),(u1+(d1-u1)*.62-g*.6,h*.34),(mid+g*.3,h*.34)],fill=koyu)
s=kucult(s,200,68); o=Image.new('RGBA',(s.width+4,72)); o.paste(s,(2,2)); o.save(A+'icons/w19.png')
# kucuk harita: ustten araba ve motor
sh=Image.new('RGB',(176*5,180),(70,80,90)); x=0
for f in [A+f'canta/mermi{i}.png' for i in range(4)]+[A+'icons/w19.png']: i=Image.open(f); sh.paste(i,(x,0),i); x+=176
sh.save(sys.argv[1]+'/ik.jpg')
