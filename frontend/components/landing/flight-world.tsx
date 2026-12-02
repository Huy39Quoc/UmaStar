"use client";

import { useEffect, useRef } from "react";
import * as THREE from "three";
import type { FlightWorldProps } from "@/interfaces/flight-world";
import { readUmaThreePalette } from "@/lib/three/token-adapter";
import {
  buildEarthGlobe,
  makeTrackedRing,
  type GlobeRouteGroup,
} from "@/lib/three/build-earth-globe";
import { createStarfield2DRenderer } from "@/lib/three/flight-backdrop-2d";

const STEP_Z = 48;
const VIEW_Z = 16;
const TAU = Math.PI * 2;
const RAD = Math.PI / 180;
const GLOBE_RADIUS = 3.65;

function sat(v: number): number {
  return Math.max(0, Math.min(1, v));
}

function smooth(v: number): number {
  const s = sat(v);
  return s * s * (3 - 2 * s);
}

function clamp(v: number, min: number, max: number): number {
  return Math.min(max, Math.max(min, v));
}

function createSafeWebGLRenderer(
  canvas: HTMLCanvasElement,
): THREE.WebGLRenderer | null {
  const attrs: WebGLContextAttributes = {
    alpha: true,
    antialias: true,
    powerPreference: "high-performance",
  };
  let gl: WebGLRenderingContext | WebGL2RenderingContext | null = null;
  try {
    gl =
      (canvas.getContext("webgl2", attrs) as WebGL2RenderingContext | null) ??
      (canvas.getContext("webgl", attrs) as WebGLRenderingContext | null);
  } catch {
    return null;
  }
  if (!gl || gl.isContextLost()) return null;

  try {
    return new THREE.WebGLRenderer({ canvas, context: gl, ...attrs });
  } catch {
    return null;
  }
}

export function FlightWorld({
  routes,
  paused,
  heroMediaNode,
  careMediaNode,
  globeOverlayNode,
  journeyMediaNode,
  sectionIds,
  copyElementsRef,
  scrollProgressRef,
  dragOffsetRef,
  pitchOffsetRef,
  onChapterChange,
  onWebglStateChange,
  goToChapterRef,
}: FlightWorldProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const fallbackCanvasRef = useRef<HTMLCanvasElement>(null);
  const filmLayerRef = useRef<HTMLDivElement>(null);
  const careObjectRef = useRef<HTMLDivElement>(null);
  const globeObjectRef = useRef<HTMLDivElement>(null);
  const journeyObjectRef = useRef<HTMLDivElement>(null);
  const pausedRef = useRef(paused);

  useEffect(() => {
    pausedRef.current = paused;
  }, [paused]);

  useEffect(() => {
    const canvas = canvasRef.current;
    const fallbackCanvas = fallbackCanvasRef.current;
    if (!canvas) return;

    const palette = readUmaThreePalette();
    const champagneColor = palette.champagne;
    const steelColor = palette.steel;
    const ivoryColor = palette.ivory;
    const midnightColor = palette.midnight;
    const obsidianColor = palette.obsidian;
    const blueDust = steelColor.clone().lerp(ivoryColor, 0.42);
    const champagneHex = `#${champagneColor.getHexString()}`;
    const ivoryHex = `#${ivoryColor.getHexString()}`;
    const obsidianHex = `#${obsidianColor.getHexString()}`;

    const disposables: Array<{ dispose: () => void }> = [];
    const track = <T extends { dispose: () => void }>(item: T): T => {
      disposables.push(item);
      return item;
    };

    let renderer = createSafeWebGLRenderer(canvas);
    const syncCanvasVisibility = (webglOn: boolean) => {
      onWebglStateChange(webglOn);
      canvas.style.display = webglOn ? "block" : "none";
      if (fallbackCanvas) {
        fallbackCanvas.style.display = webglOn ? "none" : "block";
      }
    };
    syncCanvasVisibility(Boolean(renderer));

    const handleContextLost = (event: Event) => {
      event.preventDefault();
      renderer = null;
      syncCanvasVisibility(false);
    };
    if (renderer) {
      canvas.addEventListener("webglcontextlost", handleContextLost);
    }

    // --- Three.js Scene setup ---
    let scene: THREE.Scene | null = null;
    let camera: THREE.PerspectiveCamera | null = null;
    let stations: THREE.Group[] = [];
    let careHaloGroup: THREE.Group | null = null;
    let earthGroup: THREE.Group | null = null;
    let spinGroup: THREE.Group | null = null;
    let journeyHaloGroup: THREE.Group | null = null;
    let arrivalGroup: THREE.Group | null = null;
    let routeGroups: GlobeRouteGroup[] = [];
    let globeLabels: Array<[THREE.Sprite, THREE.Object3D]> = [];
    let baseEarthScale = 1;
    let narrowMode = false;
    let lon = 86;
    let lat = 18;

    const qx = new THREE.Quaternion();
    const qy = new THREE.Quaternion();
    const axisX = new THREE.Vector3(1, 0, 0);
    const axisY = new THREE.Vector3(0, 1, 0);
    const tmpVec = new THREE.Vector3();
    const worldPos = new THREE.Vector3();

    if (renderer) {
      scene = new THREE.Scene();
      camera = new THREE.PerspectiveCamera(60, 1, 0.1, 340);
      scene.fog = new THREE.FogExp2(obsidianColor.getHex(), 0.011);
      renderer.setClearColor(obsidianColor.getHex(), 0);
      renderer.outputColorSpace = THREE.SRGBColorSpace;

      // Ambient stars & tunnel rings
      const starsPos: number[] = [];
      const starsCol: number[] = [];
      let seed = 91723;
      const rnd = () => {
        seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
        return seed / 4294967296;
      };
      for (let i = 0; i < 1500; i++) {
        const a = rnd() * TAU;
        const rad = 3 + Math.pow(rnd(), 0.8) * 36;
        starsPos.push(
          Math.cos(a) * rad,
          Math.sin(a) * rad * 0.8,
          10 - rnd() * 245,
        );
        const c = (rnd() > 0.85 ? champagneColor : blueDust).clone();
        c.multiplyScalar(0.45 + rnd() * 0.55);
        starsCol.push(c.r, c.g, c.b);
      }
      const starGeo = track(new THREE.BufferGeometry());
      starGeo.setAttribute(
        "position",
        new THREE.Float32BufferAttribute(starsPos, 3),
      );
      starGeo.setAttribute(
        "color",
        new THREE.Float32BufferAttribute(starsCol, 3),
      );
      const starMat = track(
        new THREE.PointsMaterial({
          size: 0.065,
          vertexColors: true,
          transparent: true,
          opacity: 0.72,
          depthWrite: false,
          sizeAttenuation: true,
        }),
      );
      scene.add(new THREE.Points(starGeo, starMat));

      for (let i = 0; i < 25; i++) {
        const r = makeTrackedRing(
          7.1 + (i % 3) * 0.65,
          i % 3 === 0 ? champagneColor : blueDust,
          0.15,
          track,
        );
        r.position.set(Math.sin(i * 0.45) * 0.75, 0, -18 - i * 9.5);
        r.rotation.z = i * 0.018;
        r.scale.y = 0.78;
        scene.add(r);
      }

      scene.add(new THREE.AmbientLight(blueDust.getHex(), 0.7));
      const keyLight = new THREE.DirectionalLight(ivoryColor.getHex(), 1.85);
      keyLight.position.set(-6, 5, 8);
      scene.add(keyLight);
      const rimLight = new THREE.DirectionalLight(0x6da4dc, 0.95);
      rimLight.position.set(6, -3, -6);
      scene.add(rimLight);

      stations = Array.from({ length: 5 }, (_, i) => {
        const g = new THREE.Group();
        g.position.z = -STEP_Z * i - VIEW_Z;
        scene?.add(g);
        return g;
      });

      // Station 1: Care orbital halo
      careHaloGroup = stations[1];
      for (let i = 0; i < 3; i++) {
        const r = makeTrackedRing(
          4.4 + i * 0.35,
          champagneColor,
          0.11 - i * 0.018,
          track,
        );
        r.position.z = -0.3 - i * 0.12;
        careHaloGroup.add(r);
      }

      // Station 2: 3D NASA Earth Globe
      earthGroup = stations[2];
      const builtGlobe = buildEarthGlobe({
        earthGroup,
        radius: GLOBE_RADIUS,
        routes,
        renderer,
        track,
        colors: {
          champagne: champagneColor,
          ivory: ivoryColor,
          midnight: midnightColor,
          blueDust,
          champagneHex,
          ivoryHex,
          obsidianHex,
        },
      });
      spinGroup = builtGlobe.spinGroup;
      routeGroups = builtGlobe.routeGroups;
      globeLabels = builtGlobe.globeLabels;

      // Station 3: Journey orbital halo
      journeyHaloGroup = stations[3];
      for (let i = 0; i < 3; i++) {
        const r = makeTrackedRing(
          4.1 + i * 0.42,
          i === 0 ? champagneColor : blueDust,
          0.13 - i * 0.025,
          track,
        );
        r.position.z = -0.35 - i * 0.14;
        journeyHaloGroup.add(r);
      }

      // Station 4: Arrival rings
      arrivalGroup = stations[4];
      for (let i = 0; i < 5; i++) {
        const r = makeTrackedRing(
          5.1 + i * 0.38,
          champagneColor,
          0.32 - i * 0.045,
          track,
        );
        r.position.z = -i * 1.1;
        arrivalGroup.add(r);
      }
    }

    const ctx2d = fallbackCanvas ? fallbackCanvas.getContext("2d") : null;
    const renderBackdrop2D = ctx2d
      ? createStarfield2DRenderer(ctx2d, obsidianHex, champagneHex)
      : null;

    // --- Scroll, layout & camera state ---
    let W = 0;
    let H = 0;
    let focalLength = 1;
    let centers: number[] = [];
    let target = 0;
    let current = 0;
    let lastTime = 0;
    let mouseX = 0;
    let mouseY = 0;
    let px = 0;
    let py = 0;
    let currentChapter = -1;
    let rafId = 0;

    function updateScrollTarget() {
      if (centers.length < 5) return;
      const y = window.scrollY + window.innerHeight / 2;
      let next = 0;
      for (let i = 0; i < 4; i++) {
        if (y >= centers[i + 1]) {
          next = i + 1;
        } else if (y > centers[i]) {
          next = i + (y - centers[i]) / Math.max(1, centers[i + 1] - centers[i]);
          break;
        } else {
          break;
        }
      }
      target = Math.max(0, Math.min(4, next));
    }

    function measure() {
      W = window.innerWidth;
      H = window.innerHeight;
      narrowMode = W < 751;
      const dpr = Math.min(window.devicePixelRatio || 1, 1.5);
      focalLength = H / (2 * Math.tan(Math.PI / 6));

      if (renderer && camera) {
        renderer.setPixelRatio(dpr);
        renderer.setSize(W, H, false);
        camera.aspect = W / Math.max(1, H);
        camera.updateProjectionMatrix();

        const halfH = VIEW_Z * Math.tan(Math.PI / 6);
        const halfW = halfH * camera.aspect;
        const sides = [0, -1, 1, -1, 0];
        stations.forEach((g, i) => {
          g.position.x = narrowMode
            ? 0
            : sides[i] * halfW * (i === 2 ? 0.43 : 0.49);
          g.position.y = narrowMode && i !== 4 ? halfH * 0.49 : 0;
        });

        baseEarthScale = narrowMode
          ? Math.min((halfW * 0.67) / GLOBE_RADIUS, (halfH * 0.38) / GLOBE_RADIUS)
          : Math.min((halfW * 0.31) / GLOBE_RADIUS, (halfH * 0.58) / GLOBE_RADIUS);
        earthGroup?.scale.setScalar(baseEarthScale);
        careHaloGroup?.scale.setScalar(
          narrowMode
            ? Math.min(0.65, (halfW * 0.7) / 4.4)
            : Math.min(1.15, (halfW * 0.41) / 4.4),
        );
        journeyHaloGroup?.scale.setScalar(narrowMode ? 0.62 : 1);
        arrivalGroup?.scale.setScalar(narrowMode ? 0.65 : 1);
      }

      if (ctx2d && fallbackCanvas) {
        fallbackCanvas.width = Math.round(W * dpr);
        fallbackCanvas.height = Math.round(H * dpr);
        ctx2d.setTransform(dpr, 0, 0, dpr, 0, 0);
      }

      centers = sectionIds.map((id) => {
        const el = document.getElementById(id);
        return el ? el.offsetTop + el.offsetHeight / 2 : 0;
      });
      updateScrollTarget();
    }

    goToChapterRef.current = (index: number) => {
      const targetCenter = centers[index] ?? 0;
      window.scrollTo({
        top: Math.max(0, targetCenter - window.innerHeight / 2),
        behavior: "smooth",
      });
    };

    const handlePointerMove = (e: PointerEvent) => {
      if (e.pointerType === "touch") return;
      mouseX = e.clientX / Math.max(1, W) - 0.5;
      mouseY = e.clientY / Math.max(1, H) - 0.5;
    };
    const handlePointerLeave = () => {
      mouseX = 0;
      mouseY = 0;
    };

    window.addEventListener("resize", measure);
    window.addEventListener("scroll", updateScrollTarget, { passive: true });
    window.addEventListener("pointermove", handlePointerMove, { passive: true });
    document.addEventListener("pointerleave", handlePointerLeave);

    measure();
    current = target;

    function positionProjectedOverlay(
      el: HTMLDivElement | null,
      stationIndex: number,
      sideOffset: number,
      baseWidth: number,
      baseHeight: number,
      farFadeStart: number,
      farFadeSpan: number,
      allowInteractive: boolean,
    ) {
      if (!el) return;
      const depth = VIEW_Z + (stationIndex - current) * STEP_Z;
      const ratio = Math.min(1, VIEW_Z / Math.max(1, depth));
      const x =
        (narrowMode ? 0 : sideOffset * W * 0.5) * ratio +
        W * 0.5 -
        (px * focalLength) / Math.max(depth, 1);
      const y =
        H * (narrowMode ? 0.245 : 0.5) -
        (py * focalLength) / Math.max(depth, 1);
      const opacity =
        smooth((depth - 3) / 9) * (1 - smooth((depth - farFadeStart) / farFadeSpan));
      const visible =
        depth > 3 && depth < farFadeStart + farFadeSpan && opacity > 0.015;
      const interactive =
        allowInteractive && visible && Math.abs(stationIndex - current) < 0.24;

      el.style.width = `${baseWidth}px`;
      el.style.height = `${baseHeight}px`;
      el.style.transform = `translate3d(${x - baseWidth / 2}px, ${y - baseHeight / 2}px, 0) scale(${ratio})`;
      el.style.opacity = String(opacity);
      el.classList.toggle("in-view", visible);
      el.classList.toggle("interactive", interactive);
      if ("inert" in el) {
        el.inert = !interactive;
      }
    }

    function positionStageOverlays() {
      const careWidth = narrowMode
        ? Math.min(W * 0.86, H * 0.44)
        : Math.min(W * 0.38, H * 0.68, 620);
      positionProjectedOverlay(
        careObjectRef.current,
        1,
        -0.49,
        careWidth,
        Math.round(careWidth * 0.625),
        20,
        28,
        false,
      );

      const globeSize = narrowMode
        ? Math.min(W * 0.86, H * 0.45)
        : Math.min(W * 0.45, H * 0.81);
      positionProjectedOverlay(
        globeObjectRef.current,
        2,
        0.43,
        globeSize,
        globeSize,
        25,
        58,
        true,
      );

      const journeyHeight = narrowMode
        ? Math.min(H * 0.34, W * 0.62)
        : Math.min(H * 0.68, W * 0.34, 540);
      positionProjectedOverlay(
        journeyObjectRef.current,
        3,
        -0.49,
        Math.round(journeyHeight * 0.66),
        journeyHeight,
        20,
        28,
        false,
      );
    }

    function frame(now: number) {
      rafId = window.requestAnimationFrame(frame);
      if (document.hidden) {
        lastTime = 0;
        return;
      }

      const dt = lastTime ? Math.min(0.05, (now - lastTime) / 1000) : 0.016;
      lastTime = now;

      const ease = 1 - Math.exp(-8.5 * dt);
      current += (target - current) * ease;
      if (Math.abs(target - current) < 0.0001) current = target;

      px += (mouseX * 1.15 - px) * ease;
      py += (mouseY * 0.65 - py) * ease;

      if (renderer && scene && camera && spinGroup && earthGroup && careHaloGroup) {
        const goalLo = 86 + dragOffsetRef.current;
        const goalLa = clamp(18 * 0.85 + pitchOffsetRef.current, -70, 70);
        const calm = 1 - Math.exp(-7 * dt);
        lon += (((goalLo - lon + 540) % 360) - 180) * calm;
        lat += (goalLa - lat) * calm;

        camera.position.set(
          Math.sin(current * Math.PI) * 0.48 + px * 0.6,
          Math.sin(current * Math.PI * 0.5) * 0.13 + py * 0.4,
          -STEP_Z * current,
        );
        camera.lookAt(
          camera.position.x * 0.8,
          camera.position.y * 0.8,
          camera.position.z - 20,
        );

        stations.forEach((g, i) => {
          const d = VIEW_Z + (i - current) * STEP_Z;
          g.visible = d > 7 && d < 120;
        });

        const depth = VIEW_Z + (2 - current) * STEP_Z;
        earthGroup.scale.setScalar(
          baseEarthScale * Math.min(1, Math.max(0.3, depth / VIEW_Z)),
        );
        earthGroup.lookAt(camera.position);
        qx.setFromAxisAngle(axisX, lat * RAD);
        qy.setFromAxisAngle(axisY, -lon * RAD);
        spinGroup.quaternion.copy(qx).multiply(qy);

        const timeAnim = pausedRef.current ? 0 : now;
        careHaloGroup.rotation.y =
          0.12 * Math.sin(timeAnim * 0.00055) + px * 0.12;
        careHaloGroup.rotation.x = py * 0.06;
        if (journeyHaloGroup) {
          journeyHaloGroup.rotation.y =
            -0.1 * Math.sin(timeAnim * 0.00045) + px * 0.1;
          journeyHaloGroup.rotation.x = py * 0.05;
        }

        routeGroups.forEach((o, i) => {
          o.group.visible = true;
          const u = pausedRef.current ? 0.55 : (now / 3900 + i * 0.25) % 1;
          o.moving.position.copy(o.at(u));
        });

        scene.updateMatrixWorld(true);
        const camDir = camera.position
          .clone()
          .sub(earthGroup.position)
          .normalize();
        const cullSprite = ([sprite, anchor]: [THREE.Sprite, THREE.Object3D]) => {
          anchor.getWorldPosition(worldPos);
          tmpVec.copy(worldPos).sub(earthGroup!.position).normalize();
          sprite.visible = tmpVec.dot(camDir) > 0.12;
        };
        routeGroups.forEach((rg) => rg.city.forEach(cullSprite));
        globeLabels.forEach(cullSprite);

        renderer.render(scene, camera);
      } else if (renderBackdrop2D) {
        renderBackdrop2D(
          W,
          H,
          current * STEP_Z,
          Math.sin(current * 1.5) * 0.75 + px,
          Math.cos(current * 1.3) * 0.35 + py,
          focalLength,
          narrowMode,
        );
      }

      positionStageOverlays();

      if (filmLayerRef.current) {
        const filmAlpha = 1 - smooth((current - 0.04) / 0.68);
        filmLayerRef.current.style.opacity = String(filmAlpha);
        filmLayerRef.current.style.visibility =
          filmAlpha < 0.01 ? "hidden" : "visible";
      }

      copyElementsRef.current.forEach((el, i) => {
        if (!el) return;
        const d = Math.abs(current - i);
        const a = 1 - smooth((d - 0.22) / 0.53);
        el.style.opacity = String(Math.max(0.08, a));
        el.style.transform = `translate3d(0, ${(i - current) * 22}px, 0)`;
      });

      const idx = Math.round(current);
      if (idx !== currentChapter) {
        currentChapter = idx;
        onChapterChange(idx);
      }
      scrollProgressRef.current = sat((current - 1.66) / 0.68);
    }

    rafId = window.requestAnimationFrame(frame);

    return () => {
      window.cancelAnimationFrame(rafId);
      window.removeEventListener("resize", measure);
      window.removeEventListener("scroll", updateScrollTarget);
      window.removeEventListener("pointermove", handlePointerMove);
      document.removeEventListener("pointerleave", handlePointerLeave);
      if (renderer) {
        canvas.removeEventListener("webglcontextlost", handleContextLost);
        renderer.dispose();
      }
      disposables.forEach((item) => item.dispose());
      goToChapterRef.current = null;
    };
  }, [
    routes,
    sectionIds,
    copyElementsRef,
    scrollProgressRef,
    dragOffsetRef,
    pitchOffsetRef,
    onChapterChange,
    onWebglStateChange,
    goToChapterRef,
  ]);

  return (
    <div id="flightWorld" className="uma-flight-world">
      <canvas
        ref={canvasRef}
        id="flightCanvas"
        className="uma-flight-canvas"
        aria-hidden="true"
      />
      <canvas
        ref={fallbackCanvasRef}
        className="uma-flight-canvas"
        aria-hidden="true"
      />
      <div ref={filmLayerRef} className="uma-film-layer" aria-hidden="true">
        {heroMediaNode}
      </div>
      <div ref={careObjectRef} className="uma-flight-object" aria-hidden="true">
        {careMediaNode}
      </div>
      <div ref={globeObjectRef} className="uma-flight-object">
        {globeOverlayNode}
      </div>
      <div ref={journeyObjectRef} className="uma-flight-object" aria-hidden="true">
        {journeyMediaNode}
      </div>
    </div>
  );
}
