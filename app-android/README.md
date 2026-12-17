# تطبيق أندرويد لمكتبة الفيديوهات

تطبيق صغير بيفتح مكتبة الفيديوهات (https://meshoabed.github.io/maloma-videos/) جوه WebView،
وبيضيف عليه حاجتين مش موجودين في المتصفح:

- زرار **تحميل** على كل فيديو، بيحفظه على طول في مجلد التنزيلات (`Download`) باسم عنوان الفيديو،
  من غير شيت مشاركة، وبيرجّع سطر تأكيد فيه اسم الملف. لو فشل، السطر بيقول السبب الحقيقي.
- ملء الشاشة للفيديو العمودي، مع لف الشاشة مع الموبايل.

## التنزيل

آخر نسخة بتتبني على GitHub Actions وبتنزل كـ release asset:

https://github.com/meshoabed/maloma-videos/releases/latest/download/maloma-videos.apk

## التوقيع

مفتاح التوقيع **مش** في الريبو (الريبو عام، وأي مفتاح فيه يبقى مفتاح أي حد).
البناء بياخده من أسرار الريبو:

| السر | إيه فيه |
| --- | --- |
| `ANDROID_KEYSTORE_BASE64` | ملف الـ keystore كامل، base64 في سطر واحد |
| `ANDROID_KEYSTORE_PASSWORD` | كلمة سر الـ keystore |
| `ANDROID_KEY_PASSWORD` | كلمة سر المفتاح (الاسم المستعار `maloma`) |

الملف نوعه PKCS12، والنوع ده بيخلي كلمة سر المفتاح هي هي كلمة سر الـ keystore،
فالسرّين `ANDROID_KEYSTORE_PASSWORD` و `ANDROID_KEY_PASSWORD` فيهم نفس القيمة.
لو غيّرت واحدة، غيّر التانية معاها.

الـ workflow بيفك الملف في `$RUNNER_TEMP` ويمسحه مع نهاية الشغل، والـ APK بيتوقّع
بـ APK Signature Scheme v2.

## البناء محليا

```bash
export MALOMA_STORE_FILE=/path/to/release.jks
export MALOMA_STORE_PASSWORD=...
export MALOMA_KEY_ALIAS=maloma
export MALOMA_KEY_PASSWORD=...
cd app-android
gradle :app:assembleRelease
# الناتج: app/build/outputs/apk/release/app-release.apk
```

محتاج JDK 17 و Android SDK 35. من غير متغيرات البيئة دي البناء بيفشل،
وده مقصود: مفيش نسخة تطلع من غير توقيع.

## الدنيا ماشية إزاي

- `MainActivity.java`: الـ WebView، زرار الرجوع، ملء الشاشة، شاشة «مفيش نت»، والتحميل.
- الصفحة بتكلم التطبيق عن طريق `window.MalomaApp.download(url, filename, title)`؛
  لو الجسر مش موجود (متصفح عادي) الزرار بينزل الملف بالطريقة العادية.
- التحميل بينزّل البايتس بنفسه ويكتبها في مجلد التنزيلات عن طريق `MediaStore`
  (أندرويد 10 وأعلى)، أو ملف مباشر + `MediaScannerConnection` (أندرويد 9 وأقل).
  مفيش `DownloadManager` في السكة دي، ومفيش شيت مشاركة في زرار التحميل.
- أي فشل في التحميل أو المشاركة بيطلع سطر فيه السبب الحقيقي ونوع الخطأ
  (`Saver.failLine`)، مش رسالة عامة.
- لو الجهاز مفيش عليه تطبيق يستقبل الفيديو، المشاركة بتحفظ نسخة في التنزيلات
  وتقول إنها اتحفظت (`saved_instead_of_share`).
