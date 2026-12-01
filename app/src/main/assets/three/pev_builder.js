// Real-World Procedural 3D PBR PEV Builder for Three.js r187
// Builds factory-accurate 3D silhouettes, frames, suspension, wheels, lighting, and signature
// hardware details for all 88 real-world PEV models across 15 chassis blueprints.

export function createPevTextures(THREE) {
  function makeCanvasTex(size, drawFn, rx = 1, ry = 1, isColor = true) {
    const c = document.createElement('canvas');
    c.width = size;
    c.height = size;
    const g = c.getContext('2d');
    drawFn(g, size);
    const tex = new THREE.CanvasTexture(c);
    tex.wrapS = THREE.RepeatWrapping;
    tex.wrapT = THREE.RepeatWrapping;
    tex.repeat.set(rx, ry);
    if (isColor) tex.colorSpace = THREE.SRGBColorSpace;
    return tex;
  }

  // 1. 2x2 Twill 3K Carbon Fiber Weave
  const carbonMap = makeCanvasTex(128, (g, s) => {
    g.fillStyle = '#0f1218';
    g.fillRect(0, 0, s, s);
    for (let y = 0; y < s; y += 8) {
      for (let x = 0; x < s; x += 8) {
        const off = ((y / 8) % 2) * 4;
        g.fillStyle = '#262d38';
        g.fillRect((x + off) % s, y, 4, 6);
        g.fillStyle = '#181c24';
        g.fillRect((x + off + 4) % s, y + 2, 4, 6);
      }
    }
  }, 6, 6, true);

  // 2. Knobby Off-Road Tire Tread (Bump + Albedo)
  const tireKnobbyBump = makeCanvasTex(128, (g, s) => {
    g.fillStyle = '#1a1a1a';
    g.fillRect(0, 0, s, s);
    g.fillStyle = '#e5e5e5';
    for (let y = 0; y < s; y += 16) {
      const shift = ((y / 16) % 2) * 16;
      for (let x = 0; x < s; x += 32) {
        g.fillRect((x + shift + 2) % s, y + 2, 12, 11);
        g.fillRect((x + shift + 17) % s, y + 4, 10, 9);
      }
    }
  }, 14, 3, false);

  // 3. Street Sport Tire Siped Tread
  const tireStreetBump = makeCanvasTex(128, (g, s) => {
    g.fillStyle = '#c8c8c8';
    g.fillRect(0, 0, s, s);
    g.strokeStyle = '#181818';
    g.lineWidth = 4;
    for (let y = -16; y < s + 16; y += 22) {
      g.beginPath();
      g.moveTo(s * 0.5, y);
      g.lineTo(s * 0.1, y + 16);
      g.moveTo(s * 0.5, y);
      g.lineTo(s * 0.9, y + 16);
      g.stroke();
    }
  }, 16, 2, false);

  // 4. Cross-Drilled Ventilated Brake Rotor
  const rotorMap = makeCanvasTex(256, (g, s) => {
    const cx = s / 2;
    g.fillStyle = '#bcc6d4';
    g.fillRect(0, 0, s, s);
    // Radial brushed streaks
    for (let r = 36; r < 124; r += 3) {
      g.strokeStyle = r % 6 === 0 ? 'rgba(255,255,255,0.22)' : 'rgba(60,70,85,0.18)';
      g.lineWidth = 1.5;
      g.beginPath();
      g.arc(cx, cx, r, 0, Math.PI * 2);
      g.stroke();
    }
    // Cross-drilled ventilation holes
    g.fillStyle = '#1e242e';
    for (let a = 0; a < 18; a++) {
      const base = (a / 18) * Math.PI * 2;
      for (let k = 0; k < 3; k++) {
        const ang = base + k * 0.09;
        const rad = 72 + k * 17;
        g.beginPath();
        g.arc(cx + Math.cos(ang) * rad, cx + Math.sin(ang) * rad, 4.2, 0, Math.PI * 2);
        g.fill();
      }
    }
  }, 1, 1, true);

  // 5. Ribbed / Quilted Saddle Leather Bump
  const seatBump = makeCanvasTex(128, (g, s) => {
    g.fillStyle = '#606060';
    g.fillRect(0, 0, s, s);
    for (let x = 0; x < s; x += 16) {
      const grd = g.createLinearGradient(x, 0, x + 16, 0);
      grd.addColorStop(0, '#222');
      grd.addColorStop(0.5, '#ddd');
      grd.addColorStop(1, '#222');
      g.fillStyle = grd;
      g.fillRect(x, 0, 16, s);
    }
  }, 6, 2, false);

  // 6. Rich Walnut Wood Grain (for Onyx RCR Tank Cover)
  const woodMap = makeCanvasTex(256, (g, s) => {
    const grd = g.createLinearGradient(0, 0, 0, s);
    grd.addColorStop(0, '#5a351c');
    grd.addColorStop(0.5, '#7c4a26');
    grd.addColorStop(1, '#4d2b15');
    g.fillStyle = grd;
    g.fillRect(0, 0, s, s);
    for (let i = 0; i < 65; i++) {
      g.strokeStyle = i % 2 === 0 ? 'rgba(38,18,6,0.34)' : 'rgba(165,108,58,0.22)';
      g.lineWidth = 1.5 + (i % 4);
      g.beginPath();
      const y0 = (i / 65) * s;
      g.moveTo(0, y0);
      g.bezierCurveTo(s * 0.33, y0 + Math.sin(i) * 9, s * 0.66, y0 - Math.cos(i) * 9, s, y0);
      g.stroke();
    }
  }, 1, 1, true);

  // 7. Glowing TFT Cockpit Telemetry Screen
  const tftMap = makeCanvasTex(256, (g, s) => {
    g.fillStyle = '#040914';
    g.fillRect(0, 0, s, s);
    // Cyan accent bar
    g.fillStyle = '#0ea5e9';
    g.fillRect(10, 12, s - 20, 8);
    // Battery bars
    for (let i = 0; i < 6; i++) {
      g.fillStyle = i < 5 ? '#22c55e' : '#334155';
      g.fillRect(16 + i * 24, 34, 18, 22);
    }
    // Speed digits
    g.fillStyle = '#f8fafc';
    g.font = 'bold 92px monospace';
    g.textAlign = 'center';
    g.fillText('48', s * 0.5, 152);
    g.fillStyle = '#38bdf8';
    g.font = 'bold 24px monospace';
    g.fillText('MPH  •  72.8V', s * 0.5, 198);
    // Power bar
    g.fillStyle = '#f97316';
    g.fillRect(20, 218, s - 64, 16);
  }, 1, 1, true);

  // 8. Diamond-Plate / EVA Deck Grip Bump
  const deckGripBump = makeCanvasTex(128, (g, s) => {
    g.fillStyle = '#383838';
    g.fillRect(0, 0, s, s);
    g.fillStyle = '#c8c8c8';
    for (let y = 0; y < s; y += 16) {
      for (let x = 0; x < s; x += 16) {
        g.beginPath();
        g.moveTo(x + 8, y + 2);
        g.lineTo(x + 14, y + 8);
        g.lineTo(x + 8, y + 14);
        g.lineTo(x + 2, y + 8);
        g.closePath();
        g.fill();
      }
    }
  }, 10, 4, false);

  // 9. Fine Brushed CNC Billet Aluminum Grain Bump
  const brushedMetalBump = makeCanvasTex(256, (g, s) => {
    g.fillStyle = '#808080';
    g.fillRect(0, 0, s, s);
    for (let y = 0; y < s; y += 2) {
      const v = 104 + ((y * 37) % 48);
      g.fillStyle = `rgb(${v},${v},${v})`;
      g.fillRect(0, y, s, 1);
    }
  }, 4, 4, false);

  // 10. Automotive Metallic Clearcoat Micro-Flake Bump
  const metallicFlakeBump = makeCanvasTex(256, (g, s) => {
    g.fillStyle = '#808080';
    g.fillRect(0, 0, s, s);
    for (let i = 0; i < 4200; i++) {
      const x = (i * 67) % s;
      const y = (i * 139 + ((i >> 3) * 17)) % s;
      const v = 90 + (i * 53) % 76;
      g.fillStyle = `rgb(${v},${v},${v})`;
      g.fillRect(x, y, 2, 2);
    }
  }, 6, 6, false);

  return {
    carbonMap,
    tireKnobbyBump,
    tireStreetBump,
    rotorMap,
    seatBump,
    woodMap,
    tftMap,
    deckGripBump,
    brushedMetalBump,
    metallicFlakeBump,
    dispose() {
      carbonMap.dispose();
      tireKnobbyBump.dispose();
      tireStreetBump.dispose();
      rotorMap.dispose();
      seatBump.dispose();
      woodMap.dispose();
      tftMap.dispose();
      deckGripBump.dispose();
      brushedMetalBump.dispose();
      metallicFlakeBump.dispose();
    },
  };
}

function arrColor(THREE, rgb, fallbackHex) {
  if (Array.isArray(rgb) && rgb.length >= 3) {
    return new THREE.Color(rgb[0], rgb[1], rgb[2]);
  }
  return new THREE.Color(fallbackHex);
}

// Helper: creates a mesh tagged with partKey & materialRole so showroom.html shaders work cleanly
function makeMesh(THREE, geo, mat, name, partKey, matRole) {
  const m = new THREE.Mesh(geo, mat);
  m.name = name;
  m.castShadow = true;
  m.receiveShadow = true;
  m.userData.partKey = partKey;
  m.userData.matRole = matRole;
  return m;
}

// Helper: cylinder connecting two 3D points
function makeTube(THREE, p0, p1, rTop, rBot, mat, name, partKey, matRole, segs = 14) {
  const a = new THREE.Vector3(p0[0], p0[1], p0[2]);
  const b = new THREE.Vector3(p1[0], p1[1], p1[2]);
  const dir = new THREE.Vector3().subVectors(b, a);
  const len = Math.max(dir.length(), 0.001);
  const geo = new THREE.CylinderGeometry(rTop, rBot, len, segs);
  const m = makeMesh(THREE, geo, mat, name, partKey, matRole);
  m.position.copy(a).add(b).multiplyScalar(0.5);
  m.quaternion.setFromUnitVectors(new THREE.Vector3(0, 1, 0), dir.normalize());
  return m;
}

// Helper: smooth curved tube along 3D waypoints
function makeCurveTube(THREE, pts, radius, mat, name, partKey, matRole, tubularSegs = 24, radialSegs = 12) {
  const vecs = pts.map((p) => new THREE.Vector3(p[0], p[1], p[2]));
  const curve = new THREE.CatmullRomCurve3(vecs);
  const geo = new THREE.TubeGeometry(curve, tubularSegs, radius, radialSegs, false);
  return makeMesh(THREE, geo, mat, name, partKey, matRole);
}

// Helper: extruded 2D silhouette centered on Z=0
function makeExtruded(THREE, points2d, depth, bevelSize, mat, name, partKey, matRole, hole2d = null) {
  const shape = new THREE.Shape();
  shape.moveTo(points2d[0][0], points2d[0][1]);
  for (let i = 1; i < points2d.length; i++) {
    shape.lineTo(points2d[i][0], points2d[i][1]);
  }
  shape.closePath();
  if (hole2d && hole2d.length >= 3) {
    const hole = new THREE.Path();
    hole.moveTo(hole2d[0][0], hole2d[0][1]);
    for (let i = 1; i < hole2d.length; i++) {
      hole.lineTo(hole2d[i][0], hole2d[i][1]);
    }
    hole.closePath();
    shape.holes.push(hole);
  }
  const geo = new THREE.ExtrudeGeometry(shape, {
    depth,
    bevelEnabled: bevelSize > 0,
    bevelThickness: bevelSize,
    bevelSize: bevelSize,
    bevelSegments: 3,
    curveSegments: 12,
  });
  geo.translate(0, 0, -depth * 0.5);
  return makeMesh(THREE, geo, mat, name, partKey, matRole);
}

// Helper: realistic helical coil spring + central hydraulic damper
function buildCoilShock(THREE, p0, p1, radius, coils, mats, namePrefix) {
  const g = new THREE.Group();
  const a = new THREE.Vector3(p0[0], p0[1], p0[2]);
  const b = new THREE.Vector3(p1[0], p1[1], p1[2]);
  const axis = new THREE.Vector3().subVectors(b, a);
  const len = Math.max(axis.length(), 0.05);
  const dir = axis.clone().normalize();
  const up = Math.abs(dir.y) < 0.9 ? new THREE.Vector3(0, 1, 0) : new THREE.Vector3(1, 0, 0);
  const u = new THREE.Vector3().crossVectors(dir, up).normalize();
  const v = new THREE.Vector3().crossVectors(dir, u).normalize();

  // Inner hydraulic damper shaft + cylinder
  g.add(makeTube(THREE, p0, p1, radius * 0.36, radius * 0.36, mats.chrome, `${namePrefix}_shaft`, 'suspension', 'chrome', 10));
  const mid = a.clone().lerp(b, 0.58);
  g.add(makeTube(THREE, [a.x, a.y, a.z], [mid.x, mid.y, mid.z], radius * 0.62, radius * 0.62, mats.frame, `${namePrefix}_body`, 'suspension', 'frame', 12));

  // Helical coil spring
  const pts = [];
  const steps = coils * 10;
  for (let i = 0; i <= steps; i++) {
    const t = i / steps;
    const ang = t * coils * Math.PI * 2;
    const base = a.clone().lerp(b, 0.12 + t * 0.76);
    const pt = base
      .addScaledVector(u, Math.cos(ang) * radius)
      .addScaledVector(v, Math.sin(ang) * radius);
    pts.push(pt);
  }
  const curve = new THREE.CatmullRomCurve3(pts);
  const wireR = Math.max(0.008, radius * 0.24);
  const springGeo = new THREE.TubeGeometry(curve, steps, wireR, 7, false);
  g.add(makeMesh(THREE, springGeo, mats.accent, `${namePrefix}_spring`, 'suspension', 'fork_anodized'));
  return g;
}

// Helper: curved hugger / MX fender arc around wheel center
function makeArcFender(THREE, cx, cy, r, startDeg, endDeg, width, thickness, mat, name, partKey, matRole) {
  const steps = 14;
  const pts = [];
  for (let i = 0; i <= steps; i++) {
    const a = THREE.MathUtils.degToRad(startDeg + (endDeg - startDeg) * (i / steps));
    pts.push([cx + Math.cos(a) * r, cy + Math.sin(a) * r]);
  }
  for (let i = steps; i >= 0; i--) {
    const a = THREE.MathUtils.degToRad(startDeg + (endDeg - startDeg) * (i / steps));
    pts.push([cx + Math.cos(a) * (r - thickness), cy + Math.sin(a) * (r - thickness)]);
  }
  return makeExtruded(THREE, pts, width, 0.006, mat, name, partKey, matRole);
}

// Helper: detailed realistic wheel (spin group + stationary caliper)
function buildWheelAssembly(THREE, root, opts, mats) {
  const {
    cx, cy, cz = 0,
    outerR,
    tireW,
    namePrefix, // 'front_wheel' | 'rear_wheel' | 'main_wheel'
    isKnobby = true,
    isHubMotor = false,
    isSolidDisc = false,
    isCastAlloy = false,
    hasRotor = true,
    hasSprocket = false,
    caliperSide = 1,
    partKey = 'brakes',
  } = opts;

  const spinGroup = new THREE.Group();
  spinGroup.name = `${namePrefix}_pivot`;
  spinGroup.position.set(cx, cy, cz);
  spinGroup.userData.isSpinWheel = true;
  spinGroup.userData.origPos = spinGroup.position.clone();
  spinGroup.userData.partKey = isHubMotor ? 'motor' : partKey;

  const tubeR = Math.min(outerR * 0.34, Math.max(0.055, tireW * 0.48));
  const rimR = outerR - tubeR;

  // Tire carcass torus scaled along Z to match exact tire width
  const tireGeo = new THREE.TorusGeometry(rimR + tubeR * 0.42, tubeR * 0.62, 18, 42);
  tireGeo.scale(1, 1, Math.max(0.65, (tireW * 0.52) / (tubeR * 0.62)));
  const tireMat = isKnobby ? mats.tireKnobby : mats.tireStreet;
  spinGroup.add(makeMesh(THREE, tireGeo, tireMat, `${namePrefix}_tire`, partKey, 'tire_rubber'));

  // Distinct knobby tread blocks around perimeter for MX / off-road / fat-tire authenticity
  if (isKnobby) {
    const lugCount = 26;
    const lugGeo = new THREE.BoxGeometry(0.032, 0.024, tireW * 0.36);
    for (let i = 0; i < lugCount; i++) {
      const ang = (i / lugCount) * Math.PI * 2;
      const zOff = (i % 2 === 0 ? 1 : -1) * tireW * 0.19;
      const lug = makeMesh(THREE, lugGeo, tireMat, `${namePrefix}_lug_${i}`, partKey, 'tire_rubber');
      lug.position.set(Math.cos(ang) * (outerR - 0.008), Math.sin(ang) * (outerR - 0.008), zOff);
      lug.rotation.z = ang + Math.PI * 0.5;
      spinGroup.add(lug);
    }
  }

  // Rim barrel + anodized outer lip
  const rimGeo = new THREE.TorusGeometry(rimR * 0.94, Math.max(0.018, rimR * 0.085), 12, 36);
  rimGeo.scale(1, 1, (tireW * 0.38) / Math.max(0.018, rimR * 0.085));
  spinGroup.add(makeMesh(THREE, rimGeo, mats.rim, `${namePrefix}_rim`, partKey, 'rim_disc'));

  if (isSolidDisc) {
    // BMW CE 04 signature solid aerodynamic disc wheel!
    const discGeo = new THREE.CylinderGeometry(rimR * 0.90, rimR * 0.90, tireW * 0.34, 36);
    discGeo.rotateX(Math.PI / 2);
    spinGroup.add(makeMesh(THREE, discGeo, mats.rim, `${namePrefix}_solid_disc`, partKey, 'rim_disc'));
    const hubCapGeo = new THREE.CylinderGeometry(rimR * 0.28, rimR * 0.32, tireW * 0.42, 20);
    hubCapGeo.rotateX(Math.PI / 2);
    spinGroup.add(makeMesh(THREE, hubCapGeo, mats.frame, `${namePrefix}_hubcap`, partKey, 'frame'));
  } else if (isHubMotor) {
    // Direct-drive brushless hub motor housing with cooling side plates
    const motorR = rimR * 0.72;
    const motorGeo = new THREE.CylinderGeometry(motorR, motorR, tireW * 0.62, 28);
    motorGeo.rotateX(Math.PI / 2);
    spinGroup.add(makeMesh(THREE, motorGeo, mats.motor, `${namePrefix}_hub_motor`, 'motor', 'motor'));
    const ringAccentGeo = new THREE.TorusGeometry(motorR * 0.86, 0.012, 8, 28);
    for (const s of [-1, 1]) {
      const rMesh = makeMesh(THREE, ringAccentGeo, mats.accent, `${namePrefix}_motor_ring_${s}`, 'motor', 'fork_anodized');
      rMesh.position.z = s * tireW * 0.32;
      spinGroup.add(rMesh);
    }
  } else if (isCastAlloy) {
    // Sport motorcycle 5-spoke split cast alloy wheel
    const hubGeo = new THREE.CylinderGeometry(rimR * 0.24, rimR * 0.24, tireW * 0.54, 18);
    hubGeo.rotateX(Math.PI / 2);
    spinGroup.add(makeMesh(THREE, hubGeo, mats.rim, `${namePrefix}_hub`, partKey, 'rim_disc'));
    for (let i = 0; i < 5; i++) {
      const ang = (i / 5) * Math.PI * 2;
      for (const delta of [-0.14, 0.14]) {
        const a = ang + delta;
        const spoke = makeTube(
          THREE,
          [Math.cos(ang) * rimR * 0.18, Math.sin(ang) * rimR * 0.18, 0],
          [Math.cos(a) * rimR * 0.90, Math.sin(a) * rimR * 0.90, 0],
          0.015, 0.022, mats.rim, `${namePrefix}_cast_${i}`, partKey, 'rim_disc', 8
        );
        spinGroup.add(spoke);
      }
    }
  } else {
    // Authentic 24-spoke cross-laced wire wheel + brass nipples + valve stem
    const hubGeo = new THREE.CylinderGeometry(rimR * 0.21, rimR * 0.21, tireW * 0.58, 22);
    hubGeo.rotateX(Math.PI / 2);
    spinGroup.add(makeMesh(THREE, hubGeo, mats.accent, `${namePrefix}_hub`, partKey, 'fork_anodized'));
    const spokeCount = 24;
    for (let i = 0; i < spokeCount; i++) {
      const a0 = (i / spokeCount) * Math.PI * 2;
      const zSide = (i % 2 === 0 ? 1 : -1) * tireW * 0.23;
      const a1 = a0 + (i % 2 === 0 ? 0.34 : -0.34);
      spinGroup.add(makeTube(
        THREE,
        [Math.cos(a0) * rimR * 0.18, Math.sin(a0) * rimR * 0.18, zSide],
        [Math.cos(a1) * rimR * 0.91, Math.sin(a1) * rimR * 0.91, 0],
        0.0042, 0.0042, mats.chrome, `${namePrefix}_spoke_${i}`, partKey, 'chrome', 6
      ));
    }
  }

  // Rim valve stem for real-world mechanical fidelity
  spinGroup.add(makeTube(
    THREE,
    [0, rimR * 0.88, 0],
    [0, rimR * 0.72, 0],
    0.006, 0.005, mats.chrome, `${namePrefix}_valve_stem`, partKey, 'chrome', 8
  ));

  // Axle bolt + anodized axle block nut
  const axleGeo = new THREE.CylinderGeometry(0.019, 0.019, tireW * 0.98, 14);
  axleGeo.rotateX(Math.PI / 2);
  spinGroup.add(makeMesh(THREE, axleGeo, mats.chrome, `${namePrefix}_axle`, partKey, 'chrome'));

  // Cross-drilled floating brake rotor with anodized inner spider & 6 floating buttons
  if (hasRotor) {
    const rotorR = Math.min(rimR * 0.74, outerR * 0.54);
    const rotorGeo = new THREE.CylinderGeometry(rotorR, rotorR, 0.011, 32);
    rotorGeo.rotateX(Math.PI / 2);
    const rotor = makeMesh(THREE, rotorGeo, mats.rotor, `${namePrefix}_rotor`, 'brakes', 'rotor');
    rotor.position.z = caliperSide * (tireW * 0.38 + 0.015);
    spinGroup.add(rotor);

    const carrierGeo = new THREE.CylinderGeometry(rotorR * 0.58, rotorR * 0.58, 0.014, 18);
    carrierGeo.rotateX(Math.PI / 2);
    const carrier = makeMesh(THREE, carrierGeo, mats.frame, `${namePrefix}_rotor_carrier`, 'brakes', 'frame');
    carrier.position.z = caliperSide * (tireW * 0.38 + 0.016);
    spinGroup.add(carrier);

    const buttonGeo = new THREE.CylinderGeometry(0.014, 0.014, 0.018, 10);
    buttonGeo.rotateX(Math.PI / 2);
    for (let b = 0; b < 6; b++) {
      const ba = (b / 6) * Math.PI * 2;
      const btn = makeMesh(THREE, buttonGeo, mats.accent, `${namePrefix}_rotor_btn_${b}`, 'brakes', 'fork_anodized');
      btn.position.set(Math.cos(ba) * rotorR * 0.58, Math.sin(ba) * rotorR * 0.58, caliperSide * (tireW * 0.38 + 0.016));
      spinGroup.add(btn);
    }

    // Stationary radial 4-piston CNC caliper + brake pad backing + banjo bolt mounted to root
    const calGeo = new THREE.BoxGeometry(rotorR * 0.44, rotorR * 0.30, 0.048);
    const cal = makeMesh(THREE, calGeo, mats.caliper, `${namePrefix}_caliper`, 'brakes', 'caliper');
    cal.position.set(cx + rotorR * 0.56, cy + rotorR * 0.56, cz + caliperSide * (tireW * 0.38 + 0.022));
    cal.rotation.z = -0.65;
    root.add(cal);

    const pistonGeo = new THREE.CylinderGeometry(rotorR * 0.08, rotorR * 0.08, 0.054, 12);
    pistonGeo.rotateX(Math.PI / 2);
    const piston = makeMesh(THREE, pistonGeo, mats.chrome, `${namePrefix}_caliper_piston`, 'brakes', 'chrome');
    piston.position.set(cx + rotorR * 0.58, cy + rotorR * 0.58, cz + caliperSide * (tireW * 0.38 + 0.024));
    root.add(piston);
  }

  // Rear drive sprocket for chain/belt mid-drive e-motos & e-MTBs
  if (hasSprocket) {
    const sprR = rimR * 0.56;
    const sprGeo = new THREE.CylinderGeometry(sprR, sprR, 0.012, 28);
    sprGeo.rotateX(Math.PI / 2);
    const spr = makeMesh(THREE, sprGeo, mats.accent, `${namePrefix}_sprocket`, 'motor', 'fork_anodized');
    spr.position.z = -caliperSide * (tireW * 0.38 + 0.016);
    spinGroup.add(spr);
  }

  root.add(spinGroup);
  return spinGroup;
}

// Helper: Handlebars, grips, brake levers, TFT screen, and turn signals
function buildCockpit(THREE, root, x, y, width, sweep, mats, hasTft = true) {
  const half = width * 0.5;
  // Curved riser bar
  root.add(makeCurveTube(THREE, [
    [x - sweep, y + 0.04, -half],
    [x - sweep * 0.35, y + 0.045, -half * 0.42],
    [x, y, -0.05],
    [x, y, 0.05],
    [x - sweep * 0.35, y + 0.045, half * 0.42],
    [x - sweep, y + 0.04, half],
  ], 0.017, mats.frame, 'cockpit_bars', 'cockpit', 'frame', 20, 10));

  // Rubber grips + hydraulic brake master cylinders + levers + bar-end mirrors & signals
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE,
      [x - sweep * 0.72, y + 0.042, s * (half * 0.68)],
      [x - sweep, y + 0.04, s * half],
      0.024, 0.024, mats.tireStreet, `cockpit_grip_${s}`, 'cockpit', 'tire_rubber', 12
    ));
    // Hydraulic brake reservoir housing + anodized clamp
    const res = makeMesh(THREE, new THREE.BoxGeometry(0.036, 0.026, 0.046), mats.frame, `cockpit_master_cyl_${s}`, 'brakes', 'frame');
    res.position.set(x - sweep * 0.60 + 0.02, y + 0.056, s * (half * 0.61));
    root.add(res);
    root.add(makeTube(THREE,
      [x - sweep * 0.65 + 0.04, y + 0.032, s * (half * 0.64)],
      [x - sweep * 0.90 + 0.055, y + 0.024, s * (half * 0.92)],
      0.008, 0.006, mats.chrome, `cockpit_lever_${s}`, 'cockpit', 'chrome', 8
    ));
    // Compact bar-end stalk mirror on left side
    if (s < 0) {
      root.add(makeTube(THREE,
        [x - sweep * 0.65, y + 0.055, s * (half * 0.62)],
        [x - sweep * 0.72, y + 0.165, s * (half * 0.80)],
        0.006, 0.006, mats.frame, 'cockpit_mirror_stalk', 'cockpit', 'frame', 8
      ));
      const mirHousing = makeMesh(THREE, new THREE.BoxGeometry(0.022, 0.056, 0.095), mats.frame, 'cockpit_mirror_housing', 'cockpit', 'frame');
      mirHousing.position.set(x - sweep * 0.72, y + 0.175, s * (half * 0.86));
      mirHousing.rotation.y = 0.25;
      root.add(mirHousing);
    }
    const sigGeo = new THREE.SphereGeometry(0.022, 12, 12);
    const sigName = s < 0 ? 'signal_left_front' : 'signal_right_front';
    const sig = makeMesh(THREE, sigGeo, mats.signalOff, sigName, 'cockpit', sigName);
    sig.position.set(x - sweep + 0.01, y + 0.04, s * (half + 0.018));
    root.add(sig);
  }

  // Billet CNC handlebar clamp riser
  const clamp = makeMesh(THREE, new THREE.BoxGeometry(0.056, 0.045, 0.092), mats.accent, 'cockpit_cnc_clamp', 'cockpit', 'fork_anodized');
  clamp.position.set(x, y - 0.004, 0);
  root.add(clamp);

  // Color TFT Dash Cluster
  if (hasTft) {
    const bezel = makeMesh(THREE, new THREE.BoxGeometry(0.04, 0.075, 0.13), mats.frame, 'cockpit_tft_bezel', 'cockpit', 'frame');
    bezel.position.set(x + 0.045, y + 0.055, 0);
    bezel.rotation.z = 0.45;
    root.add(bezel);
    const screen = makeMesh(THREE, new THREE.PlaneGeometry(0.11, 0.062), mats.tft, 'cockpit_tft_screen', 'cockpit', 'tft');
    screen.position.set(x + 0.024, y + 0.064, 0);
    screen.rotation.y = -Math.PI / 2;
    screen.rotation.x = 0.45;
    root.add(screen);
  }
}

// Helper: Front headlight(s) + rear brake light + rear turn signals
function buildOptics(THREE, root, opts, mats) {
  const {
    hlX, hlY,
    tailX, tailY,
    hasDual = false,
    hasRound = false,
    haloRing = false,
    hasWindscreen = false,
  } = opts;

  if (hasDual) {
    // Dual bug-eye round LED projectors (Kaabo Wolf King GTR, Dualtron X, Grizzly)
    for (const z of [-0.095, 0.095]) {
      const can = makeMesh(THREE, new THREE.CylinderGeometry(0.062, 0.055, 0.09, 18), mats.frame, `headlight_can_${z}`, 'cockpit', 'frame');
      can.rotation.z = Math.PI / 2;
      can.position.set(hlX - 0.03, hlY, z);
      root.add(can);
      const lens = makeMesh(THREE, new THREE.CylinderGeometry(0.056, 0.056, 0.018, 18), mats.headlight, `headlight_lens_${z}`, 'cockpit', 'headlight');
      lens.rotation.z = Math.PI / 2;
      lens.position.set(hlX + 0.016, hlY, z);
      root.add(lens);
    }
  } else if (hasRound) {
    // Classic oversized round café/scrambler/NIU moto LED headlight with DRL ring
    const can = makeMesh(THREE, new THREE.CylinderGeometry(0.095, 0.075, 0.11, 24), mats.frame, 'headlight_bucket', 'cockpit', 'frame');
    can.rotation.z = Math.PI / 2;
    can.position.set(hlX - 0.04, hlY, 0);
    root.add(can);
    const lens = makeMesh(THREE, new THREE.CylinderGeometry(0.086, 0.086, 0.02, 24), mats.headlight, 'headlight_lens', 'cockpit', 'headlight');
    lens.rotation.z = Math.PI / 2;
    lens.position.set(hlX + 0.016, hlY, 0);
    root.add(lens);
    if (haloRing) {
      const ring = makeMesh(THREE, new THREE.TorusGeometry(0.082, 0.011, 10, 28), mats.headlight, 'headlight_halo', 'cockpit', 'headlight');
      ring.rotation.y = Math.PI / 2;
      ring.position.set(hlX + 0.025, hlY, 0);
      root.add(ring);
    }
  } else {
    // Sleek modern LED bar / angular moto projector
    const mask = makeMesh(THREE, new THREE.BoxGeometry(0.065, 0.085, 0.175), mats.frame, 'headlight_housing', 'cockpit', 'frame');
    mask.position.set(hlX - 0.02, hlY, 0);
    root.add(mask);
    const lens = makeMesh(THREE, new THREE.BoxGeometry(0.022, 0.052, 0.148), mats.headlight, 'headlight_bar', 'cockpit', 'headlight');
    lens.position.set(hlX + 0.014, hlY, 0);
    root.add(lens);
  }

  // Optional clear tinted touring / maxi-scooter windscreen
  if (hasWindscreen) {
    const ws = makeMesh(THREE, new THREE.BoxGeometry(0.018, 0.34, 0.30), mats.windscreen, 'cockpit_windscreen', 'cockpit', 'windscreen');
    ws.position.set(hlX - 0.06, hlY + 0.24, 0);
    ws.rotation.z = 0.56;
    root.add(ws);
  }

  // Flush LED taillight + rear amber turn signals
  const tail = makeMesh(THREE, new THREE.BoxGeometry(0.028, 0.044, 0.155), mats.taillight, 'taillight_bar', 'cockpit', 'taillight');
  tail.position.set(tailX, tailY, 0);
  root.add(tail);

  for (const s of [-1, 1]) {
    const rSigName = s < 0 ? 'signal_left_rear' : 'signal_right_rear';
    const rSig = makeMesh(THREE, new THREE.SphereGeometry(0.024, 10, 10), mats.signalOff, rSigName, 'cockpit', rSigName);
    rSig.position.set(tailX, tailY - 0.01, s * 0.115);
    root.add(rSig);
  }
}

// =====================================================================
// CHASSIS BUILDER 1: MX DIRT ENDURO (Sur-Ron, Talaria, E-Ride, Stark, Altis, KTM)
// =====================================================================
function buildEmotoMxDirt(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.0;
  const ws = cfg.wheelScale || 1.0;
  const tw = cfg.tireWidthScale || 1.0;
  const isStark = v.includes('STARK');
  const isXxx = v.includes('TALARIA_XXX');
  const isFullMx = isStark || v.includes('STORM_BEE') || v.includes('KTM') || v.includes('KOMODO') || v.includes('ALTIS');

  const frontR = (isFullMx ? 0.44 : 0.41) * ws;
  const rearR = (isFullMx ? 0.41 : 0.39) * ws;
  const fX = 0.94 * ls;
  const rX = -0.92 * ls;
  const axleY = -0.34;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: frontR, tireW: 0.16 * tw, namePrefix: 'front_wheel',
    isKnobby: !isXxx, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: rearR, tireW: 0.20 * tw, namePrefix: 'rear_wheel',
    isKnobby: !isXxx, hasRotor: true, hasSprocket: true, caliperSide: 1, partKey: 'frame',
  }, mats);

  // Twin-spar forged aluminum perimeter frame
  for (const s of [-1, 1]) {
    root.add(makeCurveTube(THREE, [
      [0.48 * ls, 0.42, s * 0.04],
      [0.18 * ls, 0.33, s * 0.115],
      [-0.18 * ls, 0.14, s * 0.12],
      [-0.25 * ls, -0.15, s * 0.11],
    ], isFullMx ? 0.036 : 0.030, mats.frame, `frame_spar_${s}`, 'frame', 'frame', 18, 10));

    // Rear subframe rails
    root.add(makeTube(THREE, [-0.15 * ls, 0.22, s * 0.085], [-0.78 * ls, 0.36, s * 0.06], 0.018, 0.022, mats.frame, `subframe_top_${s}`, 'frame', 'frame'));
    root.add(makeTube(THREE, [-0.24 * ls, -0.10, s * 0.10], [-0.62 * ls, 0.28, s * 0.075], 0.015, 0.018, mats.frame, `subframe_diag_${s}`, 'frame', 'frame'));

    // Tapered motocross swingarm
    root.add(makeTube(THREE, [-0.24 * ls, -0.15, s * 0.11], [rX, axleY, s * 0.125], 0.026, 0.040, mats.frame, `swingarm_${s}`, 'frame', 'frame'));

    // Inverted USD fork (upper anodized tube + chrome lower stanchion)
    root.add(makeTube(THREE, [0.51 * ls, 0.56, s * 0.105], [0.74 * ls, 0.06, s * 0.105], 0.032, 0.032, mats.accent, `fork_upper_${s}`, 'suspension', 'fork_anodized'));
    root.add(makeTube(THREE, [0.74 * ls, 0.06, s * 0.105], [fX, axleY, s * 0.105], 0.024, 0.024, mats.chrome, `fork_lower_${s}`, 'suspension', 'chrome'));

    // CNC MX Footpegs
    root.add(makeTube(THREE, [-0.28 * ls, -0.24, s * 0.11], [-0.28 * ls, -0.24, s * 0.26], 0.016, 0.016, mats.chrome, `footpeg_${s}`, 'frame', 'chrome'));
  }

  // Headtube + lower cradle + CNC skid plate
  root.add(makeTube(THREE, [0.50 * ls, 0.52, 0], [0.43 * ls, 0.28, 0], 0.042, 0.042, mats.frame, 'frame_headtube', 'frame', 'frame'));
  root.add(makeCurveTube(THREE, [
    [0.44 * ls, 0.32, 0], [0.28 * ls, -0.02, 0], [0.04 * ls, -0.24, 0], [-0.24 * ls, -0.20, 0]
  ], 0.036, mats.frame, 'frame_cradle', 'frame', 'frame'));

  // Triple clamps
  for (const ty of [0.52, 0.34]) {
    const tx = ty > 0.4 ? 0.52 * ls : 0.60 * ls;
    const clamp = makeMesh(THREE, new THREE.BoxGeometry(0.08, 0.026, 0.25), mats.accent, `triple_clamp_${ty}`, 'suspension', 'fork_anodized');
    clamp.position.set(tx, ty, 0);
    root.add(clamp);
  }

  // Rear linkage helical coil shock
  root.add(buildCoilShock(THREE, [-0.14 * ls, 0.20, 0], [-0.36 * ls, -0.18, 0], 0.042, 7, mats, 'rear_shock'));

  // Upright vertical removable battery pack + top pull handle
  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.28 * ls, 0.44, 0.19), mats.battery, 'battery_pack', 'battery', 'battery');
  batt.position.set(0.11 * ls, 0.10, 0);
  batt.rotation.z = -0.22;
  root.add(batt);

  // Mid-drive brushless motor + finned front FOC controller
  const motor = makeMesh(THREE, new THREE.CylinderGeometry(0.115, 0.115, 0.22, 22), mats.motor, 'mid_drive_motor', 'motor', 'motor');
  motor.rotation.x = Math.PI / 2;
  motor.position.set(-0.15 * ls, -0.14, 0);
  root.add(motor);

  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.11, 0.17, 0.15), mats.controller, 'foc_controller', 'controller', 'controller');
  ctrl.position.set(0.36 * ls, 0.06, 0);
  ctrl.rotation.z = 0.35;
  root.add(ctrl);

  // Drive chain/belt run
  root.add(makeTube(THREE, [-0.15 * ls, -0.06, -0.12], [rX, axleY + 0.14, -0.12], 0.011, 0.011, mats.frame, 'drive_chain_top', 'motor', 'frame'));
  root.add(makeTube(THREE, [-0.15 * ls, -0.22, -0.12], [rX, axleY - 0.14, -0.12], 0.011, 0.011, mats.frame, 'drive_chain_bot', 'motor', 'frame'));

  // Sculpted angled MX radiator shrouds + side number plates (ExtrudeGeometry!)
  const shroudPts = isStark
    ? [[0.50 * ls, 0.42], [0.34 * ls, 0.50], [-0.04 * ls, 0.42], [-0.18 * ls, 0.24], [0.16 * ls, 0.16], [0.46 * ls, 0.24]]
    : [[0.47 * ls, 0.39], [0.28 * ls, 0.46], [-0.08 * ls, 0.35], [-0.10 * ls, 0.18], [0.22 * ls, 0.12], [0.44 * ls, 0.22]];
  for (const s of [-1, 1]) {
    const shroud = makeExtruded(THREE, shroudPts, 0.034, 0.012, mats.body, `mx_shroud_${s}`, 'frame', 'body_paint');
    shroud.position.z = s * 0.128;
    root.add(shroud);

    // Rear side number plate
    const plate = makeExtruded(THREE, [
      [-0.18 * ls, 0.34], [-0.62 * ls, 0.39], [-0.78 * ls, 0.34], [-0.52 * ls, 0.20], [-0.22 * ls, 0.18]
    ], 0.025, 0.008, mats.body, `rear_plate_${s}`, 'frame', 'body_paint');
    plate.position.z = s * 0.105;
    root.add(plate);
  }

  // High-clearance MX front dirt beak + rear sweeping tail fender
  const frontBeak = makeExtruded(THREE, [
    [0.54 * ls, 0.30], [0.80 * ls, 0.35], [1.14 * ls, 0.30], [1.10 * ls, 0.26], [0.76 * ls, 0.29], [0.54 * ls, 0.25]
  ], 0.14, 0.01, mats.body, 'mx_front_beak', 'frame', 'body_paint');
  root.add(frontBeak);

  const rearTail = makeExtruded(THREE, [
    [-0.50 * ls, 0.37], [-0.88 * ls, 0.45], [-1.18 * ls, 0.47], [-1.14 * ls, 0.42], [-0.84 * ls, 0.38], [-0.52 * ls, 0.32]
  ], 0.13, 0.01, mats.body, 'mx_rear_tail', 'frame', 'body_paint');
  root.add(rearTail);

  // Sculpted flat MX saddle
  const seat = makeExtruded(THREE, [
    [0.24 * ls, 0.46], [0.02 * ls, 0.39], [-0.36 * ls, 0.39], [-0.74 * ls, 0.43], [-0.72 * ls, 0.35], [0.18 * ls, 0.35]
  ], 0.15, 0.022, mats.seat, 'mx_saddle', 'frame', 'seat_leather');
  root.add(seat);

  // Front MX number plate cowl
  const plateFront = makeMesh(THREE, new THREE.BoxGeometry(0.035, 0.22, 0.18), mats.body, 'mx_front_plate', 'cockpit', 'body_paint');
  plateFront.position.set(0.60 * ls, 0.47, 0);
  plateFront.rotation.z = 0.26;
  root.add(plateFront);

  buildCockpit(THREE, root, 0.48 * ls, 0.65, 0.74, 0.08, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.64 * ls, hlY: 0.44, tailX: -0.94 * ls, tailY: 0.40,
    hasDual: cfg.hasDualHeadlights, hasRound: cfg.hasRoundHeadlight,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 2: STEALTH / CAKE KALK / VOLCON GRUNT MONOCOQUE
// =====================================================================
function buildEmotoStealthMonocoque(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.0;
  const ws = cfg.wheelScale || 1.0;
  const tw = cfg.tireWidthScale || 1.0;
  const isCake = v.includes('CAKE');
  const isVolcon = v.includes('VOLCON');

  const wheelR = (isVolcon ? 0.40 : 0.42) * ws;
  const tireW = (isVolcon ? 0.36 : 0.20) * tw;
  const fX = 0.94 * ls;
  const rX = -0.92 * ls;
  const axleY = -0.34;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: true, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: tireW * 1.08, namePrefix: 'rear_wheel',
    isKnobby: true, isHubMotor: !isCake && !isVolcon, hasRotor: true, hasSprocket: isCake || isVolcon,
    caliperSide: 1, partKey: !isCake && !isVolcon ? 'motor' : 'frame',
  }, mats);

  if (isCake) {
    // CAKE KALK: Iconic flat horizontal CNC aluminum beam + stark Swedish white flat tank & tail + Ohlins gold USD!
    const beam = makeMesh(THREE, new THREE.BoxGeometry(1.16 * ls, 0.14, 0.13), mats.frame, 'cake_cnc_beam', 'frame', 'frame');
    beam.position.set(-0.08 * ls, 0.34, 0);
    root.add(beam);
    const downBeam = makeMesh(THREE, new THREE.BoxGeometry(0.14, 0.56, 0.12), mats.frame, 'cake_down_beam', 'frame', 'frame');
    downBeam.position.set(0.32 * ls, 0.08, 0);
    downBeam.rotation.z = 0.42;
    root.add(downBeam);
    // Stark flat white top cover & flat rear fender slab
    const topPanel = makeMesh(THREE, new THREE.BoxGeometry(0.86 * ls, 0.055, 0.19), mats.body, 'cake_top_panel', 'frame', 'body_paint');
    topPanel.position.set(0.06 * ls, 0.43, 0);
    root.add(topPanel);
    const rearSlab = makeMesh(THREE, new THREE.BoxGeometry(0.56 * ls, 0.032, 0.16), mats.body, 'cake_rear_slab', 'frame', 'body_paint');
    rearSlab.position.set(-0.78 * ls, 0.39, 0);
    rearSlab.rotation.z = -0.10;
    root.add(rearSlab);
    const batt = makeMesh(THREE, new THREE.BoxGeometry(0.34, 0.38, 0.17), mats.battery, 'cake_battery', 'battery', 'battery');
    batt.position.set(0.06 * ls, 0.04, 0);
    root.add(batt);
    const motor = makeMesh(THREE, new THREE.CylinderGeometry(0.11, 0.11, 0.20, 20), mats.motor, 'cake_motor', 'motor', 'motor');
    motor.rotation.x = Math.PI / 2;
    motor.position.set(-0.22 * ls, -0.16, 0);
    root.add(motor);
  } else if (isVolcon) {
    // VOLCON GRUNT EVO: Exo-tube ranch cage + huge balloon tires + broad fenders
    for (const s of [-1, 1]) {
      root.add(makeCurveTube(THREE, [
        [0.44 * ls, 0.40, s * 0.15],
        [0.10 * ls, 0.42, s * 0.17],
        [-0.58 * ls, 0.34, s * 0.16],
        [-0.40 * ls, -0.16, s * 0.16],
        [0.24 * ls, -0.18, s * 0.16],
        [0.44 * ls, 0.40, s * 0.15],
      ], 0.026, mats.body, `volcon_exo_${s}`, 'frame', 'body_paint', 28, 10));
    }
    const batt = makeMesh(THREE, new THREE.BoxGeometry(0.54 * ls, 0.32, 0.26), mats.battery, 'volcon_battery', 'battery', 'battery');
    batt.position.set(0.0 * ls, 0.05, 0);
    root.add(batt);
    const motor = makeMesh(THREE, new THREE.CylinderGeometry(0.13, 0.13, 0.26, 20), mats.motor, 'volcon_motor', 'motor', 'motor');
    motor.rotation.x = Math.PI / 2;
    motor.position.set(-0.28 * ls, -0.14, 0);
    root.add(motor);
    root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.055, 45, 130, tireW * 0.98, 0.024, mats.frame, 'volcon_fender_f', 'frame', 'frame'));
    root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.055, 55, 155, tireW * 1.04, 0.024, mats.frame, 'volcon_fender_r', 'frame', 'frame'));
  } else {
    // STEALTH BOMBER B-52: Iconic angular faceted sheet-metal monocoque box fuselage!
    const hull = makeExtruded(THREE, [
      [0.48 * ls, 0.44], [0.18 * ls, 0.45], [-0.42 * ls, 0.30], [-0.34 * ls, -0.12], [0.06 * ls, -0.22], [0.46 * ls, 0.20]
    ], 0.21, 0.018, mats.body, 'stealth_b52_monocoque', 'frame', 'body_paint');
    root.add(hull);
    const batt = makeMesh(THREE, new THREE.BoxGeometry(0.46 * ls, 0.30, 0.17), mats.battery, 'stealth_battery', 'battery', 'battery');
    batt.position.set(0.08 * ls, 0.10, 0);
    root.add(batt);
    const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.14, 0.10, 0.16), mats.controller, 'stealth_ctrl', 'controller', 'controller');
    ctrl.position.set(0.32 * ls, -0.05, 0);
    root.add(ctrl);
  }

  // Dual-crown USD forks & swingarm
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [0.50 * ls, 0.56, s * (isVolcon ? 0.18 : 0.105)], [0.74 * ls, 0.06, s * (isVolcon ? 0.18 : 0.105)], 0.032, 0.032, mats.accent, `fork_u_${s}`, 'suspension', 'fork_anodized'));
    root.add(makeTube(THREE, [0.74 * ls, 0.06, s * (isVolcon ? 0.18 : 0.105)], [fX, axleY, s * (isVolcon ? 0.18 : 0.105)], 0.024, 0.024, mats.chrome, `fork_l_${s}`, 'suspension', 'chrome'));
    root.add(makeTube(THREE, [-0.26 * ls, -0.14, s * (isVolcon ? 0.18 : 0.115)], [rX, axleY, s * (isVolcon ? 0.18 : 0.125)], 0.030, 0.038, mats.frame, `swing_${s}`, 'frame', 'frame'));
  }
  root.add(buildCoilShock(THREE, [-0.14 * ls, 0.24, 0], [-0.46 * ls, -0.18, 0], 0.044, 7, mats, 'mono_shock'));

  // Bench saddle
  const seat = makeMesh(THREE, new THREE.BoxGeometry(0.58 * ls, 0.085, 0.19), mats.seat, 'mono_seat', 'frame', 'seat_leather');
  seat.position.set(-0.34 * ls, 0.44, 0);
  root.add(seat);

  buildCockpit(THREE, root, 0.48 * ls, 0.65, 0.74, 0.07, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.62 * ls, hlY: 0.44, tailX: -0.78 * ls, tailY: 0.40,
    hasRound: cfg.hasRoundHeadlight,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 3: STREET / NAKED / ADV ELECTRIC MOTORCYCLE
// (Sondors Metacycle Hollow, Zero DSR/X, Energica Experia, LiveWire Del Mar, Zero FXE, Ryvid)
// =====================================================================
function buildEmotoStreetNaked(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.0;
  const ws = cfg.wheelScale || 1.0;
  const tw = cfg.tireWidthScale || 1.0;
  const isHollow = cfg.hasHollowFrame || v.includes('SONDORS');
  const isTouring = cfg.hasWindscreen || v.includes('DSRX') || v.includes('EXPERIA');
  const isDelMar = v.includes('DEL_MAR');
  const isRyvid = v.includes('RYVID');

  const wheelR = 0.39 * ws;
  const fX = 0.96 * ls;
  const rX = -0.94 * ls;
  const axleY = -0.35;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW: 0.19 * tw, namePrefix: 'front_wheel',
    isKnobby: false, isCastAlloy: true, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: 0.25 * tw, namePrefix: 'rear_wheel',
    isKnobby: false, isCastAlloy: !isHollow, isHubMotor: isHollow, hasRotor: true,
    hasSprocket: !isHollow, caliperSide: 1, partKey: isHollow ? 'motor' : 'frame',
  }, mats);

  if (isHollow) {
    // SONDORS METACYCLE: Iconic extruded cast-aluminum exo-frame with genuine OPEN HOLLOW CENTER VOID!
    const outerPts = [
      [0.52 * ls, 0.48], [0.22 * ls, 0.52], [-0.74 * ls, 0.34], [-0.42 * ls, -0.18], [0.22 * ls, -0.22], [0.54 * ls, 0.26]
    ];
    const holePts = [
      [0.32 * ls, 0.34], [0.06 * ls, 0.36], [-0.26 * ls, 0.24], [-0.18 * ls, 0.04], [0.22 * ls, 0.02]
    ];
    root.add(makeExtruded(THREE, outerPts, 0.23, 0.02, mats.body, 'sondors_hollow_monocoque', 'frame', 'body_paint', holePts));
    // Lower enclosed battery tray beneath the open void
    const lowBatt = makeMesh(THREE, new THREE.BoxGeometry(0.46 * ls, 0.18, 0.21), mats.battery, 'sondors_low_battery', 'battery', 'battery');
    lowBatt.position.set(0.02 * ls, -0.14, 0);
    root.add(lowBatt);
  } else {
    // Full-size sculpted electric motorcycle tank + structural battery core
    const tank = makeExtruded(THREE, [
      [0.56 * ls, 0.44], [0.30 * ls, 0.58], [-0.08 * ls, 0.52], [-0.24 * ls, 0.36], [0.16 * ls, 0.24], [0.52 * ls, 0.28]
    ], 0.30, 0.036, mats.body, 'moto_sculpted_tank', 'frame', 'body_paint');
    root.add(tank);

    // Structural battery core (with horizontal cooling fins for LiveWire S2 Del Mar!)
    const core = makeMesh(THREE, new THREE.BoxGeometry(0.62 * ls, 0.40, 0.26), mats.battery, 'moto_battery_core', 'battery', 'battery');
    core.position.set(0.06 * ls, 0.04, 0);
    root.add(core);
    if (isDelMar) {
      for (let i = 0; i < 6; i++) {
        const fin = makeMesh(THREE, new THREE.BoxGeometry(0.58 * ls, 0.014, 0.31), mats.chrome, `delmar_fin_${i}`, 'battery', 'chrome');
        fin.position.set(0.06 * ls, -0.10 + i * 0.056, 0);
        root.add(fin);
      }
    }
    if (isRyvid) {
      // Ryvid Anthem folded sheet metal side shrouds + drop-down under-belly battery
      for (const s of [-1, 1]) {
        const plate = makeExtruded(THREE, [
          [0.44 * ls, 0.44], [-0.26 * ls, 0.32], [-0.30 * ls, 0.16], [0.36 * ls, 0.22]
        ], 0.02, 0.006, mats.chrome, `ryvid_folded_${s}`, 'frame', 'chrome');
        plate.position.z = s * 0.155;
        root.add(plate);
      }
    }

    // Mid-drive motor + belly pan + trellis rear subframe
    const motor = makeMesh(THREE, new THREE.CylinderGeometry(0.13, 0.13, 0.26, 22), mats.motor, 'street_motor', 'motor', 'motor');
    motor.rotation.x = Math.PI / 2;
    motor.position.set(-0.22 * ls, -0.18, 0);
    root.add(motor);
    const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.24, 0.12, 0.22), mats.controller, 'street_inverter', 'controller', 'controller');
    ctrl.position.set(0.26 * ls, -0.22, 0);
    root.add(ctrl);

    // Tail section + optional touring nose fairing & pannier racks
    const tailBody = makeExtruded(THREE, [
      [-0.22 * ls, 0.36], [-0.66 * ls, 0.42], [-0.94 * ls, 0.40], [-0.72 * ls, 0.27], [-0.24 * ls, 0.22]
    ], 0.22, 0.02, mats.body, 'moto_tail_cowl', 'frame', 'body_paint');
    root.add(tailBody);

    if (isTouring) {
      // Zero DSR/X & Energica Experia wide adventure nose cowl + side luggage rack rails
      const nose = makeExtruded(THREE, [
        [0.46 * ls, 0.56], [0.76 * ls, 0.52], [0.84 * ls, 0.38], [0.56 * ls, 0.26], [0.42 * ls, 0.36]
      ], 0.32, 0.026, mats.body, 'adv_touring_fairing', 'frame', 'body_paint');
      root.add(nose);
      for (const s of [-1, 1]) {
        root.add(makeCurveTube(THREE, [
          [-0.44 * ls, 0.32, s * 0.19], [-0.88 * ls, 0.32, s * 0.22],
          [-0.86 * ls, 0.10, s * 0.22], [-0.46 * ls, 0.10, s * 0.19], [-0.44 * ls, 0.32, s * 0.19]
        ], 0.014, mats.frame, `touring_rack_${s}`, 'frame', 'frame'));
      }
    }
  }

  // Heavy sportbike USD fork + twin swingarm + close-fitting street fenders
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [0.52 * ls, 0.54, s * 0.115], [0.76 * ls, 0.06, s * 0.115], 0.034, 0.034, mats.accent, `street_fork_u_${s}`, 'suspension', 'fork_anodized'));
    root.add(makeTube(THREE, [0.76 * ls, 0.06, s * 0.115], [fX, axleY, s * 0.115], 0.026, 0.026, mats.chrome, `street_fork_l_${s}`, 'suspension', 'chrome'));
    root.add(makeTube(THREE, [-0.26 * ls, -0.16, s * 0.145], [rX, axleY, s * 0.145], 0.032, 0.044, mats.frame, `street_swing_${s}`, 'frame', 'frame'));
  }
  root.add(buildCoilShock(THREE, [-0.14 * ls, 0.18, 0], [-0.42 * ls, -0.18, 0], 0.046, 6, mats, 'street_shock'));
  root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.032, 65, 138, 0.18, 0.018, mats.body, 'street_fender_f', 'frame', 'body_paint'));
  root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.032, 48, 118, 0.23, 0.018, mats.frame, 'street_hugger_r', 'frame', 'frame'));

  // Contoured rider saddle
  const seat = makeExtruded(THREE, [
    [-0.12 * ls, 0.42], [-0.36 * ls, 0.39], [-0.74 * ls, 0.44], [-0.72 * ls, 0.36], [-0.16 * ls, 0.34]
  ], 0.22, 0.024, mats.seat, 'street_saddle', 'frame', 'seat_leather');
  root.add(seat);

  buildCockpit(THREE, root, 0.48 * ls, 0.62, 0.72, 0.09, mats, true);
  buildOptics(THREE, root, {
    hlX: isTouring ? 0.84 * ls : 0.68 * ls,
    hlY: isTouring ? 0.46 : 0.44,
    tailX: -0.94 * ls, tailY: 0.38,
    hasDual: cfg.hasDualHeadlights,
    hasRound: cfg.hasRoundHeadlight,
    hasWindscreen: isTouring,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 4: FUTURISTIC MAXI-SCOOTER (BMW CE 04)
// =====================================================================
function buildEmotoMaxiScooter(THREE, root, cfg, mats) {
  const ls = cfg.bodyLengthScale || 1.15;
  const ws = cfg.wheelScale || 0.90;
  const wheelR = 0.33 * ws;
  const fX = 0.98 * ls;
  const rX = -0.96 * ls;
  const axleY = -0.38;

  // BMW CE 04 unmistakable solid aerodynamic disc wheels!
  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW: 0.17, namePrefix: 'front_wheel',
    isKnobby: false, isSolidDisc: true, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: 0.21, namePrefix: 'rear_wheel',
    isKnobby: false, isSolidDisc: true, hasRotor: true, caliperSide: 1, partKey: 'frame',
  }, mats);

  // Long low-slung slab-sided cyberpunk floorboard & under-floor flat lithium battery
  const lowerHull = makeExtruded(THREE, [
    [0.84 * ls, 0.42], [0.62 * ls, 0.48], [0.46 * ls, 0.08], [-0.46 * ls, 0.06],
    [-0.92 * ls, 0.12], [-0.94 * ls, -0.06], [-0.46 * ls, -0.24], [0.48 * ls, -0.24], [0.76 * ls, 0.02]
  ], 0.38, 0.026, mats.body, 'ce04_cyberpunk_body', 'frame', 'body_paint');
  root.add(lowerHull);

  // Iconic orange/accent cyberpunk side fairing graphics & knee shields
  for (const s of [-1, 1]) {
    const accentSlab = makeExtruded(THREE, [
      [0.74 * ls, 0.36], [0.54 * ls, 0.38], [0.46 * ls, 0.12], [0.66 * ls, 0.06]
    ], 0.03, 0.008, mats.accent, `ce04_accent_${s}`, 'frame', 'fork_anodized');
    accentSlab.position.z = s * 0.20;
    root.add(accentSlab);

    // Front telescopic forks
    root.add(makeTube(THREE, [0.56 * ls, 0.42, s * 0.11], [fX, axleY, s * 0.11], 0.028, 0.024, mats.frame, `ce04_fork_${s}`, 'suspension', 'frame'));
  }

  // Under-floor flat battery pack & liquid-cooled mid motor
  const flatBatt = makeMesh(THREE, new THREE.BoxGeometry(0.92 * ls, 0.15, 0.32), mats.battery, 'ce04_flat_battery', 'battery', 'battery');
  flatBatt.position.set(0.0, -0.15, 0);
  root.add(flatBatt);
  const midMotor = makeMesh(THREE, new THREE.CylinderGeometry(0.11, 0.11, 0.24, 20), mats.motor, 'ce04_motor', 'motor', 'motor');
  midMotor.rotation.x = Math.PI / 2;
  midMotor.position.set(-0.36 * ls, -0.22, 0);
  root.add(midMotor);
  // Single-sided rear swingarm + exposed side shock
  root.add(makeTube(THREE, [-0.36 * ls, -0.22, -0.15], [rX, axleY, -0.14], 0.040, 0.050, mats.frame, 'ce04_swingarm', 'frame', 'frame'));
  root.add(buildCoilShock(THREE, [-0.52 * ls, 0.02, -0.16], [-0.82 * ls, -0.28, -0.15], 0.036, 6, mats, 'ce04_shock'));

  // Iconic floating flat plank bench seat (two-tone orange rear / matte grey front!)
  const seatMain = makeMesh(THREE, new THREE.BoxGeometry(0.86 * ls, 0.095, 0.28), mats.seat, 'ce04_floating_seat', 'frame', 'seat_leather');
  seatMain.position.set(-0.28 * ls, 0.22, 0);
  root.add(seatMain);
  const seatBack = makeMesh(THREE, new THREE.BoxGeometry(0.26 * ls, 0.105, 0.285), mats.accent, 'ce04_seat_orange', 'frame', 'fork_anodized');
  seatBack.position.set(-0.62 * ls, 0.225, 0);
  root.add(seatBack);

  // Wide 10.25" BMW TFT dashboard & bars
  buildCockpit(THREE, root, 0.56 * ls, 0.56, 0.68, 0.10, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.84 * ls, hlY: 0.34, tailX: -0.94 * ls, tailY: 0.12,
    hasWindscreen: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 5: SCRAMBLER / CAFÉ MOPED E-BIKE
// (Super73 RX/S2, Onyx RCR Walnut, Juiced, Ariel Rider Grizzly, Revv 1, Zooz Chrome)
// =====================================================================
function buildEbikeScramblerMoped(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.0;
  const ws = cfg.wheelScale || 1.0;
  const tw = cfg.tireWidthScale || 1.0;
  const isOnyx = cfg.hasWoodTank || v.includes('ONYX');
  const isZooz = v.includes('ZOOZ');
  const isDualBatt = v.includes('DUAL') || v.includes('GRIZZLY') || v.includes('JUICED');

  const wheelR = (isZooz ? 0.36 : 0.39) * ws;
  const tireW = (isZooz ? 0.15 : 0.24) * tw;
  const fX = 0.90 * ls;
  const rX = -0.88 * ls;
  const axleY = -0.34;

  const frameMat = isZooz ? mats.chrome : mats.body;
  const frameRole = isZooz ? 'chrome' : 'body_paint';

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: !isOnyx && !isZooz, isHubMotor: v.includes('GRIZZLY'), hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: tireW * 1.04, namePrefix: 'rear_wheel',
    isKnobby: !isOnyx && !isZooz, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);

  // Iconic twin-bar scrambler / café horizontal moped frame
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [0.46 * ls, 0.42, s * 0.055], [-0.70 * ls, 0.30, s * 0.088], 0.024, 0.024, frameMat, `moped_top_${s}`, 'frame', frameRole));
    root.add(makeTube(THREE, [0.42 * ls, 0.26, s * 0.06], [-0.20 * ls, -0.18, s * 0.095], 0.024, 0.024, frameMat, `moped_down_${s}`, 'frame', frameRole));
    root.add(makeTube(THREE, [-0.20 * ls, -0.18, s * 0.10], [rX, axleY, s * 0.125], 0.022, 0.024, frameMat, `moped_chainstay_${s}`, 'frame', frameRole));
    root.add(makeTube(THREE, [-0.56 * ls, 0.30, s * 0.085], [rX, axleY, s * 0.125], 0.018, 0.018, frameMat, `moped_seatstay_${s}`, 'frame', frameRole));

    // Dual-crown inverted fork (or chrome BMX fork on Zooz)
    root.add(makeTube(THREE, [0.48 * ls, 0.56, s * 0.105], [fX, axleY, s * 0.115], 0.026, 0.022, isZooz ? mats.chrome : mats.accent, `moped_fork_${s}`, 'suspension', isZooz ? 'chrome' : 'fork_anodized'));
  }
  root.add(makeTube(THREE, [0.48 * ls, 0.50, 0], [0.42 * ls, 0.25, 0], 0.036, 0.036, frameMat, 'moped_headtube', 'frame', frameRole));

  // Rear shock(s) for full-suspension scramblers
  if (!isZooz) {
    root.add(buildCoilShock(THREE, [-0.58 * ls, 0.26, 0.12], [-0.78 * ls, -0.22, 0.13], 0.032, 6, mats, 'moped_shock_r'));
    root.add(buildCoilShock(THREE, [-0.58 * ls, 0.26, -0.12], [-0.78 * ls, -0.22, -0.13], 0.032, 6, mats, 'moped_shock_l'));
  }

  // Battery & Signature Tank Cover
  if (isOnyx) {
    // ONYX RCR: Signature gloss walnut wood top tank cover over steel battery belly!
    const batt = makeMesh(THREE, new THREE.BoxGeometry(0.62 * ls, 0.26, 0.18), mats.battery, 'onyx_battery_bay', 'battery', 'battery');
    batt.position.set(0.08 * ls, 0.14, 0);
    root.add(batt);
    const wood = makeMesh(THREE, new THREE.BoxGeometry(0.66 * ls, 0.055, 0.21), mats.wood, 'onyx_walnut_tank', 'frame', 'wood_tank');
    wood.position.set(0.08 * ls, 0.30, 0);
    root.add(wood);
  } else {
    // Top-tube sculpted moto-tank battery pack (Super73 / Juiced / Revv 1)
    const topBatt = makeExtruded(THREE, [
      [0.36 * ls, 0.42], [0.22 * ls, 0.52], [-0.14 * ls, 0.48], [-0.20 * ls, 0.36], [0.34 * ls, 0.36]
    ], 0.17, 0.02, mats.battery, 'moped_tank_battery', 'battery', 'battery');
    root.add(topBatt);
    if (isDualBatt) {
      const secBatt = makeMesh(THREE, new THREE.BoxGeometry(0.42 * ls, 0.13, 0.14), mats.battery, 'moped_dual_battery', 'battery', 'battery');
      secBatt.position.set(0.08 * ls, 0.04, 0);
      secBatt.rotation.z = 0.62;
      root.add(secBatt);
    }
  }

  // Controller box + Pedals + Cranks
  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.16, 0.08, 0.12), mats.controller, 'moped_ctrl', 'controller', 'controller');
  ctrl.position.set(-0.22 * ls, 0.16, 0);
  root.add(ctrl);
  root.add(makeTube(THREE, [-0.20 * ls, -0.18, -0.14], [-0.20 * ls, -0.18, 0.14], 0.022, 0.022, mats.chrome, 'bb_axle', 'frame', 'chrome'));
  root.add(makeTube(THREE, [-0.20 * ls, -0.18, 0.14], [-0.10 * ls, -0.34, 0.17], 0.012, 0.012, mats.frame, 'crank_r', 'frame', 'frame'));
  root.add(makeTube(THREE, [-0.20 * ls, -0.18, -0.14], [-0.30 * ls, -0.04, -0.17], 0.012, 0.012, mats.frame, 'crank_l', 'frame', 'frame'));

  // Long quilted café / scrambler leather banana saddle
  const seat = makeExtruded(THREE, [
    [-0.14 * ls, 0.41], [-0.74 * ls, 0.40], [-0.78 * ls, 0.31], [-0.16 * ls, 0.32]
  ], 0.19, 0.025, mats.seat, 'moped_cafe_seat', 'frame', 'seat_leather');
  root.add(seat);

  // Close-fitting scrambler fenders
  root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.045, 58, 128, tireW * 0.96, 0.016, mats.frame, 'moped_fender_f', 'frame', 'frame'));
  root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.045, 65, 160, tireW * 0.96, 0.016, mats.frame, 'moped_fender_r', 'frame', 'frame'));

  buildCockpit(THREE, root, 0.46 * ls, 0.68, 0.70, 0.10, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.62 * ls, hlY: 0.46, tailX: -0.82 * ls, tailY: 0.35,
    hasDual: cfg.hasDualHeadlights, hasRound: cfg.hasRoundHeadlight || !cfg.hasDualHeadlights, haloRing: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 6: 26x4 ALL-TERRAIN FAT E-BIKE (Aventon Aventure.2)
// =====================================================================
function buildEbikeFatAllTerrain(THREE, root, cfg, mats) {
  const ls = cfg.bodyLengthScale || 1.02;
  const ws = cfg.wheelScale || 1.08;
  const tw = cfg.tireWidthScale || 1.25;
  const wheelR = 0.44 * ws;
  const tireW = 0.22 * tw;
  const fX = 0.92 * ls;
  const rX = -0.90 * ls;
  const axleY = -0.32;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: true, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'rear_wheel',
    isKnobby: true, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);

  // Hydroformed sloped diamond frame with flush integrated downtube battery
  root.add(makeTube(THREE, [0.46 * ls, 0.46, 0], [-0.26 * ls, 0.24, 0], 0.032, 0.034, mats.body, 'fat_toptube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [0.44 * ls, 0.36, 0], [-0.14 * ls, -0.22, 0], 0.056, 0.054, mats.body, 'fat_downtube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [-0.14 * ls, -0.22, 0], [-0.30 * ls, 0.42, 0], 0.028, 0.032, mats.body, 'fat_seattube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [0.48 * ls, 0.50, 0], [0.42 * ls, 0.30, 0], 0.038, 0.038, mats.body, 'fat_headtube', 'frame', 'body_paint'));

  // Flush removable downtube lithium battery inlay
  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.46 * ls, 0.085, 0.095), mats.battery, 'fat_downtube_battery', 'battery', 'battery');
  batt.position.set(0.16 * ls, 0.08, 0);
  batt.rotation.z = 0.78;
  root.add(batt);

  // Rear stays + Front suspension fork
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [-0.14 * ls, -0.22, s * 0.06], [rX, axleY, s * 0.13], 0.018, 0.022, mats.body, `fat_cs_${s}`, 'frame', 'body_paint'));
    root.add(makeTube(THREE, [-0.26 * ls, 0.24, s * 0.05], [rX, axleY, s * 0.13], 0.016, 0.018, mats.body, `fat_ss_${s}`, 'frame', 'body_paint'));
    root.add(makeTube(THREE, [0.46 * ls, 0.32, s * 0.115], [fX, axleY, s * 0.115], 0.026, 0.022, mats.frame, `fat_fork_${s}`, 'suspension', 'frame'));
  }

  // Full metal fenders + heavy-duty rear cargo rack
  root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.038, 30, 140, tireW * 0.98, 0.016, mats.frame, 'fat_fender_f', 'frame', 'frame'));
  root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.038, 40, 170, tireW * 0.98, 0.016, mats.frame, 'fat_fender_r', 'frame', 'frame'));
  if (cfg.hasRearRack) {
    for (const s of [-1, 1]) {
      root.add(makeTube(THREE, [-0.46 * ls, 0.24, s * 0.12], [-1.18 * ls, 0.24, s * 0.12], 0.012, 0.012, mats.frame, `rack_top_${s}`, 'frame', 'frame'));
      root.add(makeTube(THREE, [-1.06 * ls, 0.24, s * 0.12], [rX, axleY + 0.06, s * 0.13], 0.011, 0.011, mats.frame, `rack_leg_${s}`, 'frame', 'frame'));
    }
    const rackDeck = makeMesh(THREE, new THREE.BoxGeometry(0.68 * ls, 0.018, 0.24), mats.frame, 'rack_deck', 'frame', 'frame');
    rackDeck.position.set(-0.82 * ls, 0.245, 0);
    root.add(rackDeck);
  }

  // Seatpost + Comfort saddle
  root.add(makeTube(THREE, [-0.30 * ls, 0.42, 0], [-0.34 * ls, 0.56, 0], 0.018, 0.018, mats.frame, 'fat_seatpost', 'frame', 'frame'));
  const saddle = makeMesh(THREE, new THREE.BoxGeometry(0.28, 0.06, 0.16), mats.seat, 'fat_saddle', 'frame', 'seat_leather');
  saddle.position.set(-0.35 * ls, 0.59, 0);
  root.add(saddle);

  buildCockpit(THREE, root, 0.46 * ls, 0.66, 0.72, 0.09, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.60 * ls, hlY: 0.36, tailX: -1.16 * ls, tailY: 0.24,
    hasRound: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 7: FULL-SUSPENSION CARBON ENDURO E-MTB
// (Specialized Turbo Levo, Santa Cruz Bullit, Trek Rail, Yeti 160E)
// =====================================================================
function buildEbikeMountainFullSusp(THREE, root, cfg, mats) {
  const ls = cfg.bodyLengthScale || 1.02;
  const ws = cfg.wheelScale || 1.06;
  const fR = 0.45 * ws;
  const rR = 0.42 * ws;
  const fX = 0.94 * ls;
  const rX = -0.90 * ls;
  const axleY = -0.32;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: fR, tireW: 0.13, namePrefix: 'front_wheel',
    isKnobby: true, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: rR, tireW: 0.14, namePrefix: 'rear_wheel',
    isKnobby: true, hasRotor: true, hasSprocket: true, caliperSide: 1, partKey: 'frame',
  }, mats);

  // Sloped carbon e-MTB diamond front triangle with chunky integrated downtube battery
  root.add(makeCurveTube(THREE, [
    [0.48 * ls, 0.46, 0], [0.06 * ls, 0.34, 0], [-0.24 * ls, 0.22, 0]
  ], 0.032, mats.body, 'emtb_toptube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [0.46 * ls, 0.38, 0], [-0.14 * ls, -0.22, 0], 0.056, 0.062, mats.body, 'emtb_downtube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [-0.14 * ls, -0.22, 0], [-0.28 * ls, 0.44, 0], 0.028, 0.032, mats.body, 'emtb_seattube', 'frame', 'body_paint'));
  root.add(makeTube(THREE, [0.50 * ls, 0.50, 0], [0.44 * ls, 0.32, 0], 0.036, 0.036, mats.body, 'emtb_headtube', 'frame', 'body_paint'));

  // Integrated mid-drive motor (Bosch / Brose / Shimano EP8) + battery pack
  const midMotor = makeMesh(THREE, new THREE.CylinderGeometry(0.095, 0.095, 0.16, 20), mats.motor, 'emtb_mid_motor', 'motor', 'motor');
  midMotor.rotation.x = Math.PI / 2;
  midMotor.position.set(-0.14 * ls, -0.22, 0);
  root.add(midMotor);
  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.48 * ls, 0.08, 0.09), mats.battery, 'emtb_battery', 'battery', 'battery');
  batt.position.set(0.16 * ls, 0.08, 0);
  batt.rotation.z = 0.78;
  root.add(batt);

  // Horst-link rear suspension triangle + inline Kashima air shock
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [-0.14 * ls, -0.22, s * 0.055], [rX, axleY, s * 0.095], 0.018, 0.022, mats.body, `emtb_cs_${s}`, 'frame', 'body_paint'));
    root.add(makeTube(THREE, [-0.22 * ls, 0.16, s * 0.055], [rX, axleY, s * 0.095], 0.015, 0.016, mats.body, `emtb_ss_${s}`, 'frame', 'body_paint'));
    // Tall Fox Factory Kashima gold stanchion fork
    root.add(makeTube(THREE, [0.47 * ls, 0.34, s * 0.082], [0.68 * ls, 0.02, s * 0.082], 0.024, 0.024, mats.accent, `emtb_fork_u_${s}`, 'suspension', 'fork_anodized'));
    root.add(makeTube(THREE, [0.68 * ls, 0.02, s * 0.082], [fX, axleY, s * 0.082], 0.028, 0.024, mats.frame, `emtb_fork_l_${s}`, 'suspension', 'frame'));
  }
  // Inline air trunnion shock + CNC rocker link
  root.add(makeTube(THREE, [-0.18 * ls, 0.18, 0], [0.10 * ls, 0.24, 0], 0.028, 0.022, mats.accent, 'emtb_air_shock', 'suspension', 'fork_anodized'));

  // Dropper seatpost + narrow trail racing saddle
  root.add(makeTube(THREE, [-0.28 * ls, 0.44, 0], [-0.33 * ls, 0.62, 0], 0.016, 0.016, mats.accent, 'emtb_dropper', 'suspension', 'fork_anodized'));
  const saddle = makeExtruded(THREE, [
    [-0.18 * ls, 0.64], [-0.46 * ls, 0.65], [-0.45 * ls, 0.61], [-0.20 * ls, 0.61]
  ], 0.11, 0.012, mats.seat, 'emtb_saddle', 'frame', 'seat_leather');
  root.add(saddle);

  buildCockpit(THREE, root, 0.48 * ls, 0.64, 0.78, 0.07, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.56 * ls, hlY: 0.56, tailX: -0.38 * ls, tailY: 0.56,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 8: COMPACT FOLDING / UTILITY / LONG-TAIL CARGO E-BIKE
// (Lectric XP 3.0, RadRunner 3 Plus, Tern GSD Long-Tail)
// =====================================================================
function buildEbikeCompactFolding(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const isTern = v.includes('TERN');
  const ls = cfg.bodyLengthScale || (isTern ? 1.06 : 0.94);
  const ws = cfg.wheelScale || 0.92;
  const wheelR = 0.33 * ws;
  const tireW = isTern ? 0.16 : 0.21;
  const fX = 0.80 * ls;
  const rX = (isTern ? -0.96 : -0.82) * ls;
  const axleY = -0.38;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: false, hasRotor: true, caliperSide: 1,
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'rear_wheel',
    isKnobby: false, isHubMotor: !isTern, hasRotor: true, hasSprocket: isTern,
    caliperSide: 1, partKey: isTern ? 'frame' : 'motor',
  }, mats);

  // Low step-thru horizontal main frame beam (with folding CNC hinge on Lectric XP!)
  root.add(makeCurveTube(THREE, [
    [0.48 * ls, 0.20, 0], [0.22 * ls, -0.06, 0], [-0.18 * ls, -0.14, 0], [-0.30 * ls, 0.32, 0]
  ], 0.044, mats.body, 'folding_stepthru_beam', 'frame', 'body_paint', 20, 12));

  if (!isTern) {
    // Center folding hinge clamp + internal slide-in battery
    const hinge = makeMesh(THREE, new THREE.BoxGeometry(0.08, 0.12, 0.12), mats.frame, 'folding_hinge', 'frame', 'frame');
    hinge.position.set(0.06 * ls, -0.11, 0);
    root.add(hinge);
    const batt = makeMesh(THREE, new THREE.BoxGeometry(0.36 * ls, 0.09, 0.10), mats.battery, 'folding_battery', 'battery', 'battery');
    batt.position.set(-0.08 * ls, -0.10, 0);
    root.add(batt);
  } else {
    // Tern GSD: Dual vertical Bosch batteries stacked behind the seat tube + Bosch mid-drive!
    for (const bx of [-0.36 * ls, -0.49 * ls]) {
      const b = makeMesh(THREE, new THREE.BoxGeometry(0.11, 0.34, 0.13), mats.battery, `tern_batt_${bx}`, 'battery', 'battery');
      b.position.set(bx, 0.04, 0);
      root.add(b);
    }
    const mid = makeMesh(THREE, new THREE.CylinderGeometry(0.09, 0.09, 0.18, 18), mats.motor, 'tern_mid_motor', 'motor', 'motor');
    mid.rotation.x = Math.PI / 2;
    mid.position.set(-0.18 * ls, -0.22, 0);
    root.add(mid);
  }

  // Tall folding steering column + front suspension fork + rear stays
  root.add(makeTube(THREE, [0.50 * ls, 0.18, 0], [0.42 * ls, 0.78, 0], 0.024, 0.028, mats.frame, 'folding_tall_stem', 'cockpit', 'frame'));
  for (const s of [-1, 1]) {
    root.add(makeTube(THREE, [0.52 * ls, 0.18, s * 0.10], [fX, axleY, s * 0.10], 0.022, 0.020, mats.frame, `fold_fork_${s}`, 'suspension', 'frame'));
    root.add(makeTube(THREE, [-0.22 * ls, -0.16, s * 0.07], [rX, axleY, s * 0.12], 0.018, 0.020, mats.body, `fold_cs_${s}`, 'frame', 'body_paint'));
    root.add(makeTube(THREE, [-0.28 * ls, 0.24, s * 0.06], [rX, axleY, s * 0.12], 0.016, 0.018, mats.body, `fold_ss_${s}`, 'frame', 'body_paint'));
  }

  // Integrated rear utility cargo rack (+ Tern GSD passenger safety rails!)
  const rackLen = isTern ? 0.92 * ls : 0.64 * ls;
  const rackX = isTern ? -0.84 * ls : -0.78 * ls;
  const rackDeck = makeMesh(THREE, new THREE.BoxGeometry(rackLen, 0.025, 0.24), mats.frame, 'utility_rear_rack', 'frame', 'frame');
  rackDeck.position.set(rackX, 0.12, 0);
  root.add(rackDeck);
  if (isTern) {
    for (const s of [-1, 1]) {
      root.add(makeCurveTube(THREE, [
        [-0.44 * ls, 0.14, s * 0.16], [-0.44 * ls, 0.36, s * 0.18],
        [-1.24 * ls, 0.36, s * 0.18], [-1.24 * ls, 0.14, s * 0.16]
      ], 0.015, mats.frame, `tern_cargo_rail_${s}`, 'frame', 'frame'));
    }
  }

  // Seatpost + plush wide saddle + fenders
  root.add(makeTube(THREE, [-0.30 * ls, 0.30, 0], [-0.33 * ls, 0.50, 0], 0.020, 0.020, mats.frame, 'fold_seatpost', 'frame', 'frame'));
  const saddle = makeMesh(THREE, new THREE.BoxGeometry(0.28, 0.075, 0.20), mats.seat, 'fold_saddle', 'frame', 'seat_leather');
  saddle.position.set(-0.34 * ls, 0.54, 0);
  root.add(saddle);
  root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.032, 35, 138, tireW * 0.96, 0.014, mats.frame, 'fold_fender_f', 'frame', 'frame'));
  root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.032, 42, 168, tireW * 0.96, 0.014, mats.frame, 'fold_fender_r', 'frame', 'frame'));

  buildCockpit(THREE, root, 0.42 * ls, 0.78, 0.64, 0.08, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.58 * ls, hlY: 0.24, tailX: rackX - rackLen * 0.5, tailY: 0.13,
    hasRound: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 9: DUAL-STEM OFF-ROAD HYPER-SCOOTER
// (Kaabo Wolf King GTR/Pro/Warrior X, Dualtron X Limited/Storm/Thunder 3/Victor, Zero 11X)
// =====================================================================
function buildScooterDualStem(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.04;
  const ws = cfg.wheelScale || 1.05;
  const tw = cfg.tireWidthScale || 1.12;
  const isDualtron = v.includes('DUALTRON');
  const isWolf = v.includes('KAABO') || v.includes('WOLF');

  const wheelR = (v.includes('DUALTRON_X') ? 0.31 : 0.26) * ws;
  const tireW = 0.17 * tw;
  const fX = 0.88 * ls;
  const rX = -0.88 * ls;
  const axleY = -0.46;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: isWolf, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: tireW * 1.05, namePrefix: 'rear_wheel',
    isKnobby: isWolf, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);

  // Armored wide hyper-scooter deck + battery enclosure + rear kickplate
  const deckW = isDualtron ? 0.44 : 0.38;
  const deck = makeMesh(THREE, new THREE.BoxGeometry(1.18 * ls, 0.15, deckW), mats.body, 'scooter_deck_body', 'frame', 'body_paint');
  deck.position.set(0, -0.32, 0);
  root.add(deck);
  const deckTop = makeMesh(THREE, new THREE.BoxGeometry(1.14 * ls, 0.02, deckW * 0.90), mats.deckGrip, 'scooter_deck_grip', 'frame', 'tire_rubber');
  deckTop.position.set(0, -0.238, 0);
  root.add(deckTop);
  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.92 * ls, 0.11, deckW * 0.80), mats.battery, 'scooter_deck_batt', 'battery', 'battery');
  batt.position.set(-0.04 * ls, -0.32, 0);
  root.add(batt);
  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.22, 0.09, deckW * 0.72), mats.controller, 'scooter_ctrl', 'controller', 'controller');
  ctrl.position.set(0.46 * ls, -0.30, 0);
  root.add(ctrl);

  // Rear sport kickplate / spoiler
  const kick = makeMesh(THREE, new THREE.BoxGeometry(0.26, 0.035, deckW * 0.74), mats.frame, 'scooter_kickplate', 'frame', 'frame');
  kick.position.set(-0.62 * ls, -0.17, 0);
  kick.rotation.z = -0.58;
  root.add(kick);

  // Signature TWIN PARALLEL VERTICAL FORK STEMS (Kaabo Wolf King GTR) OR heavy dual-pillar Dualtron column
  const stemSpacing = isWolf ? 0.125 : 0.08;
  for (const s of [-1, 1]) {
    // Full-length twin motorcycle fork stanchions from front wheel up to handlebar clamps!
    root.add(makeTube(THREE, [fX, axleY, s * stemSpacing], [0.66 * ls, 0.24, s * stemSpacing], 0.024, 0.024, mats.chrome, `dual_fork_low_${s}`, 'suspension', 'chrome'));
    root.add(makeTube(THREE, [0.66 * ls, 0.24, s * stemSpacing], [0.46 * ls, 0.92, s * stemSpacing], 0.028, 0.028, mats.accent, `dual_stem_up_${s}`, 'suspension', 'fork_anodized'));

    // Tubular neck gusset + side crash bars
    root.add(makeTube(THREE, [0.52 * ls, -0.26, s * (deckW * 0.44)], [0.68 * ls, 0.12, s * stemSpacing], 0.022, 0.024, mats.frame, `neck_gusset_${s}`, 'frame', 'frame'));
    if (isWolf) {
      root.add(makeCurveTube(THREE, [
        [0.54 * ls, -0.30, s * (deckW * 0.56)], [0.0, -0.30, s * (deckW * 0.58)], [-0.56 * ls, -0.30, s * (deckW * 0.56)]
      ], 0.015, mats.accent, `wolf_crashbar_${s}`, 'frame', 'fork_anodized'));
    }

    // Rear CNC swingarm + coil shock
    root.add(makeTube(THREE, [-0.56 * ls, -0.34, s * 0.14], [rX, axleY, s * 0.14], 0.028, 0.032, mats.frame, `rear_arm_${s}`, 'frame', 'frame'));
    root.add(buildCoilShock(THREE, [-0.56 * ls, -0.22, s * 0.12], [-0.76 * ls, -0.44, s * 0.13], 0.034, 6, mats, `rear_shock_${s}`));

    // Optional Dualtron glowing RGB LED side & stem strips
    if (cfg.hasRgbDeckStrip) {
      const strip = makeMesh(THREE, new THREE.BoxGeometry(1.06 * ls, 0.024, 0.018), mats.rgbStrip, `rgb_deck_${s}`, 'cockpit', 'rgb_strip');
      strip.position.set(0, -0.31, s * (deckW * 0.51));
      root.add(strip);
      const sStrip = makeTube(THREE, [0.64 * ls, 0.24, s * (stemSpacing + 0.022)], [0.48 * ls, 0.86, s * (stemSpacing + 0.022)], 0.010, 0.010, mats.rgbStrip, `rgb_stem_${s}`, 'cockpit', 'rgb_strip');
      root.add(sStrip);
    }
  }

  // Quad CNC billet triple clamps tying the twin stems together
  for (const h of [0.16, 0.34, 0.88]) {
    const xPos = 0.68 * ls - (h - 0.16) * 0.30;
    const clamp = makeMesh(THREE, new THREE.BoxGeometry(0.08, 0.032, stemSpacing * 2 + 0.09), mats.frame, `stem_clamp_${h}`, 'suspension', 'frame');
    clamp.position.set(xPos, h, 0);
    root.add(clamp);
  }

  // Mudguards
  root.add(makeArcFender(THREE, fX, axleY, wheelR + 0.035, 72, 152, tireW * 0.98, 0.014, mats.frame, 'scoot_fender_f', 'frame', 'frame'));
  root.add(makeArcFender(THREE, rX, axleY, wheelR + 0.035, 32, 128, tireW * 0.98, 0.014, mats.frame, 'scoot_fender_r', 'frame', 'frame'));

  buildCockpit(THREE, root, 0.45 * ls, 0.94, 0.68, 0.05, mats, true);
  buildOptics(THREE, root, {
    hlX: isDualtron ? 0.72 * ls : 0.65 * ls,
    hlY: isDualtron ? -0.18 : 0.42,
    tailX: -0.70 * ls, tailY: -0.26,
    hasDual: cfg.hasDualHeadlights, hasRound: cfg.hasRoundHeadlight,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 10: TUBULAR RACING / CNC BILLET HYPER-SCOOTER
// (Nami Burn-E, Teverun 7260R RGB, WEPED CNC Billet, VSETT 10+, Rion Carbon, Mantis, Slack, Mukuta)
// =====================================================================
function buildScooterTubularRacing(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.04;
  const ws = cfg.wheelScale || 1.02;
  const tw = cfg.tireWidthScale || 1.12;
  const isNami = v.includes('NAMI');
  const isWeped = v.includes('WEPED');
  const isTeverun = v.includes('TEVERUN');

  const wheelR = (isTeverun ? 0.30 : 0.25) * ws;
  const tireW = 0.17 * tw;
  const fX = 0.90 * ls;
  const rX = -0.88 * ls;
  const axleY = -0.46;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: false, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW: tireW * 1.06, namePrefix: 'rear_wheel',
    isKnobby: false, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);

  const deckMat = isWeped ? mats.chrome : mats.body;
  const deckRole = isWeped ? 'chrome' : 'body_paint';
  const deck = makeMesh(THREE, new THREE.BoxGeometry(1.16 * ls, 0.14, 0.36), deckMat, 'race_deck', 'frame', deckRole);
  deck.position.set(0, -0.32, 0);
  root.add(deck);
  const grip = makeMesh(THREE, new THREE.BoxGeometry(1.10 * ls, 0.018, 0.32), mats.deckGrip, 'race_grip', 'frame', 'tire_rubber');
  grip.position.set(0, -0.242, 0);
  root.add(grip);

  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.92 * ls, 0.11, 0.28), mats.battery, 'race_batt', 'battery', 'battery');
  batt.position.set(0, -0.32, 0);
  root.add(batt);
  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.22, 0.08, 0.24), mats.controller, 'race_ctrl', 'controller', 'controller');
  ctrl.position.set(0.45 * ls, -0.30, 0);
  root.add(ctrl);

  // Welded tubular spaceframe rails (Nami Burn-E signature!) + sweeping tubular neck
  for (const s of [-1, 1]) {
    if (isNami) {
      root.add(makeCurveTube(THREE, [
        [-0.64 * ls, -0.24, s * 0.20], [0.0, -0.28, s * 0.21], [0.56 * ls, -0.24, s * 0.18], [0.68 * ls, 0.08, s * 0.07]
      ], 0.020, mats.frame, `nami_trellis_${s}`, 'frame', 'frame'));
    }
    // Sweeping front & rear CNC C-arm / trailing-arm suspension + exposed red/gold coil shocks!
    root.add(makeTube(THREE, [0.66 * ls, -0.18, s * 0.13], [fX, axleY, s * 0.13], 0.026, 0.032, isWeped ? mats.chrome : mats.accent, `c_arm_f_${s}`, 'suspension', isWeped ? 'chrome' : 'fork_anodized'));
    root.add(makeTube(THREE, [-0.56 * ls, -0.32, s * 0.14], [rX, axleY, s * 0.14], 0.026, 0.032, isWeped ? mats.chrome : mats.accent, `c_arm_r_${s}`, 'suspension', isWeped ? 'chrome' : 'fork_anodized'));
    root.add(buildCoilShock(THREE, [0.64 * ls, -0.02, s * 0.11], [0.80 * ls, -0.36, s * 0.12], 0.032, 6, mats, `coil_f_${s}`));
    root.add(buildCoilShock(THREE, [-0.56 * ls, -0.16, s * 0.12], [-0.76 * ls, -0.44, s * 0.13], 0.032, 6, mats, `coil_r_${s}`));

    if (cfg.hasRgbDeckStrip) {
      const strip = makeMesh(THREE, new THREE.BoxGeometry(1.08 * ls, 0.026, 0.018), mats.rgbStrip, `rgb_race_${s}`, 'cockpit', 'rgb_strip');
      strip.position.set(0, -0.31, s * 0.188);
      root.add(strip);
    }
  }

  // Swept racing steering column (carbon tube on Nami, machined pillar on WEPED/Teverun)
  root.add(makeTube(THREE, [0.68 * ls, -0.12, 0], [0.46 * ls, 0.94, 0], 0.032, 0.044, isWeped ? mats.chrome : mats.frame, 'race_stem', 'cockpit', isWeped ? 'chrome' : 'frame'));
  if (cfg.hasRgbDeckStrip) {
    root.add(makeTube(THREE, [0.66 * ls, 0.12, 0.042], [0.50 * ls, 0.84, 0.042], 0.010, 0.010, mats.rgbStrip, 'rgb_stem_l', 'cockpit', 'rgb_strip'));
    root.add(makeTube(THREE, [0.66 * ls, 0.12, -0.042], [0.50 * ls, 0.84, -0.042], 0.010, 0.010, mats.rgbStrip, 'rgb_stem_r', 'cockpit', 'rgb_strip'));
  }

  const kick = makeMesh(THREE, new THREE.BoxGeometry(0.24, 0.032, 0.28), mats.frame, 'race_kick', 'frame', 'frame');
  kick.position.set(-0.62 * ls, -0.17, 0);
  kick.rotation.z = -0.58;
  root.add(kick);

  buildCockpit(THREE, root, 0.45 * ls, 0.95, 0.68, 0.05, mats, true);
  buildOptics(THREE, root, {
    hlX: 0.66 * ls, hlY: isNami ? 0.20 : 0.68,
    tailX: -0.68 * ls, tailY: -0.26,
    hasDual: cfg.hasDualHeadlights, hasRound: cfg.hasRoundHeadlight,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 11: MONOCOQUE AERO SUPER-SCOOTER
// (Segway GT2/GT1 Double-Wishbone, InMotion RS Arch, Apollo Pro Unibody, NIU KQi Halo)
// =====================================================================
function buildScooterMonocoqueAero(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.0;
  const ws = cfg.wheelScale || 0.98;
  const isSegwayGt = v.includes('SEGWAY_GT');
  const isRs = v.includes('INMOTION_RS');
  const isNiu = v.includes('NIU_KQI');

  const wheelR = (isSegwayGt || isRs ? 0.26 : 0.21) * ws;
  const tireW = (isSegwayGt || isRs ? 0.16 : 0.11);
  const fX = 0.88 * ls;
  const rX = -0.84 * ls;
  const axleY = -0.46;

  buildWheelAssembly(THREE, root, {
    cx: fX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'front_wheel',
    isKnobby: false, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);
  buildWheelAssembly(THREE, root, {
    cx: rX, cy: axleY, outerR: wheelR, tireW, namePrefix: 'rear_wheel',
    isKnobby: false, isHubMotor: true, hasRotor: true, caliperSide: 1, partKey: 'motor',
  }, mats);

  // Continuous sculpted aero monocoque body (deck + sweeping fairing neck!)
  const bodyPts = isRs
    ? [[-0.74 * ls, -0.16], [-0.46 * ls, -0.24], [0.46 * ls, -0.24], [0.76 * ls, 0.04], [0.68 * ls, 0.16], [0.42 * ls, -0.06], [-0.52 * ls, -0.36], [-0.78 * ls, -0.34]]
    : [[-0.78 * ls, -0.22], [-0.54 * ls, -0.26], [0.48 * ls, -0.26], [0.78 * ls, -0.04], [0.70 * ls, 0.10], [0.46 * ls, -0.38], [-0.60 * ls, -0.38]];
  root.add(makeExtruded(THREE, bodyPts, 0.34, 0.026, mats.body, 'aero_monocoque', 'frame', 'body_paint'));

  // Flush sculpted aero stem blade
  const stemPts = [[0.66 * ls, 0.02], [0.74 * ls, 0.04], [0.52 * ls, 0.92], [0.42 * ls, 0.92]];
  root.add(makeExtruded(THREE, stemPts, 0.10, 0.018, mats.body, 'aero_stem_blade', 'cockpit', 'body_paint'));

  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.88 * ls, 0.10, 0.26), mats.battery, 'aero_batt', 'battery', 'battery');
  batt.position.set(-0.04 * ls, -0.32, 0);
  root.add(batt);
  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.18, 0.07, 0.22), mats.controller, 'aero_ctrl', 'controller', 'controller');
  ctrl.position.set(0.46 * ls, -0.28, 0);
  root.add(ctrl);

  if (isSegwayGt) {
    // SEGWAY GT2/GT1: Unmistakable exposed automotive DOUBLE-WISHBONE front suspension!
    for (const s of [-1, 1]) {
      root.add(makeTube(THREE, [0.64 * ls, -0.14, s * 0.08], [fX, axleY + 0.14, s * 0.14], 0.018, 0.018, mats.accent, `wishbone_top_${s}`, 'suspension', 'fork_anodized'));
      root.add(makeTube(THREE, [0.64 * ls, -0.34, s * 0.08], [fX, axleY - 0.04, s * 0.14], 0.020, 0.020, mats.accent, `wishbone_bot_${s}`, 'suspension', 'fork_anodized'));
      root.add(makeTube(THREE, [fX, axleY + 0.16, s * 0.14], [fX, axleY - 0.04, s * 0.14], 0.022, 0.022, mats.frame, `wishbone_knuckle_${s}`, 'suspension', 'frame'));
      root.add(makeTube(THREE, [-0.56 * ls, -0.34, s * 0.13], [rX, axleY, s * 0.13], 0.024, 0.028, mats.frame, `gt_rear_arm_${s}`, 'frame', 'frame'));
    }
    root.add(buildCoilShock(THREE, [0.68 * ls, -0.02, 0], [0.84 * ls, -0.34, 0], 0.036, 7, mats, 'gt_center_shock'));
  } else {
    for (const s of [-1, 1]) {
      root.add(makeTube(THREE, [0.68 * ls, -0.06, s * 0.10], [fX, axleY, s * 0.10], 0.022, 0.020, mats.accent, `aero_fork_${s}`, 'suspension', 'fork_anodized'));
      root.add(makeTube(THREE, [-0.56 * ls, -0.34, s * 0.11], [rX, axleY, s * 0.11], 0.022, 0.026, mats.frame, `aero_rear_${s}`, 'frame', 'frame'));
    }
  }

  if (cfg.hasRgbDeckStrip) {
    for (const s of [-1, 1]) {
      const strip = makeMesh(THREE, new THREE.BoxGeometry(0.96 * ls, 0.022, 0.016), mats.rgbStrip, `aero_rgb_${s}`, 'cockpit', 'rgb_strip');
      strip.position.set(-0.04 * ls, -0.31, s * 0.185);
      root.add(strip);
    }
  }

  buildCockpit(THREE, root, 0.46 * ls, 0.94, 0.64, 0.05, mats, true);
  buildOptics(THREE, root, {
    hlX: isNiu ? 0.56 * ls : 0.72 * ls,
    hlY: isNiu ? 0.78 : 0.08,
    tailX: -0.78 * ls, tailY: -0.24,
    hasRound: cfg.hasRoundHeadlight || isNiu,
    haloRing: isNiu,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 12: ARMORED ROLL-CAGE EUC (Veteran Sherman-S/L, LeaperKim Patton/Lynx/Oryx)
// =====================================================================
function buildEucArmoredRollcage(THREE, root, cfg, mats) {
  const ws = cfg.wheelScale || 1.06;
  const tw = cfg.tireWidthScale || 1.12;
  const wheelR = 0.54 * ws;
  const tireW = 0.24 * tw;

  buildWheelAssembly(THREE, root, {
    cx: 0, cy: -0.10, outerR: wheelR, tireW, namePrefix: 'main_wheel',
    isKnobby: true, isHubMotor: true, hasRotor: false, partKey: 'motor',
  }, mats);

  // Twin industrial boxy aluminum side battery packs + CNC Fastace stanchions + coils
  for (const s of [-1, 1]) {
    const pack = makeMesh(THREE, new THREE.BoxGeometry(0.56, 0.52, 0.145), mats.battery, `euc_batt_${s}`, 'battery', 'battery');
    pack.position.set(0, 0.08, s * 0.215);
    root.add(pack);
    const armor = makeMesh(THREE, new THREE.BoxGeometry(0.52, 0.46, 0.03), mats.body, `euc_armor_${s}`, 'frame', 'body_paint');
    armor.position.set(0, 0.08, s * 0.295);
    root.add(armor);

    // Vertical Fastace CNC hydraulic suspension stanchion + top anodized cap
    root.add(makeTube(THREE, [0, -0.28, s * 0.22], [0, 0.48, s * 0.22], 0.036, 0.036, mats.accent, `euc_stanchion_${s}`, 'suspension', 'fork_anodized'));
    root.add(buildCoilShock(THREE, [0, 0.44, s * 0.22], [0, -0.10, s * 0.22], 0.048, 8, mats, `euc_coil_${s}`));

    // Wide CNC spiked honeycomb pedal
    const pedal = makeMesh(THREE, new THREE.BoxGeometry(0.36, 0.026, 0.17), mats.chrome, `euc_pedal_${s}`, 'frame', 'chrome');
    pedal.position.set(0, -0.29, s * 0.36);
    pedal.rotation.x = s * 0.10;
    root.add(pedal);
  }

  // Iconic Veteran Sherman / LeaperKim EXTERNAL TUBULAR STEEL ROLL CAGE bumpers!
  for (const end of [-1, 1]) {
    root.add(makeCurveTube(THREE, [
      [end * 0.28, -0.12, -0.26],
      [end * 0.40, 0.22, -0.24],
      [end * 0.36, 0.50, -0.16],
      [end * 0.36, 0.50, 0.16],
      [end * 0.40, 0.22, 0.24],
      [end * 0.28, -0.12, 0.26],
    ], 0.022, mats.frame, `euc_rollcage_${end}`, 'frame', 'frame', 24, 10));
  }

  // Top mainboard controller deck + integrated LCD + rubber seat pad
  const topBox = makeMesh(THREE, new THREE.BoxGeometry(0.54, 0.11, 0.36), mats.controller, 'euc_mainboard', 'controller', 'controller');
  topBox.position.set(0, 0.42, 0);
  root.add(topBox);
  const topSeat = makeMesh(THREE, new THREE.BoxGeometry(0.42, 0.055, 0.26), mats.seat, 'euc_seat', 'frame', 'seat_leather');
  topSeat.position.set(-0.04, 0.50, 0);
  root.add(topSeat);
  const tft = makeMesh(THREE, new THREE.PlaneGeometry(0.14, 0.09), mats.tft, 'euc_tft', 'cockpit', 'tft');
  tft.position.set(0.18, 0.48, 0);
  tft.rotation.x = -Math.PI / 2;
  root.add(tft);

  buildOptics(THREE, root, {
    hlX: 0.37, hlY: 0.34, tailX: -0.37, tailY: 0.30,
    hasRound: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 13: SLIM TOWER / QUAD-STANCHION EUC
// (InMotion V13 Tower, InMotion V14 Adventure Orange, KingSong F22 Quad, Nosfet Apex)
// =====================================================================
function buildEucSlimTower(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ws = cfg.wheelScale || 1.05;
  const isV13 = v.includes('V13');
  const isV14 = v.includes('V14');
  const isF22 = v.includes('F22');

  const wheelR = (isV13 ? 0.58 : isV14 ? 0.45 : 0.52) * ws;
  const tireW = isV14 ? 0.26 : 0.22;

  buildWheelAssembly(THREE, root, {
    cx: 0, cy: -0.10, outerR: wheelR, tireW, namePrefix: 'main_wheel',
    isKnobby: true, isHubMotor: true, hasRotor: false, partKey: 'motor',
  }, mats);

  const bodyH = isV13 ? 0.72 : isV14 ? 0.48 : 0.58;
  const bodyL = isV13 ? 0.46 : isV14 ? 0.54 : 0.52;

  for (const s of [-1, 1]) {
    const pack = makeMesh(THREE, new THREE.BoxGeometry(bodyL, bodyH, 0.13), mats.battery, `tower_batt_${s}`, 'battery', 'battery');
    pack.position.set(0, 0.14, s * 0.205);
    root.add(pack);
    const panel = makeMesh(THREE, new THREE.BoxGeometry(bodyL * 0.92, bodyH * 0.90, 0.03), mats.body, `tower_panel_${s}`, 'frame', 'body_paint');
    panel.position.set(0, 0.14, s * 0.28);
    root.add(panel);

    if (isF22) {
      // KINGSONG F22 PRO: Unmistakable 4-CORNER QUAD-STANCHION suspension!
      for (const ex of [-0.22, 0.22]) {
        root.add(makeTube(THREE, [ex, -0.24, s * 0.24], [ex, 0.52, s * 0.24], 0.028, 0.028, mats.accent, `f22_quad_${ex}_${s}`, 'suspension', 'fork_anodized'));
      }
    } else {
      root.add(makeTube(THREE, [0, -0.24, s * 0.22], [0, bodyH * 0.85, s * 0.22], 0.034, 0.034, mats.accent, `tower_stanchion_${s}`, 'suspension', 'fork_anodized'));
    }

    // CNC Pedals
    const pedal = makeMesh(THREE, new THREE.BoxGeometry(0.34, 0.026, 0.16), mats.chrome, `tower_pedal_${s}`, 'frame', 'chrome');
    pedal.position.set(0, -0.28, s * 0.34);
    root.add(pedal);
  }

  // Vivid orange corner bumpers & rear progressive coil shock on InMotion V14 Adventure!
  if (isV14) {
    for (const ex of [-0.29, 0.29]) {
      const bumper = makeMesh(THREE, new THREE.BoxGeometry(0.08, 0.44, 0.46), mats.accent, `v14_bumper_${ex}`, 'frame', 'fork_anodized');
      bumper.position.set(ex, 0.16, 0);
      root.add(bumper);
    }
    root.add(buildCoilShock(THREE, [-0.26, 0.36, 0], [-0.26, -0.14, 0], 0.045, 7, mats, 'v14_rear_coil'));
  }

  const topDeck = makeMesh(THREE, new THREE.BoxGeometry(bodyL * 0.95, 0.10, 0.36), mats.controller, 'tower_top', 'controller', 'controller');
  topDeck.position.set(0, 0.14 + bodyH * 0.52, 0);
  root.add(topDeck);

  const tft = makeMesh(THREE, new THREE.PlaneGeometry(0.16, 0.11), mats.tft, 'tower_tft', 'cockpit', 'tft');
  tft.position.set(0.12, 0.20 + bodyH * 0.52, 0);
  tft.rotation.x = -Math.PI / 2;
  root.add(tft);

  buildOptics(THREE, root, {
    hlX: bodyL * 0.56, hlY: 0.10 + bodyH * 0.45, tailX: -bodyL * 0.56, tailY: 0.08 + bodyH * 0.40,
    hasDual: isV13,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 14: AERO / SKELETON LINKAGE EUC
// (KingSong S22 Pro Skeleton + Yellow Coil, KingSong S19, Begode Extreme/Master/Panther)
// =====================================================================
function buildEucAeroTrail(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ws = cfg.wheelScale || 1.02;
  const isS22 = v.includes('KINGSONG');
  const wheelR = 0.52 * ws;

  buildWheelAssembly(THREE, root, {
    cx: 0, cy: -0.10, outerR: wheelR, tireW: 0.24, namePrefix: 'main_wheel',
    isKnobby: true, isHubMotor: true, hasRotor: false, partKey: 'motor',
  }, mats);

  // Slanted aggressive side battery pods + power pads
  for (const s of [-1, 1]) {
    const podPts = isS22
      ? [[-0.28, -0.02], [-0.14, 0.44], [0.22, 0.48], [0.34, 0.08], [0.18, -0.16], [-0.18, -0.16]]
      : [[-0.30, -0.08], [-0.26, 0.44], [0.26, 0.44], [0.30, -0.08]];
    const pod = makeExtruded(THREE, podPts, 0.14, 0.02, mats.battery, `aero_euc_batt_${s}`, 'battery', 'battery');
    pod.position.z = s * 0.21;
    root.add(pod);

    // Sculpted side power jump pads (grip wings)
    const pad = makeExtruded(THREE, [
      [-0.22, 0.02], [-0.12, 0.34], [0.16, 0.34], [0.22, 0.02], [0.06, -0.08], [-0.08, -0.08]
    ], 0.045, 0.015, mats.body, `euc_powerpad_${s}`, 'frame', 'body_paint');
    pad.position.z = s * 0.305;
    root.add(pad);

    // Slider rail + CNC pedal
    root.add(makeTube(THREE, [-0.14, -0.22, s * 0.20], [-0.02, 0.46, s * 0.20], 0.024, 0.024, mats.frame, `euc_rail_${s}`, 'suspension', 'frame'));
    const pedal = makeMesh(THREE, new THREE.BoxGeometry(0.36, 0.026, 0.17), mats.chrome, `aero_pedal_${s}`, 'frame', 'chrome');
    pedal.position.set(0, -0.29, s * 0.35);
    root.add(pedal);
  }

  // Iconic exposed bright yellow/red rear linkage coil shock!
  root.add(buildCoilShock(THREE, [-0.12, 0.42, 0], [-0.28, -0.12, 0], 0.052, 8, mats, 'euc_linkage_coil'));

  // Angled high top controller housing + integrated S22/Begode saddle
  const topSeat = makeExtruded(THREE, [
    [-0.30, 0.46], [0.24, 0.54], [0.28, 0.44], [-0.26, 0.38]
  ], 0.28, 0.022, mats.seat, 'euc_aero_seat', 'frame', 'seat_leather');
  root.add(topSeat);
  const ctrl = makeMesh(THREE, new THREE.BoxGeometry(0.34, 0.10, 0.26), mats.controller, 'euc_aero_ctrl', 'controller', 'controller');
  ctrl.position.set(0.06, 0.44, 0);
  root.add(ctrl);

  buildOptics(THREE, root, {
    hlX: 0.36, hlY: 0.42, tailX: -0.34, tailY: 0.38,
    hasDual: true,
  }, mats);
}

// =====================================================================
// CHASSIS BUILDER 15: CARBON HYDROFOIL EFOIL (Fliteboard Ultra, Lift4, Waydoo EVO)
// =====================================================================
function buildHydrofoilEfoil(THREE, root, cfg, mats) {
  const v = cfg.variant || '';
  const ls = cfg.bodyLengthScale || 1.05;
  const hasDuct = !v.includes('LIFT');

  // Sculpted surfboard hull (top-down outline extruded along Y, then rotated into XZ plane!)
  const boardShape = new THREE.Shape();
  boardShape.moveTo(1.06 * ls, 0);
  boardShape.bezierCurveTo(0.88 * ls, 0.26, 0.22 * ls, 0.35, -0.34 * ls, 0.31);
  boardShape.bezierCurveTo(-0.78 * ls, 0.26, -0.98 * ls, 0.18, -1.04 * ls, 0.12);
  boardShape.lineTo(-1.04 * ls, -0.12);
  boardShape.bezierCurveTo(-0.98 * ls, -0.18, -0.78 * ls, -0.26, -0.34 * ls, -0.31);
  boardShape.bezierCurveTo(0.22 * ls, -0.35, 0.88 * ls, -0.26, 1.06 * ls, 0);

  const hullGeo = new THREE.ExtrudeGeometry(boardShape, {
    depth: 0.095,
    bevelEnabled: true,
    bevelThickness: 0.032,
    bevelSize: 0.038,
    bevelSegments: 4,
    curveSegments: 18,
  });
  hullGeo.rotateX(Math.PI / 2);
  const hull = makeMesh(THREE, hullGeo, mats.body, 'efoil_carbon_hull', 'frame', 'body_paint');
  hull.position.y = 0.24;
  root.add(hull);

  // EVA foam diamond traction deck pad + recessed waterproof battery hatch
  const padGeo = new THREE.ExtrudeGeometry(boardShape, { depth: 0.012, bevelEnabled: false, curveSegments: 14 });
  padGeo.rotateX(Math.PI / 2);
  padGeo.scale(0.86, 1, 0.82);
  const pad = makeMesh(THREE, padGeo, mats.deckGrip, 'efoil_eva_pad', 'frame', 'tire_rubber');
  pad.position.set(-0.04 * ls, 0.282, 0);
  root.add(pad);

  const batt = makeMesh(THREE, new THREE.BoxGeometry(0.54 * ls, 0.06, 0.34), mats.battery, 'efoil_waterproof_batt', 'battery', 'battery');
  batt.position.set(-0.06 * ls, 0.23, 0);
  root.add(batt);
  const esc = makeMesh(THREE, new THREE.BoxGeometry(0.22, 0.05, 0.20), mats.controller, 'efoil_esc', 'controller', 'controller');
  esc.position.set(0.32 * ls, 0.22, 0);
  root.add(esc);

  // Hydrodynamic airfoil carbon mast strut
  const mastShape = new THREE.Shape();
  mastShape.moveTo(0.09, 0);
  mastShape.quadraticCurveTo(0.02, 0.026, -0.10, 0);
  mastShape.quadraticCurveTo(0.02, -0.026, 0.09, 0);
  const mastGeo = new THREE.ExtrudeGeometry(mastShape, { depth: 0.90, bevelEnabled: false, curveSegments: 10 });
  mastGeo.rotateX(Math.PI / 2);
  const mast = makeMesh(THREE, mastGeo, mats.frame, 'efoil_carbon_mast', 'suspension', 'frame');
  mast.position.set(-0.08 * ls, 0.14, 0);
  root.add(mast);

  // Streamlined underwater torpedo fuselage & motor pod
  const pod = makeMesh(THREE, new THREE.CapsuleGeometry(0.048, 0.72, 10, 18), mats.motor, 'efoil_torpedo_pod', 'motor', 'motor');
  pod.rotation.z = Math.PI / 2;
  pod.position.set(-0.04 * ls, -0.76, 0);
  root.add(pod);

  // Sweeping NACA carbon front hydrofoil wing + rear stabilizer wing
  const frontWing = makeExtruded(THREE, [
    [0.08, 0.012], [-0.04, 0.018], [-0.14, 0.004], [-0.04, -0.008], [0.08, -0.004]
  ], 1.18, 0.008, mats.accent, 'efoil_front_wing', 'brakes', 'fork_anodized');
  frontWing.position.set(0.18 * ls, -0.76, 0);
  root.add(frontWing);

  const rearWing = makeExtruded(THREE, [
    [0.05, 0.008], [-0.08, 0.004], [-0.02, -0.006]
  ], 0.52, 0.005, mats.accent, 'efoil_rear_wing', 'brakes', 'fork_anodized');
  rearWing.position.set(-0.46 * ls, -0.76, 0);
  root.add(rearWing);

  // Spinning 3-blade underwater hydrofoil propeller (+ optional safety duct)
  const propPivot = new THREE.Group();
  propPivot.name = 'prop_pivot';
  propPivot.position.set(-0.24 * ls, -0.76, 0);
  propPivot.userData.isProp = true;
  propPivot.userData.origPos = propPivot.position.clone();
  propPivot.userData.partKey = 'motor';
  for (let i = 0; i < 3; i++) {
    const blade = makeMesh(THREE, new THREE.BoxGeometry(0.016, 0.11, 0.036), mats.chrome, `prop_blade_${i}`, 'motor', 'chrome');
    const a = (i / 3) * Math.PI * 2;
    blade.position.set(0, Math.cos(a) * 0.055, Math.sin(a) * 0.055);
    blade.rotation.x = a;
    blade.rotation.y = 0.45;
    propPivot.add(blade);
  }
  root.add(propPivot);
  if (hasDuct) {
    const duct = makeMesh(THREE, new THREE.TorusGeometry(0.115, 0.014, 10, 28), mats.frame, 'efoil_prop_duct', 'motor', 'frame');
    duct.rotation.y = Math.PI / 2;
    duct.position.set(-0.24 * ls, -0.76, 0);
    root.add(duct);
  }

  // Floating wireless handheld eFoil remote beside nose
  const remote = makeMesh(THREE, new THREE.BoxGeometry(0.14, 0.04, 0.06), mats.frame, 'efoil_remote', 'cockpit', 'frame');
  remote.position.set(0.76 * ls, 0.36, 0);
  root.add(remote);

  buildOptics(THREE, root, {
    hlX: 1.02 * ls, hlY: 0.23, tailX: -1.02 * ls, tailY: 0.22,
  }, mats);
}

// =====================================================================
// MASTER BUILDER ENTRYPOINT
// =====================================================================
export function buildRealWorldPev(THREE, cfg, textures) {
  const root = new THREE.Group();
  root.name = `pev_${cfg.blueprintType || 'EMOTO_MX_DIRT'}_${cfg.variant || 'DEFAULT'}`;

  const bodyCol = arrColor(THREE, cfg.bodyRgb, 0x252a33);
  const accentCol = arrColor(THREE, cfg.accentRgb, 0xd4af37);
  const caliperCol = arrColor(THREE, cfg.caliperRgb, 0xdc2626);
  const secCol = arrColor(THREE, cfg.secondaryRgb, 0x3b4252);
  const frameCol = arrColor(THREE, cfg.frameRgb, 0x22262e);
  const seatCol = arrColor(THREE, cfg.seatRgb, 0x1b1d22);
  const rimCol = arrColor(THREE, cfg.rimRgb, 0x232730);
  const paintMet = typeof cfg.paintMetallic === 'number' ? cfg.paintMetallic : 0.56;

  // Material palette (showroom.html clones per mesh so render modes never bleed)
  const mats = {
    body: new THREE.MeshPhysicalMaterial({
      name: 'body_paint', color: bodyCol, metalness: paintMet, roughness: 0.22,
      clearcoat: 1.0, clearcoatRoughness: 0.07,
    }),
    frame: new THREE.MeshPhysicalMaterial({
      name: 'frame_alloy', color: frameCol, metalness: 0.65, roughness: 0.34,
      clearcoat: 0.28, clearcoatRoughness: 0.24,
    }),
    accent: new THREE.MeshPhysicalMaterial({
      name: 'fork_anodized', color: accentCol, metalness: 0.85, roughness: 0.22,
      clearcoat: 0.65, clearcoatRoughness: 0.14,
    }),
    caliper: new THREE.MeshPhysicalMaterial({
      name: 'caliper_cnc', color: caliperCol, metalness: 0.78, roughness: 0.20,
      clearcoat: 0.90,
    }),
    chrome: new THREE.MeshPhysicalMaterial({
      name: 'chrome_stanchion', color: 0xe5e7eb, metalness: 0.96, roughness: 0.08,
    }),
    tireKnobby: new THREE.MeshPhysicalMaterial({
      name: 'tire_rubber', color: 0x181a1f, metalness: 0.04, roughness: 0.90,
      bumpMap: textures.tireKnobbyBump, bumpScale: 0.022, clearcoat: 0.0,
    }),
    tireStreet: new THREE.MeshPhysicalMaterial({
      name: 'tire_rubber', color: 0x17191e, metalness: 0.05, roughness: 0.82,
      bumpMap: textures.tireStreetBump, bumpScale: 0.012, clearcoat: 0.0,
    }),
    deckGrip: new THREE.MeshPhysicalMaterial({
      name: 'tire_rubber', color: 0x181b20, metalness: 0.06, roughness: 0.86,
      bumpMap: textures.deckGripBump, bumpScale: 0.015, clearcoat: 0.0,
    }),
    rim: new THREE.MeshPhysicalMaterial({
      name: 'rim_disc', color: rimCol, metalness: 0.82, roughness: 0.26, clearcoat: 0.40,
    }),
    rotor: new THREE.MeshPhysicalMaterial({
      name: 'rotor_steel', color: 0xdbe4f0, map: textures.rotorMap, metalness: 0.92, roughness: 0.24,
    }),
    seat: new THREE.MeshPhysicalMaterial({
      name: 'seat_leather', color: seatCol, metalness: 0.06, roughness: 0.72,
      bumpMap: textures.seatBump, bumpScale: 0.010, clearcoat: 0.10,
    }),
    wood: new THREE.MeshPhysicalMaterial({
      name: 'wood_tank', color: 0xffffff, map: textures.woodMap, metalness: 0.08, roughness: 0.28,
      clearcoat: 0.92, clearcoatRoughness: 0.08,
    }),
    battery: new THREE.MeshPhysicalMaterial({
      name: 'battery_pack', color: 0x1e2530, metalness: 0.52, roughness: 0.36,
    }),
    motor: new THREE.MeshPhysicalMaterial({
      name: 'motor_hub', color: secCol, metalness: 0.80, roughness: 0.28,
    }),
    controller: new THREE.MeshPhysicalMaterial({
      name: 'controller_foc', color: 0x2a313d, metalness: 0.84, roughness: 0.26,
    }),
    tft: new THREE.MeshPhysicalMaterial({
      name: 'tft_screen', color: 0xffffff, map: textures.tftMap,
      emissive: 0x38bdf8, emissiveMap: textures.tftMap, emissiveIntensity: 1.1,
      metalness: 0.1, roughness: 0.12, clearcoat: 1.0,
    }),
    headlight: new THREE.MeshPhysicalMaterial({
      name: 'headlight_optic', color: 0xf8fafc, emissive: 0xe0f2fe, emissiveIntensity: 2.4,
      metalness: 0.1, roughness: 0.08, clearcoat: 1.0,
    }),
    taillight: new THREE.MeshPhysicalMaterial({
      name: 'taillight_optic', color: 0xef4444, emissive: 0xdc2626, emissiveIntensity: 2.1,
      metalness: 0.1, roughness: 0.1, clearcoat: 1.0,
    }),
    rgbStrip: new THREE.MeshPhysicalMaterial({
      name: 'rgb_strip', color: accentCol, emissive: accentCol, emissiveIntensity: 2.2,
      metalness: 0.1, roughness: 0.15,
    }),
    signalOff: new THREE.MeshPhysicalMaterial({
      name: 'signal_lens', color: 0x334155, metalness: 0.15, roughness: 0.2,
    }),
    windscreen: new THREE.MeshPhysicalMaterial({
      name: 'windscreen_glass', color: 0x93c5fd, transparent: true, opacity: 0.34,
      metalness: 0.15, roughness: 0.06, clearcoat: 1.0, depthWrite: false,
    }),
  };

  switch (cfg.blueprintType) {
    case 'EMOTO_STEALTH_MONOCOQUE':
      buildEmotoStealthMonocoque(THREE, root, cfg, mats);
      break;
    case 'EMOTO_STREET_NAKED':
      buildEmotoStreetNaked(THREE, root, cfg, mats);
      break;
    case 'EMOTO_MAXI_SCOOTER':
      buildEmotoMaxiScooter(THREE, root, cfg, mats);
      break;
    case 'EBIKE_SCRAMBLER_MOPED':
      buildEbikeScramblerMoped(THREE, root, cfg, mats);
      break;
    case 'EBIKE_FAT_ALLTERRAIN':
      buildEbikeFatAllTerrain(THREE, root, cfg, mats);
      break;
    case 'EBIKE_MOUNTAIN_FULLSUSP':
      buildEbikeMountainFullSusp(THREE, root, cfg, mats);
      break;
    case 'EBIKE_COMPACT_FOLDING':
      buildEbikeCompactFolding(THREE, root, cfg, mats);
      break;
    case 'SCOOTER_DUAL_STEM_OFFROAD':
      buildScooterDualStem(THREE, root, cfg, mats);
      break;
    case 'SCOOTER_TUBULAR_RACING':
      buildScooterTubularRacing(THREE, root, cfg, mats);
      break;
    case 'SCOOTER_MONOCOQUE_AERO':
      buildScooterMonocoqueAero(THREE, root, cfg, mats);
      break;
    case 'EUC_ARMORED_ROLLCAGE':
      buildEucArmoredRollcage(THREE, root, cfg, mats);
      break;
    case 'EUC_SLIM_TOWER_SUSP':
      buildEucSlimTower(THREE, root, cfg, mats);
      break;
    case 'EUC_AERO_TRAIL':
      buildEucAeroTrail(THREE, root, cfg, mats);
      break;
    case 'HYDROFOIL_EFOIL':
      buildHydrofoilEfoil(THREE, root, cfg, mats);
      break;
    case 'EMOTO_MX_DIRT':
    default:
      buildEmotoMxDirt(THREE, root, cfg, mats);
      break;
  }

  // Real-world forged aluminum side kickstand for two-wheeled grounded PEVs
  const bp = cfg.blueprintType || 'EMOTO_MX_DIRT';
  if (!bp.startsWith('EUC_') && bp !== 'HYDROFOIL_EFOIL') {
    const b = new THREE.Box3().setFromObject(root);
    const groundY = b.min.y;
    const kickPivotX = -0.14;
    const kickPivotY = groundY + 0.34;
    root.add(makeTube(
      THREE,
      [kickPivotX, kickPivotY, 0.10],
      [kickPivotX - 0.14, groundY + 0.02, 0.28],
      0.013, 0.010, mats.frame, 'frame_kickstand_leg', 'frame', 'frame', 8
    ));
    const footPad = makeMesh(THREE, new THREE.BoxGeometry(0.06, 0.016, 0.06), mats.frame, 'frame_kickstand_pad', 'frame', 'frame');
    footPad.position.set(kickPivotX - 0.15, groundY + 0.012, 0.29);
    root.add(footPad);
  }

  return root;
}
