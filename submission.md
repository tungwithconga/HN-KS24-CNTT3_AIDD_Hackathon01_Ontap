# PawCare Clinic — Submission

## 1. Phạm vi triển khai

- Backend: Java 17, Spring Boot 3, Spring Data JPA, MySQL 8.
- Frontend: React 18 + Vite.
- TODAY lấy từ `PAWCARE_TODAY`, mặc định `2026-12-20`. Không dùng ngày hệ điều hành để tính nghiệp vụ.
- Giá SMALL: 200.000 VND/đêm; LARGE: 250.000 VND/đêm; sức chứa tối đa 4 đơn BOOKED/ngày/loại chuồng.

## 2. Quy ước cho AI Agent

1. Đọc đề và `docs/requirements.md` trước khi sửa; không thay đổi TODAY mặc định, giá, công suất hoặc quy tắc phí.
2. Không đọc, in, sao chép hay commit `.env`; không đưa thông tin bí mật vào log, tài liệu hoặc câu trả lời.
3. Tất cả tên lớp, biến, hàm, bảng và cột mới dùng tiếng Anh có nghĩa.
4. Backend phải kiểm tra nghiệp vụ ở Service; Controller chỉ nhận/trả HTTP. Lỗi nghiệp vụ dùng `ApiException` và JSON `{ "error": "..." }`.
5. Mọi thao tác cập nhật stay và lịch sử đổi lịch phải nằm trong transaction. Không xoá đơn khi huỷ.
6. Khi sửa mã, chỉ sửa trong phạm vi yêu cầu; kiểm tra `git diff --stat`, build frontend và kiểm tra API liên quan.
7. Không tuyên bố kiểm thử thành công nếu chưa chạy lệnh và quan sát kết quả thật.

## 3. Yêu cầu, trường hợp biên và ngoài phạm vi

- Tên thú cưng: tìm gần đúng, không phân biệt hoa/thường, trim hai đầu.
- Status chỉ nhận BOOKED/CANCELLED/COMPLETED; giá trị khác trả 400.
- Tạo đơn: tên không rỗng, ngày đúng lịch và không trước TODAY, nights từ 1–30; đầy 4 chỗ cùng ngày và loại chuồng trả 409.
- Huỷ: chỉ BOOKED; giữ nguyên bản ghi và đổi status thành CANCELLED.
- Đổi lịch: chỉ BOOKED; ngày mới hợp lệ, không quá khứ, khác ngày cũ; tối đa 2 lần. Phí căn cứ TODAY đến ngày nhận cũ: >=3 ngày 0%; 1–2 ngày 15%; 0 ngày 30%; ngày cũ đã qua trả 409. Sức chứa đếm riêng loại chuồng.
- Hoàn tất: chỉ BOOKED. PAW10 chỉ hợp lệ khi nights >=2; giảm 10% totalPrice, tối đa 100.000. finalAmount = totalPrice + totalFee - discount.
- Báo cáo: công suất BOOKED theo ngày nhận; doanh thu tính trên COMPLETED có ngày nhận bằng ngày báo cáo.
- Ngoài phạm vi: xác thực người dùng, phân quyền, thông báo, quản lý nhiều chi nhánh và thanh toán qua cổng bên thứ ba.

## 4. Kế hoạch thực hiện và kiểm chứng

1. Kiểm tra cấu trúc starter-kit, cấu hình môi trường và schema dữ liệu.
2. Hoàn thiện Entity/Repository/Service/Controller và xử lý lỗi.
3. Thêm bảng lịch sử đổi lịch và API báo cáo.
4. Kết nối React cho tạo/lọc/huỷ/đổi lịch/lịch sử/hoàn tất/báo cáo.
5. Chạy backend, frontend, build và kiểm tra thủ công các ca biên.

## 5. Bằng chứng chạy thật

> Cần chạy các lệnh dưới đây trên máy có MySQL 8, Java 17+, Node 18+. Không điền kết quả giả. Ghi HTTP status, request và response thực tế sau khi kiểm thử.

| ID | Thao tác / dữ liệu | Kết quả mong đợi | Kết quả thực tế |
|---|---|---|---|
| T01 | GET `/api/stays?name=%20mIlO%20` | Trả đơn Milo | Chưa chạy trong môi trường bàn giao |
| T02 | GET `/api/stays?status=UNKNOWN` | 400 | Chưa chạy |
| T03 | POST tạo SMALL, 2 đêm | 201, totalPrice=400000 | Chưa chạy |
| T04 | POST ngày 2026-02-31 | 400 | Chưa chạy |
| T05 | POST SMALL ngày 2026-12-26 khi đã đủ 4 đơn | 409 | Chưa chạy |
| T06 | DELETE đơn BOOKED | 200, status=CANCELLED; dòng vẫn còn | Chưa chạy |
| T07 | Đổi lịch đơn có check-in cũ 2026-12-25, TODAY=2026-12-20 | notice=5, fee=0; history được lưu | Chưa chạy |
| T08 | Đổi lịch đơn có check-in cũ 2026-12-21 | notice=1, fee=15% totalPrice | Chưa chạy |
| T09 | Đổi lịch trong ngày nhận | notice=0, fee=30% totalPrice | Chưa chạy |
| T10 | Đổi lần thứ 3 | 409 | Chưa chạy |
| T11 | Đổi sang ngày SMALL đã đủ 4 BOOKED | 409; LARGE không bị tính chung | Chưa chạy |
| T12 | Hoàn tất 2 đêm với PAW10 | discount 10%, tối đa 100000 | Chưa chạy |
| T13 | PAW10 cho 1 đêm / mã sai | 400 | Chưa chạy |
| T14 | Báo cáo ngày có COMPLETED | Công suất và 5 chỉ số doanh thu | Chưa chạy |
| T15 | Build React | `npm run build` thành công | Chưa chạy |

## 6. Phản biện `sample-agent.diff` — 3 lỗi nghiêm trọng

### Lỗi 1 — Xoá kiểm tra trạng thái khi huỷ

- **Vị trí:** `StayService.cancelStay`, diff xoá điều kiện `stay.getStatus() != BOOKED` và ngoại lệ 409.
- **Hậu quả:** đơn CANCELLED hoặc COMPLETED vẫn bị chuyển thành CANCELLED; làm sai lịch sử nghiệp vụ và cho phép thao tác trái quy tắc.
- **Sửa:** giữ nguyên kiểm tra `if (stay.getStatus() != StayStatus.BOOKED) throw 409` trước khi cập nhật.

### Lỗi 2 — Tính số ngày báo trước sai mốc

- **Vị trí:** `rescheduleStay`, dòng `ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate)`.
- **Hậu quả:** lấy khoảng cách giữa ngày cũ và ngày mới thay vì TODAY và ngày nhận chuồng cũ. Có thể miễn phí/thu phí sai, đồng thời bỏ sót trường hợp ngày nhận cũ đã qua.
- **Sửa:** tính `ChronoUnit.DAYS.between(today, stay.getCheckInDate())`; nếu kết quả âm thì trả 409. Dùng kết quả này để áp dụng ngưỡng 3 ngày, 1–2 ngày và 0 ngày.

### Lỗi 3 — Kiểm tra sức chứa không tách loại chuồng

- **Vị trí:** `rescheduleStay`, dùng `countByCheckInDateAndStatus(newDate, BOOKED)`.
- **Hậu quả:** đếm gộp SMALL và LARGE. Ví dụ SMALL đủ 4 chỗ nhưng LARGE còn chỗ vẫn bị từ chối; hoặc logic sức chứa không phản ánh đúng hạn mức theo từng loại.
- **Sửa:** dùng `countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), BOOKED)`.

## 7. Kỷ luật Git và bàn giao

- Tạo commit gốc trước khi sửa, sau đó chia commit theo backend, frontend và tài liệu/kiểm thử.
- Không commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/` hoặc `frontend/dist/`.
- Trước khi nộp: `git diff --stat`, `git status --short`, `cd frontend && npm run build`, `cd backend && gradle test`.
- Chỉ cập nhật bảng bằng chứng bằng kết quả thực tế đã quan sát.
