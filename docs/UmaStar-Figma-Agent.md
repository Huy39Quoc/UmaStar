# UmaStar | Bối cảnh sản phẩm cho Figma AI Agent

**UmaStar là nền tảng điều hành vận chuyển ngựa đua trong nước và xuyên biên giới.** Chủ ngựa hoặc câu lạc bộ đặt dịch vụ để đưa một hay nhiều con ngựa từ chuồng xuất phát đến nơi nhận. Đội logistics kiểm tra giấy tờ của từng con, bố trí phương tiện chuyên dụng, theo dõi sức khỏe trên đường và ghi nhận bàn giao tại đích. Một đơn quốc tế có thể kết hợp xe tải, chuyến bay, điểm trung chuyển và trạm kiểm dịch.

Khi thiết kế UmaStar, hãy giữ ba câu hỏi xuyên suốt hành trình. **Con ngựa nào đang được vận chuyển? Chuyến đang ở đâu và ngựa thế nào? Ai cần làm gì tiếp theo để chuyến đi tiếp hoặc khép lại?** Cùng một đơn, chủ ngựa cần thấy giấy tờ phải bổ sung, chuyên viên cần biết giấy nào đang chờ thẩm định, còn tài xế cần biết đã đủ điều kiện khởi hành chưa.

## 1. Người dùng và nơi họ làm việc

Đề bài có **năm nhóm nghiệp vụ**. Nhóm hiện trường gồm hai vai trò tài khoản riêng là Tài xế và Nhân viên đi kèm. Vì vậy sản phẩm có sáu góc nhìn người dùng.

| Người dùng | Điểm vào phù hợp | Công việc và quyền quyết định |
| --- | --- | --- |
| Khách hàng · chủ ngựa hoặc CLB | Cổng khách hàng, ưu tiên chuyến đang đi và việc cần làm | Quản lý ngựa của mình, đặt vận chuyển, bổ sung giấy tờ, theo dõi hành trình và sức khỏe, xác nhận nhận ngựa và đánh giá. |
| Quản lý điều hành logistics · Logistics Manager | Bảng điều hành, hàng đợi quyết định | Báo giá và duyệt đơn, lập kế hoạch tổng thể, chọn phương tiện và phân công người phụ trách. Quyết định đổi tuyến, duyệt chi phí phát sinh, đối soát và xem hiệu suất. |
| Chuyên viên thủ tục và kiểm dịch · Transport Specialist | Danh mục quy định và ma trận hồ sơ | Quản lý yêu cầu theo quốc gia/cửa khẩu, kiểm tra chứng từ từng con, nộp hồ sơ cho cơ quan chức năng, ghi nhận kết quả và yêu cầu khách bổ sung. Cơ quan chức năng là bên thẩm định bên ngoài. |
| Điều phối viên đội xe và lộ trình · Fleet Coordinator | Danh sách phương tiện, kế hoạch chặng và bản đồ vận hành | Quản lý xe, khoang, chuồng vận chuyển, sắp xếp điểm dừng, theo dõi mốc thực tế, tiếp nhận sự cố và đề xuất đổi tuyến cho quản lý duyệt. |
| Tài xế · Driver | Điện thoại, mục **Chuyến của tôi** | Xem chặng được giao, khởi hành, báo mốc, gửi sự cố và lập biên bản bàn giao. Điểm dừng tiếp theo là thông tin chính. |
| Nhân viên đi kèm · Escort | Điện thoại, danh sách ngựa và vị trí chuồng | Kiểm tra đúng con, ghi sức khỏe và ảnh, báo bất thường, phối hợp báo mốc và bàn giao. Tình trạng từng con là thông tin chính. |

## 2. Những đối tượng xuất hiện trên giao diện

- **Hồ sơ ngựa** định danh một con qua tên, mã microchip, hộ chiếu, giống, giới tính, ngày sinh, cân nặng và lưu ý sức khỏe. Một chủ/CLB có thể quản lý nhiều con.
- **Đơn vận chuyển** là yêu cầu thương mại của khách. Đơn giữ danh sách ngựa, nơi đi/đến, thời gian, yêu cầu chăm sóc, báo giá và trạng thái tổng thể. **Chuyến/chặng** là phần thực hiện đơn bằng phương tiện và tổ vận hành cụ thể. Một đơn có thể gồm nhiều chặng. Trên màn hình chặng, giữ mã đơn để người dùng quay về toàn hành trình.
- **Điểm dừng** là một vị trí có thứ tự trên chặng, ví dụ nơi đón, trạm nghỉ, cửa khẩu, điểm kiểm dịch hoặc nơi giao. Mỗi điểm có giờ dự kiến. Khi tổ vận hành báo mốc, timeline có thêm giờ thực tế.
- **Bộ hồ sơ pháp lý** đối chiếu từng con với giấy tờ mà tuyến yêu cầu, chẳng hạn hộ chiếu ngựa, chứng nhận tiêm phòng hoặc giấy phép xuất nhập cảnh. Hai con cùng đơn có thể có tiến độ hồ sơ khác nhau.
- **Nhật ký sức khỏe** gắn quan sát, thời điểm và ảnh với đúng con ngựa. **Sự cố** gắn với chuyến và có thể liên quan đến một con cụ thể. **Đề xuất đổi tuyến** ghi phương án xử lý, giờ đến mới và chênh lệch chi phí để quản lý quyết định.
- **Biên bản bàn giao** ghi ai nhận, nhận lúc nào, tình trạng ngựa, ảnh và chữ ký. **Nghiệm thu** ghi xác nhận của khách, đánh giá và kết quả đối soát.

## 3. Sáu luồng thuộc phạm vi thiết kế

### 1 · Tạo yêu cầu, báo giá và phê duyệt

Khách thêm hồ sơ ngựa rồi chọn **Đặt vận chuyển**. Biểu mẫu đi qua bốn bước: chọn tuyến và ngày → chọn ngựa còn trống lịch → khai yêu cầu nhiệt độ, ăn uống, tách chuồng → kiểm tra tóm tắt và gửi. Hệ thống tạo mã đơn, phân loại nội địa/quốc tế và đưa đơn vào hàng đợi **Chờ duyệt**. Khách có thể sửa trong lúc chờ.

Quản lý mở đơn, xem tuyến và yêu cầu chăm sóc, nhập giá cùng đơn vị tiền tệ rồi phê duyệt. Khi duyệt, hệ thống tạo danh sách giấy tờ theo tuyến cho từng con. Khi từ chối, quản lý phải ghi lý do để khách đọc được. Khách có thể hủy trước trạng thái sẵn sàng. Tại trạng thái sẵn sàng, chỉ quản lý được hủy. Khi xe đã chạy, khóa thao tác hủy.

### 2 · Hoàn thiện hồ sơ pháp lý và kiểm dịch

Khách mở **Việc cần bạn làm**, chọn đúng tên ngựa và loại giấy còn thiếu, tải PDF/JPG/PNG tối đa 10 MB, nhập số chứng từ, ngày cấp và ngày hết hạn. Kiểm tra hiệu lực đến sau ngày đến dự kiến. Chuyên viên dùng bảng **hàng = ngựa, cột = loại giấy**. Chọn một ô để xem bản scan, cơ quan tiếp nhận, mã tham chiếu và kết quả thẩm định.

Hiển thị diễn tiến **Thiếu → Đã nộp → Chờ cơ quan thẩm định → Đạt**. Nếu bị trả hoặc hết hạn, ô tương ứng hiển thị lý do và dẫn khách đến thao tác tải bản thay thế. Chỉ khi toàn bộ giấy bắt buộc của mọi con đều đạt, đơn mới **Sẵn sàng xuất phát**. Giữ riêng thông tin phê duyệt hồ sơ và mốc đoàn thực tế qua cửa khẩu.

### 3 · Lập kế hoạch và điều phối phương tiện

Từ đơn đã duyệt, quản lý có thể chuẩn bị chuyến **song song với việc hoàn thiện hồ sơ**. Chọn xe tải chuyên dụng hoặc khoang hàng không, kiểm tra sức chứa và chuồng vận chuyển, khai số hiệu chuyến bay nếu có, rồi giao điều phối viên. Điều phối viên xếp các điểm dừng theo giờ dự kiến tăng dần, từ nơi đón đến nơi giao, có điểm cửa khẩu/kiểm dịch phù hợp với tuyến quốc tế.

Quản lý kiểm tra phương tiện và nhân sự trống lịch, gán tài xế cho chặng đường bộ, phân công người đi kèm rồi xác nhận kế hoạch. Tổ hiện trường nhận lịch, danh sách ngựa và số chuồng trên điện thoại. **Nút Bắt đầu chuyến đi cần cả hai điều kiện**: hồ sơ đơn đã sẵn sàng và kế hoạch chuyến đã xác nhận. Khi thiếu một điều kiện, hiển thị lý do ngay cạnh nút.

### 4 · Theo dõi hành trình và phúc lợi ngựa

Tại điểm đón, tài xế khởi hành. Hệ thống ghi giờ thực tế, đánh dấu phương tiện đang sử dụng và đơn đang vận chuyển. Ở mỗi trạm, tổ hiện trường báo mốc tiếp theo. Điều phối viên có thể ghi mốc hỗ trợ khi tổ lái mất sóng. Trên cổng khách hàng, bản đồ đi cùng timeline, giờ địa phương và thời điểm cập nhật vị trí gần nhất.

Nhân viên đi kèm mở một con theo tên và số chuồng, chọn **Ổn định**, **Bỏ ăn**, **Căng thẳng** hoặc **Thay đổi khí hậu**, ghi chú và thêm tối đa năm ảnh. Tình trạng bất thường cần ghi chú. Bỏ ăn hoặc căng thẳng tạo cảnh báo cho điều phối viên. Khách có thể mở nhật ký của từng con ngay từ chuyến đang theo dõi.

### 5 · Xử lý sự cố và điều chỉnh lộ trình khẩn cấp

Từ chuyến đang chạy, tài xế hoặc người đi kèm bấm **Báo sự cố**. Điều phối viên cũng có thể lập báo cáo trên web. Phiếu ghi loại sự cố, mức độ, mô tả, ảnh và tên ngựa nếu liên quan. Ví dụ gồm hỏng xe, tắc cửa khẩu và ngựa có dấu hiệu bất thường. Quản lý và điều phối viên nhận cảnh báo. Sự cố mức cao hoặc khẩn cấp còn thông báo cho khách.

Điều phối viên tiếp nhận và, nếu cần đổi tuyến, gửi phương án mới. Mỗi chuyến chỉ có một đề xuất đang chờ duyệt. Màn hình quyết định đặt tuyến hiện tại cạnh tuyến đề xuất, làm rõ điểm dừng thay đổi, giờ đến và chi phí tăng thêm. Khi quản lý duyệt, cập nhật lịch và báo cho tổ vận hành cùng khách. Khi từ chối, lưu lý do và giữ kế hoạch hiện hành. Sau khi khắc phục, điều phối viên hoặc quản lý ghi cách xử lý rồi đóng sự cố. Chuyến tiếp tục đến đích.

### 6 · Bàn giao, nghiệm thu và đối soát

Tại chuồng đích, tài xế hoặc người đi kèm nhập tên, số điện thoại người nhận, ghi tình trạng ngựa, chụp ảnh và lấy chữ ký trực tiếp trên điện thoại. Hoàn tất bàn giao sẽ giải phóng phương tiện. Khi mọi chặng của đơn đã giao, khách nhận thông báo và có thể mở biên bản.

Khách xem bằng chứng, xác nhận đã nhận ngựa, chấm 1–5 sao và để lại nhận xét. Phân biệt **Đã giao** (đội vận chuyển đã bàn giao) với **Hoàn thành** (đơn đã được xác nhận khép lại). Tài liệu nghiệp vụ có phương án tự xác nhận sau thời hạn cấu hình, chưa ấn định số ngày. Quản lý đối chiếu báo giá ban đầu, phát sinh đã duyệt và chi phí thực tế, rồi xem báo cáo doanh thu, chi phí, tỷ lệ giao đúng hạn và xuất báo cáo.

## 4. Cách nối các màn hình trong Figma

**Điểm vào chung.** Trang giới thiệu kể câu chuyện vận chuyển và chăm sóc ngựa qua biên giới, dẫn đến đăng ký hoặc đăng nhập. Khách đăng ký để quản lý ngựa và đặt dịch vụ. Sau đăng nhập, điều hướng theo vai trò. Có màn hình quên/đặt lại mật khẩu và hồ sơ cá nhân.

**Một kịch bản mẫu để kiểm tra prototype.** CLB Sao Mai đặt chuyến quốc tế cho hai ngựa Vân Phong và Hổ Phách. Giấy tiêm phòng của Hổ Phách bị trả vì ảnh mờ. Khi mở thông báo, khách đến đúng ô Hổ Phách × Chứng nhận tiêm phòng và tải lại. Trong lúc chờ, điều phối viên đã xếp xong tuyến. Khi hồ sơ đạt, tài xế có thể khởi hành. Giữa đường, cửa khẩu ùn tắc. Điều phối viên đề xuất điểm qua biên giới mới, quản lý duyệt, khách thấy giờ đến mới. Ở đích, người nhận ký trên điện thoại. Khách xem cùng biên bản và xác nhận. Tên và tình huống trong đoạn này là dữ liệu minh họa.

**Các thành phần nên dùng chung.** Thẻ tóm tắt đơn hiển thị mã đơn, tuyến, ngày và số ngựa. Thẻ chuyến hiển thị chặng, phương tiện, tổ phụ trách và mốc tiếp theo. Dùng cùng một nhãn trạng thái khi cùng một đối tượng xuất hiện ở nhiều vai trò. Thông báo phải mở đúng đối tượng cần xử lý. Với thao tác bị chặn, nêu cụ thể điều kiện còn thiếu, ví dụ “Hổ Phách còn 1 giấy chờ thẩm định”. Trên điện thoại, đặt hành động báo mốc, ghi sức khỏe, báo sự cố và bàn giao trong tầm chạm.

## 5. Ngôn ngữ và nhận diện UmaStar

- Viết giao diện bằng **tiếng Việt tự nhiên**. Dùng động từ chỉ rõ kết quả như “Gửi yêu cầu”, “Nộp cơ quan”, “Duyệt đổi tuyến”, “Xác nhận đã nhận ngựa”. Tagline tiếng Anh **Beyond borders. With care.** dành cho vị trí nhận diện thương hiệu.
- Trang công khai mang phong cách điện ảnh với hình ảnh ngựa, chuyển động hành trình và đường cung trên địa cầu. Có phương án 2D cho trải nghiệm 3D. Khi thể hiện Việt Nam trên bản đồ hoặc địa cầu, thể hiện phần đất liền, Hoàng Sa và Trường Sa.
- Màn hình làm việc dùng nền ngà **#F4F1EB**, bề mặt trắng **#FFFFFF**, chữ và điều hướng xanh đêm **#101828**. Xanh thép **#24354B** cho bề mặt phụ, **#080D16** cho nền điện ảnh, champagne **#C9B79C** làm điểm nhấn. Dùng Playfair Display cho tiêu đề thương hiệu, Be Vietnam Pro cho giao diện, JetBrains Mono cho mã, thời gian và số liệu.
- Mỗi trạng thái có chữ và biểu tượng đi kèm màu. Xanh lá cho sẵn sàng/hoàn tất, xanh dương cho đang vận chuyển, vàng nâu cho chờ xử lý, tím cho thẩm định, đỏ cho từ chối/khẩn cấp. Với bản đồ, luôn cho phép đọc hành trình bằng danh sách điểm dừng. Dữ liệu tọa độ minh họa cần được nhận biết là dữ liệu mẫu.

## 6. Phạm vi sản phẩm và mức triển khai

**Cả sáu luồng ở trên đều thuộc phạm vi sản phẩm**, bao gồm xử lý sự cố và bàn giao. Trong mã giao diện được đối chiếu, các trang đã có gồm trang giới thiệu, đăng ký, đăng nhập, quên/đặt lại mật khẩu, bảng điều hành ban đầu và hồ sơ cá nhân. Backend đã có các nhóm API như tài khoản, khách hàng, ngựa, phương tiện, quy định, tệp và danh mục địa lý. Các màn hình nghiệp vụ chi tiết trong brief mô tả trải nghiệm đích để Figma thiết kế. Vị trí GPS, thông báo, báo cáo và các bước tự động trong prototype cần được trình bày như hành vi dự kiến cho đến khi được xác minh trên hệ thống chạy thực tế.

Nguồn đối chiếu trong dự án gồm đề bài `docs/FA26_SWP391.xlsx`, kịch bản `docs/UmaStar_Flows_Story_ThreeJS.html`, quy chuẩn `frontend/DESIGN.md`, các trang trong `frontend/app` và các vai trò, trạng thái, controller trong `BE/UmaStar/src/main/java/umastar`. Nội dung phía trên đủ để sử dụng độc lập khi Figma Agent không có quyền đọc kho mã.
