# تطبيق أندرويد لمكتبة الفيديوهات

تطبيق صغير بيفتح مكتبة الفيديوهات (https://meshoabed.github.io/maloma-videos/) جوه WebView،
وبيضيف عليه حاجتين مش موجودين في المتصفح:

- زرار **تحميل** على كل فيديو، بينزّله على الموبايل في مجلد `Download` باسم عنوان الفيديو.
- ملء الشاشة للفيديو العمودي، مع لف الشاشة مع الموبايل.

## التنزيل

آخر نسخة بتتبني على GitHub Actions وبتنزل كـ release asset:

https://github.com/meshoabed/maloma-videos/releases/latest/download/maloma-videos.apk

## البناء محليا

```bash
cd app-android
gradle :app:assembleRelease
# الناتج: app/build/outputs/apk/release/app-release.apk
```

محتاج JDK 17 و Android SDK 35. البناء على GitHub Actions بيشتغل من
`.github/workflows/android-apk.yml` مع كل تعديل في `app-android/`.

## المفتاح

`keystore/maloma-test.jks` مفتاح توقيع تجريبي (كلمة السر `maloma2026`، الاسم المستعار `maloma`)
عشان النسخ الجديدة تتحمل فوق القديمة على نفس الموبايل. مش للنشر على أي متجر.

## الدنيا ماشية إزاي

- `MainActivity.java`: الـ WebView، زرار الرجوع، ملء الشاشة، شاشة «مفيش نت»، والتحميل.
- الصفحة بتكلم التطبيق عن طريق `window.MalomaApp.download(url, filename, title)`؛
  لو الجسر مش موجود (متصفح عادي) الزرار بينزل الملف بالطريقة العادية.
- التحميل بيتم بـ `DownloadManager` لمجلد `Download` العام، مع إشعار تقدّم من النظام
  وشريط تقدّم جوه التطبيق.
