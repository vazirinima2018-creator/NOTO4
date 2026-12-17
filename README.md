# NOTO (نوتو) — Android 1.4.0 (versionCode 140)

Idea Creator, UI/UX Designer & Builder: **Nima Vaziri**  
ایده، طراحی و ساخت: **Nima Vaziri**

Package: `com.nimavaziri.noto` (`com.nimavaziri.noto.offline` for the strict offline flavor)

## What's New in 1.4.0 — Preview parity
- **Four-tab native interface:** Today, Tasks, Notes and More now use the approved preview layout in real Jetpack Compose, without a WebView.
- **Today:** greeting, Jalali date, daily progress, selectable seven-day strip, quick capture for the selected day, overdue tasks, pinned/recent notes and the current month's finance pulse.
- **Tasks and notes:** preview filters and cards, task details and priority, a 14-day due-date strip, pinned notes and tags.
- **More:** profile card, grouped menu, project management, separate Interests and Finance destinations, and appearance controls.
- **Database:** Room `version = 3` with `MIGRATION_2_3`. The migration only adds columns with defaults and preserves existing rows. Backup JSON is now schema `3` and still restores schemas `1` and `2`.
- **Preserved:** reminders, recurrence, FTS4 Persian search, AI Hub, Castbox, public RSS in the online flavor, backup/restore, fantasy avatars, and zero `INTERNET` permission in the offline flavor.

## مهم: فایل‌های باینری قبل از بیلد (فقط برای ZIP کامل)
اگر از **بسته‌ی کامل سورس (`NOTO-1.4.0-android-source.zip`)** استفاده می‌کنید و هنگام دانلود فونت‌ها را انتخاب نکرده‌اید، حتماً این پوشه را از پروژه‌ی قبلی کامپیوترتان کپی کنید:
- **الزامی:** ۴ فایل فونت وزیرمتن داخل `app/src/main/res/font/`:
  - `vazirmatn_regular.ttf`
  - `vazirmatn_medium.ttf`
  - `vazirmatn_semibold.ttf`
  - `vazirmatn_bold.ttf`
- **اختیاری:** پوشه‌های `app/schemas/`، آیکون‌های PNG داخل `app/src/main/res/mipmap-*/` و `gradlew` / `gradlew.bat` / `gradle/wrapper/` (برای GitHub Actions لازم نیستند چون Gradle 8.11.1 خودکار نصب می‌شود).

> برای مخزن فعلی `NOTO3` از **بسته‌ی آپدیت (`NOTO-1.4.0-preview-parity-patch.zip`)** استفاده کنید. محتویات آن را مستقیم روی ریشه‌ی مخزن کپی و گزینه‌ی **Replace** را انتخاب کنید تا فونت‌ها و فایل‌های باینری دست‌نخورده بمانند.

## ساخت APK ۶۴ بیت و ۳۲ بیت در GitHub Actions
1. تغییرات را Commit و Push کنید.
2. وارد تب **Actions** شوید ← **`Build NOTO APK (64-bit & 32-bit)`** ← **`Run workflow`**.
3. یک اجرای تازه بسازید؛ اجرای قدیمی را Re-run نکنید.
4. پس از اتمام بیلد، فایل‌های `.apk` ۶۴ بیت و ۳۲ بیت را از بخش **Releases** یا **Artifacts** دانلود کنید.
