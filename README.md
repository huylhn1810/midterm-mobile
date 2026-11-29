# Khán Đài — Ứng dụng Sơ đồ Chỗ ngồi Sân vận động Tương tác

> **Bài thi Giữa kỳ — Học phần: Phát triển Phần mềm cho Thiết bị Di động**  
> **Đề tài 1:** Sơ đồ chỗ ngồi Concert / Sân vận động (Interactive Spatial Map)  
> **Sinh viên thực hiện:** Lê Hữu Nguyên Huy — **MSSV:** `24120060`  
> **Ngôn ngữ & Nền tảng:** Java, Android XML Views (`ViewModel` + `LiveData` + `BottomSheetBehavior`), Gradle Kotlin DSL

---

## 1. Mô tả đề tài

Ứng dụng **Khán Đài** mô phỏng sơ đồ chỗ ngồi của một sân vận động / concert gồm **200 vị trí** được tự vẽ hoàn toàn trên **một bề mặt `Canvas` duy nhất** (`StadiumMapView`). Người dùng có thể kéo (Pan), phóng to/thu nhỏ hai ngón (Pinch-to-Zoom), chạm chọn hoặc bỏ chọn ghế, lọc theo mã/khu vực/trạng thái, xem bảng chú thích, định vị vị trí từ danh sách lựa chọn trong Expandable Bottom Sheet và đặt lại góc nhìn mặc định (Reset View).

### Bố cục & Phân khu (200 vị trí = 4 khu × 5 hàng × 10 vị trí)
Ở mức thu phóng mặc định (`100%`), sơ đồ hiển thị toàn bộ cấu trúc sân vận động gồm mặt sân thi đấu ở trung tâm, 4 lối đi chéo ngăn cách các góc khán đài, 4 trụ đèn góc sân (`A`, `B`, `C`, `D`) và 4 nhãn phân khu:

| Phân khu | Hạng vé (`Tier`) | Tiền tố mã ghế | Số lượng | Giá vé giả lập |
| --- | --- | --- | --- | --- |
| **Este** (Khán đài trên) | VIP | `VIP-01` → `VIP-50` | 50 | `500.000 ₫` |
| **Sur** (Khán đài phải) | Standing | `STG-01` → `STG-50` | 50 | `150.000 ₫` |
| **Oeste** (Khán đài dưới) | Standard A | `STD-A-01` → `STD-A-50` | 50 | `250.000 ₫` |
| **Norte** (Khán đài trái) | Standard B | `STD-B-01` → `STD-B-50` | 50 | `250.000 ₫` |

### 04 trạng thái trực quan của đối tượng
Mỗi vị trí được phân biệt rõ bằng **màu nền, màu/độ dày viền, hiệu ứng phát sáng, chi tiết lưng ghế, ký hiệu và độ mờ khi lọc**:

- **Trống (`FREE`):** Màu xanh dương, có vạch sáng lưng ghế — cho phép chạm để chọn; hiển thị số ghế khi phóng to (`scale >= 1.8 × minScale`).
- **Đang chọn (`SELECTED`):** Màu xanh lá kèm viền đậm (`2f`), quầng sáng bên ngoài (glow) và dấu kiểm `✓`.
- **Đã đặt (`BOOKED`):** Màu xám trung tính — không thể chọn (chạm vào hiển thị `Toast` thông báo ghế đã được đặt).
- **Bị khóa (`LOCKED`):** Nền xám nhạt/tối kèm dấu nhân `×` — tạm khóa, không khả dụng (chạm vào hiển thị `Toast` thông báo ghế đang bị khóa).

Ngoài ra, ứng dụng hỗ trợ **DayNight** (tự động thích ứng chế độ Sáng/Tối của hệ thống) và **xoay màn hình Dọc (Portrait) / Ngang (Landscape)**.

---

## 2. Video minh họa

- **Đường dẫn video demo (`2560×1440 @ 60 fps`, thời lượng `02:14`):** [Xem trên Google Drive](https://drive.google.com/file/d/16iwTACrnnC47qV-xduvk2Luo_N7kI_e9/view?usp=sharing) (`https://drive.google.com/file/d/16iwTACrnnC47qV-xduvk2Luo_N7kI_e9/view?usp=sharing`)

Nội dung kiểm chứng trong video:
1. Pan một ngón mượt mà và bị chặn ở các biên bản đồ.
2. Pinch-to-Zoom hai ngón liên tục quanh tâm hai ngón tay (hiện số ghế khi phóng to) và các nút Zoom/Reset.
3. Chạm chọn/bỏ chọn ghế trống sau khi Pan & Zoom; chạm ghế Đã đặt/Khóa xem phản hồi `Toast`; mở bảng chú thích đầy đủ (Legend).
4. Tìm kiếm mã ghế, lọc theo khu vực/trạng thái, kiểm tra thông báo khi 0 kết quả và nhấn **Xóa bộ lọc**.
5. Expandable Bottom Sheet: xem tóm tắt thu gọn, mở rộng & cuộn danh sách dài, chạm một mục để định vị kèm vòng sáng pulse trên `Canvas`, xóa từng mục và **Bỏ hết**.
6. Đồng bộ hai chiều tức thời giữa `Canvas` và Bottom Sheet.
7. **Reset View** thu mượt về toàn sân nhưng vẫn giữ nguyên bộ lọc và danh sách đã chọn.
8. **Xoay màn hình dọc ↔ ngang & chế độ Sáng/Tối (`DayNight`)**: bố cục thích ứng ổn định và giữ nguyên danh sách đang chọn lẫn bộ lọc.

---

## 3. Hướng dẫn biên dịch và chạy

### Yêu cầu môi trường
- **Android Studio** hỗ trợ **Android Gradle Plugin `9.4.1`** và **Gradle Wrapper `9.6.0`**.
- **Android SDK:** `compileSdk = 37`, `minSdk = 36`, `targetSdk = 37`.
- **JDK:** Mã nguồn dùng `Java 11`; Gradle Daemon Toolchain (`gradle/gradle-daemon-jvm.properties`) cấu hình `toolchainVersion = 25`.

### Các lệnh thực thi (từ thư mục gốc dự án)
*(Trên Windows, thay `./gradlew` bằng `gradlew.bat`)*

```bash
# 1. Biên dịch APK Debug (xuất ra app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# 2. Cài đặt trực tiếp lên Emulator hoặc thiết bị Android đang kết nối
./gradlew installDebug

# 3. Chạy toàn bộ Unit Test
./gradlew testDebugUnitTest

# 4. Chạy Android Lint kiểm tra chất lượng mã nguồn và tài nguyên
./gradlew lintDebug
```

Hoặc mở trực tiếp thư mục dự án trong Android Studio, chờ Gradle Sync hoàn tất và nhấn **Run (`app`)** trên thiết bị/Emulator API 36+.

---

## 4. Kiến trúc mã nguồn

Dự án tách bạch rõ ràng giữa **Dữ liệu (`model`, `data`)**, **Trạng thái (`state`)**, **Lớp vẽ Canvas (`view`)** và **Điều khiển giao diện (`MainActivity`, `ui`)**:

```text
app/src/
├── main/
│   ├── java/com/example/midterm_mobile/
│   │   ├── MainActivity.java                 # Khởi tạo Edge-to-Edge, insets, ViewModel và điều phối sự kiện
│   │   ├── model/
│   │   │   ├── MapPosition.java              # Thực thể ghế bất biến & hàm hit-testing hình học bo góc
│   │   │   ├── PositionStatus.java           # Enum trạng thái nền: FREE, BOOKED, LOCKED
│   │   │   └── StadiumZone.java              # Enum 4 phân khu, tiền tố mã ghế, giá vé & màu nhãn
│   │   ├── data/
│   │   │   └── StadiumMockData.java          # Sinh tất định 200 vị trí trong world space 600x520
│   │   ├── state/
│   │   │   ├── MapFilter.java                # Điều kiện tìm kiếm (query), phân khu (zone) và trạng thái
│   │   │   ├── MapUiState.java               # Snapshot trạng thái bất biến cho Canvas, Filter & Sheet
│   │   │   └── StadiumMapViewModel.java      # Nguồn trạng thái duy nhất (LiveData), tồn tại qua xoay màn hình
│   │   ├── view/
│   │   │   ├── StadiumMapView.java           # Custom View duy nhất nhận cảm ứng và điều phối vẽ Canvas
│   │   │   ├── MapViewport.java              # Chuyển đổi tọa độ Screen <-> World, zoom neo tâm & clamp biên
│   │   │   ├── StadiumMapPalette.java        # Bảng màu DayNight & Paint/Shader/RectF cấp phát sẵn
│   │   │   ├── StadiumArenaRenderer.java     # Vẽ khán đài, lối đi, 4 trụ đèn, mặt sân và nhãn phân khu
│   │   │   ├── StadiumSeatRenderer.java      # Vẽ 200 vị trí theo trạng thái/lọc & hit-testing ghế khớp lọc
│   │   │   └── MapCameraAnimator.java        # Animation mượt cho Reset View, Zoom nút bấm, Locate & Pulse
│   │   └── ui/
│   │       ├── FilterPanelController.java    # Thanh tìm kiếm, nhóm chip lọc đơn chọn, thanh trạng thái lọc
│   │       ├── SelectionSheetController.java # Expandable BottomSheet, tính chiều cao dọc/ngang & đồng bộ
│   │       └── StadiumUiHelper.java          # Dialog chú thích Legend, render danh sách ghế & empty state
│   └── res/
│       ├── layout/                           # Layout portrait + các partial <merge>/<include> dùng chung
│       ├── layout-land/                      # Layout ngang (landscape) cho bảng lọc nổi & sheet cạnh phải
│       └── values/ & values-night/           # Theme DayNight, colors, dimens, strings và styles dùng chung
└── test/java/com/example/midterm_mobile/
    ├── StadiumMapViewportTest.java           # Kiểm thử mock data 200 ghế, tọa độ viewport & hit-testing
    └── StadiumMapStateAndViewModelTest.java  # Kiểm thử bộ lọc, chọn/bỏ chọn, xóa & giữ trạng thái khi lọc
```

---

## 5. Cách tổ chức dữ liệu

- **Sinh dữ liệu tất định (`StadiumMockData.createPositions()`):**
  - Không dùng sinh ngẫu nhiên (`Random`), bảo đảm ID, tọa độ và trạng thái gốc của 200 ghế luôn ổn định qua mỗi lần khởi tạo lại hoặc xoay màn hình.
  - Không gian bản đồ cố định: `WORLD_WIDTH = 600f`, `WORLD_HEIGHT = 520f`; kích thước mỗi ghế: `POSITION_WIDTH = 15f`, `POSITION_HEIGHT = 13f`.
  - Tọa độ các ghế được rải đều theo độ dài cung trên đường cong siêu elip đồng tâm quanh tâm sân `(300, 260)` với 4 khán đài × 5 hàng × 10 vị trí.
  - Trạng thái gốc phân bổ tất định theo chỉ số ghế `n` (`0..49`): `n % 11 == 7` là `LOCKED`, `n % 4 == 3` là `BOOKED`, còn lại là `FREE`.
- **Tách dữ liệu gốc khỏi trạng thái chọn:** `MapPosition` chỉ lưu dữ liệu tĩnh (`id`, `shortNum`, `zone`, `x`, `y`, `width`, `height`, `baseStatus`, `price`). Tập ghế đang chọn nằm riêng trong `Set<String> selectedIds` của `StadiumMapViewModel`, nên khi bỏ chọn, ghế luôn khôi phục đúng `baseStatus` ban đầu và không làm biến đổi bất kỳ đối tượng nào khác.

---

## 6. Công thức chuyển đổi tọa độ (`MapViewport`)

`StadiumMapView.onDraw()` áp dụng phép biến đổi thứ tự `canvas.translate(offsetX, offsetY)` rồi `canvas.scale(scale, scale)`. Tương ứng, `MapViewport` thực hiện phép biến đổi tỷ lệ và tịnh tiến độc lập theo từng trục:

```text
// World -> Screen (vẽ lên màn hình)
screenX = worldX * scale + offsetX
screenY = worldY * scale + offsetY

// Screen -> World (nghịch đảo dùng cho chạm chọn và tính tâm zoom)
worldX  = (screenX - offsetX) / scale
worldY  = (screenY - offsetY) / scale
```

### Giới hạn tỷ lệ & Pinch-to-Zoom quanh tâm hai ngón `(focusX, focusY)`
- **Tỷ lệ tối thiểu (`minScale`):** Tự động tính vừa khung nhìn với lề an toàn:  
  `minScale = max(0.001f, min(max(1f, width - 18f) / 600f, max(1f, height - 20f) / 520f))`
- **Giới hạn Zoom:** `minScale <= scale <= minScale * 5f` (tương ứng `100%` đến `500%`).
- **Thu phóng giữ nguyên điểm neo:**
  1. Lấy tọa độ bản đồ dưới tâm hai ngón tay trước khi đổi tỷ lệ: `wx = worldX(focusX)`, `wy = worldY(focusY)`.
  2. Cập nhật `scale = clamp(scale * factor, minScale, minScale * 5f)`.
  3. Tính lại độ dịch chuyển để điểm `(wx, wy)` đứng yên tại `(focusX, focusY)`:  
     `offsetX = focusX - wx * scale`, `offsetY = focusY - wy * scale`, cộng thêm độ trượt tâm hai ngón nếu người dùng vừa pinch vừa di chuyển tay.
- **Giới hạn biên Pan (`clamp()`):**
  - Nếu nội dung nhỏ hơn hoặc bằng khung nhìn (`world * scale <= viewport`): căn giữa `(viewport - world * scale) / 2`.
  - Nếu nội dung lớn hơn khung nhìn: giới hạn `offset` trong `[viewport - world * scale, 0]` để sơ đồ không bị kéo trôi hoàn toàn ra khỏi màn hình.
- **Giữ mức phóng to khi thay đổi kích thước (`resize()`):** Khi thanh lọc mở rộng hoặc bàn phím xuất hiện làm đổi kích thước vùng bản đồ, `MapViewport.resize()` bảo toàn tỷ lệ `scale / minScale` và giữ nguyên điểm world ở tâm khung nhìn (nếu đang phóng to hơn `1.01x`).

---

## 7. Phương pháp Hit-testing

1. **Phân biệt Tap với Pan / Pinch:**  
   Trong `StadiumMapView.onTouchEvent()`, thao tác chỉ được xem là một cú chạm (**Tap**) tại `ACTION_UP` khi chỉ có một ngón tay (`!multiTouch`) và khoảng dịch chuyển từ điểm chạm ban đầu nhỏ hơn hoặc bằng `ViewConfiguration.getScaledTouchSlop()` (`!moved`). Sau khi xác nhận Tap, View gọi `performClick()` để bảo đảm khả năng trợ năng (Accessibility).
2. **Đổi sang tọa độ bản đồ (World Coordinates):**  
   Tọa độ chạm cục bộ `(event.getX(), event.getY())` của View được biến đổi ngược qua `viewport.worldX(...)` và `viewport.worldY(...)`.
3. **Kiểm tra khớp lọc & hình học bo góc (`StadiumSeatRenderer.findHitPosition` + `MapPosition.contains`):**
   - Bỏ qua các vị trí không khớp bộ lọc (`!uiState.matches(position)`), vì ghế bị làm mờ (`alpha = 40`) không được nhận chọn mới.
   - Kiểm tra điểm chạm nằm trong hộp giới hạn `[x, x + width] × [y, y + height]`, sau đó tính điểm gần nhất trên phần lõi thu vào theo bán kính bo góc `radius = min(3f, min(width, height) / 2f)` và kiểm tra `dx² + dy² <= radius² + 0.001f`. Cách tính này khớp chính xác với hình chữ nhật bo góc `drawRoundRect(..., 3f, 3f)` trên Canvas, kể cả ở vùng sát biên và vùng góc bo sau khi Pan/Zoom lớn.

---

## 8. Quản lý trạng thái & Đồng bộ hai chiều

- **Nguồn trạng thái duy nhất (`StadiumMapViewModel`):** Lưu danh sách ghế bất biến, tập chọn `LinkedHashSet<String> selectedIds` (giữ thứ tự chọn, chống trùng ID) và `MapFilter currentFilter`, phát hành snapshot bất biến `MapUiState` qua `LiveData`.
- **Đồng bộ hai chiều giữa Canvas và Bottom Sheet:**
  - Chạm ghế `FREE` trên `Canvas` → `viewModel.toggleSelection(id)` → `MapUiState` phát lại → `Canvas` đổi ghế sang màu xanh lá `✓`, thanh đếm ghế trống ở header và **Expandable Bottom Sheet** (tóm tắt số lượng, tổng tiền, danh sách ghế) cập nhật ngay lập tức.
  - Nhấn nút xóa từng mục hoặc **Bỏ hết** trong Bottom Sheet → `viewModel.removeSelection(id)` / `clearSelection()` → `Canvas` khôi phục ghế về trạng thái `FREE` ngay lập tức.
  - Chạm vào một dòng ghế trong Bottom Sheet → tính phần vùng bản đồ **không bị Sheet che khuất** (phía trên Sheet ở màn hình dọc; bên trái Sheet ở màn hình ngang) và gọi `StadiumMapView.locatePosition(...)` phóng mượt tới ghế kèm vòng sáng nhấp nháy (pulse).
- **Nhất quán khi Lọc, Reset View & Xoay màn hình:**
  - **Khi lọc / tìm kiếm:** Ghế không khớp bị làm mờ (`alpha = 40`), nhưng danh sách ghế đã chọn vẫn được bảo toàn; Bottom Sheet hiển thị thêm nhãn *"Ngoài lọc"* cho những ghế đang chọn không nằm trong kết quả lọc hiện tại. Khi không có vị trí khớp, hiện card thông báo rõ ràng kèm nút **Xóa bộ lọc**.
  - **Reset View:** Chỉ đưa `MapViewport` về góc nhìn vừa khít toàn sân bằng animation `280ms`, **không** tự ý xóa bộ lọc hay danh sách ghế đã chọn.
  - **Xoay màn hình:** `StadiumMapViewModel` giữ nguyên lựa chọn & bộ lọc; `BottomSheetBehavior` bật `SAVE_ALL` giữ trạng thái đóng/mở; `FilterPanelController` tắt `setSaveEnabled(false)` trên ô tìm kiếm & 8 chip để tránh Android khôi phục đè lên trạng thái chuẩn từ `ViewModel`.

---

## 9. Tối ưu hiệu năng

- **Một Canvas duy nhất:** Toàn bộ kiến trúc sân vận động và 200 ghế được vẽ trong `StadiumMapView.onDraw()`, không khởi tạo 200 `Button`/`View` riêng lẻ.
- **Tái sử dụng tài nguyên đồ họa (Zero Allocation trong `onDraw()`):** Tất cả đối tượng `Paint`, 4 `RadialGradient` cho trụ đèn, `RectF` (`tempRect`, `innerRect`), và chiều rộng nhãn phân khu đã đo sẵn đều nằm trong `StadiumMapPalette`, không khởi tạo lại đối tượng đồ họa trong mỗi khung hình vẽ.
- **Vẽ lại theo nhu cầu (On-demand Invalidation):** Chỉ gọi `invalidate()` khi `LiveData<MapUiState>` thay đổi, trong lúc người dùng kéo/zoom hoặc trong các frame của `ValueAnimator` (không chạy vòng lặp vẽ liên tục khi rảnh); các animator và callback bị hủy sạch trong `onDetachedFromWindow()`.
- **Semantic Zoom:** Ở mức thu phóng tổng quan, các ghế không vẽ chữ số nhỏ để tránh nhiễu mắt và giảm lệnh vẽ chữ; số ghế (`01`–`50`) chỉ vẽ khi phóng to từ `1.8 × minScale` trở lên.

---

## 10. Nhật ký sử dụng AI Agent

### Công cụ AI đã sử dụng
- **Google Antigravity (AI Coding Agent)** — hỗ trợ phân tích yêu cầu từ đề thi, đề xuất kiến trúc, sinh mã nguồn theo từng giai đoạn, viết kiểm thử đơn vị và rà soát lỗi biên dịch/Lint.

### Quá trình thực hiện theo từng giai đoạn

| Giai đoạn / Nhánh | Nhiệm vụ giao cho AI Agent | Phần mã nguồn liên quan | Sinh viên kiểm tra & điều chỉnh |
| --- | --- | --- | --- |
| **1. Thiết kế & Prototype** | Phân tích đề bài, đề xuất kiến trúc tách lớp và dựng prototype HTML đối chiếu bố cục sân vận động 200 vị trí. | `docs/ui-prototype/index.html` | Rà soát đúng yêu cầu một Canvas duy nhất cho app Android (chỉ dùng HTML làm bản mẫu trực quan, triển khai 100% bằng Custom View Java). |
| **2. Nền tảng dữ liệu & Canvas** (`feat/map-foundation`) | Tạo model bất biến, sinh tất định 200 vị trí theo đường cong khán đài và vẽ khung sân ban đầu. | `StadiumMockData.java`, `MapPosition.java`, `StadiumZone.java`, `PositionStatus.java`, `StadiumMapView.java` | Kiểm tra đủ 200 ID duy nhất (`VIP`, `STG`, `STD-A`, `STD-B`), phân biệt 4 trạng thái và kích thước bản đồ vừa màn hình mặc định. |
| **3. Tọa độ, Tương tác & Reset** (`feat/map-interactions`) | Cài đặt `MapViewport`, Pan giới hạn biên, Pinch-to-Zoom neo tâm, hit-testing bo góc và Reset View mượt. | `MapViewport.java`, `StadiumMapView.java`, `StadiumMapUnitTest` | Bổ sung unit test kiểm tra phép biến đổi thuận/nghịch, zoom neo tâm, giới hạn biên và hit-test sát mép + góc bo tròn. |
| **4. Chú thích & Bộ lọc** (`feat/map-filters`) | Thêm tìm kiếm mã ghế, chip lọc phân khu/trạng thái, làm mờ ghế không khớp và thanh trạng thái lọc. | `MapFilter.java`, `MapUiState.java`, `MainActivity.java`, XML layout | Xác minh chạm ghế bị làm mờ không nhận chọn nhầm và xóa lọc khôi phục đủ 200 vị trí mà vẫn giữ ghế đã chọn. |
| **5. Bottom Sheet 2 chiều** (`feat/selection-sheet`) | Xây dựng Expandable Bottom Sheet thu gọn/mở rộng, cuộn danh sách, xóa ghế và định vị trên bản đồ. | `MainActivity.java`, `StadiumMapViewModel.java`, `item_selected_seat.xml` | Kiểm tra đồng bộ hai chiều tức thời và tính lại vùng nhìn không bị Bottom Sheet che khuất khi định vị ghế. |
| **6. Giao diện DayNight, Landscape & Đánh bóng** (`fix/lifecycle-and-polish`, `feat/ui-redesign`, `feat/ui-polish`) | Thiết kế bố cục màn hình ngang (`layout-land`), bảng màu Sáng/Tối, hộp thoại chú thích đầy đủ, badge `%` zoom và hiệu ứng pulse. | `values/colors.xml`, `values-night/colors.xml`, `dialog_legend.xml`, `layout-land/activity_main.xml` | Phát hiện và xử lý các lỗi hiển thị/vòng đời thực tế (chi tiết bên dưới). |
| **7. Tái cấu trúc module 100–200 dòng** (`refactor/modularize-files`) | Tách các file lớn thành các module nhỏ gọn 100–200 dòng (`view/*`, `ui/*`, `<merge>` XML, `styles.xml`) và tách 2 file Unit Test. | `StadiumMapPalette`, `StadiumArenaRenderer`, `StadiumSeatRenderer`, `MapCameraAnimator`, `ui/*`, `styles.xml`, `StadiumMapViewportTest`, `StadiumMapStateAndViewModelTest` | Chạy `./gradlew testDebugUnitTest --rerun-tasks assembleDebug lintDebug` kiểm chứng 8/8 unit test pass và 0 lỗi/cảnh báo Lint mã nguồn. |

### Lỗi / hạn chế từ kết quả AI đề xuất & cách sinh viên đã kiểm tra, khắc phục

1. **Nội dung đáy Bottom Sheet bị che bởi thanh điều hướng hệ thống & icon mũi tên chevron sai hướng khi thu gọn:**  
   - *Vấn đề:* Khi bật Edge-to-Edge, phần đệm hệ thống chưa áp đúng lên `window_root` làm đáy danh sách trong Bottom Sheet bị sát/lẹm thanh điều hướng, đồng thời góc xoay chevron chưa đồng bộ với trạng thái `STATE_COLLAPSED` sau khôi phục.  
   - *Cách xử lý:* Cập nhật `WindowInsetsCompat` (system bars + cutout + IME) trên `window_root`, tính động `peekHeight` và margin đáy theo `sheetHeader.getBottom()`, và đồng bộ `ivSheetChevron.setRotation(...)` qua `syncSheetHeaderSemantics` trong cả `onStateChanged` lẫn `onSlide`.

2. **Bị đặt lại mức phóng to về `100%` khi thanh lọc ẩn/hiện hoặc bàn phím làm thay đổi kích thước View:**  
   - *Vấn đề:* Phiên bản đầu của `MapViewport.resize()` gán lại `scale = minScale` mỗi lần kích thước View thay đổi, khiến người dùng đang zoom vào ghế để xem số hoặc gõ ô tìm kiếm bị văng ra góc nhìn toàn sân.  
   - *Cách xử lý:* Sửa `MapViewport.resize()` lưu lại `zoomRatio = scale / minScale` và tọa độ tâm world trước khi tính `minScale` mới, giữ nguyên tỷ lệ zoom khi đang phóng to, đồng thời bổ sung test `viewport_resizePreservesZoomRatioWhenZoomedAndKeepsFitAtOverview` trong `StadiumMapViewportTest`.

3. **Lỗi liên kết tài nguyên AAPT2 và cảnh báo Android Lint khi gom thuộc tính XML vào `styles.xml`:**  
   - *Vấn đề:* Khi tách layout XML, các style đặt tên dạng `Widget.Midterm.*` thiếu `parent=""` khiến AAPT2 báo lỗi không tìm thấy style cha `Widget.Midterm`; ngoài ra việc chuyển `android:hint`, `android:importantForAutofill`, `android:contentDescription` vào style làm Android Lint báo cảnh báo `Autofill`, `LabelFor`, `ContentDescription`, và việc gọi `performClick()` trong hàm con làm Lint báo `ClickableViewAccessibility`.  
   - *Cách xử lý:* Kiểm tra báo cáo `lint-results-debug.sarif`, thêm `parent=""` cho các style độc lập, giữ nguyên thuộc tính trợ năng trực tiếp trên thẻ `<EditText>` / `<ImageButton>` trong XML và gọi `performClick()` trực tiếp trong `StadiumMapView.onTouchEvent()`, sau đó chạy lại Gradle xác nhận build sạch và 0 cảnh báo Lint mã nguồn/XML.
