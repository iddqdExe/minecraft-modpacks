import { playWorld, stopWorld } from './sound.js'

const $ = id => document.getElementById(id)
const node = (tag, cls, text) => {
  const el = document.createElement(tag)
  if (cls) el.className = cls
  if (text) el.textContent = text
  return el
}
const icon = name => {
  const svg = document.createElementNS('http://www.w3.org/2000/svg', 'svg')
  const use = document.createElementNS(svg.namespaceURI, 'use')
  use.setAttribute('href', '#i-' + name)
  svg.classList.add('ico')
  svg.setAttribute('aria-hidden', 'true')
  svg.append(use)
  return svg
}
const sprite = name => {
  const img = new Image()
  img.alt = ''
  img.src = 'assets/' + name + '.svg'
  return img
}
const route = [
  ['Первобытная','Кремень','flint','Primity',
    'Голыми руками дерево здесь не срубить. Пока один собирает палки и волокно из травы, второй ищет кремень у воды. Отколите лезвие о камень и свяжите первый топор.',
    'Смастерите кремнёвые топор и кирку, соберите верстак.'],
  ['Глина и огонь','Огонь','camp','Smithing Progression · Ignity',
    'Найдите глину на берегу и поставьте кильн над костром. Запаситесь топливом для обжига. Держите огниво под рукой — даже обычную печь здесь нужно разжигать.',
    'Обожгите 25 предметов в кильне и изготовьте печь.'],
  ['Медь','Медь','copper','Smithing Progression',
    'Вернитесь в пещеры за первым металлом. Решите, кому достанется первый комплект брони, а кто останется у печи плавить медь для следующей вылазки.',
    'Сделайте медную кирку и полный комплект медной брони.'],
  ['Чугун','Чугун','iron','Primity',
    'Медная кирка открывает доступ к железной руде. Вместо железного слитка из печи выходит чугун. Пока вы собираете первую домну, оставьте у реки место под водяное колесо.',
    'Соберите доменную печь.'],
  ['Механика','Механика','gear','Create',
    'Поставьте водяное колесо прямо в русле реки и передайте вращение в мастерскую. Шестерни приводят в движение жернова, а ручной труд уступает место первым конвейерам.',
    'Получите 16 железных слитков, 8 андезитовых корпусов и жернова.'],
  ['Латунь и Незер','Латунь','gate','Create',
    'Вам нужен жар, которого нет в обычной печи. Отправляйтесь за всполохом в крепость Незера. Дома его горелка поможет наладить выпуск латуни и точных деталей.',
    'Соберите 4 точных механизма и 8 латунных корпусов.'],
  ['Энергия','Энергия','bolt','Oritech · Powah',
    'Протяните первые кабели. Пока один налаживает подачу энергии, второй собирает моторы и корпуса. Для зачёта держите каждую четвёрку деталей у одного игрока.',
    'Соберите 4 мотора Oritech, 4 ядра машин 3-го уровня и 4 диэлектрических корпуса Powah.'],
  ['Индустрия','Индустрия','reactor','Mekanism · Oritech · Powah',
    'Превратите один блок железной руды в пять слитков. Запустите реактор Powah, Oritech или реактор деления Mekanism. Мир запомнит первый запуск, и вам откроется компас с выбором цели.',
    'Завершите линию ×5 и запустите любой из трёх реакторов.'],
  ['Эфир и дракон','Дракон','eye','Aether II · True Ending',
    'Активируйте рамку из светокамня ядром телепортации. На островах Эфира смените броню на местную и изготовьте на алтаре пластину гравитита, чтобы разбудить Слайдера.',
    'Одержите 4 обязательные победы, выберите ещё 8 испытаний и сразите дракона Края.'],
  ['За гранью Края','Эндгейм','gem','Stellarity · Enderite Mod',
    'После победы над драконом весь мир получает доступ к обработке эндерита. Ищите шаблон улучшения в городах Края. Оставьте MekaSuit для полётов, а для боя улучшите незеритовую броню.',
    'Соедините 4 куска эндеритового лома и 4 алмаза в первый слиток.']
]

let notice
function toast(message) {
  clearTimeout(notice)
  $('toast').textContent = message
  $('toast').classList.add('show')
  notice = setTimeout(() => $('toast').classList.remove('show'), 3200)
}

// Fixed navigation and compact menu.
const links = [...$('nav').querySelectorAll('a')]
const setMenu = open => {
  $('mast').classList.toggle('open', open)
  $('menu').setAttribute('aria-expanded', open)
  $('menu').replaceChildren(icon(open ? 'close' : 'menu'))
}
$('menu').onclick = () => setMenu(!$('mast').classList.contains('open'))
document.addEventListener('keydown', e => {
  if (e.key === 'Escape' && $('mast').classList.contains('open')) {
    setMenu(false)
    $('menu').focus()
  }
})
document.addEventListener('click', e => {
  if (!e.composedPath().includes($('menu')) && $('mast').classList.contains('open')) setMenu(false)
})
let currentLink
function markSection() {
  $('mast').classList.toggle('solid', scrollY > 26)
  const bottom = scrollY + innerHeight >= document.documentElement.scrollHeight - 3
  const link = bottom ? links.at(-1) : links.findLast(a =>
    $(a.hash.slice(1)).getBoundingClientRect().top <= Math.max(92, innerHeight * .27)) || links[0]
  if (link !== currentLink) {
    currentLink?.removeAttribute('aria-current')
    link.setAttribute('aria-current', 'location')
    currentLink = link
  }
}
let world=0, sounding=false
async function sound(enable) {
  sounding = enable
  $('sound').setAttribute('aria-pressed', enable)
  $('sound').title = (enable ? 'Выключить' : 'Включить') + ' звуки мира'
  if (!enable) return stopWorld()
  try {
    await playWorld(world)
  } catch {
    sound(false)
    toast('Браузер не смог включить звук')
  }
}
$('sound').onclick = () => sound(!sounding)
document.addEventListener('visibilitychange', () => {
  if (document.hidden && sounding) sound(false)
})
// Quest journal. Checkmarks are independent of the shared game world.
const drawer = $('drawer')
const panel = $('panel')
function openPanel(heading) {
  disconnectMap()
  drawer.classList.remove('wide')
  $('modal-name').textContent = heading
  panel.replaceChildren()
  if (!drawer.open) drawer.showModal()
  $('close').focus({preventScroll:true})
  panel.scrollTop = 0
}
$('close').onclick = () => drawer.close()
drawer.addEventListener('click', e => {
  if (e.target !== drawer) return
  const r = drawer.getBoundingClientRect()
  if (e.clientX < r.left || e.clientX > r.right || e.clientY < r.top || e.clientY > r.bottom) drawer.close()
})
$('credits').onclick = () => {
  openPanel('Об авторах')
  panel.append(
    node('h3', '', 'The Long Road'),
    node('p', '', 'Авторская сборка iddqdExe для совместного прохождения. В разработке участвовали Claude и Codex. Спасибо всем авторам модов, без которых это путешествие было бы невозможно.'),
    node('h3', '', 'Книга квестов'),
    node('p', '', 'В основе глав 0–6 лежат задания WurfilaXDD для Gradual Tech Survival. Они перенесены с разрешения автора и адаптированы для The Long Road. Здесь вы читаете тексты из RC08.'),
    node('h3', '', 'Миры и звуки'),
    node('p', '', 'Мы собрали пейзажи из блоков в Blender, а десять островов оживают прямо в браузере с помощью Three.js. Это авторские сцены по мотивам сборки. В игре ландшафт зависит от зерна мира. Звуки синтезирует браузер.'),
    node('p', '', 'Шрифты Golos Text, Russo One и Press Start 2P распространяются по лицензии SIL Open Font License.')
  )
}

let book
let completed = new Set()
const storageKey = 'tlr:rc08:quests'
let canSave = true
try {
  completed = new Set(JSON.parse(localStorage.getItem(storageKey) || '[]'))
} catch { canSave = false }
const keyOf = (era, id) => era + '/' + id
const score = i => book[i].filter(q => completed.has(keyOf(i,q[0]))).length
const chapterTitle = i => 'Эпоха ' + i + ' · ' + route[i][0]
function entry(title, description) {
  const item = node('details')
  const head = node('summary','',title)
  head.append(icon('chevron'))
  item.append(head, node('p','',description))
  return item
}

// Columns show parallel quests. Edges come from the RC08 "requires" field.
let mapObserver
function disconnectMap(){
  mapObserver?.disconnect()
  mapObserver=null
}
drawer.addEventListener('close',disconnectMap)
function journal(i, questId, view=questId?'list':'tree') {
  openPanel(chapterTitle(i))
  drawer.classList.add('wide')
  const progress=node('p','progress')
  const note=node('p','note')
  const list=node('div','log-list')
  const graph=node('div','quest-tree')
  const tools=node('div','book-tabs')
  const mapBtn=node('button','', 'Схема')
  const listBtn=node('button','', 'Список')
  const tally=node('span')
  tools.append(mapBtn,listBtn,tally)
  panel.append(tools,progress,note,graph,list)
  const buttons=new Map()
  const quests=book[i]
  let active=questId
  function switchView(mode){
    view=mode
    list.hidden=mode!=='list'
    graph.hidden=mode!=='tree'
    mapBtn.setAttribute('aria-pressed',mode==='tree')
    listBtn.setAttribute('aria-pressed',mode==='list')
    note.textContent=mode==='tree'?'Линии показывают, как открываются задания в книге. Выберите задание для подсказки.':canSave?'Отметки сохраняются в этом браузере. В игре принимайте задания отдельно.':'Браузер разрешает сохранить отметки только до перезагрузки страницы.'
    panel.scrollTop=0
    buttons.forEach((b,id)=>b.classList.toggle('picked',id===active))
    if(mode==='tree'){
      if(active && buttons.has(active)){
        const button=buttons.get(active)
        button.focus({preventScroll:true})
        panel.scrollTop+=button.getBoundingClientRect().top-panel.getBoundingClientRect().top-panel.clientHeight*.46
      }
      drawLines()
    }
  }
  function focus(id){
    active=id
    switchView('list')
    const row=list.children[quests.findIndex(q=>q[0]===id)]
    if(!row)return
    for(const entry of list.children)entry.open=entry===row
    const heading=row.querySelector('summary')
    heading.focus({preventScroll:true})
    panel.scrollTop+=row.getBoundingClientRect().top-panel.getBoundingClientRect().top-tools.offsetHeight-12
  }
  mapBtn.onclick=()=>switchView('tree')
  listBtn.onclick=()=>switchView('list')
  function refresh(){
    updateMarks()
    const total=book.reduce((sum,_,j)=>sum+score(j),0)
    progress.textContent='Пройдено в эпохе '+score(i)+' из '+quests.length
    tally.textContent='Всего '+total+' / '+book.flat().length
  }
  refresh()
  const depth=new Map()
  const local=(parents)=>parents.filter(key=>key.startsWith(i+'/')).map(key=>key.split('/')[1])
  const independent=[],levels=[]
  const svg=document.createElementNS('http://www.w3.org/2000/svg','svg')
  svg.setAttribute('aria-hidden','true')
  graph.append(svg)
  function drawLines(){
    if(graph.hidden)return
    svg.replaceChildren()
    const origin=graph.getBoundingClientRect()
    for(const [id,,,parents] of quests){
      for(const parent of local(parents)){
        const a=buttons.get(parent).getBoundingClientRect()
        const b=buttons.get(id).getBoundingClientRect()
        const edge=document.createElementNS(svg.namespaceURI,'path')
        const start=a.left-origin.left+a.width/2
        const end=b.left-origin.left+b.width/2
        const y=a.bottom-origin.top
        const y2=b.top-origin.top
        const track=(y+y2)/2
        const d=depth.get(id)-depth.get(parent)>1||y2-y>66
          ? 'M'+start+' '+y+'v13 H5 V'+(y2-13)+' H'+end+' V'+y2
          : 'M'+start+' '+y+' V'+track+' H'+end+' V'+y2
        edge.setAttribute('d',d)
        if(completed.has(keyOf(i,parent)))edge.classList.add('clear')
        edge.dataset.from=parent
        edge.dataset.to=id
        svg.append(edge)
      }
    }
  }
  function level(id){
    if(depth.has(id))return depth.get(id)
    const parents=local(quests.find(q=>q[0]===id)[3])
    const d=parents.length?1+Math.max(...parents.map(level)):0
    depth.set(id,d)
    return d
  }
  if(i){
    const from=node('button','origin','↑  Из эпохи '+(i-1)+' · '+route[i-1][0])
    from.onclick=()=>{goToEra(i-1);journal(i-1,'gate')}
    graph.append(from)
  }
  quests.forEach(([id,title,description,parents],j)=>{
    const item=entry(title,description)
    const key=keyOf(i,id)
    const checkbox=node('input')
    checkbox.type='checkbox'
    checkbox.checked=completed.has(key)
    const button=node('button','map-quest')
    buttons.set(id,button)
    button.append(node('b','',String(j+1).padStart(2,'0')),node('span','',id==='gate'?'Врата эпохи '+(i+1):title))
    if(id==='gate')button.classList.add('exit')
    button.onclick=()=>focus(id)
    function trace(on){
      for(const path of svg.children){
        const connected=path.dataset.from===id||path.dataset.to===id
        path.classList.toggle('traced',on&&connected)
      }
    }
    button.onfocus=button.onpointerenter=()=>trace(true)
    button.onblur=button.onpointerleave=()=>trace(false)
    if(!local(parents).length&&!quests.some(q=>q[3].includes(key))&&quests.length>4)independent.push(button)
    else (levels[level(id)]??=[]).push(button)
    function mark(){
      item.classList.toggle('done',checkbox.checked)
      button.classList.toggle('done',checkbox.checked)
      button.firstChild.textContent=checkbox.checked?'✓':String(j+1).padStart(2,'0')
    }
    mark()
    checkbox.onchange=()=>{
      if(checkbox.checked)completed.add(key)
      else completed.delete(key)
      mark()
      try{localStorage.setItem(storageKey,JSON.stringify([...completed]))}
      catch{canSave=false}
      refresh()
    }
    const label=node('label')
    label.append(checkbox,'Пройдено')
    if(parents.length){
      const prereqs=node('div','requires','В книге открывают')
      for(const entry of parents){
        const [chapter,required]=entry.split('/')
        const text=book[chapter].find(q=>q[0]===required)[1]
        const button=node('button','',+chapter===i?text:'Врата эпохи '+i)
        button.onclick=()=>{
          if(+chapter===i)focus(required)
          else {goToEra(+chapter);journal(+chapter,required)}
        }
        prereqs.append(button)
      }
      item.insertBefore(prereqs,item.lastChild)
    }
    item.append(label)
    list.append(item)
  })
  for(const tier of levels){
    const row=node('div','branch')
    row.append(...tier)
    graph.append(row)
  }
  if(independent.length){
    graph.append(node('h3','','Параллельные задания'))
    const row=node('div','branch side')
    row.append(...independent)
    graph.append(row)
  }
  const pager=node('div','chapter-nav')
  for(const diff of [-1,1]){
    const btn=node('button','plain',diff===-1?'← Назад':'Дальше →')
    btn.disabled=!route[i+diff]
    btn.onclick=()=>{goToEra(i+diff);journal(i+diff,null,view)}
    pager.append(btn)
  }
  panel.append(pager)
  mapObserver=new ResizeObserver(drawLines)
  mapObserver.observe(graph)
  if(questId)focus(questId)
  else switchView(view)
}// The story has its own cursor. Only checkboxes can update the player's journal.
const milestones = [
  [['flint','Кремень'],['flint_axe','Первый топор'],['crafting_table','Верстак']],
  [['campfire','Костёр'],['kiln','Кильн'],['stone_furnace','Печь']],
  [['copper_ingots','Слитки'],['copper_pickaxe','Кирка'],['copper_armor','Броня']],
  [['cast_iron','Чугун'],['first_iron','Слиток железа'],['gate','Доменная печь']],
  [['water_power','Водяное колесо'],['press','Пресс'],['fan_mill','Жернова']],
  [['blaze_burner','Горелка'],['brass','Латунь'],['precision_mech','Механизмы']],
  [['motor','Моторы'],['cores','Ядра машин'],['dielectric','Корпуса']],
  [['five','Линия ×5'],['reactor','Реактор'],['core','Ядро портала']],
  [['gravitite','Гравитит'],['eyes','12 Ок'],['dragon','Дракон']],
  [['ore','Руда'],['scrap','Лом'],['ingot','Эндерит']]
]
const chapters = [
  'Первый топор','Глина и огонь','Медный век','Чугун',
  'Сила воды','Латунь и пар','Электричество','Эпоха реакторов','Эфир и дракон','За гранью Края'
]
const travel = [
  null,
  ['nether','За первой искрой','Незер','В мастерской крутятся шестерни, но для латуни им нужен жар. Через огненный мост вы пойдёте за всполохом. Назад принесёте сердце будущей фабрики.'],
  ['sky','По ту сторону облаков','Эфир','Реактор заработал. Вставьте ядро телепортации в рамку из светокамня. За водопадами вас ждут руины Слайдера. Привычную броню там лучше сменить на местную.'],
  ['end','Когда замолкнет дракон','Край','За центральным островом горят огни далёких городов. Вам нужен кузнечный шаблон из их сокровищниц. Взгляните под ноги — в камне прячется руда для последнего комплекта.']
]
const colorsByEra = ['#ffc35a','#ff965c','#ffab79','#bed9f1','#76ded7','#ff9852','#77deff','#9cea70','#ffe096','#deacff']
const frames = [0,1,2,3,4,-1,5,6,7,-2,8,-3,9]
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
let era = 0, island, lastCrossing = 0
const heroView=document.querySelector('.hero-view')
const timeline = $('timeline')
const stage = $('stage')
const crossing = $('crossing')
const tabs = route.map(([,label,img],i) => {
  const button = node('button','epoch')
  button.id = 'epoch-' + i
  button.setAttribute('role','tab')
  button.setAttribute('aria-controls','era')
  button.setAttribute('aria-label','Эпоха '+i+' · '+chapters[i])
  button.append(sprite(img), node('span','node'), node('small','','0'+i), node('span','ep-name',label))
  button.onclick = () => goToEra(i)
  timeline.append(button)
  return button
})
function updateMarks(){
  if(!book) return
  const getScore = i => score(i)+' / '+book[i].length
  document.querySelectorAll('.waypoint').forEach(button=>{
    const checked=completed.has(keyOf(era,button.dataset.quest))
    button.classList.toggle('checked',checked)
    button.querySelector('b').textContent=checked?'✓':button.dataset.step
    button.setAttribute('aria-label',button.querySelector('span').textContent+(checked?', пройдено':'')+'. Открыть задание')
  })
  tabs.forEach((tab,i)=>{
    tab.classList.toggle('finished',score(i)===book[i].length)
    tab.title=chapterTitle(i)+' · '+getScore(i)
  })
  $('journal').lastElementChild.textContent = 'Квесты · '+getScore(era)
  $('atlas').lastElementChild.textContent = ' · '+book.reduce((sum,_,i)=>sum+score(i),0)+' / '+book.flat().length
}
function showEra(i) {
  era = i
  const [,,,mods,story] = route[i]
  $('era').setAttribute('aria-labelledby',tabs[i].id)
  tabs.forEach((tab,j) => {
    tab.setAttribute('aria-selected', i === j)
    tab.classList.toggle('past',j < i)
    tab.tabIndex = i === j ? 0 : -1
  })
  timeline.scrollTo({left:tabs[i].offsetLeft - (timeline.clientWidth-tabs[i].offsetWidth)/2,behavior:reduced.matches?'instant':'smooth'})
  $('model-fallback').src='assets/era-'+i+'.webp'
  island?.select(i)
  stage.style.setProperty('--tone',colorsByEra[i])
  $('phase').textContent='Эпоха '+i+'   /   '+mods
  $('era-no').textContent='0'+i
  $('era-title').textContent=chapters[i]
  $('story').textContent=story
  $('unlock').lastElementChild.textContent= i===9 ? 'Финальная цель' : 'Врата эпохи'
  $('unlock').title=route[i][4]
  $('unlock').onclick=()=>openBook(i,i===9?'ingot':'gate')
  $('goals').replaceChildren()
  milestones[i].forEach(([id,label],j)=>{
    const step=node('button','waypoint')
    step.dataset.quest=id
    step.dataset.step=j+1
    step.append(node('b','',String(j+1)),node('span','',label))
    step.onclick=()=>openBook(i,id)
    $('goals').append(step)
  })
  updateMarks()
  $('era-prev').disabled = i === 0
  $('era-next').disabled = i === route.length-1
}
function scrollInstant(top){
  window.scrollTo({top,behavior:'instant'})
  paint()
}
function goToEra(i) {
  if(!route[i])return
  const y=$('eras').getBoundingClientRect().top+scrollY+(frames.indexOf(i)+.29)*stepH()
  scrollInstant(y)
}
timeline.addEventListener('keydown', e => {
  const index = { ArrowRight:(era+1)%tabs.length, ArrowLeft:(era+tabs.length-1)%tabs.length,
    Home:0, End:tabs.length-1 }[e.key]
  if (!Number.isInteger(index)) return
  e.preventDefault()
  goToEra(index)
  tabs[index].focus({preventScroll:true})
})
async function openBook(i,id){
  if(!book)await loadQuests()
  if(!book)return
  journal(i,id)
}
$('atlas').onclick = async () => {
  if(!book)await loadQuests()
  if(!book)return
  openPanel('Карта квестов')
  const map=node('div','atlas-list')
  panel.append(node('p','note','Выберите эпоху, чтобы перейти к ней. Счётчик показывает ваши отметки в этом браузере.'),map)
  route.forEach(([,,art,,goal],i)=>{
    const row=node('button','map-row')
    const body=node('span')
    const progress=node('span','tally',score(i)+' / '+book[i].length)
    body.append(node('strong','','0'+i+'   '+chapters[i]),node('small','',goal))
    row.append(sprite(art),body,progress)
    row.classList.toggle('here',i===era)
    row.onclick=()=>{drawer.close();goToEra(i);tabs[i].focus({preventScroll:true})}
    map.append(row)
  })
}
$('journal').onclick = ()=>openBook(era)
$('era-prev').onclick=()=>goToEra(era-1)
$('era-next').onclick=()=>goToEra(era+1)
function begin(e){
  e.preventDefault()
  scrollTo({top:$('home').offsetHeight-heroView.offsetHeight,behavior:reduced.matches?'instant':'smooth'})
}
document.querySelector('.scroll-hint').onclick=begin
document.querySelector('.intro a').onclick=begin
showEra(0)
const modelObserver = new IntersectionObserver(entries=>{
  if(!entries.some(e=>e.isIntersecting))return
  modelObserver.disconnect()
  import('./islands.js').then(({mountIslands})=>{
    const canvas=$('model')
    island=mountIslands(canvas,era)
    canvas.addEventListener('webglcontextlost',()=>$('exhibit').classList.remove('alive'))
    canvas.addEventListener('webglcontextrestored',()=>$('exhibit').classList.add('alive'))
    $('exhibit').classList.add('alive')
    document.querySelector('.turn-hint').hidden=false
    requestPaint()
  }).catch(()=>{ $('exhibit').classList.remove('alive') })
},{rootMargin:'750px'})
modelObserver.observe($('eras'))

// All distances are native document scroll. Every shot is reversible.
const clamp = x => Math.max(0,Math.min(1,x))
const ramp = (from,to,x) => {
  const t=clamp((x-from)/(to-from))
  return t*t*(3-2*t)
}
const set = (el,key,val)=>el.style.setProperty('--'+key,val.toFixed(4))
const stepH=()=>($('eras').offsetHeight-stage.offsetHeight)/(frames.length-.42)
const hearts=Array.from({length:5},()=>sprite('heart'))
$('hearts').append(...hearts)
let paintID=0, momentum=0, scrollWas=0, lastSound=-1
function requestPaint() {
  if(!paintID)paintID=requestAnimationFrame(paint)
}
function paint(){
  paintID=0
  const y=scrollY
  const height=innerHeight
  const minimal=reduced.matches
  const top=$('eras').getBoundingClientRect().top
  const scan=clamp(y/($('home').offsetHeight-heroView.offsetHeight))
  const pos=Math.max(0,Math.min(frames.length-1,(-top/stepH())-.29))
  const frame=Math.round(pos)
  const n=frames[frame]
  const eyeTop=$('eyes').getBoundingClientRect().top
  const visit=clamp((height-eyeTop)/(height*.9))
  const mapOpacity=1-ramp(.2,.6,scan)
  set($('home'),'story',minimal?Number(scan>.47):ramp(.38,.93,scan))
  set($('home'),'zoom',minimal?0:ramp(.05,1,scan))
  set($('home'),'intro',minimal?Number(scan<.48):mapOpacity)
  hearts.forEach((heart,i)=>heart.style.setProperty('--beat',minimal?1:ramp(.47+i*.072,.67+i*.072,scan)))
  const out=pos-frame
  const activeEra = n < 0 ? frames[frame-1] : n
  if(activeEra!==era)showEra(activeEra)
  if($('era').inert!==(n<0))$('era').inert=n<0
  if($('home').classList.contains('onward')!==(scan>.53)){
    $('home').classList.toggle('onward',scan>.53)
    document.querySelector('.intro').inert=scan>.53
    document.querySelector('.scroll-hint').inert=scan>.53
  }
  const peek=frames.findIndex((f,i)=>f<0&&Math.abs(i-pos)<.88)
  const c=peek===-1?0:-frames[peek]
  const theater=peek===-1?0:minimal?Number(n<0):1-ramp(.39,.61,Math.abs(peek-pos))
  if(c && c!==lastCrossing){
    const [image,chapter,name,copy]=travel[c]
    $('dimension').style.backgroundImage='url("assets/'+image+'.webp")'
    crossing.querySelector('.kicker').textContent=chapter
    crossing.querySelector('h2').textContent=name
    crossing.querySelector('p').textContent=copy
    lastCrossing=c
  }
  crossing.setAttribute('aria-hidden',n>=0)
  crossing.style.visibility=theater?'visible':'hidden'
  set(crossing,'cross',theater)
  set(crossing,'track',minimal||!theater?0:pos-peek)
  const strength=minimal?0:ramp(.36,.525,Math.abs(out))
  set(stage,'offset',minimal?0:out)
  set(stage,'edge',strength)
  set(stage,'scene',theater)
  set(stage,'go',minimal?1:ramp(-.43,.04,out))
  island?.seek(minimal?0:out)
  const audioWorld=$('install').getBoundingClientRect().top<height*.5||top>0||pos<4.45?0:pos<6.45?1:pos<8.45?0:pos<10.5?2:3
  if(lastSound!==audioWorld){
    world=audioWorld;lastSound=audioWorld
    if(sounding)sound(true)
  }
  if(Math.abs(y-scrollWas)>0)momentum=Math.max(-20,Math.min(20,(y-scrollWas)*.34))
  scrollWas=y
  set($('eyes'),'enter',minimal?1:visit)
  set($('install'),'enter',minimal?1:ramp(height,height*.25,$('install').getBoundingClientRect().top))
  $('distance').style.transform='scaleX('+clamp(y/(document.documentElement.scrollHeight-height))+')'
  markSection()
}
addEventListener('scroll',requestPaint,{passive:true})
addEventListener('resize',requestPaint)
addEventListener('pageshow',requestPaint)
reduced.addEventListener('change',requestPaint)
document.fonts.ready.then(requestPaint)
paint()

// Tiny pixel sparks, drifting ash and light. Wind accelerates with the scroll.
const surface=$('dust')
const ctx=surface.getContext('2d')
let screenW=0,screenH=0,particles=[],lastTick=0,dustID=0
const skies=[['#ffac34','#ffe388','#fffcc6'],['#ff643c','#ffb438','#ffe094'],['#80e9ff','#fff8aa','#fff'],['#d385ff','#fb94ff','#a2e8ff']]
function initDust(){
  const density=Math.min(1.6,devicePixelRatio||1)
  screenW=innerWidth;screenH=innerHeight
  surface.width=screenW*density;surface.height=screenH*density
  ctx.setTransform(density,0,0,density,0,0)
  particles=Array.from({length:Math.min(180,Math.floor(screenW*.1)+26)},()=>({
    x:Math.random()*screenW,y:Math.random()*screenH,
    speed:.25+Math.random()*.94,phase:Math.random()*Math.PI*2,
    color:Math.floor(Math.random()*3),side:1.55+Math.random()**2*3.1
  }))
}
function animateDust(now){
  const dt=Math.min(.05,(now-lastTick)*.001)
  lastTick=now
  if(reduced.matches || document.hidden)return
  dustID=requestAnimationFrame(animateDust)
  const colors=skies[world]
  ctx.clearRect(0,0,screenW,screenH)
  momentum*=Math.exp(-dt*7)
  const small=screenW<680
  for(const p of particles){
    const t=now*.001*p.speed+p.phase
    p.x=(screenW+p.x+dt*(10+18*Math.sin(t*.86)))%screenW
    p.y=(screenH+p.y-p.speed*(dt*(world===2||world===0&&p.side>3.97?-24:33)+momentum*dt*60))%screenH
    const weight=(p.x/screenW>.29&&p.x/screenW<.71&&p.y<screenH*.63)?.29:1
    const a=weight*(.5+.49*Math.cos(t*2))*Math.min(1,p.y/85,(screenH-p.y)/60)
    if(a<.03)continue
    if(world===0 && p.side>3.97 && weight>.5 && scrollY<screenH*2){
      ctx.save()
      ctx.translate(p.x,p.y)
      ctx.rotate(t*.57)
      ctx.scale(Math.cos(t)*.98,1)
      ctx.globalAlpha=a*.68
      ctx.fillStyle=p.color===0?'#b9d434':'#ffb32f'
      const px=small?1.8:2.9
      ctx.fillRect(-px*2,-px,px*4,px*2)
      ctx.fillRect(-px,-px*2,px*2,px*4)
      ctx.fillRect(-px*2,-px*2,px,px)
      ctx.fillRect(px,px,px,px)
      ctx.restore()
      continue
    }
    const size=p.side*(small?.73:1)
    ctx.fillStyle=colors[p.color]
    ctx.globalAlpha=a*.11
    ctx.fillRect(p.x-size,p.y-size,size*3,size*3)
    ctx.globalAlpha=a*.85
    ctx.fillRect(p.x,p.y,size,size)
  }
}
function resetDust(){
  cancelAnimationFrame(dustID)
  initDust()
  if(!document.hidden&&!reduced.matches)dustID=requestAnimationFrame(animateDust)
}
addEventListener('resize',initDust)
document.addEventListener('visibilitychange',resetDust)
reduced.addEventListener('change',resetDust)
resetDust()
// A route is a plan. Sharing its URL never exposes the private checklist.
const encounters = ['Слайдер','Иссушитель','Древний страж','Победа в рейде']
const trials = [
  'Костёр на высоте','Фонарь в шахте','В яблочко',
  'Смеситель Create','Пластик Oritech','Громоотвод Powah',
  'Кристалл железа','Три эффекта','Зажечь маяк',
  'Отразить шар','Спасти жителя','Победить вихря'
]
const colors = [258,195,66,167,42,3,242,207,122,178,132,108,294,222,310,162]
const eye = i => {
  const img = sprite('eye')
  img.style.filter = 'hue-rotate('+colors[i]+'deg)'
  return img
}
const slots = Array.from({length:12},(_,i) => {
  const socket = node('span','socket')
  const angle = Math.PI*i/6
  socket.style.left = 50+50*Math.sin(angle)+'%'
  socket.style.top = 50-50*Math.cos(angle)+'%'
  $('ring').append(socket)
  return socket
})
const selected = new Set()
let eyes
function plan() {
  const count = selected.size
  const active = [0,1,2,3,...selected]
  slots.forEach((slot,i) => {
    const value = active[i]
    if (slot.value === value) return
    slot.value = value
    slot.className = 'socket' + (i<4?' fixed':'') + (value!=null?' filled':'')
    slot.replaceChildren(...(value!=null ? [eye(value)] : []))
  })
  $('portal').classList.toggle('ready', count === 8)
  $('locked').hidden = count === 8
  $('postcard').hidden = count !== 8
  $('eye-count').textContent = (count+4)+' / 12'
  $('eye-status').textContent = count===8 ? 'Маршрут готов' : 'Ок в маршруте'
  $('portal').setAttribute('aria-label','Выбрано Ок для портала Края — '+(count+4)+' из 12')
  $('selected').textContent = count+' / 8'
  $('reset').disabled = count === 0
  $('url').hidden = true
  Array.from($('optional').children).forEach((btn,idx)=>btn.setAttribute('aria-pressed',selected.has(idx+4)))
}
function restorePlan() {
  if (!eyes) return
  const params = new URL(location.href).searchParams
  selected.clear()
  for (const name of (params.get('eyes')||'').split(',')) {
    const i = eyes.findIndex(([id]) => id===name+'_eye')
    if (i>=4 && selected.size<8) selected.add(i)
  }
  plan()
}
function routeURL() {
  const link = new URL(location.href)
  link.search = ''
  if (selected.size) link.searchParams.set('eyes',[...selected].map(i=>eyes[i][0].slice(0,-4)).join(','))
  link.hash = 'eyes'
  return link.href
}
function changePlan() {
  plan()
  history.replaceState(null, '', routeURL())
}
function toggleChoice(i) {
  if (selected.has(i)) selected.delete(i)
  else if (selected.size === 8) return toast('Снимите отметку с одного испытания, чтобы заменить его')
  else selected.add(i)
  changePlan()
  if (selected.size === 8) celebrate()
}
function celebrate() {
  toast('Маршрут готов! Открытка ждёт вас у портала')
  if (matchMedia('(max-width:820px)').matches) $('portal').scrollIntoView({block:'center'})
}
function guide() {
  openPanel('Где получить Ока')
  panel.append(node('p','','После эпохи 7 возьмите обычный компас в основную руку, а вторую оставьте пустой. Нажмите ПКМ в приседе для смены цели. Встаньте и нажмите ПКМ ещё раз для поиска.'))
  const groups = [
    ['Обязательные победы',[0,1,2,3]],
    ['В вашем маршруте',[...selected]],
    ['Остальные испытания',eyes.map((_,i)=>i).filter(i=>i>=4 && !selected.has(i))]
  ]
  groups.forEach(([title,list]) => {
    if (!list.length) return
    panel.append(node('h3','',title))
    list.forEach(i => {
      const [,label,steps] = eyes[i]
      const item = entry(label,steps)
      item.firstChild.prepend(eye(i))
      panel.append(item)
    })
  })
}
function makeChoices() {
  eyes = book[8].filter(([id])=>id.endsWith('_eye'))
  $('must').replaceChildren()
  $('optional').replaceChildren()
  eyes.forEach(([,name,description],i) => {
    const mandatory = i<4
    const btn = node('button','choice')
    btn.title = mandatory ? name + ' · Как получить' : description.split('\n')[1]
    const label = node('span','',mandatory?encounters[i]:name.replace(' Око',''))
    if (!mandatory) label.append(node('small','',trials[i-4]))
    btn.append(eye(i),label,icon(mandatory?'lock':'check'))
    btn.onclick = () => {
      if (!mandatory) return toggleChoice(i)
      openPanel(name)
      panel.append(node('p','',description))
    }
    $(mandatory ? 'must' : 'optional').append(btn)
  })
  restorePlan()
}
$('hint').onclick = () => eyes ? guide() : loadQuests()
$('reset').onclick = () => { selected.clear(); changePlan() }
$('auto').onclick = () => {
  if (!eyes) return loadQuests()
  selected.clear()
  const choices = eyes.map((_,i)=>i).slice(4)
  while (selected.size<8) {
    selected.add(choices.splice(Math.floor(Math.random()*choices.length),1)[0])
  }
  changePlan()
  celebrate()
}
$('share').onclick = async () => {
  if (!eyes) return loadQuests()
  const url = routeURL()
  try {
    await navigator.clipboard.writeText(url)
    toast('Ссылка на ваш маршрут скопирована')
  } catch {
    $('url').value = url
    $('url').hidden = false
    $('url').select()
    toast('Скопируйте выделенную ссылку')
  }
}
addEventListener('popstate',restorePlan)
$('postcard').onclick = async () => {
  if (selected.size !== 8) return
  const url = routeURL()
  const rows = [0,1,2,3,...selected].map(i=>({
    title: i<4 ? encounters[i] : trials[i-4],
    description: eyes[i][1], hue:colors[i]
  }))
  const pending = node('p','','Собираем ваш маршрут…')
  openPanel('Открытка для двоих')
  panel.append(pending)
  try {
    const {makeCard} = await import('./postcard.js')
    const blob = await makeCard(url,rows)
    if (!pending.isConnected || !drawer.open) return
    const link = URL.createObjectURL(blob)
    const preview = node('img','print')
    preview.src = link
    preview.alt = 'Путь в Край. ' + rows.map(row=>row.title).join(', ')
    const save = node('a','btn gold save-print')
    save.href = link
    save.download = 'The-Long-Road.png'
    save.append(icon('download'),'Скачать открытку')
    panel.replaceChildren(preview,save)
    drawer.addEventListener('close',()=>URL.revokeObjectURL(link),{once:true})
  } catch {
    pending.textContent = 'Не удалось создать открытку. Попробуйте ещё раз или поделитесь ссылкой под порталом.'
  }
}
async function loadQuests() {
  try {
    const response = await fetch('assets/quests.json?v=2')
    if (!response.ok) throw new Error('Quest book not available')
    book = await response.json()
    makeChoices()
    updateMarks()
    markSection()
  } catch {
    toast('Книга квестов не загрузилась. Нажмите на квесты для повтора')
  }
}
markSection()
loadQuests()
