const {chromium}=require('playwright'),fs=require('fs'),assert=require('assert'),crypto=require('crypto')
const catalog=fs.readFileSync('loja/catalog.txt','utf8')
const payload=catalog.slice(catalog.indexOf('\n')+1)
assert(crypto.verify('sha256',Buffer.from(payload),{key:fs.readFileSync('projeto/catalogo/loja.der'),format:'der',type:'spki'},Buffer.from(catalog.split('\n')[0],'base64')))
;(async()=>{
 const b=await chromium.launch({executablePath:'/usr/bin/chromium'})
 try{
 for(const a of JSON.parse(payload).apps){
 const file=fs.readFileSync('loja/'+a.id+'-'+a.v+'.html')
 assert.equal(file.length,a.size)
 assert.equal(crypto.createHash('sha256').update(file).digest('hex'),a.sha)
 const p=await b.newPage({viewport:{width:360,height:640}})
 const errors=[]
 p.on('pageerror',e=>errors.push(e.message))
 p.setDefaultTimeout(2500)
 await p.route('**/*',r=>r.fulfill({contentType:'text/html',body:file}))
 await p.goto('https://'+a.id+'.invalid/')
 switch(a.id){
 case 'minas':await p.click('#grid button');break
 case 'trilha':await p.click('#start');break
 case 'tempo':await p.click('#run');break
 case 'tarefas':await p.fill('#field','Comprar');await p.press('#field','Enter');await p.reload();assert((await p.innerText('#list')).includes('Comprar'));break
 case 'unidades':await p.fill('#amount','13');assert(await p.innerText('#result'));break
 case 'pincel':await p.click('#pad');await p.click('#undo');break
 }
 assert.deepEqual(errors,[])
 console.log(a.id,'OK')
 await p.close()
 }
 }finally{await b.close()}
})()
