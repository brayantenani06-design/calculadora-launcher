import {generateSecretKey,getPublicKey,verifyEvent,finalizeEvent,getEventHash} from 'nostr-tools/pure'
import {npubEncode,decode} from 'nostr-tools/nip19'
import {v2} from 'nostr-tools/nip44'
import {wrapEvent} from 'nostr-tools/nip59'
const $=id=>document.getElementById(id), text=(id,x)=>$(id).textContent=x
const db=JSON.parse(localStorage.msgr||'null')||{key:Array.from(generateSecretKey()),contacts:{},messages:[]}
const sk=new Uint8Array(db.key),me=getPublicKey(sk),sockets=new Set(),seen=new Set()
let active=''
function save(){
 try{localStorage.msgr=JSON.stringify(db)}catch{alert('Sem espaço para salvar. As alterações podem ser perdidas.')}
}
save()
// An opt-in, signed, addressable Nostr event maps the short alias to the full key.
const numberOf=pub=>(parseInt(pub.slice(0,12),16)%1000000000000).toString().padStart(12,'0')
const pretty=v=>v.replace(/(.{4})(?=.)/g,'$1 ')
const mine=numberOf(me),tag=n=>'msgr-v4-'+n
const directoryKind=30078
let registration=null,request=null
$('number').value=pretty(mine)
text('myNumber','Seu número Msgr • '+pretty(mine))
function showRegistration(){
 text('activate',db.listed?'Renovar cadastro':'Ativar número')
 text('registered',db.listed?'Número publicado. Renove se não for encontrado.':'Ative para que outras pessoas encontrem você pelo número.')
}
showRegistration()
$('activate').onclick=()=>{
 if(!sockets.size){text('registered','Sem conexão. Tente novamente.');return}
 registration=finalizeEvent({kind:directoryKind,tags:[['d',tag(mine)]],content:'Msgr 4',created_at:Math.floor(Date.now()/1000)},sk)
 const thisEvent=registration
 text('registered','Publicando…')
 sockets.forEach(s=>publish(s,{event:registration}))
 setTimeout(()=>{if(registration===thisEvent){registration=null;text('registered','Sem confirmação. Tente novamente ou use o código longo.')}},9000)
}
$('copyNum').onclick=async()=>{try{await navigator.clipboard.writeText(mine);text('copyNum','Copiado')}catch{$('number').focus();$('number').select();text('copyNum','Segure para copiar')}}
function lookup(num){
 if(num===mine){text('error','Use o número da outra pessoa.');return}
 if(!sockets.size){text('error','Conecte-se à internet para localizar o número.');return}
 const id='find-'+Date.now()
 request={id,num,hits:new Set()}
 text('error','Procurando o número…')
 sockets.forEach(s=>s.send(JSON.stringify(['REQ',id,{kinds:[directoryKind],'#d':[tag(num)],limit:10}])))
 setTimeout(()=>{
 sockets.forEach(s=>{if(s.readyState===1)s.send(JSON.stringify(['CLOSE',id]))})
 if(request?.id!==id)return
 const hits=request.hits;request=null
 if(hits.size!==1){text('error',hits.size?'Há mais de uma chave. Peça o código npub.':'Número não encontrado. Peça para a pessoa ativar ou renovar o número e tente novamente.');return}
 const pub=[...hits][0]
 $('address').value=npubEncode(pub)
 text('error','Número '+pretty(num)+' localizado. Confira o código com a pessoa e toque em Conversar.')
 },4000)
}
$('address').oninput=()=>{request=null;text('error','')}

$('code').value=npubEncode(me)
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('code').value);text('copy','Copiado')}catch{$('code').focus();$('code').select();text('copy','Segure o texto para copiar')}}
$('add').onclick=()=>{request=null;text('error','');$('form').hidden=!$('form').hidden;$('identity').open=false}
$('form').onsubmit=e=>{
 e.preventDefault()
 try{
 const raw=$('address').value.trim(),digits=raw.replace(/[\s-]/g,'')
 if(/^\d+$/.test(digits)){
 if(digits.length!==12)text('error','O número Msgr tem 12 dígitos.')
 else lookup(digits)
 return
 }
 const {type,data}=decode(raw)
 if(type!=='npub'||data===me)throw Error()
 v2.utils.getConversationKey(sk,data)
 db.contacts[data]=$('person').value.trim()||data.slice(0,10)
 $('form').reset();$('form').hidden=true;text('error','');openRoom(data)
 }catch{text('error','Confira o código público da outra pessoa.')}
}
function node(tag,value,cls=''){let n=document.createElement(tag);n.className=cls;n.textContent=value;return n}
const name=id=>db.contacts[id]||npubEncode(id).slice(0,16)+'…'
function openRoom(id){
 request=null;
 let prev=active;active=id
 $('list').hidden=!!id;$('chat').hidden=!id
 for(const k of ['bar','compose'])$(k).style.display=id?'flex':'none'
 if(id){for(const m of db.messages)if(m.peer===id)m.unread=false;text('who',name(id));text('peerNumber',pretty(numberOf(id)))}
 if(prev!==id)$('bodyText').value=''
 save();draw()
}
$('back').onclick=()=>openRoom('')
$('details').onclick=()=>{let c=npubEncode(active);request=null;text('error','Número Msgr • '+pretty(numberOf(active)));$('identity').open=false;openRoom('');$('form').hidden=false;$('address').value=c;$('person').value=db.contacts[decode(c).data]||'';$('list').scrollTop=0}
function draw(){
 const panel=$(active?'chat':'rooms');panel.textContent=''
 if(!active){
 const keys=[...new Set([...db.messages.map(m=>m.peer).reverse(),...Object.keys(db.contacts)])]
 if(!keys.length){panel.append(node('h2','Comece uma conversa'),node('p','Compartilhe seu número '+pretty(mine)+' depois de ativá-lo em Meu número e código. Para adicionar alguém, toque em + Nova.'));return}
 for(const id of keys){
 const arr=db.messages.filter(m=>m.peer===id),last=arr[arr.length-1],count=arr.filter(m=>m.unread).length
 const b=node('button',name(id)+(count?' • '+count:''),'room')
 b.append(node('small',last?last.body.slice(0,55):'Toque para conversar'));b.onclick=()=>openRoom(id);panel.append(b)
 }
 }else{
 for(const m of db.messages.filter(m=>m.peer===active)){
 const n=node('div',m.body,'bubble'+(m.mine?' mine':''))
 if(!m.mine)n.prepend(node('small',pretty(numberOf(m.peer)),'sender'))
 n.append(node('small',new Date(m.time).toLocaleString('pt-BR',{day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'})+(m.mine?(m.event?' · Na fila':' · Enviada'):'')))
 panel.append(n)
 }
 if(!panel.children.length)panel.append(node('p','Envie a primeira mensagem para '+pretty(numberOf(active))+'. “Enviada” significa que um servidor aceitou o envio.'))
 panel.scrollTop=panel.scrollHeight
 }
}
function publish(s,m){if(s.readyState===1&&m.event)s.send(JSON.stringify(['EVENT',m.event]))}
$('send').onclick=()=>{
 const body=$('bodyText').value.trim();if(!active||!body)return
 try{
 const event=wrapEvent({kind:14,content:body,tags:[['p',active],['nonce-id',Array.from(crypto.getRandomValues(new Uint8Array(16))).join('-')]],created_at:Math.floor(Date.now()/1000)},sk,active)
 const m={event,id:event.id,body,peer:active,time:Date.now(),mine:true}
 db.messages.push(m);save();$('bodyText').value='';draw();sockets.forEach(s=>publish(s,m))
 }catch{alert('Não foi possível preparar a mensagem. Atualize o Android System WebView.')}
}
function decrypt(e){return JSON.parse(v2.decrypt(e.content,v2.utils.getConversationKey(sk,e.pubkey)))}
function receive(e){
 if(!e.tags?.some(t=>t[0]==='p'&&t[1]===me)||e.kind!==1059||seen.has(e.id)||e.content.length>32000||!verifyEvent(e))return
 seen.add(e.id)
 const seal=decrypt(e)
 if(seal.kind!==13||!verifyEvent(seal))return
 const r=decrypt(seal)
 if(r.pubkey!==seal.pubkey||r.kind!==14||r.id!==getEventHash(r)||!r.tags.some(t=>t[0]==='p'&&t[1]===me)||typeof r.content!=='string'||r.content.length>1500||db.messages.some(m=>m.id===r.id))return
 db.messages.push({peer:r.pubkey,id:r.id,time:r.created_at*1000,body:r.content,unread:active!==r.pubkey})
 db.messages.sort((a,b)=>a.time-b.time);save();draw()
}
function status(){text('status',sockets.size?'● Conectado • Nostr':'○ Desconectado • envios na fila')}
function connect(url){
 const s=new WebSocket(url)
 function sync(){s.send(JSON.stringify(['REQ','inbox',{kinds:[1059],'#p':[me],limit:150}]));db.messages.forEach(m=>publish(s,m))}
 s.onopen=()=>{sockets.add(s);status();sync()}
 s.onclose=()=>{sockets.delete(s);status();setTimeout(()=>connect(url),8500)}
 let auth=''
 s.onmessage=({data})=>{
 try{
 if(data.length>50000)return
 const [type,id,e]=JSON.parse(data)
 if(type==='AUTH'&&!auth&&typeof id==='string'){
 const signed=finalizeEvent({kind:22242,created_at:Math.floor(Date.now()/1000),content:'',tags:[['relay',url],['challenge',id]]},sk)
 auth=signed.id;s.send(JSON.stringify(['AUTH',signed]))
 }else if(type==='OK'&&e===true){
 if(id===registration?.id){db.listed=true;registration=null;save();showRegistration();return}
 if(id===auth){s.send(JSON.stringify(['CLOSE','inbox']));sync();return}
 const m=db.messages.find(x=>x.event&&x.id===id)
 if(m){delete m.event;save();draw()}
 }else if(type==='EVENT'&&id==='inbox')receive(e)
 else if(type==='EVENT'&&request&&id===request.id&&e.kind===directoryKind&&e.tags.find(t=>t[0]==='d')?.[1]===tag(request.num)&&numberOf(e.pubkey)===request.num&&verifyEvent(e))request.hits.add(e.pubkey)
 }catch{}
 }
}
draw()
for(const host of ['relay.damus.io','nos.lol','relay.primal.net'])connect('wss://'+host)
setInterval(()=>sockets.forEach(s=>db.messages.forEach(m=>publish(s,m))),45000)
