// Rural ERides GO V2 — Online-Store Photorealistic Real-World PEV 3D Blueprint Builder
// Generates authentic factory-accurate 3D PEV models across all 15 blueprints & 88 catalog vehicles
// with procedural 512px PBR textures, brand/model livery decals, tire sidewall branding, sculpted
// beveled bodywork, real mechanical drivetrains, routed hydraulic brake cables, and projector optics.

const _sharedTexCache = new WeakMap();
const _liveryTexCache = new Map();

function makeCanvas(w, h) {
  const c = document.createElement('canvas');
  c.width = w;
  c.height = h;
  return c;
}

function arrColor(THREE, rgb, fallbackHex) {
  const col = new THREE.Color();
  if (Array.isArray(rgb) && rgb.length >= 3) {
    let r = Number(rgb[0]);
    let g = Number(rgb[1]);
    let b = Number(rgb[2]);
    if (Number.isFinite(r) && Number.isFinite(g) && Number.isFinite(b)) {
      // Fix: normalize 0..255 sRGB integers cleanly so HDR never blows out!
      if (r > 1.001 || g > 1.001 || b > 1.001) {
        r /= 255.0;
        g /= 255.0;
        b /= 255.0;
      }
      r = Math.max(0, Math.min(1, r));
      g = Math.max(0, Math.min(1, g));
      b = Math.max(0, Math.min(1, b));
      if (typeof col.setRGB === 'function' && THREE.SRGBColorSpace) {
        col.setRGB(r, g, b, THREE.SRGBColorSpace);
      } else {
        col.setRGB(r, g, b);
      }
      return col;
    }
  }
  col.setHex(fallbackHex);
  return col;
}

function colorToCssHex(col) {
  return '#' + col.getHexString();
}

function parseBrandAndModel(modelName, variant, blueprintType) {
  const raw = String(modelName || '').trim();
  const v = String(variant || '').toUpperCase();
  const upper = raw.toUpperCase();

  const knownBrands = [
    ['SUR-RON', 'SUR-RON'], ['SURRON', 'SUR-RON'],
    ['TALARIA', 'TALARIA'], ['STARK', 'STARK'],
    ['E-RIDE', 'E-RIDE PRO'], ['ERIDE', 'E-RIDE PRO'],
    ['ALTIS', 'ALTIS'], ['SEGWAY', 'SEGWAY'],
    ['KTM', 'KTM'], ['ARCTIC LEOPARD', 'ARCTIC LEOPARD'],
    ['RAWRR', 'RAWRR'], ['79BIKE', '79BIKE'],
    ['STEALTH', 'STEALTH'], ['CAKE', 'CAKE'],
    ['VOLCON', 'VOLCON'], ['BMW', 'BMW MOTORRAD'],
    ['SONDORS', 'SONDORS'], ['RYVID', 'RYVID'],
    ['ZERO', 'ZERO'], ['LIVEWIRE', 'LIVEWIRE'],
    ['ENERGICA', 'ENERGICA'], ['SUPER73', 'SUPER73'],
    ['ONYX', 'ONYX'], ['JUICED', 'JUICED'],
    ['ARIEL RIDER', 'ARIEL RIDER'], ['RIDE1UP', 'RIDE1UP'],
    ['MONDAY', 'MONDAY'], ['GOAT POWER', 'GOAT POWER'], ['BILLY GOAT', 'GOAT POWER'],
    ['ZOOZ', 'ZOOZ'], ['AVENTON', 'AVENTON'],
    ['SPECIALIZED', 'SPECIALIZED'], ['TURBO LEVO', 'SPECIALIZED'],
    ['SANTA CRUZ', 'SANTA CRUZ'], ['TREK', 'TREK'],
    ['YETI', 'YETI'], ['LECTRIC', 'LECTRIC'],
    ['RAD POWER', 'RAD POWER'], ['RADRUNNER', 'RAD POWER'],
    ['TERN', 'TERN'], ['KAABO', 'KAABO'], ['WOLF KING', 'KAABO'], ['WOLF WARRIOR', 'KAABO'], ['MANTIS', 'KAABO'],
    ['DUALTRON', 'DUALTRON'], ['NAMI', 'NAMI'],
    ['RION', 'RION'], ['TEVERUN', 'TEVERUN'],
    ['VSETT', 'VSETT'], ['WEPED', 'WEPED'],
    ['SLACK', 'SLACK'], ['MUKUTA', 'MUKUTA'],
    ['INMOTION', 'INMOTION'], ['APOLLO', 'APOLLO'],
    ['EMOVE', 'EMOVE'], ['NIU', 'NIU'],
    ['VETERAN', 'VETERAN'], ['SHERMAN', 'VETERAN'],
    ['LEAPERKIM', 'LEAPERKIM'], ['PATTON', 'LEAPERKIM'], ['LYNX', 'LEAPERKIM'], ['ORYX', 'LEAPERKIM'],
    ['KINGSONG', 'KINGSONG'], ['S22', 'KINGSONG'], ['F22', 'KINGSONG'],
    ['NOSFET', 'NOSFET'], ['BEGODE', 'BEGODE'],
    ['FLITEBOARD', 'FLITEBOARD'], ['LIFT4', 'LIFT FOILS'], ['LIFT ', 'LIFT FOILS'],
    ['WAYDOO', 'WAYDOO'],
    ['ISINWHEEL', 'ISINWHEEL'], ['ENGWE', 'ENGWE'],
  ];

  let brand = '';
  let sub = '';
  for (const [needle, label] of knownBrands) {
    if (upper.includes(needle) || v.includes(needle.replace(/[^A-Z0-9]/g, '_'))) {
      brand = label;
      break;
    }
  }
  if (!brand) {
    const parts = upper.split(/\s+/).filter(Boolean);
    brand = parts[0] || 'ERIDE';
  }
  if (raw) {
    sub = upper.replace(brand, '').replace(/^[\s\-–]+/, '').trim();
    if (!sub) sub = upper;
  } else if (v) {
    sub = v.replace(/_/g, ' ');
  } else {
    sub = String(blueprintType || 'PRO').replace(/_/g, ' ');
  }
  if (sub.length > 18) sub = sub.slice(0, 18).trim();

  // Pick realistic tire & fork brands by vehicle class
  let tireBrand = 'MAXXIS';
  let tireModel = 'MINION DHR II';
  let forkBrand = 'KKE RACING';
  const bp = String(blueprintType || '');
  if (bp.startsWith('EMOTO_MX')) {
    tireBrand = 'DUNLOP';
    tireModel = 'GEOMAX MX33';
    forkBrand = v.includes('STARK') || v.includes('KTM') ? 'WP / KYB' : (v.includes('SURRON') ? 'KKE / FOX' : 'FASTACE');
  } else if (bp === 'EMOTO_STREET_NAKED' || bp === 'EMOTO_MAXI_SCOOTER') {
    tireBrand = 'PIRELLI';
    tireModel = 'DIABLO ROSSO';
    forkBrand = 'SHOWA USD';
  } else if (bp === 'EBIKE_MOUNTAIN_FULLSUSP') {
    tireBrand = 'MAXXIS';
    tireModel = 'ASSEGAI 29x2.5';
    forkBrand = 'FOX 38 FACTORY';
  } else if (bp.startsWith('EBIKE_')) {
    tireBrand = 'KENDA';
    tireModel = 'KRUSADE 20x4.0';
    forkBrand = 'RST INVERTED';
  } else if (bp.startsWith('SCOOTER_')) {
    tireBrand = 'PMT RACING';
    tireModel = 'STRADALE 11"';
    forkBrand = v.includes('NAMI') || v.includes('TEVERUN') ? 'KKE HYDRAULIC' : 'EXA FORM';
  } else if (bp.startsWith('EUC_')) {
    tireBrand = 'CST';
    tireModel = 'KNOBBY PRO';
    forkBrand = 'FASTACE';
  }

  return { brand, sub, tireBrand, tireModel, forkBrand };
}

function getSharedTextures(THREE, maxAniso = 16) {
  if (_sharedTexCache.has(THREE)) return _sharedTexCache.get(THREE);
  const aniso = Math.max(1, Math.min(16, Number(maxAniso) || 16));

  // 1. Cross-drilled stainless wavy floating brake rotor texture (2048x2048)
  const rc = makeCanvas(2048, 2048);
  const rctx = rc.getContext('2d');
  rctx.clearRect(0, 0, 2048, 2048);
  rctx.translate(1024, 1024);
  rctx.scale(4, 4);
  const grad = rctx.createRadialGradient(0, 0, 148, 0, 0, 246);
  grad.addColorStop(0, '#9aa6b5');
  grad.addColorStop(0.25, '#e6ecf3');
  grad.addColorStop(0.55, '#cbd5e1');
  grad.addColorStop(0.82, '#eef3f8');
  grad.addColorStop(1, '#8c99ab');
  rctx.beginPath();
  rctx.arc(0, 0, 246, 0, Math.PI * 2);
  rctx.arc(0, 0, 154, 0, Math.PI * 2, true);
  rctx.fillStyle = grad;
  rctx.fill();
  // Micro-machined concentric rotor pad wear striations
  rctx.strokeStyle = 'rgba(15,23,42,0.16)';
  rctx.lineWidth = 0.7;
  for (let r = 158; r < 245; r += 1.6) {
    rctx.beginPath();
    rctx.arc(0, 0, r, 0, Math.PI * 2);
    rctx.stroke();
  }
  // Floating inner anodized spider arms
  rctx.fillStyle = '#20252f';
  rctx.beginPath();
  rctx.arc(0, 0, 158, 0, Math.PI * 2);
  rctx.arc(0, 0, 56, 0, Math.PI * 2, true);
  rctx.fill();
  rctx.globalCompositeOperation = 'destination-out';
  for (let i = 0; i < 6; i++) {
    const a = (i / 6) * Math.PI * 2;
    rctx.save();
    rctx.rotate(a);
    rctx.beginPath();
    rctx.moveTo(68, -20);
    rctx.lineTo(132, -42);
    rctx.lineTo(132, 42);
    rctx.lineTo(68, 20);
    rctx.closePath();
    rctx.fill();
    rctx.restore();
  }
  // Cross-drilled vents + cooling slots on steel ring
  for (let i = 0; i < 30; i++) {
    const a = (i / 30) * Math.PI * 2;
    for (let j = 0; j < 3; j++) {
      const r = 170 + j * 24;
      const aOff = a + j * 0.048;
      rctx.beginPath();
      rctx.arc(Math.cos(aOff) * r, Math.sin(aOff) * r, 4.6, 0, Math.PI * 2);
      rctx.fill();
    }
  }
  rctx.globalCompositeOperation = 'source-over';
  // Floating bobbins (gold/titanium rivets)
  for (let i = 0; i < 6; i++) {
    const a = (i / 6) * Math.PI * 2 + Math.PI / 6;
    const x = Math.cos(a) * 155;
    const y = Math.sin(a) * 155;
    rctx.fillStyle = '#d4af37';
    rctx.beginPath();
    rctx.arc(x, y, 10.5, 0, Math.PI * 2);
    rctx.fill();
    rctx.fillStyle = '#111827';
    rctx.beginPath();
    rctx.arc(x, y, 4.6, 0, Math.PI * 2);
    rctx.fill();
  }
  const rotorMap = new THREE.CanvasTexture(rc);
  rotorMap.colorSpace = THREE.SRGBColorSpace;
  rotorMap.anisotropy = aniso;

  // 2. 3K Twill Carbon Fiber (2048x2048 crisp weave)
  const cc = makeCanvas(2048, 2048);
  const cctx = cc.getContext('2d');
  cctx.fillStyle = '#0f1217';
  cctx.fillRect(0, 0, 2048, 2048);
  const step = 32;
  for (let y = 0; y < 2048; y += step) {
    for (let x = 0; x < 2048; x += step) {
      const phase = ((x / step + y / step) % 4 + 4) % 4;
      const g1 = cctx.createLinearGradient(x, y, x + step, y + step);
      if (phase < 2) {
        g1.addColorStop(0, '#323a49');
        g1.addColorStop(0.5, '#191e26');
        g1.addColorStop(1, '#0b0e13');
      } else {
        g1.addColorStop(0, '#0d1016');
        g1.addColorStop(0.5, '#29303d');
        g1.addColorStop(1, '#10141b');
      }
      cctx.fillStyle = g1;
      cctx.fillRect(x, y, step - 2, step - 2);
    }
  }
  const carbonMap = new THREE.CanvasTexture(cc);
  carbonMap.colorSpace = THREE.SRGBColorSpace;
  carbonMap.wrapS = carbonMap.wrapT = THREE.RepeatWrapping;
  carbonMap.repeat.set(6, 6);
  carbonMap.anisotropy = aniso;

  // 3. Stitched / Ribbed Motorcycle & E-Bike Saddle Bump + Leather Grain (2048x2048)
  const sc = makeCanvas(2048, 2048);
  const sctx = sc.getContext('2d');
  sctx.fillStyle = '#787878';
  sctx.fillRect(0, 0, 2048, 2048);
  for (let i = 0; i < 36000; i++) {
    const gx = (i * 499) % 2048;
    const gy = (i * 887) % 2048;
    const v = 98 + ((i * 29) % 44);
    sctx.fillStyle = `rgb(${v},${v},${v})`;
    sctx.fillRect(gx, gy, 5, 5);
  }
  for (let y = 80; y < 2048; y += 140) {
    const rg = sctx.createLinearGradient(0, y - 24, 0, y + 24);
    rg.addColorStop(0, '#3c3c3c');
    rg.addColorStop(0.5, '#d8d8d8');
    rg.addColorStop(1, '#3c3c3c');
    sctx.fillStyle = rg;
    sctx.fillRect(0, y - 20, 2048, 40);
  }
  sctx.strokeStyle = '#f1f5f9';
  sctx.lineWidth = 8;
  sctx.setLineDash([28, 20]);
  sctx.beginPath();
  sctx.moveTo(160, 0); sctx.lineTo(160, 2048);
  sctx.moveTo(1888, 0); sctx.lineTo(1888, 2048);
  sctx.stroke();
  const seatBump = new THREE.CanvasTexture(sc);
  seatBump.wrapS = seatBump.wrapT = THREE.RepeatWrapping;
  seatBump.repeat.set(1, 2);
  seatBump.anisotropy = aniso;

  // 4. Rich Walnut Wood Grain (for Onyx RCR & cafe tanks, 1024x1024)
  const wc = makeCanvas(1024, 1024);
  const wctx = wc.getContext('2d');
  const wGrad = wctx.createLinearGradient(0, 0, 1024, 0);
  wGrad.addColorStop(0, '#5c3419');
  wGrad.addColorStop(0.3, '#7b4826');
  wGrad.addColorStop(0.55, '#4d2a13');
  wGrad.addColorStop(0.8, '#824e2b');
  wGrad.addColorStop(1, '#583117');
  wctx.fillStyle = wGrad;
  wctx.fillRect(0, 0, 1024, 1024);
  for (let y = 0; y < 1024; y += 3) {
    wctx.strokeStyle = y % 9 === 0 ? 'rgba(30,14,5,0.44)' : 'rgba(165,105,60,0.18)';
    wctx.lineWidth = 2.0;
    wctx.beginPath();
    wctx.moveTo(0, y);
    for (let x = 0; x <= 1024; x += 32) {
      wctx.lineTo(x, y + Math.sin(x * 0.012 + y * 0.03) * 7.5);
    }
    wctx.stroke();
  }
  const woodMap = new THREE.CanvasTexture(wc);
  woodMap.colorSpace = THREE.SRGBColorSpace;
  woodMap.wrapS = woodMap.wrapT = THREE.RepeatWrapping;
  woodMap.anisotropy = aniso;

  // 5. Vulcanized Knobby Tire Tread + Rubber Micro-Grain Bump Map (2048x2048)
  const tc = makeCanvas(2048, 2048);
  const tctx = tc.getContext('2d');
  tctx.fillStyle = '#363636';
  tctx.fillRect(0, 0, 2048, 2048);
  // Subtle vulcanized rubber micro-stipple
  for (let i = 0; i < 24000; i++) {
    const rx = (i * 613) % 2048;
    const ry = (i * 947) % 2048;
    const rv = 46 + ((i * 17) % 24);
    tctx.fillStyle = `rgb(${rv},${rv},${rv})`;
    tctx.fillRect(rx, ry, 4, 4);
  }
  for (let y = 0; y < 2048; y += 128) {
    tctx.fillStyle = '#dedede';
    tctx.beginPath();
    tctx.moveTo(760, y + 24);
    tctx.lineTo(1024, y + 8);
    tctx.lineTo(1288, y + 24);
    tctx.lineTo(1256, y + 88);
    tctx.lineTo(1024, y + 72);
    tctx.lineTo(792, y + 88);
    tctx.closePath();
    tctx.fill();
    // Molded sipes inside tread blocks
    tctx.strokeStyle = '#383838';
    tctx.lineWidth = 6;
    tctx.beginPath();
    tctx.moveTo(860, y + 48);
    tctx.lineTo(1188, y + 48);
    tctx.stroke();
    // Outer shoulder blocks
    tctx.fillStyle = '#d4d4d4';
    tctx.fillRect(184, y + 16, 384, 80);
    tctx.fillRect(1480, y + 56, 384, 80);
  }
  const tireBump = new THREE.CanvasTexture(tc);
  tireBump.wrapS = tireBump.wrapT = THREE.RepeatWrapping;
  tireBump.repeat.set(1, 14);
  tireBump.anisotropy = aniso;

  // 6. Brushed CNC Billet Aluminum & Heatsink Cooling Fins Bump (2048x2048)
  const bc = makeCanvas(2048, 2048);
  const bctx = bc.getContext('2d');
  bctx.fillStyle = '#808080';
  bctx.fillRect(0, 0, 2048, 2048);
  for (let y = 0; y < 2048; y += 2) {
    const shade = 110 + ((y * 37) % 36);
    bctx.fillStyle = `rgb(${shade},${shade},${shade})`;
    bctx.fillRect(0, y, 2048, 2);
  }
  const brushedMetalBump = new THREE.CanvasTexture(bc);
  brushedMetalBump.wrapS = brushedMetalBump.wrapT = THREE.RepeatWrapping;
  brushedMetalBump.repeat.set(3, 3);
  brushedMetalBump.anisotropy = aniso;

  const hc = makeCanvas(1024, 1024);
  const hctx = hc.getContext('2d');
  hctx.fillStyle = '#282828';
  hctx.fillRect(0, 0, 1024, 1024);
  for (let y = 0; y < 1024; y += 36) {
    const fg = hctx.createLinearGradient(0, y, 0, y + 20);
    fg.addColorStop(0, '#505050');
    fg.addColorStop(0.5, '#eaeaea');
    fg.addColorStop(1, '#404040');
    hctx.fillStyle = fg;
    hctx.fillRect(0, y, 1024, 18);
  }
  const heatsinkBump = new THREE.CanvasTexture(hc);
  heatsinkBump.wrapS = heatsinkBump.wrapT = THREE.RepeatWrapping;
  heatsinkBump.repeat.set(2, 2);
  heatsinkBump.anisotropy = aniso;

  // 7. Diamond-Plate / Sandpaper Scooter Deck Grip Tape (1024x512)
  const gc = makeCanvas(1024, 512);
  const gctx = gc.getContext('2d');
  gctx.fillStyle = '#14171c';
  gctx.fillRect(0, 0, 1024, 512);
  for (let i = 0; i < 20000; i++) {
    const x = (i * 389) % 1024;
    const y = (i * 197) % 512;
    const v = 16 + (i % 30);
    gctx.fillStyle = `rgb(${v},${v + 1},${v + 3})`;
    gctx.fillRect(x, y, 2, 2);
  }
  gctx.strokeStyle = 'rgba(255,255,255,0.09)';
  gctx.lineWidth = 7;
  for (let x = 56; x < 980; x += 84) {
    gctx.beginPath();
    gctx.moveTo(x, 44);
    gctx.lineTo(x + 36, 256);
    gctx.lineTo(x, 468);
    gctx.stroke();
  }
  const gripMap = new THREE.CanvasTexture(gc);
  gripMap.colorSpace = THREE.SRGBColorSpace;
  gripMap.anisotropy = aniso;

  // 8. Realistic Backlit Color TFT Speedometer Display (512x320)
  const dc = makeCanvas(512, 320);
  const dctx = dc.getContext('2d');
  dctx.fillStyle = '#050912';
  dctx.fillRect(0, 0, 512, 320);
  dctx.strokeStyle = '#38bdf8';
  dctx.lineWidth = 6;
  dctx.strokeRect(12, 12, 488, 296);
  dctx.fillStyle = '#22c55e';
  dctx.fillRect(36, 32, 128, 28);
  dctx.fillStyle = '#e2e8f0';
  dctx.font = 'bold 28px sans-serif';
  dctx.fillText('98%  74.2V', 184, 56);
  dctx.fillStyle = '#ffffff';
  dctx.font = '900 124px sans-serif';
  dctx.textAlign = 'center';
  dctx.fillText('00', 256, 204);
  dctx.fillStyle = '#38bdf8';
  dctx.font = 'bold 30px sans-serif';
  dctx.fillText('SPORT MODE • MPH', 256, 264);
  const tftMap = new THREE.CanvasTexture(dc);
  tftMap.colorSpace = THREE.SRGBColorSpace;
  tftMap.anisotropy = aniso;

  // 9. High-RPM Spoke/Rotor Radial Motion-Blur Ring Texture (512x512 alpha)
  const mbc = makeCanvas(512, 512);
  const mbctx = mbc.getContext('2d');
  mbctx.clearRect(0, 0, 512, 512);
  mbctx.translate(256, 256);
  for (let i = 0; i < 64; i++) {
    const a = (i / 64) * Math.PI * 2;
    mbctx.strokeStyle = i % 2 === 0 ? 'rgba(226,232,240,0.22)' : 'rgba(148,163,184,0.12)';
    mbctx.lineWidth = 6;
    mbctx.beginPath();
    mbctx.arc(0, 0, 74 + (i % 5) * 32, a, a + 0.55);
    mbctx.stroke();
  }
  const spinBlurMap = new THREE.CanvasTexture(mbc);
  spinBlurMap.colorSpace = THREE.SRGBColorSpace;

  const pack = {
    rotorMap,
    carbonMap,
    seatBump,
    woodMap,
    tireBump,
    brushedMetalBump,
    heatsinkBump,
    gripMap,
    tftMap,
    spinBlurMap,
    aniso,
  };
  _sharedTexCache.set(THREE, pack);
  return pack;
}

// Dynamic Factory Brand & Model Livery Texture (2048x1024 high-res decals)
function getLiveryTexture(THREE, info, bodyCol, accentCol, secondaryCol, style = 'SHROUD', maxAniso = 16) {
  const key = `${info.brand}|${info.sub}|${bodyCol.getHexString()}|${accentCol.getHexString()}|${style}`;
  if (_liveryTexCache.has(key)) return _liveryTexCache.get(key);

  const c = makeCanvas(2048, 1024);
  const ctx = c.getContext('2d');
  ctx.scale(4, 4);
  const bodyHex = colorToCssHex(bodyCol);
  const accentHex = colorToCssHex(accentCol);
  const secHex = colorToCssHex(secondaryCol);

  const lum = bodyCol.r * 0.299 + bodyCol.g * 0.587 + bodyCol.b * 0.114;
  const fgText = lum > 0.42 ? '#0f172a' : '#f8fafc';

  const bg = ctx.createLinearGradient(0, 0, 0, 256);
  bg.addColorStop(0, bodyHex);
  bg.addColorStop(0.5, bodyHex);
  bg.addColorStop(1, '#0c0f14');
  ctx.fillStyle = bg;
  ctx.fillRect(0, 0, 512, 256);

  // Subtle metallic micro-flake sheen
  const sheen = ctx.createLinearGradient(0, 0, 512, 256);
  sheen.addColorStop(0, 'rgba(255,255,255,0.14)');
  sheen.addColorStop(0.45, 'rgba(255,255,255,0.0)');
  sheen.addColorStop(1, 'rgba(0,0,0,0.24)');
  ctx.fillStyle = sheen;
  ctx.fillRect(0, 0, 512, 256);

  ctx.fillStyle = secHex;
  ctx.globalAlpha = 0.72;
  ctx.beginPath();
  ctx.moveTo(0, 184);
  ctx.lineTo(512, 144);
  ctx.lineTo(512, 256);
  ctx.lineTo(0, 256);
  ctx.closePath();
  ctx.fill();
  ctx.globalAlpha = 1.0;

  ctx.fillStyle = accentHex;
  ctx.beginPath();
  ctx.moveTo(0, 174);
  ctx.lineTo(512, 134);
  ctx.lineTo(512, 152);
  ctx.lineTo(0, 192);
  ctx.closePath();
  ctx.fill();

  ctx.fillStyle = fgText;
  ctx.globalAlpha = 0.55;
  ctx.beginPath();
  ctx.moveTo(0, 166);
  ctx.lineTo(512, 126);
  ctx.lineTo(512, 130);
  ctx.lineTo(0, 170);
  ctx.closePath();
  ctx.fill();
  ctx.globalAlpha = 1.0;

  ctx.fillStyle = 'rgba(0,0,0,0.52)';
  for (let i = 0; i < 4; i++) {
    ctx.fillRect(388 + i * 24, 34 + i * 2, 11, 54);
  }

  ctx.save();
  ctx.fillStyle = fgText;
  ctx.font = style === 'TUBE' ? '900 54px sans-serif' : '900 58px sans-serif';
  ctx.textBaseline = 'middle';
  ctx.textAlign = 'left';
  ctx.shadowColor = 'rgba(0,0,0,0.45)';
  ctx.shadowBlur = 4;
  ctx.fillText(info.brand, 34, 96, 340);

  ctx.fillStyle = accentHex;
  ctx.font = '800 28px sans-serif';
  ctx.fillText(info.sub, 36, 212, 430);
  ctx.restore();

  ctx.fillStyle = 'rgba(220,230,242,0.58)';
  [[22, 22], [490, 22], [22, 234], [490, 234]].forEach(([rx, ry]) => {
    ctx.beginPath();
    ctx.arc(rx, ry, 4.5, 0, Math.PI * 2);
    ctx.fill();
  });

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = Math.max(1, Math.min(16, Number(maxAniso) || 16));
  if (_liveryTexCache.size > 16) {
    const firstKey = _liveryTexCache.keys().next().value;
    const oldTex = _liveryTexCache.get(firstKey);
    if (oldTex && typeof oldTex.dispose === 'function') oldTex.dispose();
    _liveryTexCache.delete(firstKey);
  }
  _liveryTexCache.set(key, tex);
  return tex;
}

// Tire Sidewall Branding Ring Texture (1024x1024 alpha ring)
function getTireSidewallTexture(THREE, tireBrand, tireModel, maxAniso = 16) {
  const key = `TIRE|${tireBrand}|${tireModel}`;
  if (_liveryTexCache.has(key)) return _liveryTexCache.get(key);

  const c = makeCanvas(1024, 1024);
  const ctx = c.getContext('2d');
  ctx.clearRect(0, 0, 1024, 1024);
  ctx.translate(512, 512);
  ctx.scale(2, 2);

  const rg = ctx.createRadialGradient(0, 0, 152, 0, 0, 250);
  rg.addColorStop(0, '#131518');
  rg.addColorStop(0.35, '#1d2025');
  rg.addColorStop(0.75, '#17191d');
  rg.addColorStop(1, '#0f1114');
  ctx.beginPath();
  ctx.arc(0, 0, 250, 0, Math.PI * 2);
  ctx.arc(0, 0, 156, 0, Math.PI * 2, true);
  ctx.fillStyle = rg;
  ctx.fill();

  ctx.strokeStyle = 'rgba(255,255,255,0.07)';
  ctx.lineWidth = 2;
  ctx.beginPath(); ctx.arc(0, 0, 170, 0, Math.PI * 2); ctx.stroke();
  ctx.beginPath(); ctx.arc(0, 0, 232, 0, Math.PI * 2); ctx.stroke();

  function drawArcText(text, radius, startAngle, color, font) {
    ctx.save();
    ctx.font = font;
    ctx.fillStyle = color;
    ctx.textAlign = 'center';
    ctx.textBaseline = 'middle';
    const step = 0.082;
    const total = (text.length - 1) * step;
    for (let i = 0; i < text.length; i++) {
      const a = startAngle - total * 0.5 + i * step;
      ctx.save();
      ctx.rotate(a);
      ctx.translate(0, -radius);
      ctx.fillText(text[i], 0, 0);
      ctx.restore();
    }
    ctx.restore();
  }

  const brandColor = tireBrand === 'MAXXIS' ? '#facc15' : '#e2e8f0';
  drawArcText(tireBrand, 202, 0, brandColor, '900 22px sans-serif');
  drawArcText(tireModel, 202, Math.PI, '#cbd5e1', '700 16px sans-serif');

  const tex = new THREE.CanvasTexture(c);
  tex.colorSpace = THREE.SRGBColorSpace;
  tex.anisotropy = Math.max(1, Math.min(16, Number(maxAniso) || 16));
  _liveryTexCache.set(key, tex);
  return tex;
}

// ============================================================================
// MATERIAL PALETTE (REAL-WORLD AUTOMOTIVE & CNC PBR)
// ============================================================================
function createMaterialSet(THREE, cfg, info) {
  const maxAniso = Number(cfg.maxAniso) || 16;
  const tex = getSharedTextures(THREE, maxAniso);
  const bodyCol = arrColor(THREE, cfg.bodyRgb, 0x252a33);
  const accentCol = arrColor(THREE, cfg.accentRgb, 0xd4af37);
  const caliperCol = arrColor(THREE, cfg.caliperRgb, 0xdc2626);
  const frameCol = arrColor(THREE, cfg.frameRgb, 0x20242c);
  const seatCol = arrColor(THREE, cfg.seatRgb, 0x1a1c22);
  const rimCol = arrColor(THREE, cfg.rimRgb, 0x1e222b);
  const secCol = arrColor(THREE, cfg.secondaryRgb, 0x3b4252);
  const paintMetal = Math.max(0.28, Math.min(0.92, Number(cfg.paintMetallic) || 0.56));

  const liveryTex = getLiveryTexture(THREE, info, bodyCol, accentCol, secCol, 'SHROUD', maxAniso);
  const tubeLiveryTex = getLiveryTexture(THREE, info, bodyCol, accentCol, secCol, 'TUBE', maxAniso);
  const sidewallTex = getTireSidewallTexture(THREE, info.tireBrand, info.tireModel, maxAniso);

  const m = (name, props) => {
    const mat = new THREE.MeshPhysicalMaterial(props);
    mat.name = name;
    return mat;
  };

  return {
    body: m('body_paint', {
      color: bodyCol,
      metalness: paintMetal,
      roughness: 0.19,
      clearcoat: 1.0,
      clearcoatRoughness: 0.06,
      envMapIntensity: 1.35,
    }),
    livery: m('livery_panel', {
      color: 0xffffff,
      map: liveryTex,
      metalness: Math.min(0.52, paintMetal * 0.72),
      roughness: 0.22,
      clearcoat: 1.0,
      clearcoatRoughness: 0.06,
      envMapIntensity: 1.3,
    }),
    tubeLivery: m('livery_panel', {
      color: 0xffffff,
      map: tubeLiveryTex,
      metalness: Math.min(0.55, paintMetal * 0.75),
      roughness: 0.24,
      clearcoat: 0.9,
      clearcoatRoughness: 0.08,
    }),
    secondary: m('frame', {
      color: secCol,
      metalness: 0.42,
      roughness: 0.36,
      clearcoat: 0.35,
    }),
    frame: m('frame', {
      color: frameCol,
      metalness: 0.72,
      roughness: 0.30,
      bumpMap: tex.brushedMetalBump,
      bumpScale: 0.003,
      clearcoat: 0.25,
    }),
    fork: m('fork_anodized', {
      color: accentCol,
      metalness: 0.88,
      roughness: 0.18,
      bumpMap: tex.brushedMetalBump,
      bumpScale: 0.0025,
      clearcoat: 0.75,
    }),
    chrome: m('chrome', {
      color: 0xf1f5f9,
      metalness: 0.98,
      roughness: 0.06,
      clearcoat: 0.5,
    }),
    caliper: m('caliper', {
      color: caliperCol,
      metalness: 0.82,
      roughness: 0.18,
      clearcoat: 0.92,
    }),
    tire: m('tire_rubber', {
      color: 0x17191d,
      metalness: 0.03,
      roughness: 0.86,
      bumpMap: tex.tireBump,
      bumpScale: 0.018,
      clearcoat: 0.04,
      clearcoatRoughness: 0.85,
    }),
    tireSidewall: m('tire_sidewall', {
      color: 0xffffff,
      map: sidewallTex,
      transparent: true,
      alphaTest: 0.2,
      metalness: 0.04,
      roughness: 0.82,
      side: THREE.DoubleSide,
    }),
    rim: m('rim_disc', {
      color: rimCol,
      metalness: 0.84,
      roughness: 0.20,
      bumpMap: tex.brushedMetalBump,
      bumpScale: 0.0025,
      clearcoat: 0.45,
    }),
    rotor: m('rotor', {
      color: 0xe2e8f0,
      map: tex.rotorMap,
      transparent: true,
      alphaTest: 0.15,
      metalness: 0.94,
      roughness: 0.20,
      side: THREE.DoubleSide,
    }),
    seat: m('seat_leather', {
      color: seatCol,
      metalness: 0.04,
      roughness: 0.66,
      bumpMap: tex.seatBump,
      bumpScale: 0.016,
      sheen: 0.35,
      sheenRoughness: 0.65,
    }),
    carbon: m('carbon', {
      color: 0x262c36,
      map: tex.carbonMap,
      bumpMap: tex.carbonMap,
      bumpScale: 0.006,
      metalness: 0.38,
      roughness: 0.24,
      clearcoat: 0.92,
      clearcoatRoughness: 0.08,
    }),
    wood: m('wood_tank', {
      color: 0xffffff,
      map: tex.woodMap,
      metalness: 0.05,
      roughness: 0.22,
      clearcoat: 0.95,
      clearcoatRoughness: 0.06,
    }),
    grip: m('deck_grip', {
      color: 0xffffff,
      map: tex.gripMap,
      metalness: 0.05,
      roughness: 0.92,
    }),
    battery: m('battery', {
      color: 0x1a202c,
      metalness: 0.52,
      roughness: 0.32,
      bumpMap: tex.heatsinkBump,
      bumpScale: 0.005,
    }),
    motor: m('motor', {
      color: 0x252a34,
      metalness: 0.82,
      roughness: 0.28,
      bumpMap: tex.heatsinkBump,
      bumpScale: 0.008,
    }),
    controller: m('controller', {
      color: 0x2a313e,
      metalness: 0.80,
      roughness: 0.26,
      bumpMap: tex.heatsinkBump,
      bumpScale: 0.011,
    }),
    cable: m('cable_rubber', {
      color: 0x121418,
      metalness: 0.08,
      roughness: 0.62,
    }),
    drivetrain: m('drivetrain_steel', {
      color: 0xb6c0cc,
      metalness: 0.90,
      roughness: 0.24,
    }),
    headlight: m('headlight_emissive', {
      color: 0xf8fafc,
      emissive: 0xfff7e6,
      emissiveIntensity: 0.85,
      roughness: 0.08,
      metalness: 0.1,
    }),
    clearLens: m('clear_lens', {
      color: 0xf1f5f9,
      metalness: 0.08,
      roughness: 0.05,
      transparent: true,
      opacity: 0.34,
      clearcoat: 1.0,
      clearcoatRoughness: 0.03,
    }),
    taillight: m('taillight_emissive', {
      color: 0xdc2626,
      emissive: 0xef4444,
      emissiveIntensity: 0.65,
      roughness: 0.14,
    }),
    turnSignal: m('turn_signal_emissive', {
      color: 0xf59e0b,
      emissive: 0xf59e0b,
      emissiveIntensity: 0.25,
      roughness: 0.2,
    }),
    windscreen: m('windscreen', {
      color: 0x1e293b,
      metalness: 0.12,
      roughness: 0.06,
      transparent: true,
      opacity: 0.42,
      clearcoat: 1.0,
    }),
    orangeGlass: m('windscreen', {
      color: 0xf97316,
      metalness: 0.08,
      roughness: 0.08,
      transparent: true,
      opacity: 0.68,
      clearcoat: 1.0,
    }),
    tft: m('cockpit_tft', {
      color: 0xffffff,
      map: tex.tftMap,
      emissive: 0x1e3a5f,
      emissiveMap: tex.tftMap,
      emissiveIntensity: 0.45,
      roughness: 0.12,
      metalness: 0.1,
    }),
    rgbStrip: m('rgb_strip', {
      color: accentCol,
      emissive: accentCol,
      emissiveIntensity: 0.55,
      roughness: 0.2,
    }),
    spinBlur: new THREE.MeshBasicMaterial({
      color: 0xffffff,
      map: tex.spinBlurMap,
      transparent: true,
      opacity: 0.0,
      depthWrite: false,
      side: THREE.DoubleSide,
    }),
  };
}

// ============================================================================
// SCULPTED GEOMETRY HELPERS (BEVELED PROFILES, CURVED TUBES, REAL HARDWARE)
// ============================================================================
function tagMesh(mesh, partKey, matRole, name) {
  mesh.name = name || partKey;
  mesh.userData.partKey = partKey;
  mesh.userData.matRole = matRole || mesh.material?.name || 'frame';
  if (
    mesh.userData.matRole === 'livery_panel' ||
    mesh.userData.matRole === 'tire_sidewall' ||
    mesh.userData.matRole === 'cockpit_tft' ||
    mesh.userData.matRole === 'deck_grip' ||
    mesh.userData.matRole === 'wood_tank'
  ) {
    mesh.userData.preserveBaseMap = true;
  }
  mesh.castShadow = true;
  mesh.receiveShadow = true;
  return mesh;
}

function addBox(THREE, parent, w, h, d, x, y, z, mat, partKey, rotZ = 0, rotX = 0, rotY = 0) {
  const mesh = new THREE.Mesh(new THREE.BoxGeometry(w, h, d), mat);
  mesh.position.set(x, y, z);
  mesh.rotation.set(rotX, rotY, rotZ);
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

// Rounded beveled box for sculpted batteries, decks, fenders, housings, seats
function addRoundedBox(THREE, parent, w, h, d, radius, x, y, z, mat, partKey, rotZ = 0, rotX = 0, rotY = 0) {
  const r = Math.min(radius, w * 0.44, h * 0.44);
  const hw = w * 0.5;
  const hh = h * 0.5;
  const shape = new THREE.Shape();
  shape.moveTo(-hw + r, -hh);
  shape.lineTo(hw - r, -hh);
  shape.quadraticCurveTo(hw, -hh, hw, -hh + r);
  shape.lineTo(hw, hh - r);
  shape.quadraticCurveTo(hw, hh, hw - r, hh);
  shape.lineTo(-hw + r, hh);
  shape.quadraticCurveTo(-hw, hh, -hw, hh - r);
  shape.lineTo(-hw, -hh + r);
  shape.quadraticCurveTo(-hw, -hh, -hw + r, -hh);

  const bevel = Math.min(r * 0.45, d * 0.22);
  const depth = Math.max(0.004, d - bevel * 2);
  const geo = new THREE.ExtrudeGeometry(shape, {
    depth,
    bevelEnabled: true,
    bevelThickness: bevel,
    bevelSize: bevel,
    bevelSegments: 5,
    curveSegments: 14,
  });
  geo.center();
  // Normalize UVs to [0..1] across width & height; flip U on -Z faces so left-side decals read L->R!
  geo.computeBoundingBox();
  geo.computeVertexNormals();
  const bb = geo.boundingBox;
  const pos = geo.attributes.position;
  const nrm = geo.attributes.normal;
  const uv = geo.attributes.uv;
  const dx = Math.max(0.001, bb.max.x - bb.min.x);
  const dy = Math.max(0.001, bb.max.y - bb.min.y);
  for (let i = 0; i < pos.count; i++) {
    let u = (pos.getX(i) - bb.min.x) / dx;
    if (nrm && nrm.getZ(i) < -0.15) u = 1.0 - u;
    uv.setXY(i, u, (pos.getY(i) - bb.min.y) / dy);
  }
  uv.needsUpdate = true;

  const mesh = new THREE.Mesh(geo, mat);
  mesh.position.set(x, y, z);
  mesh.rotation.set(rotX, rotY, rotZ);
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

// Extruded custom 2D polygon silhouette with smooth bevels & non-mirrored L/R UVs
function addExtrudedProfile(THREE, parent, pts, depth, bevel, zCenter, mat, partKey) {
  const shape = new THREE.Shape();
  shape.moveTo(pts[0][0], pts[0][1]);
  for (let i = 1; i < pts.length; i++) shape.lineTo(pts[i][0], pts[i][1]);
  shape.closePath();

  const geo = new THREE.ExtrudeGeometry(shape, {
    depth: Math.max(0.005, depth),
    bevelEnabled: bevel > 0,
    bevelThickness: bevel,
    bevelSize: bevel * 0.85,
    bevelSegments: 5,
    curveSegments: 14,
  });
  geo.translate(0, 0, -depth * 0.5);
  geo.computeBoundingBox();
  geo.computeVertexNormals();
  const bb = geo.boundingBox;
  const pos = geo.attributes.position;
  const nrm = geo.attributes.normal;
  const uv = geo.attributes.uv;
  const dx = Math.max(0.001, bb.max.x - bb.min.x);
  const dy = Math.max(0.001, bb.max.y - bb.min.y);
  for (let i = 0; i < pos.count; i++) {
    let u = (pos.getX(i) - bb.min.x) / dx;
    // Flip U on -Z face (left side of bike) so brand decals like SUR-RON read left-to-right!
    if (nrm && nrm.getZ(i) < -0.15) u = 1.0 - u;
    uv.setXY(i, u, (pos.getY(i) - bb.min.y) / dy);
  }
  uv.needsUpdate = true;

  const mesh = new THREE.Mesh(geo, mat);
  mesh.position.set(0, 0, zCenter);
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

function addTube(THREE, parent, p1, p2, r1, r2, mat, partKey, radialSegs = 28) {
  const v1 = new THREE.Vector3(p1[0], p1[1], p1[2]);
  const v2 = new THREE.Vector3(p2[0], p2[1], p2[2]);
  const dir = new THREE.Vector3().subVectors(v2, v1);
  const len = dir.length();
  if (len < 0.0005) return null;
  const segs = Math.max(16, radialSegs);
  const geo = new THREE.CylinderGeometry(r2, r1, len, segs);
  const mesh = new THREE.Mesh(geo, mat);
  mesh.position.copy(v1).addScaledVector(dir, 0.5);
  mesh.quaternion.setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir.normalize());
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

function addCurvedTube(THREE, parent, points, radius, mat, partKey, tubularSegs = 32, radialSegs = 16) {
  const vecs = points.map((p) => new THREE.Vector3(p[0], p[1], p[2]));
  const curve = new THREE.CatmullRomCurve3(vecs);
  const geo = new THREE.TubeGeometry(curve, Math.max(24, tubularSegs), radius, Math.max(12, radialSegs), false);
  const mesh = new THREE.Mesh(geo, mat);
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

// Physical 3D toothed steel rear sprocket (ExtrudeGeometry gear teeth)
function createToothedSprocketGeometry(THREE, outerR, teeth = 42, thickness = 0.012) {
  const innerR = outerR * 0.87;
  const shape = new THREE.Shape();
  const steps = teeth * 2;
  for (let i = 0; i <= steps; i++) {
    const a = (i / steps) * Math.PI * 2;
    const r = i % 2 === 0 ? outerR : innerR;
    const x = Math.cos(a) * r;
    const y = Math.sin(a) * r;
    if (i === 0) shape.moveTo(x, y);
    else shape.lineTo(x, y);
  }
  const hole = new THREE.Path();
  hole.absarc(0, 0, outerR * 0.36, 0, Math.PI * 2, true);
  shape.holes.push(hole);
  const geo = new THREE.ExtrudeGeometry(shape, { depth: thickness, bevelEnabled: true, bevelThickness: 0.002, bevelSize: 0.002, bevelSegments: 2 });
  geo.translate(0, 0, -thickness * 0.5);
  return geo;
}

// Millimeter OEM dimension helper mapping real-world specs cleanly into normalized scene meters
function oemDims(cfg, d) {
  const wbMm = Number(cfg.wheelbaseMm) || d.wbMm;
  const fwIn = Number(cfg.frontWheelIn) || d.fwIn;
  const rwIn = Number(cfg.rearWheelIn) || d.rwIn;
  const twMm = Number(cfg.tireWidthMm) || d.twMm;
  const barMm = Number(cfg.barWidthMm) || d.barMm || 760;
  const wbScale = Math.max(0.80, Math.min(1.24, wbMm / d.wbMm));
  const fwScale = Math.max(0.76, Math.min(1.28, fwIn / d.fwIn));
  const rwScale = Math.max(0.76, Math.min(1.28, rwIn / d.rwIn));
  const twScale = Math.max(0.72, Math.min(1.45, twMm / d.twMm));
  const barW = Math.max(0.58, Math.min(0.88, barMm / 1000));
  return { wbScale, fwScale, rwScale, twScale, barW };
}

// Curved arc fender hugging wheel circumference cleanly
function addArcFender(THREE, parent, cx, cy, radius, width, thickness, startAngle, endAngle, mat, partKey) {
  const steps = 16;
  const pts = [];
  for (let i = 0; i <= steps; i++) {
    const a = startAngle + (endAngle - startAngle) * (i / steps);
    pts.push([cx + Math.cos(a) * radius, cy + Math.sin(a) * radius]);
  }
  for (let i = steps; i >= 0; i--) {
    const a = startAngle + (endAngle - startAngle) * (i / steps);
    pts.push([cx + Math.cos(a) * (radius - thickness), cy + Math.sin(a) * (radius - thickness)]);
  }
  return addExtrudedProfile(THREE, parent, pts, width, 0.008, 0, mat, partKey);
}

function addCoilSpring(THREE, parent, p1, p2, coilRadius, wireRadius, turns, mat, partKey) {
  const v1 = new THREE.Vector3(p1[0], p1[1], p1[2]);
  const v2 = new THREE.Vector3(p2[0], p2[1], p2[2]);
  const dir = new THREE.Vector3().subVectors(v2, v1);
  const len = dir.length();
  if (len < 0.01) return;
  const pts = [];
  const segs = turns * 12;
  for (let i = 0; i <= segs; i++) {
    const t = i / segs;
    const ang = t * turns * Math.PI * 2;
    pts.push(new THREE.Vector3(Math.cos(ang) * coilRadius, (t - 0.5) * len, Math.sin(ang) * coilRadius));
  }
  const curve = new THREE.CatmullRomCurve3(pts);
  const geo = new THREE.TubeGeometry(curve, segs, wireRadius, 8, false);
  const mesh = new THREE.Mesh(geo, mat);
  mesh.position.copy(v1).addScaledVector(dir, 0.5);
  mesh.quaternion.setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir.normalize());
  tagMesh(mesh, partKey, mat.name);
  parent.add(mesh);
  return mesh;
}

// Realistic Piggyback Nitrogen Shock Assembly (inner shaft + coil + top/bottom eyelets + reservoir canister)
function addPiggybackShock(THREE, parent, p1, p2, mats, hasReservoir = true) {
  addTube(THREE, parent, p1, p2, 0.016, 0.016, mats.chrome, 'suspension', 12);
  addCoilSpring(THREE, parent, p1, p2, 0.044, 0.010, 7, mats.fork, 'suspension');
  // Top & bottom anodized spring perches
  const v1 = new THREE.Vector3(...p1);
  const v2 = new THREE.Vector3(...p2);
  const topCollar = v1.clone().lerp(v2, 0.12);
  const botCollar = v1.clone().lerp(v2, 0.88);
  addTube(THREE, parent, p1, [topCollar.x, topCollar.y, topCollar.z], 0.046, 0.046, mats.caliper, 'suspension', 14);
  addTube(THREE, parent, [botCollar.x, botCollar.y, botCollar.z], p2, 0.044, 0.044, mats.frame, 'suspension', 14);
  if (hasReservoir) {
    const res1 = [p1[0] + 0.058, p1[1] - 0.01, p1[2] + 0.018];
    const res2 = [p1[0] + 0.036, p1[1] - 0.14, p1[2] + 0.018];
    addTube(THREE, parent, res1, res2, 0.023, 0.023, mats.fork, 'suspension', 14);
    addTube(THREE, parent, p1, res1, 0.014, 0.014, mats.frame, 'suspension', 10);
  }
}

// ============================================================================
// REALISTIC FACTORY WHEEL (BRANDED SIDEWALLS + SCULPTED TREAD + FLOATING ROTOR + 4-PISTON CALIPER)
// ============================================================================
function buildWheel(THREE, opts, mats) {
  const {
    cx, cy, cz = 0, radius, tireTube, tireWidthMult = 1.0,
    style = 'SPOKE', // 'SPOKE' | 'MAG_Y' | 'SOLID_DISC' | 'HUB_MOTOR' | 'FAT_SPOKE'
    hasKnobs = true, hasRotor = true, isRear = false, partKey = 'brakes',
  } = opts;

  const pivot = new THREE.Group();
  pivot.position.set(cx, cy, cz);
  pivot.userData.isSpinWheel = true;
  pivot.userData.partKey = partKey;

  const tireMajor = Math.max(0.08, radius - tireTube);
  const tireMat = mats.tire;

  // High-poly rounded tire carcass (32x64 segments — zero faceting close-up)
  const tireGeo = new THREE.TorusGeometry(tireMajor, tireTube, 32, 64);
  tireGeo.scale(1, 1, tireWidthMult);
  const tireMesh = new THREE.Mesh(tireGeo, tireMat);
  tagMesh(tireMesh, partKey, 'tire_rubber', 'tire');
  pivot.add(tireMesh);

  // Branded Tire Sidewall Rings (Left + Right)
  const halfSideZ = tireTube * tireWidthMult * 0.94;
  const swGeo = new THREE.PlaneGeometry(radius * 1.94, radius * 1.94);
  const swL = new THREE.Mesh(swGeo, mats.tireSidewall);
  swL.position.z = halfSideZ;
  tagMesh(swL, partKey, 'tire_sidewall', 'tire_sidewall_L');
  pivot.add(swL);
  const swR = new THREE.Mesh(swGeo, mats.tireSidewall);
  swR.position.z = -halfSideZ;
  swR.rotation.y = Math.PI;
  tagMesh(swR, partKey, 'tire_sidewall', 'tire_sidewall_R');
  pivot.add(swR);

  // Sculpted 3D knobby or deep-siped tread blocks around outer circumference
  if (hasKnobs) {
    const lugCount = radius > 0.36 ? 38 : 28;
    const lugW = tireTube * 0.40;
    const lugH = tireTube * 0.22;
    const lugD = tireTube * tireWidthMult * 1.48;
    const centerGeo = new THREE.BoxGeometry(lugW, lugH, lugD * 0.54);
    const sideGeo = new THREE.BoxGeometry(lugW * 0.84, lugH * 0.92, lugD * 0.30);
    for (let i = 0; i < lugCount; i++) {
      const a = (i / lugCount) * Math.PI * 2;
      const rr = radius + lugH * 0.20;
      const cLug = new THREE.Mesh(centerGeo, tireMat);
      cLug.position.set(Math.cos(a) * rr, Math.sin(a) * rr, 0);
      cLug.rotation.z = a + Math.PI * 0.5;
      tagMesh(cLug, partKey, 'tire_rubber');
      pivot.add(cLug);

      const aSide = a + (Math.PI / lugCount);
      for (const s of [-1, 1]) {
        const sLug = new THREE.Mesh(sideGeo, tireMat);
        sLug.position.set(Math.cos(aSide) * (rr - lugH * 0.14), Math.sin(aSide) * (rr - lugH * 0.14), s * lugD * 0.34);
        sLug.rotation.z = aSide + Math.PI * 0.5;
        sLug.rotation.x = s * 0.22;
        tagMesh(sLug, partKey, 'tire_rubber');
        pivot.add(sLug);
      }
    }
  }

  // Deep-dish Alloy Rim Hoop (64 radial segments) + Machined Bead Lip + Valve Stem
  const rimR = Math.max(0.06, tireMajor - tireTube * 0.44);
  const rimW = tireTube * tireWidthMult * 1.15;
  const rimGeo = new THREE.TorusGeometry(rimR, tireTube * 0.21, 24, 64);
  rimGeo.scale(1, 1, Math.max(0.9, tireWidthMult * 0.85));
  const rimMesh = new THREE.Mesh(rimGeo, mats.rim);
  tagMesh(rimMesh, partKey, 'rim_disc', 'rim');
  pivot.add(rimMesh);

  // Subtle rim pinstripe accent ring on sport/racing rims
  if (style === 'MAG_Y' || style === 'HUB_MOTOR') {
    for (const s of [-1, 1]) {
      const lipGeo = new THREE.TorusGeometry(rimR * 1.03, 0.005, 12, 56);
      const lip = new THREE.Mesh(lipGeo, mats.fork);
      lip.position.z = s * rimW * 0.34;
      tagMesh(lip, partKey, 'fork_anodized');
      pivot.add(lip);
    }
  }

  // Valve stem + anodized cap
  const valve = new THREE.Mesh(new THREE.CylinderGeometry(0.0055, 0.0055, 0.036, 12), mats.chrome);
  valve.position.set(0, rimR - 0.022, 0);
  tagMesh(valve, partKey, 'chrome');
  pivot.add(valve);

  // Center Wheel Hub / Direct-Drive Motor Drum (48 segments)
  const hubR = style === 'HUB_MOTOR' ? rimR * 0.78 : (style === 'SOLID_DISC' ? rimR * 0.96 : rimR * 0.24);
  const hubW = Math.max(0.095, rimW * 0.90);
  const hubMat = style === 'HUB_MOTOR' ? mats.motor : (style === 'SOLID_DISC' ? mats.rim : mats.frame);
  const hub = new THREE.Mesh(new THREE.CylinderGeometry(hubR, hubR, hubW, 48), hubMat);
  hub.rotation.x = Math.PI / 2;
  tagMesh(hub, style === 'HUB_MOTOR' ? 'motor' : partKey, hubMat.name, 'wheel_hub');
  pivot.add(hub);

  // Hub motor split-rim perimeter bolts & radial stator cooling ribs
  if (style === 'HUB_MOTOR') {
    const boltRingR = hubR * 0.84;
    const bGeo = new THREE.CylinderGeometry(0.008, 0.008, hubW + 0.014, 12);
    for (let i = 0; i < 10; i++) {
      const a = (i / 10) * Math.PI * 2;
      const b = new THREE.Mesh(bGeo, mats.chrome);
      b.rotation.x = Math.PI / 2;
      b.position.set(Math.cos(a) * boltRingR, Math.sin(a) * boltRingR, 0);
      tagMesh(b, 'motor', 'chrome');
      pivot.add(b);
    }
  }

  // Axle bolt caps
  const axle = new THREE.Mesh(new THREE.CylinderGeometry(0.020, 0.020, hubW + 0.058, 24), mats.chrome);
  axle.rotation.x = Math.PI / 2;
  tagMesh(axle, partKey, 'chrome');
  pivot.add(axle);

  // Wheel Spokes + 3D Brass/Anodized Spoke Nipples / Split-Y Forged Cast Spokes / Solid Aero Disc
  if (style === 'SPOKE' || style === 'FAT_SPOKE') {
    const spokeCount = style === 'FAT_SPOKE' ? 32 : 36;
    const spGeo = new THREE.CylinderGeometry(0.0038, 0.0038, rimR - hubR * 0.70, 8);
    const nippleGeo = new THREE.CylinderGeometry(0.0068, 0.0056, 0.022, 8);
    for (let i = 0; i < spokeCount; i++) {
      const a = (i / spokeCount) * Math.PI * 2;
      const s = i % 2 === 0 ? 1 : -1;
      const sp = new THREE.Mesh(spGeo, mats.chrome);
      const midR = (rimR + hubR * 0.70) * 0.5;
      const lace = a + s * 0.16;
      sp.position.set(Math.cos(lace) * midR, Math.sin(lace) * midR, s * hubW * 0.24);
      sp.rotation.z = lace + Math.PI * 0.5 + s * 0.12;
      sp.rotation.y = s * 0.06;
      tagMesh(sp, partKey, 'chrome');
      pivot.add(sp);
      // 3D anodized spoke nipple seated at inner rim bed
      const nip = new THREE.Mesh(nippleGeo, mats.fork);
      const nipR = rimR - 0.018;
      nip.position.set(Math.cos(a) * nipR, Math.sin(a) * nipR, s * 0.008);
      nip.rotation.z = a + Math.PI * 0.5;
      tagMesh(nip, partKey, 'fork_anodized');
      pivot.add(nip);
    }
  } else if (style === 'MAG_Y') {
    const arms = 5;
    for (let i = 0; i < arms; i++) {
      const a = (i / arms) * Math.PI * 2;
      for (const spread of [-0.14, 0.14]) {
        const sp = new THREE.Mesh(new THREE.BoxGeometry(rimR * 0.86, 0.024, 0.022), mats.rim);
        const aa = a + spread * 0.65;
        sp.position.set(Math.cos(aa) * rimR * 0.50, Math.sin(aa) * rimR * 0.50, 0);
        sp.rotation.z = a + spread;
        tagMesh(sp, partKey, 'rim_disc');
        pivot.add(sp);
      }
    }
  } else if (style === 'SOLID_DISC') {
    const bGeo = new THREE.CylinderGeometry(0.011, 0.011, hubW + 0.018, 16);
    for (let i = 0; i < 6; i++) {
      const a = (i / 6) * Math.PI * 2;
      const b = new THREE.Mesh(bGeo, mats.chrome);
      b.rotation.x = Math.PI / 2;
      b.position.set(Math.cos(a) * hubR * 0.52, Math.sin(a) * hubR * 0.52, 0);
      tagMesh(b, partKey, 'chrome');
      pivot.add(b);
    }
  }

  // High-RPM spoke/rotor motion blur overlay disc (animated in showroom.html during Dyno Sweep)
  const blurPlane = new THREE.Mesh(new THREE.PlaneGeometry(rimR * 1.92, rimR * 1.92), mats.spinBlur.clone());
  blurPlane.userData.isSpinBlur = true;
  blurPlane.userData.partKey = partKey;
  blurPlane.userData.matRole = 'spin_blur';
  blurPlane.castShadow = false;
  blurPlane.receiveShadow = false;
  pivot.add(blurPlane);

  // Cross-Drilled Floating Brake Rotor + 3D Carrier Bobbin Bolts (spins with wheel)
  if (hasRotor) {
    const rotorR = Math.min(rimR * 0.82, radius * 0.56);
    const rotorZ = hubW * 0.54 + 0.008;
    const rotorPlane = new THREE.Mesh(new THREE.PlaneGeometry(rotorR * 2, rotorR * 2), mats.rotor);
    rotorPlane.position.set(0, 0, rotorZ);
    tagMesh(rotorPlane, 'brakes', 'rotor', 'brake_rotor');
    pivot.add(rotorPlane);
    // 6 raised 3D anodized floating rotor bobbins
    const bobGeo = new THREE.CylinderGeometry(rotorR * 0.055, rotorR * 0.055, 0.010, 12);
    for (let i = 0; i < 6; i++) {
      const a = (i / 6) * Math.PI * 2 + Math.PI / 6;
      const bob = new THREE.Mesh(bobGeo, mats.fork);
      bob.rotation.x = Math.PI / 2;
      bob.position.set(Math.cos(a) * rotorR * 0.62, Math.sin(a) * rotorR * 0.62, rotorZ + 0.002);
      tagMesh(bob, 'brakes', 'fork_anodized');
      pivot.add(bob);
    }
  }

  // 3D Toothed Steel Rear Sprocket / Cassette (spins with rear wheel)
  if (isRear) {
    const sprR = Math.min(rimR * 0.62, radius * 0.42);
    const sprGeo = createToothedSprocketGeometry(THREE, sprR, 38, 0.012);
    const spr = new THREE.Mesh(sprGeo, mats.drivetrain);
    spr.position.set(0, 0, -(hubW * 0.54 + 0.012));
    tagMesh(spr, 'motor', 'drivetrain_steel', 'rear_sprocket');
    pivot.add(spr);
  }

  // Non-spinning 4-Piston CNC Radial Brake Caliper + Twin Piston Caps + Bleed Screw
  const staticGroup = new THREE.Group();
  staticGroup.position.set(cx, cy, cz);
  if (hasRotor) {
    const calR = Math.min(rimR * 0.76, radius * 0.50);
    const calAng = isRear ? 0.82 : 2.32;
    const calX = Math.cos(calAng) * calR;
    const calY = Math.sin(calAng) * calR;
    const calZ = hubW * 0.54 + 0.016;
    addRoundedBox(THREE, staticGroup, 0.092, 0.058, 0.050, 0.012, calX, calY, calZ, mats.caliper, 'brakes', calAng - 1.57);
    // Twin machined hydraulic piston caps on outer caliper face
    for (const pOff of [-0.018, 0.018]) {
      const px = calX + Math.cos(calAng - 1.57) * pOff;
      const py = calY + Math.sin(calAng - 1.57) * pOff;
      const pist = new THREE.Mesh(new THREE.CylinderGeometry(0.013, 0.013, 0.056, 16), mats.chrome);
      pist.rotation.x = Math.PI / 2;
      pist.position.set(px, py, calZ);
      tagMesh(pist, 'brakes', 'chrome');
      staticGroup.add(pist);
    }
  }

  return { pivot, staticGroup };
}

// ============================================================================
// REALISTIC PEDAL DRIVETRAIN (CRANKSET, CHAINRING, PEDALS, CHAIN, DERAILLEUR)
// ============================================================================
function buildPedalDrivetrain(THREE, parent, bbX, bbY, rearX, rearY, mats) {
  // Bottom bracket shell
  addTube(THREE, parent, [bbX, bbY, -0.06], [bbX, bbY, 0.06], 0.032, 0.032, mats.frame, 'motor', 14);
  // Chainring on right side (-Z is drive side matching rear sprocket)
  const cr = new THREE.Mesh(new THREE.CylinderGeometry(0.115, 0.115, 0.012, 26), mats.drivetrain);
  cr.rotation.x = Math.PI / 2;
  cr.position.set(bbX, bbY, -0.082);
  tagMesh(cr, 'motor', 'drivetrain_steel', 'chainring');
  parent.add(cr);
  // Inner bash guard ring
  const guard = new THREE.Mesh(new THREE.TorusGeometry(0.118, 0.008, 8, 28), mats.frame);
  guard.position.set(bbX, bbY, -0.092);
  tagMesh(guard, 'motor', 'frame');
  parent.add(guard);

  // Forged Crank Arms (180° opposite) + Platform Pedals
  addTube(THREE, parent, [bbX, bbY, -0.098], [bbX + 0.16, bbY - 0.07, -0.105], 0.014, 0.011, mats.frame, 'motor', 10);
  addRoundedBox(THREE, parent, 0.095, 0.018, 0.082, 0.005, bbX + 0.165, bbY - 0.072, -0.155, mats.frame, 'motor');
  addTube(THREE, parent, [bbX, bbY, 0.098], [bbX - 0.16, bbY + 0.07, 0.105], 0.014, 0.011, mats.frame, 'motor', 10);
  addRoundedBox(THREE, parent, 0.095, 0.018, 0.082, 0.005, bbX - 0.165, bbY + 0.072, 0.155, mats.frame, 'motor');

  // Top & bottom chain runs
  addTube(THREE, parent, [bbX, bbY + 0.105, -0.085], [rearX, rearY + 0.095, -0.085], 0.007, 0.007, mats.drivetrain, 'motor', 8);
  addTube(THREE, parent, [bbX, bbY - 0.105, -0.085], [rearX + 0.04, rearY - 0.145, -0.085], 0.007, 0.007, mats.drivetrain, 'motor', 8);

  // Rear Derailleur Cage + Jockey Pulleys
  addRoundedBox(THREE, parent, 0.046, 0.105, 0.024, 0.008, rearX + 0.035, rearY - 0.115, -0.095, mats.frame, 'motor', -0.22);
  const pulley = new THREE.Mesh(new THREE.CylinderGeometry(0.022, 0.022, 0.012, 12), mats.fork);
  pulley.rotation.x = Math.PI / 2;
  pulley.position.set(rearX + 0.042, rearY - 0.155, -0.092);
  tagMesh(pulley, 'motor', 'fork_anodized');
  parent.add(pulley);
}

// Realistic Angled Side Kickstand
function buildKickstand(THREE, parent, x, y, groundY, mats) {
  addTube(THREE, parent, [x, y, 0.09], [x - 0.08, groundY + 0.015, 0.24], 0.013, 0.010, mats.frame, 'frame', 10);
  addRoundedBox(THREE, parent, 0.048, 0.012, 0.036, 0.004, x - 0.082, groundY + 0.01, 0.245, mats.frame, 'frame');
}

// ============================================================================
// REALISTIC HANDLEBAR COCKPIT + BACKLIT TFT + BRAKE HOSES & CABLE ROUTING
// ============================================================================
function buildHandlebarCockpit(THREE, parent, x, y, width, mats, opts = {}) {
  const { rise = 0.08, sweep = -0.07, hasCrossbar = false, hasMirrors = false, cableTarget = null } = opts;
  const hw = width * 0.5;
  // CNC Billet Bar Clamp / Stem Riser
  addRoundedBox(THREE, parent, 0.068, 0.056, 0.095, 0.012, x, y, 0, mats.frame, 'cockpit');

  // Swept Tapered Aluminum Handlebars
  addCurvedTube(
    THREE,
    parent,
    [
      [x + sweep, y + rise, -hw],
      [x + sweep * 0.35, y + rise * 0.85, -hw * 0.42],
      [x, y + 0.018, 0],
      [x + sweep * 0.35, y + rise * 0.85, hw * 0.42],
      [x + sweep, y + rise, hw],
    ],
    0.0155,
    mats.frame,
    'cockpit',
    22,
    10
  );

  // MX Crossbar & Foam Bar Pad
  if (hasCrossbar) {
    addTube(THREE, parent, [x + sweep * 0.4, y + rise * 0.9, -hw * 0.46], [x + sweep * 0.4, y + rise * 0.9, hw * 0.46], 0.008, 0.008, mats.chrome, 'cockpit', 8);
    addRoundedBox(THREE, parent, 0.048, 0.048, hw * 0.56, 0.018, x + sweep * 0.4, y + rise * 0.9, 0, mats.livery, 'cockpit');
  }

  // Ergonomic Textured Grips + Brake Master Cylinders + Swept Levers + Throttle
  for (const s of [-1, 1]) {
    addTube(THREE, parent, [x + sweep * 0.72, y + rise * 0.95, s * hw * 0.68], [x + sweep, y + rise, s * (hw + 0.022)], 0.022, 0.022, mats.tire, 'cockpit', 12);
    // Bar-end cap / integrated turn signal ring
    addTube(THREE, parent, [x + sweep, y + rise, s * (hw + 0.022)], [x + sweep, y + rise, s * (hw + 0.036)], 0.021, 0.019, mats.fork, 'cockpit', 10);
    // Hydraulic brake master cylinder reservoir
    addRoundedBox(THREE, parent, 0.056, 0.034, 0.044, 0.007, x + sweep * 0.55 + 0.02, y + rise + 0.016, s * hw * 0.56, mats.frame, 'brakes');
    // Swept alloy brake lever
    addCurvedTube(
      THREE,
      parent,
      [
        [x + sweep * 0.55 + 0.038, y + rise - 0.004, s * hw * 0.56],
        [x + sweep * 0.75 + 0.058, y + rise - 0.006, s * hw * 0.74],
        [x + sweep + 0.042, y + rise - 0.006, s * hw * 0.90],
      ],
      0.0065,
      mats.chrome,
      'brakes',
      10,
      6
    );

    // Routed Black Hydraulic Brake Hoses sweeping down toward headtube/fork
    const ct = cableTarget || [x + 0.02, y - 0.34, s * 0.04];
    addCurvedTube(
      THREE,
      parent,
      [
        [x + sweep * 0.55 + 0.04, y + rise, s * hw * 0.54],
        [x + 0.08, y + rise - 0.06, s * hw * 0.32],
        [ct[0] + 0.05, (y + ct[1]) * 0.5, s * 0.09],
        [ct[0], ct[1], s * 0.04],
      ],
      0.0055,
      mats.cable,
      'brakes',
      14,
      6
    );

    if (hasMirrors) {
      addTube(THREE, parent, [x + sweep * 0.55, y + rise + 0.02, s * hw * 0.56], [x + sweep * 0.45, y + rise + 0.16, s * (hw * 0.76)], 0.007, 0.006, mats.frame, 'cockpit', 8);
      addRoundedBox(THREE, parent, 0.022, 0.072, 0.125, 0.016, x + sweep * 0.45, y + rise + 0.175, s * (hw * 0.80), mats.frame, 'cockpit', 0, 0, s * -0.25);
    }
  }

  // Beveled Color TFT/OLED Dash Cluster with Backlit Gauge Texture
  addRoundedBox(THREE, parent, 0.048, 0.086, 0.135, 0.012, x + 0.032, y + rise * 0.65 + 0.042, 0, mats.frame, 'cockpit', -0.45);
  const screen = new THREE.Mesh(new THREE.PlaneGeometry(0.118, 0.072), mats.tft);
  screen.position.set(x + 0.014, y + rise * 0.65 + 0.055, 0);
  screen.rotation.set(0, -Math.PI * 0.5, 0);
  screen.rotateX(-0.45);
  tagMesh(screen, 'cockpit', 'cockpit_tft', 'tft_display');
  parent.add(screen);
}

// Realistic Multi-Element Projector Headlight (Housing + Chrome Reflector Bowl + LED Core + Clear Glass Lens)
function buildHeadlight(THREE, parent, x, y, z, mats, style = 'RECT', size = 1.0) {
  if (style === 'ROUND') {
    const r = 0.092 * size;
    const shell = new THREE.Mesh(new THREE.CylinderGeometry(r, r * 0.82, 0.095 * size, 24), mats.frame);
    shell.rotation.z = Math.PI / 2;
    shell.position.set(x - 0.02 * size, y, z);
    tagMesh(shell, 'cockpit', 'frame', 'headlight_housing');
    parent.add(shell);
    // Chrome bezel ring
    const bezel = new THREE.Mesh(new THREE.TorusGeometry(r * 0.96, 0.009 * size, 12, 28), mats.chrome);
    bezel.rotation.y = Math.PI / 2;
    bezel.position.set(x + 0.026 * size, y, z);
    tagMesh(bezel, 'cockpit', 'chrome');
    parent.add(bezel);
    // Inner glowing DRL halo + center projector LED
    const halo = new THREE.Mesh(new THREE.TorusGeometry(r * 0.72, 0.008 * size, 10, 28), mats.headlight);
    halo.rotation.y = Math.PI / 2;
    halo.position.set(x + 0.025 * size, y, z);
    tagMesh(halo, 'cockpit', 'headlight_emissive');
    parent.add(halo);
    const core = new THREE.Mesh(new THREE.CylinderGeometry(r * 0.36, r * 0.42, 0.022 * size, 18), mats.headlight);
    core.rotation.z = Math.PI / 2;
    core.position.set(x + 0.022 * size, y, z);
    tagMesh(core, 'cockpit', 'headlight_emissive', 'headlight_lens');
    parent.add(core);
    // Clear domed glass lens
    const glass = new THREE.Mesh(new THREE.SphereGeometry(r * 0.92, 18, 12, 0, Math.PI * 2, 0, Math.PI * 0.48), mats.clearLens);
    glass.rotation.z = -Math.PI / 2;
    glass.position.set(x + 0.018 * size, y, z);
    tagMesh(glass, 'cockpit', 'clear_lens');
    parent.add(glass);
  } else if (style === 'DUAL_POD') {
    for (const s of [-1, 1]) {
      buildHeadlight(THREE, parent, x, y, z + s * 0.092 * size, mats, 'ROUND', size * 0.68);
    }
  } else {
    // Sleek MX / Street LED Bar Cowl with Twin Projectors + Clear Lens
    addRoundedBox(THREE, parent, 0.075 * size, 0.135 * size, 0.195 * size, 0.018 * size, x, y, z, mats.body, 'cockpit', -0.22);
    addRoundedBox(THREE, parent, 0.024 * size, 0.056 * size, 0.155 * size, 0.008 * size, x + 0.032 * size, y + 0.004 * size, z, mats.headlight, 'cockpit', -0.22);
    addRoundedBox(THREE, parent, 0.014 * size, 0.074 * size, 0.168 * size, 0.008 * size, x + 0.040 * size, y + 0.004 * size, z, mats.clearLens, 'cockpit', -0.22);
  }
}

// ============================================================================
// 1. EMOTO_MX_DIRT — Sur-Ron Ultra Bee/Light Bee/Storm Bee, Talaria MX4/XXX,
//    E-Ride Pro SS, Stark Varg, Altis Sigma, KTM Freeride, Rawrr Mantis
// ============================================================================
function buildEmotoMxDirt(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1380, fwIn: 19, rwIn: 19, twMm: 90, barMm: 800 });
  const ws = Number(cfg.wheelScale) || 1.0;
  const tw = Number(cfg.tireWidthScale) || 1.0;
  const ls = (Number(cfg.bodyLengthScale) || 1.0) * oem.wbScale;
  const variant = String(cfg.variant || '');
  const isStark = variant.includes('STARK');

  const frontX = 0.90 * ls;
  const rearX = -0.88 * ls;
  // Millimeter-accurate 21"/18" MX & 19"/19" Enduro wheel radii with authentic slim MX tire sidewalls!
  const rFront = 0.455 * ws * oem.fwScale;
  const rRear = 0.435 * ws * oem.rwScale;
  const wheelY = -0.26;
  const groundY = wheelY - Math.max(rFront, rRear);
  const mxFrontTube = rFront * 0.132;
  const mxRearTube = rRear * 0.148;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rFront, tireTube: mxFrontTube, tireWidthMult: 0.94 * tw * oem.twScale, style: 'SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rRear, tireTube: mxRearTube, tireWidthMult: 1.12 * tw * oem.twScale, style: 'SPOKE', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  // Forged Aluminum Perimeter Cradle Frame (Sculpted Side Spars + Headtube + Gusset)
  const headX = frontX - 0.34;
  const headY = 0.56;
  const pivotX = -0.22;
  const pivotY = -0.15;
  addTube(THREE, root, [headX, headY + 0.08, 0], [headX + 0.06, headY - 0.12, 0], 0.044, 0.044, mats.frame, 'frame', 24);
  for (const s of [-1, 1]) {
    addCurvedTube(THREE, root, [
      [headX, headY + 0.02, s * 0.055],
      [0.24, 0.34, s * 0.135],
      [-0.08, 0.16, s * 0.132],
      [pivotX, pivotY + 0.03, s * 0.118],
    ], 0.030, mats.frame, 'frame', 28, 16);
    addCurvedTube(THREE, root, [
      [headX + 0.04, headY - 0.10, s * 0.055],
      [0.34, 0.02, s * 0.105],
      [0.12, -0.25, s * 0.110],
      [pivotX, pivotY - 0.04, s * 0.110],
    ], 0.024, mats.frame, 'frame', 24, 14);
    addTube(THREE, root, [-0.08, 0.18, s * 0.115], [-0.84, 0.45, s * 0.082], 0.021, 0.017, mats.frame, 'frame', 18);
    addTube(THREE, root, [pivotX, pivotY + 0.02, s * 0.11], [-0.52, 0.28, s * 0.09], 0.017, 0.015, mats.frame, 'frame', 16);
    addTube(THREE, root, [pivotX, pivotY, s * 0.115], [rearX, wheelY, s * 0.115], 0.034, 0.024, mats.frame, 'suspension', 20);
    addTube(THREE, root, [pivotX + 0.05, pivotY + 0.04, s * 0.112], [rearX + 0.14, wheelY + 0.04, s * 0.112], 0.018, 0.014, mats.frame, 'suspension', 16);
    addRoundedBox(THREE, root, 0.052, 0.020, 0.105, 0.006, pivotX - 0.03, pivotY - 0.09, s * 0.195, mats.chrome, 'frame');
  }
  addRoundedBox(THREE, root, 0.38, 0.028, 0.18, 0.010, 0.06, -0.28, 0, mats.frame, 'frame', 0.18);

  // High-Voltage Removable Battery Pack + Ribbed Top Lid + Latch
  addRoundedBox(THREE, root, 0.30, 0.46, 0.215, 0.026, 0.14, 0.13, 0, mats.battery, 'battery', -0.26);
  addRoundedBox(THREE, root, 0.26, 0.052, 0.222, 0.014, 0.19, 0.38, 0, mats.body, 'battery', -0.26);
  // Finned Aluminum FOC Controller mounted forward of battery with physical 3D heatsink cooling fins
  addRoundedBox(THREE, root, 0.11, 0.22, 0.165, 0.014, 0.41, 0.10, 0, mats.controller, 'controller', -0.34);
  for (let fi = -3; fi <= 3; fi++) {
    addBox(THREE, root, 0.022, 0.20, 0.008, 0.455, 0.115, fi * 0.020, mats.chrome, 'controller', -0.34);
  }

  // Mid-Drive PMSM Motor + Gearbox Housing + Drive Chain + Chain Guide
  const motor = new THREE.Mesh(new THREE.CylinderGeometry(0.115, 0.115, 0.22, 24), mats.motor);
  motor.rotation.x = Math.PI / 2;
  motor.position.set(-0.04, -0.17, 0);
  tagMesh(motor, 'motor', 'motor', 'mid_drive_motor');
  root.add(motor);
  // Anodized stator end-cover
  const statorCap = new THREE.Mesh(new THREE.CylinderGeometry(0.082, 0.082, 0.235, 20), mats.fork);
  statorCap.rotation.x = Math.PI / 2;
  statorCap.position.set(-0.04, -0.17, 0);
  tagMesh(statorCap, 'motor', 'fork_anodized');
  root.add(statorCap);
  // Drive Chain & Top Chain Slider
  addTube(THREE, root, [-0.12, -0.10, -0.125], [rearX, wheelY + 0.12, -0.115], 0.009, 0.009, mats.drivetrain, 'motor', 8);
  addTube(THREE, root, [-0.12, -0.23, -0.125], [rearX, wheelY - 0.12, -0.115], 0.009, 0.009, mats.drivetrain, 'motor', 8);
  addRoundedBox(THREE, root, 0.09, 0.075, 0.032, 0.008, rearX + 0.18, wheelY - 0.12, -0.115, mats.frame, 'motor');

  // Progressive Linkage + Piggyback Nitrogen Rear Monoshock
  addPiggybackShock(THREE, root, [-0.14, 0.20, 0], [-0.38, -0.19, 0], mats, true);
  addRoundedBox(THREE, root, 0.14, 0.032, 0.055, 0.01, -0.34, -0.22, 0, mats.fork, 'suspension', 0.24);

  // USD Inverted Dual-Crown MX Front Forks + Lower Plastic Stanchion Guards
  for (const s of [-1, 1]) {
    // Upper anodized outer fork tubes
    addTube(THREE, root, [headX + 0.02, headY + 0.15, s * 0.115], [frontX - 0.14, 0.08, s * 0.115], 0.031, 0.029, mats.fork, 'suspension', 16);
    // Lower chrome slider stanchions
    addTube(THREE, root, [frontX - 0.14, 0.08, s * 0.115], [frontX, wheelY, s * 0.115], 0.022, 0.022, mats.chrome, 'suspension', 16);
    // Authentic white/body MX lower plastic fork guards wrapping front of lower sliders!
    addRoundedBox(THREE, root, 0.044, 0.30, 0.056, 0.012, frontX - 0.04, -0.05, s * 0.125, mats.body, 'suspension', -0.34);
  }
  // CNC Billet Upper & Lower Triple Clamps
  addRoundedBox(THREE, root, 0.095, 0.028, 0.275, 0.012, headX + 0.01, headY + 0.10, 0, mats.frame, 'suspension');
  addRoundedBox(THREE, root, 0.095, 0.032, 0.275, 0.012, headX + 0.08, headY - 0.12, 0, mats.frame, 'suspension');

  // Sculpted Factory MX Radiator Shrouds with Real Brand/Model Livery Decals!
  const shroudProfile = [
    [-0.12, 0.36],
    [0.14, 0.44],
    [0.44, 0.48],
    [0.52, 0.34],
    [0.34, 0.08],
    [0.06, 0.16],
  ];
  for (const s of [-1, 1]) {
    addExtrudedProfile(THREE, root, shroudProfile, 0.022, 0.008, s * 0.142, mats.livery, 'frame');
    // Rear MX side number plates
    const platePts = [
      [-0.86, 0.49],
      [-0.36, 0.39],
      [-0.30, 0.22],
      [-0.72, 0.31],
    ];
    addExtrudedProfile(THREE, root, platePts, 0.018, 0.006, s * 0.112, mats.body, 'frame');
  }

  // Sculpted Contoured MX Ribbed Gripper Seat (Curved Ergonomic Profile)
  const seatPts = [
    [-0.84, 0.51],
    [-0.44, 0.44],
    [-0.08, 0.42],
    [0.24, 0.48],
    [0.22, 0.41],
    [-0.10, 0.34],
    [-0.48, 0.37],
    [-0.86, 0.45],
  ];
  addExtrudedProfile(THREE, root, seatPts, 0.165, 0.022, 0, mats.seat, 'frame');

  // High-Mount Swept MX Front Fender + Rear Tail Fender & LED Brake Light
  const frontFenderPts = [
    [headX + 0.06, 0.43],
    [frontX - 0.10, 0.46],
    [frontX + 0.28, 0.39],
    [frontX + 0.32, 0.35],
    [frontX - 0.08, 0.41],
    [headX + 0.06, 0.38],
  ];
  addExtrudedProfile(THREE, root, frontFenderPts, 0.145, 0.012, 0, mats.body, 'frame');
  const rearFenderPts = [
    [-0.76, 0.49],
    [-1.16, 0.55],
    [-1.24, 0.50],
    [-0.82, 0.43],
  ];
  addExtrudedProfile(THREE, root, rearFenderPts, 0.135, 0.010, 0, mats.body, 'frame');
  addRoundedBox(THREE, root, 0.045, 0.028, 0.11, 0.006, -1.16, 0.50, 0, mats.taillight, 'cockpit', -0.2);

  // MX Cockpit + Crossbar Pad + Routed Brake Lines + Headlight / Number Plate
  buildHandlebarCockpit(THREE, root, headX - 0.02, headY + 0.18, 0.80, mats, {
    rise: 0.085,
    sweep: -0.07,
    hasCrossbar: true,
    cableTarget: [headX + 0.06, headY - 0.14, 0],
  });
  if (isStark) {
    // Stark Varg race number plate shroud
    addRoundedBox(THREE, root, 0.055, 0.25, 0.22, 0.022, headX + 0.13, headY + 0.05, 0, mats.livery, 'cockpit', -0.26);
  } else {
    buildHeadlight(THREE, root, headX + 0.14, headY + 0.03, 0, mats, 'RECT', 1.05);
  }
  buildKickstand(THREE, root, pivotX - 0.06, pivotY - 0.06, groundY, mats);
}

// ============================================================================
// 2. EMOTO_STEALTH_MONOCOQUE — Stealth Bomber B-52, Cake Kalk, Volcon Grunt
// ============================================================================
function buildEmotoStealthMonocoque(THREE, root, cfg, mats, info) {
  const ws = Number(cfg.wheelScale) || 1.0;
  const tw = Number(cfg.tireWidthScale) || 1.0;
  const ls = Number(cfg.bodyLengthScale) || 1.0;
  const variant = String(cfg.variant || '');
  const isCake = variant.includes('CAKE');
  const isVolcon = variant.includes('VOLCON');

  const frontX = 0.90 * ls;
  const rearX = -0.88 * ls;
  const rFront = (isVolcon ? 0.43 : 0.44) * ws;
  const rRear = (isVolcon ? 0.43 : 0.43) * ws;
  const wheelY = -0.27;
  const groundY = wheelY - rFront;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rFront, tireTube: isVolcon ? 0.145 : 0.088, tireWidthMult: isVolcon ? 1.55 : 1.05 * tw, style: isVolcon ? 'MAG_Y' : 'SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rRear, tireTube: isVolcon ? 0.145 : 0.095, tireWidthMult: isVolcon ? 1.65 : 1.18 * tw, style: isCake ? 'SPOKE' : 'HUB_MOTOR', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.34;
  const headY = 0.50;

  if (isCake) {
    // Cake Kalk Swedish minimalist extruded aluminum beam frame
    addRoundedBox(THREE, root, 1.05, 0.14, 0.15, 0.022, 0.08, 0.34, 0, mats.frame, 'frame', 0.14);
    addRoundedBox(THREE, root, 0.56, 0.42, 0.21, 0.024, 0.04, 0.04, 0, mats.battery, 'battery', 0.06);
    for (const s of [-1, 1]) {
      addRoundedBox(THREE, root, 0.50, 0.36, 0.022, 0.012, 0.04, 0.06, s * 0.118, mats.livery, 'frame', 0.06);
    }
    addRoundedBox(THREE, root, 0.62, 0.085, 0.14, 0.022, -0.44, 0.42, 0, mats.seat, 'frame', -0.05);
  } else {
    // Stealth B-52 / Volcon Armored Monocoque Box Body with Livery Side Panels
    const monoPts = [
      [-0.42, 0.28],
      [0.44, 0.48],
      [0.54, 0.34],
      [0.34, -0.22],
      [-0.24, -0.24],
    ];
    addExtrudedProfile(THREE, root, monoPts, 0.22, 0.024, 0, mats.body, 'battery');
    for (const s of [-1, 1]) {
      addExtrudedProfile(THREE, root, [
        [-0.34, 0.24],
        [0.40, 0.42],
        [0.46, 0.30],
        [0.28, -0.14],
        [-0.18, -0.16],
      ], 0.02, 0.008, s * 0.118, mats.livery, 'frame');
    }
    addRoundedBox(THREE, root, 0.68, 0.11, 0.19, 0.032, -0.34, 0.40, 0, mats.seat, 'frame', 0.08);
  }

  // Heavy-Duty Dual Swingarm + Piggyback Shock
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.22, -0.16, s * 0.125], [rearX, wheelY, s * 0.125], 0.032, 0.024, mats.frame, 'suspension', 12);
    addTube(THREE, root, [headX + 0.02, headY + 0.15, s * 0.12], [frontX, wheelY, s * 0.12], 0.032, 0.023, mats.fork, 'suspension', 16);
  }
  addPiggybackShock(THREE, root, [-0.16, 0.18, 0], [-0.46, -0.20, 0], mats, true);

  // Stealth B-52 keeps functional bicycle pedals + chainring!
  if (!isCake && !isVolcon) {
    buildPedalDrivetrain(THREE, root, -0.16, -0.22, rearX, wheelY, mats);
  }

  addArcFender(THREE, root, frontX, wheelY, rFront + 0.045, 0.16 * tw, 0.018, 0.9, 2.2, mats.body, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rRear + 0.045, 0.17 * tw, 0.018, 0.8, 2.3, mats.body, 'frame');
  addRoundedBox(THREE, root, 0.04, 0.03, 0.11, 0.006, rearX - 0.12, 0.34, 0, mats.taillight, 'cockpit');

  buildHandlebarCockpit(THREE, root, headX - 0.02, headY + 0.17, 0.78, mats, {
    rise: 0.075,
    sweep: -0.07,
    hasCrossbar: !isCake,
    cableTarget: [headX + 0.04, headY - 0.12, 0],
  });
  buildHeadlight(THREE, root, headX + 0.14, headY + 0.02, 0, mats, cfg.hasRoundHeadlight ? 'ROUND' : 'RECT', 1.05);
  buildKickstand(THREE, root, -0.24, -0.20, groundY, mats);
}

// ============================================================================
// 3. EMOTO_STREET_NAKED — Zero FXE/DSR-X, LiveWire Del Mar, Energica, Sondors, Ryvid
// ============================================================================
function buildEmotoStreetNaked(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1420, fwIn: 17, rwIn: 17, twMm: 120, barMm: 780 });
  const ws = Number(cfg.wheelScale) || 1.0;
  const tw = (Number(cfg.tireWidthScale) || 1.0) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.0) * oem.wbScale;
  const isHollow = !!cfg.hasHollowFrame;

  const frontX = 0.88 * ls;
  const rearX = -0.88 * ls;
  const rFront = 0.415 * ws * oem.fwScale;
  const rRear = 0.415 * ws * oem.rwScale;
  const wheelY = -0.28;
  const groundY = wheelY - rFront;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rFront, tireTube: rFront * 0.21, tireWidthMult: 1.22 * tw, style: 'MAG_Y', hasKnobs: false, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rRear, tireTube: rRear * 0.23, tireWidthMult: 1.50 * tw, style: 'MAG_Y', hasKnobs: false, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.34;
  const headY = 0.48;

  // Sculpted Motorcycle Tank Fairing with Brand Livery + Trellis / Cast Frame
  const tankPts = [
    [-0.12, 0.36],
    [0.18, 0.53],
    [0.48, 0.50],
    [0.54, 0.34],
    [0.24, 0.22],
    [-0.08, 0.24],
  ];
  addExtrudedProfile(THREE, root, tankPts, 0.30, 0.036, 0, mats.body, 'frame');
  for (const s of [-1, 1]) {
    addExtrudedProfile(THREE, root, [
      [-0.04, 0.34],
      [0.20, 0.47],
      [0.44, 0.45],
      [0.46, 0.34],
      [0.20, 0.26],
    ], 0.018, 0.008, s * 0.165, mats.livery, 'frame');
  }

  // Main Chassis & Battery Core (Hollow opening for Sondors Metacycle!)
  if (isHollow) {
    for (const s of [-1, 1]) {
      addTube(THREE, root, [headX, headY - 0.04, s * 0.08], [-0.28, 0.24, s * 0.08], 0.042, 0.036, mats.frame, 'frame', 14);
      addTube(THREE, root, [headX + 0.02, headY - 0.12, s * 0.08], [0.22, -0.24, s * 0.08], 0.034, 0.034, mats.frame, 'frame', 14);
      addTube(THREE, root, [0.22, -0.24, s * 0.08], [-0.22, -0.22, s * 0.08], 0.036, 0.036, mats.frame, 'frame', 14);
    }
    addRoundedBox(THREE, root, 0.42, 0.18, 0.20, 0.02, 0.02, -0.17, 0, mats.battery, 'battery');
  } else {
    // Ribbed Finned Aluminum High-Voltage Monolith Battery Pack
    addRoundedBox(THREE, root, 0.62, 0.46, 0.29, 0.028, 0.10, 0.02, 0, mats.battery, 'battery', -0.06);
    addRoundedBox(THREE, root, 0.28, 0.16, 0.24, 0.016, 0.34, -0.20, 0, mats.controller, 'controller', 0.20);
    for (const s of [-1, 1]) {
      addTube(THREE, root, [headX, headY - 0.02, s * 0.13], [-0.22, 0.26, s * 0.12], 0.026, 0.022, mats.frame, 'frame', 12);
      addTube(THREE, root, [headX + 0.02, headY - 0.14, s * 0.14], [-0.20, -0.18, s * 0.13], 0.024, 0.022, mats.frame, 'frame', 12);
    }
  }

  // Cast Moto Swingarm + Belt Drive + Monoshock
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.22, -0.18, s * 0.145], [rearX, wheelY, s * 0.145], 0.040, 0.028, mats.frame, 'suspension', 14);
    addRoundedBox(THREE, root, 0.048, 0.018, 0.095, 0.005, -0.26, -0.26, s * 0.22, mats.chrome, 'frame');
  }
  addPiggybackShock(THREE, root, [-0.16, 0.16, 0], [-0.46, -0.20, 0], mats, true);

  // USD Sport Inverted Forks + Triple Clamps + Sport Hugger Fender
  for (const s of [-1, 1]) {
    addTube(THREE, root, [headX + 0.02, headY + 0.12, s * 0.125], [frontX - 0.12, 0.04, s * 0.125], 0.032, 0.030, mats.fork, 'suspension', 16);
    addTube(THREE, root, [frontX - 0.12, 0.04, s * 0.125], [frontX, wheelY, s * 0.125], 0.024, 0.024, mats.chrome, 'suspension', 16);
  }
  addRoundedBox(THREE, root, 0.09, 0.026, 0.28, 0.010, headX + 0.02, headY + 0.08, 0, mats.frame, 'suspension');
  addArcFender(THREE, root, frontX, wheelY, rFront + 0.026, 0.17 * tw, 0.016, 0.95, 2.15, mats.body, 'frame');

  // Sculpted Two-Level Rider + Passenger Saddle & Tail Cowl
  const seatPts = [
    [-0.92, 0.44],
    [-0.56, 0.40],
    [-0.36, 0.28],
    [-0.04, 0.28],
    [-0.04, 0.22],
    [-0.58, 0.30],
    [-0.94, 0.37],
  ];
  addExtrudedProfile(THREE, root, seatPts, 0.24, 0.026, 0, mats.seat, 'frame');
  // Tail-tidy license plate bracket + LED tailbar
  addRoundedBox(THREE, root, 0.04, 0.032, 0.15, 0.006, -0.96, 0.41, 0, mats.taillight, 'cockpit');
  addTube(THREE, root, [-0.92, 0.36, 0], [-1.06, 0.14, 0], 0.012, 0.010, mats.frame, 'frame', 8);
  addRoundedBox(THREE, root, 0.015, 0.11, 0.14, 0.005, -1.07, 0.13, 0, mats.chrome, 'frame', 0.32);

  if (cfg.hasWindscreen) {
    addRoundedBox(THREE, root, 0.024, 0.34, 0.29, 0.02, headX + 0.14, headY + 0.28, 0, mats.windscreen, 'cockpit', -0.45);
  }
  if (cfg.hasRearRack) {
    for (const s of [-1, 1]) {
      addRoundedBox(THREE, root, 0.36, 0.24, 0.12, 0.02, -0.74, 0.14, s * 0.24, mats.frame, 'frame');
    }
  }

  buildHandlebarCockpit(THREE, root, headX - 0.02, headY + 0.14, 0.78, mats, {
    rise: 0.05,
    sweep: -0.09,
    hasMirrors: true,
    cableTarget: [headX + 0.04, headY - 0.12, 0],
  });
  buildHeadlight(THREE, root, headX + 0.16, headY - 0.02, 0, mats, cfg.hasRoundHeadlight ? 'ROUND' : 'RECT', 1.12);
  buildKickstand(THREE, root, -0.20, -0.22, groundY, mats);
}

// ============================================================================
// 4. EMOTO_MAXI_SCOOTER — BMW CE 04 Futuristic Urban Slab Maxi-Scooter
// ============================================================================
function buildEmotoMaxiScooter(THREE, root, cfg, mats, info) {
  const ws = Number(cfg.wheelScale) || 0.90;
  const tw = Number(cfg.tireWidthScale) || 1.18;
  const ls = Number(cfg.bodyLengthScale) || 1.12;

  const frontX = 0.92 * ls;
  const rearX = -0.88 * ls;
  const rWheel = 0.36 * ws;
  const wheelY = -0.34;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: 0.088, tireWidthMult: 1.25 * tw, style: 'SOLID_DISC', hasKnobs: false, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: 0.095, tireWidthMult: 1.48 * tw, style: 'SOLID_DISC', hasKnobs: false, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  // Iconic Elongated Low-Slung Slab Body + Underfloor Flat Battery Pack
  addRoundedBox(THREE, root, 1.38, 0.22, 0.36, 0.028, 0.02, -0.24, 0, mats.battery, 'battery');
  const fairingPts = [
    [-0.18, 0.12],
    [0.52, 0.56],
    [0.84, 0.44],
    [0.72, -0.14],
    [-0.22, -0.18],
  ];
  addExtrudedProfile(THREE, root, fairingPts, 0.34, 0.024, 0, mats.body, 'frame');
  for (const s of [-1, 1]) {
    addExtrudedProfile(THREE, root, [
      [-0.10, 0.08],
      [0.48, 0.48],
      [0.74, 0.38],
      [0.64, -0.06],
      [-0.12, -0.10],
    ], 0.02, 0.008, s * 0.18, mats.livery, 'frame');
  }
  // Floating Flat Plank Bench Seat with Orange Backrest Bolster
  addRoundedBox(THREE, root, 1.08, 0.11, 0.28, 0.024, -0.38, 0.22, 0, mats.seat, 'frame', 0.02);
  addRoundedBox(THREE, root, 0.16, 0.075, 0.26, 0.016, -0.30, 0.29, 0, mats.fork, 'frame', 0.22);

  // Single-Sided Rear Swingarm + Translucent Belt Guard + Exposed Shock
  addTube(THREE, root, [-0.24, -0.24, -0.14], [rearX, wheelY, -0.14], 0.045, 0.036, mats.frame, 'suspension', 14);
  addPiggybackShock(THREE, root, [-0.46, 0.08, 0.12], [rearX + 0.16, wheelY + 0.06, 0.12], mats, false);
  // Front Telescopic Forks
  for (const s of [-1, 1]) {
    addTube(THREE, root, [0.56, 0.46, s * 0.11], [frontX, wheelY, s * 0.11], 0.028, 0.024, mats.chrome, 'suspension', 14);
  }
  // Signature Translucent Orange Aero Wind Deflector + 10.25" Wide TFT Display
  addRoundedBox(THREE, root, 0.022, 0.24, 0.30, 0.014, 0.72, 0.64, 0, mats.orangeGlass, 'cockpit', -0.68);
  buildHandlebarCockpit(THREE, root, 0.54, 0.56, 0.74, mats, { rise: 0.04, sweep: -0.10, hasMirrors: true, cableTarget: [0.58, 0.32, 0] });
  buildHeadlight(THREE, root, 0.84, 0.38, 0, mats, 'RECT', 1.1);
  addRoundedBox(THREE, root, 0.04, 0.035, 0.18, 0.008, -0.92, 0.20, 0, mats.taillight, 'cockpit');
}

// ============================================================================
// 5. EBIKE_SCRAMBLER_MOPED — Super73-RX/S2, Onyx RCR, Juiced, Grizzly, Revv 1, Zooz
// ============================================================================
function buildEbikeScramblerMoped(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1210, fwIn: 20, rwIn: 20, twMm: 110, barMm: 740 });
  const ws = (Number(cfg.wheelScale) || 0.96) * oem.fwScale;
  const tw = (Number(cfg.tireWidthScale) || 1.26) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.0) * oem.wbScale;
  const isOnyx = !!cfg.hasWoodTank || String(cfg.variant || '').includes('ONYX');
  const isZooz = String(cfg.variant || '').includes('ZOOZ');

  const frontX = 0.82 * ls;
  const rearX = -0.82 * ls;
  const rWheel = 0.39 * ws;
  const wheelY = -0.30;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.25, tireWidthMult: 1.10 * tw, style: 'FAT_SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.26, tireWidthMult: 1.14 * tw, style: 'HUB_MOTOR', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.28;
  const headY = 0.44;
  const bbX = -0.10;
  const bbY = -0.28;

  // Classic Tubular Scrambler / Cafe Racer Double-Cradle Frame
  addTube(THREE, root, [headX, headY + 0.08, 0], [headX + 0.05, headY - 0.10, 0], 0.036, 0.036, mats.frame, 'frame', 16);
  for (const s of [-1, 1]) {
    // Horizontal top tube + sweeping rear sub-hoop
    addTube(THREE, root, [headX, headY + 0.03, s * 0.055], [-0.08, 0.36, s * 0.068], 0.024, 0.024, mats.frame, 'frame', 12);
    addTube(THREE, root, [-0.08, 0.36, s * 0.068], [-0.84, 0.30, s * 0.072], 0.022, 0.020, mats.frame, 'frame', 12);
    // Steep downtube to bottom bracket
    addTube(THREE, root, [headX + 0.03, headY - 0.08, s * 0.050], [bbX, bbY + 0.02, s * 0.068], 0.025, 0.025, mats.frame, 'frame', 12);
    // Seat stays / swingarm
    addTube(THREE, root, [bbX, bbY + 0.02, s * 0.088], [rearX, wheelY, s * 0.108], 0.022, 0.019, mats.frame, 'suspension', 12);
    addTube(THREE, root, [-0.12, 0.32, s * 0.075], [bbX, bbY + 0.02, s * 0.075], 0.020, 0.020, mats.frame, 'frame', 12);
    // Inverted Dual-Crown Moto Forks
    addTube(THREE, root, [headX + 0.01, headY + 0.14, s * 0.105], [frontX - 0.09, 0.02, s * 0.105], 0.028, 0.026, isZooz ? mats.chrome : mats.fork, 'suspension', 14);
    addTube(THREE, root, [frontX - 0.09, 0.02, s * 0.105], [frontX, wheelY, s * 0.105], 0.021, 0.021, mats.chrome, 'suspension', 14);
  }
  // Rear U-hoop behind banana seat
  addCurvedTube(THREE, root, [
    [-0.82, 0.30, -0.072],
    [-0.92, 0.30, 0],
    [-0.82, 0.30, 0.072],
  ], 0.020, mats.frame, 'frame', 12, 10);

  // Rear Suspension (Twin Cafe Shocks on Onyx/Juiced, or Central Piggyback on Super73-RX)
  if (isOnyx) {
    for (const s of [-1, 1]) {
      addCoilSpring(THREE, root, [-0.58, 0.28, s * 0.105], [rearX + 0.04, wheelY + 0.06, s * 0.115], 0.032, 0.008, 7, mats.fork, 'suspension');
      addTube(THREE, root, [-0.58, 0.28, s * 0.105], [rearX + 0.04, wheelY + 0.06, s * 0.115], 0.012, 0.012, mats.chrome, 'suspension', 10);
    }
    // Signature Onyx RCR Polished Walnut Wood Top Cover + Perforated Side Enclosure!
    addRoundedBox(THREE, root, 0.62, 0.32, 0.21, 0.022, 0.16, 0.16, 0, mats.battery, 'battery', 0.06);
    addRoundedBox(THREE, root, 0.66, 0.056, 0.23, 0.018, 0.16, 0.35, 0, mats.wood, 'frame', 0.06);
    for (const s of [-1, 1]) {
      addRoundedBox(THREE, root, 0.56, 0.26, 0.018, 0.012, 0.16, 0.16, s * 0.112, mats.livery, 'frame', 0.06);
    }
  } else {
    addPiggybackShock(THREE, root, [-0.18, 0.26, 0], [-0.48, -0.22, 0], mats, true);
    // Super73 Iconic Sculpted Moto-Tank Battery Mounted on Top Tube + Brand Livery
    addRoundedBox(THREE, root, 0.46, 0.175, 0.165, 0.042, 0.20, 0.42, 0, mats.battery, 'battery', 0.15);
    for (const s of [-1, 1]) {
      addRoundedBox(THREE, root, 0.38, 0.125, 0.016, 0.022, 0.20, 0.42, s * 0.088, mats.livery, 'battery', 0.15);
    }
  }

  // Thick Ribbed Quilted Banana Moped Saddle
  addRoundedBox(THREE, root, 0.72, 0.115, 0.215, 0.036, -0.46, 0.39, 0, mats.seat, 'frame', 0.04);

  // Full Functional Pedal Drivetrain + Kickstand
  buildPedalDrivetrain(THREE, root, bbX, bbY, rearX, wheelY, mats);
  buildKickstand(THREE, root, -0.34, -0.26, groundY, mats);

  // Curved Moto Fenders + Oversized Round Cafe Halo Headlight + Tail Bar
  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.028, 0.16 * tw, 0.015, 1.0, 2.2, mats.body, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.028, 0.16 * tw, 0.015, 0.9, 2.3, mats.body, 'frame');
  addRoundedBox(THREE, root, 0.038, 0.028, 0.12, 0.008, -0.92, 0.30, 0, mats.taillight, 'cockpit');

  buildHandlebarCockpit(THREE, root, headX - 0.02, headY + 0.17, 0.74, mats, {
    rise: 0.13,
    sweep: -0.09,
    hasCrossbar: true,
    cableTarget: [headX + 0.03, headY - 0.12, 0],
  });
  buildHeadlight(THREE, root, headX + 0.14, headY + 0.04, 0, mats, 'ROUND', 1.24);
}

// ============================================================================
// 6. EBIKE_FAT_ALLTERRAIN — Aventon Aventure.2 (26x4.0 Fat Tire All-Terrain)
// ============================================================================
function buildEbikeFatAllTerrain(THREE, root, cfg, mats, info) {
  const ws = Number(cfg.wheelScale) || 1.06;
  const tw = Number(cfg.tireWidthScale) || 1.30;
  const ls = Number(cfg.bodyLengthScale) || 1.04;

  const frontX = 0.86 * ls;
  const rearX = -0.84 * ls;
  const rWheel = 0.43 * ws;
  const wheelY = -0.26;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: 0.102, tireWidthMult: 1.18 * tw, style: 'FAT_SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: 0.102, tireWidthMult: 1.20 * tw, style: 'HUB_MOTOR', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.30;
  const headY = 0.48;
  const bbX = -0.10;
  const bbY = -0.26;
  const seatTopX = -0.34;
  const seatTopY = 0.40;

  // Hydroformed Diamond Alloy Frame with Flush Integrated Branded Downtube Battery!
  addTube(THREE, root, [headX, headY + 0.06, 0], [headX + 0.05, headY - 0.12, 0], 0.038, 0.038, mats.body, 'frame', 16);
  // Sloping Hydroformed Top Tube
  addTube(THREE, root, [headX, headY + 0.01, 0], [seatTopX, seatTopY, 0], 0.030, 0.026, mats.body, 'frame', 14);
  // Chunky Integrated Battery Downtube with Brand Wordmark on Sides
  const dtMidX = (headX + 0.04 + bbX) * 0.5;
  const dtMidY = (headY - 0.08 + bbY + 0.04) * 0.5;
  const dtAng = Math.atan2(headY - 0.08 - (bbY + 0.04), headX + 0.04 - bbX);
  const dtLen = Math.hypot(headX + 0.04 - bbX, headY - 0.08 - (bbY + 0.04));
  addRoundedBox(THREE, root, dtLen, 0.125, 0.098, 0.022, dtMidX, dtMidY, 0, mats.body, 'battery', dtAng);
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, dtLen * 0.84, 0.092, 0.014, 0.012, dtMidX, dtMidY, s * 0.050, mats.tubeLivery, 'battery', dtAng);
  }
  // Seat Tube + Seatpost + Contoured Ergonomic Saddle
  addTube(THREE, root, [bbX, bbY, 0], [seatTopX, seatTopY + 0.05, 0], 0.028, 0.026, mats.body, 'frame', 14);
  addTube(THREE, root, [seatTopX, seatTopY + 0.04, 0], [seatTopX - 0.07, seatTopY + 0.24, 0], 0.019, 0.019, mats.frame, 'frame', 12);
  addRoundedBox(THREE, root, 0.28, 0.065, 0.165, 0.024, seatTopX - 0.09, seatTopY + 0.26, 0, mats.seat, 'frame', 0.04);

  // Rear Triangle (Seatstays + Chainstays)
  for (const s of [-1, 1]) {
    addTube(THREE, root, [seatTopX, seatTopY - 0.02, s * 0.04], [rearX, wheelY, s * 0.105], 0.016, 0.014, mats.body, 'frame', 10);
    addTube(THREE, root, [bbX, bbY, s * 0.055], [rearX, wheelY, s * 0.105], 0.020, 0.016, mats.body, 'frame', 10);
  }

  // Front Suspension Fork + Crown + Horseshoe Brake Arch!
  for (const s of [-1, 1]) {
    addTube(THREE, root, [headX + 0.04, headY - 0.12, s * 0.095], [frontX - 0.10, 0.02, s * 0.095], 0.021, 0.021, mats.chrome, 'suspension', 14);
    addTube(THREE, root, [frontX - 0.10, 0.02, s * 0.095], [frontX, wheelY, s * 0.095], 0.028, 0.025, mats.frame, 'suspension', 14);
  }
  addRoundedBox(THREE, root, 0.06, 0.032, 0.22, 0.010, headX + 0.04, headY - 0.12, 0, mats.frame, 'suspension');
  // Fork lower arch bridge
  addCurvedTube(THREE, root, [
    [frontX - 0.09, 0.04, -0.095],
    [frontX - 0.06, 0.12, 0],
    [frontX - 0.09, 0.04, 0.095],
  ], 0.014, mats.frame, 'suspension', 12, 8);

  // Full-Coverage Metal Fat Fenders + Heavy-Duty Rear Cargo Rack + Tail LEDs
  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.026, 0.155 * tw, 0.014, 0.6, 2.5, mats.frame, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.026, 0.155 * tw, 0.014, 0.5, 2.6, mats.frame, 'frame');
  if (cfg.hasRearRack !== false) {
    addRoundedBox(THREE, root, 0.44, 0.024, 0.19, 0.008, rearX - 0.02, 0.25, 0, mats.frame, 'frame');
    for (const s of [-1, 1]) {
      addTube(THREE, root, [rearX - 0.18, 0.24, s * 0.085], [rearX, wheelY + 0.03, s * 0.105], 0.010, 0.010, mats.frame, 'frame', 8);
      addTube(THREE, root, [rearX + 0.16, 0.24, s * 0.085], [seatTopX, seatTopY - 0.08, s * 0.05], 0.010, 0.010, mats.frame, 'frame', 8);
      addRoundedBox(THREE, root, 0.028, 0.042, 0.022, 0.006, rearX - 0.14, 0.15, s * 0.095, mats.taillight, 'cockpit');
    }
  }

  buildPedalDrivetrain(THREE, root, bbX, bbY, rearX, wheelY, mats);
  buildKickstand(THREE, root, -0.42, -0.24, groundY, mats);
  buildHandlebarCockpit(THREE, root, headX - 0.03, headY + 0.18, 0.74, mats, {
    rise: 0.06,
    sweep: -0.09,
    cableTarget: [headX + 0.02, headY - 0.04, 0],
  });
  buildHeadlight(THREE, root, headX + 0.11, headY + 0.04, 0, mats, 'ROUND', 0.85);
}

// ============================================================================
// 7. EBIKE_MOUNTAIN_FULLSUSP — Specialized Turbo Levo, Santa Cruz Bullit, Trek Rail, Yeti 160E
// ============================================================================
function buildEbikeMountainFullSusp(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1265, fwIn: 29, rwIn: 27.5, twMm: 64, barMm: 800 });
  const ws = Number(cfg.wheelScale) || 1.06;
  const tw = (Number(cfg.tireWidthScale) || 0.88) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.03) * oem.wbScale;

  const frontX = 0.88 * ls;
  const rearX = -0.84 * ls;
  const rFront = 0.44 * ws * oem.fwScale;
  const rRear = 0.425 * ws * oem.rwScale;
  const wheelY = -0.25;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rFront, tireTube: rFront * 0.155, tireWidthMult: 0.94 * tw, style: 'SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rRear, tireTube: rRear * 0.165, tireWidthMult: 1.00 * tw, style: 'SPOKE', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.34;
  const headY = 0.48;
  const bbX = -0.08;
  const bbY = -0.27;
  const seatTopX = -0.32;
  const seatTopY = 0.38;

  // Sculpted Carbon Enduro Front Triangle + Flush Downtube Battery with Brand Graphics
  addTube(THREE, root, [headX, headY + 0.05, 0], [headX + 0.06, headY - 0.11, 0], 0.036, 0.036, mats.body, 'frame', 16);
  addCurvedTube(THREE, root, [
    [headX, headY + 0.01, 0],
    [0.14, 0.41, 0],
    [seatTopX, seatTopY - 0.02, 0],
  ], 0.028, mats.body, 'frame', 16, 12);

  const dtMidX = (headX + 0.04 + bbX) * 0.5;
  const dtMidY = (headY - 0.08 + bbY + 0.04) * 0.5;
  const dtAng = Math.atan2(headY - 0.08 - (bbY + 0.04), headX + 0.04 - bbX);
  const dtLen = Math.hypot(headX + 0.04 - bbX, headY - 0.08 - (bbY + 0.04));
  addRoundedBox(THREE, root, dtLen, 0.118, 0.088, 0.024, dtMidX, dtMidY, 0, mats.body, 'battery', dtAng);
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, dtLen * 0.84, 0.084, 0.012, 0.010, dtMidX, dtMidY, s * 0.045, mats.tubeLivery, 'battery', dtAng);
  }
  // Mid-drive motor housing cleanly sculpted around BB
  addRoundedBox(THREE, root, 0.24, 0.18, 0.14, 0.042, bbX + 0.03, bbY + 0.03, 0, mats.motor, 'motor', 0.22);

  // Seat Tube + Kashima Gold Dropper Post + Slim MTB Performance Saddle
  addTube(THREE, root, [bbX, bbY + 0.05, 0], [seatTopX, seatTopY + 0.02, 0], 0.026, 0.024, mats.body, 'frame', 14);
  addTube(THREE, root, [seatTopX, seatTopY + 0.01, 0], [seatTopX - 0.07, seatTopY + 0.23, 0], 0.017, 0.017, mats.fork, 'suspension', 12);
  addRoundedBox(THREE, root, 0.28, 0.042, 0.135, 0.016, seatTopX - 0.09, seatTopY + 0.25, 0, mats.seat, 'frame', 0.04);

  // Four-Bar Horst-Link Carbon Rear Triangle + Rocker Link + Kashima Air Shock
  addRoundedBox(THREE, root, 0.15, 0.044, 0.072, 0.014, -0.26, 0.18, 0, mats.carbon, 'suspension', 0.35);
  // Fox Float X2 Kashima Gold Air Shock + Piggyback
  addTube(THREE, root, [-0.18, 0.19, 0], [0.16, 0.30, 0], 0.030, 0.024, mats.fork, 'suspension', 14);
  addTube(THREE, root, [-0.04, 0.20, 0.032], [0.12, 0.26, 0.032], 0.018, 0.018, mats.frame, 'suspension', 12);
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.30, 0.18, s * 0.052], [rearX, wheelY + 0.02, s * 0.095], 0.017, 0.014, mats.body, 'suspension', 10);
    addTube(THREE, root, [bbX - 0.05, bbY + 0.02, s * 0.068], [rearX, wheelY, s * 0.095], 0.022, 0.016, mats.body, 'suspension', 10);
  }

  // Fox 38 Factory Kashima Gold Enduro Fork + Lower Bridge Arch + Short Mudguard
  for (const s of [-1, 1]) {
    addTube(THREE, root, [headX + 0.05, headY - 0.11, s * 0.088], [frontX - 0.13, 0.06, s * 0.088], 0.022, 0.022, mats.fork, 'suspension', 14);
    addTube(THREE, root, [frontX - 0.13, 0.06, s * 0.088], [frontX, wheelY, s * 0.088], 0.029, 0.026, mats.frame, 'suspension', 14);
  }
  addRoundedBox(THREE, root, 0.065, 0.032, 0.21, 0.010, headX + 0.05, headY - 0.11, 0, mats.frame, 'suspension');
  addCurvedTube(THREE, root, [
    [frontX - 0.12, 0.08, -0.088],
    [frontX - 0.08, 0.16, 0],
    [frontX - 0.12, 0.08, 0.088],
  ], 0.014, mats.frame, 'suspension', 12, 8);
  addArcFender(THREE, root, frontX, wheelY, rFront + 0.028, 0.11, 0.010, 1.35, 1.95, mats.carbon, 'frame');

  buildPedalDrivetrain(THREE, root, bbX, bbY, rearX, wheelY, mats);
  buildHandlebarCockpit(THREE, root, headX - 0.02, headY + 0.12, 0.80, mats, {
    rise: 0.04,
    sweep: -0.07,
    cableTarget: [headX + 0.02, headY - 0.02, 0],
  });
}

// ============================================================================
// 8. EBIKE_COMPACT_FOLDING — Lectric XP 3.0, RadRunner 3 Plus, Tern GSD Cargo
// ============================================================================
function buildEbikeCompactFolding(THREE, root, cfg, mats, info) {
  const ws = Number(cfg.wheelScale) || 0.94;
  const tw = Number(cfg.tireWidthScale) || 1.15;
  const ls = Number(cfg.bodyLengthScale) || 0.94;
  const isCargo = String(cfg.variant || '').includes('TERN');

  const frontX = 0.74 * ls;
  const rearX = (isCargo ? -0.92 : -0.74) * ls;
  const rWheel = 0.34 * ws;
  const wheelY = -0.34;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: 0.082, tireWidthMult: 1.05 * tw, style: 'FAT_SPOKE', hasKnobs: true, hasRotor: true, partKey: 'brakes' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: 0.084, tireWidthMult: 1.10 * tw, style: 'HUB_MOTOR', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const headX = frontX - 0.22;
  const headY = 0.28;
  const bbX = -0.08;
  const bbY = -0.32;

  // Step-Thru Folding Box-Section Main Spar with Central Quick-Release Hinge Latch!
  addRoundedBox(THREE, root, 0.68, 0.12, 0.095, 0.018, 0.18, -0.10, 0, mats.body, 'battery', 0.28);
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, 0.56, 0.088, 0.012, 0.010, 0.18, -0.10, s * 0.048, mats.tubeLivery, 'battery', 0.28);
  }
  // Folding hinge latch clasp
  addRoundedBox(THREE, root, 0.075, 0.138, 0.115, 0.012, 0.16, -0.10, 0, mats.frame, 'frame', 0.28);
  addTube(THREE, root, [headX, headY + 0.04, 0], [headX + 0.04, headY - 0.14, 0], 0.036, 0.036, mats.body, 'frame', 16);
  // Tall Folding Steering Column Mast
  addTube(THREE, root, [headX, headY + 0.04, 0], [headX - 0.10, headY + 0.44, 0], 0.024, 0.020, mats.frame, 'cockpit', 14);
  // Seat tube + plush comfort saddle
  addTube(THREE, root, [bbX, bbY + 0.04, 0], [-0.24, 0.28, 0], 0.028, 0.026, mats.body, 'frame', 14);
  addTube(THREE, root, [-0.24, 0.26, 0], [-0.28, 0.46, 0], 0.019, 0.019, mats.frame, 'frame', 12);
  addRoundedBox(THREE, root, 0.30, 0.085, 0.20, 0.030, -0.30, 0.49, 0, mats.seat, 'frame');

  // Front Suspension Fork
  for (const s of [-1, 1]) {
    addTube(THREE, root, [headX + 0.04, headY - 0.14, s * 0.088], [frontX, wheelY, s * 0.088], 0.026, 0.022, mats.frame, 'suspension', 14);
    addTube(THREE, root, [bbX, bbY, s * 0.06], [rearX, wheelY, s * 0.10], 0.020, 0.016, mats.body, 'frame', 10);
    addTube(THREE, root, [-0.22, 0.22, s * 0.05], [rearX, wheelY, s * 0.10], 0.018, 0.015, mats.body, 'frame', 10);
  }

  // Heavy Integrated Rear Cargo Rack & Passenger Deck
  const rackLen = isCargo ? 0.72 : 0.46;
  addRoundedBox(THREE, root, rackLen, 0.032, 0.22, 0.010, rearX + 0.04, 0.16, 0, mats.frame, 'frame');
  for (const s of [-1, 1]) {
    addTube(THREE, root, [rearX - rackLen * 0.42, 0.15, s * 0.10], [rearX, wheelY + 0.03, s * 0.10], 0.011, 0.011, mats.frame, 'frame', 8);
  }
  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.024, 0.14 * tw, 0.014, 0.6, 2.5, mats.frame, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.024, 0.14 * tw, 0.014, 0.5, 2.6, mats.frame, 'frame');
  addRoundedBox(THREE, root, 0.035, 0.030, 0.11, 0.006, rearX - rackLen * 0.45, 0.16, 0, mats.taillight, 'cockpit');

  buildPedalDrivetrain(THREE, root, bbX, bbY, rearX, wheelY, mats);
  buildKickstand(THREE, root, -0.32, -0.30, groundY, mats);
  buildHandlebarCockpit(THREE, root, headX - 0.10, headY + 0.44, 0.66, mats, {
    rise: 0.08,
    sweep: -0.09,
    cableTarget: [headX, headY + 0.08, 0],
  });
  buildHeadlight(THREE, root, headX + 0.10, headY - 0.06, 0, mats, 'ROUND', 0.92);
}

// ============================================================================
// 9. SCOOTER_DUAL_STEM_OFFROAD — Kaabo Wolf King GTR/Pro, Dualtron X Limited/Storm/Thunder 3
// ============================================================================
function buildScooterDualStemOffroad(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1090, fwIn: 11, rwIn: 11, twMm: 100, barMm: 690 });
  const ws = (Number(cfg.wheelScale) || 1.04) * oem.fwScale;
  const tw = (Number(cfg.tireWidthScale) || 1.18) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.04) * oem.wbScale;
  const isDualtron = String(cfg.variant || '').includes('DUALTRON');

  const frontX = 0.78 * ls;
  const rearX = -0.78 * ls;
  const rWheel = 0.245 * ws;
  const wheelY = -0.44;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.31, tireWidthMult: 1.24 * tw, style: 'HUB_MOTOR', hasKnobs: true, hasRotor: true, partKey: 'motor' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.31, tireWidthMult: 1.28 * tw, style: 'HUB_MOTOR', hasKnobs: true, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  // Armored Wide Chamfered Alloy Battery Deck + Branded Rubber Grip Mat + Side Livery
  const deckY = -0.34;
  addRoundedBox(THREE, root, 1.04 * ls, 0.135, 0.34, 0.024, 0, deckY, 0, mats.battery, 'battery');
  addRoundedBox(THREE, root, 0.98 * ls, 0.022, 0.31, 0.008, 0, deckY + 0.072, 0, mats.grip, 'frame');
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, 0.88 * ls, 0.095, 0.016, 0.010, 0, deckY, s * 0.174, mats.livery, 'frame');
    if (cfg.hasRgbDeckStrip) {
      addRoundedBox(THREE, root, 0.82 * ls, 0.018, 0.012, 0.005, 0, deckY - 0.042, s * 0.178, mats.rgbStrip, 'cockpit');
    }
  }
  // Angled Rear Kickplate Footrest Spoiler + Integrated LED Brake Light
  addRoundedBox(THREE, root, 0.24, 0.15, 0.26, 0.018, -0.54 * ls, deckY + 0.12, 0, mats.frame, 'frame', -0.48);
  addRoundedBox(THREE, root, 0.032, 0.032, 0.19, 0.008, -0.64 * ls, deckY + 0.15, 0, mats.taillight, 'cockpit');

  // Heavy Dual Rear Swingarms + Twin Hydraulic Coil Shocks
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.46 * ls, deckY - 0.01, s * 0.135], [rearX, wheelY, s * 0.135], 0.026, 0.022, mats.frame, 'suspension', 12);
    addCoilSpring(THREE, root, [-0.52 * ls, deckY + 0.12, s * 0.115], [rearX + 0.04, wheelY + 0.04, s * 0.125], 0.032, 0.008, 6, mats.fork, 'suspension');
    addTube(THREE, root, [-0.52 * ls, deckY + 0.12, s * 0.115], [rearX + 0.04, wheelY + 0.04, s * 0.125], 0.012, 0.012, mats.chrome, 'suspension', 10);
  }

  // Signature Dual-Stem Inverted Hydraulic Front Fork Assembly (Wolf King / Dualtron X)
  const stemTopX = 0.42 * ls;
  const stemTopY = 0.78;
  // Massive Forged Front Neck Gusset
  addRoundedBox(THREE, root, 0.26, 0.16, 0.24, 0.022, 0.56 * ls, deckY + 0.12, 0, mats.frame, 'frame', -0.45);
  // Hydraulic Steering Damper Rod
  addTube(THREE, root, [0.46 * ls, deckY + 0.14, 0.11], [0.64 * ls, deckY + 0.22, -0.02], 0.015, 0.015, mats.fork, 'suspension', 10);

  for (const s of [-1, 1]) {
    const zPos = isDualtron ? s * 0.068 : s * 0.112;
    // Lower hydraulic stanchion from axle to lower triple clamp
    addTube(THREE, root, [frontX, wheelY, s * 0.115], [0.64 * ls, 0.04, zPos], 0.026, 0.028, mats.chrome, 'suspension', 14);
    // Upper anodized dual-stem tubes sweeping up to handlebar clamp
    addTube(THREE, root, [0.64 * ls, 0.04, zPos], [stemTopX, stemTopY, zPos], 0.026, 0.024, mats.fork, 'frame', 14);
  }
  // Dual CNC Triple Clamps + Cross Brace
  addRoundedBox(THREE, root, 0.095, 0.038, 0.27, 0.012, 0.64 * ls, 0.04, 0, mats.frame, 'suspension');
  addRoundedBox(THREE, root, 0.095, 0.036, 0.27, 0.012, 0.56 * ls, 0.30, 0, mats.frame, 'frame');
  if (isDualtron) {
    // Dualtron Iconic Illuminated Vertical Stem Lightbar
    addRoundedBox(THREE, root, 0.045, 0.56, 0.088, 0.012, 0.52 * ls, 0.44, 0, mats.rgbStrip, 'cockpit', 0.28);
  }

  // Hugger Mudguards
  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.026, 0.14 * tw, 0.012, 1.0, 2.3, mats.carbon, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.026, 0.14 * tw, 0.012, 0.8, 2.4, mats.carbon, 'frame');

  buildKickstand(THREE, root, -0.22, deckY - 0.05, groundY, mats);
  buildHandlebarCockpit(THREE, root, stemTopX, stemTopY + 0.04, 0.72, mats, {
    rise: 0.06,
    sweep: -0.06,
    cableTarget: [0.58 * ls, 0.12, 0],
  });
  buildHeadlight(THREE, root, 0.66 * ls, 0.14, 0, mats, 'DUAL_POD', 0.92);
}

// ============================================================================
// 10. SCOOTER_TUBULAR_RACING — Nami Burn-E 2 Max, Klima, Teverun 7260R, WEPED, VSETT, Rion
// ============================================================================
function buildScooterTubularRacing(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1080, fwIn: 11, rwIn: 11, twMm: 95, barMm: 690 });
  const ws = (Number(cfg.wheelScale) || 1.04) * oem.fwScale;
  const tw = (Number(cfg.tireWidthScale) || 1.18) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.05) * oem.wbScale;
  const isWeped = String(cfg.variant || '').includes('WEPED');

  const frontX = 0.80 * ls;
  const rearX = -0.80 * ls;
  const rWheel = 0.245 * ws;
  const wheelY = -0.44;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.31, tireWidthMult: 1.28 * tw, style: 'HUB_MOTOR', hasKnobs: false, hasRotor: true, partKey: 'motor' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.32, tireWidthMult: 1.32 * tw, style: 'HUB_MOTOR', hasKnobs: false, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const deckY = -0.34;
  // Signature Welded Tubular Exoskeleton Cage around Battery Deck (Nami Burn-E / Teverun / WEPED)
  addRoundedBox(THREE, root, 0.98 * ls, 0.125, 0.30, 0.022, 0, deckY, 0, mats.battery, 'battery');
  addRoundedBox(THREE, root, 0.92 * ls, 0.020, 0.28, 0.008, 0, deckY + 0.068, 0, mats.grip, 'frame');
  for (const s of [-1, 1]) {
    // Iconic welded round outer crash rails
    addCurvedTube(THREE, root, [
      [-0.56 * ls, deckY + 0.16, s * 0.155],
      [-0.44 * ls, deckY + 0.02, s * 0.175],
      [0.44 * ls, deckY + 0.02, s * 0.175],
      [0.60 * ls, deckY + 0.26, s * 0.088],
    ], 0.022, isWeped ? mats.chrome : mats.frame, 'frame', 20, 10);
    addRoundedBox(THREE, root, 0.78 * ls, 0.086, 0.015, 0.008, 0, deckY, s * 0.156, mats.livery, 'frame');
    if (cfg.hasRgbDeckStrip) {
      addRoundedBox(THREE, root, 0.76 * ls, 0.016, 0.012, 0.005, 0, deckY - 0.044, s * 0.165, mats.rgbStrip, 'cockpit');
    }
  }
  // Swept Rear Footrest Tail
  addRoundedBox(THREE, root, 0.24, 0.14, 0.24, 0.018, -0.55 * ls, deckY + 0.12, 0, mats.frame, 'frame', -0.45);
  addRoundedBox(THREE, root, 0.032, 0.028, 0.17, 0.006, -0.65 * ls, deckY + 0.16, 0, mats.taillight, 'cockpit');

  // Sweeping C-Arm Front & Rear Suspension + Exposed KKE Red/Gold Piggyback Coil Shocks!
  for (const s of [-1, 1]) {
    // Front C-arm (angled forward-downward to front axle)
    addCurvedTube(THREE, root, [
      [0.62 * ls, -0.10, s * 0.11],
      [0.58 * ls, -0.34, s * 0.125],
      [frontX, wheelY, s * 0.125],
    ], 0.024, mats.frame, 'suspension', 14, 10);
    // Rear C-arm
    addCurvedTube(THREE, root, [
      [-0.46 * ls, deckY, s * 0.125],
      [-0.64 * ls, -0.36, s * 0.125],
      [rearX, wheelY, s * 0.125],
    ], 0.024, mats.frame, 'suspension', 14, 10);
  }
  // Central Exposed KKE Coil Shocks (Front & Rear)
  addPiggybackShock(THREE, root, [0.58 * ls, 0.06, 0], [0.72 * ls, -0.26, 0], mats, false);
  addPiggybackShock(THREE, root, [-0.52 * ls, -0.14, 0], [-0.70 * ls, -0.36, 0], mats, false);

  // Full 3K Carbon-Weave Tapered Single Steering Column + CNC Billet Folding Collar
  const stemTopX = 0.40 * ls;
  const stemTopY = 0.80;
  addTube(THREE, root, [0.60 * ls, -0.06, 0], [stemTopX, stemTopY, 0], 0.042, 0.034, mats.carbon, 'frame', 18);
  addRoundedBox(THREE, root, 0.11, 0.11, 0.11, 0.018, 0.58 * ls, 0.04, 0, mats.fork, 'frame', 0.25);
  // Steering Damper
  addTube(THREE, root, [0.44 * ls, deckY + 0.14, 0.12], [0.60 * ls, -0.04, 0.04], 0.014, 0.014, mats.fork, 'suspension', 10);

  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.024, 0.14 * tw, 0.012, 1.0, 2.3, mats.carbon, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.024, 0.14 * tw, 0.012, 0.8, 2.4, mats.carbon, 'frame');

  buildKickstand(THREE, root, -0.20, deckY - 0.05, groundY, mats);
  buildHandlebarCockpit(THREE, root, stemTopX, stemTopY + 0.04, 0.72, mats, {
    rise: 0.05,
    sweep: -0.06,
    cableTarget: [0.56 * ls, 0.08, 0],
  });
  buildHeadlight(THREE, root, 0.68 * ls, 0.10, 0, mats, cfg.hasDualHeadlights ? 'DUAL_POD' : 'ROUND', 0.86);
}

// ============================================================================
// 11. SCOOTER_MONOCOQUE_AERO — Segway GT2/GT1, P100S, InMotion RS, Apollo Pro, NIU KQi
// ============================================================================
function buildScooterMonocoqueAero(THREE, root, cfg, mats, info) {
  const oem = oemDims(cfg, { wbMm: 1040, fwIn: 11, rwIn: 11, twMm: 92, barMm: 670 });
  const ws = (Number(cfg.wheelScale) || 1.02) * oem.fwScale;
  const tw = (Number(cfg.tireWidthScale) || 1.14) * oem.twScale;
  const ls = (Number(cfg.bodyLengthScale) || 1.04) * oem.wbScale;
  const isSegwayGT = String(cfg.variant || '').includes('SEGWAY_GT');

  const frontX = 0.78 * ls;
  const rearX = -0.78 * ls;
  const rWheel = 0.235 * ws;
  const wheelY = -0.45;
  const groundY = wheelY - rWheel;

  const fw = buildWheel(THREE, { cx: frontX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.31, tireWidthMult: 1.22 * tw, style: 'HUB_MOTOR', hasKnobs: false, hasRotor: true, partKey: 'motor' }, mats);
  const rw = buildWheel(THREE, { cx: rearX, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.31, tireWidthMult: 1.26 * tw, style: 'HUB_MOTOR', hasKnobs: false, hasRotor: true, isRear: true, partKey: 'motor' }, mats);
  root.add(fw.pivot, fw.staticGroup, rw.pivot, rw.staticGroup);

  const deckY = -0.35;
  // Sculpted Unibody Cast-Alloy Aero Deck with Tapered Side Skirts & Brand Graphics
  const deckPts = [
    [-0.58 * ls, deckY - 0.055],
    [0.54 * ls, deckY - 0.055],
    [0.66 * ls, deckY + 0.055],
    [-0.64 * ls, deckY + 0.085],
  ];
  addExtrudedProfile(THREE, root, deckPts, 0.31, 0.022, 0, mats.body, 'battery');
  addRoundedBox(THREE, root, 0.94 * ls, 0.020, 0.26, 0.008, -0.02, deckY + 0.072, 0, mats.grip, 'frame');
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, 0.84 * ls, 0.078, 0.015, 0.010, 0, deckY + 0.005, s * 0.165, mats.livery, 'frame');
    if (cfg.hasRgbDeckStrip) {
      addRoundedBox(THREE, root, 0.76 * ls, 0.016, 0.012, 0.005, 0, deckY - 0.044, s * 0.170, mats.rgbStrip, 'cockpit');
    }
  }

  // Sculpted Swept Aero Steering Mast (Trapezoidal Unibody Fairing)
  const stemTopX = 0.42 * ls;
  const stemTopY = 0.76;
  const stemLen = Math.hypot(stemTopX - 0.58 * ls, stemTopY - (deckY + 0.12));
  const stemAng = Math.atan2(stemTopY - (deckY + 0.12), stemTopX - 0.58 * ls) - Math.PI * 0.5;
  addRoundedBox(THREE, root, 0.095, stemLen, 0.082, 0.020, (stemTopX + 0.58 * ls) * 0.5, (stemTopY + deckY + 0.12) * 0.5, 0, mats.body, 'frame', stemAng);
  // Front-facing integrated aero LED DRL strip on stem
  addRoundedBox(THREE, root, 0.018, 0.22, 0.048, 0.008, 0.56 * ls, 0.48, 0, mats.headlight, 'cockpit', stemAng);

  // Authentic Segway GT2 Double-Wishbone Front Suspension Arms vs Trailing Link
  if (isSegwayGT) {
    for (const s of [-1, 1]) {
      // Upper & lower wishbone control arms
      addTube(THREE, root, [0.56 * ls, -0.10, s * 0.06], [frontX - 0.02, wheelY + 0.14, s * 0.115], 0.016, 0.014, mats.fork, 'suspension', 10);
      addTube(THREE, root, [0.54 * ls, -0.32, s * 0.07], [frontX, wheelY, s * 0.115], 0.018, 0.016, mats.frame, 'suspension', 10);
      addTube(THREE, root, [frontX - 0.02, wheelY + 0.14, s * 0.115], [frontX, wheelY, s * 0.115], 0.020, 0.020, mats.frame, 'suspension', 10);
    }
    addPiggybackShock(THREE, root, [0.58 * ls, 0.08, 0], [frontX - 0.05, wheelY + 0.10, 0], mats, false);
  } else {
    for (const s of [-1, 1]) {
      addTube(THREE, root, [0.60 * ls, -0.06, s * 0.105], [frontX, wheelY, s * 0.105], 0.024, 0.020, mats.fork, 'suspension', 12);
    }
  }
  // Rear Trailing Arms + Hydraulic Shock
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.52 * ls, deckY - 0.01, s * 0.125], [rearX, wheelY, s * 0.125], 0.024, 0.020, mats.frame, 'suspension', 12);
  }
  addPiggybackShock(THREE, root, [-0.54 * ls, -0.16, 0], [rearX + 0.08, wheelY + 0.06, 0], mats, false);

  // Flush Sculpted Aero Fenders + Rear Integrated LED Brake Bar
  addArcFender(THREE, root, frontX, wheelY, rWheel + 0.020, 0.135 * tw, 0.014, 0.9, 2.3, mats.body, 'frame');
  addArcFender(THREE, root, rearX, wheelY, rWheel + 0.020, 0.135 * tw, 0.014, 0.7, 2.5, mats.body, 'frame');
  addRoundedBox(THREE, root, 0.035, 0.032, 0.21, 0.008, -0.68 * ls, deckY + 0.08, 0, mats.taillight, 'cockpit');

  buildKickstand(THREE, root, -0.22, deckY - 0.05, groundY, mats);
  buildHandlebarCockpit(THREE, root, stemTopX, stemTopY + 0.03, 0.68, mats, {
    rise: 0.03,
    sweep: -0.06,
    cableTarget: [0.54 * ls, 0.16, 0],
  });
  if (cfg.hasRoundHeadlight) {
    buildHeadlight(THREE, root, stemTopX + 0.09, stemTopY - 0.06, 0, mats, 'ROUND', 0.90);
  } else {
    buildHeadlight(THREE, root, 0.58 * ls, 0.66, 0, mats, 'RECT', 0.88);
  }
}

// ============================================================================
// 12–14. ELECTRIC UNICYCLES (EUCs) — Veteran Sherman-S/L, LeaperKim Patton/Lynx/Oryx,
//        InMotion V13/V14/V11Y, KingSong S22 Pro/S19/F22, Begode Master/Extreme/Blitz, Nosfet
// ============================================================================
function buildEucArchetype(THREE, root, cfg, mats, info, mode) {
  const oem = oemDims(cfg, { wbMm: 520, fwIn: 20, rwIn: 20, twMm: 80, barMm: 500 });
  const ws = (Number(cfg.wheelScale) || 1.04) * oem.fwScale;
  const tw = (Number(cfg.tireWidthScale) || 1.10) * oem.twScale;
  const rWheel = 0.44 * ws;
  const wheelY = -0.24;

  // Massive Center Hollow-Bore Hub Motor Wheel with Knobby Tire + Branded Sidewalls
  const w = buildWheel(THREE, {
    cx: 0, cy: wheelY, radius: rWheel, tireTube: rWheel * 0.22, tireWidthMult: 1.05 * tw,
    style: 'HUB_MOTOR', hasKnobs: true, hasRotor: false, partKey: 'motor',
  }, mats);
  root.add(w.pivot, w.staticGroup);

  const packZ = 0.165 * tw;
  const packH = mode === 'SLIM_TOWER' ? 0.62 : 0.56;
  const packW = mode === 'ARMORED' ? 0.54 : (mode === 'AERO_TRAIL' ? 0.50 : 0.46);

  // Twin Sculpted Side Battery Armor Enclosures + Brand/Model Livery Panels
  for (const s of [-1, 1]) {
    addRoundedBox(THREE, root, packW, packH, 0.115, 0.032, 0, 0.08, s * packZ, mats.battery, 'battery');
    addRoundedBox(THREE, root, packW * 0.88, packH * 0.78, 0.018, 0.018, 0, 0.09, s * (packZ + 0.056), mats.livery, 'frame');

    // Ergonomic Molded Foam Jump / Power Pads (Front Toe Hook + Rear Brake Pad!)
    addRoundedBox(THREE, root, 0.11, 0.24, 0.068, 0.022, 0.18, 0.06, s * (packZ + 0.085), mats.seat, 'frame', -0.20);
    addRoundedBox(THREE, root, 0.10, 0.22, 0.064, 0.022, -0.18, 0.04, s * (packZ + 0.085), mats.seat, 'frame', 0.18);
    // Anodized CNC Pad Accent Trim
    addRoundedBox(THREE, root, 0.024, 0.18, 0.072, 0.008, 0.19, 0.06, s * (packZ + 0.088), mats.fork, 'frame', -0.20);

    // CNC Spiked Honeycomb Folding Pedals + Heavy Hinge Hangers
    addRoundedBox(THREE, root, 0.12, 0.16, 0.036, 0.012, 0, wheelY + 0.02, s * (packZ - 0.02), mats.frame, 'frame');
    addRoundedBox(THREE, root, 0.30, 0.028, 0.165, 0.012, 0, wheelY - 0.06, s * (packZ + 0.115), mats.chrome, 'frame', 0, s * 0.08);
    // Pedal traction spikes
    for (let px = -0.11; px <= 0.11; px += 0.055) {
      for (let pz = -0.05; pz <= 0.05; pz += 0.05) {
        addBox(THREE, root, 0.008, 0.016, 0.008, px, wheelY - 0.04, s * (packZ + 0.115 + pz), mats.fork, 'frame');
      }
    }

    // Exposed Twin Hydraulic Suspension Stanchions + Coil Springs (Veteran / InMotion / F22)
    if (mode === 'ARMORED' || mode === 'SLIM_TOWER') {
      addTube(THREE, root, [0.0, wheelY, s * (packZ + 0.01)], [0.0, 0.44, s * (packZ + 0.01)], 0.028, 0.028, mats.fork, 'suspension', 14);
      addTube(THREE, root, [0.0, wheelY + 0.04, s * (packZ + 0.01)], [0.0, 0.38, s * (packZ + 0.01)], 0.018, 0.018, mats.chrome, 'suspension', 12);
    } else {
      // S22 / Begode Extreme Open-Skeleton Rear Linkage + Central Coil Shock
      addTube(THREE, root, [-0.20, wheelY + 0.04, s * 0.14], [-0.20, 0.42, s * 0.14], 0.020, 0.020, mats.chrome, 'suspension', 12);
    }
  }

  if (mode === 'AERO_TRAIL') {
    addPiggybackShock(THREE, root, [-0.22, 0.36, 0], [-0.22, -0.06, 0], mats, true);
  }

  // Top Control Deck + Mainboard Cooling Heatsink + Backlit LCD Screen + Cushioned Top Seat Pad
  addRoundedBox(THREE, root, packW * 0.96, 0.12, packZ * 2.15, 0.026, 0, 0.42, 0, mats.controller, 'controller');
  addRoundedBox(THREE, root, packW * 0.72, 0.055, packZ * 1.65, 0.022, 0, 0.49, 0, mats.seat, 'frame');
  const lcd = new THREE.Mesh(new THREE.PlaneGeometry(0.14, 0.088), mats.tft);
  lcd.position.set(0.15, 0.485, 0);
  lcd.rotation.set(-Math.PI * 0.5, 0, -Math.PI * 0.5);
  tagMesh(lcd, 'cockpit', 'cockpit_tft');
  root.add(lcd);

  // Telescoping Trolley Handle + Veteran/LeaperKim Tubular Protective Roll Cage
  for (const s of [-1, 1]) {
    addTube(THREE, root, [-0.24, 0.44, s * 0.10], [-0.24, 0.72, s * 0.10], 0.013, 0.013, mats.chrome, 'cockpit', 10);
  }
  addRoundedBox(THREE, root, 0.036, 0.034, 0.24, 0.012, -0.24, 0.72, 0, mats.frame, 'cockpit');

  if (mode === 'ARMORED' || cfg.hasRollCage) {
    // Iconic Tubular Steel Roll Bars Front & Rear (Sherman-S / Sherman-L / Patton / Lynx / V13)
    for (const endX of [packW * 0.54, -packW * 0.54]) {
      addCurvedTube(THREE, root, [
        [endX, -0.14, -packZ],
        [endX + Math.sign(endX) * 0.05, 0.24, -packZ * 0.95],
        [endX + Math.sign(endX) * 0.04, 0.48, -packZ * 0.72],
        [endX + Math.sign(endX) * 0.04, 0.48, packZ * 0.72],
        [endX + Math.sign(endX) * 0.05, 0.24, packZ * 0.95],
        [endX, -0.14, packZ],
      ], 0.018, mats.frame, 'frame', 24, 10);
    }
  }

  // Rear Splash Mudguard + Kickstand Bumper + Dual High-Lumen Headlights + Tail Light
  addArcFender(THREE, root, 0, wheelY, rWheel + 0.032, 0.17 * tw, 0.016, 2.0, 3.25, mats.carbon, 'frame');
  buildHeadlight(THREE, root, packW * 0.56, 0.32, 0, mats, cfg.hasDualHeadlights ? 'DUAL_POD' : 'ROUND', 0.96);
  addRoundedBox(THREE, root, 0.036, 0.065, 0.19, 0.010, -packW * 0.55, 0.34, 0, mats.taillight, 'cockpit');
}

// ============================================================================
// 15. HYDROFOIL_EFOIL — Fliteboard Ultra, Lift4 Carbon, Waydoo Flyer Evo
// ============================================================================
function buildHydrofoilEfoil(THREE, root, cfg, mats, info) {
  const ls = Number(cfg.bodyLengthScale) || 1.0;

  // Sculpted Curved Carbon Surfboard Hull (beveled teardrop nose + kicked tail)
  const hullPts = [
    [-0.86 * ls, 0.06],
    [0.52 * ls, 0.07],
    [0.92 * ls, 0.13],
    [0.98 * ls, 0.17],
    [0.56 * ls, 0.15],
    [-0.84 * ls, 0.14],
  ];
  addExtrudedProfile(THREE, root, hullPts, 0.56, 0.038, 0, mats.body, 'frame');
  // Branded EVA Foam Traction Deck Pad + Top Livery Stripe
  addRoundedBox(THREE, root, 1.24 * ls, 0.024, 0.44, 0.012, -0.06, 0.165, 0, mats.grip, 'frame');
  addRoundedBox(THREE, root, 0.42, 0.022, 0.32, 0.010, 0.54 * ls, 0.168, 0, mats.livery, 'frame', 0.08);
  // Flush Waterproof Battery Compartment Hatch
  addRoundedBox(THREE, root, 0.54, 0.032, 0.34, 0.014, -0.08, 0.155, 0, mats.battery, 'battery');

  // Streamlined Hydrodynamic Carbon Mast + Fuselage Torpedo Pod
  addRoundedBox(THREE, root, 0.125, 0.88, 0.032, 0.012, -0.06, -0.34, 0, mats.carbon, 'suspension');
  const pod = new THREE.Mesh(new THREE.CapsuleGeometry(0.056, 0.52, 12, 20), mats.motor);
  pod.rotation.z = Math.PI / 2;
  pod.position.set(-0.04, -0.78, 0);
  tagMesh(pod, 'motor', 'motor', 'foil_motor_pod');
  root.add(pod);

  // Swept High-Aspect Carbon Front Hydrofoil Wing + Rear Stabilizer Wing
  addRoundedBox(THREE, root, 0.20, 0.022, 0.92, 0.010, 0.22, -0.78, 0, mats.carbon, 'brakes');
  addRoundedBox(THREE, root, 0.11, 0.016, 0.42, 0.008, -0.36, -0.78, 0, mats.carbon, 'brakes');

  // Spinning 3-Blade CNC Propeller + Shroud Duct
  const propPivot = new THREE.Group();
  propPivot.position.set(-0.34, -0.78, 0);
  propPivot.userData.isProp = true;
  propPivot.userData.partKey = 'motor';
  for (let i = 0; i < 3; i++) {
    const a = (i / 3) * Math.PI * 2;
    const blade = new THREE.Mesh(new THREE.BoxGeometry(0.014, 0.095, 0.036), mats.chrome);
    blade.position.set(0, Math.cos(a) * 0.052, Math.sin(a) * 0.052);
    blade.rotation.x = a;
    blade.rotation.y = 0.42;
    tagMesh(blade, 'motor', 'chrome');
    propPivot.add(blade);
  }
  root.add(propPivot);
  const shroud = new THREE.Mesh(new THREE.TorusGeometry(0.115, 0.012, 12, 28), mats.fork);
  shroud.rotation.y = Math.PI / 2;
  shroud.position.set(-0.34, -0.78, 0);
  tagMesh(shroud, 'motor', 'fork_anodized');
  root.add(shroud);
}

// ============================================================================
// PUBLIC FACTORY ENTRY POINT
// ============================================================================
export function buildRealWorldPev(THREE, cfg = {}) {
  const root = new THREE.Group();
  const blueprintType = String(cfg.blueprintType || 'EMOTO_MX_DIRT').toUpperCase();
  const variant = String(cfg.variant || '').toUpperCase();
  const modelName = String(cfg.modelName || '');

  const info = parseBrandAndModel(modelName, variant, blueprintType);
  const mats = createMaterialSet(THREE, cfg, info);
  root.name = `pev_${blueprintType.toLowerCase()}`;

  switch (blueprintType) {
    case 'EMOTO_MX_DIRT':
      buildEmotoMxDirt(THREE, root, cfg, mats, info);
      break;
    case 'EMOTO_STEALTH_MONOCOQUE':
      buildEmotoStealthMonocoque(THREE, root, cfg, mats, info);
      break;
    case 'EMOTO_STREET_NAKED':
      buildEmotoStreetNaked(THREE, root, cfg, mats, info);
      break;
    case 'EMOTO_MAXI_SCOOTER':
      buildEmotoMaxiScooter(THREE, root, cfg, mats, info);
      break;
    case 'EBIKE_SCRAMBLER_MOPED':
      buildEbikeScramblerMoped(THREE, root, cfg, mats, info);
      break;
    case 'EBIKE_FAT_ALLTERRAIN':
      buildEbikeFatAllTerrain(THREE, root, cfg, mats, info);
      break;
    case 'EBIKE_MOUNTAIN_FULLSUSP':
      buildEbikeMountainFullSusp(THREE, root, cfg, mats, info);
      break;
    case 'EBIKE_COMPACT_FOLDING':
      buildEbikeCompactFolding(THREE, root, cfg, mats, info);
      break;
    case 'SCOOTER_DUAL_STEM_OFFROAD':
      buildScooterDualStemOffroad(THREE, root, cfg, mats, info);
      break;
    case 'SCOOTER_TUBULAR_RACING':
      buildScooterTubularRacing(THREE, root, cfg, mats, info);
      break;
    case 'SCOOTER_MONOCOQUE_AERO':
      buildScooterMonocoqueAero(THREE, root, cfg, mats, info);
      break;
    case 'EUC_ARMORED_ROLLCAGE':
      buildEucArchetype(THREE, root, cfg, mats, info, 'ARMORED');
      break;
    case 'EUC_SLIM_TOWER_SUSP':
      buildEucArchetype(THREE, root, cfg, mats, info, 'SLIM_TOWER');
      break;
    case 'EUC_AERO_TRAIL':
      buildEucArchetype(THREE, root, cfg, mats, info, 'AERO_TRAIL');
      break;
    case 'HYDROFOIL_EFOIL':
      buildHydrofoilEfoil(THREE, root, cfg, mats, info);
      break;
    default:
      buildEmotoMxDirt(THREE, root, cfg, mats, info);
      break;
  }

  return root;
}

export function createPevTextures(THREE, maxAniso = 16) {
  const shared = getSharedTextures(THREE, maxAniso);
  // Procedural metallic automotive paint micro-flake bump map (1024x1024 crisp clearcoat sparkle)
  const fc = makeCanvas(1024, 1024);
  const fctx = fc.getContext('2d');
  fctx.fillStyle = '#808080';
  fctx.fillRect(0, 0, 1024, 1024);
  for (let i = 0; i < 32000; i++) {
    const x = (i * 523) % 1024;
    const y = (i * 857 + ((i >> 5) * 37)) % 1024;
    const v = 92 + ((i * 47) % 72);
    fctx.fillStyle = `rgb(${v},${v},${v})`;
    fctx.fillRect(x, y, 2, 2);
  }
  const metallicFlakeBump = new THREE.CanvasTexture(fc);
  metallicFlakeBump.wrapS = metallicFlakeBump.wrapT = THREE.RepeatWrapping;
  metallicFlakeBump.repeat.set(8, 8);
  metallicFlakeBump.anisotropy = Math.max(1, Math.min(16, Number(maxAniso) || 16));

  return {
    ...shared,
    metallicFlakeBump,
    dispose() {
      metallicFlakeBump.dispose();
    },
  };
}


