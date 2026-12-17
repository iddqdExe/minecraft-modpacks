import qrcode from './vendor/qrcode.js'

// Compose a single, self-contained 1200×1510 route card in the browser.
async function loadAsset(file) {
  const img = new Image()
  img.src = 'assets/' + file
  await img.decode()
  return img
}
export async function makeCard(url, rows) {
  const [panorama, title, eye] = await Promise.all([
    loadAsset('end.webp'), loadAsset('title.svg'), loadAsset('eye.svg'),
    document.fonts.load('400 66px Russo','Путь в Край'),
    document.fonts.load('600 37px Golos','Древний страж'),
    document.fonts.load('400 30px Golos','Потерянное Око'),
    document.fonts.load('400 18px Pixel','RC11')
  ])
  const canvas = document.createElement('canvas')
  canvas.width = 1200
  canvas.height = 1510
  const ctx = canvas.getContext('2d')
  const box = (x,y,w,h,color) => {
    ctx.fillStyle = color
    ctx.fillRect(x,y,w,h)
  }
  const text = (value,x,y,font,color='#fffaee') => {
    ctx.font = font
    ctx.fillStyle = color
    ctx.fillText(value,x,y)
  }
  const gold = '#ffcb60'
  const muted = '#bbc2d4'
  const bg = '#10111c'
  box(0,0,1200,1510,bg)
  ctx.drawImage(panorama,0,0,1200,505)
  const gradient = ctx.createLinearGradient(0,300,0,505)
  gradient.addColorStop(0,'rgba(16,17,28,0)')
  gradient.addColorStop(1,bg)
  box(0,300,1200,206,gradient)
  ctx.drawImage(title,74,95,442,190)
  text('Путь в Край',76,512,'400 74px Russo')
  text('12 / 12',930,499,'400 26px Pixel',gold)
  box(78,552,1044,2,'#3c3b4d')
  text('ОБЯЗАТЕЛЬНЫЕ ПОБЕДЫ',78,609,'600 26px Golos',gold)
  text('ВАШИ ИСПЫТАНИЯ',78,859,'600 26px Golos',gold)
  for (const [j,row] of rows.entries()) {
    const x = 78 + (j%2)*534
    const y = 677 + Math.floor(j/2)*93 + (j>=4?64:0)
    ctx.save()
    ctx.filter = 'hue-rotate('+row.hue+'deg)'
    ctx.drawImage(eye,x,y-37,62,62)
    ctx.restore()
    text(row.title,x+82,y-5,'600 33px Golos')
    text(row.description,x+82,y+29,'400 26px Golos',muted)
  }
  box(78,1305,805,2,'#3c3b4d')
  text('The Long Road · RC11',78,1376,'400 36px Russo',gold)
  text('Наведите камеру на код, чтобы открыть маршрут',78,1427,'400 27px Golos',muted)
  const code = qrcode(0,'M')
  code.addData(url)
  code.make()
  const n = code.getModuleCount()
  const size = Math.floor(207/(n+8))
  const sx = 1130-(n+8)*size
  const sy = 1462-(n+8)*size
  box(sx,sy,(n+8)*size,(n+8)*size,'#ffffff')
  for (let r=0;r<n;r++) for (let col=0;col<n;col++) {
    if (code.isDark(r,col)) box(sx+(col+4)*size,sy+(r+4)*size,size,size,bg)
  }
  return new Promise((resolve,reject) => canvas.toBlob(blob => blob ? resolve(blob) : reject(new Error('PNG unavailable'))))
}
