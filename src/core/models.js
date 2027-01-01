const native=window.Android
const groups=[
 ['仕事','notion.so slack.com gmail.com drive.google.com trello.com zoom.us'],
 ['旅行','maps.google.com airbnb.com booking.com uber.com'],
 ['ミュージック','spotify.com music.apple.com youtube.com soundcloud.com shazam.com'],
 ['クリエイティブ','figma.com canva.com pinterest.com adobe.com behance.net'],
 ['エンタメ','netflix.com youtube.com twitch.tv disneyplus.com primevideo.com amazon.com'],
 ['ソーシャル','instagram.com x.com line.me discord.com']
]
const catalog=native?JSON.parse(native.apps()):[...new Set(groups.flatMap(g=>g[1].split(' ')))].map(id=>({
 id,name:({'maps.google.com':'Google Maps','drive.google.com':'Google Drive','music.apple.com':'Apple Music','youtube.com':'YouTube','line.me':'LINE'})[id]||id[0].toUpperCase()+id.split('.')[0].slice(1),icon:'assets/icons/'+id+'.png'
}))
const app=id=>catalog.find(a=>a.id===id)
const preset=i=>'assets/photos/'+i+'.jpg'
const fresh=()=>({dark:false,list:false,decks:[],entries:[]})
function register(deckId,ids){
 state.entries=state.entries.filter(e=>e.deckId!==deckId)
 ids.forEach((id,order)=>state.entries.push({deckId,id:deckId+'-'+id,target:id,name:app(id)?.name||id,order}))
}
const stored=native?native.load():localStorage.imageDeck
let state=stored?JSON.parse(stored):fresh()
if(!stored&&!native)groups.forEach(([title,hosts],i)=>{
 state.decks.push({id:String(i),title,mode:'tile',cover:{type:'preset',value:preset(i)}})
 register(String(i),hosts.split(' '))
})
const entries=d=>state.entries.filter(e=>e.deckId===d.id).sort((a,b)=>a.order-b.order)
const source=c=>c.type==='icon'?app(c.value)?.icon||preset(0):c.value
function save(){
 state.decks.forEach((d,i)=>d.order=i)
 const data=JSON.stringify(state)
 try{
 if(native){if(!native.save(data))throw Error()}
 else localStorage.imageDeck=data
 }catch{alert('保存できませんでした。画像の数や空き容量をご確認ください。');location.reload()}
}

// Reconstruct only known fields. Never use arbitrary backup URLs as image sources.
function decodeBackup(raw){
 const data=JSON.parse(raw),next=fresh(),ids=new Set()
 const validId=id=>typeof id==='string'&&/^\d{1,18}$/.test(id)
 const target=id=>typeof id==='string'&&/^[\w.$]+(?:\/[\w.$]+)?$/.test(id)
 next.dark=data.dark===true;next.list=data.list===true
 for(const d of data.decks){
  if(!validId(d.id)||ids.has(d.id)||typeof d.title!=='string'||!d.title.trim()||d.title.length>32)throw Error()
  ids.add(d.id)
  const {type,value}=d.cover
  if(typeof value!=='string'||!(type==='icon'&&target(value)||
    type==='preset'&&/^assets\/photos\/[0-5]\.jpg$/.test(value)||
    type==='photo'&&/^data:image\/(jpeg|png);base64,[a-zA-Z0-9+/]+=*$/.test(value)))throw Error()
  next.decks.push({id:d.id,title:d.title,cover:{type,value},mode:d.mode==='list'?'list':'tile'})
 }
 for(const e of data.entries){
  if(!ids.has(e.deckId)||!target(e.target)||typeof e.name!=='string')throw Error()
  next.entries.push({deckId:e.deckId,id:e.deckId+'-'+e.target,target:e.target,name:e.name,order:next.entries.length})
 }
 return next
}
