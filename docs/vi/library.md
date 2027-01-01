# Thư viện

[English](../en/library.md) · [Mục lục](README.md)

Duyệt sách được nhận diện trong các thư mục sách đã chọn, gồm thư mục con và sách chưa mở bằng KOReader. Lịch sử bổ sung trạng thái/tiến độ, không quyết định danh sách sách.

## Màn hình và thao tác

- Tìm tên sách/tác giả/bộ sách đã biết, không phân biệt hoa thường. Lọc trạng thái đọc; menu thêm có chế độ duyệt, thư mục nguồn, lưới/danh sách, sắp xếp và làm mới.
- Mặc định xếp lần đọc gần nhất trước; có tên A–Z, tiến độ giảm dần và thứ tự trong bộ. Giá trị chưa biết đứng sau; khi bằng nhau giữ thứ tự thư mục/định danh ổn định. Trạng thái lấy từ KOReader: 100% không tự thành Đã đọc, không có lịch sử chưa đủ kết luận Chưa đọc.
- Chọn thư mục lọc các nguồn gốc đã cấu hình, không duyệt thư mục con. Làm mới quét mọi nguồn. Nguồn không truy cập được giữ bản chụp cũ, nguồn khác vẫn cập nhật.
- Từ khóa, bộ lọc, thứ tự, bố cục và vị trí cuộn được khôi phục khi quay lại. Trạng thái nhập giữ cục bộ để lọc nền không đảo ký tự; bỏ nội dung IME gửi muộn sau khi đóng tìm kiếm.
- Chạm hoặc nhấn giữ sách để xem chi tiết. Back giữ kệ; quay lại từ KOReader giữ chi tiết. HOME đóng chi tiết và hủy mở sách đang chờ. Chi tiết ẩn điều hướng chính/vuốt tab.

## Duyệt bộ sách

Thêm → Duyệt thư viện → Bộ sách hiển thị một nhóm cho mỗi bộ và nhóm Không có bộ sách nếu thiếu metadata. Thêm → Bố cục chuyển giữa lưới bìa và danh sách tên/số sách. Thẻ lưới xem trước tối đa ba sách theo thứ tự trong bộ, dùng bìa đã lưu hoặc hình thay thế, kèm tên bộ và số sách sau khi lọc. Chọn một bộ để xem từng sách theo thứ tự số, kể cả số thập phân như 0.5. Sách thiếu thứ tự nằm sau sách có thứ tự; các giá trị bằng nhau được sắp theo tên A–Z. Có thể đổi thứ tự trong menu sắp xếp. Trong kệ bộ sách, thẻ sách hiển thị số tập nếu có. Ở các màn hình khác, thẻ hiển thị thêm tên bộ.

Tên bộ chuẩn hóa khoảng trắng và chữ hoa/thường nhưng giữ dấu. Tìm kiếm, trạng thái đọc và thư mục nguồn được lọc trước khi đếm sách. Lựa chọn được khôi phục khi quay lại; Back đóng tìm kiếm trước rồi trở về danh sách bộ. EPUB hỗ trợ `calibre:series`/`calibre:series_index` và EPUB 3 `belongs-to-collection` với `collection-type=series`, `group-position`. Bộ EPUB 3 hợp lệ đầu tiên được ưu tiên. Vị trí thiếu hoặc không hợp lệ được giữ là chưa biết. Các định dạng khác hoặc EPUB thiếu metadata thuộc Không có bộ sách; không suy đoán từ tên tệp. Tệp, tiêu đề và tiến độ KOReader không bị thay đổi.

## Duyệt theo tác giả

Menu thêm → Duyệt thư viện đổi giữa Tất cả sách, Tác giả và Bộ sách. Danh sách tác giả hiện tên/số sách, chọn để mở kệ. Tìm kiếm/lọc trạng thái áp dụng trước khi đếm; sắp xếp áp dụng trong kệ. Danh sách tác giả ẩn bố cục/sắp xếp dành cho sách.

Tên được chuẩn hóa khoảng trắng/hoa thường, không bỏ dấu, tách chuỗi tác giả hay đoán từ tên tệp. Sách thiếu tác giả nằm cuối dưới Không rõ tác giả. DataStore lưu chế độ duyệt, bố cục lưới/danh sách, thứ tự sắp xếp và kệ tác giả/bộ sách đã chọn qua các lần mở lại và chuyển ứng dụng. Tìm kiếm tạm thời từ Home không thay thế lựa chọn đã lưu. Lỗi đọc/ghi tùy chọn được hiển thị; hãy chọn lại chế độ sau khi khắc phục lỗi lưu trữ. Back đóng tìm kiếm trước rồi từ kệ về danh sách tác giả. Duyệt cache không quét nguồn.

## Chi tiết sách

Nút đọc mở tài liệu gốc qua [luồng mở dùng chung](reading-cache.md). Sách mất hoặc nguồn không truy cập được có trạng thái riêng.

- Đọc gần nhất hiển thị dưới tiến độ khi có dữ liệu; lịch sử không có phần tóm tắt ngày đọc đầu/cuối. Nút đọc dạng fill nằm dưới hero, rộng toàn hàng. Sách thiếu tiến độ dùng bìa gọn hơn; thống kê chưa khớp hiển thị thông báo trống, chỉ có Thử lại khi gặp lỗi.
- Mô tả sách làm sạch thành văn bản, giữ đoạn và giới hạn 32 KiB. Mở rộng tại chỗ từ bốn dòng; thiếu mô tả không chừa khoảng trống.
- Thống kê có tổng thời gian, số trang ghi nhận và số ngày đọc. Lịch sử hiển thị tổng ngày mới nhất trước, năm ngày mỗi trang với nút Trước/Sau; thông tin tệp có định dạng, đường dẫn và khả năng truy cập.
- Trạng thái mô tả/mục mở rộng và trang lịch sử được khôi phục theo định danh sách.

Thống kê ghép ID KOReader đã nhập bằng partialMD5 tương thích trong đúng nguồn, không ghép tên sách/tác giả. Chỉ lấy mẫu sách đang chọn, tối đa 12 KiB, không sao chép cả tệp. Provider không seek được thì chưa liên kết. Cache checksum vẫn kiểm tra quyền, phạm vi và fingerprint; xóa cache ngăn tác vụ chờ tạo lại hàng đã xóa. Nhiều ID khớp giữ [quy tắc đếm book/ngày/layout](statistics.md). Thống kê không khả dụng khác lịch sử rỗng thành công.

## Luồng dữ liệu

| Phần mở rộng được nhận diện | Thông tin sách và bìa |
| --- | --- |
| `epub` | Tên, tác giả đầu tiên, bộ sách/vị trí và bìa raster được hỗ trợ, nếu có. |
| `pdf` | Tên tệp và ảnh trang đầu; tệp có mật khẩu dùng bìa mặc định. |
| `fb2` | Tên, tác giả đầu tiên, annotation dạng văn bản và bìa raster được tham chiếu. |
| `cbz` | Title/Writer/Summary từ ComicInfo nếu có; FrontCover hoặc ảnh đầu theo thứ tự tự nhiên. |
| `mobi`, `azw3` | KF7/KF8 không mã hóa, gồm tệp hybrid: tên, tác giả đầu tiên, mô tả và bìa/thumbnail nhúng. |
| `djvu`, `djv`, `azw`, `txt`, `cbr`, `rtf`, `doc`, `docx`, `html`, `htm`, `chm`, `pdb` | Tên tệp và bìa mặc định. |

Nhận diện cho phép liệt kê; mở vẫn cần trình xử lý KOReader tương thích. Thiếu tác giả/tiến độ giữ chưa xác định và không hiện trên kệ.

`SafBookCatalogDataSource` liệt kê cây bộ nhớ chính đã cấp quyền qua ContentResolver, kiểm tra phạm vi, bỏ thư mục ẩn/sidecar, tránh duyệt lặp và hỗ trợ hủy. Giới hạn độ sâu 64 và 100.000 mục. Không quét ngoài nguồn hoặc yêu cầu quyền bộ nhớ diện rộng.

`SafLibraryRepository` dùng tác vụ quét cấp ứng dụng, phân vùng Room theo nguồn/cây sách. Liệt kê đầy đủ thay danh sách trong giao dịch; lỗi giữ danh mục cũ. Metadata sách dùng lại fingerprint đã biết, kiểm tra hủy trước từng sách và được ghi theo lô 16 sách, gồm cả lô cuối chưa đầy. URI đã xác thực vẫn kiểm tra quyền/phạm vi trước khi đọc trực tiếp. Danh mục hoàn tất giữ qua khởi động; tác vụ gián đoạn tiếp tục.

Thiết lập đầu, đổi thư mục và xóa cache kích hoạt lập danh mục; làm mới thủ công phát hiện tệp thêm/xóa. Đổi tab/đồng hồ không quét. Đổi nguồn hủy tác vụ cũ; theo dõi/ghi kiểm tra thư mục hiện hành. Xóa cache đọc xóa danh mục/bìa và tạo lại nguồn đang dùng. Xem [cache/lưu trữ](reading-cache.md), [giới hạn parser](koreader-integration.md) và [token thiết kế](design-system.md).
