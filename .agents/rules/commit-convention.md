---
trigger: always_on
description: Quy ước định dạng commit message cho dự án UmaStar khi người dùng yêu cầu commit code.
---

# Commit Message Convention

Khi người dùng yêu cầu commit code trong dự án này, **bắt buộc** sử dụng đúng định dạng commit message sau (trừ khi người dùng chỉ định một message cụ thể khác):

```text
[ddMMyyyy] [KietDM] <action> <mô tả commit ngắn gọn, dễ hiểu nhất>
```

## Quy tắc chi tiết

- `[ddMMyyyy]`: Ngày thực hiện commit theo giờ địa phương (`dd` ngày 2 chữ số, `MM` tháng 2 chữ số, `yyyy` năm 4 chữ số), ví dụ `[01122026]`.
- `[KietDM]`: Giữ nguyên cố định `[KietDM]`.
- `<action>`: Một trong các từ khóa chuẩn phù hợp với thay đổi chính:
  - `feat`: Thêm tính năng, màn hình, component hoặc module mới
  - `fix`: Sửa lỗi bug, build error, logic sai
  - `refactor`: Tái cấu trúc code nhưng không đổi hành vi
  - `style`: Chỉnh giao diện, CSS, token, format
  - `docs`: Cập nhật tài liệu, README, comment
  - `chore`: Cập nhật config, dependency, dọn dẹp file
  - `perf`: Tối ưu hiệu năng
  - `test`: Thêm hoặc sửa test
- `<mô tả>`: Viết ngắn gọn, rõ nghĩa nhất để người đọc lịch sử git hiểu ngay commit này làm gì (ưu tiên tiếng Việt hoặc thuật ngữ quen thuộc của dự án).

## Ví dụ hợp lệ

- `[01122026] [KietDM] feat tao mock data trong thu muc const`
- `[01122026] [KietDM] feat base source`
- `[02122026] [KietDM] fix loi refresh token khi goi api song song`
- `[02122026] [KietDM] refactor tach component bang dung chung`
