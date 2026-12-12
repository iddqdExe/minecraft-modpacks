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
    'Медная кирка открывает доступ к железной руде. Принесите её домой, разожгите печь и начните отливать чугун. Первой мастерской вскоре понадобится место для машин.',
    'Соберите доменную печь.'],
  ['Механика','Механика','gear','Create',
    'Поставьте водяное колесо прямо в русле реки и передайте вращение в мастерскую. Шестерни приводят в движение жернова, а ручной труд уступает место первым конвейерам.',
    'Получите 16 железных слитков, 8 андезитовых корпусов и жернова.'],
  ['Латунь и Незер','Латунь','gate','Create',
    'Вам нужен жар, которого нет в обычной печи. Отправляйтесь за всполохом в крепость Незера. Дома его горелка поможет наладить выпуск латуни и точных деталей.',
    'Соберите 4 прецизионных механизма и 8 латунных корпусов.'],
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
addEventListener('scroll', markSection, {passive:true})
addEventListener('resize', markSection)

// The hero stays in the selected world until the visitor chooses another.
const worlds = [
  ['Верхний мир', 'valley', '#ffcb57'],
  ['Незер', 'nether', '#ff7946'],
  ['Эфир', 'sky', '#fff8b6'],
  ['Край', 'end', '#ec9eff']
]
let world = 0
let sounding = false
const scenes = [$('landscape').firstElementChild]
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
for (let i=0; i<36; i++) {
  const mote = node('i')
  mote.style.cssText = '--s:'+(1+Math.random()*2)+'px;--delay:-'+Math.random()*12+
    's;--t:'+(5+Math.random()*8)+'s;left:'+Math.random()*100+'%;top:'+(34+Math.random()*70)+'%'
  $('motes').append(mote)
}
const steps = worlds.map(([title], i) => {
  const button = node('button')
  button.title = title
  button.setAttribute('aria-label', title)
  button.onclick = () => selectWorld(i)
  $('steps').append(button)
  return button
})
async function selectWorld(next) {
  const i = world = (next + worlds.length) % worlds.length
  const [title, file, dust] = worlds[i]
  $('world-name').textContent = title
  $('motes').style.setProperty('--dust', dust)
  steps.forEach((s,j) => {
    s.classList.toggle('active', i === j)
    s.setAttribute('aria-pressed', i === j)
  })
  if (sounding) sound(true)
  if (!scenes[i]) {
    const scene = scenes[i] = new Image()
    scene.src = 'assets/' + file + '.webp'
    scene.className = 'world'
    scene.alt = ''
    $('landscape').append(scene)
  }
  try {
    await scenes[i].decode()
    if (i !== world) return
    const scene = scenes[i]
    if ($('landscape').lastElementChild === scene && scene.classList.contains('visible')) return
    $('landscape').append(scene)
    scene.getBoundingClientRect()
    scene.classList.add('visible')
    setTimeout(() => {
      if ($('landscape').lastElementChild === scene)
        scenes.forEach(img => img.classList.toggle('visible', img === scene))
    }, 1050)
  } catch {
    if (world === i) toast('Не удалось загрузить панораму')
  }
}
$('world-prev').onclick = () => selectWorld(world-1)
$('world-next').onclick = () => selectWorld(world+1)
let start
$('home').addEventListener('touchstart', e => { start = e.touches[0] }, {passive:true})
$('home').addEventListener('touchend', e => {
  if (!start) return
  const dx = start.clientX - e.changedTouches[0].clientX
  const dy = start.clientY - e.changedTouches[0].clientY
  if (Math.abs(dx) > Math.max(55, 1.8 * Math.abs(dy))) selectWorld(world + Math.sign(dx))
  start = null
}, {passive:true})
selectWorld(0)


// Quest journal. Checkmarks are independent of the shared game world.
const drawer = $('drawer')
const panel = $('panel')
function openPanel(heading) {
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
    node('p', '', 'Панорамы и сцены эпох — художественные иллюстрации, созданные с помощью ИИ. В игре ландшафт зависит от зерна мира. Музыку и звуки синтезирует браузер.'),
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
function journal(i) {
  openPanel(chapterTitle(i))
  const progress = node('p','progress')
  const note = node('p','note')
  function refresh() {
    const total = book.reduce((sum,_,j)=>sum+score(j),0)
    progress.textContent = 'Пройдено в эпохе ' + score(i) + ' из ' + book[i].length + '   ·   Всего ' + total + ' из ' + book.flat().length
    note.textContent = canSave ? 'Отметки сохраняются в этом браузере. В игре принимайте задания отдельно.' : 'Браузер разрешает сохранить отметки только до перезагрузки страницы.'
  }
  refresh()
  panel.append(progress, note)
  book[i].forEach(([id,title,description]) => {
    const item = entry(title,description)
    const key = keyOf(i,id)
    const checkbox = node('input')
    checkbox.type = 'checkbox'
    checkbox.checked = completed.has(key)
    item.classList.toggle('done', checkbox.checked)
    checkbox.onchange = () => {
      if (checkbox.checked) completed.add(key)
      else completed.delete(key)
      item.classList.toggle('done', checkbox.checked)
      try { localStorage.setItem(storageKey,JSON.stringify([...completed])) }
      catch { canSave = false }
      refresh()
    }
    const label = node('label')
    label.append(checkbox,'Пройдено')
    item.append(label)
    panel.append(item)
  })
  const pager = node('div','chapter-nav')
  for (const diff of [-1,1]) {
    const btn = node('button','plain',diff===-1?'← Назад':'Дальше →')
    btn.disabled = !route[i+diff]
    btn.onclick = () => { selectEra(i+diff); journal(i+diff) }
    pager.append(btn)
  }
  panel.append(pager)
}

// Era tabs support swiping the strip, arrow keys and Home / End.
let era = 0
const timeline = $('timeline')
const tabs = route.map(([,label,img],i) => {
  const button = node('button','epoch')
  button.id = 'epoch-' + i
  button.setAttribute('role','tab')
  button.setAttribute('aria-controls','era')
  button.append(sprite(img), node('span','node'), node('small','','Эпоха '+i), node('span','ep-name',label))
  button.onclick = () => selectEra(i)
  timeline.append(button)
  return button
})
timeline.addEventListener('keydown', e => {
  const index = { ArrowRight:(era+1)%tabs.length, ArrowLeft:(era+tabs.length-1)%tabs.length,
    Home:0, End:tabs.length-1 }[e.key]
  if (!Number.isInteger(index)) return
  e.preventDefault()
  selectEra(index)
  tabs[index].focus({preventScroll:true})
})
function selectEra(i) {
  era = i
  const [title,,,mods,story,goal] = route[i]
  $('era').setAttribute('aria-labelledby',tabs[i].id)
  tabs.forEach((tab,j) => {
    tab.setAttribute('aria-selected', i === j)
    tab.tabIndex = i === j ? 0 : -1
  })
  timeline.scrollTo({left:tabs[i].offsetLeft - (timeline.clientWidth-tabs[i].offsetWidth)/2,behavior:'auto'})
  const picture = new Image()
  picture.loading = i === 0 ? 'lazy' : 'eager'
  picture.alt = ''
  picture.className = 'reveal'
  picture.src = 'assets/' + (i===8 ? 'sky' : i===9 ? 'end' : 'era-'+i) + '.webp'
  $('era-art').replaceChildren(picture)
  const copy = document.querySelector('.era-copy')
  const gate = node('p','gate')
  gate.append(node('strong','',i===9 ? 'Финальная цель. ' : 'Врата эпохи. '),goal)
  const open = node('button','btn glass')
  open.append(icon('book'),'Квесты эпохи' + (book ? ' · '+book[i].length : ''))
  open.onclick = () => book ? journal(i) : loadQuests().then(() => { if (book) journal(i) })
  copy.replaceChildren(node('div','eyebrow','Эпоха '+i+' · '+mods),node('h3','',title),node('p','',story),gate,open)
  $('era-prev').disabled = i === 0
  $('era-next').disabled = i === route.length-1
}
$('era-prev').onclick = () => selectEra(era-1)
$('era-next').onclick = () => selectEra(era+1)
selectEra(0)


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
    const response = await fetch('assets/quests.json')
    if (!response.ok) throw new Error('Quest book not available')
    book = await response.json()
    makeChoices()
    selectEra(era)
    markSection()
  } catch {
    toast('Книга квестов не загрузилась. Нажмите на квесты для повтора')
  }
}
markSection()
loadQuests()
