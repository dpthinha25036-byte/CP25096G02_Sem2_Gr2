# Hệ thống quản lý nhân công công trình – bản JavaFX

Chuyển giao diện từ Swing (FlatLaf) sang **JavaFX 21**, giữ nguyên toàn bộ tầng dữ liệu / nghiệp vụ
(`DAO`, `Service`, `Models`, `util`, `database/*.sql`, `resources/i18n`, `resources/icons`).

## Chạy
1. MySQL: chạy `database/construction_labor.sql` (và các script trong `database/`, `scripts/` như bản cũ).
2. Biến môi trường `DB_URL`, `DB_USER`, `DB_PASS` (như bản cũ).
3. Phát triển: `mvn javafx:run`
4. Đóng gói: `mvn package` → `java -jar target/construction-labor-management-fx-1.0.jar`
   (yêu cầu JDK 17+).

## Đối chiếu Swing → JavaFX
| Swing | JavaFX |
|---|---|
| `JFrame` không viền + `WindowControls` | `Stage` UNDECORATED + `WindowControls` |
| `JTable` + `DefaultTableModel` | `DataTable` (TableView), cột Thao tác / nhãn trạng thái |
| `Responsive.Row / Grid / Wrap` | `Responsive.Row / Grid`, `FlowPane` |
| `DatePopup` | `DatePicker` định dạng dd/MM/yyyy |
| `JOptionPane` / `Ui.dialog` | `Alert` / `Ui.dialog` (Stage modal, giữ form khi lỗi) |
| Java2D `ChartPanels` | `Canvas` (cột, vòng, thanh ngang) |
| `I18n.install()` (hook AWT) | `I18n.translateTree()` + dịch lúc tạo / hiển thị ô bảng |
| Icon SVG | `Icons` dựng từ SVG Lucide bằng hình JavaFX |

Style chung nằm ở `src/main/resources/ctv.css`.

## Phân quyền theo chủ sở hữu dữ liệu
Dữ liệu do tài khoản nào thêm thì **chỉ tài khoản đó được sửa / xóa**; các tài khoản khác chỉ được **xem**
(ví dụ công nhân do tài khoản A thêm: A sửa / xóa được, B chỉ xem; B chỉ thao tác được với dữ liệu do B thêm).

- Mỗi bảng dữ liệu có cột `created_by` (mã tài khoản thêm dòng): `workers`, `skills`, `skill_levels`, `worker_skills`,
  `shift_rates`, `worksites`, `manpower_demands`, `assignments`, `attendances`, `equipment_types`, `equipment`,
  `storage_locations`. Không thêm bảng mới (vẫn 33 bảng theo Form 06).
- Giao diện: dòng không phải của mình thì ẩn nút Sửa / Xóa (nhu cầu, phân công, chấm công, kho... cũng vậy).
- Tầng nghiệp vụ kiểm tra lại (`ctv.util.Ownership.require`) nên dù gọi từ đâu cũng không sửa / xóa được dữ liệu của người khác.
- CSDL cũ: lần đầu kết nối, `DBConnection` tự thêm cột `created_by` và giao dữ liệu cũ cho tài khoản đầu tiên của vai trò
  phụ trách (Nhân sự → bảng nhân sự, Công trình → công trình / nhu cầu / phân công, Kế toán → chấm công, Thủ kho → kho).
  `construction_labor.sql` cũng đã có sẵn cột và câu `UPDATE` gán chủ cho dữ liệu mẫu.
- Không áp dụng: tài khoản người dùng, bảng lương / thanh toán (đã có luồng chốt – mở khóa riêng), phiếu nhập / xuất / thu hồi,
  điều chỉnh tồn kho.
