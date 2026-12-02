"use client";

const TAU = Math.PI * 2;

function clamp01(v: number): number {
  return Math.max(0, Math.min(1, v));
}

function smoothstep(v: number): number {
  const s = clamp01(v);
  return s * s * (3 - 2 * s);
}

/**
 * Creates a deterministic 2D Canvas starfield & orbital tunnel renderer
 * used when WebGL is blocked or unavailable.
 */
export function createStarfield2DRenderer(
  ctx: CanvasRenderingContext2D,
  obsidianHex: string,
  champagneHex: string,
) {
  let seed = 91723;
  const rnd = () => {
    seed = (Math.imul(seed, 1664525) + 1013904223) >>> 0;
    return seed / 4294967296;
  };

  const dust = Array.from({ length: 1050 }, () => {
    const a = rnd() * TAU;
    const rad = 2.5 + Math.pow(rnd(), 0.8) * 34;
    return [
      Math.cos(a) * rad,
      Math.sin(a) * rad * 0.77,
      8 + rnd() * 235,
      rnd(),
      rnd(),
    ];
  });

  const rings = Array.from({ length: 24 }, (_, i) => ({
    z: 18 + i * 9.5,
    r: 7.1 + (i % 3) * 0.65,
  }));

  return function renderFrame(
    W: number,
    H: number,
    cam: number,
    shiftX: number,
    shiftY: number,
    focalLength: number,
    narrowMode: boolean,
  ) {
    const proj = (x: number, y: number, z: number) => {
      const d = z - cam;
      if (d < 0.75) return null;
      return [
        W / 2 + ((x - shiftX) * focalLength) / d,
        H / 2 + ((y - shiftY) * focalLength) / d,
        d,
      ];
    };

    const bg = ctx.createRadialGradient(
      W * 0.54,
      H * 0.49,
      0,
      W * 0.54,
      H * 0.49,
      Math.max(W, H) * 0.72,
    );
    bg.addColorStop(0, "#182b41");
    bg.addColorStop(0.44, "#0e1a2b");
    bg.addColorStop(1, obsidianHex);
    ctx.fillStyle = bg;
    ctx.fillRect(0, 0, W, H);

    const maxDust = narrowMode ? 530 : dust.length;
    for (let k = 0; k < maxDust; k++) {
      const p = dust[k];
      const q = proj(p[0], p[1], p[2]);
      if (!q || q[0] < -10 || q[0] > W + 10 || q[1] < -10 || q[1] > H + 10) {
        continue;
      }
      const a =
        clamp01((q[2] - 1) / 5) *
        clamp01((135 - q[2]) / 75) *
        (0.23 + p[3] * 0.58);
      const sz = Math.min(
        3.5,
        Math.max(0.55, ((0.045 + p[4] * 0.05) * focalLength) / q[2]),
      );
      ctx.fillStyle =
        p[3] > 0.84
          ? `rgba(201,183,156,${a})`
          : `rgba(141,171,200,${a * 0.7})`;
      ctx.fillRect(q[0], q[1], sz, sz);
    }

    for (let i = rings.length - 1; i >= 0; i--) {
      const r = rings[i];
      const d = r.z - cam;
      if (d <= 1.5 || d >= 100) continue;
      const q = proj(Math.sin(i * 0.45) * 0.75, 0, r.z);
      if (!q || q[2] < 1.4) continue;
      const rr = (r.r * focalLength) / q[2];
      if (rr > Math.max(W, H) * 2) continue;

      ctx.save();
      ctx.translate(q[0], q[1]);
      ctx.rotate(i * 0.018);
      ctx.strokeStyle = i % 3 === 0 ? champagneHex : "#6785a5";
      ctx.globalAlpha =
        Math.min(0.24, (100 - d) / 300) * smoothstep((q[2] - 1.4) / 5);
      ctx.lineWidth = 1;
      ctx.beginPath();
      ctx.ellipse(0, 0, rr, rr * 0.76, 0, 0, TAU);
      ctx.stroke();
      ctx.restore();
    }
  };
}
