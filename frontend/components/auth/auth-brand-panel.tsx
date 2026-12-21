import type { CSSProperties } from "react";
import Link from "next/link";
import { ArrowLeft } from "lucide-react";
import { UmaBrandMark } from "@/components/landing/uma-brand-mark";

// Sparse night-sky stars placed outside the left-center typography zone (x: 40..430, y: 310..560)
const STAR_POINTS = [
  { cx: 196, cy: 132, r: 1.1, min: 0.18, max: 0.56, dur: "5.4s", delay: "-1.2s", tone: "ivory" },
  { cx: 284, cy: 102, r: 1.45, min: 0.22, max: 0.72, dur: "4.6s", delay: "-3.1s", tone: "ivory" },
  { cx: 368, cy: 186, r: 1.0, min: 0.14, max: 0.48, dur: "6.2s", delay: "-0.7s", tone: "ivory" },
  { cx: 446, cy: 128, r: 1.35, min: 0.24, max: 0.74, dur: "4.8s", delay: "-2.4s", tone: "ivory" },
  { cx: 534, cy: 168, r: 1.05, min: 0.16, max: 0.52, dur: "5.8s", delay: "-4.0s", tone: "ivory" },
  { cx: 618, cy: 146, r: 1.25, min: 0.2, max: 0.64, dur: "5.0s", delay: "-1.9s", tone: "champagne" },
  { cx: 112, cy: 238, r: 1.0, min: 0.15, max: 0.45, dur: "6.4s", delay: "-2.8s", tone: "ivory" },
  { cx: 248, cy: 254, r: 1.25, min: 0.18, max: 0.62, dur: "4.4s", delay: "-0.4s", tone: "champagne" },
  { cx: 492, cy: 242, r: 1.4, min: 0.22, max: 0.72, dur: "5.2s", delay: "-3.6s", tone: "ivory" },
  { cx: 642, cy: 264, r: 1.05, min: 0.16, max: 0.5, dur: "6.0s", delay: "-1.1s", tone: "ivory" },
  { cx: 508, cy: 382, r: 1.15, min: 0.18, max: 0.58, dur: "4.9s", delay: "-2.2s", tone: "ivory" },
  { cx: 594, cy: 422, r: 1.35, min: 0.22, max: 0.7, dur: "5.5s", delay: "-4.3s", tone: "ivory" },
  { cx: 668, cy: 468, r: 1.05, min: 0.16, max: 0.52, dur: "6.1s", delay: "-0.9s", tone: "ivory" },
  { cx: 472, cy: 494, r: 1.2, min: 0.2, max: 0.64, dur: "4.7s", delay: "-2.9s", tone: "champagne" },
  { cx: 558, cy: 558, r: 1.4, min: 0.24, max: 0.74, dur: "5.3s", delay: "-1.5s", tone: "ivory" },
  { cx: 636, cy: 612, r: 1.1, min: 0.16, max: 0.54, dur: "5.9s", delay: "-3.8s", tone: "ivory" },
  { cx: 214, cy: 676, r: 1.25, min: 0.18, max: 0.6, dur: "5.1s", delay: "-2.1s", tone: "ivory" },
  { cx: 342, cy: 642, r: 1.05, min: 0.15, max: 0.48, dur: "6.5s", delay: "-0.6s", tone: "ivory" },
  { cx: 438, cy: 718, r: 1.35, min: 0.2, max: 0.68, dur: "4.5s", delay: "-3.4s", tone: "champagne" },
  { cx: 576, cy: 748, r: 1.15, min: 0.16, max: 0.55, dur: "5.7s", delay: "-1.7s", tone: "ivory" },
  { cx: 146, cy: 788, r: 1.0, min: 0.14, max: 0.46, dur: "6.3s", delay: "-4.1s", tone: "ivory" },
  { cx: 304, cy: 796, r: 1.2, min: 0.18, max: 0.58, dur: "5.0s", delay: "-2.5s", tone: "ivory" },
] as const;

// Slender 4-point Champagne accent stars along orbital sky arcs
const FOUR_POINT_STARS = [
  { x: 408, y: 158, s: 5.5, min: 0.28, max: 0.82, dur: "5.6s", delay: "-1.4s" },
  { x: 612, y: 204, s: 4.5, min: 0.24, max: 0.76, dur: "6.2s", delay: "-3.5s" },
  { x: 546, y: 454, s: 5.0, min: 0.26, max: 0.8, dur: "4.9s", delay: "-0.8s" },
  { x: 494, y: 656, s: 4.2, min: 0.22, max: 0.72, dur: "5.8s", delay: "-2.7s" },
] as const;

function fourPointStarPath(x: number, y: number, s: number): string {
  return `M ${x} ${y - s} Q ${x} ${y} ${x + s} ${y} Q ${x} ${y} ${x} ${y + s} Q ${x} ${y} ${x - s} ${y} Q ${x} ${y} ${x} ${y - s} Z`;
}

function starMotionVars(
  min: number,
  max: number,
  dur: string,
  delay: string,
): CSSProperties {
  return {
    "--star-min": String(min),
    "--star-max": String(max),
    "--star-dur": dur,
    "--star-delay": delay,
  } as CSSProperties;
}

export function AuthBrandPanel() {
  return (
    <aside
      data-theme="cinematic"
      className="relative hidden lg:flex flex-col justify-between overflow-hidden bg-background p-10 xl:p-12 text-foreground border-r border-border"
    >
      {/* Night sky orbital arcs + twinkling champagne & ivory stars */}
      <svg
        aria-hidden="true"
        viewBox="0 0 720 900"
        fill="none"
        className="pointer-events-none absolute inset-0 h-full w-full"
        preserveAspectRatio="xMidYMid slice"
      >
        <circle
          cx="560"
          cy="260"
          r="280"
          className="stroke-accent/20"
          strokeWidth="1"
          strokeDasharray="4 8"
        />
        <circle
          cx="560"
          cy="260"
          r="410"
          className="stroke-accent/10"
          strokeWidth="1"
        />
        <path
          d="M 60 640 Q 320 220 650 320"
          className="stroke-accent/30"
          strokeWidth="1.25"
        />
        <circle cx="60" cy="640" r="3" className="fill-accent/60" />
        <circle cx="650" cy="320" r="3.5" className="fill-accent/80" />

        {STAR_POINTS.map((star, idx) => (
          <circle
            key={idx}
            cx={star.cx}
            cy={star.cy}
            r={star.r}
            className={
              star.tone === "champagne"
                ? "uma-auth-star fill-accent"
                : "uma-auth-star fill-foreground"
            }
            style={starMotionVars(star.min, star.max, star.dur, star.delay)}
          />
        ))}

        {FOUR_POINT_STARS.map((star, idx) => (
          <path
            key={idx}
            d={fourPointStarPath(star.x, star.y, star.s)}
            className="uma-auth-star fill-accent"
            style={starMotionVars(star.min, star.max, star.dur, star.delay)}
          />
        ))}
      </svg>

      {/* Top row: brand mark + return home */}
      <div className="relative z-10 flex items-center justify-between gap-4">
        <Link
          href="/"
          className="inline-flex items-center gap-3 text-foreground transition-opacity hover:opacity-90"
        >
          <UmaBrandMark className="h-7 w-7 fill-none stroke-accent stroke-[1.35]" />
          <span className="font-display text-2xl font-semibold tracking-tight">
            Uma<span className="text-accent">Star.</span>
          </span>
        </Link>

        <Link
          href="/"
          className="inline-flex items-center gap-1.5 rounded-lg border border-border/80 bg-card/60 px-3.5 py-2 text-xs font-medium text-muted-foreground transition-colors hover:border-accent/60 hover:text-accent"
        >
          <ArrowLeft className="h-3.5 w-3.5" aria-hidden="true" />
          <span>Trang chủ</span>
        </Link>
      </div>

      {/* Vertically centered editorial statement aligned with the form panel */}
      <div className="relative z-10 my-auto max-w-lg space-y-5 py-12">
        <div className="flex items-center gap-3">
          <span className="h-px w-8 bg-accent/80" aria-hidden="true" />
          <span className="text-xs font-medium text-accent">
            Vận chuyển ngựa đua xuyên quốc gia
          </span>
        </div>

        <h1 className="font-display text-4xl xl:text-[50px] font-normal leading-[1.06] tracking-tight text-foreground">
          Beyond borders.
          <br />
          <em className="italic text-accent">With care.</em>
        </h1>

        <p className="max-w-md text-sm leading-relaxed text-muted-foreground">
          Điều hành thống nhất từ hồ sơ kiểm dịch, điều phối phương tiện chuyên
          dụng đến nhật ký sức khỏe ngựa trên từng chặng đường.
        </p>
      </div>

      {/* Quiet bottom spacer to keep headline centered harmoniously */}
      <div className="relative z-10 h-6" aria-hidden="true" />
    </aside>
  );
}
