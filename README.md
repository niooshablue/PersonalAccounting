# حسابداری شخصی اندروید

اپلیکیشن فارسی و آفلاین حسابداری شخصی با Kotlin، Jetpack Compose، Room و Material 3.

## امکانات
- ثبت دریافتی و پرداختی
- چک‌های مدت‌دار و تغییر وضعیت وصول
- اشخاص طرف حساب
- دسته‌بندی هزینه‌ها
- داشبورد و گزارش هزینه‌ها
- خروجی CSV سازگار با Excel
- رابط فارسی RTL و حالت روشن/تیره
- ساخت خودکار APK با GitHub Actions

## دانلود APK
از تب **Actions**، آخرین اجرای موفق `Build Android APK` را باز کنید و در بخش Artifacts فایل `personal-accounting-apk` را دانلود کنید.

## ساخت محلی
نیازمند JDK 17، Android SDK 34 و Gradle 8.7:

```bash
gradle assembleDebug
```

APK در `app/build/outputs/apk/debug/app-debug.apk` ساخته می‌شود.
