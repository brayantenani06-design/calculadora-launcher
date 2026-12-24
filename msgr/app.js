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
$('code').value=npubEncode(me)
$('copy').onclick=async()=>{try{await navigator.clipboard.writeText($('code').value);text('copy','Copiado')}catch{$('code').focus();$('code').select();text('copy','Segure o texto para copiar')}}
$('add').onclick=()=>{$('form').hidden=!$('form').hidden;$('identity').open=false}
$('form').onsubmit=e=>{
 e.preventDefault()
 try{
 const {type,data}=decode($('address').value.trim())
 if(type!=='npub'||data===me)throw Error()
 v2.utils.getConversationKey(sk,data)
 db.contacts[data]=$('person').value.trim()||data.slice(0,10)
 $('form').reset();$('form').hidden=true;text('error','');openRoom(data)
 }catch{text('error','Confira o código público da outra pessoa.')}
}
function node(tag,value,cls=''){let n=document.createElement(tag);n.className=cls;n.textContent=value;return n}
const name=id=>db.contacts[id]||npubEncode(id).slice(0,16)+'…'
function openRoom(id){
 let prev=active;active=id
 $('list').hidden=!!id;$('chat').hidden=!id
 for(const k of ['bar','compose'])$(k).style.display=id?'flex':'none'
 if(id){for(const m of db.messages)if(m.peer===id)m.unread=false;text('who',name(id))}
 if(prev!==id)$('bodyText').value=''
 save();draw()
}
$('back').onclick=()=>openRoom('')
$('details').onclick=()=>{let c=npubEncode(active);openRoom('');$('form').hidden=false;$('address').value=c;$('person').value=db.contacts[decode(c).data]||'';$('list').scrollTop=0}
function draw(){
 const panel=$(active?'chat':'rooms');panel.textContent=''
 if(!active){
 const keys=[...new Set([...db.messages.map(m=>m.peer).reverse(),...Object.keys(db.contacts)])]
 if(!keys.length){panel.append(node('h2','Comece uma conversa'),node('p','Compartilhe seu código ou toque em + Nova para adicionar alguém.'));return}
 for(const id of keys){
 const arr=db.messages.filter(m=>m.peer===id),last=arr[arr.length-1],count=arr.filter(m=>m.unread).length
 const b=node('button',name(id)+(count?' • '+count:''),'room')
 b.append(node('small',last?last.body.slice(0,55):'Toque para conversar'));b.onclick=()=>openRoom(id);panel.append(b)
 }
 }else{
 for(const m of db.messages.filter(m=>m.peer===active)){
 const n=node('div',m.body,'bubble'+(m.mine?' mine':''))
 n.append(node('small',new Date(m.time).toLocaleString('pt-BR',{day:'2-digit',month:'2-digit',hour:'2-digit',minute:'2-digit'})+(m.mine?(m.event?' · Na fila':' · Enviada'):'')))
 panel.append(n)
 }
 if(!panel.children.length)panel.append(node('p','Envie a primeira mensagem. “Enviada” significa que um servidor aceitou o envio.'))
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
 if(id===auth){s.send(JSON.stringify(['CLOSE','inbox']));sync();return}
 const m=db.messages.find(x=>x.event&&x.id===id)
 if(m){delete m.event;save();draw()}
 }else if(type==='EVENT'&&id==='inbox')receive(e)
 }catch{}
 }
}
draw()
for(const host of ['relay.damus.io','nos.lol','relay.primal.net'])connect('wss://'+host)
setInterval(()=>sockets.forEach(s=>db.messages.forEach(m=>publish(s,m))),45000)
