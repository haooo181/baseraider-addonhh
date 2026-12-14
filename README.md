# BaseRaider Addon (Auto-Build via GitHub Actions)

Gói này đã gắn sẵn workflow `.github/workflows/build.yml` để GitHub tự động biên dịch ra file `.jar` cho **Minecraft 1.21.11 + Meteor Client** mà bạn không cần cài Java hay Gradle trên máy.

## Cách lấy file `.jar` về bỏ vào thư mục `mods`
1. Tạo 1 repository mới trên GitHub (ví dụ `baseraider-addon`), giải nén file ZIP này và đẩy toàn bộ nội dung bên trong thư mục `BaseRaider-GitHub` lên repo đó.
2. Vào tab **Actions** trên GitHub repo -> chọn workflow **Build BaseRaider Addon JAR** (nó cũng tự chạy ngay khi bạn push code lên).
3. Chờ workflow chạy xong (dấu tích xanh), bấm vào lần chạy đó -> cuộn xuống mục **Artifacts** -> tải **`baseraider-addon-jar.zip`**.
4. Giải nén `baseraider-addon-jar.zip` để lấy file `.jar` bên trong, rồi copy file `.jar` đó vào thư mục `mods/` của Minecraft Fabric `1.21.11`.
