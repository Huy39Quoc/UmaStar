import Link from "next/link";
import { ArrowRight, Compass, ShieldCheck } from "lucide-react";

const JOURNEY_STEPS = [
  {
    step: "01",
    title: "Plan",
    desc: "Tiếp nhận yêu cầu vận chuyển trong nước và quốc tế, phân công đội ngũ phụ trách.",
  },
  {
    step: "02",
    title: "Prepare",
    desc: "Kiểm tra hộ chiếu ngựa, chứng nhận tiêm phòng, kiểm dịch và giấy phép xuất nhập cảnh.",
  },
  {
    step: "03",
    title: "Transport",
    desc: "Điều phối phương tiện chuyên dụng, điểm dừng nghỉ và nhật ký tình trạng ngựa theo từng chặng.",
  },
  {
    step: "04",
    title: "Arrive",
    desc: "Thông quan, bàn giao và nghiệm thu hành trình kèm đầy đủ hồ sơ minh chứng.",
  },
] as const;

export default function LandingPage() {
  return (
    <>
      <header className="sticky top-0 z-30 border-b border-border/60 bg-background/85 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-[1440px] items-center justify-between px-6 lg:px-16">
          <Link href="/" className="flex items-center gap-2.5">
            <span className="h-2 w-2 rounded-full bg-accent" />
            <span className="font-display text-2xl font-semibold tracking-tight text-foreground">
              UmaStar
            </span>
          </Link>

          <nav className="flex items-center gap-3">
            <Link
              href="/login"
              className="rounded-lg px-4 py-2 text-sm font-medium text-foreground hover:bg-white/5 transition-colors"
            >
              Đăng nhập
            </Link>
            <Link
              href="/register"
              className="inline-flex items-center gap-2 rounded-lg bg-primary px-4 py-2 text-sm font-medium text-primary-foreground hover:opacity-92 transition-opacity"
            >
              <span>Đăng ký khách hàng</span>
              <ArrowRight className="h-4 w-4" aria-hidden="true" />
            </Link>
          </nav>
        </div>
      </header>

      <main className="flex-1">
        {/* Phase A Static Cinematic Hero (ready for Phase B/C Video & Three.js fly-through) */}
        <section className="relative overflow-hidden border-b border-border/60 py-20 sm:py-28 lg:py-36">
          <div
            aria-hidden="true"
            className="pointer-events-none absolute inset-0 opacity-30"
            style={{
              background:
                "radial-gradient(circle at 75% 25%, rgba(201,183,156,0.18), transparent 52%), radial-gradient(circle at 20% 80%, rgba(36,53,75,0.45), transparent 55%)",
            }}
          />

          <div className="relative mx-auto max-w-[1440px] px-6 lg:px-16">
            <div className="max-w-3xl space-y-6">
              <p className="text-xs font-medium uppercase tracking-[0.22em] text-accent">
                International Equine Transport
              </p>
              <h1 className="font-display text-4xl font-normal leading-[1.04] tracking-tight text-foreground sm:text-6xl lg:text-7xl">
                Beyond borders.
                <br />
                With care.
              </h1>
              <p className="max-w-xl text-base leading-relaxed text-muted-foreground sm:text-lg">
                Every journey begins with trust. Nền tảng điều hành vận chuyển
                ngựa đua xuyên quốc gia — chuẩn hóa thủ tục kiểm dịch, lộ
                trình và nhật ký chăm sóc trên từng chặng.
              </p>

              <div className="flex flex-wrap items-center gap-4 pt-2">
                <Link
                  href="/login"
                  className="inline-flex h-11 items-center gap-2 rounded-[10px] bg-primary px-6 text-sm font-semibold text-primary-foreground hover:opacity-92 transition-opacity"
                >
                  <span>Request transport</span>
                  <ArrowRight className="h-4 w-4" aria-hidden="true" />
                </Link>
                <a
                  href="#journey"
                  className="inline-flex h-11 items-center gap-2 rounded-[10px] border border-border px-5 text-sm font-medium text-foreground hover:bg-white/5 transition-colors"
                >
                  <Compass className="h-4 w-4 text-accent" aria-hidden="true" />
                  <span>Discover the journey</span>
                </a>
              </div>
            </div>
          </div>
        </section>

        {/* Four-step journey preview per DESIGN.md Scene 04 */}
        <section id="journey" className="py-16 sm:py-24">
          <div className="mx-auto max-w-[1440px] px-6 lg:px-16">
            <div className="mb-12 flex flex-col gap-3 sm:flex-row sm:items-end sm:justify-between">
              <div>
                <p className="text-xs font-medium uppercase tracking-[0.2em] text-accent">
                  Precision in every mile
                </p>
                <h2 className="mt-2 font-display text-3xl text-foreground sm:text-4xl">
                  A journey built around care.
                </h2>
              </div>
              <p className="flex items-center gap-2 text-xs text-muted-foreground">
                <ShieldCheck className="h-4 w-4 text-accent" aria-hidden="true" />
                <span>Phase A Foundation · Sẵn sàng tích hợp Three.js Scene (Phase C)</span>
              </p>
            </div>

            <div className="grid gap-5 sm:grid-cols-2 lg:grid-cols-4">
              {JOURNEY_STEPS.map((item) => (
                <div
                  key={item.step}
                  className="rounded-xl border border-border bg-card p-6"
                >
                  <span className="font-mono text-xs text-accent">
                    {item.step}
                  </span>
                  <h3 className="mt-3 text-lg font-semibold text-card-foreground">
                    {item.title}
                  </h3>
                  <p className="mt-2 text-sm leading-relaxed text-muted-foreground">
                    {item.desc}
                  </p>
                </div>
              ))}
            </div>
          </div>
        </section>
      </main>

      <footer className="border-t border-border/60 py-8">
        <div className="mx-auto flex max-w-[1440px] flex-col items-start justify-between gap-4 px-6 text-xs text-muted-foreground sm:flex-row sm:items-center lg:px-16">
          <p>© 2026 UmaStar — Cross-Border Racehorse Transport System.</p>
          <div className="flex items-center gap-5">
            <Link href="/login" className="hover:text-foreground transition-colors">
              Cổng vận hành
            </Link>
            <Link href="/register" className="hover:text-foreground transition-colors">
              Đăng ký khách hàng
            </Link>
          </div>
        </div>
      </footer>
    </>
  );
}
