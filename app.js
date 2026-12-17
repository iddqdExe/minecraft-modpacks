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
  ['Первобытная','Кремень','flint','Primity · Smithing Progression',
    'Дерево поддаётся только топору. Соберите палки, свейте нить из травы и поищите кремень на берегу.',
    'Кремнёвые топор и кирка, верстак'],
  ['Обжиг','Огонь','camp','Smithing Progression · Ignity',
    'Поставьте глиняный кильн над костром. Обожгите шаблон для каменной кирки и приготовьте огниво для первой печи.',
    '25 обжигов в кильне и печь'],
  ['Медь','Медь','copper','Smithing Progression',
    'Медная кирка возьмёт железную руду. Прежде чем спускаться в шахту, выкуйте пластины для доспехов.',
    'Медная кирка и полный комплект медной брони'],
  ['Чугун','Чугун','iron','Primity',
    'В обычной печи из сырого железа выходит чугун. Переплавьте целый блок чугуна, чтобы получить один железный слиток.',
    'Плавильная печь для обработки металла'],
  ['Механика','Механика','gear','Create Fly',
    'Пустите воду на колесо и подключите жернова. Из каждой порции дроблёного железа в домне получится целый слиток.',
    '16 слитков железа, 8 андезитовых корпусов и жёрнов'],
  ['Латунь','Латунь','gate','Create Fly · Незер',
    'Поймайте сполоха в крепости Незера. На горелке можно плавить латунь, а при перегреве — спекать алмазную пыль.',
    '4 механизма точности и 8 латунных корпусов'],
  ['Энергия','Энергия','bolt','Oritech · Powah',
    'Подключите измельчитель к электросети. Из одной порции сырого железа теперь можно получить две порции пыли и выплавить два слитка.',
    '4 двигателя, 4 улучшенных ядра машины и 4 диэлектрических корпуса'],
  ['Индустрия','Индустрия','reactor','Mekanism · Oritech · Powah',
    'Получите пять слитков из блока железной руды на полностью автоматической линии. Запустите реактор Powah, Oritech или реактор деления Mekanism.',
    'Полный цикл ×5, запуск реактора и ядро телепортации'],
  ['Дракон','Дракон','eye','Aether II · End Remastered',
    'Сделайте пластину гравитита на алтаре Эфира. Теперь можно разбудить Слайдера киркой и добыть одно из двенадцати Ок.',
    '4 обязательные победы, 8 разных испытаний и победа над драконом Края'],
  ['Эндгейм','Эндерит','gem','Stellarity · Enderite Mod',
    'За победой над драконом следует ещё одна глава. Ищите шаблон в городе Края и добывайте эндерит, чтобы улучшить незеритовые доспехи.',
    'Эндеритовые нагрудник и поножи']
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
// Примеры используют только локальное состояние, отдельно от отметок в книге.
function selectButton(button) {
  for (const child of button.parentElement.children) child.setAttribute('aria-pressed',child===button)
}
for (const tab of $('examples').children) {
  tab.onclick = () => {
    selectButton(tab)
    for (const pane of document.querySelectorAll('.bench article')) pane.hidden=pane.id!==tab.getAttribute('aria-controls')
  }
}
function meter(id, art, max) {
  const ticks=Array.from({length:max},()=>sprite(art))
  $(id).append(...ticks)
  return value=>ticks.forEach((img,i)=>img.classList.toggle('filled',i<value))
}
$('lives-link').onclick=()=>document.querySelector('[aria-controls=lives]').click()
const health=meter('hearts','heart',10)
const food=meter('food','food',10)
const pool=meter('pool','heart',5)
function setLevel(){
  const level=$('level').valueAsNumber
  const units=3+Math.floor(level/5)
  $('xp').textContent=level
  $('level').style.setProperty('--level',level/35*100+'%')
  $('level').setAttribute('aria-valuetext','Уровень '+level+'. Здоровье и сытость — '+units+' из 10')
  health(units)
  food(units)
}
$('level').oninput=setLevel
setLevel()
let remaining
function setLives(count){
  remaining=count
  pool(count)
  $('remaining').textContent=count?'Общий запас · '+count+' / 5':'Пострадавший выбывает. Остальные могут играть до своей следующей смерти.'
  $('lose').disabled=!count
  $('revive').disabled=count===5
}
$('lose').onclick=()=>setLives(remaining-1)
$('revive').onclick=()=>setLives(5)
setLives(5)
function optionRow(parent, name, description, result){
  const button=node('button')
  button.setAttribute('aria-label',name)
  button.setAttribute('aria-pressed','false')
  button.onclick=()=>{
    selectButton(button)
    $(result).textContent=description
  }
  $(parent).append(button)
  return button
}
const stick=['stick','Палка','Подберите палки под деревьями или обыщите кусты. Для рукояти нужны две палки.']
for (const [art,label,tip] of [
  ['blade','Навершие','Возьмите по куску кремня в каждую руку. Зажмите Shift и нажмите ПКМ по камню или булыжнику. Выберите навершие топора.'],
  stick,
  ['thread','Нить','Сорвите траву или папоротник. Соедините три волокна в сетке крафта или возьмите обычную нить.'],
  stick
]) optionRow('grid',label,tip,'ingredient').append(sprite(art),label)
$('grid').firstChild.click()
for(const [i,[name,tip]] of [
  ['Oritech','Измельчите блок руды в две порции пыли и переплавьте их в обычной печи.'],
  ['Очистка','Подайте кислород в камеру очистки Mekanism. Три глыбы пройдут через дробитель, обогащение и плавку.'],
  ['Инъекция','Начните с хлороводорода в инъекционной камере Mekanism. Отправьте четыре осколка на очистку кислородом.'],
  ['Линия ×5','Для зачёта возьмите блок с «Шёлковым касанием». Растворите руду, промойте взвесь и вырастите пять кристаллов. Вплоть до плавки передавайте всё между машинами автоматически.']
].entries()){
  const count=i+2
  const row=optionRow('outputs', name+' ×'+count,tip,'process')
  const bar=node('span')
  for(let n=0;n<count;n++)bar.append(sprite('iron'))
  row.append(node('span','',name),bar,node('b','','×'+count))
}
$('outputs').lastChild.click()
$('copy-arg').onclick=async()=>{
  const code=$('copy-arg').firstChild
  try{
    await navigator.clipboard.writeText(code.textContent)
    toast('Аргумент Java скопирован')
  }catch{
    getSelection().selectAllChildren(code)
    toast('Скопируйте выделенный аргумент')
  }
}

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
    node('p', '', 'В основе глав 0–6 лежат задания WurfilaXDD для Gradual Tech Survival. Они перенесены с разрешения автора и адаптированы для The Long Road. Подсказки и цели взяты из книги Core RPG версии RC11.'),
    node('h3', '', 'Миры и звуки'),
    node('p', '', 'Мы собрали пейзажи из блоков в Blender, а десять островов оживают прямо в браузере с помощью Three.js. Это авторские сцены по мотивам сборки. В игре ландшафт зависит от зерна мира. Звуки синтезирует браузер.'),
    node('p', '', 'Шрифты Golos Text, Russo One и Press Start 2P распространяются по лицензии SIL Open Font License.')
  )
}

const normalize = value=>value.toLowerCase().replaceAll('ё','е').trim()
function searchField(label){
  const field=node('input','search')
  field.type='search'
  field.placeholder=label
  field.setAttribute('aria-label',label)
  return field
}
const groups=['camp','gear','gate','book','eye','bolt','iron']
const highlights=[
  'Primity меняет добычу дерева, Ignity отвечает за розжиг. В книге Core RPG собраны задания, а SBS Core связывает их с правилами мира.',
  'С Create Fly вы строите механизмы на валах и шестернях, с Powah — электросети. Oritech и Mekanism увеличивают выход металла.',
  'Terralith и Tectonic меняют ландшафт. Aether II добавляет острова Эфира, Stellarity меняет Край, а True Ending усложняет бой с драконом.',
  'Смотрите рецепты в JEI, изучайте блоки с Jade и приглашайте друзей через Essential.',
  'Aetherium запускает шейдеры на Vulkan. Скачайте Ethereal 1.0.2 отдельно и оставьте ZIP в shaderpacks/.',
  'Lithium и FerriteCore оптимизируют логику игры и память. Для анализа производительности в сборке есть spark.',
  'Здесь собраны библиотеки, средства настройки рецептов и исправления совместимости.'
]
let mods
for (const opener of document.querySelectorAll('[data-catalog]')) opener.onclick=async()=>{
  try{ mods ??= await readData('mods') }
  catch{ return toast('Список модов не загрузился. Попробуйте ещё раз.') }
  openPanel('Состав сборки · RC11')
  drawer.classList.add('wide')
  const input=searchField('Название мода или файла')
  const filter=node('select','search')
  filter.setAttribute('aria-label','Раздел каталога')
  const sections=[...new Set(mods.map(row=>row[3]))]
  filter.add(new Option('Все разделы',''))
  for(const name of sections)filter.add(new Option(name,name))
  const tools=node('div','catalog-tools')
  tools.append(input,filter)
  const info=node('p','note','В папке mods/ будет 71 файл, включая библиотеки. Лаунчер скачает 66, ещё 3 уже в архиве. Два файла добавьте вручную.')
  const list=node('div','catalog')
  const total=node('div','result-count')
  total.setAttribute('role','status')
  const extras=entry('Что ещё входит в сборку?', 'Датапаки SBS Core и Shared Lives задают рецепты, правила эпох и общие жизни. Enchant Disabler меняет добычу Dungeons and Taverns.\n\nFresh Animations обновляет анимации существ. Шейдер Ethereal 1.0.2 скачайте отдельно в shaderpacks/. Исходный Aether II оставьте в aether-source/.')
  panel.append(tools,info,extras,total,list)
  function render(){
    list.replaceChildren()
    const matches=mods.filter(row=>(!filter.value||row[3]===filter.value)&&normalize(row.join(' ')).includes(normalize(input.value)))
    total.textContent=matches.length?'Найдено файлов · '+matches.length:'Ничего не найдено. Измените запрос или раздел.'
    sections.forEach((group,i)=>{
      const rows=matches.filter(m=>m[3]===group)
      if(!rows.length)return
      const title=node('h3','',group+' · '+rows.length)
      title.prepend(sprite(groups[i]))
      list.append(title,node('p','note',highlights[i]))
      for(const [name,file,source] of rows){
        const row=node('div','mod-row')
        const main=node('div')
        main.append(node('strong','',name),node('code','',file))
        row.append(main,node('small',source==='Вручную'?'manual':'',source))
        list.append(row)
      }
    })
  }
  input.oninput=filter.onchange=()=>{ render();panel.scrollTop=0 }
  render()
}
let book
let completed = new Set()
const storageKey = 'tlr:rc11:quests'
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

// Связи из dependencies книги Core RPG.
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
    note.textContent=mode==='tree'?'Выберите узел, чтобы увидеть цели. Пунктирная рамка отмечает дополнительные задания.':canSave?'Отметки сохраняются в этом браузере. В игре принимайте задания отдельно.':'Браузер разрешает сохранить отметки только до перезагрузки страницы.'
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
  quests.forEach(([id,title,description,parents,optional,tasks,xp],j)=>{
    const item=node('details')
    const summary=node('summary','',title)
    summary.append(node('small','',optional?'Доп.':'Основное'),icon('chevron'))
    const targets=node('div','targets')
    for(const task of tasks)targets.append(node('span','',task))
    if(xp)targets.append(node('b','','+'+xp+' XP'))
    const hint=entry('Подсказка из книги',description)
    hint.className='hint'
    item.append(summary,targets,hint)
    const key=keyOf(i,id)
    const checkbox=node('input')
    checkbox.type='checkbox'
    checkbox.checked=completed.has(key)
    const button=node('button','map-quest')
    buttons.set(id,button)
    button.append(node('b','',String(j+1).padStart(2,'0')),node('span','',id==='gate'?'Врата эпохи '+(i+1):title))
    if(id==='gate'||id==='finish')button.classList.add('exit')
    if(optional){
      button.classList.add('side-quest')
      button.title='Дополнительное задание'
    }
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
      const prereqs=node('div','requires','Сначала пройдите')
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
      item.insertBefore(prereqs,targets)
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
  [['flint','Кремень'],['axe','Топор'],['table','Верстак']],
  [['fire','Огонь'],['kiln','Кильн'],['furnace','Печь']],
  [['ingots','Слитки'],['pick','Кирка'],['armor','Броня']],
  [['cast','Чугун'],['first','Железо'],['gate','Домна']],
  [['water','Колесо'],['mill','Жернова'],['press','Пресс']],
  [['burner','Горелка'],['brass','Латунь'],['diamond','Алмаз']],
  [['drive','Двигатели'],['power','Сеть'],['double','Сталь']],
  [['five','Линия ×5'],['reactor','Реактор'],['core','Ядро']],
  [['gravitite','Гравитит'],['eyes','12 Ок'],['dragon','Дракон']],
  [['template','Шаблон'],['ingot','Эндерит'],['finish','Доспехи']]
]
const chapters = [
  'Первый топор','Глина и огонь','Медный век','Чугун',
  'Сила воды','Жар Незера','Электричество','Эпоха реакторов','Эфир и дракон','За гранью Края'
]
const travel = [
  null,
  ['nether','Крепость Незера','Незер','Войти сюда можно в любой эпохе. Возьмите пустую горелку Create, чтобы увезти сполоха в мастерскую.'],
  ['sky','Острова над облаками','Эфир','Когда линия ×5 и реактор отработают хотя бы раз, примените ядро телепортации к рамке из светокамня.'],
  ['end','После дракона','Край','На внешних островах ищите трещины в эндерняке. Четыре куска эндеритового лома и четыре алмаза дадут один слиток.']
]
const colorsByEra = ['#ffc35a','#ff965c','#ffab79','#bed9f1','#76ded7','#ff9852','#77deff','#9cea70','#ffe096','#deacff']
const frames = [0,1,2,3,4,-1,5,6,7,-2,8,-3,9]
const reduced = matchMedia('(prefers-reduced-motion: reduce)')
let era = 0, island, lastCrossing = 0
const timeline = $('timeline')
const stage = $('stage')
const crossing = $('crossing')
const tabs = route.map(([,label,img],i) => {
  const button = node('button','epoch')
  button.id = 'epoch-' + i
  button.setAttribute('role','tab')
  button.setAttribute('aria-controls','era')
  button.setAttribute('aria-description','Эпоха '+i+' · '+chapters[i])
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
    button.setAttribute('aria-description',(checked?'Пройдено. ':'')+'Открыть задание')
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
  $('unlock').title=route[i][5]
  $('unlock').setAttribute('aria-label',$('unlock').lastElementChild.textContent+' · '+route[i][5])
  $('unlock').onclick=()=>openBook(i,i===9?'finish':'gate')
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
$('all-quests').onclick = $('atlas').onclick = async () => {
  if(!book)await loadQuests()
  if(!book)return
  openPanel('Карта квестов')
  const map=node('div','atlas-list')
  panel.append(node('p','note','106 основных и 56 дополнительных заданий. Отметки хранятся только в этом браузере.'),map)
  const search=searchField('Задание или предмет')
  const results=node('div','atlas-list')
  results.hidden=true
  map.before(search,results)
  search.oninput=()=>{
    const query=normalize(search.value)
    results.replaceChildren()
    map.hidden=!!query
    results.hidden=!query
    if(!query)return
    book.forEach((chapter,i)=>chapter.forEach(([id,title,,,optional,tasks,xp])=>{
      if(!normalize([title,...tasks].join(' ')).includes(query))return
      const row=node('button','map-row')
      const body=node('span')
      body.append(node('strong','','0'+i+' · '+title),node('small','',tasks.join(' · ')))
      row.append(sprite(route[i][2]),body,node('small','tally',optional?'Доп.':xp+' XP'))
      row.onclick=()=>{goToEra(i);journal(i,id)}
      results.append(row)
    }))
    if(!results.childElementCount)results.append(node('p','','Совпадений нет. Попробуйте другое название.'))
  }
  route.forEach(([,,art,,,goal],i)=>{
    const row=node('button','map-row')
    const body=node('span')
    const progress=node('span','tally',score(i)+' / '+book[i].length)
    const mainCount=book[i].filter(q=>!q[4]).length
    const scale=node('span','chapter-scale')
    scale.setAttribute('aria-hidden','true')
    book[i].forEach(q=>{
      const mark=node('i',q[4]?'optional':'')
      mark.classList.toggle('done',completed.has(keyOf(i,q[0])))
      scale.append(mark)
    })
    body.append(node('strong','','0'+i+'   '+chapters[i]),node('small','',goal),scale,
      node('small','','Основные · '+mainCount+'     Дополнительные · '+(book[i].length-mainCount)))
    row.append(sprite(art),body,progress)
    row.classList.toggle('here',i===era)
    row.onclick=()=>{drawer.close();goToEra(i);tabs[i].focus({preventScroll:true})}
    map.append(row)
  })
}
$('journal').onclick = ()=>openBook(era)
$('era-prev').onclick=()=>goToEra(era-1)
$('era-next').onclick=()=>goToEra(era+1)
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
  const scan=clamp(y/$('home').offsetHeight)
  const pos=Math.max(0,Math.min(frames.length-1,(-top/stepH())-.29))
  const frame=Math.round(pos)
  const n=frames[frame]
  const eyeTop=$('eyes').getBoundingClientRect().top
  const visit=clamp((height-eyeTop)/(height*.9))
  set($('home'),'zoom',minimal?0:ramp(0,1,scan))
  const out=pos-frame
  const activeEra = n < 0 ? frames[frame-1] : n
  if(activeEra!==era)showEra(activeEra)
  if($('era').inert!==(n<0))$('era').inert=n<0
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
// Краткие условия побед. Полные инструкции остаются в главе 8.
const victories = [
  'Изготовьте пластину гравитита на алтаре Эфира. В Руинах стражей ударьте Слайдера исправной киркой. Уклоняйтесь от рывков и бейте после остановки.',
  'Соберите три черепа скелетов-иссушителей в крепости Незера. Призовите Иссушителя подальше от базы. Последний удар должен нанести игрок.',
  'Найдите Древнего стража в подводном монументе. Последний удар должен нанести игрок. Если мир уже засчитал победу, повторять её не нужно.',
  'Выпейте зловещую бутылочку и войдите в деревню. Победите хотя бы одного рейдера и останьтесь в живых до победы в рейде.'
]
const trials = [
  'Костёр на высоте','Фонарь в шахте','В яблочко',
  'Смеситель Create','Пластик Oritech','Зарядоотвод Powah',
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
  openPanel('Как получить Ока')
  panel.append(node('p','','После эпохи 7 возьмите обычный компас в основную руку, а вторую оставьте пустой. Нажмите ПКМ в приседе для смены цели. Встаньте и нажмите ПКМ ещё раз для поиска.'))
  panel.append(entry('Как восстановить потерянное Око?', 'Возьмите обычное око Эндера и нажмите ПКМ по пустой рамке в приседе. Встаньте, чтобы сменить выбор. В течение 10 секунд снова присядьте и нажмите на ту же рамку для подтверждения.'))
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
  $('must').replaceChildren()
  $('optional').replaceChildren()
  eyes.forEach(([,name,description],i) => {
    const mandatory = i<4
    const btn = node('button','choice')
    btn.title = mandatory ? name + ' · Как получить' : description.split('\n')[0]
    const label = node('span','',mandatory?encounters[i]:name)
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
$('hint').onclick = () => eyes ? guide() : loadEyes()
$('reset').onclick = () => { selected.clear(); changePlan() }
$('auto').onclick = () => {
  if (!eyes) return loadEyes()
  selected.clear()
  const choices = eyes.map((_,i)=>i).slice(4)
  while (selected.size<8) {
    selected.add(choices.splice(Math.floor(Math.random()*choices.length),1)[0])
  }
  changePlan()
  celebrate()
}
$('share').onclick = async () => {
  if (!eyes) return loadEyes()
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
  openPanel('Ваш путь в Край')
  panel.append(pending)
  try {
    const {makeCard} = await import('./postcard.js?v=11')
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
async function readData(name) {
  const response = await fetch('assets/'+name+'.json?v=11')
  if (!response.ok) throw new Error(name)
  return response.json()
}
async function loadQuests() {
  try {
    book = await readData('quests')
    updateMarks()
  } catch {
    toast('Не удалось загрузить книгу. Нажмите на задание, чтобы повторить попытку.')
  }
}
async function loadEyes() {
  try {
    eyes = (await readData('eyes')).map(([id,title,tip],i)=>[id,title,victories[i]??tip])
    makeChoices()
  } catch {
    toast('Не удалось загрузить испытания. Нажмите «Условия испытаний», чтобы повторить.')
  }
}
loadEyes()
markSection()
loadQuests()
