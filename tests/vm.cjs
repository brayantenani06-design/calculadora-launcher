// Run with Node and Playwright. Uses an existing private cache of the 236 MiB CD.
const { chromium }=require('playwright')
const fs=require('node:fs'),crypto=require('node:crypto'),path=require('node:path')
const root='projeto/catalogo/vm/'
const hashes=fs.readFileSync(root+'chunks.sha256')
const signatures=['br.lume.foco','br.lume.lista']
;(async()=>{
 const b=await chromium.launch({executablePath:'/usr/bin/chromium'})
 try{
 const p=await b.newPage({viewport:{width:390,height:740}})
 p.on('pageerror',console.error)
 await p.route('https://vm.invalid/**',async r=>{
 const name=new URL(r.request().url()).pathname.slice(1)
 if(name.startsWith('disc/')){
 const offset=Number(name.split('/')[1].split('-')[0])
 const data=fs.readFileSync(path.join(process.argv[2],path.basename(name)))
 const pos=offset/1048576*32
 if(!crypto.createHash('sha256').update(data).digest().equals(hashes.subarray(pos,pos+32)))throw Error('Disk mismatch')
 if(offset===246415360){
 data.fill(32,368640,369778)
 fs.readFileSync(root+'boot.cfg').copy(data,368640)
 }
 return r.fulfill({body:data})
 }
 if(name==='index.html')return r.fulfill({contentType:'text/html',body:fs.readFileSync(root+name,'utf8').replace('const image=await','const image=window.testImage=await')})
 return r.fulfill({path:root+name})
 })
 await p.goto('https://vm.invalid/index.html')
 await p.click('#start')
 await p.waitForFunction(()=>window.testImage)
 await p.waitForFunction(()=>vm && vm.get_instruction_counter()>0)
 await p.evaluate(()=>{window.initialVM=vm;window.changes=[];window.VmWindow={full:value=>changes.push(value)}})
 await p.click('#pause')
 await p.waitForFunction(()=>!vm.is_running()&&document.querySelector('#pause').textContent==='Retomar')
 await p.click('#pause')
 await p.waitForFunction(()=>vm.is_running())
 await p.click('#expand')
 for(const [width,height] of [[390,740],[800,360]]){
  await p.setViewportSize({width,height})
  await p.waitForFunction(()=>document.body.classList.contains('full') && document.getElementById('screen').clientWidth===innerWidth && document.getElementById('screen').clientHeight===innerHeight)
  if(!await p.isVisible('#expand')||await p.isVisible('[data-key]'))throw Error('Unexpected controls')
 }
 await p.click('#expand')
 if(!await p.evaluate(()=>vm===window.initialVM&&changes.join(',')==='true,false'&&!document.body.classList.contains('full')))throw Error('Session changed')
 if(!await p.isVisible('[data-key]'))throw Error('Controls missing')
 console.log('Fullscreen, rotation and return OK')
 if(process.argv.includes('--fullscreen-only'))return
 const start=Date.now()
 while(Date.now()-start<420000){
 await p.waitForTimeout(12000)
 const result=await p.evaluate(ids=>{
 const buf=new Uint8Array(window.testImage)
 const found=new Set()
 for(let i=buf.indexOf(60);i!==-1;i=buf.indexOf(60,i+1)){
 if(buf[i+1]!==112||buf[i+2]!==97||buf[i+3]!==99)continue
 const str=new TextDecoder().decode(buf.subarray(i,i+110))
 for(const id of ids)if(str.includes('<package name="'+id+'"'))found.add(id)
 }
 return [...found]
 },signatures)
 console.log(Math.floor((Date.now()-start)/1000),result)
 if(result.length===signatures.length){console.log('Guest package registry OK');return}
 }
 throw Error('Guest packages not confirmed')
 }finally{await b.close()}
})()
