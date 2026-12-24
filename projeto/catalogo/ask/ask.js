const el=s=>document.querySelector(s),log=el('main'),input=el('textarea'),send=el('form button')
let key='',historyList=[],model=''
el('#apply').onclick=()=>{
 if(send.disabled)return
 key=el('#key').value.trim();el('#key').value='';model='';historyList=[]
 el('#mode').textContent=key?'Gemini • Opções':'Pesquisa • Configurar IA'
 el('details').open=false;log.textContent=''
}
function add(title,value,mine=false){
 const n=document.createElement('article'),h=document.createElement('small')
 h.textContent=title;n.append(h,document.createTextNode(value));if(mine)n.className='me'
 log.append(n);log.scrollTop=log.scrollHeight;return n
}
async function request(url,opts={}){
 const c=new AbortController(),t=setTimeout(()=>c.abort(),35000)
 try{
 const response=await fetch(url,{...opts,signal:c.signal,credentials:'omit',referrerPolicy:'no-referrer'})
 if(!response.ok)throw Error(response.status)
 return await response.json()
 }finally{clearTimeout(t)}
}
async function wiki(q){
 const math=q.toLowerCase().replace(/^(quanto (é|dá)|calcule) */, '').replaceAll(',','.').match(/^(-?\d+(?:\.\d+)?)\s*([+×x*÷/-])\s*(-?\d+(?:\.\d+)?)\??$/)
 if(math){const a=Number(math[1]),b=Number(math[3]),v={'+':a+b,'-':a-b,'*':a*b,'×':a*b,'x':a*b,'/':a/b,'÷':a/b}[math[2]]
 add('Cálculo local',Number.isFinite(v)?v.toLocaleString('pt-BR',{maximumFractionDigits:12}):'Resultado indefinido');return}

 const topic=q.replace(/^(o que (é|são)|quem (foi|é)|fale sobre|explique) (um |uma |os |as |o |a )?/i,'').replace(/[?!]+$/,'').trim()
 const params=new URLSearchParams({action:'query',format:'json',origin:'*',generator:'search',gsrsearch:topic||q,gsrlimit:'3',prop:'extracts',exintro:'1',explaintext:'1',exchars:'700',exlimit:'3'})
 const data=await request('https://pt.wikipedia.org/w/api.php?'+params)
 const pages=Object.values(data.query?.pages||{}).filter(x=>x.extract).sort((a,b)=>a.index-b.index)
 if(!pages.length)add('Pesquisa','Não encontrei um resumo. Tente uma palavra-chave ou ative a IA.')
 for(const page of pages){
 const n=add('Wikipédia • '+page.title,page.extract)
 const link=document.createElement('small');link.textContent='https://pt.wikipedia.org/?curid='+page.pageid
 const more=document.createElement('button');more.textContent='Ler mais'
 more.onclick=async()=>{
 more.disabled=true;try{
 const json=await request('https://pt.wikipedia.org/w/api.php?origin=*&format=json&action=query&prop=extracts&explaintext=1&exchars=5000&pageids='+page.pageid)
 const content=json.query.pages[page.pageid].extract
 if(content)n.childNodes[1].textContent=content
 more.remove()
 }catch{more.disabled=false;more.textContent='Tentar de novo'}
 }
 n.append(link,more)
 }
}
async function ai(q){
 const headers={'x-goog-api-key':key,'Content-Type':'application/json'},url='https://generativelanguage.googleapis.com/v1beta/'
 if(!model){
 const list=await request(url+'models',{headers})
 const capable=list.models.filter(m=>m.supportedGenerationMethods.includes('generateContent')&&/^models\/gemini-[\d.]+-flash(-lite)?$/.test(m.name))
 model=capable.find(x=>!x.name.endsWith('lite'))?.name||capable[0]?.name
 if(!model)throw Error('model')
 }
 const turn={role:'user',parts:[{text:q}]}
 const res=await request(url+model+':generateContent',{method:'POST',headers,body:JSON.stringify({contents:[...historyList.slice(-8),turn],systemInstruction:{parts:[{text:'Responda em português brasileiro, com clareza e sem inventar fatos. Informe as incertezas.'}]}})})
 const answer=res.candidates?.[0]?.content?.parts?.filter(x=>!x.thought).map(x=>x.text).join('\n')
 if(!answer)throw Error('empty')
 historyList.push(turn,{role:'model',parts:[{text:answer}]});add('Ask Me • Gemini',answer)
}
el('form').onsubmit=async e=>{
 e.preventDefault();const q=input.value.trim();if(!q||send.disabled)return
 if(el('h1'))log.textContent=''
 input.value='';send.disabled=true;add('Você',q,true)
 const wait=add('Ask Me',key?'Pensando…':'Pesquisando…')
 try{await (key?ai(q):wiki(q))}
 catch(err){add('Não consegui responder',err.message==='429'?'Limite atingido. Tente mais tarde.':key?'Verifique a chave, os modelos disponíveis e a conexão.':'Confira a internet e tente novamente.')}
 finally{wait.remove();send.disabled=false;log.scrollTop=log.scrollHeight}
}
for(const b of log.querySelectorAll('button'))b.onclick=()=>{input.value=b.textContent;send.click()}
