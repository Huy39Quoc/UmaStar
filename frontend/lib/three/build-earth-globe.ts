"use client";

import * as THREE from "three";
import {
  VIETNAM_ARCHIPELAGOS,
  VIETNAM_BORDERS,
  type IllustrativeRoute,
} from "@/const";

const RAD = Math.PI / 180;

export type TrackDisposable = <T extends { dispose: () => void }>(item: T) => T;

export interface GlobeRouteGroup {
  group: THREE.Group;
  at: (t: number) => THREE.Vector3;
  moving: THREE.Mesh;
  city: Array<[THREE.Sprite, THREE.Object3D]>;
}

export interface BuiltEarthGlobe {
  spinGroup: THREE.Group;
  routeGroups: GlobeRouteGroup[];
  globeLabels: Array<[THREE.Sprite, THREE.Object3D]>;
}

export interface BuildEarthGlobeOptions {
  earthGroup: THREE.Group;
  radius: number;
  routes: IllustrativeRoute[];
  renderer: THREE.WebGLRenderer;
  track: TrackDisposable;
  colors: {
    champagne: THREE.Color;
    ivory: THREE.Color;
    midnight: THREE.Color;
    blueDust: THREE.Color;
    champagneHex: string;
    ivoryHex: string;
    obsidianHex: string;
  };
}

/** Converts geographic longitude/latitude (degrees) to a point on a sphere of the given radius. */
export function vec3FromLonLat(
  lon: number,
  lat: number,
  radius = 1,
): THREE.Vector3 {
  const l = lon * RAD;
  const p = lat * RAD;
  return new THREE.Vector3(
    Math.cos(p) * Math.sin(l) * radius,
    Math.sin(p) * radius,
    Math.cos(p) * Math.cos(l) * radius,
  );
}

/** Creates a tracked polyline in 3D space. */
export function makeTrackedLine(
  points: THREE.Vector3[],
  color: THREE.Color,
  opacity: number,
  track: TrackDisposable,
): THREE.Line {
  const geo = track(new THREE.BufferGeometry().setFromPoints(points));
  const mat = track(
    new THREE.LineBasicMaterial({
      color,
      transparent: opacity < 1,
      opacity,
      depthWrite: false,
    }),
  );
  return new THREE.Line(geo, mat);
}

/** Creates a tracked circular orbital ring in the XY plane. */
export function makeTrackedRing(
  radius: number,
  color: THREE.Color,
  opacity: number,
  track: TrackDisposable,
): THREE.Line {
  const pts = Array.from(
    { length: 129 },
    (_, i) =>
      new THREE.Vector3(
        radius * Math.cos((i * Math.PI) / 64),
        radius * Math.sin((i * Math.PI) / 64),
        0,
      ),
  );
  return makeTrackedLine(pts, color, opacity, track);
}

function createLabelPillSprite(
  text: string,
  colorHex: string,
  size: number,
  track: TrackDisposable,
): THREE.Sprite {
  const canvas = document.createElement("canvas");
  canvas.width = 280;
  canvas.height = 68;
  const ctx = canvas.getContext("2d");
  if (ctx) {
    ctx.font = "600 21px 'JetBrains Mono', 'Be Vietnam Pro', sans-serif";
    ctx.textAlign = "center";
    ctx.textBaseline = "middle";

    const metrics = ctx.measureText(text);
    const pw = Math.min(256, Math.max(76, metrics.width + 26));
    const ph = 36;
    ctx.fillStyle = "rgba(8, 13, 22, 0.76)";
    ctx.beginPath();
    ctx.roundRect((280 - pw) / 2, (68 - ph) / 2, pw, ph, 999);
    ctx.fill();
    ctx.strokeStyle = "rgba(201, 183, 156, 0.45)";
    ctx.lineWidth = 1.5;
    ctx.stroke();

    ctx.fillStyle = colorHex;
    ctx.fillText(text, 140, 34);
  }
  const texture = track(new THREE.CanvasTexture(canvas));
  texture.colorSpace = THREE.SRGBColorSpace;
  const material = track(
    new THREE.SpriteMaterial({
      map: texture,
      transparent: true,
      depthWrite: false,
    }),
  );
  const sprite = new THREE.Sprite(material);
  sprite.scale.set(2.15 * size, 0.52 * size, 1);
  return sprite;
}

/**
 * Builds the photorealistic 3D Earth globe with NASA surface/normal/specular maps,
 * dual atmospheric rim shaders, glowing Vietnam borders & archipelagos, and flight arcs.
 */
export function buildEarthGlobe({
  earthGroup,
  radius: R,
  routes,
  renderer,
  track,
  colors,
}: BuildEarthGlobeOptions): BuiltEarthGlobe {
  const { champagne, ivory, midnight, blueDust, champagneHex, ivoryHex } =
    colors;

  const spinGroup = new THREE.Group();
  earthGroup.add(spinGroup);

  const sphereGeo = track(new THREE.SphereGeometry(R, 64, 48));
  const sphereMat = track(
    new THREE.MeshPhongMaterial({
      color: midnight.clone(),
      specular: new THREE.Color(0x5b85b3),
      shininess: 26,
      normalScale: new THREE.Vector2(0.6, 0.6),
      emissive: new THREE.Color(0xffffff),
      emissiveIntensity: 0.34,
    }),
  );
  const earthMesh = new THREE.Mesh(sphereGeo, sphereMat);
  // Rotate -90 deg so equirectangular lon=0 (+X on SphereGeometry) aligns with vec3FromLonLat (+Z).
  earthMesh.rotation.y = -Math.PI / 2;
  spinGroup.add(earthMesh);

  const texLoader = new THREE.TextureLoader();
  const maxAniso = Math.min(8, renderer.capabilities.getMaxAnisotropy());
  texLoader.load("/textures/earth-umastar.jpg", (tex) => {
    tex.colorSpace = THREE.SRGBColorSpace;
    tex.anisotropy = maxAniso;
    track(tex);
    sphereMat.color.setHex(0xffffff);
    sphereMat.map = tex;
    sphereMat.emissiveMap = tex;
    sphereMat.needsUpdate = true;
  });
  texLoader.load("/textures/earth-normal.jpg", (tex) => {
    tex.anisotropy = maxAniso;
    track(tex);
    sphereMat.normalMap = tex;
    sphereMat.needsUpdate = true;
  });
  texLoader.load("/textures/earth-specular.jpg", (tex) => {
    tex.anisotropy = maxAniso;
    track(tex);
    sphereMat.specularMap = tex;
    sphereMat.needsUpdate = true;
  });

  // Inner atmospheric horizon scatter
  const innerAtmoGeo = track(new THREE.SphereGeometry(R * 1.007, 48, 32));
  const innerAtmoMat = track(
    new THREE.ShaderMaterial({
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.FrontSide,
      uniforms: { tint: { value: new THREE.Color(0x6da6de) } },
      vertexShader:
        "varying vec3 n; varying vec3 v; void main(){vec4 p=modelViewMatrix*vec4(position,1.0); n=normalize(normalMatrix*normal); v=normalize(-p.xyz); gl_Position=projectionMatrix*p;}",
      fragmentShader:
        "varying vec3 n; varying vec3 v; uniform vec3 tint; void main(){float a=pow(1.0-max(0.0,dot(normalize(n),normalize(v))),3.2); gl_FragColor=vec4(tint,a*0.46);}",
    }),
  );
  spinGroup.add(new THREE.Mesh(innerAtmoGeo, innerAtmoMat));

  // Outer volumetric atmospheric halo
  const outerAtmoGeo = track(new THREE.SphereGeometry(R * 1.13, 48, 32));
  const outerAtmoMat = track(
    new THREE.ShaderMaterial({
      transparent: true,
      depthWrite: false,
      blending: THREE.AdditiveBlending,
      side: THREE.BackSide,
      uniforms: { tint: { value: new THREE.Color(0x558bc4) } },
      vertexShader:
        "varying vec3 n; varying vec3 v; void main(){vec4 p=modelViewMatrix*vec4(position,1.0); n=normalize(normalMatrix*normal); v=normalize(-p.xyz); gl_Position=projectionMatrix*p;}",
      fragmentShader:
        "varying vec3 n; varying vec3 v; uniform vec3 tint; void main(){float rim=clamp(dot(normalize(n),-normalize(v)),0.0,1.0); float glow=pow(smoothstep(0.0,0.47,rim),2.3)*0.42; gl_FragColor=vec4(tint,glow);}",
    }),
  );
  spinGroup.add(new THREE.Mesh(outerAtmoGeo, outerAtmoMat));

  // Subtle latitude / longitude grid
  for (let lo = -180; lo < 180; lo += 30) {
    spinGroup.add(
      makeTrackedLine(
        Array.from({ length: 91 }, (_, j) =>
          vec3FromLonLat(lo, -90 + j * 2, R * 1.003),
        ),
        blueDust,
        0.09,
        track,
      ),
    );
  }
  for (let la = -60; la <= 60; la += 30) {
    spinGroup.add(
      makeTrackedLine(
        Array.from({ length: 181 }, (_, j) =>
          vec3FromLonLat(-180 + j * 2, la, R * 1.003),
        ),
        blueDust,
        0.09,
        track,
      ),
    );
  }

  // Highlight Vietnam mainland + Phu Quoc & Hoang Sa / Truong Sa archipelagos
  const vnGlowColor = new THREE.Color(0xf2e0be);
  for (const ring of VIETNAM_BORDERS) {
    spinGroup.add(
      makeTrackedLine(
        ring.map(([lo, la]) => vec3FromLonLat(lo, la, R * 1.005)),
        vnGlowColor,
        0.92,
        track,
      ),
    );
  }

  const globeLabels: Array<[THREE.Sprite, THREE.Object3D]> = [];
  const islandDotGeo = track(new THREE.SphereGeometry(0.032, 10, 8));
  const islandDotMat = track(
    new THREE.MeshBasicMaterial({ color: vnGlowColor }),
  );
  for (const arch of VIETNAM_ARCHIPELAGOS) {
    for (const [ilo, ila] of arch.islands) {
      const dot = new THREE.Mesh(islandDotGeo, islandDotMat);
      dot.position.copy(vec3FromLonLat(ilo, ila, R * 1.008));
      spinGroup.add(dot);
    }
    const anchor = new THREE.Object3D();
    anchor.position.copy(
      vec3FromLonLat(arch.center[0], arch.center[1], R * 1.015),
    );
    spinGroup.add(anchor);
    const sprite = createLabelPillSprite(
      arch.label,
      champagneHex,
      0.74,
      track,
    );
    sprite.position.copy(
      vec3FromLonLat(arch.labelPos[0], arch.labelPos[1], R * 1.07),
    );
    spinGroup.add(sprite);
    globeLabels.push([sprite, anchor]);
  }

  const orbitRing = makeTrackedRing(R * 1.26, champagne, 0.24, track);
  orbitRing.rotation.set(0.94, 0.12, -0.32);
  earthGroup.add(orbitRing);
  const outerRing = makeTrackedRing(R * 1.16, blueDust, 0.13, track);
  outerRing.position.z = -0.1;
  earthGroup.add(outerRing);

  const markerGeo = track(new THREE.SphereGeometry(0.068, 16, 12));
  const markerHaloGeo = track(new THREE.SphereGeometry(0.115, 16, 12));
  const markerMat = track(new THREE.MeshBasicMaterial({ color: ivory }));
  const markerHaloMat = track(
    new THREE.MeshBasicMaterial({
      color: champagne,
      transparent: true,
      opacity: 0.28,
      depthWrite: false,
    }),
  );
  const routeTubeMat = track(
    new THREE.MeshBasicMaterial({
      color: new THREE.Color(0xdec7a1),
      transparent: true,
      opacity: 0.86,
    }),
  );
  const movingGeo = track(new THREE.SphereGeometry(0.056, 12, 8));
  const movingMat = track(new THREE.MeshBasicMaterial({ color: 0xfff7e8 }));

  const seenCities = new Set<string>();
  const routeGroups: GlobeRouteGroup[] = routes.map((r) => {
    const group = new THREE.Group();
    spinGroup.add(group);
    const a = vec3FromLonLat(r.from.lon, r.from.lat);
    const b = vec3FromLonLat(r.to.lon, r.to.lat);
    const angle = a.angleTo(b);
    const sin = Math.sin(angle) || 1;

    const at = (t: number) =>
      a
        .clone()
        .multiplyScalar(Math.sin((1 - t) * angle) / sin)
        .addScaledVector(b, Math.sin(t * angle) / sin)
        .normalize()
        .multiplyScalar(R * (1.014 + 0.16 * Math.sin(Math.PI * t)));

    const pts = Array.from({ length: 81 }, (_, i) => at(i / 80));
    const curve = new THREE.CatmullRomCurve3(pts);
    const tubeGeo = track(new THREE.TubeGeometry(curve, 80, 0.017, 6, false));
    group.add(new THREE.Mesh(tubeGeo, routeTubeMat));

    const city: Array<[THREE.Sprite, THREE.Object3D]> = [];
    for (const pt of [r.from, r.to]) {
      if (seenCities.has(pt.label)) continue;
      seenCities.add(pt.label);

      const markerPos = vec3FromLonLat(pt.lon, pt.lat, R * 1.022);
      const marker = new THREE.Mesh(markerGeo, markerMat);
      marker.position.copy(markerPos);
      group.add(marker);

      const halo = new THREE.Mesh(markerHaloGeo, markerHaloMat);
      halo.position.copy(markerPos);
      group.add(halo);

      const sprite = createLabelPillSprite(pt.label, ivoryHex, 1, track);
      sprite.position.copy(vec3FromLonLat(pt.lon, pt.lat, R * 1.08));
      sprite.position.y += pt.label === "TP.HCM" ? -0.24 : 0.24;
      group.add(sprite);
      city.push([sprite, marker]);
    }

    const moving = new THREE.Mesh(movingGeo, movingMat);
    group.add(moving);
    return { group, at, moving, city };
  });

  return { spinGroup, routeGroups, globeLabels };
}
