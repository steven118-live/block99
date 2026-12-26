# 方塊極速99（Block Rush 99）

Android Jetpack Compose 經典俄羅斯方塊遊戲（支援 99 關加速曲線、動態配樂音效、過關模式／單一關卡模式、加分模式、全程存檔續玩與本機排行榜）。

## 使用 GitHub Actions 自動編譯 Release APK

專案已內建 `.github/workflows/build-release-apk.yml`，推送到 GitHub 後會自動產出可安裝的 **`.apk`** 檔案。

### 1. 下載 APK
- 推送到 `main` / `master` 或在 GitHub 頁面進入 **Actions → Build Release APK → Run workflow**，建置完成後可在 **Artifacts** 下載 `NeonBlocks99-release-apk`（內含 `app-release.apk`）。
- 推送版本標籤（例如 `git tag v1.0.0 && git push origin v1.0.0`），會自動建立 **GitHub Release** 並附上 `app-release.apk`。

### 2. 設定正式簽章金鑰（建議）
若未設定 Secrets，GitHub Actions 仍會自動產生「臨時金鑰」簽章出可安裝的 `app-release.apk`。  
若希望未來新版本可以直接覆蓋更新、保留本機紀錄，請先建立正式金鑰（alias 必須為 `upload`）：

```bash
keytool -genkeypair -v \
  -keystore my-upload-key.jks \
  -alias upload \
  -keyalg RSA \
  -keysize 2048 \
  -validity 10000
```

將金鑰轉為 Base64：

- **macOS / Linux**：
  ```bash
  base64 -w 0 my-upload-key.jks
  ```
  （macOS 若無 `-w` 參數請改用 `base64 -i my-upload-key.jks | tr -d '\n'`）
- **Windows (PowerShell)**：
  ```powershell
  [Convert]::ToBase64String([IO.File]::ReadAllBytes("my-upload-key.jks"))
  ```

再到 GitHub Repository 的 **Settings → Secrets and variables → Actions** 新增以下 3 個 Secrets：

| Secret 名稱 | 說明 |
| --- | --- |
| `KEYSTORE_BASE64` | 上一步產出的 Base64 字串 |
| `STORE_PASSWORD` | 金鑰庫密碼 |
| `KEY_PASSWORD` | 金鑰（`upload`）密碼 |

> ⚠️ `*.jks` / `*.keystore` 已加入 `.gitignore`，請勿將金鑰檔直接上傳到 GitHub。

## 本機手動編譯 APK

### 編譯 Debug APK（快速測試）
```bash
./gradlew :app:assembleDebug
```
輸出位置：`app/build/outputs/apk/debug/app-debug.apk`

### 編譯 Signed Release APK（正式安裝包）
```bash
export KEYSTORE_PATH="$(pwd)/my-upload-key.jks"
export STORE_PASSWORD="你的金鑰庫密碼"
export KEY_PASSWORD="你的金鑰密碼"
./gradlew :app:assembleRelease
```
輸出位置：`app/build/outputs/apk/release/app-release.apk`
