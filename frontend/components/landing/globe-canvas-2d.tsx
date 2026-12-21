"use client";

import { useEffect, useRef, type KeyboardEvent, type PointerEvent } from "react";
import {
  LAND_COORDINATES,
  VIETNAM_ARCHIPELAGOS,
  VIETNAM_BORDERS,
} from "@/const";
import type { GlobeCanvas2DProps } from "@/interfaces/globe-canvas-2d";
import { readUmaThreePalette } from "@/lib/three/token-adapter";

const RAD = Math.PI / 180;

function clamp(v: number, min: number, max: number) {
  return Math.min(max, Math.max(min, v));
}

function toVec(lon: number, lat: number): [number, number, number] {
  return [
    Math.cos(lat * RAD) * Math.cos(lon * RAD),
    Math.sin(lat * RAD),
    Math.cos(lat * RAD) * Math.sin(lon * RAD),
  ];
}

function arcPoint(
  a: { lon: number; lat: number },
  b: { lon: number; lat: number },
  t: number,
): [number, number, number] {
  const x = toVec(a.lon, a.lat);
  const y = toVec(b.lon, b.lat);
  const dot = clamp(x[0] * y[0] + x[1] * y[1] + x[2] * y[2], -1, 1);
  const angle = Math.acos(dot);
  const sin = Math.sin(angle) || 1;
  return [
    (Math.sin((1 - t) * angle) * x[0] + Math.sin(t * angle) * y[0]) / sin,
    (Math.sin((1 - t) * angle) * x[1] + Math.sin(t * angle) * y[1]) / sin,
    (Math.sin((1 - t) * angle) * x[2] + Math.sin(t * angle) * y[2]) / sin,
  ];
}

function projectPoint(
  v: [number, number, number],
  lon: number,
  lat: number,
  cx: number,
  cy: number,
  R: number,
): [number, number, number] {
  const l = lon * RAD;
  const p = lat * RAD;
  const x = -Math.sin(l) * v[0] + Math.cos(l) * v[2];
  const z = Math.cos(l) * v[0] + Math.sin(l) * v[2];
  const y = Math.cos(p) * v[1] - Math.sin(p) * z;
  const depth = Math.sin(p) * v[1] + Math.cos(p) * z;
  return [cx + R * x, cy - R * y, depth];
}

const LAND_VECTORS = LAND_COORDINATES.map(([lon, lat]) => toVec(lon, lat));
const VIETNAM_VECTORS = VIETNAM_BORDERS.map((ring) =>
  ring.map(([lon, lat]) => toVec(lon, lat)),
);

export function GlobeCanvas2D({
  routes,
  paused,
  reducedMotion,
  hiddenByThree = false,
  dragOffsetRef,
  pitchOffsetRef,
  manualControlRef,
  scrollProgressRef,
}: GlobeCanvas2DProps) {
  const canvasRef = useRef<HTMLCanvasElement>(null);
  const draggingRef = useRef(false);
  const lastPointerRef = useRef<{ x: number; y: number }>({ x: 0, y: 0 });
  const pausedRef = useRef(paused);
  const reducedRef = useRef(reducedMotion);
  const hiddenByThreeRef = useRef(hiddenByThree);

  useEffect(() => {
    pausedRef.current = paused;
  }, [paused]);

  useEffect(() => {
    reducedRef.current = reducedMotion;
  }, [reducedMotion]);

  useEffect(() => {
    hiddenByThreeRef.current = hiddenByThree;
  }, [hiddenByThree]);

  useEffect(() => {
    const canvas = canvasRef.current;
    if (!canvas) return;
    const ctx = canvas.getContext("2d");
    if (!ctx) return;

    const palette = readUmaThreePalette();
    const champagneHex = `#${palette.champagne.getHexString()}`;
    const midnightHex = `#${palette.midnight.getHexString()}`;
    const obsidianHex = `#${palette.obsidian.getHexString()}`;
    const steelHex = `#${palette.steel.getHexString()}`;
    const ivoryHex = `#${palette.ivory.getHexString()}`;

    let centerLon = 86;
    let centerLat = 18;
    let visible = true;
    let rafId = 0;

    function resize() {
      if (!canvas || !ctx) return;
      const w = canvas.clientWidth;
      const h = canvas.clientHeight;
      if (!w || !h) return;
      const dpr = Math.min(window.devicePixelRatio || 1, 1.5);
      canvas.width = Math.round(w * dpr);
      canvas.height = Math.round(h * dpr);
      ctx.setTransform(dpr, 0, 0, dpr, 0, 0);
    }

    const resizeObserver = new ResizeObserver(resize);
    resizeObserver.observe(canvas);
    resize();

    const intersectionObserver = new IntersectionObserver(
      (entries) => {
        visible = entries[0]?.isIntersecting ?? true;
      },
      { rootMargin: "150px" },
    );
    intersectionObserver.observe(canvas);

    function draw(time: number) {
      rafId = window.requestAnimationFrame(draw);
      if (hiddenByThreeRef.current || !visible || document.hidden || !canvas || !ctx) {
        return;
      }

      const w = canvas.clientWidth;
      const h = canvas.clientHeight;
      if (!w || !h) return;

      const goalLon =
        86 +
        dragOffsetRef.current +
        (!manualControlRef.current && !reducedRef.current
          ? (scrollProgressRef.current - 0.5) * 28
          : 0);
      const goalLat = clamp(18 * 0.55 + pitchOffsetRef.current, -65, 65);
      const diff = ((goalLon - centerLon + 540) % 360) - 180;
      const factor = reducedRef.current ? 1 : 0.075;
      centerLon += diff * factor;
      centerLat += (goalLat - centerLat) * factor;

      const cx = w / 2;
      const cy = h / 2;
      const R = Math.min(w, h) * 0.34;

      ctx.clearRect(0, 0, w, h);

      const halo = ctx.createRadialGradient(cx, cy, R * 0.2, cx, cy, R * 1.55);
      halo.addColorStop(0, "rgba(85, 121, 156, 0.22)");
      halo.addColorStop(1, "rgba(41, 71, 106, 0)");
      ctx.fillStyle = halo;
      ctx.fillRect(0, 0, w, h);

      ctx.strokeStyle = "rgba(143, 168, 194, 0.12)";
      ctx.lineWidth = 1;
      for (const s of [1.09, 1.21, 1.32]) {
        ctx.beginPath();
        ctx.arc(cx, cy, R * s, 0, Math.PI * 2);
        ctx.stroke();
      }

      const sphereGrad = ctx.createRadialGradient(
        cx - R * 0.36,
        cy - R * 0.47,
        R * 0.02,
        cx,
        cy,
        R,
      );
      sphereGrad.addColorStop(0, steelHex);
      sphereGrad.addColorStop(0.5, midnightHex);
      sphereGrad.addColorStop(1, obsidianHex);
      ctx.fillStyle = sphereGrad;
      ctx.beginPath();
      ctx.arc(cx, cy, R, 0, Math.PI * 2);
      ctx.fill();
      ctx.strokeStyle = "rgba(135, 163, 194, 0.48)";
      ctx.stroke();

      function drawGraticuleLine(vs: [number, number, number][]) {
        if (!ctx) return;
        ctx.beginPath();
        let prev = false;
        for (const v of vs) {
          const p = projectPoint(v, centerLon, centerLat, cx, cy, R);
          if (p[2] > 0) {
            if (prev) ctx.lineTo(p[0], p[1]);
            else ctx.moveTo(p[0], p[1]);
            prev = true;
          } else {
            prev = false;
          }
        }
        ctx.stroke();
      }

      ctx.strokeStyle = "rgba(166, 191, 211, 0.16)";
      ctx.lineWidth = 0.65;
      for (let lo = -180; lo < 180; lo += 30) {
        drawGraticuleLine(
          Array.from({ length: 61 }, (_, j) => toVec(lo, -90 + j * 3)),
        );
      }
      for (let la = -60; la <= 60; la += 30) {
        drawGraticuleLine(
          Array.from({ length: 121 }, (_, j) => toVec(-180 + j * 3, la)),
        );
      }

      for (const v of LAND_VECTORS) {
        const p = projectPoint(v, centerLon, centerLat, cx, cy, R);
        if (p[2] < 0.01) continue;
        ctx.fillStyle = `rgba(166, 189, 207, ${0.13 + 0.65 * p[2]})`;
        ctx.beginPath();
        ctx.arc(
          p[0],
          p[1],
          (Math.max(0.65, 1.32 * Math.sqrt(p[2])) * R) / 200,
          0,
          Math.PI * 2,
        );
        ctx.fill();
      }

      // Highlight Vietnam territory & glowing champagne border
      for (const ring of VIETNAM_VECTORS) {
        const projected = ring.map((v) =>
          projectPoint(v, centerLon, centerLat, cx, cy, R),
        );
        if (!projected.some((p) => p[2] > 0.02)) continue;
        ctx.beginPath();
        let started = false;
        for (const p of projected) {
          if (p[2] <= 0) {
            started = false;
            continue;
          }
          if (!started) {
            ctx.moveTo(p[0], p[1]);
            started = true;
          } else {
            ctx.lineTo(p[0], p[1]);
          }
        }
        ctx.fillStyle = "rgba(201, 183, 156, 0.25)";
        ctx.fill();
        ctx.strokeStyle = "#f2e0be";
        ctx.lineWidth = 1.6;
        ctx.shadowColor = champagneHex;
        ctx.shadowBlur = 8;
        ctx.stroke();
        ctx.shadowBlur = 0;
      }

      // Highlight Hoang Sa & Truong Sa archipelagos in 2D fallback mode
      for (const arch of VIETNAM_ARCHIPELAGOS) {
        for (const [ilo, ila] of arch.islands) {
          const p = projectPoint(
            toVec(ilo, ila),
            centerLon,
            centerLat,
            cx,
            cy,
            R,
          );
          if (p[2] < 0.02) continue;
          ctx.beginPath();
          ctx.fillStyle = "rgba(224, 198, 152, 0.28)";
          ctx.arc(p[0], p[1], 5, 0, Math.PI * 2);
          ctx.fill();
          ctx.beginPath();
          ctx.fillStyle = "#f2e0be";
          ctx.arc(p[0], p[1], 1.8, 0, Math.PI * 2);
          ctx.fill();
        }
        const lp = projectPoint(
          toVec(arch.labelPos[0], arch.labelPos[1]),
          centerLon,
          centerLat,
          cx,
          cy,
          R,
        );
        if (lp[2] > 0.08) {
          ctx.font = "600 8.5px sans-serif";
          ctx.textAlign = "left";
          ctx.fillStyle = champagneHex;
          ctx.fillText(arch.label, lp[0] + 6, lp[1] + 2);
        }
      }

      const count = 80;
      const drawnCities = new Set<string>();

      routes.forEach((route, i) => {
        if (!ctx) return;
        ctx.strokeStyle = champagneHex;
        ctx.lineWidth = 1.65;
        ctx.shadowColor = champagneHex;
        ctx.shadowBlur = 9;
        ctx.beginPath();
        let prevArc = false;
        for (let j = 0; j <= count; j++) {
          const u = j / count;
          const v = arcPoint(route.from, route.to, u);
          const p = projectPoint(
            v,
            centerLon,
            centerLat,
            cx,
            cy,
            R * (1 + 0.17 * Math.sin(Math.PI * u)),
          );
          if (p[2] > 0) {
            if (prevArc) ctx.lineTo(p[0], p[1]);
            else ctx.moveTo(p[0], p[1]);
            prevArc = true;
          } else {
            prevArc = false;
          }
        }
        ctx.stroke();
        ctx.shadowBlur = 0;

        const u =
          reducedRef.current || pausedRef.current
            ? 0.55
            : (time / 3800 + i * 0.25) % 1;
        const movingVec = arcPoint(route.from, route.to, u);
        const moving = projectPoint(
          movingVec,
          centerLon,
          centerLat,
          cx,
          cy,
          R * (1 + 0.17 * Math.sin(Math.PI * u)),
        );
        if (moving[2] > 0) {
          ctx.fillStyle = ivoryHex;
          ctx.beginPath();
          ctx.arc(moving[0], moving[1], 3.3, 0, Math.PI * 2);
          ctx.fill();
        }

        for (const pt of [route.from, route.to]) {
          if (drawnCities.has(pt.label)) continue;
          drawnCities.add(pt.label);
          const p = projectPoint(
            toVec(pt.lon, pt.lat),
            centerLon,
            centerLat,
            cx,
            cy,
            R,
          );
          if (p[2] < 0) continue;
          ctx.beginPath();
          ctx.fillStyle = "rgba(201, 183, 156, 0.22)";
          ctx.arc(p[0], p[1], 9, 0, Math.PI * 2);
          ctx.fill();

          ctx.beginPath();
          ctx.fillStyle = ivoryHex;
          ctx.arc(p[0], p[1], 3, 0, Math.PI * 2);
          ctx.fill();

          ctx.font = "600 10px sans-serif";
          ctx.textAlign = p[0] > cx ? "left" : "right";
          ctx.fillStyle = ivoryHex;
          const dx = p[0] > cx ? 12 : -12;
          const dy = pt.label === "TP.HCM" ? 16 : -10;
          ctx.fillText(pt.label, p[0] + dx, p[1] + dy);
        }
      });

      ctx.strokeStyle = "rgba(201, 183, 156, 0.26)";
      ctx.beginPath();
      ctx.ellipse(cx, cy, R * 1.27, R * 0.35, -0.32, 0, Math.PI * 2);
      ctx.stroke();
    }

    rafId = window.requestAnimationFrame(draw);

    return () => {
      window.cancelAnimationFrame(rafId);
      resizeObserver.disconnect();
      intersectionObserver.disconnect();
    };
  }, [
    routes,
    dragOffsetRef,
    pitchOffsetRef,
    manualControlRef,
    scrollProgressRef,
  ]);

  function handlePointerDown(event: PointerEvent<HTMLCanvasElement>) {
    draggingRef.current = true;
    manualControlRef.current = true;
    lastPointerRef.current = { x: event.clientX, y: event.clientY };
    event.currentTarget.setPointerCapture(event.pointerId);
  }

  function handlePointerMove(event: PointerEvent<HTMLCanvasElement>) {
    if (!draggingRef.current) return;
    dragOffsetRef.current -= (event.clientX - lastPointerRef.current.x) * 0.28;
    pitchOffsetRef.current += (event.clientY - lastPointerRef.current.y) * 0.15;
    lastPointerRef.current = { x: event.clientX, y: event.clientY };
  }

  function stopDragging() {
    draggingRef.current = false;
  }

  function handleKeyDown(event: KeyboardEvent<HTMLCanvasElement>) {
    if (
      !["ArrowLeft", "ArrowRight", "ArrowUp", "ArrowDown"].includes(event.key)
    ) {
      return;
    }
    event.preventDefault();
    manualControlRef.current = true;
    if (event.key === "ArrowLeft") dragOffsetRef.current -= 8;
    if (event.key === "ArrowRight") dragOffsetRef.current += 8;
    if (event.key === "ArrowUp") pitchOffsetRef.current += 5;
    if (event.key === "ArrowDown") pitchOffsetRef.current -= 5;
  }

  return (
    <canvas
      ref={canvasRef}
      tabIndex={0}
      onPointerDown={handlePointerDown}
      onPointerMove={handlePointerMove}
      onPointerUp={stopDragging}
      onPointerCancel={stopDragging}
      onLostPointerCapture={stopDragging}
      onKeyDown={handleKeyDown}
      className="uma-globe-canvas"
      aria-label="Quả địa cầu tương tác 3D hiển thị các tuyến vận chuyển minh họa. Kéo chuột hoặc dùng phím mũi tên để xoay."
    >
      Bản đồ cầu minh họa tuyến TP. Hồ Chí Minh đến Dubai, Hà Nội đến Paris, Tokyo đến Sydney.
    </canvas>
  );
}
