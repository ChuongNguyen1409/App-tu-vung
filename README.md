# Từ vựng – App học từ vựng tiếng Anh (Android)

App cá nhân, tối giản, để học từ vựng tiếng Anh theo phương pháp lặp lại ngắt quãng (spaced repetition).

## Tính năng

- **5.349 mục từ**: Oxford 3000 (A1–B2) và Oxford 5000 (B2–C1), kèm nghĩa tiếng Việt, loại từ và cấp độ.
- **Học từ mới**: hiện nghĩa tiếng Việt, gõ từ tiếng Anh. Thứ tự ngẫu nhiên, học không giới hạn.
- **Ôn tập theo đường cong quên lãng**: 6 cấp, ôn lại sau 1 → 3 → 7 → 14 → 30 → 60 ngày. Đúng thì lên cấp, sai thì về Cấp 1.
- **Chấm đáp án**: không phân biệt hoa/thường. Cho phép sai 1 ký tự với từ từ 4 chữ cái trở lên. Tự bỏ dấu nếu lỡ gõ bằng bộ gõ Telex.
- **Gõ lại khi sai**: phải gõ đúng đáp án mới qua được câu tiếp theo.
- **Câu ví dụ**: mỗi từ có một câu ví dụ kèm bản dịch tiếng Việt, từ đang học được in đậm.
- **Phát âm**: hai nút loa, một nút đọc từ và một nút đọc câu ví dụ. Dùng giọng đọc có sẵn của Android, chạy không cần mạng.
- **Luyện phát âm**: đọc từ hoặc câu ví dụ, app chấm điểm theo nhận dạng giọng nói của Android và tô màu từng từ.
- **Tin hôm nay**: đọc tin Công nghệ (The Conversation, Global Voices, NASA) và Xe đạp (Cyclingnews, The Inner Ring) qua RSS, chia thành từng đoạn 2–3 câu để nghe mẫu, đọc to và chấm điểm. Chạm vào từ để tra trong danh sách Oxford và đưa vào ôn hôm nay, hoặc tự thêm từ mới kèm nghĩa.
- **Sao lưu**: xuất và nhập tiến độ học (kèm từ tự thêm) ra file JSON.

## Build

Yêu cầu: Android Studio và JDK 17 trở lên.

1. Mở thư mục dự án trong Android Studio.
2. **Build → Select Build Variant → release**.
3. **Build → Build APK(s)**. File APK nằm ở `app/build/outputs/apk/release/app-release.apk`.

Bản release được ký bằng khóa debug của máy build, nên cài đè được lên bản cũ mà vẫn giữ tiến độ.

## Cấu trúc

| File | Nội dung |
|---|---|
| `app/src/main/assets/words.json` | Dữ liệu từ vựng: id, đáp án, loại từ, nghĩa, cấp độ, câu ví dụ và bản dịch |
| `Model.kt` | Lịch ôn tập (`Srs`) và chấm đáp án (`Grader`) |
| `Repo.kt` | Đọc dữ liệu, lưu tiến độ và cài đặt |
| `AppVm.kt` | Logic phiên học/ôn, phát âm, sao lưu |
| `MainActivity.kt` | Giao diện Jetpack Compose |

Công nghệ: Kotlin 2.0, Jetpack Compose (Material 3), minSdk 26, targetSdk 35.

## Nguồn dữ liệu

Danh sách từ lấy từ Oxford 3000 và Oxford 5000. Một phần nghĩa tiếng Việt lấy từ tài liệu tổng hợp. Câu ví dụ do AI viết.
