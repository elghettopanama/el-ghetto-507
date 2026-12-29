# lista.py carpeta version nativo [base] [apk]  -> lista de archivos con su huella
import sys,os,hashlib,re
d,v,n=sys.argv[1:4]; base=sys.argv[4] if len(sys.argv)>4 else "-"; L=["ghetto507 1","version "+v,"nativo "+n,"base "+base]
if len(sys.argv)>5: b=open(sys.argv[5],"rb").read(); L.append("apk %s %d"%(hashlib.sha256(b).hexdigest(),len(b)))
for r,_,fs in sorted(os.walk(d)):
    for f in sorted(fs):
        p=os.path.relpath(os.path.join(r,f),d); assert re.fullmatch(r"[A-Za-z0-9_][A-Za-z0-9_./@-]*",p),p; b=open(os.path.join(r,f),"rb").read(); L.append("f %s %d %s"%(hashlib.sha256(b).hexdigest(),len(b),p))
print("\n".join(L))
