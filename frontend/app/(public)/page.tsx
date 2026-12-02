"use client";

import dynamic from "next/dynamic";
import Link from "next/link";
import { useCallback, useEffect, useRef, useState } from "react";
import { ArrowDown, ArrowRight, ArrowUpRight, Menu, RotateCcw, X } from "lucide-react";
import {
  CARE_FEATURES,
  ILLUSTRATIVE_ROUTES,
  JOURNEY_STEPS,
  LANDING_CHAPTERS,
} from "@/const";
import { useReducedMotion } from "@/hooks";
import { APP_CONFIG } from "@/lib/config";
import { cn } from "@/lib/utils";
import { UmaBrandMark } from "@/components/landing/uma-brand-mark";
import { CloudinaryVideo } from "@/components/landing/cloudinary-video";
import { FramedStageVideo } from "@/components/landing/framed-stage-video";
import { LandingPreloader } from "@/components/landing/landing-preloader";
import { GlobeCanvas2D } from "@/components/landing/globe-canvas-2d";
import "./landing.css";

const FlightWorld = dynamic(
  () => import("@/components/landing/flight-world").then((m) => m.FlightWorld),
  { ssr: false },
);

const SECTION_IDS = LANDING_CHAPTERS.map((c) => c.id);

export default function LandingPage() {
  const reducedMotion = useReducedMotion();
  const [webglActive, setWebglActive] = useState(false);

  const [mobileMenuOpen, setMobileMenuOpen] = useState(false);
  const [activeChapter, setActiveChapter] = useState(0);
  const [videoReady, setVideoReady] = useState(!APP_CONFIG.heroVideoUrl);

  const heroVideoRef = useRef<HTMLVideoElement>(null);
  const copyElementsRef = useRef<Array<HTMLElement | null>>([
    null,
    null,
    null,
    null,
    null,
  ]);
  const goToChapterRef = useRef<((index: number) => void) | null>(null);

  const scrollProgressRef = useRef(0);
  const dragOffsetRef = useRef(0);
  const pitchOffsetRef = useRef(0);
  const manualControlRef = useRef(false);

  const markHeroReady = useCallback(() => {
    setVideoReady(true);
  }, []);

  useEffect(() => {
    if (videoReady) return;
    let rafId = 0;
    const videoEl = heroVideoRef.current;
    if (videoEl && videoEl.readyState >= 2) {
      rafId = window.requestAnimationFrame(markHeroReady);
    }
    const timeoutId = window.setTimeout(markHeroReady, 6500);
    return () => {
      if (rafId) window.cancelAnimationFrame(rafId);
      window.clearTimeout(timeoutId);
    };
  }, [videoReady, markHeroReady]);

  useEffect(() => {
    if (videoReady) return;
    const prevOverflow = document.body.style.overflow;
    document.body.style.overflow = "hidden";
    return () => {
      document.body.style.overflow = prevOverflow;
    };
  }, [videoReady]);

  function handleResetGlobe() {
    manualControlRef.current = false;
    dragOffsetRef.current = 0;
    pitchOffsetRef.current = 0;
  }

  const handleNavigateChapter = useCallback(
    (index: number) => {
      setMobileMenuOpen(false);
      if (goToChapterRef.current) {
        goToChapterRef.current(index);
        return;
      }
      const el = document.getElementById(SECTION_IDS[index]);
      el?.scrollIntoView({ behavior: reducedMotion ? "auto" : "smooth" });
    },
    [reducedMotion],
  );

  const heroMedia = (
    <div className="uma-hero-media">
      {APP_CONFIG.heroVideoUrl && (
        <CloudinaryVideo
          videoRef={heroVideoRef}
          url={APP_CONFIG.heroVideoUrl}
          autoPlay={!reducedMotion}
          className={cn("uma-hero-video", videoReady && "ready")}
          onReady={markHeroReady}
          onError={markHeroReady}
        />
      )}
    </div>
  );

  const globeInteractionContent = (
    <div className="uma-globe-wrap">
      <GlobeCanvas2D
        routes={ILLUSTRATIVE_ROUTES}
        paused={false}
        reducedMotion={reducedMotion}
        hiddenByThree={webglActive}
        dragOffsetRef={dragOffsetRef}
        pitchOffsetRef={pitchOffsetRef}
        manualControlRef={manualControlRef}
        scrollProgressRef={scrollProgressRef}
      />
      <div className="uma-globe-legend">
        <span>Kéo để xoay · ← →</span>
        <button type="button" onClick={handleResetGlobe}>
          <span className="inline-flex items-center gap-1">
            <span>Đặt lại góc nhìn</span>
            <RotateCcw className="h-3 w-3" aria-hidden="true" />
          </span>
        </button>
      </div>
    </div>
  );

  const currentChapterMeta =
    LANDING_CHAPTERS[activeChapter] ?? LANDING_CHAPTERS[0];

  return (
    <div
      className={cn(
        "uma-landing is-flight",
        webglActive && "three-active",
      )}
    >
      <LandingPreloader done={videoReady} />

      <FlightWorld
        routes={ILLUSTRATIVE_ROUTES}
        paused={false}
        heroMediaNode={heroMedia}
        careMediaNode={
          <FramedStageVideo
            url={APP_CONFIG.careVideoUrl}
            autoPlay={!reducedMotion}
          />
        }
        globeOverlayNode={globeInteractionContent}
        journeyMediaNode={
          <FramedStageVideo
            url={APP_CONFIG.journeyVideoUrl}
            autoPlay={!reducedMotion}
          />
        }
        sectionIds={SECTION_IDS}
        copyElementsRef={copyElementsRef}
        scrollProgressRef={scrollProgressRef}
        dragOffsetRef={dragOffsetRef}
        pitchOffsetRef={pitchOffsetRef}
        onChapterChange={setActiveChapter}
        onWebglStateChange={setWebglActive}
        goToChapterRef={goToChapterRef}
      />

      <header className="uma-topbar">
        <a
          href="#home"
          onClick={(e) => {
            e.preventDefault();
            handleNavigateChapter(0);
          }}
          className="uma-brand"
          aria-label="UmaStar trang chủ"
        >
          <UmaBrandMark />
          <span>
            Uma<small>Star.</small>
          </span>
        </a>

        <div className="uma-nav-actions">
          <Link href="/login" className="uma-nav-cta">
            <span>Đăng nhập ngay</span>
            <ArrowUpRight className="h-3.5 w-3.5" aria-hidden="true" />
          </Link>
        </div>

        <button
          type="button"
          className="uma-menu-btn"
          aria-expanded={mobileMenuOpen}
          aria-label={mobileMenuOpen ? "Đóng menu" : "Mở menu"}
          onClick={() => setMobileMenuOpen((prev) => !prev)}
        >
          {mobileMenuOpen ? <X className="h-5 w-5" /> : <Menu className="h-5 w-5" />}
        </button>
      </header>

      {mobileMenuOpen && (
        <div className="uma-mobile-drawer">
          <Link href="/login" onClick={() => setMobileMenuOpen(false)}>
            Đăng nhập ngay
          </Link>
        </div>
      )}

      <div
        className={cn("uma-flight-status", activeChapter > 0 && "show")}
        aria-live="polite"
      >
        <span>{currentChapterMeta.code} / 05</span>
        <b>{currentChapterMeta.label}</b>
      </div>

      <main>
        {/* 01 / THE DEPARTURE */}
        <section id="home" className="uma-hero">
          <div
            ref={(el) => {
              copyElementsRef.current[0] = el;
            }}
            className="uma-hero-copy uma-flight-copy"
          >
            <div className="uma-eyebrow">
              Vận chuyển ngựa đua xuyên quốc gia
            </div>
            <h1>
              Beyond borders.
              <em>With care.</em>
            </h1>
            <p>
              Nền tảng điều hành vận chuyển ngựa đua chuyên biệt — đồng bộ từ
              hồ sơ kiểm dịch, phương tiện chuyên dụng đến nhật ký sức khỏe
              trên từng chặng đường.
            </p>
          </div>

          <div className="uma-hero-bottom">
            <a
              href="#care"
              onClick={(e) => {
                e.preventDefault();
                handleNavigateChapter(1);
              }}
              className="uma-scrollcue"
            >
              <span className="uma-scrollcue-icon" aria-hidden="true">
                <ArrowDown className="h-3.5 w-3.5" />
              </span>
              <span>Cuộn để khám phá hành trình</span>
            </a>
          </div>
        </section>

        {/* 02 / THE ART OF CARE */}
        <section id="care" className="uma-section uma-care">
          <div
            ref={(el) => {
              copyElementsRef.current[1] = el;
            }}
            className="uma-care-content uma-flight-copy"
          >
            <div className="uma-eyebrow">02 / Nghệ thuật chăm sóc</div>
            <h2>
              Mỗi chú ngựa.
              <br />
              <em>Một hành trình riêng.</em>
            </h2>
            <p className="uma-care-lead">
              Ngựa đua đòi hỏi sự kiểm soát nghiêm ngặt về nhiệt độ, dinh
              dưỡng, chuồng riêng và thủ tục thú y. UmaStar kết nối chủ ngựa,
              chuyên viên kiểm dịch, điều phối viên và nhân viên chăm sóc đi
              kèm trên cùng một hệ thống thống nhất.
            </p>
            <div className="uma-feature-lines">
              {CARE_FEATURES.map((feat) => (
                <div key={feat.code} className="uma-feature-row">
                  <span className="uma-feature-code">{feat.code}</span>
                  <div>
                    <div className="uma-feature-title">{feat.title}</div>
                    <div className="uma-feature-detail">{feat.detail}</div>
                  </div>
                </div>
              ))}
            </div>
          </div>
        </section>

        {/* 03 / A WORLD IN MOTION */}
        <section id="network" className="uma-globe-section">
          <div
            ref={(el) => {
              copyElementsRef.current[2] = el;
            }}
            className="uma-globe-copy uma-flight-copy"
          >
            <div className="uma-eyebrow">03 / Mạng lưới xuyên biên giới</div>
            <h2>
              Kết nối xuyên quốc gia.
              <br />
              <em>Chính xác từng chặng.</em>
            </h2>
            <p>
              Hỗ trợ vận chuyển đường bộ nội địa lẫn hành trình đa chặng quốc
              tế kết hợp xe tải chuyên dụng, khoang hàng không và trạm kiểm dịch
              trung chuyển.
            </p>

            <div className="uma-micro">
              Tuyến đường minh họa · Không phải dữ liệu chuyến thực tế.
            </div>
          </div>
        </section>

        {/* 04 / PRECISION IN EVERY MILE */}
        <section id="journey" className="uma-section uma-journey">
          <div
            ref={(el) => {
              copyElementsRef.current[3] = el;
            }}
            className="uma-journey-content uma-flight-copy"
          >
            <div className="uma-journey-head">
              <div>
                <div className="uma-eyebrow">04 / Quy trình khép kín</div>
                <h2>
                  Hành trình chuẩn mực
                  <br />
                  <em>từ lúc khởi tạo.</em>
                </h2>
              </div>
              <p>
                Bốn giai đoạn liên kết chặt chẽ giữa Khách hàng và đội ngũ vận
                hành, minh bạch trạng thái từ lúc gửi yêu cầu tới khi bàn giao.
              </p>
            </div>

            <div className="uma-steps">
              {JOURNEY_STEPS.map((step) => (
                <article key={step.code} className="uma-step">
                  <div className="uma-step-num">{step.code}</div>
                  <h3>{step.title}</h3>
                  <p>{step.description}</p>
                </article>
              ))}
            </div>
          </div>
        </section>

        {/* 05 / BUILT ON TRUST */}
        <section id="contact" className="uma-section uma-final-cta">
          <div
            ref={(el) => {
              copyElementsRef.current[4] = el;
            }}
            className="uma-flight-copy"
          >
            <div className="uma-eyebrow">05 / Nền tảng vận hành tin cậy</div>
            <h2>
              Những chiến mã xuất sắc.
              <br />
              <em>Những chuyến đi an toàn.</em>
            </h2>
            <p>
              Sẵn sàng kết nối cho giải đấu tiếp theo hoặc chuyển giao chuồng
              nuôi quốc tế? Bắt đầu yêu cầu vận chuyển hoặc đăng nhập vào cổng
              điều hành UmaStar.
            </p>
            <div className="uma-actions justify-center">
              <Link href="/register" className="uma-btn primary">
                <span>Tạo tài khoản khách hàng</span>
                <ArrowUpRight className="h-4 w-4" aria-hidden="true" />
              </Link>
              <Link href="/login" className="uma-btn outline">
                <span>Đăng nhập cổng vận hành</span>
                <ArrowRight className="h-4 w-4" aria-hidden="true" />
              </Link>
            </div>
          </div>
        </section>
      </main>

      <footer className="uma-foot">
        <a
          href="#home"
          onClick={(e) => {
            e.preventDefault();
            handleNavigateChapter(0);
          }}
          className="uma-brand text-xl"
        >
          <span>
            Uma<small>Star.</small>
          </span>
        </a>

        <span>
          UmaStar — Hệ thống Quản lý Vận chuyển Ngựa đua Xuyên Quốc gia
        </span>

        <div className="uma-foot-links">
          <Link href="/login">Đăng nhập</Link>
          <Link href="/register">Đăng ký khách hàng</Link>
          <a
            href="#home"
            onClick={(e) => {
              e.preventDefault();
              handleNavigateChapter(0);
            }}
          >
            Lên đầu trang ↑
          </a>
        </div>
      </footer>
    </div>
  );
}
