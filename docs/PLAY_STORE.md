# Florsent Google Play 上架資料包

這份文件整理上架 Google Play 需要填寫和準備的內容，對應版本 0.12.0（versionCode 21）。商店文字可以直接貼進 Play Console，表單答案附上理由，審核人員或之後接手的人才知道為什麼這樣填。

- 套件名稱：`app.florsent`（上架後不能再改）
- 介面語言：繁體中文、英文（跟隨系統，或在 App 內「設定 > 進階 > 語言 / Language」切換；Android 13 以上也可在系統的「App 語言」設定）
- 權限：沒有網路權限，只有無障礙服務（只讀取前景 App 名稱）與選用的零打擾存取權
- 隱私權政策：[PRIVACY.md](../PRIVACY.md)，上架前要先發布成公開網址

## 目錄

- [商店介紹](#商店介紹)
- [資料安全表單](#資料安全表單)
- [其他 App 內容聲明](#其他-app-內容聲明)
- [無障礙服務 API 聲明](#無障礙服務-api-聲明)
- [審核示範影片分鏡](#審核示範影片分鏡)
- [上架素材清單](#上架素材清單)
- [版本說明](#版本說明)
- [送審前檢查](#送審前檢查)

## 商店介紹

### 繁體中文（zh-TW，預設語言）

**App 名稱**（上限 30 字）

```
Florsent：溫柔地放下手機
```

**簡短說明**（上限 80 字）

```
不封鎖任何 App。滑太久時畫面慢慢變淡，陪你深呼吸，再回到生活。
```

**完整說明**（上限 4000 字）

```
Florsent 不封鎖任何 App，只在你滑太久的時候，溫柔地提醒你。

很多人都試過限制使用時間的 App。時間一到 App 被鎖住，我們做的第一件事通常是找方法解鎖。Florsent 換了一種方式：當畫面慢慢失去顏色，滑動就沒那麼吸引人；這時有人輕聲問你要不要休息一下，停下來會容易許多。要不要停，永遠由你決定。

■ 溫柔漸進提醒
設定每次能在社群 App 上待多久、一天總共多久。用超過時，畫面會在幾分鐘內慢慢變淡，下方浮出一句「停下來深呼吸一下？」。不想停也沒關係，按一下 ✕，提醒會晚一點再出現。也可以打開柔和雨聲，畫面變淡時遠遠的雨聲會慢慢浮現，正在看的影片只會暫時變小聲，不會被暫停。

■ 沉浸呼吸練習
點一下提醒，直接進入呼吸練習。畫面中央的蓮花吸氣時展開、吐氣時收合，跟著它就好。有四種節奏可以選：等長呼吸、盒式呼吸、4-7-8 放鬆呼吸、共振呼吸。換階段時手機會輕輕震動，也可以打開溫暖的頌缽長音。

■ 回到生活當下
練習結束後，Florsent 留給你一句簡單的話，例如「放下手機，去倒杯水，慢慢喝完」。按下「回到生活」，螢幕會關掉，讓你真的放下手機，接下來一段時間不再提醒你。不想關螢幕，可以在設定中關閉。

■ 睡前，慢慢放下手機
Florsent 會先觀察一週，看你晚上通常幾點放下手機。看得出規律時，問你一次要不要在那之前提醒你。答應之後時間就固定下來。睡前的提醒會換成「該準備休息了嗎？」，並帶你做 4-7-8 放鬆呼吸。呼吸完會安靜 30 分鐘。作息不規律，也可以自己選時間，或者不用。

■ 看看最近的自己
今天、近 7 天、最常用的 App，還有一兩句話說說你最近的樣子，例如「這週比上週少滑了 1 小時」。沒有評分，也沒有排名。

■ 繁體中文與英文
介面完整支援繁體中文與英文，預設跟隨手機語言，也可以在 App 內隨時切換。

■ 隱私
・沒有網路權限，資料不會離開你的手機
・不讀取畫面內容，不記錄你輸入的文字
・使用紀錄需要你同意才會保存，只留 30 天，隨時可以一鍵清除
・沒有廣告，沒有追蹤工具，不需要註冊帳號

■ 需要的權限
Florsent 透過無障礙服務知道你正在用哪個 App，用來計時、顯示淡化效果和提醒。它只讀取前景 App 的名稱，不讀取畫面內容。唯一會做的系統動作，是在你按下「回到生活」時關掉螢幕。開啟前，App 會先完整說明用途，由你決定。

■ 進階選項（都是選用）
・Android 15 以上：畫面淡到底時，透過系統的「模式」整個變成黑白，不影響通知和鈴聲
・安裝 Shizuku 的使用者：只讓正在用的 App 從彩色慢慢褪成黑白

呼吸練習是幫助放鬆的小習慣，不能取代醫療或專業的心理照護。練習時如果頭暈或不舒服，請停下來，恢復平常的呼吸。
```

### English（en-US）

**App name** (30 characters max)

```
Florsent: Put the Phone Down
```

**Short description** (80 characters max)

```
No blocking. When you scroll too long, the screen softly fades and you breathe.
```

**Full description** (4000 characters max)

```
Florsent never blocks an app. It only reminds you, gently, when you have been scrolling for too long.

Most of us have tried screen-time apps that lock things when the time is up, and the first thing we do is look for a way around them. Florsent tries something softer: as the screen slowly loses its colour, scrolling feels less compelling, and a quiet question asks whether you would like a short break. Stopping is always your choice.

■ Gentle, gradual reminders
Choose how long a session in social apps can be and how much time you want in a day. Past that, the screen fades over a few minutes and a small prompt appears: "Pause for a deep breath?" Not now? Tap ✕ and it will ask again later. Optionally, soft distant rain rises with the fade; whatever you are watching is only turned down, never paused.

■ A calm breathing break
Tap the prompt to start breathing right away. A lotus opens as you breathe in and closes as you breathe out. Pick from four rhythms: equal breathing, box breathing, 4-7-8 relaxation and resonance breathing. Soft haptics mark each phase, and an optional warm singing-bowl drone plays in the background.

■ Back to the present
Afterwards Florsent leaves you with one simple suggestion, such as "Put the phone down, pour a glass of water and drink it slowly." Tap "Back to life" and the screen turns off so you can really put the phone down (you can turn this off in Settings), with a quiet period before any further reminder.

■ Winding down at night
For the first week Florsent observes when you usually put the phone down at night. Once a pattern is clear, it asks once whether you would like a reminder before that time; if you agree, the time stays fixed. Bedtime reminders ask "Time to wind down?" and lead into 4-7-8 breathing, followed by 30 quiet minutes. Irregular schedule? Pick your own time, or skip it.

■ A look at your recent days
Today, the last seven days and your most used apps, with a sentence or two about how things are going, such as "1 h less scrolling than last week." No scores, no rankings.

■ Privacy
• No internet permission: your data never leaves your phone
• Does not read screen content or anything you type
• Usage history is kept only with your consent, for 30 days, and can be cleared at any time
• No ads, no trackers, no account

■ Permissions
Florsent uses an accessibility service only to know which app is in the foreground, so it can count time, fade the screen and show reminders. It does not read screen content. Its only system action is turning the screen off when you tap "Back to life". Before you turn it on, the app explains exactly what it does and lets you decide.

■ Optional extras
• Android 15 and later: turn the screen fully grayscale at the end of a fade through the system's Modes, without affecting notifications or calls
• For Shizuku users: fade only the app you are using from colour to grayscale

■ English and Traditional Chinese
Every screen is fully available in English and Traditional Chinese. Florsent follows your phone's language, and you can switch in the app at any time.

Breathing exercises are a simple relaxation habit and are not a substitute for medical or professional mental-health care. If you feel dizzy or unwell, stop and breathe normally.
```

### 分類與聯絡資訊

| 欄位 | 建議 |
|---|---|
| App 類別 | 健康與健身（Health & Fitness），也可以選生活風格（Lifestyle） |
| 標記 | 數位健康、正念、呼吸、睡眠 |
| 聯絡電子郵件 | 需要開發者自己填一個公開的信箱（必填，會顯示在商店頁面） |
| 網站 | GitHub 專案頁 |
| 隱私權政策網址 | PRIVACY.md 的公開網址（GitHub Pages 或公開 repo 的檔案連結） |

## 資料安全表單

Play Console 的「資料安全」表單問的是 App 有沒有**收集**或**分享**使用者資料。依照 Google 的定義，「收集」是指把資料從裝置傳送出去，只在裝置上處理、沒有傳出去的資料不算收集。Florsent 沒有網路權限，所有資料都留在手機上，所以照實回答「否」。

### 逐題填答

| 問題 | 回答 | 理由 |
|---|---|---|
| 你的 App 是否收集或分享任何必要的使用者資料類型？ | **否** | 沒有 `INTERNET` 權限，沒有任何 SDK 會把資料傳出裝置。使用紀錄只存在 App 的私有儲存空間，不會上傳、不會備份（`allowBackup="false"`，備份與裝置轉移規則排除所有資料）。 |

回答「否」之後，表單會跳過「資料類型」、「傳輸加密」、「刪除要求」等後續問題，商店頁面會顯示「未收集任何資料」與「未與第三方分享任何資料」。

### 裝置上保存的資料（供審核與內部記錄）

表單不需要填這一段，但審核人員可能會問，隱私權政策也寫了同樣的內容。

| 資料 | 內容 | 保存位置與期限 | 使用者控制 |
|---|---|---|---|
| 前景 App 名稱 | 目前在前景的套件名稱 | 只在記憶體中使用 | 關閉無障礙服務即停止 |
| 使用紀錄（需同意） | 留意的 App 每段使用的開始時間與長度、螢幕亮著的時段（不含 App 名稱）、紀錄開始與停止的時間、UTC 偏移 | App 私有儲存空間，30 天後自動刪除 | 「設定 > 進階」可關閉記錄，或一鍵清除全部紀錄與學到的作息 |
| 設定與引導狀態 | 額度、留意的 App 清單、睡前時間、今天的累計使用時間 | App 私有儲存空間 | 解除安裝即刪除 |

作息學習與使用洞察都是 App 內的固定規則，在手機上計算，不使用雲端服務或 AI 模型。

### 選填的安全性做法

| 項目 | 回答 |
|---|---|
| 資料在傳輸過程中加密 | 不適用：沒有傳輸 |
| 使用者可要求刪除資料 | 表單不需要（未收集）。App 內可隨時清除，解除安裝也會刪除全部資料 |
| 遵循 Play 家庭政策 | 不適用：目標對象不含兒童 |
| 獨立安全審查 | 否 |

## 其他 App 內容聲明

| 聲明 | 回答 |
|---|---|
| 隱私權政策 | 填 PRIVACY.md 的公開網址 |
| 廣告 | 不含廣告 |
| App 存取權 | 所有功能都不需要登入或特殊存取權。審核說明：「核心功能需要使用者在系統設定中開啟 Florsent 的無障礙服務。首頁的『30 秒體驗漸進引導』可以在不等待額度用完的情況下完整示範淡化與提醒。」 |
| 內容分級（IARC 問卷） | 沒有暴力、性、粗話、藥物、賭博、使用者互動或分享位置，預期分級為「適合所有人／3+」 |
| 目標對象 | 13 歲以上（不針對兒童，避免適用家庭政策） |
| 新聞 App | 否 |
| 健康 App 聲明 | 勾選「壓力管理、放鬆、心智敏銳度」與「睡眠管理」等放鬆與睡眠相關功能。Florsent 不是醫療器材，不提供診斷或治療 |
| 政府 App、金融功能 | 否 |
| 前景服務 | 不使用 |
| 敏感權限 | 只有無障礙服務需要另外聲明（見下一節）。零打擾存取權（`ACCESS_NOTIFICATION_POLICY`）由使用者在系統設定中授予，不需要額外表單。 |

## 無障礙服務 API 聲明

Florsent 的 `isAccessibilityTool` 是 `false`，所以必須在 App 內顯示明確揭露（prominent disclosure）並取得同意，也要在 Play Console 的「權限聲明」填寫用途並附上示範影片。

### 服務設定（審核時對照）

```xml
android:accessibilityEventTypes="typeWindowStateChanged"
android:canRetrieveWindowContent="false"
android:isAccessibilityTool="false"
```

- 只接收視窗狀態改變事件，只讀取前景 App 的套件名稱。
- 不讀取視窗內容，不執行手勢，不代替使用者操作。
- 在畫面上顯示的淡化層與提醒，都是 `TYPE_ACCESSIBILITY_OVERLAY` 視窗。

### 聲明草稿（英文，貼進 Play Console）

**Core functionality that uses the AccessibilityService API**

```
Florsent helps people reduce compulsive social-media use through gentle, gradual guidance instead of blocking.

The AccessibilityService is used for one purpose: to know which app is currently in the foreground (package name only, from TYPE_WINDOW_STATE_CHANGED events). With that, Florsent:
1. counts how long the user has been in the apps they chose to watch;
2. when a user-set time budget is exceeded, gradually fades the screen with an accessibility overlay and shows a small "Take a breath?" prompt;
3. opens a breathing exercise when the user taps the prompt;
4. when the user taps "Back to life" after the exercise, turns the screen off with GLOBAL_ACTION_LOCK_SCREEN (the same as pressing the power button). The user can turn this off in Settings.

With the user's separate consent, Florsent also keeps a 30-day on-device history of watched-app sessions and screen-on times to learn when the user usually puts the phone down at night and to offer an optional bedtime reminder. This history never leaves the device (the app has no internet permission) and can be cleared in Settings at any time.

The service does not retrieve window content (canRetrieveWindowContent=false), does not read text or user input, performs no gestures, performs no action other than the screen-off described above (only on the user's tap), and does not block any app.

Before the user enables the service, a prominent in-app disclosure explains exactly what is read and why, and the user must tap "Agree and open settings" before being taken to the system accessibility settings. Declining keeps the app usable for breathing exercises.
```

**Is your app an accessibility tool?**

```
No. isAccessibilityTool is set to false.
```

### 聲明中文版（內部對照）

Florsent 用漸進引導代替封鎖，幫助使用者減少不自覺滑社群的時間。無障礙服務只用來知道目前前景是哪個 App（只讀套件名稱）：計算留意的 App 用了多久。超過使用者設定的額度時，用無障礙 overlay 讓畫面慢慢變淡並顯示「停下來深呼吸一下？」。使用者點了提醒，就打開呼吸練習。

另外，使用者單獨同意後，Florsent 會在手機上保存 30 天的使用時段與螢幕開關時間，用來學習晚上通常幾點放下手機，並提供選用的睡前提醒。這些紀錄不會離開手機，可以隨時在設定中清除。

服務不讀取視窗內容、不讀取文字或輸入、不代替使用者操作，也不封鎖任何 App。開啟前，App 內的揭露頁會說明讀取什麼、為什麼，使用者按下「同意，前往設定」才會前往系統設定。拒絕的話，呼吸練習仍可使用。

## 審核示範影片分鏡

Google 要求影片呈現：揭露頁與同意流程、在系統設定中開啟服務、以及服務實際運作的樣子。建議長度 60 到 90 秒，直式錄影，上傳到 YouTube（不公開）後把連結填進聲明表單。

| # | 秒數 | 畫面 | 旁白／字幕（英文字幕，審核人員看得懂） |
|---|---|---|---|
| 1 | 0–5 | 桌面點開 Florsent，Onboarding 第一頁 | "Florsent: gentle guidance instead of blocking." |
| 2 | 5–12 | 滑到第二頁，展示呼吸練習介紹 | "When you use social apps too long, the screen fades and invites you to breathe." |
| 3 | 12–25 | 第三頁「最後一步：開啟無障礙服務」，停在「Florsent 會做的事／不會做的事」清單上至少 5 秒 | "Prominent disclosure: we only read the foreground app's name. No screen content, no typing." |
| 4 | 25–30 | 點「同意，前往設定」 | "The user agrees before anything is enabled." |
| 5 | 30–40 | 系統無障礙設定 → Florsent 漸進引導 → 開啟 → 系統確認對話框 → 允許 | "The user turns on the service in system settings." |
| 6 | 40–45 | 回到 Florsent 首頁，顯示「今天在社群 App 上」卡片 | "The service is on." |
| 7 | 45–65 | 點「30 秒體驗漸進引導」：回到桌面，畫面慢慢變淡，約 12 秒時浮出提醒 | "Demo mode: the screen gradually fades and a prompt appears." |
| 8 | 65–75 | 點提醒，進入呼吸練習，蓮花展開收合 | "Tapping the prompt opens a breathing exercise." |
| 9 | 75–85 | 呼吸結束 → 回到當下的一句話 → 按「回到生活」，畫面恢復正常 | "Afterwards the screen returns to normal. Nothing is ever blocked." |
| 10 | 85–90 | 設定 > 進階 > 清除使用紀錄（只展示對話框，按取消） | "Usage history stays on the device and can be cleared at any time." |

錄影注意：

- 用測試手機或乾淨的模擬器，桌面和通知列不要有個人資訊。
- 用 `adb shell screenrecord`（單段上限 3 分鐘）或手機內建螢幕錄影，關閉觸控點顯示以外的開發者選項。
- 第 3 幕一定要清楚拍到揭露全文，審核最常因為揭露不明顯而退件。

## 上架素材清單

| 素材 | 規格 | 狀態 |
|---|---|---|
| 高解析度圖示 | 512 × 512 PNG，32 位元 | 已備妥，[`docs/assets/play-icon-512.png`](assets/play-icon-512.png) |
| Feature Graphic | 1024 × 500 PNG／JPG，不透明 | 已備妥，[`docs/assets/play-feature-graphic.png`](assets/play-feature-graphic.png) |
| 手機截圖 | 2 到 8 張，9:16 直式 | 已備妥 5 張，1080 × 1920 PNG，放在 [`docs/assets/play-screenshots/`](assets/play-screenshots/)，依序上傳（見下表） |
| 7 吋／10 吋平板截圖 | 選填 | 待辦，不提供（手機優先） |
| 宣傳影片 | 選填，YouTube 連結 | 待辦，可沿用審核示範影片剪短版 |
| 審核示範影片 | YouTube 不公開連結 | 待辦，依上方分鏡錄製 |
| 隱私權政策網址 | 公開可存取的網頁 | 待辦，發布 PRIVACY.md |
| 簽署金鑰 | Play App Signing，上傳金鑰另外保管 | 待辦，建立 upload key，`assembleRelease` 改成 `bundleRelease` 產生 AAB |
| 聯絡信箱 | 公開信箱 | 待辦，開發者決定 |

### 手機截圖順序

| 順序 | 檔案 | 標題 | 畫面 |
|---|---|---|---|
| 1 | [`01-gentle-fade.png`](assets/play-screenshots/01-gentle-fade.png) | 溫柔漸進提醒 | 桌面淡化，底部浮出「停下來深呼吸一下？」 |
| 2 | [`02-breathing-lotus.png`](assets/play-screenshots/02-breathing-lotus.png) | 沉浸蓮花呼吸 | 4-7-8 呼吸的吐氣階段 |
| 3 | [`03-return-to-life.png`](assets/play-screenshots/03-return-to-life.png) | 回到生活當下 | 感官覺察提示與「回到生活」按鈕 |
| 4 | [`04-bedtime-winddown.png`](assets/play-screenshots/04-bedtime-winddown.png) | 懂你的睡前節奏 | 深色首頁與睡前邀請卡 |
| 5 | [`05-calm-insights.png`](assets/play-screenshots/05-calm-insights.png) | 平靜的使用洞察 | 「最近」頁：今天、近 7 天與常用 App |

截圖都在模擬器上用假資料拍攝，已拿掉假的鏡頭開孔，沒有個人資訊。

截圖拍攝提醒：用模擬器拍時，可以照 [TECHNICAL.md](TECHNICAL.md) 的方式放入假資料，讓洞察頁和睡前邀請卡有內容。不要用真實使用者的手機截圖。

## 版本說明

### 0.12.0（zh-TW）

0.11.5 已經發給測試人員，這裡只寫 0.11.5 之後的改動。

```
・開權限時多了設定小幫手：跳到系統設定時，右下角會浮出一張小卡，用迷你畫面和手指動畫告訴你下一步點哪裡，開好會自動帶你回 Florsent
・小卡可以拖走、甩掉或按 ✕ 關掉，2 分鐘後也會自己收起來；不支援子母畫面的手機照舊只開設定頁
・配合 Android 17 的設定頁用詞，步驟說明改成「下載的應用程式」「『模式』存取權」等新名稱，找零打擾權限時也會提醒往下捲
```

### 0.12.0（en-US）

```
• New setup guide: when Florsent sends you to system settings to turn on a permission, a small card floats in the corner and shows, with a mini screen and a tapping finger, what to tap next. Once the permission is on, it brings you back to Florsent
• Drag the card away, swipe it off or tap ✕ to close it; it also closes itself after 2 minutes. Phones without picture-in-picture just open the settings page as before
• Step wording now matches the Android 17 settings screens, and the Do Not Disturb step reminds you to scroll down
```

### 0.11.5（zh-TW）

只寫 0.11.4 之後的改動。

```
・短暫離開畫面時多了 2 秒寬限：手勢上滑預覽，或很快切回原本的 App，畫面變化和提醒不會立刻消失、重新計算
```

### 0.11.5（en-US）

```
• Leaving an app now has a 2-second grace period: a swipe-up preview or a quick switch away no longer clears the fade and the reminder and starts them over
```

### 0.11.4（zh-TW）

0.11.3 已經通過審核發給測試人員，所以這裡只寫 0.11.3 之後的改動。

```
・提醒橫幅寬一點，呼吸點點變大時左邊不再被切掉
```

### 0.11.4（en-US）

```
• The reminder is a little wider, and its breathing dot is no longer cut off when it swells
```

### 0.11.3（zh-TW）

封閉測試人員已經裝了 0.11.1，所以這裡只寫 0.11.1 之後的改動。

```
・離開再回到 App 時，畫面花 30 秒慢慢變回來，不會一回來就變很濃
・雨聲改成慢慢出來，大約在提醒出現時才到最大聲
・提醒改在畫面開始變化約 1 分半後出現
```

### 0.11.3（en-US）

```
• Coming back to an app, the screen eases back over 30 seconds instead of snapping to full strength
• The rain now rises slowly and reaches full volume around when the reminder appears
• The reminder now appears about a minute and a half after the screen starts to change
```

### 0.11.1（zh-TW）

封閉測試人員已經裝了 0.11.0，所以這裡只寫 0.11.0 之後的改動。

```
・按提醒上的「✕」，畫面變化、提醒和雨聲會一起收起來，5 分鐘後再溫柔提醒一次
・修正：打字或跳出小視窗時，畫面變化和提醒有時會突然消失、計時中斷
・提醒在畫面開始變化約 1 分鐘後出現，不急著打擾你
```

### 0.11.1（en-US）

```
• Tap “✕” on the reminder and the fade, the reminder and the rain all step aside; it gently returns in 5 minutes
• Fixed: the fade and the reminder could vanish while typing or when a popup appeared, and timing paused
• The reminder now appears about a minute after the screen starts to change, without hurrying you
```

### 0.11.0（zh-TW）

封閉測試人員已經裝了 0.10.2，所以這裡只寫 0.10.2 之後的改動。

```
・雨聲音量固定，滑 Reels 時不會一下消失、一下冒出來
・離開 App 時畫面和雨聲一起慢慢淡出；再打開時從乾淨的畫面慢慢變濃
・按「回到生活」後會關掉螢幕，可以在設定中關閉
・睡前每次變淡，都能點進深呼吸
・提醒的圓點像呼吸燈一樣明暗；打字時提醒會移到上方，也可以上下拖動
・呼吸的花會跟著吸氣吐氣開合，文字變小了
・三星等手機開啟無障礙服務的說明更清楚
```

### 0.11.0（en-US）

```
• The rain stays at one steady volume while you swipe through Reels
• Leaving an app fades the screen and rain out gently; coming back, the fade builds up slowly
• “Back to life” now turns the screen off (you can turn this off in Settings)
• Every bedtime fade now offers a breathing break
• The reminder's dot glows like a breathing light, and it moves up while you type
• The breathing flower opens and closes with each breath, with quieter text
• Clearer setup steps on Samsung and other phones
```

### 0.10.2（zh-TW）

封閉測試人員已經裝了 0.10.0，所以這裡只寫 0.10.0 之後的改動。Play 的版本說明每種語言最多 500 字元。

```
・修正：部分手機在解鎖後不會計時，用再久也不會出現提醒
・自動找到你實際在用的 YouTube、Instagram 等 App，包括非官方版本
・柔和雨聲在滑 Reels、Shorts 時會持續陪著你，不會一換影片就消失
・雨聲和頌缽長音都更清楚
```

### 0.10.2（en-US）

```
• Fixed: on some phones time was not counted after unlocking, so reminders never appeared
• Florsent now finds the YouTube, Instagram and other apps you actually use, including unofficial clients
• The soft rain now keeps you company while you swipe through Reels and Shorts
• The rain and the singing bowl are easier to hear
```

### 0.10.1（zh-TW）

0.10.0 以來的完整累積說明，留給正式版參考。英文版超過 500 字元，正式上架前要再刪減。

```
・修正：部分手機在解鎖後不會計時，用再久也不會出現提醒
・自動找到你實際在用的 YouTube、Instagram 等 App，包括非官方版本
・完整支援英文：跟隨手機語言，也可以在「設定 > 進階 > 語言 / Language」切換
・修正：洞察頁的星期標籤會跟著介面語言顯示
・新增「變淡時播放柔和雨聲」：畫面變淡時雨聲慢慢浮現，影片只會變小聲、不會被暫停
・呼吸練習環境音換成更寧靜的頌缽長音
・閉氣時花朵和進度環會停住，跟著畫面一起停下來
・介面文字更精簡，拿掉多餘的說明
・睡前引導：先觀察一週，看出你的習慣後只問一次，答應之後時間就固定下來
・新的「最近」頁面：今天、近 7 天和最常用的 App
・設定變得更簡單，進階選項收進「進階」
・修正：點提醒後，偶爾會被剛離開的 App 打斷呼吸練習
・使用紀錄更準確：App 重新啟動時不再記下多餘的停止與開始
```

### 0.10.1（en-US）

```
• Fixed: on some phones time was not counted after unlocking, so reminders never appeared
• Florsent now finds the YouTube, Instagram and other apps you actually use, including unofficial clients
• Florsent now speaks English: it follows your phone's language, or switch in Settings > Advanced > Language
• Fixed: weekday labels on the Recent page now match the app's language
• New: soft rain while the screen fades; videos are only turned down, never paused
• Calmer breathing ambience: a warm singing-bowl drone
• The flower and progress ring now stand still while you hold your breath
• Cleaner screens with less explanatory text
• Bedtime wind-down: Florsent learns your evening habit for a week, asks once, then keeps your chosen time
• New "Recent" page: today, the last 7 days and your most used apps
• Simpler settings, with advanced options under "Advanced"
• Fixed: the app you just left could occasionally interrupt the breathing exercise
• More accurate usage history when the app restarts
```

## 送審前檢查

- [ ] `./gradlew testDebugUnitTest bundleRelease` 通過，合併後的 manifest 沒有 `INTERNET`
- [ ] versionCode 比上一個上傳的版本大
- [ ] PRIVACY.md 已發布，網址可以在無痕視窗打開
- [ ] 資料安全表單與 PRIVACY.md、App 內揭露的文字一致（30 天、需同意、可清除、不離開手機）
- [ ] 無障礙聲明附上影片連結，影片清楚拍到揭露全文
- [x] 截圖沒有任何個人資訊（5 張皆為模擬器假資料）
- [ ] 在 Android 15 以上的實機確認 Zen 灰階收尾會在離開時還原
