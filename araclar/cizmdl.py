# mdl'yi yazılımla çizer: python cizmdl.py çıktı.jpg W dosya:yaw:pitch[:olcek] ...
import struct,sys,numpy as np
from PIL import Image
def oku(p):
    b=open(p,'rb').read();n=struct.unpack_from('<i',b,4)[0];o=8;P=[]
    for _ in range(n):
        m,c=struct.unpack_from('<ii',b,o);o+=8
        if b[3:4]==b'2':
            l=struct.unpack_from('<3i',b,o);o+=12
        else: l=None
        v=np.frombuffer(b,'<f4',c*8,o).reshape(c,8);o+=c*32
        if l: ix=np.frombuffer(b,'<u2',sum(l),o).astype(int)[:l[0]];o+=sum(l)*2
        else: ix=np.arange(c)
        P.append((m,v,ix.reshape(-1,3)))
    return P
def ciz(p,yaw,pit,W=700):
    P=oku(p);im=np.asarray(Image.open(p[:-3]+'jpg').convert('RGB')).astype(float)
    V=np.vstack([v[t].reshape(-1,8) for _,v,t in P]);a,b=np.radians([yaw,pit])
    R=np.array([[1,0,0],[0,np.cos(b),-np.sin(b)],[0,np.sin(b),np.cos(b)]])@np.array([[np.cos(a),0,np.sin(a)],[0,1,0],[-np.sin(a),0,np.cos(a)]])
    X=V[:,:3]@R.T;Nn=V[:,3:6]@R.T;lo,hi=X.min(0),X.max(0);k=(W-20)/max(hi[0]-lo[0],hi[1]-lo[1]);H=int((hi[1]-lo[1])*k)+20
    x=(X[:,0]-lo[0])*k+10;y=H-10-(X[:,1]-lo[1])*k;Z=X[:,2];O=np.full((H,W,3),205.);D=np.full((H,W),-1e9);h,w=im.shape[:2]
    for i in range(0,len(V),3):
        px,py=x[i:i+3],y[i:i+3];x0,x1,y0,y1=int(px.min()),int(px.max())+2,int(py.min()),int(py.max())+2
        d=(px[1]-px[0])*(py[2]-py[0])-(px[2]-px[0])*(py[1]-py[0])
        if abs(d)<1e-9: continue
        gx,gy=np.meshgrid(np.arange(max(0,x0),min(W,x1))+.0,np.arange(max(0,y0),min(H,y1))+.0)
        if gx.size==0: continue
        u=((gx-px[0])*(py[2]-py[0])-(px[2]-px[0])*(gy-py[0]))/d;v=((px[1]-px[0])*(gy-py[0])-(gx-px[0])*(py[1]-py[0]))/d
        q=(u>=-.001)&(v>=-.001)&(u+v<=1.001)
        if not q.any(): continue
        zz=Z[i]+u*(Z[i+1]-Z[i])+v*(Z[i+2]-Z[i]);iy,ix=gy[q].astype(int),gx[q].astype(int);z=zz[q];s=z>D[iy,ix]
        if not s.any(): continue
        iy,ix,z=iy[s],ix[s],z[s];uu,vv=u[q][s],v[q][s];D[iy,ix]=z
        t=V[i,6:8]*(1-uu-vv)[:,None]+V[i+1,6:8]*uu[:,None]+V[i+2,6:8]*vv[:,None];n=Nn[i]*(1-uu-vv)[:,None]+Nn[i+1]*uu[:,None]+Nn[i+2]*vv[:,None]
        l=.45+.65*np.clip(n@np.array([-.4,.7,.6]),0,1);O[iy,ix]=im[(t[:,1]%1*h).astype(int)%h,(t[:,0]%1*w).astype(int)%w]*l[:,None]
    return np.clip(O,0,255).astype('uint8')
if __name__=='__main__':
    W=int(sys.argv[2]);L=[]
    for a in sys.argv[3:]:
        p,yw,pt=a.rsplit('|',2);L.append(ciz(p,float(yw),float(pt),W))
    H=max(l.shape[0] for l in L);C=min(3,len(L));S=np.full((H*((len(L)+C-1)//C),W*C,3),205,'uint8')
    for i,l in enumerate(L): r,c=i//C,i%C;S[r*H:r*H+l.shape[0],c*W:c*W+W]=l
    Image.fromarray(S).save(sys.argv[1],quality=88)
