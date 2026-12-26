import json,base64,hashlib,subprocess,sys,pathlib
root=pathlib.Path(__file__).resolve().parent
apps=[]
for id,v,title,group,icon,desc in json.loads((root/'apps.json').read_text()):
 data=(root/f'{id}-{v}.html').read_bytes()
 apps.append(dict(id=id,v=v,title=title,group=group,icon=icon,desc=desc,size=len(data),sha=hashlib.sha256(data).hexdigest()))
payload=json.dumps(dict(revision=int(sys.argv[1]),apps=apps),separators=(',',':')).encode()
signature=subprocess.check_output(['openssl','dgst','-sha256','-sign',sys.argv[2]],input=payload)
package=base64.b64encode(signature)+b'\n'+payload
(root/'catalog.txt').write_bytes(package)
(root.parent/'projeto/catalogo/loja.txt').write_bytes(package)
