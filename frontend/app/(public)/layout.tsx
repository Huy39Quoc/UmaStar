export default function PublicLayout({ children }: LayoutProps<"/">) {
  return (
    <div
      data-theme="cinematic"
      className="min-h-screen flex flex-col bg-background text-foreground"
    >
      {children}
    </div>
  );
}
