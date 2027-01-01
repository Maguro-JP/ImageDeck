const main=document.querySelector('main'),modal=document.querySelector('dialog')
const esc=s=>String(s).replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('"','&quot;')
const i=name=>'<i data-lucide="'+name+'"></i>'
const button=(action,label,style='')=>'<button class="'+style+'" onclick="'+action+'">'+label+'</button>'
const item=(action,icon,label)=>button(action,i(icon)+label,'wide')
const icons=()=>lucide.createIcons()
const icon=id=>app(id)?'<img class="icon" src="'+app(id).icon+'" alt="">':i('app-window')
let current,sorting=false,draft,chosen,timer
function toast(msg){
 const el=document.querySelector('output')
 el.textContent=msg;el.hidden=false;clearTimeout(timer);timer=setTimeout(()=>el.hidden=true,3500)
}
function show(title,body,close='modal.close()'){
 modal.innerHTML='<div class="row"><h2>'+esc(title)+'</h2><aside></aside>'+button(close,i('x'))+'</div>'+body
 modal.showModal();modal.scrollTop=0;icons()
}
function toggle(list){
 return '<div class="switch">'+['layout-grid','list'].map((n,j)=>'<button aria-label="'+(j?'リスト表示':'タイル表示')+'" class="'+(!!j===list?'on':'')+'" onclick="switchView('+j+')">'+i(n)+'</button>').join('')+'</div>'
}
function switchView(j){
 if(current)current.mode=j?'list':'tile';else state.list=!!j
 save();render()
}
function home(){current=null;sorting=false;modal.close();render()}
function render(){
 document.documentElement.classList.toggle('dark',state.dark)
 if(current)return detail()
 main.innerHTML='<div class="row toolbar"><h1>マイデッキ</h1><span class="count">'+state.decks.length+'</span><aside></aside>'+
 button('sorting=!sorting;render()',sorting?i('check')+'完了':i('arrow-up-down')+'並び替え',sorting?'primary':'muted')+toggle(state.list)+'</div>'+
 (state.decks.length?'<div class="grid '+(state.list?'list':'')+'">'+state.decks.map((d,k)=>{
 const apps=entries(d)
 return '<article><button class="card" onclick="openDeck('+k+')"><div class="cover"><img alt="" class="'+(d.cover.type==='icon'?'symbol':'')+'" src="'+source(d.cover)+'"><span class="title">'+esc(d.title)+'</span></div><footer>'+
 apps.slice(0,4).map(e=>icon(e.target)).join('')+(apps.length>4?' +'+(apps.length-4):apps.length?'':'アプリを追加')+'<aside></aside>'+i('chevron-right')+'</footer></button>'+
 (sorting?'<div class="row">'+(k?button('moveDeck('+k+',-1)',i('arrow-up')+'前へ'):'')+(k<state.decks.length-1?button('moveDeck('+k+',1)',i('arrow-down')+'次へ'):'')+'</div>':'<button class="more" aria-label="デッキメニュー" onclick="menu('+k+')">'+i('ellipsis')+'</button>')+'</article>'
 }).join('')+'</div>':'<div class="empty"><h2>最初のデッキを作りましょう</h2><br>'+button('edit()',i('plus')+'デッキを作成','primary')+'</div>')
 icons()
}
function moveDeck(k,n){const a=state.decks;a.splice(k+n,0,...a.splice(k,1));save();render()}
function menu(k){
 show(state.decks[k].title,item('edit('+k+')','pencil','デッキを編集')+item('pin('+k+')','smartphone','ホーム画面に追加')+button('removeDeck('+k+')',i('trash-2')+'削除','wide danger'))
}
function removeDeck(k){
 show('デッキを削除しますか？','<p>登録したアプリ本体は削除されません。</p><br>'+button('erase('+k+')','削除する','danger wide outline'))
}
function erase(k){register(state.decks[k].id,[]);state.decks.splice(k,1);save();home()}
function openDeck(k){current=state.decks[k];sorting=false;modal.close();render();scrollTo(0,0)}
function detail(){
 const k=state.decks.indexOf(current),apps=entries(current)
 main.innerHTML='<div class="row toolbar">'+button('home()',i('arrow-left'))+'<h1>'+esc(current.title)+'</h1><aside></aside>'+toggle(current.mode==='list')+button('menu('+k+')',i('ellipsis'))+'</div><div class="row">'+button('edit('+k+');picker(false)',i('plus')+'アプリを追加','primary')+button('pin('+k+')',i('smartphone')+'ホーム画面に追加','outline')+'</div><div class="apps '+current.mode+'">'+apps.map((e,j)=>button('launch('+j+')',icon(e.target)+esc(app(e.target)?.name||e.name))).join('')+'</div>'
 icons()
}
function launch(j){
 const a=app(entries(current)[j].target)
 if(!a)return toast('このアプリは見つかりません')
 if(native){if(!native.launch(a.id))toast('起動できませんでした')}
 else window.open('https://'+a.id,'_blank','noopener')
}
function pin(k){
 modal.close()
 const d=state.decks[k]
 save()
 if(native){if(!native.pin(d.id))toast('ショートカットを追加できませんでした');return}
 show('ホーム画面に追加','<p>Android 版では表紙を使った1マスのショートカットを配置できます。ブラウザでは以下のリンクをブックマークしてください。</p><br><a href="#'+d.id+'" onclick="openDeck('+k+')">'+esc(d.title)+'</a>')
}
function edit(k){
 const d=state.decks[k]
 draft=d?JSON.parse(JSON.stringify(d)):{id:Date.now().toString(),title:'',mode:'tile',cover:{type:'preset',value:preset(0)}}
 chosen=d?entries(d).map(e=>e.target):[]
 editor()
}
function editor(){
 const c=draft.cover
 show(state.decks.some(d=>d.id===draft.id)?'デッキを編集':'新規デッキ',
 '<label>デッキ名<input maxlength="32" placeholder="例：仕事、旅行" value="'+esc(draft.title)+'" oninput="draft.title=this.value"></label>表紙<div class="photos">'+
 Array.from({length:6},(_,n)=>button('choose('+n+')','<img src="'+preset(n)+'">',c.value===preset(n)?'selected':'')).join('')+'</div>'+
 '<div class="row"><img class="icon" src="'+source(c)+'">'+button('photo()',i('image')+'写真・画像')+button('picker(true)',i('app-window')+'アイコン')+'</div>'+
 item('picker(false)','circle-plus','アプリを選択（'+chosen.length+'）')+
 '<div style="max-height:24vh;overflow:auto">'+chosen.map((id,j)=>'<div class="row">'+icon(id)+esc(app(id)?.name||'未インストール')+'<aside></aside>'+(j?button('promote('+j+')',i('arrow-up')):'')+button('chosen.splice('+j+',1);editor()',i('x'))+'</div>').join('')+'</div><br>'+
 button('commit()','保存','primary wide'))
}
function promote(j){chosen.splice(j-1,0,...chosen.splice(j,1));editor()}
function choose(n){draft.cover={type:'preset',value:preset(n)};editor()}
function picker(cover){
 show(cover?'表紙アイコン':'アプリを選択','<input type=search placeholder="アプリを検索" oninput="results('+cover+',this.value)"><section style="height:48vh;overflow:auto"></section>'+button('editor()','完了','primary wide'),'editor()')
 results(cover,'')
}
function results(cover,q){
 modal.querySelector('section').innerHTML=catalog.map((a,k)=>a.name.toLowerCase().includes(q.toLowerCase())?button('pick('+k+','+cover+',this)',icon(a.id)+esc(a.name),'wide '+(!cover&&chosen.includes(a.id)?'active':'')):'').join('')||'アプリが見つかりません'
}
function pick(k,cover,el){
 const id=catalog[k].id
 if(cover){draft.cover={type:'icon',value:id};editor();return}
 if(chosen.includes(id))chosen.splice(chosen.indexOf(id),1);else chosen.push(id)
 el.classList.toggle('active')
}
function commit(){
 draft.title=draft.title.trim()
 if(!draft.title)return modal.querySelector('input').focus()
 const k=state.decks.findIndex(d=>d.id===draft.id)
 if(k<0)state.decks.push(draft);else state.decks[k]=draft
 register(draft.id,chosen);save();modal.close()
 if(current)current=draft
 render()
}
function photo(){
 if(native)return native.photo()
 const input=document.createElement('input');input.type='file';input.accept='image/*'
 input.onchange=async()=>{
 try{
 const img=await createImageBitmap(input.files[0]),canvas=document.createElement('canvas')
 const scale=Math.min(1,960/Math.max(img.width,img.height))
 canvas.width=img.width*scale;canvas.height=img.height*scale
 canvas.getContext('2d').drawImage(img,0,0,canvas.width,canvas.height)
 received(canvas.toDataURL('image/jpeg',.86))
 }catch{alert('画像を読み込めませんでした')}
 }
 input.click()
}
function received(value){draft.cover={type:'photo',value};editor()}
function settings(){
 show('設定',item('state.dark=!state.dark;save();render();settings()',state.dark?'sun':'moon',state.dark?'ライトモードに変更':'ダークモードに変更')+item('backup()','download','JSON に保存')+item('restore()','upload','JSON から復元')+'<br><small>ImageDeck 1.0 · '+(native?'データは端末内に保存されます。':'ブラウザ版では各サービスのサイトを開きます。')+'</small>')
}
function route(id){home();if(id){const k=state.decks.findIndex(d=>d.id===id);if(k>=0)openDeck(k);else toast('デッキが見つかりません')}}
function back(){if(modal.open)modal.close();else if(current||sorting)home();else native.finishScreen()}
window.onhashchange=()=>route(location.hash.slice(1))
route(native?native.initial():location.hash.slice(1))
function backup(){
 save()
 if(native)return native.documents(true)
 const link=document.createElement('a')
 link.href=URL.createObjectURL(new Blob([JSON.stringify(state)],{type:'application/json'}))
 link.download='ImageDeck.json';link.click();setTimeout(()=>URL.revokeObjectURL(link.href),1000)
}
function restore(){
 if(native)return native.documents(false)
 const file=document.createElement('input');file.type='file';file.accept='.json'
 file.onchange=async()=>importData(await file.files[0].text())
 file.click()
}
function importData(raw){
 try{
  const next=decodeBackup(raw)
  if(confirm('現在のデッキをバックアップの'+next.decks.length+'件で置き換えますか？')){
    state=next;save();home();toast('復元しました')
  }
 }catch{alert('バックアップ形式を確認してください')}
}
