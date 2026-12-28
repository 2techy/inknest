# Thiết lập InkNest

[English](../en/setup.md) · [Mục lục](README.md)

Cài đặt InkNest, kết nối nguồn đọc, cập nhật ứng dụng và khôi phục quyền truy cập thư mục.

Tải APK từ [bản phát hành mới nhất](https://github.com/2techy/inknest/releases/latest), hoặc [biên dịch từ mã nguồn](development.md). Mở InkNest và chọn **Thang xám** hoặc **Màu sắc**. Chọn **Bỏ qua thiết lập** để vào thẳng Trang chủ.

InkNest kiểm tra KOReader ở bước Đọc sách. Khi tìm thấy app, chọn thư mục dữ liệu để kết nối cả hai. Bạn có thể chỉ thêm thư mục sách, thiết lập phần đọc sách sau và hoàn tất với launcher hiện tại. Để quay lại, mở Cài đặt → Giới thiệu → Xem lại thiết lập.

## Kết nối KOReader

1. Cài riêng KOReader và mở một sách để tạo thư mục cài đặt.
2. Trong trình thiết lập, xem trạng thái KOReader. Trong Cài đặt → Đọc và dữ liệu, chọn KOReader nếu app có sẵn và chưa được chọn.
3. Chọn thư mục dữ liệu chứa `settings.reader.lua` hoặc `history.lua`.
4. Thêm một hoặc nhiều thư mục sách. Các thư mục con cũng được tính. Chạm vào thư mục rồi chọn **Chọn lại thư mục** để thay, hoặc **Bỏ thư mục** để gỡ khỏi InkNest. Không chấp nhận các thư mục gốc chồng lấn.
5. Làm mới. Thư viện gồm cả sách được nhận diện nhưng chưa từng mở; sách hiện tại/trạng thái lấy từ KOReader. Thống kê cần `settings/statistics.sqlite3`.

Chọn thư mục qua trình chọn của Android. Chỉ hỗ trợ bộ nhớ trong chính; không chọn cả gốc bộ nhớ để vượt qua lỗi quyền. Đường dẫn tùy cách cài đặt.

| Vấn đề hoặc thao tác | Kết quả / cách khôi phục |
| --- | --- |
| Mất quyền | Chọn lại đúng thư mục bị ảnh hưởng. |
| Một nguồn không làm mới được | Giữ sách đã lưu của nguồn đó; các nguồn khác vẫn cập nhật. |
| Làm mới thất bại | Giữ nội dung đã lưu và hiển thị lỗi. |
| Xóa bộ nhớ đệm đọc | Tạo lại dữ liệu đọc và bìa; giữ ghim và giao diện. |
| Ngắt kết nối | Xóa cấu hình/cache/quyền nguồn, không xóa sách hoặc dữ liệu KOReader. |

Thư viện gộp các thư mục sách; menu thư mục lọc một nguồn gốc. Làm mới quét mọi nguồn. Xem [Thư viện](library.md) và [Thống kê](statistics.md).

## Đọc sách và dùng trình khởi chạy

- Chạm hoặc nhấn giữ sách trong Thư viện để xem chi tiết, rồi dùng nút đọc để mở KOReader. Trang chủ mở trực tiếp sách hiện tại. Thiếu tệp, quyền hoặc trình xử lý sẽ báo lỗi; dữ liệu đọc cập nhật từ KOReader khi quay lại.
- Đặt ứng dụng Trang chủ mặc định tại Cài đặt → Trình khởi chạy. Để đổi lại, vào Cài đặt Android → Ứng dụng → Ứng dụng mặc định → Ứng dụng Trang chủ; tên mục tùy firmware. HOME về Trang chủ InkNest khi ứng dụng giữ vai trò này. Ứng dụng/ghim dùng được khi chưa có nguồn đọc.
- Trong Ứng dụng, chạm để mở hoặc nhấn giữ để quản lý ghim trên Trang chủ, mở **Thông tin ứng dụng** trong Cài đặt Android hoặc chọn **Ẩn ứng dụng**. Ứng dụng đã ghim xuất hiện trước theo thứ tự trên Trang chủ. Tìm kiếm theo tên hoặc tên gói trong các ứng dụng đang hiển thị.
- Trong **Tùy chọn ứng dụng**, vào **Bố cục** để chọn **Lưới** hoặc **Danh sách**, vào **Sắp xếp theo** để chọn thứ tự theo tên hoặc ngày cài đặt, hoặc mở **Ứng dụng đã ẩn**. Kết quả tìm kiếm cũng dùng thứ tự đã chọn.
- **Cài đặt InkNest** xuất hiện trong Ứng dụng và mở phần cài đặt trình khởi chạy. Bạn có thể ghim mục này lên Trang chủ, đổi biểu tượng hoặc ẩn. Nút Cài đặt trên Trang chủ luôn dùng được.
- Trong **Cài đặt → Ứng dụng đã ẩn**, chọn ứng dụng từ danh sách bên dưới để ẩn hoặc chạm biểu tượng trong lưới để hiện lại. Khi ẩn, InkNest ẩn tất cả biểu tượng và bỏ mọi ghim của ứng dụng đó. Bạn có thể ghim lại sau khi hiện ứng dụng. Cập nhật giữ trạng thái ẩn. Gỡ rồi cài lại sẽ hiện ứng dụng.
- Mục **Truy cập nhanh** trên Trang chủ hiển thị tối đa bốn ứng dụng đã ghim trong một hàng. Nút **Xem tất cả** cạnh tiêu đề mở màn Ứng dụng để xem toàn bộ ghim.
- **Thang xám** dùng điều khiển trung tính và chuyển biểu tượng ứng dụng, bìa sách sang thang xám. **Màu sắc** thêm điểm nhấn xanh mực và giữ màu gốc của biểu tượng và bìa sách. Cả hai dùng chuyển trạng thái tĩnh. Cài mới mặc định dùng Thang xám. Lựa chọn E-Ink và Tiêu chuẩn đã lưu lần lượt chuyển thành Thang xám và Màu sắc. Xem trước hai chế độ khi thiết lập hoặc tại Cài đặt → Giao diện → Chế độ hiển thị. Giao diện cũng có các tùy chọn Trang chủ, gồm thống kê nhanh, nhịp đọc và ghim; ẩn ghim không xóa ghim. Cỡ chữ theo Android; firmware quản lý làm mới màn hình.

## Biểu tượng ứng dụng

Mở Cài đặt → Giao diện → **Biểu tượng và bố cục** để xem trước thay đổi với các ứng dụng đã cài.

- **Biểu tượng** cho phép chọn gói đã cài hoặc **Mặc định hệ thống**, kiểu, hình dạng và kích thước. Hình dạng đã chọn áp dụng cho biểu tượng hệ thống, biểu tượng trong gói và biểu tượng tùy chỉnh. Kiểu **Gốc** đặt ảnh trong suốt trên nền tương phản. Kiểu **Viền** dùng đường viền thay cho nền. Chọn **Mặc định hệ thống** để giữ hình dạng gốc.
- **Bố cục** điều chỉnh số cột và khoảng cách. Khi không đủ chỗ, InkNest tạm thời hiển thị ít cột hơn.
- **Nhãn** cho phép ẩn hoặc hiện tên ứng dụng, chọn cỡ chữ, số dòng và độ đậm. Chế độ danh sách luôn hiện tên ứng dụng.

Nhấn **Đặt lại** trên thanh tiêu đề rồi chọn **Đặt lại thẻ này** hoặc **Đặt lại tất cả thẻ**. Cả hai đều giữ các biểu tượng đã chọn thủ công. **Áp dụng** lưu cấu hình đang xem trước. **Hủy** bỏ thay đổi.

Để đổi biểu tượng cho một ứng dụng, mở Cài đặt → Giao diện → **Tùy chỉnh biểu tượng**. Tìm theo tên ứng dụng hoặc tên gói trong **Tất cả**. Khi đang dùng một gói biểu tượng, chọn **Còn thiếu** để tìm các ứng dụng đang hiển thị mà chưa có biểu tượng phù hợp hoặc tùy chỉnh. Bạn cũng có thể nhấn giữ ứng dụng trong màn Ứng dụng rồi chọn **Đổi biểu tượng**, hoặc nhấn giữ ứng dụng đã ghim trên Trang chủ. Chọn biểu tượng từ bất kỳ gói nào đã cài rồi chạm **Áp dụng**.

Gói lớn được tải theo từng đợt. Bạn có thể áp dụng ngay biểu tượng đã hiển thị. Kết quả tìm kiếm được bổ sung khi có thêm biểu tượng. InkNest lưu tạm danh sách tên đã kiểm tra trên máy và tạo lại danh sách khi gói thay đổi.

**Tùy chỉnh** liệt kê các lựa chọn thủ công hợp lệ cho những ứng dụng đang hiển thị. **Đặt lại** trong trình chọn khôi phục lựa chọn tự động cho một ứng dụng. **Đặt lại biểu tượng tùy chỉnh** xóa mọi lựa chọn thủ công của gói đang dùng sau khi bạn xác nhận. Khi đổi gói và đã có biểu tượng tùy chỉnh, **Bù biểu tượng còn thiếu** (mặc định) chỉ dùng lại lựa chọn trước cho ứng dụng chưa khớp. **Giữ mọi biểu tượng tùy chỉnh** ưu tiên lựa chọn trước. **Chỉ dùng gói mới** bỏ qua lựa chọn trước. Mỗi gói vẫn giữ tùy chỉnh riêng. **Hủy** quay lại danh sách gói. **Tiếp tục** để xem trước và **Áp dụng** để lưu. InkNest ưu tiên biểu tượng đã chọn thủ công, sau đó đến biểu tượng khớp tự động và cuối cùng là biểu tượng gốc. Khi gỡ một gói, các lựa chọn đã lưu vẫn được giữ lại.

InkNest hỗ trợ ngoại tuyến các biểu tượng tĩnh từ gói tương thích định dạng ADW/Nova. Nếu gói thiếu danh sách cho trình chọn, chỉ các tên trong dữ liệu ánh xạ mới có sẵn.

## Cập nhật ứng dụng

Mở Cài đặt → Giới thiệu → Cập nhật ứng dụng để xem kết quả đã lưu gần nhất. Mặc định, InkNest tắt kiểm tra tự động. Khi nâng cấp, ứng dụng giữ tùy chọn đã lưu. Trong bản phát hành, bật **Tự kiểm tra cập nhật** để kiểm tra tối đa một lần mỗi 24 giờ khi InkNest đang mở. Kiểm tra và tải bản cập nhật cần mạng. Các tính năng đọc và trình khởi chạy vẫn hoạt động ngoại tuyến.

1. Chọn **Kiểm tra cập nhật**, rồi **Tải bản cập nhật** khi có. Chọn **Tải APK** để tải trực tiếp từ GitHub và bỏ qua các bước kiểm tra của IzzyOnDroid, hoặc **Hủy** để cập nhật qua kho ứng dụng. Mở **Có gì mới** để đọc ghi chú. Liên kết mở trong trình duyệt.
2. Giữ InkNest mở đến khi chuẩn bị xong. Rời ứng dụng hủy lượt tải dở; nút **Hủy** cũng dừng tải.
3. Chọn **Cài đặt bản cập nhật**. Nếu Android yêu cầu quyền cài từ InkNest, cấp quyền, quay lại và chọn Cài đặt lần nữa. Xác nhận trong trình cài Android.

APK hoàn tất được giữ khi hủy cài và xác minh lại trước khi thử tiếp. Checksum, package, phiên bản, Android và chữ ký phải hợp lệ. Lỗi mạng giữ kết quả/thời điểm kiểm tra trước đó. Liên kết GitHub mở trang phát hành. Xem [phát triển](development.md) để thử trên bản dựng cục bộ.

## Ngôn ngữ ứng dụng

Cài đặt → Giao diện → Ngôn ngữ có Theo hệ thống, English và Tiếng Việt. Ngôn ngữ hệ thống chưa hỗ trợ sẽ dùng tiếng Anh. Cả hai có sẵn ngoại tuyến; Android 13+ cũng cho chọn trong cài đặt ngôn ngữ ứng dụng của hệ thống.

Đổi ngôn ngữ giữ trang Cài đặt hiện tại và đóng popup. Ngày/số theo locale giao diện; không đổi múi giờ, ngày đọc hoặc cách tính chuỗi. Thông tin sách, tên ứng dụng ngoài và giấy phép giữ theo nguồn. Xem [kiến trúc](architecture.md) về lưu locale và chẩn đoán debug.
