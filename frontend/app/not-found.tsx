import Link from "next/link";

export default function NotFoundPage() {
  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-background px-6 text-center text-foreground">
      <p className="font-mono text-xs uppercase tracking-[0.2em] text-muted-foreground">
        404 · Not Found
      </p>
      <h1 className="mt-3 font-display text-4xl font-normal">
        Không tìm thấy trang
      </h1>
      <p className="mt-2 max-w-md text-sm text-muted-foreground">
        Đường dẫn bạn truy cập không tồn tại hoặc đã được di chuyển.
      </p>
      <Link
        href="/"
        className="mt-6 inline-flex h-10 items-center rounded-[10px] bg-primary px-5 text-sm font-medium text-primary-foreground hover:opacity-92 transition-opacity"
      >
        Quay về trang chủ
      </Link>
    </div>
  );
}
