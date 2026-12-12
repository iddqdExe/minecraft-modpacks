import * as THREE from './vendor/three.js'

const PI = Math.PI, TAU = 2 * PI, {sin, cos, floor, abs, min, max} = Math
const clamp = (v, a, b) => min(b,max(a,v))
const V = THREE.Vector3
function random(seed) {
  return () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296
}

// Each tile is drawn at native resolution. Small parts use a crop of a tile.
const tiles = {
  grass:'69ad43 leaf', sod:'885437 sod', dirt:'935837', rock:'686576 stone', stone:'938e85 stone',
  slate:'464453 stone', moss:'638346 stone', sand:'d6ac6c', gravel:'938278', clay:'bd6846',
  brick:'ad4731 brick', firebrick:'6b3331 brick', cream:'e9bf82 brick', tile:'625068 brick',
  log:'724123 bark', ring:'c59050 ring', wood:'bb753b plank', oak:'e2a95b plank', beam:'633315 plank',
  birch:'efebcf birch', leaf:'428939 leaf', lime:'7dbc38 leaf', pine:'256941 leaf', flower:'fff0c8',
  pink:'fa4460', yellow:'ffb713', string:'d7ac70', bench:'c77a34 grid', flint:'384058 stone',
  coal:'292432 stone', ash:'575058', scarlet:'f7460b fire', blaze:'ff9910 fire', hot:'fff491 fire',
  mud:'a74527', pot:'e07b43', terracotta:'ffab66', ore:'605865 ore', copper:'d86232 metal',
  bright:'ff9752 metal', oxide:'368e80 metal', bronze:'8e4226 metal', iron:'7c8492 metal',
  dark:'343340 metal', black:'1d1b28 metal', steel:'b3cbcf metal', edge:'dff6fc metal', rust:'824237 metal',
  water:'188edc water', blue:'155fba water', foam:'98f8ff water', white:'fffafb', nether:'732234 stone',
  basalt:'342335 bark', lava:'ff5412 fire', gold:'efaa37 metal', brass:'bf7023 metal', lemon:'ffda65 metal',
  obsidian:'211934 obs', violet:'8820ee portal', lilac:'eb8bff', plasma:'26dbff', ice:'b4ffff',
  indigo:'27346c metal', cobalt:'305acf metal', orange:'f57310 metal', blackstone:'343a49 stone',
  fuel:'6afb12 fire', neon:'d3ff64', green:'138d52 metal', glass:'4bcda0 glass', circuit:'283c50 grid',
  sky:'92c9dc stone', mint:'5cdca5 leaf', cloud:'e9fbff', amber:'f19d16 leaf', sun:'ffcf29 leaf',
  glow:'ffcf58 glow', aether:'2cbaff portal', end:'e2d88f end', endbrick:'eedfa4 brick',
  purpur:'a45d9c brick', violetstone:'66376f brick', orchid:'d491bf metal', stem:'492555 bark',
  crystal:'e134ed metal', amethyst:'8c32c4 metal'
}
function atlas() {
  const rand = random(185), data = new Uint8Array(256*256*4)
  const offsets = {}
  Object.entries(tiles).forEach(([name,desc],i)=>{
    const [hex,kind] = desc.split(' '), base = parseInt(hex,16)
    const X = (i%16)*16, Y = (i>>4)*16
    offsets[name] = [X,Y]
    const noise = Array.from({length:256},()=>rand()-.5)
    const n = (x,y)=>noise[(x&15)+16*(y&15)]
    for(let y=0;y<16;y++) for(let x=0;x<16;x++){
      let color = base, k = rand()-.5, f = 1+.21*k+.18*n(x>>1,y>>1)
      const row = y>>2, j = (x+4*(row%2))%8, border = min(x,y,15-x,15-y)
      switch(kind){
        case 'stone': f+=n(x>>2,y>>2)*.24; if(k<-.41) f-=.14; break
        case 'sod': {
          const h = 12+floor(5*n(x>>1,1)+n(x,2))
          if(y>=h) color=0x63a43b
          if(y===h-1) f*=.67
          break
        }
        case 'leaf': f+=.35*n((x+y%2)>>1,y>>1)+(k<-.32?-.23:.03); break
        case 'brick':
          if(!j||!(y%4)){ f*=.55; if(name==='brick')color=0xe0b597 }
          else f*=1+.3*n((x+4*(row%2))>>3,row)+(y%4===3?.16:0)
          break
        case 'plank': f=1+k*.11+n(x>>2,y)*.22+n(0,row)*.17
          if(!(y%4))f*=.69; if(j===0&&y%4===1)f*=.54;break
        case 'bark': f+=n(x,y>>3)*.51+n(x>>1,1)*.33;break
        case 'birch': if(n(x>>2,y)>.36&&k>.0||n((x+1)>>2,y)<-.42)color=0x373036;break
        case 'ring': f*=border===0?.45:border%3===0?.72:1.04;break
        case 'grid': f*=x%5===0||y%5===0?.43:(y%5===4?.8:1.1);break
        case 'ore': if(n(x>>1,y>>1)+.52*k>.22)color=k>.16?0xff9958:n(y,x)>.16?0x4ab99a:0xbf5b30;break
        case 'metal': f=1+.09*k+.08*n(x>>2,y>>1)+((x+y)%17<4?.06:0)
          if(!border)f*=y===15||x===0?1.19:.64
          if((x===1||x===14)&&(y===1||y===14))f*=.61;break
        case 'water': f=1+k*.08+n(x>>2,y)*.29; if(n((x+2)>>2,y)>.423)f+=.37;break
        case 'fire': f+=n(x>>1,y>>2)*.31; if(k>.3)color=name==='fuel'?0xcaff45:name==='lava'?0xffaa0b:base;break
        case 'obs': f+=n(x>>2,y>>2)*.6; if(k>.42)color=0x562789;break
        case 'portal': f=1+.38*sin(1.7*Math.hypot(x-8,y-7)+n(x,y))+.35*k; if(k>.46)f=1.8;break
        case 'glow': if(n(x>>1,y>>1)<-.21)color=0xc47827;else if(k>.06)color=0xfff8b1;break
        case 'end': f=1+k*.13; if(n(x>>1,y>>1)>.38&&k<.32)f*=.77;break
        case 'glass': if((x+y)%16<3)color=0xdaffff;break
      }
      const p=4*((Y+y)*256+X+x)
      for(let c=0;c<3;c++)data[p+c]=min(255,((color>>(16-8*c))&255)*f)
      data[p+3]=255
    }
  })
  const map=new THREE.DataTexture(data,256,256)
  offsets.violet=[0,192]
  offsets.aether=[48,192]
  map.colorSpace=THREE.SRGBColorSpace
  map.magFilter=map.minFilter=THREE.NearestFilter
  map.needsUpdate=true
  return {map,offsets}
}

// Two spare 3 x 4 tile regions hold a continuous pixel field across each aperture.
function portalField(map,offset,sky) {
  const noise=random(sky?379:902), frames=[]
  const colors=sky
    ? [0x1147ba,0x126edc,0x139bf9,0x2dbeff,0x54defa,0x98faff,0xe8ffff]
    : [0x280b5a,0x490599,0x6a12c0,0x8c1be0,0xa544ff,0xdd70ff,0xffc2ff]
  for(let n=0;n<28;n++){
    const ph=n*TAU/28,frame=new Uint8Array(48*64*4)
    for(let j=0;j<64;j++)for(let i=0;i<48;i++){
      const x=(i-23.5)/24,y=(j-31.5)/32,r=Math.hypot(x,y)
      const wave=sky
        ? sin(13*x+ph+1.6*cos(5*y-ph))+sin(19*y-2*ph+3*sin(7*x+ph))*.55
        : cos(19*r+3*Math.atan2(y,x)-2*ph+1.1*sin(6*x+ph))+sin(11*y+ph)*.53
      const edge=max(abs(x),abs(y))
      const f=2.42+wave-1.42*cos(r*3.1)+noise()*.78+max(0,edge-.87)*15
      const c=colors[noise()>.992?6:clamp(floor(f),0,6)]
      const p=4*(i+j*48)
      frame[p]=c>>16;frame[p+1]=c>>8;frame[p+2]=c;frame[p+3]=255
    }
    frames.push(frame)
  }
  let prev=-1
  return t=>{
    const n=floor(t*11)%frames.length
    if(n===prev)return
    prev=n
    for(let j=0;j<64;j++)map.image.data.set(frames[n].subarray(j*192,(j+1)*192),4*((offset[1]+j)*256+offset[0]))
    map.needsUpdate=true
  }
}

const sides = [[0,1,1,2],[0,-1,2,1],[1,1,2,0],[1,-1,0,2],[2,1,0,1],[2,-1,1,0]]
const glowTiles = new Set('scarlet blaze hot lava violet lilac plasma ice fuel neon glow aether foam'.split(' '))

// Bake contact shading into the vertices of each solid batch, using a quarter-block occupancy grid.
function batch(records,materials,offsets,group,isStatic) {
  const grid = new Uint8Array(64*64*64)
  const cell=(x,y,z)=>floor(x*4+32)+64*floor(y*4+20)+4096*floor(z*4+32)
  if(isStatic) for(const {p,d,mat,rot} of records) {
    if(rot||mat==='glass')continue
    for(let x=p[0]-d[0]/2+.115;x<p[0]+d[0]/2;x+=.25)
      for(let y=p[1]-d[1]/2+.115;y<p[1]+d[1]/2;y+=.25)
        for(let z=p[2]-d[2]/2+.115;z<p[2]+d[2]/2;z+=.25)grid[cell(x,y,z)]=1
  }
  const buckets=materials.map(()=>({positions:[],colors:[],normals:[],uv:[],indices:[]}))
  const v=new V()
  for (const {p,d,mat,rot,top} of records) {
    for(const [a,sign,u,w] of sides) {
      const tile = a===1&&sign===1&&top?top:mat
      const id=tile==='glass'?2:glowTiles.has(tile)?1:0
      const {positions,colors,normals,uv,indices}=buckets[id]
      const [tx,ty]=offsets[tile]
      const N=[0,0,0]; N[a]=sign
      v.fromArray(N)
      if(rot)v.applyEuler(rot)
      const normal=v.toArray()
      const nu=Math.ceil(d[u]-.001), nw=Math.ceil(d[w]-.001)
      const q=[0,0,0]; q[a]=sign*d[a]/2
      for(let i=0;i<nu;i++) for(let j=0;j<nw;j++){
        const start=positions.length/3
        for(let c=0;c<4;c++){
          const s=+(c===1||c===2),t=+(c>=2)
          q[u]=((i+s)/nu-.5)*d[u];q[w]=((j+t)/nw-.5)*d[w]
          v.fromArray(q)
          if(rot)v.applyEuler(rot)
          const x=v.x+p[0],y=v.y+p[1],z=v.z+p[2]
          positions.push(x,y,z);normals.push(...normal)
          let f=1
          if(isStatic&&!rot&&!id) {
            const pt=[x,y,z];pt[a]+=.16*sign
            let count=0
            for(const du of [-.21,.21])for(const dw of [-.21,.21]){
              pt[u]+=du;pt[w]+=dw
              if(grid[cell(...pt)])count++
              pt[u]-=du;pt[w]-=dw
            }
            f=(1-.112*count)*clamp(1.1+y*.14,.55,1)
          }
          colors.push(f,f,f)
          const sw=u===1||w===0&&a===1
          const U=sw?w:u,H=sw?u:w
          if((tile==='violet'||tile==='aether')&&a===2){
            uv.push((tx+.03+(q[0]/d[0]+.5)*47.94)/256,(ty+.03+(q[1]/d[1]+.5)*63.94)/256)
          }else uv.push((tx+.03+(sw?t:s)*15.94*min(1,d[U]))/256,(ty+.03+(sw?s:t)*15.94*min(1,d[H]))/256)
        }
        indices.push(start,start+1,start+2,start,start+2,start+3)
      }
    }
  }
  buckets.forEach(({positions,colors,normals,uv,indices},i)=>{
    if(!indices.length)return
    const g=new THREE.BufferGeometry()
    for(const [name,array,size] of [['position',positions,3],['normal',normals,3],['color',colors,3],['uv',uv,2]])
      g.setAttribute(name,new THREE.Float32BufferAttribute(array,size))
    g.setIndex(indices)
    const mesh=new THREE.Mesh(g,materials[i])
    mesh.castShadow=i===0;mesh.receiveShadow=i===0
    group.add(mesh)
  })
}

function build(epoch,materials,offsets,halo) {
  const rand=random(7951+epoch*51), root=new THREE.Group(), staticParts=[], ticks=[], particles=[], sparks=[], bounds=[]
  let parts=staticParts
  const points=[]
  const b=(mat,x,y,z,w=1,h=w,d=w,rz=0,rx=0,ry=0,top=null)=>{
    parts.push({mat,p:[x,y,z],d:[w,h,d],rot:(rz||rx||ry)?new THREE.Euler(rx,ry,rz):null,top})
  }
  function moving(x,y,z,draw,animate){
    const g=new THREE.Group()
    g.position.set(x,y,z);root.add(g)
    parts=[];draw();batch(parts,materials,offsets,g,false);parts=staticParts
    ticks.push(t=>animate(g,t))
  }
  function light(x,y,z,color,size,power=0){
    const s=new THREE.Sprite(new THREE.SpriteMaterial({map:halo,color,blending:THREE.AdditiveBlending,transparent:true,opacity:.48,depthWrite:false}))
    s.position.set(x,y,z);s.scale.setScalar(size);root.add(s)
    if(power){
      const lamp=new THREE.PointLight(color,power,5,1.5)
      lamp.position.copy(s.position);root.add(lamp)
      ticks.push(t=>lamp.intensity=power*(1+.07*sin(8*t)+.06*sin(12*t)))
    }
  }
  function spray(x,y,z,color,n,height,spread,size,speed=.6,drift=0){
    for(let i=0;i<n;i++){
      const a=rand()*TAU,r=rand()*spread,phase=rand(),rate=speed*(.7+rand()*.5)
      const smoke=color==='smoke'
      sparks.push(smoke?(i%2?0x777685:0xb8abb1):color)
      particles.push((o,t)=>{
        const k=(phase+t*rate)%1
        o.position.set(x+r*cos(a)+k*(drift+sin(a+t)*.22),y+height*k,z+r*sin(a)+k*.13*cos(a+t))
        o.rotation.set(k*.4,a+t*.6,k*.5)
        o.scale.setScalar(size*(smoke?.36+k:1)*min(1,k*8,(1-k)*5))
      })
    }
  }
  function tuft(x,z,y=0,flower=false){
    for(let i=-1;i<2;i++) b(i?'leaf':'lime',x+i*.105,y+.16,z+i*.07,.095,i?.32:.5,.095,-i*.34)
    if(flower){
      const m=rand()>.5?'pink':'flower'
      b(m,x,y+.55,z,.38,.14,.15);b(m,x,y+.55,z,.15,.38,.15)
      b('yellow',x,y+.55,z,.155,.15,.19)
    }
  }
  const ends=epoch===9,sky=epoch===8,hell=epoch===5,factory=epoch===6||epoch===7
  function land(x,z,y,cap,depth){
    const earth=ends?'end':sky?'sky':hell?'nether':factory?'blackstone':'sod'
    const core=ends?'end':sky?'sky':hell?'basalt':factory?'slate':'rock'
    b(cap==='grass'?earth:cap,x,y-.5,z,1,1,1,0,0,0,cap)
    for(let i=1;i<depth;i++)b(epoch===2&&rand()<.52?'ore':rand()<.2&&!ends&&!sky&&!hell?'slate':core,x,y-.5-i,z)
  }
  for(let x=-3;x<=3;x++)for(let z=-3;z<=3;z++){
    const r=Math.hypot(x,z)
    if(r>4||r>3.5&&rand()<.35&&!(epoch===4&&x===2))continue
    let m=ends?'end':sky?'grass':hell?'nether':factory?(rand()<.3?'blackstone':'slate'):'grass'
    if(epoch===1&&r<2.8)m=rand()<.5?'dirt':'gravel'
    if(epoch===2&&(x<0||r<2.5))m=rand()<.43?'ore':'rock'
    if(epoch===3&&(r<2.9||x<0))m=rand()<.6?'blackstone':'slate'
    if(epoch===4&&x===2)m='blue'
    if(hell&&(x===-2&&z>=0||z===2&&x<2))m='lava'
    const y=epoch===4&&x===2?-.18:0
    land(x,z,y,m,1+floor((4-r)*.61+rand()*.82))
    if(m==='grass'&&r>=2.85&&rand()<.68)tuft(x,z,0,rand()<.42)
    if((m==='rock'||m==='slate'||m==='nether'||ends)&&r>2.65&&rand()<.52)b(m,x,.1,z,.46,.2,.4)
    if(sky&&r>2.6&&rand()<.55)b('cloud',x,-.44,z,1.02,.92,1.02)
  }
  function flame(x,y,z,s=1){
    for(let i=0;i<8;i++){
      const a=TAU*i/7,r=i===7?0:s*.33,H=s*(i===7?1.79:.49+rand()*.64)
      moving(x+r*cos(a),y,z+r*sin(a),()=>{
        b('scarlet',0,H*.28,0,.39*s,H*.56,.39*s)
        b('blaze',0,H*.62,0,.27*s,H*.5,.27*s)
        b('hot',0,H*.92,0,.15*s,H*.26,.15*s)
        b('hot',0,H*.29,.21*s,.17*s,H*.43,.08*s)
      },(g,t)=>{g.scale.y=.92+.22*sin(t*7+a)+.11*sin(t*11+i);g.rotation.z=.09*sin(t*5+i)})
    }
    spray(x,y+s*.5,z,0xffbb39,15,s*2.35,s*.56,.082*s,.65,.36)
    light(x,y+s*.8,z+.59*s,0xff7518,s*3.6,5*s)
  }
  function stack(x,y,z,w,h,m='brick'){
    b(m,x,y+h/2,z,w,h,w)
    b('dark',x,y+h-.12,z,w+.2,.28,w+.2)
    b('coal',x,y+h+.035,z,w*.76,.05,w*.76)
    points.push(new V(x+.36,y+h+1.34,z))
    spray(x,y+h,z,'smoke',11,1.24,w*.32,.37,.49,.74)
  }
  function gear(x,y,z,r,metal=false,water=false){
    const rim=metal?'gold':'wood',n=water?16:12
    moving(x,y,z,()=>{
      for(let i=0;i<n;i++){
        const a=i*TAU/n
        for(const k of (water?[-.33,.33]:[0]))
          b(rim,r*.86*cos(a),r*.86*sin(a),k,r*.17,r*.9*TAU/n,water?.19:.25,a)
        b(water?'oak':metal?'brass':'beam',r*cos(a),r*sin(a),0,r*.24,r*(water?.09:.27),water?.98:.31,a)
        if(i%2===0)b(metal?'lemon':'beam',r*.44*cos(a),r*.44*sin(a),0,r*.84,r*.13,water?.52:.17,a)
        if(water)b('iron',r*.86*cos(a),r*.86*sin(a),.44,.102,.102,.06,a)
      }
      b(metal?'bronze':'log',0,0,0,r*.42,r*.42,water?1.15:.42)
      b(metal?'lemon':'steel',0,0,water?.6:.24,r*.23,r*.23,.11)
    },(g,t)=>g.rotation.z=t*(water?-.43:metal?-.77:1.04)/r)
  }
  function portal(x,z,m,inside){
    for(let i=-2;i<=2;i++)for(let j=0;j<=5;j++)if(abs(i)===2||j===0||j===5)
      b(m,x+i*.9,.45+j*.9,z,.9)
    b(inside,x,2.7,z,2.7,3.6,.24)
    const color=sky?0x67efff:0xd860ff
    for(const k of [-1,1]){
      b(sky?'ice':'lilac',x+k*1.31,2.7,z+.14,.08,3.6,.06)
      spray(x+k,.6,z+.57,color,12,4.44,.54,.097,.3)
    }
    ticks.push(portalField(materials[0].map,offsets[inside],sky))
    light(x,2.55,z+.44,color,4.5,4)
  }
  const signs=[-1,1]
  switch(epoch) {
    case 0:{
      const x=-1.85,z=-1.2
      b('birch',x,2,z,1,4,1)
      for(const s of signs)b('birch',x+s*.74,3.31,z,.65,1.45,.65,-s*.85)
      for(let j=0;j<3;j++)for(let i=-2;i<=2;i++)for(let k=-2;k<=2;k++){
        if(Math.hypot(i,k)>[2.26,1.98,1.1][j]||j===0&&i===0&&k===0)continue
        b(j===2||rand()<.23?'lime':j===0&&k<1?'pine':'leaf',x+i*.88,4.01+j*.86,z+k*.88,.88,.86,.88)
      }
      for(let i=0;i<12;i++){
        const a=i*TAU/12
        b(i%3?'stone':'rock',.24+cos(a)*1.23,.17,1+sin(a)*1.23,.52,.34+rand()*.12,.48,0,0,-a)
      }
      for(const s of signs){
        b('log',.24,.23,1+s*.44,2,.34,.36)
        b('log',.24+s*.49,.47,1,.36,.33,1.88)
      }
      flame(.24,.43,1,1.32)
      spray(.3,2.4,1,'smoke',6,1.9,.26,.38,.35,.7)
      b('log',-2,.4,1.72,1,.8,1,0,0,0,'ring')
      for(const s of signs)b('log',-2+s*.51,.17,1.72,.24,.34,.64)
      b('wood',1.65,.72,-1.42,1.47,1.44,1.47,0,0,0,'bench')
      for(const s of signs)for(const k of signs)b('beam',1.65+s*.68,.66,-1.42+k*.68,.17,1.32,.17)
      b('beam',1.65,1.24,-1.42,1.56,.16,1.56)
      for(const s of signs){
        b('iron',1.65+s*.27,.92,-.65,.29,.26,.09)
        b('beam',1.65+s*.27,.54,-.65,.1,.56,.11)
      }
      for(let i=0;i<3;i++)b('flint',2.55+i*.2,.14+i*.07,1.52-i*.29,.44,.28+i*.14,.38,.16-i*.31)
      for(let j=0;j<2;j++)for(let i=0;i<2-j;i++){
        const X=2.44+i*.46+j*.23
        b('log',X,.22+j*.44,-.13,.44,.44,.98)
        b('ring',X,.22+j*.44,.37,.39,.39,.04)
      }
      tuft(1.59,2.52,0,true);tuft(-2.51,.44,0,true)
      break
    }
    case 1:{
      const x=-.94
      for(const s of signs)b('firebrick',x+s*1.17,.77,-.48,.68,1.54,2.96)
      b('coal',x,.77,-1,1.72,1.54,1.88)
      b('blaze',x,.64,.04,1.71,1.28,.13)
      flame(x,.04,.62,.94)
      b('brick',x,1.73,-.48,3.26,.55,3.24)
      for(let i=0;i<4;i++)b(i===1?'pot':'brick',x,2.24+i*.48,-.48,3.05-i*.46,.48,3.04-i*.46)
      for(const y of [1.48,2.94])b('dark',x,y,-.48,y===1.48?3.29:2.66,.15,y===1.48?3.29:2.66)
      stack(x,3.88,-.48,1.13,1.11)
      b('firebrick',1.88,.97,-1,1.88,1.94,1.88)
      for(const y of [.15,1.9])b('stone',1.88,y,-1,2.07,.3,2.07)
      b('coal',1.88,1,-.03,1.38,1.21,.12)
      b('lava',1.88,.82,.04,1.14,.55,.09)
      for(let i=0;i<4;i++)b('dark',1.47+i*.27,.82,.1,.082,.64,.06)
      stack(2.12,2,-1.29,.79,1.42,'stone')
      for(let i=0;i<4;i++)for(let j=0;j<3;j++)b(i%2?'mud':'clay',1.13+j*.57,.13+i*.255,1.53,.54,.226,.88)
      for(const [x,z,r] of [[-.94,2.31,.91],[-1.88,2.12,.62],[2.43,2.36,.54]]){
        for(const [y,w,h,m] of [[.13,.71,.26,'mud'],[.47,1,.46,'pot'],[.76,.7,.14,'terracotta'],[.9,.55,.14,'mud'],[1.04,.8,.16,'pot'],[1.13,.55,.03,'coal']])
          b(m,x,y*r,z,w*r,h*r,w*r)
      }
      break
    }
    case 2:{
      const cliff=new Map()
      for(let x=-3;x<=0;x++)for(let z=-2;z<=0;z++){
        const h=floor(4.6-.7*abs(x+2)-.82*(z+2)+rand()*.8)
        cliff.set(x+':'+z,h)
        for(let i=0;i<h;i++)b(rand()<.6?'ore':'rock',x,.5+i,z)
      }
      function deposit(x,y,m,w,h){
        let z=0
        while(z>-2&&cliff.get(Math.round(x)+':'+z)<y+h/2)z--
        if(cliff.get(Math.round(x)+':'+z)>=y+h/2)b(m,x,y,z+.553,w,h,.14)
      }
      for(let j=0;j<8;j++)deposit(-2.67+j*.36,.53+floor(j/2)*.44,j%3?'copper':'oxide',.34,.33)
      const x=1.27,z=.31
      b('slate',x,.17,z,2.72,.34,1.85);b('gold',x,.39,z,2.41,.13,1.57)
      b('log',x,2.26,z,.29,3.72,.3)
      b('beam',x,3.01,z,3.25,.25,.36)
      for(const s of signs){
        const X=x+s*.48
        b('bronze',X,.76,z,.81,.62,1.17)
        b('bright',X,1.03,z,.84,.21,1)
        b('wood',X,1.54,z,.32,1.08,.32)
        b('copper',X,1.75,z,.81,.88,.86)
        b('bronze',X,1.42,z,.83,.14,.88)
        b('copper',x+s*1.24,3.03,z,.72,.82,1.28)
        b('bright',x+s*1.24,3.39,z,.84,.22,1.39)
        b('oxide',x+s*1.24,2.69,z,.75,.14,1.32)
        b('wood',x+s*1.38,2.18,z,.24,1,.29)
      }
      b('copper',x,2.74,z,1.84,1.34,1.05)
      b('bronze',x,2.14,z,1.88,.29,1.12)
      b('gold',x,2.14,z+.6,.42,.33,.15)
      b('bright',x,3.09,z+.53,1.77,.41,.16)
      b('oxide',x,2.94,z+.65,.38,.38,.18,PI/4)
      b('coal',x,4.17,z,1.36,1.29,1.24)
      b('copper',x,4.69,z,1.75,.65,1.62)
      b('bright',x,4.42,z,1.82,.19,1.73)
      for(const s of signs)b('copper',x+s*.697,4,z,.34,.86,1.54)
      b('bronze',x,4.14,z+.77,.17,.48,.12)
      for(let i=0;i<3;i++)for(let j=0;j<4-i;j++)
        b(i===2?'bright':'copper',-2.41+j*.86+i*.43,.19+i*.39,1.83,.81,.36,.59)
      for(const [X,Y] of [[-2.32,2.38],[-1.42,3.54],[-2.84,3.46]]){
        for(let i=0;i<4;i++)deposit(X+.18*(i%2),Y+.17*floor(i/2),i===2?'oxide':'bright',.16,.16)
      }
      spray(1.45,1.2,.7,0xffd982,8,4,1.49,.077,.32)
      break
    }

    case 3:{
      const x=-.77,z=-.63
      b('blackstone',x,.26,z,4.22,.52,3.83)
      b('firebrick',x,1.97,z,3.69,3.14,3.39)
      for(const s of signs)for(const k of signs){
        b('dark',x+s*1.72,1.96,z+k*1.59,.48,3.48,.48)
        for(const y of [.82,2.77,3.43])b('iron',x+s*1.72,y,z+k*1.59,.55,.31,.54)
      }
      for(const y of [.56,2.63,3.54])b('dark',x,y,z,4.01,.31,3.77)
      for(let i=0;i<3;i++)b(i===1?'rust':'dark',x,3.85+.43*i,z,3.36-i*.62,.44,3.26-i*.6)
      stack(x,4.87,z,1.57,1.55,'firebrick')
      b('iron',x,5.25,z,1.74,.22,1.74)
      b('dark',x,1.61,1.12,2.54,1.86,.42)
      b('rust',x,1.6,1.35,2.18,1.53,.1)
      b('lava',x,1.57,1.43,1.82,1.19,.08)
      b('hot',x,1.23,1.48,1.74,.51,.04)
      for(let i=-2;i<=2;i++)b('black',x+i*.37,1.61,1.52,.12,1.39,.14)
      for(const s of signs)for(const k of signs)b('steel',x+s*1.13,1.58+.74*k,1.39,.16)
      b('lava',x,.57,1.38,.49,1.06,.31)
      b('lava',x,.13,2.29,.55,.24,1.81)
      for(const s of signs)b('slate',x+s*.43,.21,2.29,.32,.42,1.81)
      light(x,1.43,1.83,0xff530d,3.7,6)
      spray(x,.41,2.28,0xff972b,12,1.22,.31,.072,1)
      for(let i=0;i<2;i++){
        const Z=-1.52+1.23*i,Y=4.8-.64*i
        b('rust',1.97,Y/2,Z,.6,Y,.6);b('rust',1.18,Y,Z,2.17,.6,.6)
        for(const y of [.6,Y*.63,Y-.32])b('iron',1.97,y,Z,.76,.22,.76)
      }
      b('log',1.99,.44,1.5,1.18,.88,1.18,0,0,0,'ring')
      for(const [y,w,h,d,m] of [[.98,1.52,.2,1.04,'dark'],[1.23,.85,.39,.66,'black'],[1.52,1.31,.24,.92,'dark'],[1.77,1.92,.31,1.01,'iron']])
        b(m,1.99,y,1.5,w,h,d)
      b('iron',3.09,1.81,1.5,.46,.21,.65)
      break
    }
    case 4:{
      // The mill race passes under the paddles, then breaks over the island lip.
      const x=-1.18,z=-.89
      b('stone',x,.61,z,3.27,1.22,3.15);b('oak',x,2.23,z,3.24,2.12,3.14)
      for(const s of signs)for(const k of signs)b('beam',x+s*1.54,1.72,z+k*1.51,.32,3.44,.32)
      for(const y of [1.13,3.29])b('log',x,y,z,3.64,.26,3.52)
      for(let j=0;j<5;j++){
        const w=4.37-.84*j
        b('wood',x,3.52+.39*j,z,w-.5,.41,3.09)
        for(const s of signs)b('firebrick',x+s*(w/2-.29),3.6+.39*j,z,.71,.39,4.06)
      }
      stack(-2.01,4.08,-1.69,.67,1.63)
      b('beam',x,1.26,.77,1.22,2.52,.18)
      b('wood',x,1.16,.89,.98,2.32,.1)
      for(const y of [.36,1.81])b('dark',x,y,.97,.99,.14,.08)
      b('gold',x+.31,1.15,.99,.16)
      b('beam',x,4.13,.72,.91,.89,.15);b('blaze',x,4.13,.81,.65,.63,.1)
      b('log',x,4.13,.88,.12,.68,.1);b('log',x,4.13,.89,.72,.12,.1)
      for(const s of signs){
        b('beam',x+s*1.09,2.25,.78,.62,.94,.13);b('hot',x+s*1.09,2.25,.86,.43,.69,.07)
      }
      for(let j=0;j<3;j++)b('wood',x,.32-j*.12,1.16+j*.43,1.47,.66-j*.24,.43)
      b('beam',1.85,1.91,-.17,.44,.44,3.34)
      b('log',1.85,.99,-.48,.54,1.98,.54)
      gear(1.86,1.93,.89,1.86,false,true)
      gear(1.06,2.88,-.82,.81)
      for(let i=0;i<4;i++){
        const X=1.64+i*.24
        b(i%2?'water':'blue',X,-.12,0,.24,.19,7)
        b(i===1?'foam':'water',X,-1.24,3.53,.24,2.46,.21)
        moving(X,-.01,0,()=>{
          for(let j=0;j<6;j++)b(j%3?'water':'foam',0,0,-3.38+j*1.12,.179,.04,.22)
        },(g,t)=>g.position.z=(t*1.83+i*.28)%1.12)
        moving(X,0,3.65,()=>{for(let j=0;j<3;j++)b('foam',0,-j*.69,0,.176,.3,.04)},
          (g,t)=>g.position.y=-.19-(t*1.83+i*.28)%.69)
      }
      spray(2,-.12,1.84,0xa7f9ff,17,.67,.68,.112,1.27)
      for(const [X,Z] of [[-2.59,1.47],[-2.21,2.31],[.56,2.64],[3,-1.34]]) {
        b('moss',X,.28,Z,.82,.56,.78);tuft(X,Z,.56,true)
      }
      break
    }
    case 5:{
      portal(-.74,-.86,'obsidian','violet')
      for(const [x,z,h] of [[-3,-1,2],[-3,0,1],[2,-2,2],[3,-1,1],[0,-2,1]]){
        b('basalt',x,h*.5,z,1,h,1)
        b('nether',x,h+.14,z,1,.28,1)
      }
      b('lava',-2,-.68,3.52,.86,1.45,.09)
      for(let i=0;i<3;i++)moving(-2.27+i*.27,0,3.58,()=>{
        b('blaze',0,0,0,.18,.38,.04)
      },(g,t)=>g.position.y=-.19-(t*.64+i*.33)%1.09)
      spray(-1.32,.05,2,0xff8627,18,1.51,1.29,.087,.76)
      light(-1.43,.44,2,0xff420b,2.67,4)
      b('black',2,.34,.47,2,.68,2.23)
      b('brass',2,1.48,.22,1.35,2.53,1.36)
      for(const y of [.79,1.49,2.51])b('lemon',2,y,.22,1.58,.22,1.58)
      b('dark',2,3.11,.22,.85,.99,.85)
      b('gold',1.74,3.6,.22,1.72,.4,.52)
      gear(1.85,1.95,1.28,1.13,true)
      gear(.22,1.02,1.29,.67)
      for(const s of signs){
        b('gold',2+s*.65,.72,1.61,.26,1.44,.23)
        b('lemon',2+s*.65,1.43,1.63,.37)
      }
      for(let i=0;i<4;i++){
        const h=[.47,.86,.54,.27][i]
        b('nether',-3,h/2,.83+i*.35,.22,h,.22)
        b('scarlet',-3,h+.11,.83+i*.35,.36,.23,.36)
      }
      break
    }
    case 6:{
      const x=-.7,z=-.74
      b('dark',x,.32,z,4.17,.64,3.69)
      b('indigo',x,1.82,z,3.81,2.61,3.28)
      for(const y of [.65,2.91])b('steel',x,y,z,4.05,.32,3.6)
      for(const s of signs)for(const k of signs){
        const X=x+s*1.76,Z=z+k*1.51
        b('cobalt',X,1.83,Z,.49,2.29,.49)
        b('plasma',X,1.83,Z,.52,1.6,.52)
        for(const y of [1,2.67])b('orange',X,y,Z,.58,.31,.58)
      }
      for(const [m,w,Z] of [['black',2.57,.96],['iron',2.17,1.06],['plasma',1.84,1.18],['indigo',1.54,1.24]])
        b(m,x,1.8,Z,w,w,.17)
      moving(x,1.8,1.39,()=>{
        for(let i=0;i<8;i++){
          const a=i*PI/4
          b('steel',cos(a)*.5,sin(a)*.5,0,.57,.23,.16,a+.34)
        }
        b('orange',0,0,.13,.61,.61,.18);b('ice',0,0,.26,.34,.34,.09)
      },(g,t)=>g.rotation.z=-t*2.7)
      for(const s of signs){
        const X=x+s*1.16
        b('black',X,4.19,z,.61,2.43,.61)
        for(let i=0;i<5;i++){
          b('copper',X,3.36+i*.39,z,1.09,.24,1.09)
          b('plasma',X,3.54+i*.39,z,.84,.12,.84)
        }
        b('steel',X,5.37,z,1.19,.27,1.19);b('ice',X,5.6,z,.43,.25,.43)
        spray(X,5.45,z,0x68f7ff,11,.96,.53,.069,1.31)
      }
      moving(x,5.54,z,()=>{
        for(let i=-5;i<=5;i++)b(i%2?'plasma':'ice',i*.201,.136*sin(i*2),0,.29,.097,.097,sin(i*3+.4))
      },(g,t)=>{g.scale.y=sin(t*19);g.visible=sin(t*9)>-.39})
      light(x,5.54,z+.2,0x27bcff,3.65,4)
      light(x,1.85,1.62,0x24ccff,2.83,2)
      b('black',2.43,1.43,-.65,1.41,2.86,1.54)
      for(let i=0;i<5;i++){
        b('iron',3.16,1.02+i*.3,-.65,.13,.14,1.16)
        b('iron',-2.67,1.02+i*.3,z,.18,.14,1.99)
      }
      for(const X of [-2.4,-1.77])for(let i=0;i<3;i++)b('orange',X+i*.1,.036,1.61+i*.38,.41,.069,.17,0,0,-.45)
      for(const y of [.28,2.72])b('orange',2.43,y,-.65,1.54,.46,1.69)
      for(let i=0;i<6;i++)b(i===5?'slate':'plasma',2.43,.81+i*.28,.14,.94,.16,.12)
      for(const s of signs){
        const X=1.85+s*.4,Z=2.28+s*.34
        b('black',X,.46,1.21,.33,.33,Z*1.02)
        b('black',X-1.42,.46,Z,3.17,.33,.33)
        b('black',X-2.86,.46,Z-.8,.33,.33,1.65)
        for(let j=0;j<5;j++)b(s<0?'orange':'cobalt',X-j*.7,.46,Z,.17,.4,.4)
        moving(X,.46,Z,()=>b('plasma',0,0,0,.24,.38,.38),(g,t)=>g.position.x=X-(t*1.55)%2.8)
      }
      break
    }
    case 7:{
      const z=-.21
      for(const y of [.48,4.72]){
        b('dark',0,y,z,4.84,.93,4.84)
        b('iron',0,y,z,5.01,.53,5.01)
        for(const s of signs)for(let i=-1;i<=1;i++){
          b('black',i*1.44,y,z+s*2.54,1.19,.35,.13)
          b('fuel',i*1.44,y,z+s*2.62,.84,.13,.05)
          b('black',s*2.54,y,z+i*1.44,.13,.35,1.19)
          b('fuel',s*2.62,y,z+i*1.44,.05,.13,.84)
        }
      }
      for(const s of signs)for(const k of signs){
        const X=s*2.08,Z=z+k*2.08
        b('steel',X,2.61,Z,.78,5.22,.78)
        b('dark',X+s*.23,2.61,Z+k*.23,.37,4.02,.37)
        for(let i=0;i<6;i++)b(i%2?'iron':'dark',X,.26+i*.94,Z,.89,.41,.89)
        b('green',X,5.31,Z,.72,.25,.72)
        b('fuel',X,5.46,Z,.39,.12,.39)
      }
      for(let i=-1;i<=1;i++)for(let j=-1;j<=1;j++){
        const x=i*1.07,Z=z+j*1.07
        b('fuel',x,2.61,Z,.58,3.42,.58)
        b('neon',x,2.61,Z,.37,3.38,.62)
        for(const y of [1.24,3.97])b('green',x,y,Z,.78,.57,.78)
        moving(x,2.6,Z,()=>b('neon',0,0,0,.73,.19,.73),(g,t)=>g.position.y=2.58+1.05*sin(t*2.4+i+j))
      }
      for(const s of signs){
        b('glass',0,2.61,z+s*2.08,3.49,3.35,.057)
        b('glass',s*2.08,2.61,z,.057,3.35,3.49)
        for(const y of [1.11,2.61,4.11]){
          b('iron',0,y,z+s*2.1,3.51,.136,.18)
          b('iron',s*2.1,y,z,.18,.136,3.51)
        }
        for(const k of signs){
          b('steel',k*.72,2.6,z+s*2.1,.105,3.24,.14)
          b('steel',s*2.1,2.6,z+k*.72,.14,3.24,.105)
        }
        light(0,2.52,z+s*2.23,0x7dff14,4.38,3)
        light(s*2.23,2.52,z,0x78ff15,3.71)
      }
      b('steel',0,5.31,z,3.41,.28,3.41);b('dark',0,5.56,z,2.92,.32,2.92)
      b('fuel',0,5.76,z,2.35,.09,2.35)
      for(let i=-3;i<=3;i++)b('black',i*.35,5.84,z,.14,.14,2.42)
      spray(0,5.84,z,0xacff42,17,1.05,1.26,.091,.5)
      b('dark',0,.76,2.74,1.59,1.52,.66);b('black',0,.94,3.11,1.29,.86,.11)
      for(let i=0;i<6;i++)b(i===5?'blaze':'fuel',-.5+i*.2,.87,3.18,.11,.21+.34*abs(sin(i)),.08)
      break
    }
    case 8:{
      portal(.63,-1.13,'glow','aether')
      const x=-2.36,z=.69
      b('birch',x,1.86,z,.74,3.72,.74)
      for(const s of signs)b('birch',x+s*.56,2.92,z,.51,1.38,.51,s*-.87)
      for(let j=0;j<3;j++)for(let i=-2;i<=2;i++)for(let k=-2;k<=2;k++)
        if(Math.hypot(i,k)<[1.86,2.17,1.13][j]&&!(j===0&&!i&&!k))
          b(j===2||rand()<.44?'sun':'amber',x+i*.75,3.65+j*.74,z+k*.75,.75,.74,.75)
      spray(x,4.45,z,0xffd75a,19,-4.21,1.63,.138,.22,1.55)
      for(let i=0;i<4;i++)b('cloud',.61,.77-i*.22,-.41+.68*i,2.72,.32,.87)
      for(const [X,Y,Z,r] of [[4.74,3.59,.37,.67],[-4.97,1.76,-.88,.5],[4.02,.52,4.56,.55],[-3.14,-.08,4.58,.52]]){
        moving(X,Y,Z,()=>{
          b('sky',0,0,0,r*1.96,r,r*1.96,0,0,0,'mint');b('sky',0,-r*.89,0,r,r*.79,r)
          b('glow',0,-r*1.43,0,r*.38);tuft(0,0,r*.5,true)
        },(g,t)=>g.position.y=Y+.19*sin(1.3*t+X))
      }
      for(const [X,Z] of [[-1.36,2.49],[2.56,1.26]]){b('sky',X,.45,Z,.57,.9,.57);b('glow',X,1.19,Z,.71)}
      break
    }
    case 9:{
      function tower(x,z,y,h,r){
        b('purpur',x,y+h*.5,z,1.64*r,h,1.64*r)
        for(const s of signs)for(const k of signs)b('orchid',x+s*.81*r,y+h*.5,z+k*.81*r,.27*r,h,.27*r)
        for(const H of [y+.23,y+h-.29])b('violetstone',x,H,z,2.15*r,.46,2.15*r)
        const Y=y+h
        b('purpur',x,Y+.13,z,3.19*r,.33,3.19*r)
        b('endbrick',x,Y+.84*r+.22,z,2.7*r,1.65*r,2.7*r)
        for(const s of signs){
          for(const k of signs)b('orchid',x+s*1.28*r,Y+.87*r+.22,z+k*1.28*r,.34*r,1.78*r,.34*r)
          b('stem',x,Y+.83*r+.22,z+s*1.36*r,1.26*r,.91*r,.1)
          b('lilac',x,Y+.83*r+.22,z+s*1.37*r,.21*r,.93*r,.12)
          b('stem',x+s*1.36*r,Y+.83*r+.22,z,.1,.91*r,1.26*r)
        }
        for(let i=0;i<4;i++)b(i%2?'purpur':'violetstone',x,Y+.34+(1.75+i*.32)*r,z,(3.56-i*.7)*r,.34*r,(3.56-i*.7)*r)
        b('ice',x,Y+.75+2.86*r,z,.16,.96,.16)
      }
      tower(-.76,-.85,0,4.06,1)
      b('purpur',1.22,2.58,-.86,3.29,.55,1.04)
      b('purpur',2.29,3.03,-.86,.82,.46,.82)
      tower(2.32,-.86,3.22,.72,.62)
      for(const [x,z,h] of [[-2.63,1.2,3.21],[2.48,1.59,2.32],[-2.72,-1.66,4.32]]){
        b('stem',x,h/2,z,.33,h,.33)
        for(const s of signs){
          const Y=h*(s>0?.38:.73)
          b('stem',x+s*.45,Y,z,.99,.32,.33)
          b('stem',x+s*.81,Y+.46,z,.33,1.19,.33)
          b('purpur',x+s*.81,Y+1.11,z,.58)
          b('orchid',x+s*.81,Y+1.41,z,.32,.12,.32)
        }
        b('orchid',x,h,z,.56)
      }
      b('obsidian',0,.21,1.87,1.43,.42,1.43)
      moving(0,1.44,1.87,()=>{
        b('crystal',0,0,0,.89,.89,.89,PI/4,.61)
        b('lilac',0,0,0,.55,1.63,.55,0,0,.36)
        for(const s of signs) for(const k of signs) {
          b('amethyst',s*.62,k*.62,0,.11,.11,1.35)
          b('amethyst',s*.62,0,k*.62,.11,1.35,.11)
          b('amethyst',0,s*.62,k*.62,1.35,.11,.11)
        }
      },(g,t)=>{g.position.y=1.68+.17*sin(t*2);g.rotation.set(.61,t*.67,.77)})
      light(0,1.49,2.36,0xfa48ff,3.09,3)
      spray(0,.29,1.87,0xff8aff,17,2.54,1.28,.071,.39)
      break
    }
  }

  batch(staticParts,materials,offsets,root,true)
  // Fit actual corners, including off-centre roofs and floating islands.
  for(const {p,d,rot} of staticParts)for(const i of signs)for(const j of signs)for(const k of signs){
    const v=new V(i*d[0]/2,j*d[1]/2,k*d[2]/2)
    if(rot)v.applyEuler(rot)
    points.push(v.add(new V(...p)))
  }
  for(const child of root.children)if(child.isGroup){
    const box=new THREE.Box3().setFromObject(child)
    for(const i of [box.min.x,box.max.x])for(const j of [box.min.y,box.max.y])for(const k of [box.min.z,box.max.z])
      points.push(new V(i,j,k))
  }
  const pitch=[.49,.48,.41,.42,.46,.39,.45,.46,.39,.38][epoch]
  for(let i=0;i<96;i++){
    const a=TAU*i/96,c=cos(a),s=sin(a)
    let L=Infinity,R=-Infinity,B=Infinity,T=-Infinity
    for(const p of points){
      const x=p.x*c-p.z*s,y=p.y*cos(pitch)-(p.z*c+p.x*s)*sin(pitch)
      L=min(x,L);R=max(x,R);B=min(y,B);T=max(y,T)
    }
    bounds.push([L,R,B,T])
  }
  if(particles.length){
    const inst=new THREE.InstancedMesh(new THREE.BoxGeometry(),new THREE.MeshBasicMaterial(),particles.length)
    const dummy=new THREE.Object3D()
    inst.instanceMatrix.setUsage(THREE.DynamicDrawUsage)
    inst.frustumCulled=false
    sparks.forEach((c,i)=>inst.setColorAt(i,new THREE.Color(c)))
    ticks.push(t=>{
      particles.forEach((f,i)=>{f(dummy,t);dummy.updateMatrix();inst.setMatrixAt(i,dummy.matrix)})
      inst.instanceMatrix.needsUpdate=true
    })
    root.add(inst)
  }
  const movingShadows=root.children.some(g=>g.isGroup&&g.children.some(mesh=>mesh.castShadow))
  return {root,pitch,bounds,movingShadows,update(t){for(const fn of ticks)fn(t)},dispose(){
    root.traverse(obj=>{
      if(obj.isMesh)obj.geometry.dispose()
      if(obj.isInstancedMesh){obj.dispose();obj.material.dispose()}
      if(obj.isSprite)obj.material.dispose()
    })
    root.removeFromParent()
  }}
}

function makeHalo(){
  const data=new Uint8Array(64*64*4)
  for(let y=0;y<64;y++)for(let x=0;x<64;x++){
    const f=max(0,1-Math.hypot(x-31.5,y-31.5)/32)
    data.set([255,255,255,Math.round(255*f*f*f)],4*(64*y+x))
  }
  const map=new THREE.DataTexture(data,64,64)
  map.magFilter=THREE.LinearFilter
  map.needsUpdate=true
  return map
}

export function mountIslands(canvas, initial) {
  const options={alpha:true,antialias:true,premultipliedAlpha:true,powerPreference:'low-power'}
  const context=canvas.getContext('webgl2',options)||canvas.getContext('webgl',options)
  if(!context)throw new Error('WebGL unavailable')
  const renderer=new THREE.WebGLRenderer({canvas,context,...options})
  renderer.setClearColor(0,0)
  renderer.shadowMap.enabled=true
  renderer.shadowMap.type=THREE.PCFSoftShadowMap
  renderer.shadowMap.autoUpdate=false
  const scene=new THREE.Scene(),camera=new THREE.OrthographicCamera(-6,6,6,-6,.1,80)
  const {map,offsets}=atlas(),halo=makeHalo()
  const materials=[
    new THREE.MeshLambertMaterial({map,vertexColors:true}),
    new THREE.MeshBasicMaterial({map}),
    new THREE.MeshBasicMaterial({map,opacity:.23,transparent:true,depthWrite:false})
  ]
  scene.add(new THREE.HemisphereLight(0xfffaff,0xd4b4f8,1.56))
  const key=new THREE.DirectionalLight(0xffe6bc,2.52)
  key.position.set(-5.3,10,6)
  key.castShadow=true
  Object.assign(key.shadow.camera,{left:-7,right:7,bottom:-7,top:8,near:.5,far:28})
  key.shadow.camera.updateProjectionMatrix()
  key.shadow.mapSize.set(1024,1024)
  key.shadow.bias=-.00034
  key.shadow.normalBias=.027
  const rim=new THREE.DirectionalLight(0x71ddff,2.12)
  rim.position.set(4,4,-6)
  scene.add(key,rim)
  const motion=window.matchMedia('(prefers-reduced-motion: reduce)')
  const originalTouch=canvas.style.touchAction,originalCursor=canvas.style.cursor,originalOpacity=canvas.style.opacity
  canvas.style.touchAction='pan-y pinch-zoom'
  canvas.style.cursor='grab'
  const indexOf=v=>Number.isInteger(v)&&v>=0&&v<10?v:0
  let current=indexOf(initial),wanted=current,model
  let width=0,height=0,visible=true,dead=false,lost=false,frame=0,last=0,elapsed=0,shadowTime=-1
  let cursor=0
  let pointer=null,yaw=0,velocity=0,idle=0,transition=motion.matches?1:0
  function load(){
    if(model)model.dispose()
    current=wanted
    model=build(current,materials,offsets,halo)
    scene.add(model.root)
    yaw=[.57,.54,.42,.54,.48,.45,.5,.56,.47,.49][current]
    velocity=0;elapsed=idle=0;shadowTime=-1
  }
  function draw(){
    const t=elapsed
    model.update(t)
    const u=transition
    const scale=.64+.36*(1-(1-u)**3)+.046*sin(PI*u)**2
    const angle=yaw+idle*.125*sin(t*.48)-.57*(1-u)**3+cursor*.8
    const pitch=model.pitch+.012*idle*sin(t*.69)+cursor*.065
    const sample=((angle/TAU%1)+1)%1*96,i=floor(sample),frac=sample-i
    const a=model.bounds[i%96],b=model.bounds[(i+1)%96]
    const [l,r,bot,top]=a.map((v,k)=>v+(b[k]-v)*frac)
    const aspect=width/height
    const h=max(top-bot,(r-l)/aspect)/(.9*scale),w=h*aspect
    const cx=(l+r)/2,cy=(top+bot)/2+.089*idle*sin(t*1.17)+.54*(1-u)**2
    camera.position.set(26*sin(angle)*cos(pitch),26*sin(pitch),26*cos(angle)*cos(pitch))
    camera.lookAt(0,0,0)
    Object.assign(camera,{left:cx-w/2,right:cx+w/2,bottom:cy-h/2,top:cy+h/2})
    camera.updateProjectionMatrix()
    if(shadowTime<0||model.movingShadows&&t-shadowTime>.09){
      shadowTime=t
      renderer.shadowMap.needsUpdate=true
    }
    const opacity=u===1?originalOpacity:String(min(1,u*2.15))
    if(canvas.style.opacity!==opacity)canvas.style.opacity=opacity
    renderer.render(scene,camera)
    if(canvas.dataset.frame!==String(current))canvas.dataset.frame=String(current)
  }
  function active(){return !dead&&!lost&&visible&&!document.hidden&&width>0&&height>0}
  function request(){
    if(!frame&&active())frame=requestAnimationFrame(tick)
  }
  function tick(now){
    frame=0
    if(!active())return
    const dt=last?min(.06,(now-last)/1000):0
    last=now
    if(motion.matches){
      if(current!==wanted)load()
      transition=1;velocity=idle=0
    }else{
      if(current!==wanted){
        transition=max(0,transition-dt/.085)
        if(transition===0)load()
      }else transition=min(1,transition+dt/.32)
      elapsed+=dt
      if(!pointer){
        yaw+=velocity*dt
        velocity*=Math.exp(-4.4*dt)
        idle+=(1-idle)*dt*.99
      }
    }
    draw()
    if(!motion.matches)request()
  }
  function resume(){
    if(frame)cancelAnimationFrame(frame)
    frame=last=0
    request()
  }
  function size(w,h){
    width=Math.round(w);height=Math.round(h)
    if(width>0&&height>0&&!dead){
      const ratio=min(2,window.devicePixelRatio||1,1440/max(width,height))
      renderer.setDrawingBufferSize(width,height,ratio)
    }
    resume()
  }
  function down(e){
    if(pointer||!e.isPrimary||e.button!==0)return
    pointer={id:e.pointerId,x:e.clientX,y:e.clientY,time:e.timeStamp,drag:e.pointerType==='mouse'}
    velocity=0
    yaw+=idle*.125*sin(elapsed*.48);idle=0
    canvas.setPointerCapture(e.pointerId)
    canvas.style.cursor='grabbing'
  }
  function move(e){
    if(!pointer||e.pointerId!==pointer.id)return
    const dx=e.clientX-pointer.x,dy=e.clientY-pointer.y
    if(!pointer.drag){
      if(abs(dx)+abs(dy)<5)return
      if(abs(dy)>abs(dx)){up(e);return}
      pointer.drag=true
    }
    const da=-dx*5.2/max(1,width)
    yaw+=da
    velocity=motion.matches?0:clamp(.42*velocity+.58*da*1000/max(8,e.timeStamp-pointer.time),-6,6)
    Object.assign(pointer,{x:e.clientX,y:e.clientY,time:e.timeStamp})
    request()
  }
  function up(e){
    if(!pointer||e.pointerId!==pointer.id)return
    if(e.timeStamp-pointer.time>90||e.type==='pointercancel')velocity=0
    pointer=null
    if(canvas.hasPointerCapture(e.pointerId))canvas.releasePointerCapture(e.pointerId)
    canvas.style.cursor='grab'
  }
  const events={
    pointerdown:down,pointermove:move,pointerup:up,pointercancel:up,lostpointercapture:up,
    webglcontextlost(e){e.preventDefault();lost=true;resume()},
    webglcontextrestored(){lost=false;renderer.shadowMap.enabled=true;renderer.shadowMap.autoUpdate=false;renderer.shadowMap.type=THREE.PCFSoftShadowMap;shadowTime=-1;resume()}
  }
  load()
  for(const [name,fn] of Object.entries(events))canvas.addEventListener(name,fn)
  motion.addEventListener('change',resume)
  document.addEventListener('visibilitychange',resume)
  const resize=new ResizeObserver(([entry])=>size(entry.contentRect.width,entry.contentRect.height))
  const intersection=new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;resume()})
  size(canvas.clientWidth,canvas.clientHeight)
  resize.observe(canvas);intersection.observe(canvas)
  return {
    seek(progress){
      cursor=clamp(progress,-.5,.5)
    },
    select(index){
      if(dead||!Number.isInteger(index)||index<0||index>=10||index===wanted)return
      wanted=index
      request()
    },
    dispose(){
      if(dead)return
      dead=true
      if(frame)cancelAnimationFrame(frame)
      resize.disconnect();intersection.disconnect()
      document.removeEventListener('visibilitychange',resume)
      motion.removeEventListener('change',resume)
      for(const [name,fn] of Object.entries(events))canvas.removeEventListener(name,fn)
      if(pointer&&canvas.hasPointerCapture(pointer.id))canvas.releasePointerCapture(pointer.id)
      Object.assign(canvas.style,{touchAction:originalTouch,cursor:originalCursor,opacity:originalOpacity})
      model.dispose();key.shadow.dispose()
      for(const mat of materials)mat.dispose()
      map.dispose();halo.dispose()
      renderer.dispose()
    }
  }
}
