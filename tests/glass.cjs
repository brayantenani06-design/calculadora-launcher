const {chromium}=require('playwright'),fs=require('fs'),assert=require('assert')
;(async()=>{
 const b=await chromium.launch({executablePath:'/usr/bin/chromium'})
 try{
 const p=await b.newPage()
 const errors=[]
 p.on('pageerror',e=>errors.push(e.message))
 await p.setContent(fs.readFileSync('projeto/catalogo/glass.html','utf8'))
 for(const [width,height] of [[320,520],[720,320],[390,792]]){
 await p.setViewportSize({width,height})
 for(const mode of ['pin','calc','home','store','folder']){
 await p.evaluate(s=>update(s),{mode,folder:mode==='folder'?'Jogos':'',count:3,title:'Digite seu PIN',hint:mode==='calc'?'128 × 6 =':'Toque em = para entrar',display:'768',folders:['Jogos'],apps:['notas','pares','pulso','luz'].map((id,i)=>({id,folder:i===0?'':'Jogos',installed:i<3})).concat(JSON.parse(fs.readFileSync('loja/catalog.txt','utf8').split('\n')[1]).apps)})
 await p.waitForTimeout(320)
 const state=await p.evaluate(()=>({size:document.querySelector('main').scrollHeight,keys:[...document.querySelectorAll('.key')].map(k=>k.textContent),bottom:document.querySelector('.bottom')?.getBoundingClientRect().bottom}))
 assert.equal(await p.evaluate(()=>getComputedStyle(document.body).backgroundColor),'rgb(0, 0, 0)')
 if(mode==='pin'||mode==='calc')assert.equal(state.keys.filter(k=>/^[0-9]/.test(k)).map(k=>k[0]).join(''),'1234567890')
 if(mode==='calc'){
  assert.equal(await p.locator('.bottom').count(),0)
  assert(!/PIN/i.test(await p.innerText('main')))
  await p.evaluate(()=>{window.pressed=[];window.Glass={act:(cmd,v)=>{if(cmd==='press')pressed.push(v)}}})
  for(const k of ['AC','1','2','3','4','='])await p.getByRole('button',{name:k,exact:true}).click()
  assert.equal(await p.evaluate(()=>pressed.join('')),'AC1234=')
 }
 console.log(width,mode,state.size,state.bottom)
 if(mode==='pin'||mode==='calc')assert.equal(state.keys.length,mode==='pin'?12:20)
 if(width===390)await p.screenshot({path:'/tmp/'+mode+'.png'})
 if(mode==='store'){
 await p.evaluate(()=>{window.events=[];window.Glass={act:(...args)=>events.push(args)}})
 await p.fill('#q','Campo')
 await p.click('#grid .tile')
 await p.click('#play')
 assert.deepEqual(await p.evaluate(()=>events),[['app','minas'],['play','Campo']])
 await p.fill('#q','')
 await p.selectOption('#category',{label:'Instalados'})
 assert.equal(await p.locator('#grid .tile').count(),3)
 }
 }
 }
 assert.deepEqual(errors,[])
 }finally{await b.close()}
})()
