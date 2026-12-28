/** Quỹ đạo mảnh như các chương của trang giới thiệu. Chỉ để trang trí. */
export function OrbitBackdrop() {
  return (
    <svg aria-hidden="true" viewBox="0 0 1440 640" preserveAspectRatio="xMidYMid slice" className="absolute inset-0 h-full w-full fill-none stroke-accent opacity-25">
      <ellipse cx="1120" cy="300" rx="640" ry="420" strokeWidth=".7" />
      <ellipse cx="1080" cy="320" rx="430" ry="290" strokeWidth=".7" />
      <ellipse cx="1050" cy="330" rx="260" ry="185" strokeWidth=".7" />
      <ellipse cx="1036" cy="334" rx="130" ry="96" strokeWidth=".7" />
    </svg>
  );
}
