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
 await p.evaluate(s=>update(s),{mode,folder:mode==='folder'?'Jogos':'',count:3,title:'Digite seu PIN',hint:mode==='calc'?'128 × 6 =':'Toque em = para entrar',display:'768',folders:['Jogos'],apps:['notas','pares','pulso','luz'].map((id,i)=>({id,folder:i===0?'':'Jogos',installed:i<3}))})
 await p.waitForTimeout(320)
 const state=await p.evaluate(()=>({size:document.querySelector('main').scrollHeight,keys:[...document.querySelectorAll('.key')].map(k=>k.textContent),bottom:document.querySelector('.bottom')?.getBoundingClientRect().bottom}))
 assert.equal(await p.evaluate(()=>getComputedStyle(document.body).backgroundColor),'rgb(0, 0, 0)')
 if(mode==='pin'||mode==='calc')assert.equal(state.keys.filter(k=>/^[0-9]/.test(k)).map(k=>k[0]).join(''),'1234567890')
 console.log(width,mode,state.size,state.bottom)
 if(mode==='pin'||mode==='calc')assert.equal(state.keys.length,mode==='pin'?12:20)
 if(width===390)await p.screenshot({path:'/tmp/'+mode+'.png'})
 }
 }
 assert.deepEqual(errors,[])
 }finally{await b.close()}
})()
