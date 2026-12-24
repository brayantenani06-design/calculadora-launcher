const {chromium}=require('playwright'),assert=require("assert"),cp=require('child_process')
;(async()=>{const b=await chromium.launch({executablePath:'/usr/bin/chromium',args:['--no-sandbox']})
try{
let sockets=[],events=[],online=true
async function page(id){
 let p=await b.newPage({viewport:{width:360,height:640}})
 p.setDefaultTimeout(15000)
 p.on('pageerror',e=>console.error(e));p.on('console',e=>console.log(e.text().slice(0,100)))
 await p.route('https://'+id+'.invalid/**',r=>r.fulfill({path:'projeto/catalogo/'+id+new URL(r.request().url()).pathname}))
 await p.routeWebSocket(/wss:.*/,s=>{sockets.push(s);s.onMessage(msg=>{
 let [type,m,filter]=JSON.parse(msg)
 if(type==='REQ'&&filter['#d'])for(const event of events)if(event.kind===30078&&filter['#d'].includes(event.tags[0][1]))s.send(JSON.stringify(['EVENT',m,event]))
 if(type==='EVENT'&&online){events.push(m);s.send(JSON.stringify(['OK',m.id,true,'']));sockets.forEach(x=>x.send(JSON.stringify(['EVENT','inbox',m])))}
 })})
 await p.goto('https://'+id+'.invalid/index.html')
 return p
}
let a=await page('msgr'),d=await page('msgr')
await a.click('#add');await a.fill('#person','Teste');await a.fill('#address',await d.inputValue('#code'));await a.click('#form button')
await a.fill('#bodyText','Olá mundo!');await a.click('#send');await d.click('.room');await d.locator('.bubble').filter({hasText:'Olá mundo!'}).waitFor();assert(!JSON.stringify(events).includes('Olá mundo!'))
online=false;await d.fill('#bodyText','Retorno!');await d.click('#send');await d.getByText(/Na fila/).waitFor();online=true;await d.reload();await a.getByText('Retorno!',{exact:false}).waitFor()
assert.equal(await a.innerText('#peerNumber'),await d.inputValue('#number'))
assert.equal(await a.innerText('.sender'),await d.inputValue('#number'))
assert((await d.innerText('#myNumber')).includes(await d.inputValue('#number')))
console.log('Msgr OK',events.length)
await a.click('#back');await d.click('summary');await d.click('#activate');await d.getByText(/Número publicado/).waitFor()
const number=await d.inputValue('#number')
await a.click('#add');await a.fill('#person','Contato');await a.fill('#address',number);await a.click('#form button')
await a.getByText(/localizado/).waitFor();assert.equal(await a.inputValue('#address'),await d.inputValue('#code'))
await a.click('#form button');await a.click('#details');assert((await a.innerText('#error')).includes(number))
await d.reload();assert.equal(await d.inputValue('#number'),number);console.log('Number OK')
let p=await page('ask')
await p.route('https://pt.wikipedia.org/**',r=>r.fulfill({body:cp.execFileSync('curl',['-fsSL',r.request().url()]),headers:{'Access-Control-Allow-Origin':'*','Content-Type':'application/json'}}))
await p.click('text=Brasil');await p.locator('article small').getByText(/Wikipédia/).count()
await p.getByText(/Wikipédia • Brasil/).first().waitFor();console.log('Wiki OK')
await p.fill('form textarea','Quanto é 16 × 3?');await p.click('form button');assert((await p.locator('article').last().innerText()).endsWith('48'))
let length=0
await p.route('https://generativelanguage.googleapis.com/**',r=>{
 const req=r.request()
 const json=req.method()==='GET'?{models:[{name:'models/gemini-2.5-flash',supportedGenerationMethods:['generateContent']}]}:{candidates:[{content:{parts:[{text:'Resposta simulada'}]}}]}
 if(req.method()==='POST')length=req.postDataJSON().contents.length
 return r.fulfill({json,headers:{'Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'*'}})
})
await p.click('summary');await p.fill('#key','fake-test-key');await p.click('#apply')
for(const q of ['Explique o tema','E mais?']){
 await p.fill('form textarea',q);await p.click('form button');await p.waitForFunction(()=>!document.querySelector('form button').disabled)
}
assert.equal(length,3);assert(!await p.evaluate(()=>JSON.stringify(localStorage).includes('fake-test-key')))
console.log('Gemini mock OK')
}finally{await b.close()}})()
