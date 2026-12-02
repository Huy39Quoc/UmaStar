"use client";

import { cn } from "@/lib/utils";
import { GallopingHorseLoader } from "@/components/landing/galloping-horse-loader";
import type { LandingPreloaderProps } from "@/interfaces/landing-preloader";

export function LandingPreloader({ done }: LandingPreloaderProps) {
  return (
    <div
      className={cn("uma-preloader", done && "done")}
      role="status"
      aria-live="polite"
      aria-label="Đang tải trang"
      aria-hidden={done}
    >
      <div className="uma-preloader-inner">
        <GallopingHorseLoader className="uma-preloader-horse" />
        <div className="uma-preloader-track" aria-hidden="true">
          <div className="uma-preloader-fill" />
        </div>
      </div>
    </div>
  );
}
