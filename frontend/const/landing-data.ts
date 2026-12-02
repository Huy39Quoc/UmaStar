export interface RouteEndpoint {
  lon: number;
  lat: number;
  label: string;
}

export interface IllustrativeRoute {
  id: number;
  from: RouteEndpoint;
  to: RouteEndpoint;
}

export const LANDING_CHAPTERS = [
  { id: "home", code: "01", label: "Khởi hành" },
  { id: "care", code: "02", label: "Nghệ thuật chăm sóc" },
  { id: "network", code: "03", label: "Mạng lưới xuyên biên giới" },
  { id: "journey", code: "04", label: "Quy trình 4 bước" },
  { id: "contact", code: "05", label: "Vận hành tin cậy" },
] as const;

export const CARE_FEATURES = [
  {
    code: "01",
    title: "Hồ sơ định danh & ảnh trước chuyến",
    detail:
      "Lưu mã microchip 15 số, hộ chiếu ngựa và ảnh kiểm tra sức khỏe cho từng cá thể.",
  },
  {
    code: "02",
    title: "Pháp lý minh bạch theo từng cửa khẩu",
    detail:
      "Tự động đối chiếu yêu cầu tiêm phòng, kiểm dịch và giấy phép xuất nhập cảnh của quốc gia đến.",
  },
  {
    code: "03",
    title: "Chăm sóc & ứng phó tức thì",
    detail:
      "Escort ghi nhận trạng thái sức khỏe từng chặng và báo cáo khẩn cấp ngay khi có biến động lộ trình.",
  },
] as const;

export const JOURNEY_STEPS = [
  {
    code: "01 / LẬP YÊU CẦU",
    title: "Đăng ký & Báo giá",
    description:
      "Chủ ngựa chọn tuyến đi/đến, danh sách ngựa kèm ảnh tình trạng; Quản lý Logistics thẩm định, báo giá và phê duyệt.",
  },
  {
    code: "02 / PHÁP LÝ",
    title: "Hồ sơ & Kiểm dịch",
    description:
      "Tải lên chứng nhận tiêm phòng, hộ chiếu ngựa và giấy phép; Chuyên viên kiểm dịch thẩm định với cơ quan chức năng đến khi đạt 100%.",
  },
  {
    code: "03 / VẬN HÀNH",
    title: "Điều phối & Theo dõi",
    description:
      "Bố trí xe chuyên dụng, khoang bay, điểm dừng nghỉ; Tài xế & Escort cập nhật mốc lộ trình và nhật ký sức khỏe từng chặng.",
  },
  {
    code: "04 / BÀN GIAO",
    title: "Nghiệm thu tại đích",
    description:
      "Ghi nhận tình trạng ngựa khi tới nơi, ảnh hiện trường, chữ ký điện tử của người nhận và chốt chi phí thực tế.",
  },
] as const;

export const ILLUSTRATIVE_ROUTES: IllustrativeRoute[] = [
  {
    id: 0,
    from: { lon: 106.63, lat: 10.82, label: "TP.HCM" },
    to: { lon: 55.27, lat: 25.2, label: "DUBAI" },
  },
  {
    id: 1,
    from: { lon: 105.83, lat: 21.03, label: "HÀ NỘI" },
    to: { lon: 2.35, lat: 48.86, label: "PARIS" },
  },
  {
    id: 2,
    from: { lon: 105.83, lat: 21.03, label: "HÀ NỘI" },
    to: { lon: 139.69, lat: 35.68, label: "TOKYO" },
  },
  {
    id: 3,
    from: { lon: 106.63, lat: 10.82, label: "TP.HCM" },
    to: { lon: 151.21, lat: -33.87, label: "SYDNEY" },
  },
];
